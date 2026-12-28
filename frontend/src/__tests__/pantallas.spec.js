import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import { rutas } from '@/router'
import { usuario } from '@/sesion'
import MesasView from '@/views/MesasView.vue'
import NuevaReservaView from '@/views/NuevaReservaView.vue'
import ReservasView from '@/views/ReservasView.vue'
import { servidorFalso } from './servidorFalso'

const RESERVA = {
  id: 7,
  mesaId: 1,
  mesa: 'Sala 1',
  nombreCliente: 'Lucía',
  telefono: '600 000 000',
  comensales: 2,
  inicio: '2099-01-10T20:00:00Z',
  fin: '2099-01-10T21:30:00Z',
  estado: 'CONFIRMADA',
  notas: null,
}

async function abrir(vista, ruta) {
  const router = createRouter({ history: createMemoryHistory(), routes: rutas })
  await router.push(ruta)
  const pantalla = mount(vista, { global: { plugins: [router] } })
  await flushPromises()
  return { pantalla, router }
}

const boton = (pantalla, texto) => pantalla.findAll('button').find((b) => b.text() === texto)

afterEach(() => vi.unstubAllGlobals())

describe('reservas del día', () => {
  it('muestra la hora de Madrid y solo las acciones posibles', async () => {
    servidorFalso({ 'GET /reservas': [RESERVA, { ...RESERVA, id: 8, estado: 'CANCELADA' }] })
    const { pantalla } = await abrir(ReservasView, '/?fecha=2099-01-10')
    const [confirmada, cancelada] = pantalla.findAll('li')
    expect(confirmada.text()).toContain('21:00')
    expect(confirmada.findAll('button').map((b) => b.text())).toEqual(['Sentar', 'No se presentó', 'Cancelar'])
    expect(cancelada.findAll('button')).toHaveLength(0)
  })

  it('no cancela si no se confirma', async () => {
    vi.stubGlobal('confirm', () => false)
    const fetch = servidorFalso({ 'GET /reservas': [RESERVA] })
    const { pantalla } = await abrir(ReservasView, '/?fecha=2099-01-10')
    await boton(pantalla, 'Cancelar').trigger('click')
    await flushPromises()
    expect(fetch.mock.calls.some(([, o]) => o?.method === 'PATCH')).toBe(false)
  })

  it('si otra persona se adelanta, explica el error y muestra el estado actual', async () => {
    let estado = 'CONFIRMADA'
    servidorFalso({
      'GET /reservas': () => [{ ...RESERVA, estado }],
      'PATCH /reservas/7/estado': () => {
        estado = 'CANCELADA'
        return [409, 'Otra persona ha cambiado la reserva']
      },
    })
    const { pantalla } = await abrir(ReservasView, '/?fecha=2099-01-10')
    await boton(pantalla, 'Sentar').trigger('click')
    await flushPromises()
    expect(pantalla.get('[role=alert]').text()).toBe('Otra persona ha cambiado la reserva')
    expect(pantalla.get('li').text()).toContain('Cancelada')
  })
})

describe('nueva reserva', () => {
  const MESAS = [
    { id: 1, nombre: 'Sala 1', capacidad: 2, activa: true },
    { id: 2, nombre: 'Sala 2', capacidad: 4, activa: true },
  ]

  async function buscarYRellenar(pantalla) {
    await pantalla.findAll('form')[0].trigger('submit')
    await flushPromises()
    await pantalla.get('input[type=tel]').setValue('600 000 000')
    await pantalla.get('input[maxlength="100"]').setValue('Lucía')
  }

  it('reserva la mesa más pequeña y vuelve a ese día', async () => {
    let enviado
    servidorFalso({
      'GET /mesas/disponibles': () => MESAS,
      'POST /reservas': (datos) => {
        enviado = datos
        return RESERVA
      },
    })
    const { pantalla, router } = await abrir(NuevaReservaView, '/reservas/nueva?fecha=2099-01-10')
    await buscarYRellenar(pantalla)
    await pantalla.findAll('form')[1].trigger('submit')
    await flushPromises()
    expect(enviado).toMatchObject({
      mesaId: 1,
      inicio: '2099-01-10T20:00:00.000Z',
      duracion: 90,
      comensales: 2,
      nombreCliente: 'Lucía',
    })
    expect(router.currentRoute.value.fullPath).toBe('/?fecha=2099-01-10')
  })

  it('si la mesa se ocupa, lo explica, ofrece las que quedan y conserva los datos', async () => {
    let libres = MESAS
    servidorFalso({
      'GET /mesas/disponibles': () => libres,
      'POST /reservas': () => {
        libres = [MESAS[1]]
        return [409, 'La mesa «Sala 1» ya está reservada a esa hora']
      },
    })
    const { pantalla } = await abrir(NuevaReservaView, '/reservas/nueva?fecha=2099-01-10')
    await buscarYRellenar(pantalla)
    await pantalla.findAll('form')[1].trigger('submit')
    await flushPromises()
    expect(pantalla.get('[role=alert]').text()).toContain('ya está reservada')
    expect(pantalla.findAll('.mesa').map((m) => m.text())).toEqual(['Sala 2 hasta 4'])
    expect(pantalla.get('input[type=tel]').element.value).toBe('600 000 000')
  })

  it('al cambiar la hora hay que volver a buscar mesa', async () => {
    servidorFalso({ 'GET /mesas/disponibles': () => MESAS })
    const { pantalla } = await abrir(NuevaReservaView, '/reservas/nueva?fecha=2099-01-10')
    await buscarYRellenar(pantalla)
    await pantalla.get('input[type=time]').setValue('22:00')
    expect(pantalla.findAll('form')).toHaveLength(1)
  })
})

describe('mesas', () => {
  const MESA = { id: 1, nombre: 'Sala 1', capacidad: 2, activa: true }

  it('el camarero las ve, pero no puede cambiarlas', async () => {
    usuario.value = { rol: 'CAMARERO' }
    servidorFalso({ 'GET /mesas': () => [MESA] })
    const { pantalla } = await abrir(MesasView, '/mesas')
    expect(pantalla.text()).toContain('Sala 1')
    expect(pantalla.find('form').exists()).toBe(false)
    expect(pantalla.find('button').exists()).toBe(false)
  })

  it('el encargado puede desactivar una', async () => {
    usuario.value = { rol: 'ENCARGADO' }
    let enviado
    servidorFalso({
      'GET /mesas': () => [MESA],
      'PUT /mesas/1': (datos) => {
        enviado = datos
        return MESA
      },
    })
    const { pantalla } = await abrir(MesasView, '/mesas')
    await boton(pantalla, 'Editar').trigger('click')
    await pantalla.get('input[type=checkbox]').setValue(false)
    await pantalla.get('form').trigger('submit')
    await flushPromises()
    expect(enviado).toEqual({ nombre: 'Sala 1', capacidad: 2, activa: false })
  })
})

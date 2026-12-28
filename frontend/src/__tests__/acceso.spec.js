import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import App from '@/App.vue'
import { api } from '@/api/cliente'
import router from '@/router'
import { usuario } from '@/sesion'
import { servidorFalso } from './servidorFalso'

const CAMARERO = { nombre: 'Carlos', email: 'camarero@example.com', rol: 'CAMARERO' }

describe('acceso', () => {
  let app

  beforeEach(() => {
    usuario.value = undefined
  })
  afterEach(() => {
    app?.unmount()
    vi.unstubAllGlobals()
  })

  async function abrir(ruta) {
    await router.push(ruta)
    app = mount(App, { global: { plugins: [router] } })
    await flushPromises()
  }

  async function rellenarYEnviar() {
    await app.get('input[type=email]').setValue('camarero@example.com')
    await app.get('input[type=password]').setValue('clave')
    await app.get('form').trigger('submit')
    await flushPromises()
  }

  it.each(['/', '/mesas', '/reservas/nueva', '/no-existe'])('sin sesión, %s lleva al acceso', async (ruta) => {
    servidorFalso({ 'GET /sesion': [401, 'Inicia sesión para continuar'] })
    await abrir(ruta)
    expect(router.currentRoute.value.name).toBe('acceso')
  })

  it('al entrar vuelve a la pantalla que se había pedido', async () => {
    servidorFalso({ 'GET /sesion': [401, ''], 'POST /sesion': CAMARERO, 'GET /mesas': [] })
    await abrir('/mesas')
    await rellenarYEnviar()
    expect(router.currentRoute.value.name).toBe('mesas')
    expect(app.text()).toContain('Carlos')
  })

  it('muestra el motivo si no se puede entrar', async () => {
    servidorFalso({ 'GET /sesion': [401, ''], 'POST /sesion': [401, 'Correo o contraseña incorrectos'] })
    await abrir('/')
    await rellenarYEnviar()
    expect(app.get('[role=alert]').text()).toBe('Correo o contraseña incorrectos')
    expect(router.currentRoute.value.name).toBe('acceso')
  })

  it('si la sesión caduca a mitad de uso, vuelve al acceso', async () => {
    servidorFalso({ 'GET /sesion': CAMARERO, 'GET /reservas': [], 'GET /mesas': [401, 'Inicia sesión'] })
    await abrir('/')
    expect(router.currentRoute.value.name).toBe('reservas')
    await expect(api('/mesas')).rejects.toThrow('Inicia sesión')
    await flushPromises()
    expect(router.currentRoute.value.name).toBe('acceso')
  })

  it('al salir vuelve al acceso', async () => {
    servidorFalso({ 'GET /sesion': CAMARERO, 'GET /reservas': [] })
    await abrir('/')
    await app.findAll('header button').at(-1).trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.name).toBe('acceso')
  })
})

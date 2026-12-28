import { createRouter, createWebHashHistory } from 'vue-router'
import { alCaducarSesion } from '@/api/cliente'
import { cargarSesion, usuario } from '@/sesion'
import AccesoView from '@/views/AccesoView.vue'
import MesasView from '@/views/MesasView.vue'
import NuevaReservaView from '@/views/NuevaReservaView.vue'
import ReservasView from '@/views/ReservasView.vue'

export const rutas = [
  { path: '/acceso', name: 'acceso', component: AccesoView },
  { path: '/', name: 'reservas', component: ReservasView },
  { path: '/reservas/nueva', name: 'nueva-reserva', component: NuevaReservaView },
  { path: '/mesas', name: 'mesas', component: MesasView },
  { path: '/:resto(.*)*', redirect: { name: 'reservas' } },
]

/** Todas las rutas exigen sesión salvo el acceso: una pantalla nueva queda protegida sin hacer nada. */
export async function protegerRutas(destino) {
  await cargarSesion()
  if (!usuario.value && destino.name !== 'acceso') {
    return { name: 'acceso', query: { volver: destino.fullPath } }
  }
  if (usuario.value && destino.name === 'acceso') return { name: 'reservas' }
}

const router = createRouter({
  // Con "#" en la URL, recargar una página interna funciona sin configurar nada en el servidor.
  history: createWebHashHistory(import.meta.env.BASE_URL),
  routes: rutas,
})

router.beforeEach(protegerRutas)

alCaducarSesion(() => {
  usuario.value = null
  router.push({ name: 'acceso', query: { volver: router.currentRoute.value.fullPath } })
})

export default router

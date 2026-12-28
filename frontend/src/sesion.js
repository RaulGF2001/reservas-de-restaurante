import { computed, ref } from 'vue'
import { api } from '@/api/cliente'

/** Usuario actual: `undefined` si aún no se ha preguntado al servidor, `null` si no hay sesión. */
export const usuario = ref(undefined)

/** Solo decide qué se muestra. Quien da o niega el permiso es el servidor. */
export const esEncargado = computed(() => usuario.value?.rol === 'ENCARGADO')

export async function cargarSesion() {
  if (usuario.value !== undefined) return
  try {
    usuario.value = await api('/sesion')
  } catch {
    usuario.value = null
  }
}

export async function entrar(email, password) {
  usuario.value = await api('/sesion', { metodo: 'POST', datos: { email, password } })
}

export async function salir() {
  await api('/sesion', { metodo: 'DELETE' })
  usuario.value = null
}

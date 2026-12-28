import { vi } from 'vitest'

/**
 * Sustituye `fetch` por respuestas preparadas: { 'GET /mesas': [...], 'POST /reservas': [409, 'Mensaje'] }.
 * El valor también puede ser una función que recibe los datos enviados.
 */
export function servidorFalso(respuestas) {
  const fetch = vi.fn(async (url, { method = 'GET', body } = {}) => {
    const ruta = url.replace('/api', '').split('?')[0]
    let respuesta = respuestas[`${method} ${ruta}`]
    if (typeof respuesta === 'function') respuesta = respuesta(body && JSON.parse(body))
    if (Array.isArray(respuesta) && typeof respuesta[0] === 'number') {
      const [status, detail] = respuesta
      return Response.json({ status, detail }, { status })
    }
    return respuesta === undefined ? new Response(null, { status: 204 }) : Response.json(respuesta)
  })
  vi.stubGlobal('fetch', fetch)
  return fetch
}

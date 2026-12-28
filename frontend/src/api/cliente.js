function leerCookie(nombre) {
  const cookie = document.cookie.split('; ').find((c) => c.startsWith(`${nombre}=`))
  return cookie ? decodeURIComponent(cookie.slice(nombre.length + 1)) : null
}

let avisarSesionCaducada = () => {}

/** Registra qué hacer si el servidor responde 401 en mitad del uso. */
export function alCaducarSesion(funcion) {
  avisarSesionCaducada = funcion
}

async function pedir(ruta, opciones) {
  try {
    return await fetch(`/api${ruta}`, opciones)
  } catch {
    throw new Error('No se puede conectar con el servidor')
  }
}

/** Llama a la API. Lanza un Error con `status` si la respuesta no es correcta. */
export async function api(ruta, { metodo = 'GET', datos } = {}) {
  const headers = {}
  if (datos !== undefined) headers['Content-Type'] = 'application/json'
  if (metodo !== 'GET') {
    // Al cerrar sesión el servidor borra el token; cualquier GET entrega uno nuevo.
    if (!leerCookie('XSRF-TOKEN')) await pedir('/estado')
    const csrf = leerCookie('XSRF-TOKEN')
    if (csrf) headers['X-XSRF-TOKEN'] = csrf
  }

  const respuesta = await pedir(ruta, {
    method: metodo,
    headers,
    body: datos === undefined ? undefined : JSON.stringify(datos),
  })
  const texto = await respuesta.text()
  const esJson = respuesta.headers.get('content-type')?.includes('json')
  const cuerpo = texto && esJson ? JSON.parse(texto) : null

  if (!respuesta.ok) {
    const error = new Error(cuerpo?.detail ?? `Error ${respuesta.status}`)
    error.status = respuesta.status
    if (respuesta.status === 401 && ruta !== '/sesion') avisarSesionCaducada()
    throw error
  }
  return cuerpo
}

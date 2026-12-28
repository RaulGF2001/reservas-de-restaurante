/** Fechas siempre en la hora del restaurante, aunque el dispositivo esté en otra zona horaria. */
const ZONA = 'Europe/Madrid'

const partes = new Intl.DateTimeFormat('en-CA', {
  timeZone: ZONA,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
  hourCycle: 'h23',
})

function enMadrid(instante) {
  const p = Object.fromEntries(partes.formatToParts(instante).map((x) => [x.type, x.value]))
  return { fecha: `${p.year}-${p.month}-${p.day}`, hora: `${p.hour}:${p.minute}`, segundos: p.second }
}

function desfase(ms) {
  const { fecha, hora, segundos } = enMadrid(new Date(ms))
  return Date.parse(`${fecha}T${hora}:${segundos}Z`) - ms
}

export const fechaDe = (instante) => enMadrid(new Date(instante)).fecha
export const horaDe = (instante) => enMadrid(new Date(instante)).hora
export const hoy = () => fechaDe(Date.now())

/** ('2027-01-10', '21:00') → '2027-01-10T20:00:00.000Z' */
export function aInstante(fecha, hora) {
  const comoSiFueraUtc = Date.parse(`${fecha}T${hora}:00Z`)
  // El segundo cálculo corrige las horas cercanas al cambio de hora de marzo y octubre.
  const aproximado = comoSiFueraUtc - desfase(comoSiFueraUtc)
  return new Date(comoSiFueraUtc - desfase(aproximado)).toISOString()
}

export function sumarDias(fecha, dias) {
  const d = new Date(`${fecha}T00:00:00Z`)
  d.setUTCDate(d.getUTCDate() + dias)
  return d.toISOString().slice(0, 10)
}

export function textoFecha(fecha) {
  const opciones = { weekday: 'long', day: 'numeric', month: 'long', timeZone: 'UTC' }
  return new Intl.DateTimeFormat('es-ES', opciones).format(new Date(`${fecha}T00:00:00Z`))
}

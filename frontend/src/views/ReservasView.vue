<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '@/api/cliente'
import { horaDe, hoy, sumarDias, textoFecha } from '@/fechas'

const ESTADOS = {
  CONFIRMADA: 'Confirmada',
  SENTADA: 'Sentada',
  FINALIZADA: 'Finalizada',
  CANCELADA: 'Cancelada',
  NO_PRESENTADA: 'No presentada',
}

// Las mismas transiciones que valida el servidor. Aquí solo sirven para no ofrecer botones inútiles.
const ACCIONES = {
  CONFIRMADA: [
    { estado: 'SENTADA', texto: 'Sentar' },
    { estado: 'NO_PRESENTADA', texto: 'No se presentó', confirmar: true },
    { estado: 'CANCELADA', texto: 'Cancelar', confirmar: true },
  ],
  SENTADA: [{ estado: 'FINALIZADA', texto: 'Finalizar' }],
}

const route = useRoute()
const router = useRouter()

const fecha = computed(() => route.query.fecha || hoy())
const reservas = ref([])
const cargando = ref(true)
const error = ref('')
const cambiando = ref(null)

async function cargar() {
  const pedida = fecha.value
  cargando.value = true
  try {
    const respuesta = await api(`/reservas?fecha=${encodeURIComponent(pedida)}`)
    // Si se cambia de día deprisa, una respuesta anterior puede llegar tarde: se descarta.
    if (pedida === fecha.value) reservas.value = respuesta
  } catch (e) {
    if (pedida === fecha.value) {
      reservas.value = []
      error.value = e.message
    }
  } finally {
    if (pedida === fecha.value) cargando.value = false
  }
}

function irA(nueva) {
  if (nueva) router.push({ name: 'reservas', query: { fecha: nueva } })
}

async function cambiarEstado(reserva, accion) {
  const pregunta = `${accion.texto}: ${reserva.nombreCliente}, ${horaDe(reserva.inicio)}. No se puede deshacer. ¿Continuar?`
  if (accion.confirmar && !window.confirm(pregunta)) return
  error.value = ''
  cambiando.value = reserva.id
  try {
    await api(`/reservas/${reserva.id}/estado`, { metodo: 'PATCH', datos: { estado: accion.estado } })
  } catch (e) {
    error.value = e.message
  }
  // También tras un error: si otra persona la ha cambiado, hay que ver el estado actual.
  await cargar()
  cambiando.value = null
}

watch(
  fecha,
  () => {
    error.value = ''
    cargar()
  },
  { immediate: true },
)
</script>

<template>
  <div class="titulo">
    <h1>{{ textoFecha(fecha) }}</h1>
    <RouterLink class="boton principal" :to="{ name: 'nueva-reserva', query: { fecha } }">
      Nueva reserva
    </RouterLink>
  </div>

  <nav class="dias" aria-label="Cambiar de día">
    <button aria-label="Día anterior" @click="irA(sumarDias(fecha, -1))">‹</button>
    <input
      type="date"
      aria-label="Fecha"
      :value="fecha"
      @change="irA($event.target.value)"
    />
    <button aria-label="Día siguiente" @click="irA(sumarDias(fecha, 1))">›</button>
    <button :disabled="fecha === hoy()" @click="irA(hoy())">Hoy</button>
  </nav>

  <p v-if="error" class="error" role="alert">{{ error }}</p>
  <p v-if="cargando && !reservas.length" role="status">Cargando…</p>
  <p v-else-if="!reservas.length && !error" class="vacio">No hay reservas para este día.</p>

  <ul class="lista">
    <li v-for="r in reservas" :key="r.id" class="panel reserva" :class="r.estado.toLowerCase()">
      <div class="hora">
        <strong>{{ horaDe(r.inicio) }}</strong>
        <small>{{ horaDe(r.fin) }}</small>
      </div>
      <div class="datos">
        <strong>{{ r.nombreCliente }}</strong>
        <span>{{ r.mesa }} · {{ r.comensales }} {{ r.comensales === 1 ? 'persona' : 'personas' }}</span>
        <a :href="`tel:${r.telefono.replaceAll(' ', '')}`">{{ r.telefono }}</a>
        <em v-if="r.notas">{{ r.notas }}</em>
      </div>
      <span class="estado">{{ ESTADOS[r.estado] }}</span>
      <div v-if="ACCIONES[r.estado]" class="acciones">
        <button
          v-for="a in ACCIONES[r.estado]"
          :key="a.estado"
          :disabled="cambiando === r.id"
          @click="cambiarEstado(r, a)"
        >
          {{ a.texto }}
        </button>
      </div>
    </li>
  </ul>
</template>

<style scoped>
h1::first-letter {
  text-transform: uppercase;
}
.dias {
  display: flex;
  gap: 0.5rem;
  margin-bottom: 1rem;
}
.dias input {
  flex: 1;
  max-width: 12rem;
  min-width: 0;
}
.reserva {
  display: grid;
  grid-template-columns: 3.5rem 1fr auto;
  gap: 0.5rem 0.75rem;
  border-left: 4px solid var(--borde);
}
.reserva.confirmada {
  border-left-color: var(--acento);
}
.reserva.sentada {
  border-left-color: #b45309;
}
.reserva.finalizada,
.reserva.cancelada,
.reserva.no_presentada {
  background: transparent;
}
.hora,
.datos {
  display: flex;
  flex-direction: column;
  gap: 0.15rem;
  min-width: 0;
  overflow-wrap: anywhere;
}
.hora strong {
  font-size: 1.15rem;
}
.hora small,
.datos em {
  color: var(--texto-suave);
}
.estado {
  align-self: start;
  font-size: 0.85rem;
  font-weight: 600;
}
.confirmada .estado {
  color: var(--acento);
}
.sentada .estado {
  color: #b45309;
}
.cancelada .estado,
.no_presentada .estado,
.finalizada .estado {
  color: var(--texto-suave);
}
.acciones {
  grid-column: 1 / -1;
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}
</style>

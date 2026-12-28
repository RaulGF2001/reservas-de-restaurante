<script setup>
import { reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '@/api/cliente'
import { aInstante, hoy } from '@/fechas'

const route = useRoute()
const router = useRouter()

const cuando = reactive({
  fecha: route.query.fecha >= hoy() ? route.query.fecha : hoy(),
  hora: '21:00',
  duracion: 90,
  comensales: 2,
})
const cliente = reactive({ nombreCliente: '', telefono: '', notas: '' })
const mesas = ref(null) // null: todavía no se ha buscado
const mesaId = ref(null)
const error = ref('')
const ocupado = ref(false)

// Con otra hora u otros comensales, las mesas encontradas ya no valen.
watch(cuando, () => {
  mesas.value = null
  mesaId.value = null
  error.value = ''
})

async function buscarMesas() {
  const parametros = new URLSearchParams({
    inicio: aInstante(cuando.fecha, cuando.hora),
    duracion: cuando.duracion,
    comensales: cuando.comensales,
  })
  mesas.value = await api(`/mesas/disponibles?${parametros}`)
  mesaId.value = mesas.value[0]?.id ?? null // la más pequeña en la que caben
}

async function buscar() {
  error.value = ''
  ocupado.value = true
  try {
    await buscarMesas()
  } catch (e) {
    error.value = e.message
  } finally {
    ocupado.value = false
  }
}

async function reservar() {
  error.value = ''
  ocupado.value = true
  try {
    await api('/reservas', {
      metodo: 'POST',
      datos: {
        mesaId: mesaId.value,
        inicio: aInstante(cuando.fecha, cuando.hora),
        duracion: cuando.duracion,
        comensales: cuando.comensales,
        ...cliente,
        notas: cliente.notas || null,
      },
    })
    await router.push({ name: 'reservas', query: { fecha: cuando.fecha } })
  } catch (e) {
    error.value = e.message
    // Alguien ha ocupado la mesa mientras se rellenaba: se ofrecen las que quedan sin perder los datos del cliente.
    if (e.status === 409) await buscarMesas().catch(() => {})
  } finally {
    ocupado.value = false
  }
}
</script>

<template>
  <h1>Nueva reserva</h1>

  <form class="panel" @submit.prevent="buscar">
    <fieldset :disabled="ocupado">
      <legend>Cuándo y cuántos</legend>
      <div class="campos">
        <label>Fecha <input v-model="cuando.fecha" type="date" :min="hoy()" required /></label>
        <label>Hora <input v-model="cuando.hora" type="time" required /></label>
        <label>
          Comensales
          <input v-model.number="cuando.comensales" type="number" min="1" max="100" required />
        </label>
        <label>
          Duración
          <select v-model.number="cuando.duracion">
            <option :value="60">1 h</option>
            <option :value="90">1 h 30 min</option>
            <option :value="120">2 h</option>
            <option :value="150">2 h 30 min</option>
            <option :value="180">3 h</option>
          </select>
        </label>
      </div>
      <button :class="{ principal: !mesas }">Buscar mesas libres</button>
    </fieldset>
  </form>

  <p v-if="error" class="error" role="alert">{{ error }}</p>
  <p v-if="mesas && !mesas.length" class="vacio" role="status">
    No hay mesas libres para {{ cuando.comensales }} a esa hora. Prueba con otra.
  </p>

  <form v-if="mesas?.length" class="panel" @submit.prevent="reservar">
    <fieldset :disabled="ocupado">
      <legend>Mesa</legend>
      <div class="mesas">
        <label v-for="m in mesas" :key="m.id" class="mesa">
          <input v-model="mesaId" type="radio" name="mesa" :value="m.id" required />
          <span>{{ m.nombre }} <small>hasta {{ m.capacidad }}</small></span>
        </label>
      </div>
    </fieldset>
    <fieldset :disabled="ocupado">
      <legend>Cliente</legend>
      <label>
        Nombre
        <input v-model="cliente.nombreCliente" maxlength="100" autocomplete="off" required />
      </label>
      <label>
        Teléfono
        <input v-model="cliente.telefono" type="tel" maxlength="20" autocomplete="off" required />
      </label>
      <label>Notas <textarea v-model="cliente.notas" maxlength="500" rows="2"></textarea></label>
      <button class="principal">Reservar</button>
    </fieldset>
  </form>
</template>

<style scoped>
.campos {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(8.5rem, 1fr));
  gap: 0.75rem;
}
.mesas {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}
.mesa {
  flex-direction: row;
  align-items: center;
  padding: 0.6rem 0.8rem;
  border: 1px solid var(--borde);
  border-radius: 6px;
  cursor: pointer;
}
.mesa:has(:checked) {
  border-color: var(--acento);
  background: var(--acento-suave);
}
.mesa small {
  color: var(--texto-suave);
}
</style>

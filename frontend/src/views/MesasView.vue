<script setup>
import { onMounted, reactive, ref, useTemplateRef } from 'vue'
import { api } from '@/api/cliente'
import { esEncargado } from '@/sesion'

const mesas = ref([])
const cargando = ref(true)
const error = ref('')
const guardando = ref(false)
const campoNombre = useTemplateRef('campoNombre')
const formulario = reactive({ id: null, nombre: '', capacidad: 4, activa: true })

async function cargar() {
  try {
    mesas.value = await api('/mesas')
  } catch (e) {
    error.value = e.message
  } finally {
    cargando.value = false
  }
}

function limpiar() {
  Object.assign(formulario, { id: null, nombre: '', capacidad: 4, activa: true })
}

function editar(mesa) {
  error.value = ''
  Object.assign(formulario, mesa)
  campoNombre.value.focus() // en el móvil el formulario puede haber quedado fuera de la vista
}

async function guardar() {
  error.value = ''
  guardando.value = true
  const { id, ...datos } = formulario
  try {
    if (id) await api(`/mesas/${id}`, { metodo: 'PUT', datos })
    else await api('/mesas', { metodo: 'POST', datos })
    limpiar()
    await cargar()
  } catch (e) {
    error.value = e.message
  } finally {
    guardando.value = false
  }
}

onMounted(cargar)
</script>

<template>
  <h1>Mesas</h1>

  <form v-if="esEncargado" class="panel" @submit.prevent="guardar">
    <fieldset :disabled="guardando">
      <legend>{{ formulario.id ? 'Editar mesa' : 'Añadir mesa' }}</legend>
      <div class="campos">
        <label>
          Nombre
          <input ref="campoNombre" v-model="formulario.nombre" maxlength="50" required />
        </label>
        <label>
          Capacidad
          <input v-model.number="formulario.capacidad" type="number" min="1" max="100" required />
        </label>
      </div>
      <label v-if="formulario.id" class="activa">
        <input v-model="formulario.activa" type="checkbox" /> Se puede reservar
      </label>
      <div class="acciones">
        <button class="principal">{{ formulario.id ? 'Guardar' : 'Añadir' }}</button>
        <button v-if="formulario.id" type="button" @click="limpiar">Descartar</button>
      </div>
    </fieldset>
  </form>

  <p v-if="error" class="error" role="alert">{{ error }}</p>
  <p v-if="cargando" role="status">Cargando…</p>
  <p v-else-if="!mesas.length && !error" class="vacio">Todavía no hay mesas.</p>

  <ul class="lista">
    <li v-for="m in mesas" :key="m.id" class="panel mesa" :class="{ inactiva: !m.activa }">
      <span>
        <strong>{{ m.nombre }}</strong>
        <small>{{ m.capacidad }} {{ m.capacidad === 1 ? 'plaza' : 'plazas' }}{{ m.activa ? '' : ' · Desactivada' }}</small>
      </span>
      <button v-if="esEncargado" :aria-label="`Editar ${m.nombre}`" @click="editar(m)">Editar</button>
    </li>
  </ul>
</template>

<style scoped>
.campos {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 0.75rem;
}
.activa {
  flex-direction: row;
  align-items: center;
}
.acciones {
  display: flex;
  gap: 0.5rem;
}
.mesa {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
}
.mesa span {
  display: flex;
  flex-direction: column;
  min-width: 0;
  overflow-wrap: anywhere;
}
.mesa small {
  color: var(--texto-suave);
}
.inactiva {
  background: transparent;
}
</style>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { entrar } from '@/sesion'

const route = useRoute()
const router = useRouter()

const email = ref('')
const password = ref('')
const error = ref('')
const enviando = ref(false)

async function enviar() {
  error.value = ''
  enviando.value = true
  try {
    await entrar(email.value, password.value)
    await router.replace(route.query.volver ?? '/')
  } catch (e) {
    error.value = e.message
    password.value = ''
  } finally {
    enviando.value = false
  }
}
</script>

<template>
  <form class="panel acceso" @submit.prevent="enviar">
    <h1>Entrar</h1>
    <label>
      Correo
      <input v-model="email" type="email" autocomplete="username" required />
    </label>
    <label>
      Contraseña
      <input v-model="password" type="password" autocomplete="current-password" required />
    </label>
    <p v-if="error" class="error" role="alert">{{ error }}</p>
    <button class="principal" :disabled="enviando">Entrar</button>
  </form>
</template>

<style scoped>
.acceso {
  max-width: 22rem;
  margin: 2rem auto;
}
</style>

<script setup>
import { ref } from 'vue'
import { RouterLink, RouterView, useRouter } from 'vue-router'
import { salir, usuario } from '@/sesion'

const router = useRouter()
const error = ref('')

async function cerrarSesion() {
  error.value = ''
  try {
    await salir()
    await router.push({ name: 'acceso' })
  } catch (e) {
    error.value = e.message
  }
}
</script>

<template>
  <header>
    <template v-if="usuario">
      <nav aria-label="Principal">
        <RouterLink :to="{ name: 'reservas' }">Reservas</RouterLink>
        <RouterLink :to="{ name: 'mesas' }">Mesas</RouterLink>
      </nav>
      <span class="usuario">{{ usuario.nombre }}</span>
      <button @click="cerrarSesion">Salir</button>
    </template>
    <strong v-else>Reservas</strong>
  </header>
  <main>
    <p v-if="error" class="error" role="alert">{{ error }}</p>
    <RouterView />
  </main>
</template>

<style scoped>
header {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  min-height: 2.75rem;
  padding: 0.5rem max(1rem, calc((100% - 42rem) / 2));
  background: var(--panel);
  border-bottom: 1px solid var(--borde);
}
nav {
  display: flex;
  gap: 1rem;
  margin-right: auto;
}
nav a {
  padding: 0.6rem 0;
  color: inherit;
  text-decoration: none;
}
nav a.router-link-exact-active {
  font-weight: 600;
  box-shadow: inset 0 -2px var(--acento);
}
.usuario {
  overflow: hidden;
  color: var(--texto-suave);
  text-overflow: ellipsis;
  white-space: nowrap;
}
main {
  max-width: 44rem;
  margin: 0 auto;
  padding: 1rem;
}
</style>

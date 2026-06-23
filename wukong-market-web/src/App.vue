<script setup>
import { RouterView } from 'vue-router'
import AppHeader from './components/AppHeader.vue'
import { useSession } from './stores/session.js'
const session = useSession()
</script>

<template>
  <AppHeader />
  <main class="main">
    <RouterView />
  </main>
  <div class="wk-toasts">
    <div v-for="t in session.toasts" :key="t.id" class="wk-toast" :class="t.kind">{{ t.message }}</div>
  </div>
</template>

<style scoped>
.main { min-height: calc(100vh - 60px); padding: 32px 0 96px; }
</style>

<script setup>
import { computed } from 'vue'
import WkIcon from './WkIcon.vue'
import { tierMeta } from '../lib/wk.js'

const props = defineProps({ tier: String, type: String, size: { type: String, default: 'sm' } })
const meta = computed(() => tierMeta(props.tier || props.type))
const icon = computed(() => ({ declarative: 'shield', connected: 'plug', sandboxed: 'sandbox' }[meta.value.code] || 'shield'))
</script>

<template>
  <span class="tier" :class="size" :style="{ color: meta.fg, background: meta.bg, borderColor: meta.border }">
    <WkIcon :name="icon" :size="size === 'lg' ? 14 : 12" />
    <span>{{ meta.code }}</span>
  </span>
</template>

<style scoped>
.tier { display: inline-flex; align-items: center; gap: 5px; font-weight: 600; border: 1px solid; border-radius: var(--wk-radius-sm); white-space: nowrap; }
.sm { font-size: 10.5px; padding: 3px 7px; }
.lg { font-size: 12px; padding: 5px 10px; }
</style>

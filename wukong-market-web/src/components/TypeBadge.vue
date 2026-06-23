<script setup>
import { computed } from 'vue'
import WkIcon from './WkIcon.vue'
import { typeLabel } from '../lib/wk.js'
const props = defineProps({ type: String })
const label = computed(() => typeLabel(props.type))
</script>

<template>
  <span class="tb"><WkIcon name="box" :size="12" /><code>{{ type }}</code><span class="cn">{{ label }}</span></span>
</template>

<style scoped>
.tb { display: inline-flex; align-items: center; gap: 5px; font-size: 10.5px; font-weight: 600; color: var(--wk-stone-700);
  background: var(--wk-stone-50); border: 1px solid var(--wk-color-border-soft); border-radius: var(--wk-radius-sm); padding: 3px 7px; white-space: nowrap; }
.tb code { font-family: var(--wk-mono); }
.cn { color: var(--wk-color-faint); }
</style>

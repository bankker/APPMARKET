<script setup>
import WkIcon from './WkIcon.vue'
// state: verified | official | failed
defineProps({ state: { type: String, default: 'verified' }, label: String })
</script>

<template>
  <span v-if="state === 'verified'" class="sig ok"><WkIcon name="shield" :size="12" />{{ label || '已签名' }}</span>
  <span v-else-if="state === 'official'" class="sig off"><WkIcon name="seal" :size="12" />官方</span>
  <span v-else class="sig fail"><WkIcon name="shieldX" :size="12" />验证失败</span>
</template>

<style scoped>
.sig { display: inline-flex; align-items: center; gap: 4px; font-size: 10.5px; font-weight: 600; border: 1px solid; border-radius: var(--wk-radius-sm); padding: 3px 7px; white-space: nowrap; }
.ok { color: #047857; background: #ECFDF5; border-color: #A7F3D0; }
.off { color: #1D4ED8; background: #EFF6FF; border-color: #BFDBFE; }
.fail { color: #DC2626; background: #FEF2F2; border-color: #FECACA; }
</style>

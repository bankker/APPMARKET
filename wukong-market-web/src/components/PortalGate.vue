<script setup>
import WkIcon from './WkIcon.vue'
defineProps({ title: String, need: String })
defineEmits(['connect'])
</script>

<template>
  <div class="gate wk-card">
    <div class="ic"><WkIcon name="lock" :size="22" /></div>
    <div class="t">需要{{ need }}凭证</div>
    <div class="m">{{ title }}需要 <code>{{ need }}</code>。点击右上角「连接」一键初始化，或在面板中粘贴已有密钥。</div>
  </div>
</template>

<style scoped>
.gate { display: flex; flex-direction: column; align-items: center; gap: 10px; padding: 56px 24px; text-align: center; }
.ic { width: 48px; height: 48px; border-radius: 12px; background: var(--wk-clay-50); color: var(--wk-color-primary); display: flex; align-items: center; justify-content: center; }
.t { font-size: 16px; font-weight: 600; }
.m { font-size: 13px; color: var(--wk-color-muted); max-width: 420px; line-height: 1.6; }
.m code { font-family: var(--wk-mono); background: var(--wk-stone-100); padding: 1px 5px; border-radius: 4px; }
</style>

<script setup>
import WkIcon from './WkIcon.vue'
// kind: loading | empty | error
defineProps({ kind: { type: String, default: 'loading' }, title: String, message: String })
</script>

<template>
  <div class="sb wk-card">
    <template v-if="kind === 'loading'">
      <span class="wk-spin" /><span class="t">加载中…</span>
    </template>
    <template v-else-if="kind === 'empty'">
      <div class="ic empty"><WkIcon name="box" :size="22" /></div>
      <div class="t">{{ title || '暂无数据' }}</div>
      <div class="m">{{ message }}</div>
    </template>
    <template v-else>
      <div class="ic err"><WkIcon name="alert" :size="22" /></div>
      <div class="t">{{ title || '出错了' }}</div>
      <div class="m">{{ message || '请重试。' }}</div>
    </template>
  </div>
</template>

<style scoped>
.sb { display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 10px; padding: 48px 24px; text-align: center; color: var(--wk-color-muted); }
.ic { width: 44px; height: 44px; border-radius: 11px; display: flex; align-items: center; justify-content: center; }
.ic.empty { background: var(--wk-stone-50); border: 1px dashed var(--wk-stone-300); color: var(--wk-color-faint); }
.ic.err { background: var(--wk-danger-bg); color: var(--wk-danger); }
.t { font-size: 14px; font-weight: 600; color: var(--wk-color-fg); }
.m { font-size: 12.5px; color: var(--wk-color-muted); max-width: 360px; }
</style>

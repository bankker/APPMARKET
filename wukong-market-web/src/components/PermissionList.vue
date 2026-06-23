<script setup>
import { computed } from 'vue'
import WkIcon from './WkIcon.vue'

const props = defineProps({
  scopes: { type: Array, default: () => [] },
  selectable: { type: Boolean, default: false },
  modelValue: { type: Array, default: () => [] },
})
const emit = defineEmits(['update:modelValue'])

// Derive a coarse level + color from the action part of module:action.
function level(scope) {
  const action = (scope.split(':')[1] || '').toLowerCase()
  if (['view', 'read', 'list', 'get'].includes(action)) return { label: '读', fg: '#047857', bg: '#ECFDF5' }
  if (['create', 'update', 'write', 'edit'].includes(action)) return { label: '写', fg: '#B45309', bg: '#FFFBEB' }
  if (['invoke', 'call', 'run'].includes(action)) return { label: '调用', fg: '#1D4ED8', bg: '#EFF6FF' }
  if (['manage', 'delete', 'admin', 'all'].includes(action)) return { label: '管理', fg: '#DC2626', bg: '#FEF2F2' }
  return { label: action || '权限', fg: '#57534E', bg: '#F7F6F4' }
}
const checked = computed(() => new Set(props.modelValue))
function toggle(scope) {
  const next = new Set(props.modelValue)
  next.has(scope) ? next.delete(scope) : next.add(scope)
  emit('update:modelValue', [...next])
}
</script>

<template>
  <div class="pl wk-card">
    <div class="ph"><span>请求的权限 requestedScopes</span><code class="ct">{{ scopes.length }} 项</code></div>
    <div v-if="!scopes.length" class="none">该插件未声明任何权限（declarative，本地生效）。</div>
    <label v-for="s in scopes" :key="s" class="row" :class="{ sel: selectable }">
      <input v-if="selectable" type="checkbox" :checked="checked.has(s)" @change="toggle(s)" />
      <div class="ic" :style="{ background: level(s).bg, color: level(s).fg }"><WkIcon name="key" :size="14" /></div>
      <div class="body">
        <div class="top"><code class="scope">{{ s }}</code><span class="lvl" :style="{ color: level(s).fg, background: level(s).bg }">{{ level(s).label }}</span></div>
        <div class="desc">{{ s.split(':')[0] }} 模块的 {{ s.split(':')[1] }} 操作（在你的实例中按管理员权限下放）。</div>
      </div>
    </label>
  </div>
</template>

<style scoped>
.pl { overflow: hidden; }
.ph { background: var(--wk-stone-50); border-bottom: 1px solid var(--wk-color-border-soft); padding: 11px 16px; font-size: 11.5px; font-weight: 600; color: var(--wk-color-muted); display: flex; justify-content: space-between; }
.ct { font-family: var(--wk-mono); color: var(--wk-info); }
.none { padding: 16px; font-size: 12.5px; color: var(--wk-color-muted); }
.row { display: flex; align-items: flex-start; gap: 12px; padding: 13px 16px; border-bottom: 1px solid var(--wk-color-border-soft); }
.row:last-child { border-bottom: none; }
.row.sel { cursor: pointer; }
.row input { margin-top: 9px; accent-color: var(--wk-color-primary); }
.ic { width: 28px; height: 28px; border-radius: 7px; flex: none; display: flex; align-items: center; justify-content: center; }
.body { flex: 1; min-width: 0; }
.top { display: flex; align-items: center; gap: 8px; }
.scope { font-family: var(--wk-mono); font-size: 12px; font-weight: 600; color: var(--wk-color-fg); }
.lvl { font-size: 10px; font-weight: 600; border-radius: 5px; padding: 1px 6px; }
.desc { font-size: 12px; color: var(--wk-color-muted); margin-top: 3px; line-height: 1.45; }
</style>

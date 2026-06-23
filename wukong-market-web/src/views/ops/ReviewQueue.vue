<script setup>
import { ref, onMounted } from 'vue'
import WkIcon from '../../components/WkIcon.vue'
import StateBlock from '../../components/StateBlock.vue'
import { api } from '../../api/client.js'
import { useSession } from '../../stores/session.js'

const session = useSession()
const reviews = ref([])
const state = ref('loading')

function findings(json) { try { return JSON.parse(json || '[]') } catch { return [] } }
async function load() {
  state.value = 'loading'
  try { reviews.value = await api.adminReviews('', session.adminToken); state.value = reviews.value.length ? 'ok' : 'empty' }
  catch { state.value = 'error' }
}
async function decide(r, approve) {
  try {
    if (approve) await api.adminApprove(r.id, { reviewer: 'ops-console' }, session.adminToken)
    else await api.adminReject(r.id, { reviewer: 'ops-console' }, session.adminToken)
    session.toast(approve ? '已通过，可上架' : '已驳回', approve ? 'ok' : 'err'); load()
  } catch (e) { session.toast(e.message, 'err') }
}
onMounted(load)
</script>

<template>
  <div class="head"><h2 class="wk-h2">审核队列</h2><button class="wk-btn wk-btn-ghost sm" @click="load"><WkIcon name="refresh" :size="14" /> 刷新</button></div>
  <StateBlock v-if="state === 'loading'" kind="loading" />
  <StateBlock v-else-if="state === 'error'" kind="error" />
  <StateBlock v-else-if="state === 'empty'" kind="empty" title="队列已清空" message="没有待审核的提交。" />
  <div v-else class="list">
    <div v-for="r in reviews" :key="r.id" class="sub wk-card">
      <div class="top">
        <div>
          <div class="pid mono">{{ r.pluginId }} <span class="ver">@{{ r.version }}</span></div>
          <div class="meta">提交 #{{ r.id }} · 状态 <span class="st">{{ r.state }}</span></div>
        </div>
        <div class="acts">
          <RouterLink :to="`/ops/reviews/${r.id}`" class="wk-btn wk-btn-ghost sm"><WkIcon name="doc" :size="14" /> 详情</RouterLink>
          <button class="wk-btn wk-btn-ghost sm" @click="decide(r, false)"><WkIcon name="x" :size="14" /> 驳回</button>
          <button class="wk-btn wk-btn-declarative sm" @click="decide(r, true)"><WkIcon name="check" :size="14" /> 通过</button>
        </div>
      </div>
      <div class="lint">
        <div class="lh">自动 lint · 权限/合规</div>
        <div v-for="(f, i) in findings(r.findings)" :key="i" class="f" :class="f.severity">
          <span class="sev">{{ f.severity }}</span> {{ f.message }}
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.sm { padding: 6px 11px; font-size: 12px; }
.list { display: flex; flex-direction: column; gap: 12px; }
.sub { padding: 18px; }
.top { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; }
.pid { font-family: var(--wk-mono); font-size: 14px; font-weight: 600; }
.ver { color: var(--wk-color-faint); }
.meta { font-size: 12px; color: var(--wk-color-muted); margin-top: 4px; }
.st { color: var(--wk-warning); font-weight: 600; }
.acts { display: flex; gap: 8px; }
.lint { margin-top: 14px; background: var(--wk-stone-50); border-radius: var(--wk-radius-md); padding: 12px 14px; }
.lh { font-size: 11px; font-weight: 600; color: var(--wk-color-muted); text-transform: uppercase; letter-spacing: .04em; margin-bottom: 8px; }
.f { font-size: 12px; color: var(--wk-stone-600); padding: 3px 0; }
.f.error { color: var(--wk-danger); }
.f.warning { color: var(--wk-warning); }
.sev { font-family: var(--wk-mono); font-size: 10px; text-transform: uppercase; margin-right: 6px; opacity: .7; }
</style>

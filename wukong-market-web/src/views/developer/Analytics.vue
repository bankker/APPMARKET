<script setup>
import { ref, onMounted } from 'vue'
import StateBlock from '../../components/StateBlock.vue'
import { api } from '../../api/client.js'
import { useSession } from '../../stores/session.js'

const session = useSession()
const rev = ref(null)
const state = ref('loading')
function money(cents, cur) { return (cur && cur !== 'MIXED' ? cur + ' ' : '') + ((cents || 0) / 100).toLocaleString() }

onMounted(async () => {
  try { rev.value = await api.devAnalytics(session.devKey); state.value = 'ok' }
  catch { state.value = 'error' }
})
</script>

<template>
  <StateBlock v-if="state === 'loading'" kind="loading" />
  <StateBlock v-else-if="state === 'error'" kind="error" />
  <template v-else>
    <div class="kpis">
      <div class="kpi wk-card"><div class="lab">总安装量</div><div class="num">{{ rev.installs }}</div></div>
      <div class="kpi wk-card"><div class="lab">毛收入 gross</div><div class="num">{{ money(rev.grossCents, rev.currency) }}</div></div>
      <div class="kpi wk-card"><div class="lab">分成净额 net · {{ Math.round(rev.share * 100) }}%</div><div class="num" style="color:var(--wk-success)">{{ money(rev.netCents, rev.currency) }}</div></div>
      <div class="kpi wk-card"><div class="lab">待结算余额</div><div class="num">{{ money(rev.balanceCents, rev.currency) }}</div></div>
    </div>
    <div class="note wk-card">
      已结算 {{ money(rev.paidOutCents, rev.currency) }} · 分成比例 {{ Math.round(rev.share * 100) }}% · 结算币种
      <code class="mono">{{ rev.currency || '—' }}</code>。运营在审核台为开发者打款，余额 = 净额 − 已结算。
    </div>
  </template>
</template>

<style scoped>
.kpis { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; margin-bottom: 16px; }
.kpi { padding: 18px 20px; }
.lab { font-size: 12px; color: var(--wk-color-muted); margin-bottom: 10px; }
.num { font-size: 26px; font-weight: 700; letter-spacing: -.02em; }
.note { padding: 16px 18px; font-size: 12.5px; color: var(--wk-color-muted); line-height: 1.6; }
.note code { color: var(--wk-color-fg); background: var(--wk-stone-100); padding: 1px 5px; border-radius: 4px; }
@media (max-width: 1000px) { .kpis { grid-template-columns: repeat(2, 1fr); } }
</style>

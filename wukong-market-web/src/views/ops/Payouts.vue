<script setup>
import { ref } from 'vue'
import WkIcon from '../../components/WkIcon.vue'
import { api } from '../../api/client.js'
import { useSession } from '../../stores/session.js'

const session = useSession()
const devId = ref(session.devId || 'dev_console')
const rev = ref(null)
const amount = ref('')
const note = ref('monthly payout')
function money(c, cur) { return (cur && cur !== 'MIXED' ? cur + ' ' : '') + ((c || 0) / 100).toLocaleString() }

async function lookup() {
  try { rev.value = await api.adminRevenue(devId.value, session.adminToken) }
  catch (e) { rev.value = null; session.toast(e.message, 'err') }
}
async function pay() {
  try {
    const cents = Math.round(parseFloat(amount.value) * 100)
    await api.adminPayout(devId.value, { amountCents: cents, currency: rev.value?.currency, note: note.value }, session.adminToken)
    session.toast('已记录打款', 'ok'); amount.value = ''; lookup()
  } catch (e) { session.toast(e.message, 'err') }
}
</script>

<template>
  <div class="lookup wk-card">
    <label class="wk-label">开发者 ID</label>
    <div class="row"><input class="wk-input mono" v-model="devId" placeholder="dev_console" /><button class="wk-btn wk-btn-dark" @click="lookup"><WkIcon name="chart" :size="15" /> 查询收入</button></div>
  </div>

  <div v-if="rev" class="rev">
    <div class="kpis">
      <div class="kpi wk-card"><div class="lab">毛收入</div><div class="num">{{ money(rev.grossCents, rev.currency) }}</div></div>
      <div class="kpi wk-card"><div class="lab">净额 · {{ Math.round(rev.share * 100) }}%</div><div class="num" style="color:var(--wk-success)">{{ money(rev.netCents, rev.currency) }}</div></div>
      <div class="kpi wk-card"><div class="lab">已结算</div><div class="num">{{ money(rev.paidOutCents, rev.currency) }}</div></div>
      <div class="kpi wk-card"><div class="lab">待结算余额</div><div class="num">{{ money(rev.balanceCents, rev.currency) }}</div></div>
    </div>
    <div class="pay wk-card">
      <div class="wk-overline">记录打款</div>
      <div class="row" style="margin-top:12px">
        <input class="wk-input" v-model="amount" type="number" step="0.01" placeholder="金额（元）" />
        <input class="wk-input" v-model="note" placeholder="备注" />
        <button class="wk-btn wk-btn-primary" :disabled="!amount" @click="pay">打款</button>
      </div>
      <div class="cur mono">结算币种 {{ rev.currency || '—' }}（与毛收入币种一致，否则拒绝）</div>
    </div>
  </div>
</template>

<style scoped>
.lookup { padding: 18px; margin-bottom: 16px; }
.row { display: flex; gap: 10px; }
.row .wk-input { flex: 1; }
.kpis { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; margin-bottom: 16px; }
.kpi { padding: 18px 20px; }
.lab { font-size: 12px; color: var(--wk-color-muted); margin-bottom: 10px; }
.num { font-size: 24px; font-weight: 700; letter-spacing: -.02em; }
.pay { padding: 18px; }
.cur { font-size: 11px; color: var(--wk-color-faint); margin-top: 10px; }
@media (max-width: 1000px) { .kpis { grid-template-columns: repeat(2, 1fr); } }
</style>

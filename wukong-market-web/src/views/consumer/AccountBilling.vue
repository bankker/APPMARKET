<script setup>
import { ref, onMounted } from 'vue'
import WkIcon from '../../components/WkIcon.vue'
import StateBlock from '../../components/StateBlock.vue'
import PortalGate from '../../components/PortalGate.vue'
import { api } from '../../api/client.js'
import { useSession } from '../../stores/session.js'

const session = useSession()
const data = ref(null)
const state = ref('loading')
const LIC = { active: { t: '生效中', c: 'var(--wk-success)', bg: 'var(--wk-success-bg)' }, expired: { t: '已过期', c: 'var(--wk-warning)', bg: 'var(--wk-warning-bg)' }, revoked: { t: '已撤销', c: 'var(--wk-danger)', bg: 'var(--wk-danger-bg)' } }
function money(c, cur) { return (cur ? cur + ' ' : '') + ((c || 0) / 100).toLocaleString() }
function date(s) { return s ? new Date(s).toLocaleDateString() : '—' }

onMounted(async () => {
  if (!session.hasInstance) { state.value = 'gate'; return }
  try { data.value = await api.accountBilling(session.instanceKey); state.value = 'ok' }
  catch { state.value = 'error' }
})
</script>

<template>
  <div class="wk-container">
    <div class="head">
      <div><div class="wk-overline" style="color:var(--wk-clay-600)">消费者 · 账户与计费</div><h1 class="wk-h1" style="margin-top:8px">账户与计费</h1></div>
      <code class="who mono">{{ session.instanceId || '未连接' }}</code>
    </div>
    <PortalGate v-if="state === 'gate'" title="账户与计费" need="wk_inst" />
    <StateBlock v-else-if="state === 'loading'" kind="loading" />
    <StateBlock v-else-if="state === 'error'" kind="error" />
    <div v-else class="cols">
      <section>
        <div class="wk-overline" style="margin-bottom:12px">许可 · Licenses & 订阅</div>
        <div v-if="!data.licenses.length" class="empty wk-card">暂无许可（免费插件无需许可）。</div>
        <div v-else class="list">
          <div v-for="l in data.licenses" :key="l.pluginId" class="lic wk-card">
            <div class="lp mono">{{ l.pluginId }}</div>
            <div class="lmeta">{{ l.hasKey ? '付费许可' : '免费' }} · 离线宽限 {{ Math.round(l.graceSeconds / 86400) }} 天</div>
            <span class="lst" :style="{ color: (LIC[l.status]||{}).c, background: (LIC[l.status]||{}).bg }">{{ (LIC[l.status]||{}).t || l.status }}</span>
          </div>
        </div>
      </section>

      <section>
        <div class="wk-overline" style="margin-bottom:12px">购买记录 · Invoices</div>
        <div v-if="!data.purchases.length" class="empty wk-card">暂无购买记录。</div>
        <div v-else class="wk-card tbl">
          <div class="tr th"><span>插件</span><span>模式</span><span>金额</span><span>日期</span></div>
          <div v-for="(p, i) in data.purchases" :key="i" class="tr">
            <code class="mono">{{ p.pluginId }}</code>
            <span>{{ p.model }}</span>
            <span class="amt">{{ money(p.amountCents, p.currency) }}</span>
            <span class="faint">{{ date(p.createdAt) }}</span>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 22px; }
.who { font-size: 12px; color: var(--wk-color-muted); background: #fff; border: 1px solid var(--wk-color-border); border-radius: var(--wk-radius-pill); padding: 6px 12px; }
.cols { display: grid; grid-template-columns: 1fr 1.2fr; gap: 24px; align-items: start; }
.empty { padding: 22px; font-size: 13px; color: var(--wk-color-muted); }
.list { display: flex; flex-direction: column; gap: 10px; }
.lic { display: flex; align-items: center; gap: 14px; padding: 14px 16px; }
.lp { font-size: 13px; font-weight: 600; flex: 1; }
.lmeta { font-size: 11.5px; color: var(--wk-color-muted); }
.lst { font-size: 11px; font-weight: 600; border-radius: var(--wk-radius-sm); padding: 3px 9px; }
.tbl { padding: 4px 16px; }
.tr { display: grid; grid-template-columns: 1.6fr .8fr .8fr .8fr; align-items: center; padding: 12px 0; border-bottom: 1px solid var(--wk-color-border-soft); font-size: 12.5px; }
.tr:last-child { border-bottom: none; }
.tr.th { font-size: 11px; font-weight: 600; color: var(--wk-color-muted); text-transform: uppercase; letter-spacing: .04em; }
.tr code { font-family: var(--wk-mono); }
.amt { font-weight: 600; }
.faint { color: var(--wk-color-faint); }
@media (max-width: 1000px) { .cols { grid-template-columns: 1fr; } }
</style>

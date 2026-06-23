<script setup>
import { ref, onMounted } from 'vue'
import { RouterLink } from 'vue-router'
import WkIcon from '../../components/WkIcon.vue'
import TypeBadge from '../../components/TypeBadge.vue'
import TrustTierBadge from '../../components/TrustTierBadge.vue'
import StateBlock from '../../components/StateBlock.vue'
import PortalGate from '../../components/PortalGate.vue'
import { api } from '../../api/client.js'
import { useSession } from '../../stores/session.js'

const session = useSession()
const installs = ref([])
const state = ref('loading')
const busy = ref('')

async function load() {
  if (!session.hasInstance) { state.value = 'gate'; return }
  state.value = 'loading'
  try { installs.value = await api.installs(session.instanceKey); state.value = installs.value.length ? 'ok' : 'empty' }
  catch { state.value = 'error' }
}
async function uninstall(p) {
  if (!confirm(`卸载 ${p.name}？将撤销已下发的 OAuth 客户端。`)) return
  busy.value = p.pluginId
  try { await api.uninstall(p.pluginId, session.instanceKey); session.toast('已卸载并撤销客户端', 'ok'); load() }
  catch (e) { session.toast(e.message, 'err') } finally { busy.value = '' }
}
onMounted(load)
</script>

<template>
  <div class="wk-container">
    <div class="head">
      <div><div class="wk-overline" style="color:var(--wk-clay-600)">消费者 · 我的实例</div><h1 class="wk-h1" style="margin-top:8px">已安装插件</h1></div>
      <code class="who mono">{{ session.instanceId || '未连接' }}</code>
    </div>
    <PortalGate v-if="state === 'gate'" title="已安装插件管理" need="wk_inst" />
    <StateBlock v-else-if="state === 'loading'" kind="loading" />
    <StateBlock v-else-if="state === 'error'" kind="error" />
    <StateBlock v-else-if="state === 'empty'" kind="empty" title="还没有安装插件" message="去市场挑选并安装适合你团队的扩展。" />
    <div v-else class="list">
      <div v-for="p in installs" :key="p.pluginId" class="item wk-card">
        <div class="icon" :style="{ background: `var(--wk-tier-${p.trustTier || 'connected'}-fg)` }">{{ (p.name || '?').charAt(0) }}</div>
        <div class="info">
          <div class="nm"><RouterLink :to="`/plugins/${p.pluginId}`">{{ p.name }}</RouterLink> <code class="id">{{ p.pluginId }}</code></div>
          <div class="badges">
            <TypeBadge v-if="p.type" :type="p.type" />
            <TrustTierBadge v-if="p.trustTier" :tier="p.trustTier" />
            <span class="ver mono">v{{ p.version }}</span>
          </div>
        </div>
        <div class="cid mono" :title="p.clientId">{{ p.clientId }}</div>
        <button class="wk-btn wk-btn-ghost danger" :disabled="busy === p.pluginId" @click="uninstall(p)">
          <span v-if="busy === p.pluginId" class="wk-spin" /><WkIcon v-else name="x" :size="14" /> 卸载
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 22px; }
.who { font-size: 12px; color: var(--wk-color-muted); background: #fff; border: 1px solid var(--wk-color-border); border-radius: var(--wk-radius-pill); padding: 6px 12px; }
.list { display: flex; flex-direction: column; gap: 10px; }
.item { display: flex; align-items: center; gap: 16px; padding: 14px 18px; }
.icon { width: 42px; height: 42px; border-radius: 10px; flex: none; display: flex; align-items: center; justify-content: center; color: #fff; font-weight: 700; font-size: 17px; opacity: .92; }
.info { flex: 1; min-width: 0; }
.nm { font-size: 14.5px; font-weight: 600; display: flex; align-items: center; gap: 8px; }
.id { font-family: var(--wk-mono); font-size: 11px; color: var(--wk-color-faint); font-weight: 400; }
.badges { display: flex; gap: 6px; margin-top: 7px; align-items: center; }
.ver { font-size: 11px; color: var(--wk-color-muted); background: var(--wk-stone-50); border: 1px solid var(--wk-color-border); border-radius: var(--wk-radius-sm); padding: 2px 7px; }
.cid { font-size: 11px; color: var(--wk-color-faint); max-width: 200px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.danger { color: var(--wk-danger); }
.danger:hover:not(:disabled) { background: var(--wk-danger-bg); border-color: #FECACA; }
</style>

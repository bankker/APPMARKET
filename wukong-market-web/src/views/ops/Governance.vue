<script setup>
import { ref } from 'vue'
import WkIcon from '../../components/WkIcon.vue'
import { api } from '../../api/client.js'
import { useSession } from '../../stores/session.js'

const session = useSession()
const pluginId = ref('')
const status = ref('suspended')
const lic = ref({ instanceId: '', pluginId: '', status: 'revoked' })

async function setStatus() {
  try { await api.adminSetPluginStatus(pluginId.value, status.value, session.adminToken); session.toast(`已将 ${pluginId.value} 置为 ${status.value}`, 'ok') }
  catch (e) { session.toast(e.message, 'err') }
}
async function setLicense() {
  try { await api.adminLicenseStatus({ ...lic.value }, session.adminToken); session.toast(`许可已置为 ${lic.value.status}`, 'ok') }
  catch (e) { session.toast(e.message, 'err') }
}
</script>

<template>
  <div class="grid">
    <div class="wk-card card">
      <div class="wk-overline">上下架治理 · 插件状态</div>
      <p class="hint">运营可强制设置插件目录状态：暂停（移出目录）、下架或重新上架。已驳回/未审核的版本永不进入分发。</p>
      <label class="wk-label">pluginId</label>
      <input class="wk-input mono" v-model="pluginId" placeholder="acme.invoice-sync" />
      <label class="wk-label" style="margin-top:12px">目标状态</label>
      <select class="wk-select" v-model="status">
        <option value="published">published 上架</option>
        <option value="unlisted">unlisted 下架</option>
        <option value="suspended">suspended 暂停</option>
      </select>
      <button class="wk-btn wk-btn-dark act" :disabled="!pluginId" @click="setStatus"><WkIcon name="cog" :size="15" /> 应用状态</button>
    </div>

    <div class="wk-card card">
      <div class="wk-overline">许可治理 · License 杀开关 (§6)</div>
      <p class="hint">撤销或过期某实例的付费许可；下一次心跳即对该实例禁用插件（active|expired|revoked）。</p>
      <label class="wk-label">instanceId</label>
      <input class="wk-input mono" v-model="lic.instanceId" placeholder="inst_console" />
      <label class="wk-label" style="margin-top:12px">pluginId</label>
      <input class="wk-input mono" v-model="lic.pluginId" placeholder="acme.invoice-sync" />
      <label class="wk-label" style="margin-top:12px">状态</label>
      <select class="wk-select" v-model="lic.status">
        <option value="active">active 恢复</option>
        <option value="expired">expired 过期</option>
        <option value="revoked">revoked 撤销</option>
      </select>
      <button class="wk-btn wk-btn-dark act" :disabled="!lic.instanceId || !lic.pluginId" @click="setLicense"><WkIcon name="lock" :size="15" /> 应用许可状态</button>
    </div>
  </div>
</template>

<style scoped>
.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
.card { padding: 20px; }
.hint { font-size: 12px; color: var(--wk-color-muted); line-height: 1.6; margin: 8px 0 16px; }
.act { width: 100%; margin-top: 16px; }
@media (max-width: 900px) { .grid { grid-template-columns: 1fr; } }
</style>

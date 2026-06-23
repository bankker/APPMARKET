<script setup>
import { ref } from 'vue'
import WkIcon from './WkIcon.vue'
import { api } from '../api/client.js'
import { useSession } from '../stores/session.js'

const emit = defineEmits(['close'])
const session = useSession()
const admin = ref(session.adminToken || 'dev-admin-token')
const busy = ref(false)

async function bootstrap() {
  busy.value = true
  try {
    session.setAdmin(admin.value)
    // Register (or reuse) a console developer + instance, capturing their one-time keys.
    let devKey, devId = 'dev_console'
    try {
      const d = await api.adminRegisterDeveloper({ id: devId, name: 'Console Developer', verified: true }, admin.value)
      devKey = d.firstKey.plaintext
    } catch (e) {
      if (e.code !== 'conflict') throw e
      session.toast('开发者已存在，请用已有 wk_pub key 或换一个 ID', 'err')
    }
    if (devKey) session.setDev(devKey, devId)

    let instKey, instId = 'inst_console'
    try {
      const i = await api.adminRegisterInstance({ id: instId, name: 'Console Instance', baseUrl: 'https://console.local' }, admin.value)
      instKey = i.firstKey.plaintext
    } catch (e) {
      if (e.code !== 'conflict') throw e
      session.toast('实例已存在，请用已有 wk_inst key', 'err')
    }
    if (instKey) session.setInstance(instKey, instId)

    session.toast('已连接：admin' + (devKey ? ' · dev' : '') + (instKey ? ' · instance' : ''), 'ok')
    if (devKey || instKey) emit('close')
  } catch (e) {
    session.toast('连接失败：' + e.message, 'err')
  } finally {
    busy.value = false
  }
}

function saveManual() {
  session.setAdmin(admin.value)
  session.persist()
  session.toast('已保存凭证', 'ok')
  emit('close')
}
</script>

<template>
  <div class="overlay" @click.self="emit('close')">
    <div class="modal wk-card">
      <div class="top">
        <div>
          <div class="wk-overline">连接到 WukongMarket</div>
          <h3 class="wk-h3" style="margin-top:4px">凭证 · 三重边界</h3>
        </div>
        <button class="x" @click="emit('close')"><WkIcon name="x" :size="18" /></button>
      </div>
      <p class="hint">这是按 API key 鉴权的控制台。粘贴运营 admin token，一键初始化一个开发者 + 实例（自动领取
        <code>wk_pub</code> / <code>wk_inst</code> 一次性密钥），即可贯通开发者门户、运营审核与安装流程。</p>

      <label class="wk-label">运营 Admin Token</label>
      <input class="wk-input" v-model="admin" placeholder="dev-admin-token" />

      <div class="state">
        <div class="row"><span class="dot" :class="{ on: session.hasAdmin }" /> admin <code class="mono">{{ session.hasAdmin ? '已设置' : '未设置' }}</code></div>
        <div class="row"><span class="dot" :class="{ on: session.hasDev }" /> developer <code class="mono">{{ session.devId || '—' }}</code></div>
        <div class="row"><span class="dot" :class="{ on: session.hasInstance }" /> instance <code class="mono">{{ session.instanceId || '—' }}</code></div>
      </div>

      <div class="actions">
        <button class="wk-btn wk-btn-ghost" @click="saveManual">仅保存 token</button>
        <button class="wk-btn wk-btn-primary" :disabled="busy" @click="bootstrap">
          <span v-if="busy" class="wk-spin" /> {{ busy ? '初始化…' : '一键初始化' }}
        </button>
      </div>
      <button v-if="session.hasAdmin" class="clear" @click="session.clear(); session.toast('已清除凭证')">清除全部凭证</button>
    </div>
  </div>
</template>

<style scoped>
.overlay { position: fixed; inset: 0; background: rgba(28,25,23,.42); display: flex; align-items: center; justify-content: center; z-index: 100; padding: 20px; }
.modal { width: 480px; max-width: 100%; padding: 24px; box-shadow: var(--wk-shadow-lg); }
.top { display: flex; align-items: flex-start; justify-content: space-between; margin-bottom: 14px; }
.x { background: none; border: none; color: var(--wk-color-faint); display: inline-flex; }
.hint { font-size: 12.5px; line-height: 1.6; color: var(--wk-color-muted); margin: 0 0 18px; }
.hint code { font-family: var(--wk-mono); font-size: 11.5px; background: var(--wk-stone-100); padding: 1px 5px; border-radius: 4px; }
.state { display: flex; flex-direction: column; gap: 8px; margin: 16px 0; padding: 14px; background: var(--wk-stone-50); border-radius: var(--wk-radius-md); }
.row { display: flex; align-items: center; gap: 8px; font-size: 12.5px; color: var(--wk-stone-600); }
.row code { font-family: var(--wk-mono); font-size: 11.5px; color: var(--wk-stone-500); }
.dot { width: 7px; height: 7px; border-radius: 50%; background: var(--wk-stone-300); }
.dot.on { background: var(--wk-success); }
.actions { display: flex; justify-content: flex-end; gap: 10px; }
.clear { margin-top: 14px; background: none; border: none; color: var(--wk-danger); font-size: 12px; font-weight: 600; }
</style>

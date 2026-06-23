<script setup>
import { ref, onMounted } from 'vue'
import WkIcon from '../../components/WkIcon.vue'
import StateBlock from '../../components/StateBlock.vue'
import { api } from '../../api/client.js'
import { useSession } from '../../stores/session.js'

const session = useSession()
const keys = ref([])
const state = ref('loading')
const fresh = ref(null)
const name = ref('CI 发布密钥')

async function load() {
  try { keys.value = await api.devKeys(session.devKey); state.value = 'ok' } catch { state.value = 'error' }
}
async function create() {
  try { fresh.value = await api.devCreateKey(name.value, session.devKey); session.toast('已生成新 Key（仅显示一次）', 'ok'); load() }
  catch (e) { session.toast(e.message, 'err') }
}
function copy(t) { navigator.clipboard?.writeText(t); session.toast('已复制') }
onMounted(load)
</script>

<template>
  <div class="head"><h2 class="wk-h2">API Key</h2></div>
  <p class="lead">用于发布 CLI、CI 自动上传与签名。Key 仅在创建时完整显示一次，请妥善保存。
    <b>仅用于开发者发布流程，无法访问任何 CRM 实例数据</b>——实例访问令牌由各实例独立签发。</p>

  <div class="create wk-card">
    <input class="wk-input" v-model="name" placeholder="密钥名称" />
    <button class="wk-btn wk-btn-dark" @click="create"><WkIcon name="key" :size="15" /> 生成新 Key</button>
  </div>

  <div v-if="fresh" class="fresh wk-card">
    <div class="fl"><WkIcon name="key" :size="15" /> 新密钥（仅此一次）</div>
    <div class="ft"><code class="mono">{{ fresh.plaintext }}</code><button class="wk-btn wk-btn-ghost sm" @click="copy(fresh.plaintext)">复制</button></div>
    <div class="scope mono">scope: {{ fresh.scopes }}</div>
  </div>

  <StateBlock v-if="state === 'loading'" kind="loading" />
  <StateBlock v-else-if="state === 'error'" kind="error" />
  <div v-else class="list">
    <div v-for="k in keys" :key="k.id" class="row wk-card">
      <div class="ki"><WkIcon name="key" :size="15" /></div>
      <div class="kn"><div class="knm">{{ k.name }}</div><code class="mono mask">{{ k.masked }}</code></div>
      <div class="ks mono">{{ k.scopes }}</div>
      <span class="status" :class="{ rev: k.revoked }">{{ k.revoked ? '已撤销' : '有效' }}</span>
    </div>
    <StateBlock v-if="!keys.length" kind="empty" title="还没有密钥" message="生成一个用于 CI 发布。" />
  </div>
</template>

<style scoped>
.head { margin-bottom: 6px; }
.lead { font-size: 12.5px; color: var(--wk-color-muted); line-height: 1.6; max-width: 720px; margin: 0 0 18px; }
.create { display: flex; gap: 10px; padding: 14px; margin-bottom: 16px; }
.create .wk-input { flex: 1; }
.fresh { padding: 16px 18px; margin-bottom: 16px; border-color: #FDE68A; background: #FFFBEB; }
.fl { display: flex; align-items: center; gap: 7px; font-size: 12.5px; font-weight: 600; color: #92400E; margin-bottom: 10px; }
.ft { display: flex; align-items: center; gap: 10px; }
.ft code { font-family: var(--wk-mono); font-size: 12.5px; background: #fff; border: 1px solid #FDE68A; border-radius: 6px; padding: 8px 12px; flex: 1; word-break: break-all; }
.scope { font-size: 11px; color: #B45309; margin-top: 8px; }
.list { display: flex; flex-direction: column; gap: 8px; }
.row { display: flex; align-items: center; gap: 14px; padding: 14px 16px; }
.ki { width: 30px; height: 30px; border-radius: 8px; background: var(--wk-stone-50); border: 1px solid var(--wk-color-border); display: flex; align-items: center; justify-content: center; color: var(--wk-stone-600); }
.kn { flex: 1; }
.knm { font-size: 13.5px; font-weight: 600; }
.mask { font-size: 11.5px; color: var(--wk-color-faint); }
.ks { font-size: 11.5px; color: var(--wk-color-muted); }
.status { font-size: 11px; font-weight: 600; color: var(--wk-success); background: var(--wk-success-bg); border-radius: var(--wk-radius-sm); padding: 3px 8px; }
.status.rev { color: var(--wk-danger); background: var(--wk-danger-bg); }
.sm { padding: 6px 11px; font-size: 12px; }
</style>

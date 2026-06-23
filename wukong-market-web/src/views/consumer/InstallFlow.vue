<script setup>
import { ref, onMounted, computed } from 'vue'
import { RouterLink } from 'vue-router'
import WkIcon from '../../components/WkIcon.vue'
import TrustTierBadge from '../../components/TrustTierBadge.vue'
import PermissionList from '../../components/PermissionList.vue'
import StateBlock from '../../components/StateBlock.vue'
import { api } from '../../api/client.js'
import { tierMeta, shortHash } from '../../lib/wk.js'
import { useSession } from '../../stores/session.js'

const props = defineProps({ id: String })
const session = useSession()
const detail = ref(null)
const state = ref('loading')
const granted = ref([])
const busy = ref(false)
const bundle = ref(null)
const heartbeat = ref(null)

const tier = computed(() => detail.value ? tierMeta(detail.value.trustTier || detail.value.type) : tierMeta('connected'))
const scopes = computed(() => detail.value?.requestedScopes || [])
const tierCode = computed(() => tier.value.code)
const canInstall = computed(() => {
  if (!session.hasInstance) return false
  if (tierCode.value === 'declarative') return true
  return scopes.value.length === 0 || granted.value.length === scopes.value.length
})

onMounted(async () => {
  try {
    detail.value = await api.plugin(props.id)
    granted.value = []
    state.value = 'ok'
  } catch (e) { state.value = e.status === 404 ? 'empty' : 'error' }
})

async function doInstall() {
  busy.value = true
  try {
    bundle.value = await api.install(props.id, { instanceId: session.instanceId, version: detail.value.latestVersion }, session.instanceKey)
    session.toast('安装包已签发，签名校验通过', 'ok')
  } catch (e) {
    session.toast('安装失败：' + e.message, 'err')
  } finally { busy.value = false }
}
async function doHeartbeat() {
  try {
    heartbeat.value = await api.heartbeat({ pluginId: props.id, version: bundle.value.version, licenseKey: bundle.value.licenseKey }, session.instanceKey)
  } catch (e) { session.toast('心跳失败：' + e.message, 'err') }
}
</script>

<template>
  <div class="wk-container narrow">
    <RouterLink :to="`/plugins/${id}`" class="back"><WkIcon name="code" :size="13" style="transform:rotate(180deg)" /> 返回详情</RouterLink>
    <StateBlock v-if="state === 'loading'" kind="loading" />
    <StateBlock v-else-if="state === 'empty'" kind="empty" title="插件不可安装" />
    <StateBlock v-else-if="state === 'error'" kind="error" />

    <template v-else-if="!bundle">
      <div class="consent wk-card" :style="{ borderColor: tier.border }">
        <div class="ch" :style="{ background: tier.bg }">
          <div class="row">
            <div class="icon" :style="{ background: '#fff', color: tier.fg, borderColor: tier.border }"><WkIcon name="shield" :size="20" /></div>
            <div>
              <div class="title">安装 {{ detail.name }}</div>
              <div class="sub">目标实例 <code class="mono">{{ session.instanceId || '未连接' }}</code> · 版本 <code class="mono">{{ detail.latestVersion }}</code></div>
            </div>
            <TrustTierBadge :tier="detail.trustTier" :type="detail.type" size="lg" />
          </div>
        </div>

        <div class="body">
          <!-- declarative -->
          <template v-if="tierCode === 'declarative'">
            <div class="line"><WkIcon name="check" :size="16" style="color:var(--wk-success)" /> 纯声明式，无外部进程。确认即在你的实例中本地生效。</div>
          </template>
          <!-- connected -->
          <template v-else-if="tierCode === 'connected'">
            <p class="lead">逐项授予权限。安装会在<b>你自己的实例</b>中注册 OAuth 客户端并下放权限——令牌由实例签发与持有，市场不持有任何访问令牌。</p>
            <PermissionList :scopes="scopes" selectable v-model="granted" />
            <div class="gp">已勾选 {{ granted.length }}/{{ scopes.length }}</div>
          </template>
          <!-- sandboxed -->
          <template v-else>
            <div class="sb">
              <WkIcon name="sandbox" :size="16" style="color:var(--wk-tier-sandboxed-fg)" />
              该插件注入 UI，在 iframe 沙盒中隔离运行，已通过最严审核。安装后将展示其 UI 介入面。
            </div>
            <PermissionList v-if="scopes.length" :scopes="scopes" selectable v-model="granted" />
          </template>

          <div v-if="!session.hasInstance" class="warn">
            <WkIcon name="alert" :size="15" /> 尚未连接实例。点击右上角「连接」一键初始化一个实例 + <code>wk_inst</code> 密钥。
          </div>

          <div class="actions">
            <RouterLink :to="`/plugins/${id}`" class="wk-btn wk-btn-ghost">取消</RouterLink>
            <button class="wk-btn" :class="tier.btn" :disabled="!canInstall || busy" @click="doInstall">
              <span v-if="busy" class="wk-spin" /> {{ busy ? '签发中…' : '确认安装' }}
            </button>
          </div>
        </div>
      </div>
    </template>

    <!-- Install bundle result -->
    <template v-else>
      <div class="done wk-card">
        <div class="okhead"><div class="okic"><WkIcon name="check" :size="22" /></div>
          <div><div class="title">已签发安装包</div><div class="sub">签名校验通过 · 实例可注册并自行签发令牌</div></div></div>
        <div class="kv">
          <div class="r"><span>plugin</span><code>{{ bundle.pluginId }}@{{ bundle.version }}</code></div>
          <div class="r"><span>client_id</span><code>{{ bundle.clientId }}</code></div>
          <div class="r"><span>client_secret</span><code class="secret">{{ bundle.clientSecret }}</code><span class="once">一次性</span></div>
          <div class="r"><span>requestedScopes</span><code>{{ (bundle.requestedScopes || []).join(', ') || '—' }}</code></div>
          <div class="r"><span>licenseKey</span><code>{{ bundle.licenseKey || '（免费 · 无需）' }}</code></div>
          <div class="r"><span>signature</span><code>{{ bundle.versionMetadata?.signature ? '已验证 ✓ · ' + (bundle.versionMetadata.signingKeyId) : '—' }}</code></div>
          <div class="r"><span>contentHash</span><code>{{ shortHash(bundle.versionMetadata?.contentHash) }}</code></div>
        </div>
        <div class="actions">
          <button class="wk-btn wk-btn-ghost" @click="doHeartbeat"><WkIcon name="refresh" :size="14" /> 许可心跳</button>
          <RouterLink to="/" class="wk-btn wk-btn-primary">完成</RouterLink>
        </div>
        <div v-if="heartbeat" class="hb" :class="{ ok: heartbeat.valid }">
          许可心跳：<b>{{ heartbeat.status }}</b> · valid={{ heartbeat.valid }} · 离线宽限 {{ Math.round(heartbeat.graceSeconds / 86400) }} 天
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.narrow { max-width: 760px; }
.back { display: inline-flex; align-items: center; gap: 6px; font-size: 13px; color: var(--wk-color-muted); margin-bottom: 18px; }
.consent { overflow: hidden; border-width: 1.5px; }
.ch { padding: 20px 22px; }
.row { display: flex; align-items: center; gap: 14px; }
.icon { width: 44px; height: 44px; border-radius: 11px; border: 1px solid; display: flex; align-items: center; justify-content: center; flex: none; }
.title { font-size: 17px; font-weight: 700; }
.sub { font-size: 12.5px; color: var(--wk-color-muted); margin-top: 2px; }
.sub code { font-family: var(--wk-mono); }
.body { padding: 22px; }
.lead { font-size: 13.5px; line-height: 1.6; color: var(--wk-stone-700); margin: 0 0 16px; }
.line { display: flex; align-items: center; gap: 8px; font-size: 14px; color: var(--wk-stone-700); }
.sb { display: flex; gap: 10px; align-items: flex-start; font-size: 13px; line-height: 1.55; color: var(--wk-stone-700); background: var(--wk-tier-sandboxed-bg); border: 1px solid var(--wk-tier-sandboxed-border); border-radius: var(--wk-radius-md); padding: 14px; margin-bottom: 16px; }
.gp { font-size: 12px; color: var(--wk-color-faint); margin-top: 10px; }
.warn { display: flex; align-items: center; gap: 8px; font-size: 12.5px; color: #92400E; background: #FFFBEB; border: 1px solid #FDE68A; border-radius: var(--wk-radius-md); padding: 12px 14px; margin-top: 18px; }
.warn code { font-family: var(--wk-mono); background: #FEF3C7; padding: 1px 5px; border-radius: 4px; }
.actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 22px; }
.done { padding: 28px; }
.okhead { display: flex; align-items: center; gap: 14px; margin-bottom: 22px; }
.okic { width: 46px; height: 46px; border-radius: 12px; background: var(--wk-success-bg); color: var(--wk-success); display: flex; align-items: center; justify-content: center; }
.kv { background: var(--wk-stone-50); border-radius: var(--wk-radius-md); padding: 4px 16px; }
.r { display: flex; align-items: center; gap: 12px; padding: 11px 0; border-bottom: 1px solid var(--wk-color-border-soft); font-size: 12.5px; }
.r:last-child { border-bottom: none; }
.r span { width: 130px; flex: none; color: var(--wk-color-muted); }
.r code { font-family: var(--wk-mono); color: var(--wk-color-fg); word-break: break-all; }
.r .secret { color: var(--wk-clay-700); }
.once { font-size: 9.5px; font-weight: 600; color: #B45309; background: #FFFBEB; border: 1px solid #FDE68A; border-radius: 5px; padding: 1px 6px; }
.hb { margin-top: 16px; font-size: 12.5px; color: var(--wk-stone-600); background: var(--wk-stone-50); border-radius: var(--wk-radius-md); padding: 12px 14px; }
.hb.ok { color: #065F46; background: var(--wk-success-bg); }
</style>

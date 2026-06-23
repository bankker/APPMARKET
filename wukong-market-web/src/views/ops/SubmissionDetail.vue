<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, RouterLink } from 'vue-router'
import WkIcon from '../../components/WkIcon.vue'
import TypeBadge from '../../components/TypeBadge.vue'
import TrustTierBadge from '../../components/TrustTierBadge.vue'
import PermissionList from '../../components/PermissionList.vue'
import StateBlock from '../../components/StateBlock.vue'
import { api } from '../../api/client.js'
import { useSession } from '../../stores/session.js'
import { shortHash } from '../../lib/wk.js'

const props = defineProps({ id: String })
const router = useRouter()
const session = useSession()
const d = ref(null)
const state = ref('loading')

function findings(json) { try { return JSON.parse(json || '[]') } catch { return [] } }
function pretty(json) { try { return JSON.stringify(JSON.parse(json), null, 2) } catch { return json || '' } }

async function load() {
  try { d.value = await api.adminReviewDetail(props.id, session.adminToken); state.value = 'ok' }
  catch { state.value = 'error' }
}
async function decide(approve) {
  try {
    if (approve) await api.adminApprove(props.id, { reviewer: 'ops-console' }, session.adminToken)
    else await api.adminReject(props.id, { reviewer: 'ops-console' }, session.adminToken)
    session.toast(approve ? '已通过' : '已驳回', approve ? 'ok' : 'err'); router.push('/ops')
  } catch (e) { session.toast(e.message, 'err') }
}
onMounted(load)
</script>

<template>
  <RouterLink to="/ops" class="back"><WkIcon name="code" :size="13" style="transform:rotate(180deg)" /> 返回队列</RouterLink>
  <StateBlock v-if="state === 'loading'" kind="loading" />
  <StateBlock v-else-if="state === 'error'" kind="error" />
  <div v-else class="detail">
    <div class="head wk-card">
      <div>
        <div class="pid mono">{{ d.pluginId }} <span class="ver">@{{ d.version }}</span></div>
        <div class="badges">
          <TypeBadge v-if="d.type" :type="d.type" />
          <TrustTierBadge v-if="d.trustTier" :tier="d.trustTier" />
          <span class="st">{{ d.state }}</span>
        </div>
      </div>
      <div class="acts">
        <button class="wk-btn wk-btn-ghost" @click="decide(false)"><WkIcon name="x" :size="14" /> 驳回</button>
        <button class="wk-btn wk-btn-declarative" @click="decide(true)"><WkIcon name="check" :size="14" /> 通过</button>
      </div>
    </div>

    <div class="cols">
      <div class="main">
        <section class="blk">
          <div class="wk-overline" style="margin-bottom:10px">签名 / 校验</div>
          <div class="sig wk-card mono">
            <div><span class="k">sha256</span> {{ shortHash(d.contentHash) }}</div>
            <div><span class="k">signingKeyId</span> {{ d.signingKeyId || '—' }} · {{ d.signatureAlg || '—' }}</div>
          </div>
        </section>
        <section class="blk">
          <div class="wk-overline" style="margin-bottom:10px">权限 & UI 介入审查 · requestedScopes</div>
          <PermissionList :scopes="d.requestedScopes || []" />
        </section>
        <section class="blk">
          <div class="wk-overline" style="margin-bottom:10px">manifest</div>
          <pre class="manifest wk-card">{{ pretty(d.manifestJson) }}</pre>
        </section>
      </div>
      <aside class="aside">
        <div class="wk-overline" style="margin-bottom:10px">自动 lint</div>
        <div class="lint wk-card">
          <div v-for="(f, i) in findings(d.findings)" :key="i" class="f" :class="f.severity">
            <span class="sev">{{ f.severity }}</span> {{ f.message }}
          </div>
        </div>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.back { display: inline-flex; align-items: center; gap: 6px; font-size: 13px; color: var(--wk-color-muted); margin-bottom: 16px; }
.head { display: flex; align-items: center; justify-content: space-between; padding: 18px 20px; margin-bottom: 20px; }
.pid { font-family: var(--wk-mono); font-size: 15px; font-weight: 600; }
.ver { color: var(--wk-color-faint); }
.badges { display: flex; align-items: center; gap: 7px; margin-top: 8px; }
.st { font-size: 11px; font-weight: 600; color: var(--wk-warning); background: var(--wk-warning-bg); border-radius: var(--wk-radius-sm); padding: 3px 8px; }
.acts { display: flex; gap: 8px; }
.cols { display: grid; grid-template-columns: 1fr 280px; gap: 20px; align-items: start; }
.blk { margin-bottom: 22px; }
.sig { padding: 12px 14px; font-size: 12px; color: var(--wk-stone-600); line-height: 1.9; }
.sig .k { color: var(--wk-color-faint); margin-right: 6px; }
.manifest { padding: 16px; font-family: var(--wk-mono); font-size: 11.5px; line-height: 1.6; color: var(--wk-stone-700); overflow: auto; max-height: 420px; white-space: pre-wrap; }
.lint { padding: 14px 16px; }
.f { font-size: 12px; color: var(--wk-stone-600); padding: 4px 0; }
.f.error { color: var(--wk-danger); }
.f.warning { color: var(--wk-warning); }
.sev { font-family: var(--wk-mono); font-size: 10px; text-transform: uppercase; margin-right: 6px; opacity: .7; }
@media (max-width: 1000px) { .cols { grid-template-columns: 1fr; } }
</style>

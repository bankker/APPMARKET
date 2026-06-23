<script setup>
import { ref, onMounted } from 'vue'
import WkIcon from '../../components/WkIcon.vue'
import StateBlock from '../../components/StateBlock.vue'
import { api } from '../../api/client.js'
import { useSession } from '../../stores/session.js'
import { shortHash } from '../../lib/wk.js'

const session = useSession()
const groups = ref([])
const state = ref('loading')
const REVIEW = { pending: { t: '待审核', c: 'var(--wk-warning)', bg: 'var(--wk-warning-bg)' }, approved: { t: '已通过', c: 'var(--wk-success)', bg: 'var(--wk-success-bg)' }, rejected: { t: '已驳回', c: 'var(--wk-danger)', bg: 'var(--wk-danger-bg)' } }
function date(s) { return s ? new Date(s).toLocaleDateString() : '—' }

onMounted(async () => {
  try {
    const plugins = await api.devPlugins(session.devKey)
    groups.value = await Promise.all(plugins.map(async (p) => ({ plugin: p, versions: await api.devVersions(p.pluginId, session.devKey).catch(() => []) })))
    state.value = plugins.length ? 'ok' : 'empty'
  } catch { state.value = 'error' }
})
</script>

<template>
  <div class="head"><h2 class="wk-h2">版本管理 · 不可变 · 已签名</h2></div>
  <StateBlock v-if="state === 'loading'" kind="loading" />
  <StateBlock v-else-if="state === 'error'" kind="error" />
  <StateBlock v-else-if="state === 'empty'" kind="empty" title="还没有插件" message="先在发布向导发布一个版本。" />
  <div v-else class="groups">
    <div v-for="g in groups" :key="g.plugin.pluginId" class="grp wk-card">
      <div class="gh">
        <div class="gn">{{ g.plugin.name }} <code class="id">{{ g.plugin.pluginId }}</code></div>
        <div class="cur">当前 <code>{{ g.plugin.latestVersion || '—' }}</code></div>
      </div>
      <div v-if="!g.versions.length" class="none">尚无版本。</div>
      <div v-else class="timeline">
        <div v-for="(v, i) in g.versions" :key="v.version" class="tl">
          <div class="rail"><span class="dot" :class="{ cur: v.version === g.plugin.latestVersion }" /><span v-if="i < g.versions.length - 1" class="line" /></div>
          <div class="body">
            <div class="row">
              <code class="ver">{{ v.version }}</code>
              <span class="rev" :style="{ color: (REVIEW[v.reviewState]||{}).c, background: (REVIEW[v.reviewState]||{}).bg }">{{ (REVIEW[v.reviewState]||{}).t || v.reviewState }}</span>
              <span v-if="v.signed" class="sig"><WkIcon name="shield" :size="11" />已签名</span>
            </div>
            <div class="meta">{{ date(v.publishedAt) }} · {{ v.sizeBytes }} bytes</div>
            <div class="sha mono">sha256 {{ shortHash(v.contentHash) }} <template v-if="v.signingKeyId">· {{ v.signingKeyId }} · {{ v.signatureAlg }}</template></div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.head { margin-bottom: 16px; }
.groups { display: flex; flex-direction: column; gap: 16px; }
.grp { padding: 18px 20px; }
.gh { display: flex; align-items: baseline; justify-content: space-between; margin-bottom: 14px; }
.gn { font-size: 15px; font-weight: 600; }
.id { font-family: var(--wk-mono); font-size: 11px; color: var(--wk-color-faint); font-weight: 400; }
.cur { font-size: 12px; color: var(--wk-color-muted); }
.cur code { font-family: var(--wk-mono); color: var(--wk-color-fg); }
.none { font-size: 12.5px; color: var(--wk-color-muted); }
.tl { display: flex; gap: 12px; }
.rail { display: flex; flex-direction: column; align-items: center; flex: none; }
.dot { width: 10px; height: 10px; border-radius: 50%; background: var(--wk-stone-300); border: 2px solid var(--wk-stone-200); margin-top: 4px; }
.dot.cur { background: var(--wk-success); border-color: var(--wk-tier-declarative-border); }
.line { width: 2px; flex: 1; background: var(--wk-color-border-soft); min-height: 28px; }
.body { padding-bottom: 18px; }
.row { display: flex; align-items: center; gap: 8px; }
.ver { font-family: var(--wk-mono); font-size: 13px; font-weight: 600; }
.rev { font-size: 10px; font-weight: 600; border-radius: 5px; padding: 1px 7px; }
.sig { display: inline-flex; align-items: center; gap: 3px; font-size: 10px; font-weight: 600; color: #047857; background: #ECFDF5; border: 1px solid #A7F3D0; border-radius: 5px; padding: 1px 6px; }
.meta { font-size: 11.5px; color: var(--wk-color-faint); margin: 4px 0; }
.sha { font-size: 10.5px; color: var(--wk-color-faint); }
</style>

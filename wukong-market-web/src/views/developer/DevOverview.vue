<script setup>
import { ref, onMounted } from 'vue'
import { RouterLink } from 'vue-router'
import WkIcon from '../../components/WkIcon.vue'
import TypeBadge from '../../components/TypeBadge.vue'
import TrustTierBadge from '../../components/TrustTierBadge.vue'
import StateBlock from '../../components/StateBlock.vue'
import { api } from '../../api/client.js'
import { useSession } from '../../stores/session.js'
import { formatCount } from '../../lib/wk.js'

const session = useSession()
const plugins = ref([])
const state = ref('loading')

const STATUS = { draft: { t: '草稿', c: 'var(--wk-stone-500)' }, published: { t: '已上架', c: 'var(--wk-success)' }, unlisted: { t: '已下架', c: 'var(--wk-stone-500)' }, suspended: { t: '已暂停', c: 'var(--wk-danger)' } }
const REVIEW = { draft: '未提交', submitted: '待审核', in_review: '审核中', approved: '已通过', rejected: '已驳回' }

async function load() {
  state.value = 'loading'
  try { plugins.value = await api.devPlugins(session.devKey); state.value = plugins.value.length ? 'ok' : 'empty' }
  catch { state.value = 'error' }
}
async function toggleList(p) {
  try {
    await api.devSetListed(p.pluginId, p.status !== 'published', session.devKey)
    session.toast(p.status !== 'published' ? '已上架' : '已下架', 'ok'); load()
  } catch (e) { session.toast(e.message, 'err') }
}
onMounted(load)
</script>

<template>
  <div class="head">
    <h2 class="wk-h2">我的插件</h2>
    <RouterLink to="/dev/publish" class="wk-btn wk-btn-primary"><WkIcon name="upload" :size="15" /> 发布新插件</RouterLink>
  </div>
  <StateBlock v-if="state === 'loading'" kind="loading" />
  <StateBlock v-else-if="state === 'error'" kind="error" />
  <StateBlock v-else-if="state === 'empty'" kind="empty" title="还没有插件" message="用发布向导选 type → 编辑 manifest → 上传签名版本 → 提交审核 → 上架。" />
  <div v-else class="list">
    <div v-for="p in plugins" :key="p.pluginId" class="item wk-card">
      <div class="left">
        <div class="nm">{{ p.name }} <code class="id">{{ p.pluginId }}</code></div>
        <div class="badges">
          <TypeBadge v-if="p.type" :type="p.type" />
          <TrustTierBadge v-if="p.trustTier" :tier="p.trustTier" />
          <span class="rev">{{ REVIEW[p.reviewState] || p.reviewState }}</span>
        </div>
      </div>
      <div class="mid">
        <div class="v">最新 <code>{{ p.latestVersion || '—' }}</code></div>
        <div class="v">{{ formatCount(p.installCount) }} 安装</div>
      </div>
      <div class="right">
        <span class="st" :style="{ color: (STATUS[p.status]||{}).c }">{{ (STATUS[p.status]||{}).t || p.status }}</span>
        <button class="wk-btn wk-btn-ghost sm" :disabled="p.reviewState !== 'approved' && p.status !== 'published'" @click="toggleList(p)">
          {{ p.status === 'published' ? '下架' : '上架' }}
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 18px; }
.list { display: flex; flex-direction: column; gap: 10px; }
.item { display: flex; align-items: center; gap: 20px; padding: 16px 18px; }
.left { flex: 1; min-width: 0; }
.nm { font-size: 14.5px; font-weight: 600; display: flex; align-items: center; gap: 8px; }
.id { font-family: var(--wk-mono); font-size: 11px; color: var(--wk-color-faint); font-weight: 400; }
.badges { display: flex; gap: 6px; margin-top: 8px; align-items: center; }
.rev { font-size: 10.5px; font-weight: 600; color: var(--wk-stone-600); background: var(--wk-stone-50); border: 1px solid var(--wk-color-border); border-radius: var(--wk-radius-sm); padding: 3px 8px; }
.mid { display: flex; gap: 18px; }
.v { font-size: 12px; color: var(--wk-color-muted); }
.v code { font-family: var(--wk-mono); color: var(--wk-color-fg); }
.right { display: flex; align-items: center; gap: 14px; }
.st { font-size: 12.5px; font-weight: 600; }
.sm { padding: 7px 12px; font-size: 12.5px; }
</style>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { RouterLink } from 'vue-router'
import WkIcon from '../../components/WkIcon.vue'
import TypeBadge from '../../components/TypeBadge.vue'
import TrustTierBadge from '../../components/TrustTierBadge.vue'
import SignatureBadge from '../../components/SignatureBadge.vue'
import PermissionList from '../../components/PermissionList.vue'
import StateBlock from '../../components/StateBlock.vue'
import { api } from '../../api/client.js'
import { formatPrice, formatCount, tierMeta, shortHash } from '../../lib/wk.js'

const props = defineProps({ id: String })
const detail = ref(null)
const meta = ref(null)
const state = ref('loading')
const tier = computed(() => detail.value ? tierMeta(detail.value.trustTier || detail.value.type) : tierMeta('connected'))
const price = computed(() => detail.value ? formatPrice(detail.value.pricing) : null)
const versionsDesc = computed(() => (detail.value?.versions || []).slice().reverse())

onMounted(async () => {
  try {
    detail.value = await api.plugin(props.id)
    if (detail.value.latestVersion) {
      try { meta.value = await api.version(props.id, detail.value.latestVersion) } catch { /* optional */ }
    }
    state.value = 'ok'
  } catch (e) { state.value = e.status === 404 ? 'empty' : 'error' }
})
</script>

<template>
  <div class="wk-container">
    <RouterLink to="/category" class="back"><WkIcon name="code" :size="13" style="transform:rotate(180deg)" /> 返回市场</RouterLink>
    <StateBlock v-if="state === 'loading'" kind="loading" />
    <StateBlock v-else-if="state === 'empty'" kind="empty" title="插件不存在或未上架" message="它可能尚未通过审核，或已下架。" />
    <StateBlock v-else-if="state === 'error'" kind="error" />
    <div v-else class="detail">
      <!-- Header -->
      <div class="head wk-card">
        <div class="hl">
          <div class="icon" :style="{ background: tier.fg }">{{ (detail.name || '?').charAt(0) }}</div>
          <div>
            <div class="nm">{{ detail.name }}<span v-if="detail.official" class="seal"><WkIcon name="seal" :size="16" /></span></div>
            <div class="author">{{ detail.author || detail.developerId }}</div>
            <div class="badges">
              <TypeBadge v-if="detail.type" :type="detail.type" />
              <TrustTierBadge :tier="detail.trustTier" :type="detail.type" size="lg" />
              <SignatureBadge state="verified" />
            </div>
          </div>
        </div>
        <div class="hr">
          <div class="price" :style="{ color: price.color }">{{ price.text }}</div>
          <RouterLink :to="`/install/${detail.pluginId}`" class="wk-btn" :class="tier.btn">
            <WkIcon name="shield" :size="15" /> 安装 · {{ tier.flow }}
          </RouterLink>
        </div>
      </div>

      <div class="cols">
        <div class="mainc">
          <!-- Trust banner -->
          <div class="trust" :style="{ background: tier.bg, borderColor: tier.border }">
            <div class="trow">
              <WkIcon name="shield" :size="20" :style="{ color: tier.fg }" />
              <div>
                <div class="tt" :style="{ color: tier.fg }">已验证签名 · 安装前校验</div>
                <div class="td">实例下载安装包 → 重算 sha256 → 与发布者签名比对，匹配方可安装。任何不符即拒绝。</div>
              </div>
            </div>
            <div v-if="meta" class="sig mono">
              <div><span class="k">sha256</span> {{ shortHash(meta.contentHash) }} <span v-if="meta.signature" class="ok">✓</span></div>
              <div><span class="k">signingKeyId</span> {{ meta.signingKeyId || '—' }} · {{ meta.signatureAlg || '—' }}</div>
            </div>
          </div>

          <section class="block">
            <div class="wk-overline">简介</div>
            <p class="desc">{{ detail.description || detail.summary || '暂无描述。' }}</p>
          </section>

          <section class="block">
            <div class="wk-overline" style="margin-bottom:12px">请求的权限 · module:action</div>
            <PermissionList :scopes="detail.requestedScopes || []" />
          </section>
        </div>

        <!-- Sidebar: versions + meta -->
        <aside class="aside">
          <div class="wk-overline" style="margin-bottom:12px">版本时间线 · 不可变 · 已签名</div>
          <div class="timeline wk-card">
            <div v-for="(v, i) in versionsDesc" :key="v" class="tl">
              <div class="rail"><span class="dot" :class="{ cur: v === detail.latestVersion }" /><span v-if="i < versionsDesc.length - 1" class="line" /></div>
              <div class="tlbody">
                <div class="tlh"><code class="ver">{{ v }}</code><span v-if="v === detail.latestVersion" class="curbadge">当前 · 已验证</span><span v-else class="signedbadge">已签名</span></div>
              </div>
            </div>
          </div>
          <div class="facts wk-card">
            <div class="fact"><span>最新版本</span><code>{{ detail.latestVersion || '—' }}</code></div>
            <div class="fact"><span>安装量</span><code>{{ formatCount(detail.installCount || 0) }}</code></div>
            <div class="fact"><span>分类</span><code>{{ detail.category || '—' }}</code></div>
          </div>
        </aside>
      </div>
    </div>
  </div>
</template>

<style scoped>
.back { display: inline-flex; align-items: center; gap: 6px; font-size: 13px; color: var(--wk-color-muted); margin-bottom: 18px; }
.head { display: flex; align-items: center; justify-content: space-between; gap: 24px; padding: 24px; margin-bottom: 22px; }
.hl { display: flex; align-items: center; gap: 18px; }
.icon { width: 64px; height: 64px; border-radius: 15px; display: flex; align-items: center; justify-content: center; color: #fff; font-weight: 700; font-size: 27px; flex: none; }
.nm { font-size: 24px; font-weight: 700; letter-spacing: -.02em; display: flex; align-items: center; gap: 8px; }
.seal { color: #1D4ED8; display: inline-flex; }
.author { font-size: 13px; color: var(--wk-color-muted); margin: 2px 0 10px; }
.badges { display: flex; flex-wrap: wrap; gap: 7px; }
.hr { text-align: right; flex: none; }
.price { font-size: 22px; font-weight: 700; margin-bottom: 12px; letter-spacing: -.02em; }
.cols { display: grid; grid-template-columns: 1fr 320px; gap: 24px; align-items: start; }
.trust { border: 1px solid; border-radius: var(--wk-radius-lg); padding: 18px; margin-bottom: 24px; }
.trow { display: flex; gap: 12px; }
.tt { font-size: 14px; font-weight: 600; }
.td { font-size: 12.5px; color: var(--wk-color-muted); line-height: 1.5; margin-top: 3px; }
.sig { margin-top: 14px; background: rgba(255,255,255,.6); border-radius: var(--wk-radius-md); padding: 10px 12px; font-size: 11.5px; color: var(--wk-stone-600); line-height: 1.8; }
.sig .k { color: var(--wk-color-faint); margin-right: 6px; }
.sig .ok { color: var(--wk-success); font-weight: 700; }
.block { margin-bottom: 26px; }
.desc { font-size: 14px; line-height: 1.7; color: var(--wk-stone-700); margin: 10px 0 0; }
.aside { position: sticky; top: 80px; }
.timeline { padding: 16px 18px; margin-bottom: 16px; }
.tl { display: flex; gap: 12px; }
.rail { display: flex; flex-direction: column; align-items: center; flex: none; }
.dot { width: 11px; height: 11px; border-radius: 50%; background: var(--wk-stone-300); border: 2px solid var(--wk-stone-200); margin-top: 3px; }
.dot.cur { background: var(--wk-success); border-color: var(--wk-tier-declarative-border); }
.line { width: 2px; flex: 1; background: var(--wk-color-border-soft); min-height: 26px; }
.tlbody { padding-bottom: 16px; }
.tlh { display: flex; align-items: center; gap: 8px; }
.ver { font-family: var(--wk-mono); font-size: 13px; font-weight: 600; }
.curbadge { font-size: 10px; font-weight: 600; color: #047857; background: #ECFDF5; border: 1px solid #A7F3D0; border-radius: 5px; padding: 1px 6px; }
.signedbadge { font-size: 10px; font-weight: 600; color: var(--wk-stone-600); background: var(--wk-stone-50); border: 1px solid var(--wk-color-border); border-radius: 5px; padding: 1px 6px; }
.facts { padding: 6px 16px; }
.fact { display: flex; justify-content: space-between; align-items: center; padding: 11px 0; border-bottom: 1px solid var(--wk-color-border-soft); font-size: 12.5px; color: var(--wk-color-muted); }
.fact:last-child { border-bottom: none; }
.fact code { font-family: var(--wk-mono); color: var(--wk-color-fg); }
@media (max-width: 1000px) { .cols { grid-template-columns: 1fr; } .aside { position: static; } }
</style>

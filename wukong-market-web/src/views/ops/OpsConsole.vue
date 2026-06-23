<script setup>
import { RouterView, RouterLink, useRoute } from 'vue-router'
import WkIcon from '../../components/WkIcon.vue'
import PortalGate from '../../components/PortalGate.vue'
import { useSession } from '../../stores/session.js'

const session = useSession()
const route = useRoute()
const tabs = [
  { to: '/ops', label: '审核队列', icon: 'shield', exact: true },
  { to: '/ops/governance', label: '上下架治理', icon: 'cog' },
  { to: '/ops/payouts', label: '分成结算', icon: 'chart' },
]
function active(t) { return t.exact ? route.path === t.to : route.path.startsWith(t.to) }
</script>

<template>
  <div class="wk-container">
    <div class="phead">
      <div>
        <div class="wk-overline" style="color:var(--wk-tier-sandboxed-fg)">运营 / 审核 · reviewer · ops</div>
        <h1 class="wk-h1" style="margin-top:8px">把关签名、合规与上下架</h1>
      </div>
    </div>
    <nav class="tabs">
      <RouterLink v-for="t in tabs" :key="t.to" :to="t.to" class="tab" :class="{ on: active(t) }">
        <WkIcon :name="t.icon" :size="15" />{{ t.label }}
      </RouterLink>
    </nav>
    <PortalGate v-if="!session.hasAdmin" title="运营审核台" need="admin" />
    <RouterView v-else />
  </div>
</template>

<style scoped>
.phead { margin-bottom: 22px; }
.tabs { display: flex; gap: 4px; border-bottom: 1px solid var(--wk-color-border); margin-bottom: 24px; }
.tab { display: inline-flex; align-items: center; gap: 7px; font-size: 13.5px; font-weight: 500; color: var(--wk-stone-600); padding: 10px 14px; border-bottom: 2px solid transparent; margin-bottom: -1px; }
.tab.on { color: var(--wk-tier-sandboxed-fg); border-bottom-color: var(--wk-tier-sandboxed-fg); font-weight: 600; }
</style>

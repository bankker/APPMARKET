<script setup>
import { RouterView, RouterLink, useRoute } from 'vue-router'
import WkIcon from '../../components/WkIcon.vue'
import DeveloperAuth from './DeveloperAuth.vue'
import { useSession } from '../../stores/session.js'

const session = useSession()
const route = useRoute()
const tabs = [
  { to: '/dev', label: '概览', icon: 'box', exact: true },
  { to: '/dev/publish', label: '发布向导', icon: 'upload' },
  { to: '/dev/versions', label: '版本管理', icon: 'layers' },
  { to: '/dev/analytics', label: '收入分析', icon: 'chart' },
  { to: '/dev/keys', label: 'API Key', icon: 'key' },
]
function active(t) { return t.exact ? route.path === t.to : route.path.startsWith(t.to) }
</script>

<template>
  <div class="wk-container">
    <div class="phead">
      <div>
        <div class="wk-overline" style="color:var(--wk-tier-connected-fg)">开发者门户 · developer</div>
        <h1 class="wk-h1" style="margin-top:8px">发布与运营你的插件</h1>
      </div>
      <div v-if="session.hasDev" class="acct">
        <span class="nm">{{ session.devName || session.devId }}</span>
        <code class="who mono">{{ session.devId }}</code>
        <button class="logout" @click="session.logoutDev(); session.toast('已退出开发者登录')"><WkIcon name="x" :size="13" />退出</button>
      </div>
    </div>
    <template v-if="session.hasDev">
      <nav class="tabs">
        <RouterLink v-for="t in tabs" :key="t.to" :to="t.to" class="tab" :class="{ on: active(t) }">
          <WkIcon :name="t.icon" :size="15" />{{ t.label }}
        </RouterLink>
      </nav>
      <RouterView />
    </template>
    <DeveloperAuth v-else />
  </div>
</template>

<style scoped>
.phead { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 22px; }
.who { font-size: 12px; color: var(--wk-color-muted); background: #fff; border: 1px solid var(--wk-color-border); border-radius: var(--wk-radius-pill); padding: 6px 12px; }
.acct { display: flex; align-items: center; gap: 10px; }
.acct .nm { font-size: 13px; font-weight: 600; }
.logout { display: inline-flex; align-items: center; gap: 4px; font-size: 12px; color: var(--wk-color-muted); background: none; border: none; cursor: pointer; }
.logout:hover { color: var(--wk-danger); }
.tabs { display: flex; gap: 4px; border-bottom: 1px solid var(--wk-color-border); margin-bottom: 24px; }
.tab { display: inline-flex; align-items: center; gap: 7px; font-size: 13.5px; font-weight: 500; color: var(--wk-stone-600); padding: 10px 14px; border-bottom: 2px solid transparent; margin-bottom: -1px; }
.tab:hover { color: var(--wk-color-fg); }
.tab.on { color: var(--wk-color-primary); border-bottom-color: var(--wk-color-primary); font-weight: 600; }
</style>

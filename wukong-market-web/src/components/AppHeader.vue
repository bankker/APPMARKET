<script setup>
import { ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import WkIcon from './WkIcon.vue'
import ConnectPanel from './ConnectPanel.vue'
import { useSession } from '../stores/session.js'

const session = useSession()
const route = useRoute()
const showConnect = ref(false)
const portals = [
  { to: '/', label: '市场', icon: 'store', match: (p) => p === '/' || p.startsWith('/plugins') || p.startsWith('/install') || p.startsWith('/category') },
  { to: '/dev', label: '开发者', icon: 'code', match: (p) => p.startsWith('/dev') },
  { to: '/ops', label: '运营 / 审核', icon: 'shield', match: (p) => p.startsWith('/ops') },
]
</script>

<template>
  <header class="hdr">
    <div class="wk-container bar">
      <RouterLink to="/" class="brand">
        <div class="logo">悟</div>
        <div class="word">WukongMarket</div>
      </RouterLink>
      <nav class="nav">
        <RouterLink v-for="p in portals" :key="p.to" :to="p.to" class="navlink" :class="{ active: p.match(route.path) }">
          <WkIcon :name="p.icon" :size="15" />{{ p.label }}
        </RouterLink>
      </nav>
      <div class="secondary">
        <RouterLink to="/installed" class="slink" :class="{ active: route.path === '/installed' }"><WkIcon name="box" :size="15" />已安装</RouterLink>
        <RouterLink to="/account" class="slink" :class="{ active: route.path === '/account' }"><WkIcon name="user" :size="15" />账户</RouterLink>
      </div>
      <button class="conn" :class="{ on: session.hasAdmin }" @click="showConnect = true">
        <span class="dot" :class="{ on: session.hasAdmin }" />
        {{ session.hasAdmin ? '已连接' : '连接' }}
      </button>
    </div>
    <ConnectPanel v-if="showConnect" @close="showConnect = false" />
  </header>
</template>

<style scoped>
.hdr { position: sticky; top: 0; z-index: 50; background: rgba(247,246,244,.86); backdrop-filter: blur(10px); border-bottom: 1px solid var(--wk-color-border); }
.bar { display: flex; align-items: center; gap: 28px; height: 60px; }
.brand { display: flex; align-items: center; gap: 11px; }
.logo { width: 34px; height: 34px; border-radius: 9px; background: linear-gradient(145deg, #D45B36, #B8472A); display: flex; align-items: center; justify-content: center; color: #fff; font-weight: 700; font-size: 17px; box-shadow: 0 2px 8px rgba(180,71,42,.28); }
.word { font-weight: 600; font-size: 15px; letter-spacing: -.01em; }
.nav { display: flex; gap: 4px; flex: 1; }
.secondary { display: flex; gap: 2px; }
.slink { display: inline-flex; align-items: center; gap: 6px; font-size: 12.5px; font-weight: 500; color: var(--wk-stone-500); padding: 7px 11px; border-radius: var(--wk-radius-md); }
.slink:hover { background: var(--wk-stone-100); color: var(--wk-color-fg); }
.slink.active { color: var(--wk-color-primary); }
.navlink { display: inline-flex; align-items: center; gap: 7px; font-size: 13.5px; font-weight: 500; color: var(--wk-stone-600); padding: 8px 13px; border-radius: var(--wk-radius-md); }
.navlink:hover { background: var(--wk-stone-100); }
.navlink.active { background: #fff; color: var(--wk-color-fg); box-shadow: var(--wk-shadow-sm); border: 1px solid var(--wk-color-border); }
.conn { display: inline-flex; align-items: center; gap: 7px; font-size: 12.5px; font-weight: 600; color: var(--wk-stone-600); background: #fff; border: 1px solid var(--wk-color-border); border-radius: var(--wk-radius-pill); padding: 7px 14px; }
.conn.on { color: var(--wk-success); }
.dot { width: 7px; height: 7px; border-radius: 50%; background: var(--wk-stone-300); }
.dot.on { background: var(--wk-success); }
</style>

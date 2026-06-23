<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import WkIcon from '../../components/WkIcon.vue'
import PluginCard from '../../components/PluginCard.vue'
import StateBlock from '../../components/StateBlock.vue'
import { api } from '../../api/client.js'
import { CATEGORIES } from '../../lib/wk.js'

const router = useRouter()
const q = ref('')
const items = ref([])
const state = ref('loading')

onMounted(async () => {
  try {
    const page = await api.catalog({ size: 12 })
    items.value = page.items
    state.value = page.items.length ? 'ok' : 'empty'
  } catch { state.value = 'error' }
})

function search() { router.push({ path: '/category', query: q.value ? { q: q.value } : {} }) }
</script>

<template>
  <div class="wk-container">
    <!-- Hero -->
    <section class="hero">
      <div class="copy">
        <div class="wk-overline" style="color:var(--wk-clay-600)">悟空系开源 AI CRM · 插件市场</div>
        <h1 class="wk-h1" style="font-size:38px;margin-top:14px">在你的实例中，<span style="color:var(--wk-color-primary)">安全地</span>扩展能力</h1>
        <p class="lead">市场只下发<b>签名安装包</b>；令牌由你自己的实例签发与持有。安装 = 在你的实例中授权，而非把数据交给市场。</p>
        <div class="searchbar">
          <WkIcon name="search" :size="18" />
          <input v-model="q" class="sin" placeholder="搜索插件、能力、连接器…" @keyup.enter="search" />
          <button class="wk-btn wk-btn-primary" @click="search">搜索</button>
        </div>
        <div class="tags">
          <span class="tag"><span class="d" style="background:var(--wk-tier-declarative-fg)" />declarative 即装</span>
          <span class="tag"><span class="d" style="background:var(--wk-tier-connected-fg)" />connected 需授权</span>
          <span class="tag"><span class="d" style="background:var(--wk-tier-sandboxed-fg)" />sandboxed 严审</span>
        </div>
      </div>
    </section>

    <!-- Categories -->
    <section class="cats">
      <div class="wk-overline">按功能领域浏览</div>
      <div class="catgrid">
        <RouterLink v-for="c in CATEGORIES" :key="c.code" :to="{ path: '/category', query: { category: c.code } }" class="cat wk-card">
          <div class="cn">{{ c.cn }}</div><div class="en">{{ c.en }}</div>
        </RouterLink>
      </div>
    </section>

    <!-- Featured -->
    <section class="feat">
      <div class="rowhead">
        <h2 class="wk-h2">热门精选</h2>
        <RouterLink to="/category" class="all">查看全部 <WkIcon name="code" :size="13" /></RouterLink>
      </div>
      <StateBlock v-if="state === 'loading'" kind="loading" />
      <StateBlock v-else-if="state === 'error'" kind="error" message="无法加载市场目录，请确认后端已连接。" />
      <StateBlock v-else-if="state === 'empty'" kind="empty" title="目录为空" message="还没有已上架的插件。去开发者门户发布一个吧。" />
      <div v-else class="grid">
        <PluginCard v-for="p in items" :key="p.pluginId" :plugin="p" />
      </div>
    </section>
  </div>
</template>

<style scoped>
.hero { padding: 40px 0 24px; }
.copy { max-width: 720px; }
.lead { font-size: 16px; line-height: 1.65; color: var(--wk-color-muted); margin: 16px 0 26px; max-width: 620px; }
.searchbar { display: flex; align-items: center; gap: 10px; background: #fff; border: 1px solid var(--wk-color-border); border-radius: var(--wk-radius-lg); padding: 8px 8px 8px 16px; box-shadow: var(--wk-shadow-sm); max-width: 620px; color: var(--wk-color-faint); }
.sin { flex: 1; border: none; outline: none; font-family: inherit; font-size: 14.5px; color: var(--wk-color-fg); background: none; }
.tags { display: flex; gap: 18px; margin-top: 18px; }
.tag { display: inline-flex; align-items: center; gap: 7px; font-size: 12px; color: var(--wk-stone-600); }
.tag .d { width: 8px; height: 8px; border-radius: 2px; }
.cats { margin: 32px 0; }
.catgrid { display: grid; grid-template-columns: repeat(5, 1fr); gap: 10px; margin-top: 14px; }
.cat { padding: 14px 16px; }
.cat:hover { box-shadow: var(--wk-shadow-md); }
.cn { font-size: 13.5px; font-weight: 600; }
.en { font-size: 11px; color: var(--wk-color-faint); }
.feat { margin-top: 36px; }
.rowhead { display: flex; align-items: baseline; justify-content: space-between; margin-bottom: 18px; }
.all { display: inline-flex; align-items: center; gap: 5px; font-size: 13px; font-weight: 600; color: var(--wk-color-primary); }
.grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; }
@media (max-width: 1000px) { .grid { grid-template-columns: repeat(2, 1fr); } .catgrid { grid-template-columns: repeat(3, 1fr); } }
</style>

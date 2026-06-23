<script setup>
import { ref, watch, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import WkIcon from '../../components/WkIcon.vue'
import PluginCard from '../../components/PluginCard.vue'
import StateBlock from '../../components/StateBlock.vue'
import { api } from '../../api/client.js'
import { CATEGORIES, TYPE_META, tierForType } from '../../lib/wk.js'

const route = useRoute()
const router = useRouter()
const q = ref(route.query.q || '')
const page = ref(Number(route.query.page) || 1)
const typeFilter = ref('')
const data = ref({ items: [], total: 0, size: 24, page: 1 })
const state = ref('loading')
const types = Object.keys(TYPE_META)

const activeCategory = computed(() => route.query.category || '')

async function load() {
  state.value = 'loading'
  try {
    const res = await api.catalog({ category: activeCategory.value, q: route.query.q, page: page.value, size: 24 })
    data.value = res
    state.value = res.items.length ? 'ok' : 'empty'
  } catch { state.value = 'error' }
}
const shown = computed(() => typeFilter.value ? data.value.items.filter((p) => p.type === typeFilter.value) : data.value.items)
const pages = computed(() => Math.max(1, Math.ceil(data.value.total / (data.value.size || 24))))

function setCategory(code) { router.push({ path: '/category', query: { ...routeQ(), category: code || undefined, page: 1 } }) }
function doSearch() { router.push({ path: '/category', query: { ...routeQ(), q: q.value || undefined, page: 1 } }) }
function routeQ() { const x = { ...route.query }; return x }
function goPage(p) { router.push({ path: '/category', query: { ...route.query, page: p } }) }

watch(() => route.query, () => { q.value = route.query.q || ''; page.value = Number(route.query.page) || 1; load() })
onMounted(load)
</script>

<template>
  <div class="wk-container layout">
    <!-- Side filter: 形态 type -->
    <aside class="side">
      <div class="wk-overline">侧栏筛选 · 形态 type</div>
      <div class="hint">决定安装方式 + 信任等级</div>
      <button class="ty" :class="{ on: typeFilter === '' }" @click="typeFilter = ''">全部形态</button>
      <button v-for="t in types" :key="t" class="ty" :class="{ on: typeFilter === t }" @click="typeFilter = t">
        <span class="dot" :style="{ background: `var(--wk-tier-${tierForType(t)}-fg)` }" />
        <span class="cn">{{ TYPE_META[t].cn }}</span>
        <code>{{ t }}</code>
      </button>
      <div class="legend">
        <div class="wk-overline" style="margin-bottom:8px">信任等级</div>
        <div class="lg"><span class="dot" style="background:var(--wk-tier-declarative-fg)" />declarative 即装</div>
        <div class="lg"><span class="dot" style="background:var(--wk-tier-connected-fg)" />connected 需授权</div>
        <div class="lg"><span class="dot" style="background:var(--wk-tier-sandboxed-fg)" />sandboxed 严审</div>
      </div>
    </aside>

    <div class="main">
      <div class="searchbar">
        <WkIcon name="search" :size="17" />
        <input v-model="q" class="sin" placeholder="搜索插件…" @keyup.enter="doSearch" />
        <button class="wk-btn wk-btn-ghost" @click="doSearch">搜索</button>
      </div>
      <div class="cats">
        <button class="chip" :class="{ on: !activeCategory }" @click="setCategory('')">全部</button>
        <button v-for="c in CATEGORIES" :key="c.code" class="chip" :class="{ on: activeCategory === c.code }" @click="setCategory(c.code)">{{ c.cn }}</button>
      </div>

      <StateBlock v-if="state === 'loading'" kind="loading" />
      <StateBlock v-else-if="state === 'error'" kind="error" message="无法加载目录。" />
      <StateBlock v-else-if="!shown.length" kind="empty" title="没有匹配的插件" message="换个分类或形态筛选试试。" />
      <template v-else>
        <div class="meta">共 {{ data.total }} 个 · 第 {{ data.page }}/{{ pages }} 页<span v-if="typeFilter">（已按形态 {{ typeFilter }} 过滤本页）</span></div>
        <div class="grid">
          <PluginCard v-for="p in shown" :key="p.pluginId" :plugin="p" />
        </div>
        <div v-if="pages > 1" class="pager">
          <button class="wk-btn wk-btn-ghost" :disabled="data.page <= 1" @click="goPage(data.page - 1)">上一页</button>
          <span class="pp">{{ data.page }} / {{ pages }}</span>
          <button class="wk-btn wk-btn-ghost" :disabled="data.page >= pages" @click="goPage(data.page + 1)">下一页</button>
        </div>
      </template>
    </div>
  </div>
</template>

<style scoped>
.layout { display: grid; grid-template-columns: 240px 1fr; gap: 28px; align-items: start; }
.side { position: sticky; top: 80px; background: #fff; border: 1px solid var(--wk-color-border); border-radius: var(--wk-radius-md); padding: 16px; }
.hint { font-size: 11px; color: var(--wk-color-faint); margin: 4px 0 12px; }
.ty { display: flex; align-items: center; gap: 9px; width: 100%; text-align: left; background: #fff; border: 1px solid var(--wk-color-border-soft); border-radius: var(--wk-radius-sm); padding: 7px 9px; margin-bottom: 5px; font-size: 12px; color: var(--wk-stone-700); }
.ty:hover { background: var(--wk-stone-50); }
.ty.on { border-color: var(--wk-clay-300); background: var(--wk-clay-50); }
.ty .cn { flex: 1; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.ty code { font-family: var(--wk-mono); font-size: 10px; color: var(--wk-color-faint); }
.dot { width: 7px; height: 7px; border-radius: 2px; flex: none; }
.legend { margin-top: 14px; padding-top: 12px; border-top: 1px solid var(--wk-color-border-soft); }
.lg { display: flex; align-items: center; gap: 7px; font-size: 11px; color: var(--wk-stone-600); margin-bottom: 6px; }
.searchbar { display: flex; align-items: center; gap: 10px; background: #fff; border: 1px solid var(--wk-color-border); border-radius: var(--wk-radius-md); padding: 6px 6px 6px 14px; color: var(--wk-color-faint); margin-bottom: 14px; }
.sin { flex: 1; border: none; outline: none; font-family: inherit; font-size: 14px; background: none; color: var(--wk-color-fg); }
.cats { display: flex; flex-wrap: wrap; gap: 7px; margin-bottom: 18px; }
.chip { font-size: 12.5px; font-weight: 500; color: var(--wk-stone-600); background: #fff; border: 1px solid var(--wk-color-border); border-radius: var(--wk-radius-pill); padding: 6px 13px; }
.chip.on { background: var(--wk-stone-900); color: #fff; border-color: var(--wk-stone-900); }
.meta { font-size: 12px; color: var(--wk-color-faint); margin-bottom: 12px; }
.grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }
.pager { display: flex; align-items: center; justify-content: center; gap: 14px; margin-top: 26px; }
.pp { font-size: 13px; color: var(--wk-color-muted); }
@media (max-width: 1000px) { .layout { grid-template-columns: 1fr; } .side { position: static; } .grid { grid-template-columns: repeat(2, 1fr); } }
</style>

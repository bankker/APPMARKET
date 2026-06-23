<script setup>
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import WkIcon from './WkIcon.vue'
import TypeBadge from './TypeBadge.vue'
import TrustTierBadge from './TrustTierBadge.vue'
import SignatureBadge from './SignatureBadge.vue'
import { formatPrice, formatCount, tierMeta } from '../lib/wk.js'

const props = defineProps({ plugin: { type: Object, required: true } })
const price = computed(() => formatPrice(props.plugin.pricing))
const tier = computed(() => tierMeta(props.plugin.trustTier || props.plugin.type))
const glyph = computed(() => (props.plugin.name || '?').trim().charAt(0))
</script>

<template>
  <RouterLink :to="`/plugins/${plugin.pluginId}`" class="card wk-card">
    <div class="head">
      <div class="icon" :style="{ background: `linear-gradient(145deg, ${tier.fg}, ${tier.fg})`, opacity: .92 }">{{ glyph }}</div>
      <div class="meta">
        <div class="name">
          <span class="nm">{{ plugin.name }}</span>
          <span v-if="plugin.official" class="seal"><WkIcon name="seal" :size="13" /></span>
        </div>
        <div class="author">{{ plugin.author || plugin.developerId || '—' }}</div>
      </div>
    </div>
    <div class="desc">{{ plugin.summary || plugin.description }}</div>
    <div class="badges">
      <TypeBadge v-if="plugin.type" :type="plugin.type" />
      <TrustTierBadge v-if="plugin.trustTier || plugin.type" :tier="plugin.trustTier" :type="plugin.type" />
      <SignatureBadge state="verified" />
    </div>
    <div class="foot">
      <div class="stat">
        <span class="star"><WkIcon name="star" :size="13" /></span>
        {{ plugin.rating != null ? plugin.rating : '—' }}
        <span class="dot">·</span> {{ formatCount(plugin.installCount) }} 安装
      </div>
      <div class="price" :style="{ color: price.color }">{{ price.text }}</div>
    </div>
  </RouterLink>
</template>

<style scoped>
.card { padding: 18px; display: flex; flex-direction: column; transition: box-shadow .14s, transform .14s; }
.card:hover { box-shadow: var(--wk-shadow-md); transform: translateY(-1px); }
.head { display: flex; align-items: flex-start; gap: 13px; margin-bottom: 13px; }
.icon { width: 46px; height: 46px; border-radius: 11px; flex: none; display: flex; align-items: center; justify-content: center; color: #fff; font-weight: 700; font-size: 19px; }
.meta { min-width: 0; flex: 1; }
.name { display: flex; align-items: center; gap: 6px; }
.nm { font-size: 14.5px; font-weight: 600; letter-spacing: -.01em; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.seal { color: #1D4ED8; display: inline-flex; }
.author { font-size: 11.5px; color: var(--wk-color-faint); }
.desc { font-size: 12.5px; line-height: 1.5; color: var(--wk-color-muted); margin-bottom: 14px; min-height: 38px;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.badges { display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 14px; }
.foot { display: flex; align-items: center; justify-content: space-between; border-top: 1px solid var(--wk-color-border-soft); padding-top: 13px; margin-top: auto; }
.stat { display: flex; align-items: center; gap: 4px; font-size: 12px; color: var(--wk-color-muted); }
.star { color: var(--wk-color-primary); display: inline-flex; }
.dot { color: var(--wk-stone-300); }
.price { font-size: 13px; font-weight: 600; }
</style>

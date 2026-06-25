<script setup>
import { ref, reactive } from 'vue'
import WkIcon from '../../components/WkIcon.vue'
import { api } from '../../api/client.js'
import { useSession } from '../../stores/session.js'

const session = useSession()
const mode = ref('login')          // 'login' | 'register'
const busy = ref(false)
const err = ref('')
const form = reactive({ name: '', email: '', password: '' })
const revealed = ref(null)         // { apiKey, developerId, name, email } after register

async function submit() {
  err.value = ''
  busy.value = true
  try {
    if (mode.value === 'register') {
      const r = await api.devRegister({ name: form.name, email: form.email, password: form.password })
      revealed.value = r            // show the wk_pub key once, then enter
    } else {
      const r = await api.devLogin({ email: form.email, password: form.password })
      session.setDevAccount(r.apiKey, r.developerId, r.name, r.email)
      session.toast('登录成功，欢迎回来 ' + (r.name || ''), 'ok')
    }
  } catch (e) {
    err.value = e.message || '失败，请重试'
  } finally {
    busy.value = false
  }
}

function enterPortal() {
  const r = revealed.value
  session.setDevAccount(r.apiKey, r.developerId, r.name, r.email)
  session.toast('注册成功，已为你创建开发者账号', 'ok')
}

function copyKey() {
  navigator.clipboard?.writeText(revealed.value.apiKey)
  session.toast('已复制密钥', 'ok')
}
</script>

<template>
  <div class="wrap">
    <!-- After register: reveal the wk_pub key once -->
    <div v-if="revealed" class="card wk-card">
      <div class="ic ok"><WkIcon name="shield" :size="22" /></div>
      <h2 class="wk-h3" style="text-align:center">账号已创建</h2>
      <p class="sub">你的开发者 ID：<code class="mono">{{ revealed.developerId }}</code></p>
      <div class="keybox">
        <div class="klabel">首把发布密钥 <code>wk_pub</code> · 仅显示一次，请妥善保存（用于 CI / CLI 发布）</div>
        <div class="krow"><code class="mono kval">{{ revealed.apiKey }}</code><button class="wk-btn wk-btn-ghost" @click="copyKey"><WkIcon name="copy" :size="14" />复制</button></div>
      </div>
      <button class="wk-btn wk-btn-primary full" @click="enterPortal">进入开发者门户 →</button>
    </div>

    <!-- Login / Register -->
    <div v-else class="card wk-card">
      <div class="ic"><WkIcon name="code" :size="22" /></div>
      <h2 class="wk-h3" style="text-align:center">{{ mode === 'login' ? '开发者登录' : '注册开发者账号' }}</h2>
      <p class="sub">{{ mode === 'login' ? '用邮箱 + 密码登录，发布并管理你的插件。' : '自助注册，立即开始发布插件，无需运营开户。' }}</p>

      <div class="tabs">
        <button :class="{ on: mode === 'login' }" @click="mode = 'login'; err = ''">登录</button>
        <button :class="{ on: mode === 'register' }" @click="mode = 'register'; err = ''">注册</button>
      </div>

      <form @submit.prevent="submit">
        <template v-if="mode === 'register'">
          <label class="wk-label">开发者 / 团队名称</label>
          <input class="wk-input" v-model="form.name" placeholder="MyCorp" />
        </template>
        <label class="wk-label">邮箱</label>
        <input class="wk-input" v-model="form.email" type="email" placeholder="dev@mycorp.com" />
        <label class="wk-label">密码</label>
        <input class="wk-input" v-model="form.password" type="password" :placeholder="mode === 'register' ? '至少 8 位' : '••••••••'" />

        <div v-if="err" class="err"><WkIcon name="x" :size="14" />{{ err }}</div>

        <button class="wk-btn wk-btn-primary full" type="submit" :disabled="busy">
          <span v-if="busy" class="wk-spin" /> {{ busy ? '处理中…' : (mode === 'login' ? '登录' : '注册并创建账号') }}
        </button>
      </form>
      <p class="alt">
        {{ mode === 'login' ? '还没有账号？' : '已有账号？' }}
        <a @click="mode = mode === 'login' ? 'register' : 'login'; err = ''">{{ mode === 'login' ? '去注册' : '去登录' }}</a>
      </p>
    </div>
  </div>
</template>

<style scoped>
.wrap { display: flex; justify-content: center; padding: 32px 0; }
.card { width: 440px; max-width: 100%; padding: 30px 28px; }
.ic { width: 48px; height: 48px; border-radius: 12px; margin: 0 auto 14px; background: var(--wk-tier-connected-bg); color: var(--wk-tier-connected-fg); display: flex; align-items: center; justify-content: center; }
.ic.ok { background: var(--wk-success-bg); color: var(--wk-success); }
.sub { text-align: center; font-size: 12.5px; color: var(--wk-color-muted); margin: 6px 0 20px; line-height: 1.6; }
.sub code { font-family: var(--wk-mono); }
.tabs { display: flex; gap: 4px; background: var(--wk-stone-100); border-radius: var(--wk-radius-md); padding: 4px; margin-bottom: 20px; }
.tabs button { flex: 1; font-family: inherit; font-size: 13px; font-weight: 600; color: var(--wk-stone-500); background: none; border: none; border-radius: var(--wk-radius-sm); padding: 8px; cursor: pointer; }
.tabs button.on { background: #fff; color: var(--wk-color-fg); box-shadow: var(--wk-shadow-sm); }
form { display: flex; flex-direction: column; }
.full { width: 100%; justify-content: center; margin-top: 18px; padding: 11px; }
.err { display: flex; align-items: center; gap: 6px; font-size: 12px; color: var(--wk-danger); background: var(--wk-danger-bg); border-radius: var(--wk-radius-sm); padding: 8px 11px; margin-top: 14px; }
.alt { text-align: center; font-size: 12.5px; color: var(--wk-color-muted); margin: 16px 0 0; }
.alt a { color: var(--wk-color-primary); font-weight: 600; cursor: pointer; }
.keybox { background: var(--wk-stone-50); border: 1px solid var(--wk-color-border); border-radius: var(--wk-radius-md); padding: 14px; margin: 8px 0 20px; }
.klabel { font-size: 11.5px; color: var(--wk-color-muted); line-height: 1.5; margin-bottom: 10px; }
.klabel code { font-family: var(--wk-mono); background: var(--wk-stone-100); padding: 1px 5px; border-radius: 4px; }
.krow { display: flex; gap: 8px; align-items: center; }
.kval { flex: 1; font-size: 12px; word-break: break-all; background: #fff; border: 1px solid var(--wk-color-border); border-radius: var(--wk-radius-sm); padding: 8px 10px; }
</style>

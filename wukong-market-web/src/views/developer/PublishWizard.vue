<script setup>
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import WkIcon from '../../components/WkIcon.vue'
import { api } from '../../api/client.js'
import { useSession } from '../../stores/session.js'
import { TYPE_META, CATEGORIES, tierForType } from '../../lib/wk.js'

const session = useSession()
const router = useRouter()
const types = Object.keys(TYPE_META)

const form = ref({ pluginId: '', name: '', category: 'sales', type: 'ai_app', pricingModel: 'free' })
const manifest = ref('')
const validation = ref(null)
const artifact = ref(null)
const busy = ref(false)

function template() {
  const f = form.value
  const base = { schemaVersion: 'v1', plugin: { id: f.pluginId || 'acme.example', name: f.name || 'Example', version: '1.0.0' } }
  const tier = tierForType(f.type)
  if (f.type === 'ai_app' || f.type === 'ai_skill') { base.requestedScopes = ['customer:view']; base.aiApplications = [{ code: 'acme_assistant', label: 'Assistant', description: '...' }] }
  else if (f.type === 'ai_provider') { base.requestedScopes = ['ai.completions:invoke'] }
  else if (f.type === 'integration') { base.requestedScopes = ['customer:view']; base.endpoints = { baseUrl: 'https://plugin.example', health: '/healthz' } }
  else if (f.type === 'data_extension') { base.customFields = [{ entity: 'customer', label: 'Invoice ID', type: 'text', showInList: true }] }
  else if (f.type === 'automation') { base.eventSubscriptions = [{ event: 'customer.created', endpoint: '/hooks/created' }] }
  else if (f.type === 'theme') { base.themeTokens = { name: 'acme-dark', variables: { '--wk-primary-rgb': '12 80 200' } } }
  else if (f.type === 'ui_module' || f.type === 'widget') { base.uiExtensions = [{ slot: 'customer.sidebar', url: '/ui/panel' }] }
  return JSON.stringify(base, null, 2)
}
function regen() { manifest.value = template(); validation.value = null }
watch(() => [form.value.type, form.value.pluginId, form.value.name], () => { if (!manifest.value || manifest.value === template()) regen() })
regen()

async function validate() {
  try {
    const m = JSON.parse(manifest.value)
    validation.value = await api.devValidate(m, form.value.type, session.devKey)
  } catch (e) {
    validation.value = { valid: false, issues: [{ severity: 'error', field: 'manifest', message: 'JSON 解析失败：' + e.message }] }
  }
}
function onFile(e) { artifact.value = e.target.files[0] || null }

async function publish() {
  busy.value = true
  try {
    // register the plugin (ignore conflict if it already exists)
    try { await api.devRegisterPlugin({ ...form.value }, session.devKey) }
    catch (e) { if (e.code !== 'conflict') throw e }

    const fd = new FormData()
    fd.append('manifest', new Blob([manifest.value], { type: 'application/json' }), 'manifest.json')
    fd.append('artifact', artifact.value || new Blob([new Uint8Array([1, 2, 3, 4])], { type: 'application/zip' }), 'artifact.zip')
    const v = await api.devPublishVersion(form.value.pluginId, fd, session.devKey)
    session.toast(`已上传并签名 ${v.version}，已提交审核`, 'ok')
    router.push('/dev')
  } catch (e) {
    session.toast('发布失败：' + e.message, 'err')
  } finally { busy.value = false }
}
</script>

<template>
  <div class="grid">
    <div class="left">
      <div class="wk-card sec">
        <div class="wk-overline">① 选形态 type</div>
        <div class="types">
          <button v-for="t in types" :key="t" class="ty" :class="{ on: form.type === t }" @click="form.type = t">
            <span class="dot" :style="{ background: `var(--wk-tier-${tierForType(t)}-fg)` }" />
            <span>{{ TYPE_META[t].cn }}</span><code>{{ t }}</code>
          </button>
        </div>
        <div class="hint">形态决定信任等级与安装方式，并约束 manifest 可声明内容。发布时 type 必须与 manifest 实际声明一致，系统会校验。</div>
      </div>

      <div class="wk-card sec">
        <div class="wk-overline">② 插件信息</div>
        <div class="ff">
          <div><label class="wk-label">pluginId</label><input class="wk-input mono" v-model="form.pluginId" placeholder="acme.invoice-sync" /></div>
          <div><label class="wk-label">名称</label><input class="wk-input" v-model="form.name" placeholder="Invoice Sync" /></div>
          <div><label class="wk-label">分类</label><select class="wk-select" v-model="form.category"><option v-for="c in CATEGORIES" :key="c.code" :value="c.code">{{ c.cn }}</option></select></div>
          <div><label class="wk-label">定价</label><select class="wk-select" v-model="form.pricingModel"><option value="free">免费</option><option value="one_time">一次性</option><option value="subscription">订阅</option></select></div>
        </div>
      </div>
    </div>

    <div class="right">
      <div class="wk-card sec">
        <div class="ed-head">
          <div class="wk-overline">③ manifest 编辑器 · 即时校验</div>
          <div class="ed-actions">
            <button class="wk-btn wk-btn-ghost sm" @click="regen">重置模板</button>
            <button class="wk-btn wk-btn-dark sm" @click="validate"><WkIcon name="check" :size="14" /> 校验</button>
          </div>
        </div>
        <textarea class="wk-textarea code" v-model="manifest" rows="16" spellcheck="false"></textarea>
        <div v-if="validation" class="val" :class="{ ok: validation.valid }">
          <div class="vh"><WkIcon :name="validation.valid ? 'check' : 'alert'" :size="15" />{{ validation.valid ? '校验通过' : '校验未通过' }}</div>
          <div v-for="(i, ix) in validation.issues" :key="ix" class="iss" :class="i.severity">
            <code>{{ i.field }}</code> {{ i.message }}
          </div>
        </div>
      </div>

      <div class="wk-card sec">
        <div class="wk-overline">④ 上传并签名版本</div>
        <input type="file" class="file" @change="onFile" />
        <div class="hint">上传安装包字节，市场计算 sha256 并用私钥签名（不可变 · 已签名）。未选文件时用占位字节演示。</div>
        <button class="wk-btn wk-btn-primary pub" :disabled="busy || !form.pluginId || (validation && !validation.valid)" @click="publish">
          <span v-if="busy" class="wk-spin" /> <WkIcon v-else name="upload" :size="15" /> {{ busy ? '上传 / 签名…' : '上传并提交审核' }}
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.grid { display: grid; grid-template-columns: 1fr 1.2fr; gap: 20px; align-items: start; }
.sec { padding: 18px; margin-bottom: 16px; }
.types { display: grid; grid-template-columns: 1fr 1fr; gap: 6px; margin: 12px 0; }
.ty { display: flex; align-items: center; gap: 8px; text-align: left; background: #fff; border: 1px solid var(--wk-color-border-soft); border-radius: var(--wk-radius-sm); padding: 8px 10px; font-size: 12px; }
.ty.on { border-color: var(--wk-clay-300); background: var(--wk-clay-50); }
.ty span:nth-child(2) { flex: 1; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.ty code { font-family: var(--wk-mono); font-size: 10px; color: var(--wk-color-faint); }
.dot { width: 7px; height: 7px; border-radius: 2px; flex: none; }
.hint { font-size: 11.5px; color: var(--wk-color-faint); line-height: 1.55; margin-top: 10px; }
.ff { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; margin-top: 12px; }
.ed-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
.ed-actions { display: flex; gap: 8px; }
.sm { padding: 6px 11px; font-size: 12px; }
.code { width: 100%; }
.val { margin-top: 12px; border-radius: var(--wk-radius-md); padding: 12px 14px; background: var(--wk-danger-bg); border: 1px solid #FECACA; }
.val.ok { background: var(--wk-success-bg); border-color: #A7F3D0; }
.vh { display: flex; align-items: center; gap: 7px; font-size: 12.5px; font-weight: 600; margin-bottom: 8px; }
.iss { font-size: 11.5px; color: var(--wk-stone-600); padding: 3px 0; line-height: 1.5; }
.iss.error { color: var(--wk-danger); }
.iss code { font-family: var(--wk-mono); background: rgba(0,0,0,.05); padding: 1px 5px; border-radius: 4px; margin-right: 4px; }
.file { display: block; margin: 12px 0; font-size: 12.5px; }
.pub { width: 100%; margin-top: 14px; }
@media (max-width: 1000px) { .grid { grid-template-columns: 1fr; } }
</style>

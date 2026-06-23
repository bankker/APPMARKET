// Shared front-end logic mirroring the design's type ⇒ trustTier model.

export const TIER_META = {
  declarative: { code: 'declarative', label: '免代码即装', fg: 'var(--wk-tier-declarative-fg)', bg: 'var(--wk-tier-declarative-bg)', border: 'var(--wk-tier-declarative-border)', flow: '确认 → 安装', btn: 'wk-btn-declarative' },
  connected: { code: 'connected', label: '进程外 · 需授权', fg: 'var(--wk-tier-connected-fg)', bg: 'var(--wk-tier-connected-bg)', border: 'var(--wk-tier-connected-border)', flow: '逐项权限同意 → 授权', btn: 'wk-btn-connected' },
  sandboxed: { code: 'sandboxed', label: 'iframe · 严审', fg: 'var(--wk-tier-sandboxed-fg)', bg: 'var(--wk-tier-sandboxed-bg)', border: 'var(--wk-tier-sandboxed-border)', flow: '审核状态 → 授权 → 安装', btn: 'wk-btn-sandboxed' },
}

// type code → { cn label, trustTier }
export const TYPE_META = {
  ai_app: { cn: 'AI 应用/助手', tier: 'connected' },
  ai_skill: { cn: 'AI 技能/工具', tier: 'connected' },
  ai_provider: { cn: 'AI 模型接入', tier: 'connected' },
  integration: { cn: '集成/连接器', tier: 'connected' },
  automation: { cn: '自动化/工作流', tier: 'declarative' },
  data_extension: { cn: '数据扩展', tier: 'declarative' },
  theme: { cn: '主题/皮肤', tier: 'declarative' },
  ui_module: { cn: '界面/页面模块', tier: 'sandboxed' },
  widget: { cn: '挂件/组件', tier: 'sandboxed' },
}

export const CATEGORIES = [
  { code: 'sales', cn: '销售', en: 'Sales' },
  { code: 'customer_insight', cn: '客户洞察', en: 'Customer Insight' },
  { code: 'marketing', cn: '营销', en: 'Marketing' },
  { code: 'finance', cn: '财务 & 开票', en: 'Finance & Billing' },
  { code: 'comms', cn: '沟通 & 协作', en: 'Comms' },
  { code: 'knowledge', cn: '知识 & 文档', en: 'Knowledge' },
  { code: 'analytics', cn: '分析 & 报表', en: 'Analytics' },
  { code: 'automation', cn: '自动化 & 效率', en: 'Automation' },
  { code: 'verticals', cn: '行业方案', en: 'Verticals' },
  { code: 'admin_security', cn: '管理 & 安全', en: 'Admin & Security' },
]

export function tierForType(type) {
  return (TYPE_META[type] && TYPE_META[type].tier) || 'connected'
}

export function tierMeta(tierOrType) {
  if (TIER_META[tierOrType]) return TIER_META[tierOrType]
  return TIER_META[tierForType(tierOrType)] || TIER_META.connected
}

export function typeLabel(type) {
  return (TYPE_META[type] && TYPE_META[type].cn) || type || '—'
}

export function formatPrice(pricing) {
  if (!pricing || !pricing.model || pricing.model === 'free') return { text: '免费', color: 'var(--wk-success)' }
  const amount = pricing.amountCents != null ? (pricing.amountCents / 100).toLocaleString() : '—'
  const cur = pricing.currency || ''
  const period = pricing.model === 'subscription' ? '/' + (pricing.period || 'month') : ''
  return { text: `${cur} ${amount}${period}`.trim(), color: 'var(--wk-color-fg)' }
}

export function formatCount(n) {
  if (n == null) return '0'
  if (n >= 1000) return (n / 1000).toFixed(1).replace(/\.0$/, '') + 'k'
  return String(n)
}

export function shortHash(h) {
  if (!h) return ''
  return h.length > 12 ? `${h.slice(0, 4)}…${h.slice(-4)}` : h
}

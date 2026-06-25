// Thin fetch wrapper over the WukongMarket v1 API. In dev, Vite proxies /api → backend; in the
// Docker image, nginx does. Auth headers are supplied per call by the stores.

async function request(method, path, { body, token, multipart } = {}) {
  const headers = {}
  if (token) headers['Authorization'] = `Bearer ${token}`
  let payload
  if (multipart) {
    payload = multipart // FormData
  } else if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
    payload = JSON.stringify(body)
  }
  const res = await fetch(path, { method, headers, body: payload })
  const text = await res.text()
  let data = null
  if (text) { try { data = JSON.parse(text) } catch { data = text } }
  if (!res.ok) {
    const msg = data && data.message ? data.message : (data && data.error) ? data.error : `HTTP ${res.status}`
    const err = new Error(msg)
    err.status = res.status
    err.code = data && data.error
    throw err
  }
  return data
}

export const api = {
  // Public catalog (§2.1–2.4) — anonymous
  catalog: (params = {}) => {
    const q = new URLSearchParams()
    if (params.category) q.set('category', params.category)
    if (params.q) q.set('q', params.q)
    q.set('page', params.page || 1)
    q.set('size', params.size || 24)
    return request('GET', `/api/v1/catalog?${q.toString()}`)
  },
  plugin: (id) => request('GET', `/api/v1/plugins/${encodeURIComponent(id)}`),
  version: (id, v) => request('GET', `/api/v1/plugins/${encodeURIComponent(id)}/versions/${encodeURIComponent(v)}`),
  manifest: (id, v) => request('GET', `/api/v1/plugins/${encodeURIComponent(id)}/versions/${encodeURIComponent(v)}/manifest`),
  signingKeys: () => request('GET', '/api/v1/signing/keys'),

  // Instance-facing (§2.5/2.6) — Bearer wk_inst
  install: (id, body, token) => request('POST', `/api/v1/plugins/${encodeURIComponent(id)}/install`, { body, token }),
  heartbeat: (body, token) => request('POST', '/api/v1/licenses/heartbeat', { body, token }),
  installs: (token) => request('GET', '/api/v1/installs', { token }),
  uninstall: (id, token) => request('POST', `/api/v1/plugins/${encodeURIComponent(id)}/uninstall`, { token }),
  accountBilling: (token) => request('GET', '/api/v1/account/billing', { token }),

  // Developer self-serve auth (public — no key needed)
  devRegister: (body) => request('POST', '/api/dev/v1/auth/register', { body }),
  devLogin: (body) => request('POST', '/api/dev/v1/auth/login', { body }),

  // Developer Portal — Bearer wk_pub
  devPlugins: (token) => request('GET', '/api/dev/v1/plugins', { token }),
  devRegisterPlugin: (body, token) => request('POST', '/api/dev/v1/plugins', { body, token }),
  devValidate: (manifest, type, token) => request('POST', `/api/dev/v1/manifest/validate${type ? `?type=${type}` : ''}`, { body: manifest, token }),
  devVersions: (id, token) => request('GET', `/api/dev/v1/plugins/${encodeURIComponent(id)}/versions`, { token }),
  devPublishVersion: (id, formData, token) => request('POST', `/api/dev/v1/plugins/${encodeURIComponent(id)}/versions`, { multipart: formData, token }),
  devSetListed: (id, listed, token) => request('POST', `/api/dev/v1/plugins/${encodeURIComponent(id)}/listing?listed=${listed}`, { token }),
  devKeys: (token) => request('GET', '/api/dev/v1/keys', { token }),
  devCreateKey: (name, token) => request('POST', `/api/dev/v1/keys?name=${encodeURIComponent(name || 'publish key')}`, { token }),
  devAnalytics: (token) => request('GET', '/api/dev/v1/analytics', { token }),

  // Admin / Ops — Bearer admin token
  adminRegisterDeveloper: (body, token) => request('POST', '/api/admin/v1/developers', { body, token }),
  adminRegisterInstance: (body, token) => request('POST', '/api/admin/v1/instances', { body, token }),
  adminReviews: (state, token) => request('GET', `/api/admin/v1/reviews${state ? `?state=${state}` : ''}`, { token }),
  adminReviewDetail: (id, token) => request('GET', `/api/admin/v1/reviews/${id}/detail`, { token }),
  adminApprove: (id, body, token) => request('POST', `/api/admin/v1/reviews/${id}/approve`, { body, token }),
  adminReject: (id, body, token) => request('POST', `/api/admin/v1/reviews/${id}/reject`, { body, token }),
  adminSetPluginStatus: (id, status, token) => request('POST', `/api/admin/v1/plugins/${encodeURIComponent(id)}/status?status=${status}`, { token }),
  adminRevenue: (devId, token) => request('GET', `/api/admin/v1/developers/${encodeURIComponent(devId)}/revenue`, { token }),
  adminPayout: (devId, body, token) => request('POST', `/api/admin/v1/developers/${encodeURIComponent(devId)}/payouts`, { body, token }),
  adminLicenseStatus: (body, token) => request('POST', '/api/admin/v1/licenses/status', { body, token }),
}

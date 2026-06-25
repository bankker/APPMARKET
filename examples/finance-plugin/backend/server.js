/*
 * 财务管理插件 — 后端骨架(out-of-process backend, connected 形态)
 * 零依赖:只用 Node 内置 http/https/crypto。运行: node server.js
 *
 * 这是一个 connected(ai_app)类插件的"后端"示例。它做三件事:
 *   1. 健康检查           GET  /healthz
 *   2. 接收 CRM 的事件     POST /hooks/customer-created  (manifest 里订阅的事件)
 *   3. 反向调用 CRM 数据   用 OAuth client_credentials 拿令牌 → 调 CRM 扩展网关(run-as-actor)
 *
 * 凭证从哪来:租户在 CRM 里安装本插件时,WukongMarket 下发 InstallBundle(clientId + 一次性
 * clientSecret)。把它们 + 你的 CRM 地址配置到下面的环境变量即可。
 */
const http = require('http');
const https = require('https');
const crypto = require('crypto');
const { URL } = require('url');

const PORT = process.env.PORT || 8500;
const CRM_BASE_URL = process.env.CRM_BASE_URL || 'https://crm.example';      // 你的悟空 CRM 实例地址
const CLIENT_ID = process.env.PLUGIN_CLIENT_ID || '';                         // 来自 InstallBundle
const CLIENT_SECRET = process.env.PLUGIN_CLIENT_SECRET || '';                 // 来自 InstallBundle(一次性明文)
const WEBHOOK_SECRET = process.env.PLUGIN_WEBHOOK_SECRET || '';               // 用于校验 CRM 事件签名(X-Plugin-Signature)

// ---- 1) 用 client_credentials 换取插件令牌(契约 §5)----
function getPluginToken() {
  const body = new URLSearchParams({ grant_type: 'client_credentials', client_id: CLIENT_ID, client_secret: CLIENT_SECRET }).toString();
  return httpJson('POST', `${CRM_BASE_URL}/oauth2/token`, { 'Content-Type': 'application/x-www-form-urlencoded' }, body)
    .then((r) => r.access_token);
}

// ---- 2) 带令牌调用 CRM 扩展网关:以"安装本插件的那个用户"身份访问数据,数据权限生效 ----
async function callGateway(method, path, payload) {
  const token = await getPluginToken();
  return httpJson(method, `${CRM_BASE_URL}/plugin/gateway${path}`, { Authorization: `Bearer ${token}` },
    payload ? JSON.stringify(payload) : undefined);
}

// ---- 3) HTTP 服务:健康检查 + 事件回调 ----
const server = http.createServer((req, res) => {
  if (req.method === 'GET' && req.url === '/healthz') {
    return json(res, 200, { status: 'UP', plugin: 'acme.finance' });
  }

  if (req.method === 'POST' && req.url === '/hooks/customer-created') {
    return readBody(req).then(async (raw) => {
      // 校验 CRM 的签名 webhook(头部 X-Plugin-Signature),防伪造。具体算法以 CRM 为准。
      if (WEBHOOK_SECRET && !verifySignature(raw, req.headers['x-plugin-signature'])) {
        return json(res, 401, { error: 'bad signature' });
      }
      const event = JSON.parse(raw || '{}');
      console.log('[event] customer.created', event.data && event.data.customerId);

      // 业务示例:新客户创建时,给它初始化财务字段(信用额度/应收账款余额)。
      // 真实环境取消注释,调用 CRM 网关写回自定义字段(需 customer:update 权限):
      //   await callGateway('POST', `/customer/${event.data.customerId}/fields`,
      //                     { '信用额度': 0, '应收账款余额': 0, '账期天数': 30 });

      return json(res, 200, { ok: true });
    }).catch((e) => json(res, 400, { error: String(e) }));
  }

  json(res, 404, { error: 'not found' });
});

server.listen(PORT, () => console.log(`finance-plugin backend listening on :${PORT} (CRM=${CRM_BASE_URL})`));

// ---- 工具函数 ----
function verifySignature(raw, sig) {
  if (!sig) return false;
  const expected = crypto.createHmac('sha256', WEBHOOK_SECRET).update(raw).digest('hex');
  try { return crypto.timingSafeEqual(Buffer.from(sig), Buffer.from(expected)); } catch { return false; }
}
function readBody(req) {
  return new Promise((resolve, reject) => { let b = ''; req.on('data', (c) => (b += c)); req.on('end', () => resolve(b)); req.on('error', reject); });
}
function json(res, code, obj) { res.writeHead(code, { 'Content-Type': 'application/json' }); res.end(JSON.stringify(obj)); }
function httpJson(method, url, headers, body) {
  return new Promise((resolve, reject) => {
    const u = new URL(url);
    const lib = u.protocol === 'https:' ? https : http;
    const req = lib.request(u, { method, headers }, (resp) => {
      let d = ''; resp.on('data', (c) => (d += c));
      resp.on('end', () => { try { resolve(d ? JSON.parse(d) : {}); } catch { resolve({ raw: d }); } });
    });
    req.on('error', reject);
    if (body) req.write(body);
    req.end();
  });
}

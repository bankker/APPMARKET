# 示例:为 AI CRM 开发一个「财务管理」插件

一个可运行的 **connected(ai_app)** 插件模板,演示从开发到上架到被实例安装的完整流程。

```
finance-plugin/
├── manifest.json        # 插件声明(自定义字段 + 财务助手 AI 应用 + 事件订阅 + 权限)
├── backend/             # 后端骨架(零依赖 Node,演示 OAuth→CRM 网关 + 事件回调)
│   ├── server.js
│   └── package.json
├── publish.sh           # 一键:注册→校验→签名上传→(审核)→上架
└── README.md
```

## 0. 先想清楚:这个财务插件要做什么 → 决定形态(type)

| 它要做的事 | 在 manifest 里 |
|---|---|
| 给「客户」加财务字段(信用额度、应收账款余额、账期、付款条款) | `customFields`(entity=customer) |
| 一个「财务助手」AI 应用,回答应收/对账问题、建跟进任务 | `aiApplications` |
| 新客户创建时初始化财务档案 | `eventSubscriptions`(customer.created) |
| 反向读写 CRM 数据 | `endpoints.baseUrl`(你的后端)+ `requestedScopes` |

有"AI 应用 + 外部后端 + 要授权" → **形态 = `ai_app`** → **信任档 = `connected`**(逐项权限同意)。
（若只是加字段、纯声明、无外部进程,可用 `data_extension`，即装即用。）

## 1. 开发

- **manifest.json**:已写好(见同目录)。关键约束:`schemaVersion:"v1"`;`aiApplications[].code` 不能用保留码(general/crm/product/project/knowledge/address_book/relation);自定义字段 entity 只能是 customer/contact/relation/product;声明的 `requestedScopes` 用你 CRM 真实的 `module:action` 权限串。
- **后端(connected 必需)**:`backend/server.js` 是骨架。它演示了三件事:
  1. `GET /healthz` 健康检查;
  2. `POST /hooks/customer-created` 接收 CRM 的**签名事件**(校验 `X-Plugin-Signature`);
  3. 用 **OAuth `client_credentials`** 拿插件令牌 → 调 **`/plugin/gateway/**`** 反向读写 CRM 数据(以"安装者"身份,数据权限生效)。
  本地跑:`cd backend && node server.js`。

## 2. 拿开发者密钥(自助)

打开市场前台 `http://localhost:8090` → **开发者** → **注册**(团队名 + 邮箱 + 密码)→ 拿到一把 `wk_pub` 密钥。
或命令行:
```bash
curl -XPOST http://localhost:8095/api/dev/v1/auth/register -H 'Content-Type: application/json' \
  -d '{"email":"you@corp.com","password":"supersecret","name":"Finance Dev"}'
# → 返回 apiKey = wk_pub_...
```

## 3. 发布(一条命令)

```bash
# 自助登录 + 发布;带上 ADMIN_TOKEN 可在本地顺手通过审核并上架
API=http://localhost:8095 EMAIL=you@corp.com PASSWORD=supersecret ADMIN_TOKEN=dev-admin-token \
  ./publish.sh
```
脚本做的事:登录拿 key → 注册插件(type=ai_app)→ 即时校验 manifest → 把 `backend/` 打包成 artifact → **上传并签名版本**(不可变)→(可选)运营审核通过 → 上架。
不带 `ADMIN_TOKEN` 时,版本会停在"待审核",由运营在 `运营/审核` 控制台通过。

也可以在 UI 里走 **开发者 → 发布向导**:选 type → 编辑/校验 manifest → 上传/签名 → 上架。

## 4. 被实例安装 / 链接到 CRM

租户管理员在 CRM 里安装本插件时,WukongMarket 下发 **InstallBundle**:
- `clientId` + 一次性 `clientSecret`(OAuth 凭证)
- 已签名的 `versionMetadata`(实例验签后才安装)
- `requestedScopes` / `endpoints` / `licenseKey`

把拿到的 `clientId` / `clientSecret` + 你的 **CRM 地址**配置到后端环境变量,后端即可跑通"令牌→网关"链路:
```bash
CRM_BASE_URL=https://你的CRM \
PLUGIN_CLIENT_ID=plg_xxx PLUGIN_CLIENT_SECRET=wk_sec_xxx \
node backend/server.js
```

> ⚠️ 现状:市场这端(发布/签名/安装包/OAuth 预置/许可)已就绪。让你的**真实悟空 CRM** 自动去调 `/install`、验签、注册客户端、应用 manifest、心跳的那段(契约里的 **Marketplace Client / P1-d**),要在 **CRM 仓库**里实现。在它就绪前,可用 `wk_inst` 实例密钥手动调 `/install` 验证整条链。

## 速查:本地端口
| | |
|---|---|
| 市场前台 UI | http://localhost:8090 |
| 市场 API | http://localhost:8095 |
| 运营 admin token(本地) | `dev-admin-token` |

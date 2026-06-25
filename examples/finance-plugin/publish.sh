#!/usr/bin/env bash
# 一键发布"财务管理"示例插件到 WukongMarket。
#
# 用法:
#   API=http://localhost:8095 DEV_KEY=wk_pub_xxx ./publish.sh
#   # 没有 key?用邮箱密码自助注册/登录拿一把:
#   API=http://localhost:8095 EMAIL=you@corp.com PASSWORD=supersecret ./publish.sh
#   # 想顺手通过审核+上架(本地演示),再带上运营 token:
#   API=http://localhost:8095 EMAIL=... PASSWORD=... ADMIN_TOKEN=dev-admin-token ./publish.sh
set -euo pipefail
cd "$(dirname "$0")"
export PYTHONUTF8=1   # 让 Windows 上的 Python 用 UTF-8 读文件/stdin(manifest 含中文)

API="${API:-http://localhost:8095}"
DEV_KEY="${DEV_KEY:-}"
ADMIN_TOKEN="${ADMIN_TOKEN:-}"
PID=$(python -c "import json;print(json.load(open('manifest.json'))['plugin']['id'])")
VER=$(python -c "import json;print(json.load(open('manifest.json'))['plugin']['version'])")
jget(){ python -c "import sys,json;d=json.load(sys.stdin);print(eval(\"d$1\"))"; }

# 0) 没 DEV_KEY 就用邮箱密码自助登录/注册拿一把
if [ -z "$DEV_KEY" ]; then
  : "${EMAIL:?需要 DEV_KEY 或 EMAIL+PASSWORD}"; : "${PASSWORD:?需要 PASSWORD}"
  DEV_KEY=$(curl -s -XPOST "$API/api/dev/v1/auth/login" -H 'Content-Type: application/json' \
    --data-binary "{\"email\":\"$EMAIL\",\"password\":\"$PASSWORD\"}" | jget "['apiKey']" 2>/dev/null || true)
  if [ -z "$DEV_KEY" ]; then
    echo "· 登录失败,尝试注册新账号…"
    DEV_KEY=$(curl -s -XPOST "$API/api/dev/v1/auth/register" -H 'Content-Type: application/json' \
      --data-binary "{\"email\":\"$EMAIL\",\"password\":\"$PASSWORD\",\"name\":\"Finance Dev\"}" | jget "['apiKey']")
  fi
fi
echo "· 开发者密钥就绪: ${DEV_KEY:0:14}…"
AUTH="Authorization: Bearer $DEV_KEY"

# 1) 注册插件 listing(已存在则忽略)
echo "· 注册插件 $PID (type=ai_app)…"
curl -s -XPOST "$API/api/dev/v1/plugins" -H "$AUTH" -H 'Content-Type: application/json' --data-binary @- >/dev/null <<JSON || true
{"pluginId":"$PID","name":"财务管理","summary":"应收账款/信用额度/账期与财务助手","category":"finance","type":"ai_app","pricingModel":"free"}
JSON

# 2) 即时校验 manifest
echo -n "· 校验 manifest: "
curl -s -XPOST "$API/api/dev/v1/manifest/validate?type=ai_app" -H "$AUTH" -H 'Content-Type: application/json' --data-binary @manifest.json | jget "['valid']"

# 3) 把后端打包成 artifact(zip),上传 + 签名版本
python -c "import zipfile,os; z=zipfile.ZipFile('artifact.zip','w',zipfile.ZIP_DEFLATED); [z.write(os.path.join(r,f), os.path.relpath(os.path.join(r,f),'backend')) for r,_,fs in os.walk('backend') for f in fs]; z.close()"
echo -n "· 上传+签名 v$VER: "
curl -s -XPOST "$API/api/dev/v1/plugins/$PID/versions" -H "$AUTH" \
  -F "manifest=@manifest.json;type=application/json" -F "artifact=@artifact.zip;type=application/zip" \
  | python -c "import sys,json;d=json.load(sys.stdin);print('version='+str(d.get('version')),'signed='+str(d.get('signed')),'sha='+str(d.get('contentHash'))[:12])"
rm -f artifact.zip

# 4) (可选)运营审核通过
if [ -n "$ADMIN_TOKEN" ]; then
  RID=$(curl -s "$API/api/admin/v1/reviews" -H "Authorization: Bearer $ADMIN_TOKEN" \
    | python -c "import sys,json;d=json.load(sys.stdin);ids=[r['id'] for r in d if r['pluginId']=='$PID'];print(ids[0] if ids else '')")
  if [ -n "$RID" ]; then
    curl -s -o /dev/null -XPOST "$API/api/admin/v1/reviews/$RID/approve" -H "Authorization: Bearer $ADMIN_TOKEN" -H 'Content-Type: application/json' -d '{"reviewer":"ops"}'
    echo "· 运营已审核通过 (review #$RID)"
    # 5) 上架
    curl -s -o /dev/null -XPOST "$API/api/dev/v1/plugins/$PID/listing?listed=true" -H "$AUTH"
    curl -s "$API/api/v1/plugins/$PID" | python -c "import sys,json;d=json.load(sys.stdin);print('· 已上架:',d.get('name'),'· 最新版本',d.get('latestVersion'),'· 信任档',d.get('trustTier'))" || true
  fi
else
  echo "· 版本已提交,等待运营审核通过后即可上架(带 ADMIN_TOKEN 可在本地自动通过)。"
fi

# WukongMarket

Centralized, closed-source SaaS **control plane** (marketplace) for the plugin platform of an
open-source AI CRM. WukongMarket implements the **server side** of the integration contract; the CRM
instance runs a Marketplace Client that consumes it.

- **Authoritative spec:** [`docs/INTEGRATION_CONTRACT.md`](docs/INTEGRATION_CONTRACT.md) (v1).
- **Stack:** Java 21 / Spring Boot 3.3.12 / PostgreSQL / S3-compatible object storage (MinIO in dev).

## Authority split (the line that avoids the common mistake)

| Concern | Owner |
|---|---|
| Catalog, versions, artifacts, **signing**, licensing, developer identity, OAuth-client *provisioning* | **WukongMarket** (this repo) |
| OAuth **token issuance**, scope **enforcement**, data access | **CRM instance** |

WukongMarket never issues CRM access tokens. It signs every plugin version; instances pin the public
key and verify before install.

## Modules

- **`wukong-plugin-contract`** — dependency-free shared library: the v1 manifest model, control-plane
  DTOs, and the signing scheme (`SignatureVerifier` + `SignatureSigner`). Depended on by **both**
  this repo and the CRM so the wire shapes and signature encoding cannot drift (contract §9).
- **`wukong-market-server`** — the Spring Boot control-plane service.

## Milestones

| | Scope | Status |
|---|---|---|
| M0 | Scaffold (multi-module, Postgres, object storage, contract lib) | ✅ done |
| M1 | Registry + public catalog API (§2.1–2.4) | ✅ done |
| M2 | Signing + artifact distribution/CDN (§4) | ✅ done |
| M3 | Developer Portal + manifest-v1 validation (reject reserved AI-app codes) | ✅ done |
| M4 | Install bundle + OAuth client provisioning + licensing/heartbeat (§2.5/2.6) | ✅ done |
| M5 | Review/Moderation + Billing | ✅ done |
| M6 | Instance/tenant registration → API keys | ✅ done |

## Surfaces by audience

- **Public / instance-facing (`/api/v1`)** — catalog, plugin/version/manifest/artifact (anonymous);
  `POST /plugins/{id}/install` and `POST /licenses/heartbeat` (Bearer **instance** key); `GET /signing/keys`.
- **Developer Portal (`/api/dev/v1`)** — Bearer **`wk_pub`** key: register plugin, `manifest/validate`,
  upload+sign version (multipart), version timeline, listing, key management.
- **Operator/Admin (`/api/admin/v1`)** — Bearer **admin token**: onboard developers + instances, issue keys.

## Run locally

```bash
# 1. start dependencies (Postgres + MinIO)
docker compose up -d

# 2. run the server with the local profile (seeds a sample plugin)
cd wukong-market-server
mvn spring-boot:run -Dspring-boot.run.profiles=local
# or, with the jar:  java -jar target/wukong-market-server.jar --spring.profiles.active=local
```

### Try the M1 API

```bash
curl 'http://localhost:8080/api/v1/catalog?q=invoice'
curl 'http://localhost:8080/api/v1/plugins/acme.invoice-sync'
curl 'http://localhost:8080/api/v1/plugins/acme.invoice-sync/versions/1.1.0'
curl 'http://localhost:8080/api/v1/plugins/acme.invoice-sync/versions/1.1.0/manifest'
curl -OJ 'http://localhost:8080/api/v1/plugins/acme.invoice-sync/versions/1.1.0/artifact'
# M2: the public signing key(s) to pin on the instance (verify before install)
curl 'http://localhost:8080/api/v1/signing/keys'
```

## Signing & distribution (M2)

- Every version is **signed** at publish: `contentHash = sha256(artifact)`, `signature` over the
  lowercase-hex hash with `SHA256withRSA` (encoded once in the shared `SignatureScheme`). The instance
  recomputes the hash and verifies the signature against a **pinned** public key before install (§4).
- The **private key** is injected at runtime from a secret store / KMS — `WUKONG_SIGNING_PRIVATE_KEY_PEM`
  or `WUKONG_SIGNING_PRIVATE_KEY_PATH` (PKCS#8 PEM). Never committed. For local dev,
  `wukong.signing.dev-ephemeral-key=true` generates a throwaway key on startup.
- `GET /api/v1/signing/keys` publishes the public key(s) for operators to pin **out-of-band** (§4.5 —
  the instance must not auto-trust an in-band key).
- **Versions are immutable**: re-publishing `(pluginId, version)` is rejected (`version_conflict`);
  re-fetch returns identical `contentHash`/`signature`.
- **Distribution** (`wukong.distribution.mode`): `direct` streams bytes; `redirect` returns `302` to a
  short-lived presigned (CDN) URL.

## Build & test

```bash
mvn verify                      # full multi-module build + tests
# no local JDK? build in a container:
docker run --rm -v "$PWD":/w -w /w maven:3.9-eclipse-temurin-21 mvn -q -ntp verify
```

## Configuration

All via `application.yml` / env vars (`WUKONG_*`). Storage type is `s3` (MinIO/S3) or `memory`.

## Security

The signing **private key** lives in a KMS / secret store and is injected at runtime (M2) — it is
**never** committed. `.gitignore` blocks `*.pem`/`*.key`/`.env`. Reserved AI-app codes
(`general, crm, product, project, knowledge, address_book, relation`) are rejected at publish (M3).

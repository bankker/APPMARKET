# WukongMarket — Product Design Notes

Derived from the product design set (`悟空市场产品设计`, 14 hi-fi screens). The authoritative
**API/contract** remains [`INTEGRATION_CONTRACT.md`](INTEGRATION_CONTRACT.md); this file captures the
**product/UX intent** that guides milestones M3–M6 and proposes additive (non-breaking) extensions.

## 1. Information architecture — two orthogonal axes

- **Browse axis = functional `category`** (the user's language for finding solutions).
- **Filter axis = `type` (形态)** — the technical form, which **deterministically derives a trust tier**
  and the install flow.

**Categories (10):** Sales, Customer Insight, Marketing, Finance & Billing, Comms, Knowledge,
Analytics, Automation, Verticals, Admin & Security.

## 2. `type` ⇒ `trustTier` ⇒ install UX  (core model)

A signature is **required for every tier**. The publish flow asserts the declared `type` matches what
the manifest actually declares.

| `type` | `trustTier` | install UX |
|---|---|---|
| `theme`, `data_extension`, `automation` | **declarative** (green) | confirm & install; declarative only, no external process |
| `ai_skill`, `ai_provider`, `integration`, `ai_app` | **connected** (blue) | per-scope consent; OAuth/webhook; instance holds tokens |
| `ui_module`, `widget` | **sandboxed** (purple) | strict review + review-status + UI-surface disclosure + iframe sandbox |

**CTA color = trustTier semantic color** (green/blue/purple); brand "clay" is reserved for generic
marketplace actions (browse, retry). Permissions, versions, signature digests, and manifest are
always rendered in a mono font ("code = trustworthy").

## 3. Trust & transparency (drives signing — M2)

- **Signature/verification states** shown before install:
  - *Verified*: `sha256 8f3a…c019 ✓`, `cert: valid`, publisher (e.g. official) — green shield.
  - *Official publisher*: blue badge appended to the name (distinct from third-party "verified").
  - *Failed*: shows **expected vs got** hash and **blocks install** — red shield.
- **Version timeline** is **immutable · signed**; each row shows `sha256 <hash> · 签名者 <publisher>`.
- **License grace**: if the marketplace is unreachable, installed plugins keep running for a **7-day
  grace** (matches contract §6 `graceSeconds: 604800`).

## 4. Three portals (role-split, shared catalog/detail)

- **Consumer portal** (CRM tenant admin): Home → Category/Search (category + type filter) → Plugin
  Detail → Install + consent (3 tiers) → installed-plugin management/revoke → Account & Billing.
- **Developer portal**: publish wizard (`select type → edit manifest → live validation → upload/sign
  → list`), manifest editor with live validation incl. **type⇔manifest consistency**, version
  management / signed timeline, install & revenue analytics, **API Key** (`publish · sign` scope;
  shown once; cannot access any CRM instance data — reinforces the authority split).
- **Ops/Review console**: review queue, permission & UI-surface review, **signature/compliance gate**,
  listing governance (list/unlist), revenue settlement / payouts.

## 5. How this maps to milestones

- **M2 (now):** signing service + signed immutable versions + signature exposure + distribution. The
  trust visualization consumes `contentHash` / `signature` / `signingKeyId` (already in
  `VersionMetadata`) plus publisher identity.
- **M3:** Developer Portal — publish wizard, manifest live-validation, **reject reserved AI-app
  codes**, **type⇔manifest consistency check**, `publish·sign` API keys.
- **M4:** install bundle + OAuth provisioning + licensing/heartbeat + 7-day grace.
- **M5:** Ops/Review console + billing/payouts.
- **M6:** instance/tenant registration → instance API keys.

## 6. Proposed contract extension (additive, v1.1 — NOT yet applied)

The public v1 wire DTOs are unchanged. The design needs `type` and its derived `trustTier` (and a
publisher/official signal) on catalog/detail. Because `CatalogItem`/`PluginDetail` are shared with the
CRM, adding fields is a **contract change** and must be done deliberately:

- Add `type` (enum above) and `trustTier` (`declarative|connected|sandboxed`) to `CatalogItem` and
  `PluginDetail`; add `publisher { name, verified, official }`.
- These are additive and tolerated by the CRM parser (`fail-on-unknown=false`), but should still bump
  the contract to **v1.1** and be mirrored in both repos.

Until then, `type`/`trustTier` live as **marketplace-internal** attributes (set at publish in M3) and
are not emitted on the v1 public API.

# FREEFLIX

A native Android streaming discovery and playback platform for legally free-to-watch **UK and US movies and television series released from 1990 onwards**.

FREEFLIX maintains its own searchable catalogue, discovers titles from approved source connectors, verifies territory-specific availability, and plays content inside the app only where the source explicitly permits native playback.

## Product scope

- **Catalogue origin:** UK and US productions only.
- **Release years:** 1990 onwards.
- **Content:** Movies, television series, seasons, episodes and documentaries; live TV is a separate future integration.
- **Initial viewing territory:** South Africa, with territory-aware expansion.
- **Playback:** AndroidX Media3 for authorised direct streams; official provider SDK/player or external handoff where required.
- **Discovery:** Manual **Scan for Updates** plus scheduled scans after source connectors are approved.
- **Initial client:** Native Android (Kotlin + Jetpack Compose).

Catalogue origin and viewing rights are separate checks. A title is not playable in South Africa merely because it is free in the UK or US.

## Legal and technical rules

1. No unauthorised rebroadcasting, stream extraction, DRM circumvention, paywall bypass or access-control evasion.
2. Every offer must have a traceable source, playback method, rights basis, territory restrictions and a current verification timestamp.
3. Public reachability does not grant permission to reuse media.
4. Use provider-approved APIs, feeds, SDKs, official embeds or explicitly authorised direct streams.
5. Expired or unavailable offers are marked accordingly, never silently replaced with unverified mirrors.

## Architecture

- **Android:** Kotlin, Jetpack Compose, AndroidX Media3.
- **Database/Auth:** Supabase PostgreSQL and Auth.
- **Private ingestion data:** Source registry, terms reviews, scan jobs/events, external IDs, stream offers and territory checks in the unexposed `private` schema.
- **Public catalogue:** Published titles, seasons, episodes, approved artwork and territories with RLS-protected read access.
- **User data:** Watchlist and watch history restricted to each registered user.
- **Discovery workers:** Python connector workers for approved APIs, feeds and documented catalogues.
- **Operations:** GitHub Actions CI, migration files and security/performance checks.

## Scan for Updates

The scanner will load approved connectors, query permitted endpoints, normalize and deduplicate eligible titles, record provenance, validate availability and report additions, changes, failures and expired offers. It must not crawl behind logins, defeat bot protections or extract protected stream URLs.

## Repository layout

```
app/                       Native Android app
supabase/migrations/       Versioned database migrations
supabase/tests/            Database policy and schema tests
backend/functions/         Supabase Edge Functions
backend/workers/           Discovery and validation workers
backend/connectors/        Approved source connector implementations
docs/                      Architecture, product and provider qualification
```

## Current status

- Android foundation, catalogue domain models and source connector contract are committed.
- Supabase PEND is now the FREEFLIX backend; initial catalogue/security schema is applied.
- Database includes 14 tables across public and private schemas, with 3 supported viewing territories (GB, US, ZA).
- Public catalogue reads are RLS-protected; watchlist/history are restricted to registered users.
- Provider/scan/offer records are isolated in the unexposed private schema for trusted backend access.
- Two initial source candidates (Internet Archive and Wikimedia Commons) are registered as research-required only; every permission remains disabled. No provider is approved for production playback, and no real title catalogue or playable streams have been populated.
- Android Supabase catalogue connection and the `catalogue-offers` / `scan-enqueue` Edge Functions are deployed.\n- The Python scanner core is committed; persistent worker execution and the first approved provider connector remain future sprint work.

## Development

See `docs/product/MASTER_SPRINT_PLAN.md` for sprint status and acceptance criteria. Never place Supabase service-role/secret keys in Android or commit credentials.

## Verified-offer endpoint

The deployed `catalogue-offers` Edge Function accepts a title UUID and territory (ZA, GB or US). It returns only current, approved free/free-with-ads offers. Its internal SQL RPC is executable only by `service_role`; no service key is shipped in the Android app. See `docs/architecture/catalogue-offers-endpoint.md`.
\n\n## Protected scan enqueue\n\nThe deployed `scan-enqueue` Edge Function creates idempotent scan-run rows only for sources that pass the source-registry approval and permission gates. It uses a service-role-only, `SECURITY INVOKER` SQL RPC. The function fails closed until the backend-only `FREEFLIX_SCAN_SECRET` is configured. It queues work only; a persistent worker still needs to claim and execute the jobs. See `docs/architecture/scan-enqueue-endpoint.md`.\n
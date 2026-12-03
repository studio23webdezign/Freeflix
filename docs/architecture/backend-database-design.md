# FREEFLIX backend database design

**Status:** Sprint 2 design specification — not yet applied to a Supabase project.

This document is the schema contract for the first backend migration. It deliberately separates catalogue metadata, source permissions, stream offers, verification history and user-owned data.

## Design principles

- Use UUID primary keys for internal records and unique provider IDs for source-specific records.
- Store production origin independently from source/provider country and viewing territory.
- Keep one title record when an offer expires; availability belongs to an offer/check, not to the title.
- Treat source discovery permission, metadata reuse, artwork reuse and playback permission as separate capabilities.
- Use UTC timestamps (timestamptz) for all server-side times.
- Store canonical ISO 3166-1 alpha-2 territory codes.
- Never put service-role credentials in Android or other public clients.
- Public catalogue access is read-only. All ingestion and source administration are server-side operations.

## Tables

| Table | Purpose | Important constraints |
|---|---|---|
| territories | Supported viewing markets | Unique two-letter code; enabled flag |
| sources | Provider registry and current approval state | Unique slug; HTTPS homepage; review status; enabled only after approval |
| source_terms_reviews | Immutable review history | Source FK; terms URL; reviewer; review date; separate discovery, metadata, artwork, embed, direct playback and commercial permissions |
| scan_runs | Manual/scheduled scan lifecycle | Source FK; status; trigger; start/end; counters; idempotency key |
| scan_events | Per-source scan diagnostics | Scan FK; severity; event code; safe message; provider reference |
| titles | Canonical movies, series and documentaries | Year >= 1990; production countries contain GB or US; unique canonical key |
| title_external_ids | IDs from metadata providers | Unique (provider, external_id); title FK |
| seasons | Series seasons | Series FK; season number >= 0; unique (series, season_number) |
| episodes | Series episodes | Season FK and series FK; episode number > 0; unique (season, episode_number) |
| artwork | Poster/backdrop/logo metadata | Title FK; HTTPS image/source URLs; rights state and attribution/licence evidence |
| stream_offers | Provider watch options | Title/source FKs; official URL; offer type; playback method; territory set; rights state |
| stream_checks | Append-only availability verification history | Offer FK; territory; result; checked_at; expires_at; provider response reference |
| user_watchlist | User-owned saved titles | Auth user FK; title FK; unique (user, title) |
| watch_history | User-owned progress/history | Auth user FK; title FK; optional episode FK; progress >= 0; updated_at |

Live channels are intentionally not forced into the title release-year rule. If live TV is added, model it as a separate channel/stream entity with its own provider rights and territory checks.

## Important relationships

- titles 1—many title_external_ids, seasons, artwork, and stream_offers.
- seasons 1—many episodes.
- sources 1—many source_terms_reviews, scan_runs, and stream_offers.
- scan_runs 1—many scan_events.
- stream_offers 1—many stream_checks.
- auth.users 1—many user_watchlist and watch_history.

## Availability contract

An offer is not currently verified merely because it has a watch URL. A free badge requires all of the following:

1. Offer type is FREE or FREE_WITH_ADS.
2. The latest successful check for the viewer's territory returns the corresponding free status.
3. Rights status is approved and the source's current terms review allows the selected playback route.
4. The check has not expired.
5. The offer is not library-membership-required or trial-only.

The app must not infer South African availability from a UK/US provider catalogue. A free offer may still require a user account; that fact is displayed separately.

## API boundary

- Android uses only the Supabase project URL and publishable key, supplied through local/CI environment configuration.
- Catalogue endpoints expose published title metadata and territory-filtered offers only.
- Scan creation, ingestion, source review and stream-check writes are performed by trusted backend workers or Edge Functions.
- Never expose a service-role/secret key in the Android APK.
- Paginate catalogue search with a stable cursor or deterministic order; do not rely on unbounded table reads.

## Supabase Data API and RLS notes

Supabase changed the default exposure of newly created public-schema tables: new tables are not automatically exposed to the Data API. The first migration must explicitly grant only the required read access to published catalogue tables if the Data API is used, and enable RLS on every exposed table. See the [Supabase Data API security guide](https://supabase.com/docs/guides/api/securing-your-api) and [RLS guide](https://supabase.com/docs/guides/database/postgres/row-level-security).

## Project status

The connected Supabase account currently lists projects for other work, but no project named FREEFLIX is available. Do not apply this schema to an unrelated project. Select or create a dedicated FREEFLIX project before running migrations.

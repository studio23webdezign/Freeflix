# FREEFLIX backend database design

**Status:** Initial schema applied to Supabase PEND. Migration files are committed under `supabase/migrations/`.

## Schema boundaries

### Public schema (Data API, least-privilege)
- `territories`: enabled viewing markets (GB, US, ZA).
- `titles`: canonical UK/US-origin movies, series and documentaries; only published rows are readable.
- `seasons`, `episodes`: episodic hierarchy; readable only for published series.
- `artwork`: public read only when the artwork rights status is approved and the parent title is published.
- `user_watchlist`, `watch_history`: authenticated, registered-user-owned rows only.

### Private schema (not exposed through Data API)
- `sources`, `source_terms_reviews`: provider registry and immutable permission review history.
- `scan_runs`, `scan_events`: scan lifecycle and diagnostics.
- `title_external_ids`: provider and metadata-source identifiers.
- `stream_offers`, `stream_checks`: offer rights, playback method and territory-specific availability verification.

The `private` schema has no usage grant for `anon` or `authenticated`; trusted backend access is granted to `service_role`. Do not add it to Supabase's exposed schemas.

## Core constraints

- UUID internal identifiers and unique canonical/provider IDs.
- ISO alpha-2 viewing territories.
- Release year >= 1990; production countries must contain GB or US and cannot contain other countries in this initial catalogue.
- Title origin is separate from provider country and viewer territory.
- Season/episode structure is relational, not flattened.
- Every offer has offer type, availability state, playback method, territory list, rights status and verification timestamps.
- A stream URL alone never implies rights or availability.
- User watchlist/history foreign keys reference `auth.users`; RLS checks `auth.uid()` and excludes anonymous Auth sessions.

## Security model

- RLS enabled on every public table.
- Explicit client grants: read only for public catalogue tables; own-row CRUD for watchlist/history.
- No client grants on private ingestion tables.
- No service-role/secret key in Android.
- Private source/scan/offer operations are performed by trusted Edge Functions/workers.
- No raw provider payloads, internal diagnostics or unreviewed offers are exposed through public tables.

## Availability contract

A free badge requires a current, territory-matched verification, approved rights, a permitted playback route, and no library-membership/trial-only restriction. South African availability must be checked independently; UK/US catalogue availability is not enough.

## Migration history note

PEND was previously used by the PEND application. Its application tables/functions/types were removed after explicit user approval; Supabase-managed Auth, Storage, Realtime, Vault and extension infrastructure were preserved. The legacy PEND migration history remains in Supabase's managed migration ledger. FREEFLIX migrations are separately named and versioned.

# FREEFLIX

A native Android streaming discovery and playback platform for legally free-to-watch **UK and US movies and television series released from 1990 onwards**.

FREEFLIX is designed to maintain its own searchable catalogue, discover newly available titles from approved source connectors, verify playback availability, and play content inside the app wherever the source explicitly permits native playback.

## Product scope

- **Catalogue territories:** United Kingdom and United States content only.
- **Release years:** 1990 onwards.
- **Content:** Movies, television series, seasons, episodes, documentaries and eligible live channels.
- **Playback:** In-app playback for authorised direct media streams; official provider players/SDKs for services that require them.
- **Discovery:** Manual **Scan for Updates** plus configurable scheduled scans.
- **Initial client:** Native Android.

The initial user market may include viewers outside the UK and US, but catalogue origin and viewing rights are separate checks. A title is only marked playable when its source permits playback in the viewer's territory.

## Core principles

1. No unauthorised rebroadcasting, stream extraction, DRM circumvention, paywall bypass or access-control evasion.
2. Every playable item must have a traceable source, playback method, rights basis, territory restrictions and last verification timestamp.
3. A source being publicly reachable does not automatically grant permission to reuse its media.
4. Provider-specific content must use the provider's approved API, SDK, embed or playback integration.
5. Unavailable or expired playback references are marked unavailable; they are not silently replaced with unverified mirrors.

## Planned architecture

- **Android app:** Kotlin, Jetpack Compose.
- **Playback:** AndroidX Media3 / ExoPlayer for compatible authorised media; provider SDKs or official players where required.
- **Backend:** Supabase (PostgreSQL, Auth, Edge Functions).
- **Discovery workers:** Python connector workers for approved APIs, feeds and documented catalogues.
- **Metadata:** Licensed metadata providers and source-provided metadata, subject to their terms.
- **Operations:** Source registry, scan jobs, scan logs, stream checks and catalogue moderation.

## Scan for Updates

The scanner will:

1. Load enabled source connectors from the source registry.
2. Query approved discovery endpoints and feeds.
3. Normalize titles, release years, countries, seasons and episodes.
4. Deduplicate records using provider IDs and metadata matching.
5. record source provenance and rights/playback conditions.
6. Validate availability using each provider's permitted method.
7. Update the catalogue and report additions, changes, failures and unavailable items.

The scanner must not crawl behind logins, defeat bot protections, extract protected stream URLs, or probe undocumented endpoints in ways prohibited by a provider.

## Initial repository layout

```
android/                 Native Android application
backend/
  migrations/            Database migrations
  functions/             Supabase Edge Functions
  workers/               Discovery and validation workers
  connectors/             Approved source connector implementations
docs/
  architecture/           Architecture decisions and diagrams
  sources/                Source registry and provider assessments
  product/                Product requirements and UX notes
```

## Development milestones

- [ ] Confirm architecture and supported Android baseline.
- [ ] Create native Android application shell.
- [ ] Define catalogue, source, scan and playback database schema.
- [ ] Implement source connector contract and source registry.
- [ ] Add first approved public-domain/openly licensed media connector.
- [ ] Implement scan job lifecycle and **Scan for Updates** UI.
- [ ] Implement native Media3 playback for compatible authorised streams.
- [ ] Add title, series, season and episode catalogue screens.
- [ ] Add territory-aware availability and stream health checks.
- [ ] Add scheduled scans, monitoring and user watchlists.

## Status

Android application foundation and catalogue domain models are committed. CI builds the debug APK; JVM unit tests are being added to the CI gate. Sprint 2 database design and RLS policy specifications are documented, but no dedicated FREEFLIX Supabase project has been selected or modified. No provider is yet approved for production playback, and the catalogue is not populated with live offers.

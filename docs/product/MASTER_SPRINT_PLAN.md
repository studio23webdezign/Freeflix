# FREEFLIX — Master Sprint Plan

**Product:** FREEFLIX  
**Platform:** Native Android first  
**Repository:** studio23webdezign/Freeflix  
**Status:** Sprint 0 foundation committed; CI green; Sprint 1 domain model complete; Sprint 2 preparation underway  
**Catalogue rule:** UK- and US-origin productions, release year 1990 onward  
**Playback market for initial validation:** South Africa, with territory-aware expansion

This is the source of truth for sprint scope. A sprint is complete only when its acceptance criteria pass and the work is committed. A UI screen with mock data does not count as a completed integration.

## Product principles

- Build a real native Android application using Kotlin, Jetpack Compose and AndroidX Media3 where permitted.
- Catalogue discovery and playback rights are separate facts.
- Only use provider-approved APIs, feeds, SDKs, official embeds or explicitly authorised direct streams.
- Never bypass DRM, paywalls, access controls, geoblocking or provider terms.
- Every title and stream has provenance, territory, rights and verification metadata.
- A title is not labelled “Watch free” unless the free offer and playback route are verified for the user's territory.
- Keep unavailable catalogue records where useful, but clearly label them unavailable.
- The initial catalogue is UK/US-origin content from 1990 onward; the initial playback test territory is South Africa.

## Definition of done — applies to every sprint

- [ ] Scope and acceptance criteria are written before implementation.
- [ ] Code is committed to the Freeflix repository.
- [ ] Automated tests are added or updated.
- [ ] Build / CI is green, or a specific blocker is documented.
- [ ] No API keys, passwords, signing keys or private credentials are committed.
- [ ] Errors, empty states, loading states and offline/network failure states are handled.
- [ ] Rights, source and territory implications are documented.
- [ ] No placeholder data is represented as real catalogue availability.
- [ ] README and sprint status are updated.
- [ ] Manual Android test notes are recorded for user-facing changes.

## Sprint 0 — Repository and engineering foundation

**Status:** In progress

- [x] Create public GitHub repository.
- [x] Add product README and .gitignore.
- [x] Add Gradle Android project structure.
- [x] Add Kotlin / Compose application entry point.
- [x] Add initial Home, Movies, Series, Search and My List navigation.
- [x] Add AndroidX Media3 dependencies.
- [x] Add GitHub Actions Android build workflow.
- [x] Define source connector and source model contracts.
- [x] Document provider eligibility and scanning lifecycle.
- [x] Confirm CI result and fix any compile failures.
- [ ] Add Gradle wrapper executable scripts and wrapper JAR so clean checkouts can build.
- [ ] Add app icon, adaptive icon and launch theme.
- [ ] Add app-level navigation architecture and ViewModel state.
- [x] Add baseline JVM unit-test setup; instrumentation tests remain future work.
- [ ] Add release / debug build configuration and package naming review.
- [ ] Add contribution and local build instructions.

**Acceptance:** A clean checkout builds a debug APK in CI; app launches without crashing; navigation works; no sample item is presented as a real playable title.

## Sprint 1 — Product design and catalogue data model

**Status:** Domain model complete; information architecture checklist remains open.

- [ ] Finalise app information architecture and screen flows.
- [x] Define title, film, series, season, episode, documentary and live-channel models (live channels qualified separately).
- [x] Define country of production separately from provider country and availability territory.
- [x] Define release-year rule (1990 inclusive; unknown dates held for review).
- [x] Define canonical title IDs and external ID fields; cross-provider matching implementation remains in Sprint 4.
- [x] Define metadata provenance and last-updated fields.
- [x] Define artwork rights and attribution fields, with reuse validation.
- [x] Define stream offer and playback method models.
- [x] Define availability states: unknown, free, free-with-ads, library-access, paid, unavailable, expired, region-restricted, rights-review.
- [x] Define source trust/approval states and gate production scans on approved reviews.
- [x] Create catalogue validation rules and unit-test fixtures.
- [x] Write schema and API contract documentation.

**Acceptance:** Data model supports movies and episodic series without flattening seasons/episodes; every stream offer can be traced to a provider and territory; year and origin rules are test-covered.

## Sprint 2 — Backend, database and authentication

**Status:** Preparation underway; no production database has been changed.

- [ ] Confirm the target Supabase project and environment configuration.
- [ ] Create migrations for sources, source_terms_reviews, scan_runs, scan_events, titles, title_external_ids, seasons, episodes, artwork, stream_offers, stream_checks and territories.
- [ ] Add constraints, indexes and foreign keys.
- [ ] Add row-level security policies.
- [ ] Separate public catalogue reads from admin/source-management writes.
- [ ] Add admin roles and protected operations.
- [ ] Add API/Edge Function contract for catalogue search and detail.
- [ ] Add user watchlist and watch-history tables (optional sign-in where possible).
- [ ] Add migration tests and database seed fixtures.
- [ ] Document backup, retention and secret management.

**Acceptance:** Migrations run from an empty database; RLS prevents unauthorised writes; catalogue API returns paginated, filterable records; secrets are not in the Android app.

## Sprint 3 — Source registry and legal/technical qualification

- [ ] Build source registry UI/API.
- [ ] Add source review workflow: discovered → research required → approved → integrated → suspended/rejected.
- [ ] Record source owner, official URL, origin country, terms URL, review date and reviewer.
- [ ] Record permitted discovery method and playback method independently.
- [ ] Record whether commercial use, in-app embedding, direct playback and metadata reuse are allowed.
- [ ] Record geographic availability, including South Africa.
- [ ] Add per-source rate limits, request headers and attribution requirements.
- [ ] Create provider-specific connector interface and contract tests.
- [ ] Qualify first two sources before building their connectors.
- [ ] Do not scrape sites or extract hidden stream URLs where prohibited.

**Acceptance:** No source can enter production without documented rights/terms review, permitted integration method and territory policy.

## Sprint 4 — Discovery and catalogue ingestion

- [ ] Build Python worker service and job queue.
- [ ] Add scheduled and manual scan job types.
- [ ] Implement provider-specific discovery adapters.
- [ ] Normalize titles, years, countries, genres, runtime, synopsis, cast and episode structure.
- [ ] Filter to UK/US production origin and year >= 1990.
- [ ] Preserve title records when an offer expires.
- [ ] Deduplicate records across sources without merging distinct versions/remakes.
- [ ] Store metadata provenance and source attribution.
- [ ] Store artwork source and reuse rights.
- [ ] Add ingestion metrics, retries, backoff and dead-letter handling.
- [ ] Add scan summaries and per-item warnings.

**Acceptance:** A scan ingests eligible titles, rejects out-of-scope records, deduplicates correctly and records source provenance; repeat scans are idempotent.

## Sprint 5 — Availability verification and Scan for Updates

- [ ] Implement provider-approved availability checks.
- [ ] Check territory-specific free status and offer type.
- [ ] Verify playback route without bypassing access controls.
- [ ] Store checked-at timestamp, result, reason and provider response reference.
- [ ] Expire stale checks using source-specific TTLs.
- [ ] Implement Scan for Updates in the Android app.
- [ ] Show queued, running, completed, partial and failed scan states.
- [ ] Show newly discovered, changed and unavailable counts.
- [ ] Prevent duplicate concurrent scans per source.
- [ ] Add scan history and error detail.
- [ ] Add scheduled background scans and user-controlled refresh limits.

**Acceptance:** User can start a scan, see progress/results, and catalogue availability changes only from verified provider responses.

## Sprint 6 — Native catalogue experience

- [ ] Build Home discovery rails from real API results.
- [ ] Build Movies with filters, sort and pagination.
- [ ] Build Series with seasons and episode navigation.
- [ ] Build documentary category.
- [ ] Build search with title, person, genre and year.
- [ ] Build title detail page with synopsis, artwork, cast and source offers.
- [ ] Show “Free to watch in South Africa” only when verified.
- [ ] Clearly label external player / official provider app handoff.
- [ ] Add My List and watch history.
- [ ] Add accessibility labels, screen-reader support and responsive layouts.
- [ ] Add loading, empty, offline and error states.

**Acceptance:** Screens are backed by live backend data; no fabricated availability; a user can trace each watch option to its provider.

## Sprint 7 — Playback

- [ ] Implement Media3 player for authorised direct streams only.
- [ ] Implement official provider SDK/player or browser handoff where required.
- [ ] Support HLS/DASH only where permitted and technically compatible.
- [ ] Handle subtitles, audio tracks, orientation and playback lifecycle.
- [ ] Handle expiring URLs and refresh through provider-approved methods.
- [ ] Enforce territory and entitlement checks before playback.
- [ ] Add playback failure reporting and stream-health telemetry.
- [ ] Test on physical Android devices and multiple network conditions.
- [ ] Do not proxy, restream or cache copyrighted video without permission.

**Acceptance:** Each playable offer uses its permitted playback method and passes territory/entitlement checks; unsupported providers use their approved player or are marked link-out only.

## Sprint 8 — User accounts, reliability and privacy

- [ ] Add optional account sign-in.
- [ ] Sync watchlist and progress across devices.
- [ ] Add privacy notice and data deletion flow.
- [ ] Add consent and analytics controls.
- [ ] Add crash reporting with privacy-safe diagnostics.
- [ ] Add rate limits and abuse protection to backend endpoints.
- [ ] Add caching for metadata and artwork where allowed.
- [ ] Add offline catalogue browsing for cached metadata.
- [ ] Add accessibility and performance audit.
- [ ] Add security review of database policies and worker secrets.

**Acceptance:** User data is protected, deletion works, app remains useful on poor connections, and privacy/security review has no unresolved critical issue.

## Sprint 9 — Release readiness

- [ ] Create signed release build using protected CI secrets.
- [ ] Test install, upgrade and clean install.
- [ ] Test supported Android versions and screen sizes.
- [ ] Test playback for every approved provider/territory combination.
- [ ] Verify catalogue rights and source review dates.
- [ ] Verify app branding, screenshots and store listing.
- [ ] Complete privacy, content and support documentation.
- [ ] Create release notes and rollback plan.
- [ ] Publish internal test APK / closed test.
- [ ] Track crash-free sessions, scan reliability and playback success.

**Acceptance:** Release candidate passes functional, security, rights, compatibility and playback tests.

## Sprint tracking format

For each sprint record:
- Status: not started / in progress / blocked / review / complete
- Owner
- Planned scope
- Dependencies
- Checklist
- Test evidence
- Commit(s) and CI run(s)
- Known issues
- Acceptance decision

## Current status

Sprint 0 Android foundation and Sprint 1 catalogue domain contract are committed. Android CI run #4 passed; CI is being extended to execute JVM unit tests as well as assemble the APK. Sprint 2 schema and security design is being prepared. No Freeflix Supabase project has been selected or modified, no provider has yet passed rights qualification, and there is no production catalogue or playable content yet.

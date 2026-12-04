# FREEFLIX — Master Sprint Plan

**Product:** FREEFLIX  
**Platform:** Native Android first  
**Repository:** studio23webdezign/Freeflix  
**Status:** Sprint 0 foundation committed; Sprint 1 domain complete; Sprint 2 backend schema/security applied; Sprint 3 source qualification in progress; Sprint 4 scanner, protected enqueue and leased worker foundation started  
**Catalogue rule:** UK- and US-origin productions, release year 1990 onward  
**Initial viewing territory:** South Africa (availability must be verified independently)

A sprint is complete only when acceptance criteria pass, automated tests are added, changes are committed and CI is green. A UI screen with mock data is not a completed integration.

## Non-negotiable product principles
- Use Kotlin, Jetpack Compose and Media3 only for permitted playback routes.
- Discovery, metadata reuse, artwork reuse, playback permission and territory availability are separate permissions.
- Never bypass DRM, paywalls, access controls, geoblocking or provider terms.
- No “free to watch” label without a current territory-specific verification.
- No sample/mock record may be presented as a real playable title.

## Sprint 0 — Repository and Android foundation
**Status:** Foundation committed; remaining polish and wrapper tasks tracked in earlier commits.
- [x] GitHub repository and product specification.
- [x] Kotlin/Compose app foundation and navigation shell.
- [x] Media3 dependency and Android CI workflow.
- [x] Source connector contract and catalogue domain model.
- [x] JVM unit-test baseline.
- [ ] Gradle wrapper executable scripts/JAR and clean-checkout validation.
- [ ] App icon, launch theme and release configuration.
- [ ] ViewModel/navigation architecture and physical-device smoke test.

## Sprint 1 — Catalogue domain model
**Status:** Complete at domain-contract level.
- [x] Movie, series, documentary, season, episode and artwork models.
- [x] UK/US production origin and 1990-inclusive release-year rules.
- [x] Source approval, rights, offer, playback and territory availability states.
- [x] Unit tests and architecture documentation.

## Sprint 2 — Backend database and security
**Status:** <strong>Initial schema applied and verified.</strong>
- [x] Select existing PEND project for FREEFLIX and restore it.
- [x] Clear PEND application tables/functions/types after explicit user approval; preserve Supabase-managed schemas.
- [x] Create territory, title, season, episode and artwork tables.
- [x] Create private source, terms-review, scan, external-ID, offer and stream-check tables.
- [x] Add constraints, foreign keys and indexes.
- [x] Enable RLS on public tables and explicitly grant only intended access.
- [x] Restrict watchlist/history to each registered user.
- [x] Add versioned migrations and document schema boundaries.
- [ ] Add repeatable automated database RLS tests and migration replay in CI.
- [x] Deploy verified-offers Edge Function and protected scan-enqueue Edge Function; full worker orchestration remains pending.
- [ ] Configure Supabase secrets/environment values for Android/backend without committing credentials.
- [x] Enable RLS on all seven private ingestion tables with backend-only service-role policies; verify client roles remain excluded.
- [ ] Validate least-privilege trusted worker access and service-role secret handling before production.

**Acceptance:** Initial schema exists; public catalogue is read-only; user data is isolated; ingestion/offer data is not exposed to client roles. Private-table RLS is enabled and verified. Automated policy tests and Edge Function tests remain outstanding.

## Sprint 3 — Source qualification
**Status:** Candidate registry seeded; qualification not complete. Internet Archive and Wikimedia Commons are registered as disabled research candidates only.
- [ ] Review official provider identity and current terms for every candidate.
- [ ] Record metadata, artwork, discovery, embed, direct-playback and commercial permissions independently.
- [ ] Confirm actual South Africa availability and account/eligibility requirements.
- [ ] Qualify first source before implementing its connector.
- [ ] Add source review evidence and rate limits.

**Acceptance:** No source is enabled for production scans until terms and playback permissions are documented and approved.

## Sprint 4 — Discovery and ingestion
- [x] Persistent scan-run queue and idempotent database enqueue RPC (service-role execution only).
- [x] Lease-based job claiming, unique claim tokens and stale-lease recovery RPC.
- [x] Service-role-only completion, retry and dead-letter RPCs.
- [x] Python worker processor and Supabase RPC client foundation with automated tests.
- [x] Add a bounded one-shot worker runtime on free GitHub Actions runners (15-minute schedule + manual dispatch); configure the repository secret before processing jobs.\n- [ ] Register an approved provider connector.
- [x] Add service-role-only draft metadata persistence RPC with provider external-ID deduplication and scope validation.
- [x] Add transactional SQL smoke coverage for claim, heartbeat, expiry recovery, retry, draft-only ingestion, deduplication and published-title protection.
- [x] Add transactional database smoke coverage for claim, heartbeat, expiry recovery, retry, draft-only ingestion, deduplication and published-title protection.
- [ ] Add automated database ingestion tests to CI and scan status reporting.
- [ ] Approved provider adapters only.
- [ ] Normalize and deduplicate titles and episodic structure across providers and canonical metadata IDs.
- [x] Filter UK/US productions and years >= 1990.
- [ ] Preserve provenance, artwork licence and source attribution.
- [x] Idempotent enqueue keys and duplicate protection.
- [x] Bounded retry scheduling and dead-letter handling in the database queue.
- [x] Add lease heartbeat and reject completion/retry from expired claim tokens.
- [ ] Add end-to-end scan summaries and operational monitoring.

## Sprint 5 — Availability verification and Scan for Updates
- [ ] Provider-permitted availability checks by territory.
- [ ] Append-only stream check history and expiry.
- [ ] Manual/scheduled scan execution, worker dispatch and status endpoint (enqueue API alone is not execution).
- [ ] Android scan UI states: queued, running, completed, partial, failed.
- [ ] Report added, changed, unavailable and failed counts.

## Sprint 6 — Native catalogue
- [ ] Live-backed Home, Movies, Series, Documentary and Search screens.
- [ ] Title detail, seasons and episode navigation.
- [ ] Territory-aware offer display and external handoff labels.
- [ ] Watchlist and watch history.
- [ ] Loading, empty, offline, error and accessibility states.

## Sprint 7 — Playback
- [ ] Media3 for authorised direct streams.
- [ ] Official provider SDK/player or browser handoff where required.
- [ ] Subtitles, audio tracks, lifecycle, expiring URLs and failure reporting.
- [ ] Physical-device and network testing.

## Sprint 8 — Accounts, reliability and privacy
- [ ] Sign-in, watchlist/progress sync and data deletion.
- [ ] Privacy notice, consent and analytics controls.
- [ ] Rate limits, crash reporting and security review.

## Sprint 9 — Release readiness
- [ ] Signed release build using protected CI secrets.
- [ ] Device/version compatibility and upgrade tests.
- [ ] Rights/territory audit for every playable offer.
- [ ] Store assets, privacy/support documentation and rollback plan.

## Current verified state
- The Supabase project formerly used for PEND now hosts FREEFLIX; the old PEND application tables were removed after explicit approval.
- The initial schema created 14 application tables across `public` and `private`; later migrations added the source registry, offers, protected queue, leases/retries and draft ingestion.
- Legacy PEND migration-history rows remain in Supabase, but the old PEND application tables were removed after approval.
- Supabase security/performance/health issue checks currently report no findings.
- All seven private ingestion tables have RLS enabled with service-role-only policies; a matching migration file is committed.
- GitHub Actions Android CI run #54 passed on commit `eed396c599a6329849ef2b31b93050a5cfd7f1ed`, including Python worker tests, Android unit tests, debug APK build and APK artifact upload.
- The Python scanner core refuses disabled/unapproved sources and filters out titles outside the UK/US and 1990+ scope.
- No source is approved yet; no production catalogue or playable offer has been seeded.
- Worker queue and draft-ingestion SQL smoke test passed inside a transaction and rolled back cleanly; no fixture titles, scan runs or sources remain.
- `retry_wait` and `dead_letter` are now valid scan states; the retry/dead-letter state constraint was added after a schema audit found those states were missing.
- The protected `scan-enqueue` Edge Function is deployed (v2); its SQL RPC is executable by `service_role` only, with anon/authenticated execution verified false.
- `scan-enqueue` fails closed until `FREEFLIX_SCAN_SECRET` is configured. The current registry has zero eligible sources, and a direct RPC smoke test returned zero queued runs as expected. No provider scan has been executed.


## Sprint 2 addendum — Verified offers endpoint

**Status:** Implemented and deployed.
- [x] Add a backend-only SQL RPC that returns offers only after title, source, rights, playback-method, territory and freshness checks.
- [x] Restrict RPC execution to `service_role`; revoke client execution.
- [x] Deploy `catalogue-offers` Edge Function with server-side service credentials and input validation.
- [x] Return direct stream URIs only for approved Media3 routes; other methods return official provider destinations.
- [ ] Add automated Edge Function tests and Android client integration.


## Sprint 4 addendum — Protected scan queue

**Status:** Queue and enqueue endpoint deployed; worker processor and lease/retry primitives are tested, but hosted execution and a qualified connector are still pending.
- [x] Add a unique per-source idempotency index for scan runs.
- [x] Add a `SECURITY INVOKER` enqueue RPC with `search_path` pinned and execution restricted to `service_role`.
- [x] Require a backend-only `FREEFLIX_SCAN_SECRET` header at the Edge Function boundary.
- [x] Enqueue only enabled, approved/integrated sources with reviewed terms and explicit discovery + metadata permissions.
- [ ] Configure the secret, deploy the persistent worker, and implement claim/lease/retry/status handling.


## Sprint 4 addendum — Worker execution foundation

**Status:** Database lease/retry primitives and a tested Python worker processor are committed. A production provider adapter, durable title persistence, and hosted worker deployment are still outstanding.
- [x] Add claim leases and claim-token checks so stale workers cannot complete another worker's job.
- [x] Recover expired leases and dead-letter exhausted attempts.
- [x] Add worker repository, injectable connector registry and persistence callback.
- [x] Test successful persistence-before-completion, missing connector retry, persistence failure retry and source eligibility recheck.
- [x] Add a free scheduled GitHub Actions worker runner; no paid persistent service is required.\n- [ ] Add the backend-only service-role key as the `FREEFLIX_SUPABASE_SERVICE_ROLE_KEY` GitHub Actions repository secret.
- [ ] Implement and qualify the first real provider connector before enabling any source.


## Source qualification notes

- Internet Archive remains disabled: its own rights guidance warns that item rights are not guaranteed and many works are non-commercial/attribution-only. See `docs/source-research/internet-archive.md`.
- YouTube is not approved as a general multi-channel source: standard API policies restrict API-data aggregation to channels under the same content owner and require official-player integrity. See `docs/source-research/youtube.md`.
- No production provider has been approved or enabled. The draft-ingestion RPC rejects sources that are not currently eligible; no production titles or offers have been created.\n- Provider review (December 2026) found no general-purpose third-party catalogue/playback permission among the reviewed Tubi, Pluto TV, Plex, BBC, Internet Archive and YouTube candidates. See `docs/source-research/provider-qualification-review-2026-12.md`. Pluto TV requires a formal partner route; Plex free Live TV excludes South Africa; BBC iPlayer is UK-restricted. These candidates remain disabled.


## Sprint 4 addendum — Persistent worker runtime

**Status:** Runtime and Render Blueprint committed; deployment plan is blocked because the Render workspace requires payment information before provisioning the selected background-worker compute plan.

- [x] Add a Python 3.12 long-running worker entrypoint with graceful SIGTERM/SIGINT shutdown.
- [x] Poll the protected Supabase lease queue with bounded batch and lease settings.
- [x] Keep provider connectors fail-closed; no connector is registered until qualification is complete.
- [x] Avoid logging exception messages that may contain request URLs or credentials.
- [x] Add a non-root Docker image for the worker.
- [x] Add a Frankfurt Render background-worker Blueprint with backend-only service-role secret input.
- [ ] Complete Render Blueprint provisioning after payment information is available and the plan is approved.
- [ ] Configure the worker's service-role secret and verify a clean startup against the FREEFLIX Supabase project.
- [ ] Add provider connector and end-to-end scan status reporting.

**Current limitation:** The worker can consume and process approved connectors, but the connector registry is intentionally empty. No source is enabled and no production scan is possible yet.


## Sprint 4 addendum — Strictly free worker hosting

**Decision:** Use GitHub Actions scheduled runs instead of a paid persistent Render worker. The repository is public, so standard GitHub-hosted runners are free for this workflow.

- [x] Add a one-shot worker entrypoint that claims and processes one bounded batch, then exits.
- [x] Schedule queue processing every 15 minutes and allow manual dispatch.
- [x] Limit each run to five minutes and prevent overlapping worker runs.
- [x] Remove the paid Render Blueprint so it cannot be provisioned accidentally.
- [ ] Add the Supabase service-role key as a GitHub Actions repository secret named `FREEFLIX_SUPABASE_SERVICE_ROLE_KEY`.
- [ ] Run the worker manually and verify a clean authenticated queue poll.
- [ ] Register the first approved metadata connector before expecting titles to be discovered.

**Free-tier constraints:** GitHub's scheduled workflows can be delayed and are not an always-on service. The worker checks a small batch per run. This is adequate for periodic catalogue refreshes, not real-time dispatch. No paid hosting is required.

# StreamVault Native Android — Engineering Plan

**Status:** Architecture proposal / staged implementation plan  
**Target:** Native Android app, initially phone-first  
**Working branch:** `feature/youtube-to-mp4-native-android-review`  
**Principle:** Build a reliable player and media manager first; add conversion only for sources and files the user is permitted to save.

## 1. Product definition

StreamVault is a player-first Android media app with four primary areas:

1. **Player** — a YouTube embedded-player experience and an entry point for supported media sources.
2. **Convert / Save** — a source-aware action that appears only when the source is eligible for saving or conversion.
3. **Downloads** — durable queue, progress, pause/cancel where supported, retry and completed-file access.
4. **History** — recently opened items and completed/failed jobs.

Paste URL is a secondary entry point, not the app's primary identity. A pasted YouTube URL is validated, normalized to a video ID and opened in the supported YouTube player. A direct media URL or local file is routed to the appropriate provider only if its format and permissions are supported.

### Product non-goals for the first release

- No account system, cloud sync or subscription billing.
- No scraping Google search results or relying on undocumented endpoints as a core service.
- No DRM circumvention, access-control bypass or extraction of YouTube playback streams.
- No always-on background daemon.
- No Python/Flask server requirement for normal on-device use.

## 2. Technical decisions

| Concern | Decision | Rationale |
|---|---|---|
| Language | Kotlin | Native Android support, coroutines and type safety |
| UI | Jetpack Compose + Material 3 | Native UI and adaptive layouts |
| App structure | Single Activity, feature packages, layered architecture | Keeps UI, domain logic and data sources separate |
| Presentation | ViewModels + immutable UI state + StateFlow | Predictable state and lifecycle handling |
| Async | Kotlin coroutines and Flow | Structured concurrency and reactive state |
| Navigation | AndroidX Navigation Compose (evaluate Navigation 3 when stable for our chosen setup) | Explicit destinations and deep links |
| DI | Hilt | Useful once WorkManager and multiple feature ViewModels exist |
| YouTube playback | Official YouTube IFrame Player API embedded in a WebView, subject to current policies and app identity requirements | Supported embed/player control path; not a direct media URL |
| Non-YouTube/local playback | AndroidX Media3 ExoPlayer | Native playback for supported direct streams and local files |
| Persistence | Room | Download jobs, history, metadata and playback records |
| Settings | DataStore Preferences | Small persistent preferences |
| HTTP | OkHttp + Retrofit + Kotlin serialization | Typed network layer, timeouts and testability |
| Background jobs | WorkManager for persistent/deferrable work; foreground service only for a valid user-visible use case | Work survives app process restarts and reboot |
| Media operations | MediaExtractor / MediaMuxer / MediaCodec where compatible | Platform APIs before adding native dependencies |
| File output | MediaStore for shared media; Storage Access Framework for user-selected destinations | Android scoped-storage compatibility |
| Logging | Timber or a small structured logger, with redaction | Debuggable without leaking URLs/tokens |
| CI | GitHub Actions + Gradle | Reproducible tests and APK artifacts |

Use Google's current Android architecture guidance: repositories as the boundary to data sources, UDF, lifecycle-aware Flow collection, ViewModels, constructor injection, and unit/UI/performance testing. Avoid a giant Activity or a single all-purpose service.

## 3. YouTube integration and product constraints

### Playback

Use the YouTube IFrame Player API in a carefully restricted WebView host page. The IFrame API supports loading a video by ID, playback controls, and player state events. Keep the WebView surface isolated behind a `YouTubePlayerAdapter` interface so the rest of the app does not depend on JavaScript bridge details.

Implementation requirements:
- Load only the official YouTube embed/player origin over HTTPS.
- Validate video IDs and construct embed URLs from a strict allowlist; never load arbitrary pasted HTML.
- Enable only the WebView capabilities required by the player.
- Do not expose a broad JavaScript interface to untrusted content.
- Handle WebView renderer crashes, navigation, rotation, process recreation and player errors.
- Respect player branding, controls, ads, attribution and other current YouTube requirements.
- Do not hide, replace or obstruct required player UI.
- Do not claim the embedded player provides an authorized media file or a download URL.

The legacy Android Player API is deprecated; do not build against it.

### Search and discovery

There are two realistic choices:

**Option A — YouTube Data API v3:** Official search and metadata. Requires a Google Cloud project, API key management, quota monitoring and compliance. The current published default quota gives `search.list` a separate 100-call/day bucket; every additional page consumes another call. This is a significant MVP constraint for a search-heavy app.

**Option B — no in-app YouTube search in the first MVP:** accept pasted/shared YouTube URLs and load them in the embedded player. This avoids creating a product dependency on a low search quota and allows us to prove the player and job architecture first.

**Recommendation:** Stage 1 uses paste/share URL + embedded player. Evaluate Data API search after the core app works and after we have a quota strategy. Never scrape YouTube pages or Google results as a substitute API.

### Convert / Download eligibility

The button is a source-aware workflow, not a promise that every YouTube video can be downloaded. Playback permission and download permission are separate.

The first release should support:
- Local media files selected by the user.
- Direct media URLs where the server explicitly exposes a downloadable file and the user has permission to save it.
- User-owned or otherwise authorized source files.
- Conversion of already-local files to supported output formats, within Android codec/container support.

For YouTube content, use the embedded player for playback and do not extract or download its underlying stream. If the user has an independently obtained, authorized source file, they can import that file and use the local conversion pipeline.

## 4. Architecture

### High-level modules

Start with a single Gradle app module plus clear package boundaries. Split into Gradle modules only when build time, ownership or dependency isolation justifies it.

```
app/
  core/
    common/          Result, dispatchers, error types
    database/        Room database, migrations, DAOs
    network/         OkHttp, Retrofit, serializers
    storage/         MediaStore and SAF adapters
    designsystem/    Theme, typography, reusable components
    navigation/
  feature/
    player/
    urlimport/
    conversion/
    downloads/
    history/
    settings/
  domain/
    model/
    repository/
    usecase/
  data/
    player/
    jobs/
    media/
    source/
```

### Core boundaries

- `PlayerRepository`: validates/normalizes input and delegates YouTube playback to the player adapter or supported media playback to Media3.
- `MediaSourceProvider`: describes a source and its capabilities; it must not assume every URL is downloadable.
- `ConversionRepository`: accepts an eligible local/authorized source file and an output profile.
- `DownloadRepository`: persists job state and coordinates WorkManager requests.
- `MediaLibraryRepository`: indexes app-created outputs and user-selected media without broad storage access.
- `HistoryRepository`: stores recent playback and job events.

The UI must never call Retrofit, Room or MediaExtractor directly.

### Source capability model

Each source provider returns an explicit capability set, for example:
- `canPreview`
- `canDownload`
- `canConvert`
- `requiresUserSelectedFile`
- supported output containers/codecs
- reason when an operation is unavailable

The UI renders actions from capabilities. Do not infer eligibility from a URL suffix alone.

### Job state machine

Persist job state in Room. Suggested states:

`QUEUED → VALIDATING → RUNNING → FINALIZING → COMPLETED`

Failure and control states:
- `FAILED` with stable error code and retryability
- `CANCEL_REQUESTED → CANCELLED`
- `PAUSED` only for operations whose implementation can safely resume
- `WAITING_FOR_DESTINATION` if a user destination picker is required

Persist progress checkpoints and output URI, not large media blobs. Use unique WorkManager work names derived from the job ID. Make workers idempotent: after process death, inspect the job record and partial output before resuming or cleaning up.

## 5. Background work and Android compatibility

- Use WorkManager for persistent, deferrable jobs and retry with bounded exponential backoff.
- Use coroutines for work that only needs to live while the screen/process is alive.
- Do not create a permanent service just to poll progress.
- A foreground service is not a shortcut around Android background limits. If a long-running operation truly needs one, declare the correct foreground-service type and permissions, show a truthful notification and meet the target-SDK rules.
- Android 14+ requires foreground-service types and matching permissions. Incorrect declarations can crash at runtime.
- Treat low-memory devices and battery restrictions as first-class test cases.
- Use MediaStore for media shared with other apps; use SAF for explicit user-selected folders/files.
- Do not request broad storage permissions when app-specific storage, MediaStore or SAF is sufficient.

## 6. Media pipeline

Keep playback, downloading and conversion separate.

### Playback
- YouTube: IFrame adapter in WebView.
- Local/direct supported media: Media3 ExoPlayer.
- Share a common app-level playback state model, but do not force both engines into one implementation.

### Import and conversion
1. User selects a local file or eligible direct source.
2. Inspect actual container, codecs, duration, size and stream layout.
3. Check whether the requested output can be produced by Android platform codecs.
4. If compatible, use MediaExtractor/MediaMuxer for remuxing or MediaCodec for transcoding.
5. If a required codec/container is unsupported, fail clearly in MVP rather than bundling FFmpeg pre-emptively.
6. Write to a temporary app-owned file, validate output, then publish to MediaStore or the selected SAF destination.
7. Store the final content URI and metadata in Room.

Important distinction: remuxing (changing container without re-encoding) is not the same as transcoding. MP3 extraction from a video requires an audio decode/encode path; MediaMuxer does not magically convert arbitrary audio codecs to MP3. We must test codec availability on actual target devices before promising MP3 output.

FFmpeg is a later, optional decision. Before adding it, evaluate APK size, ABI coverage, maintenance, security updates, LGPL/GPL obligations for the exact build configuration, and whether the required encoders are legally distributable. Do not bundle an unknown binary.

## 7. Data model (initial)

### MediaItem
- id
- sourceType
- canonicalUrl (only where appropriate; redact sensitive query parameters)
- providerVideoId (for YouTube IDs)
- title, creator, thumbnail reference
- durationMs
- lastOpenedAt

### MediaJob
- id
- sourceMediaId or inputUri
- operation (IMPORT, DOWNLOAD, REMUX, TRANSCODE, AUDIO_EXPORT)
- requestedOutput
- state
- progressBytes, totalBytes, progressPercent
- outputUri
- createdAt, updatedAt, completedAt
- retryCount
- errorCode, safeErrorMessage

### PlaybackHistory
- id
- mediaItemId
- lastPositionMs
- lastPlayedAt

Use Room migrations from the first persisted schema. Never store full media content in SQLite.

## 8. UX and interaction plan

Primary navigation:
- **Player** — player surface, recent items and paste/share URL.
- **Downloads** — active, queued, completed and failed tabs/filters.
- **History** — recently played and processed items.
- **Settings** — output defaults, storage, diagnostics and privacy.

Player screen:
- 16:9 player area with adaptive sizing.
- Title and source attribution.
- Primary Convert / Save action only when capability allows it.
- Secondary Paste URL action.
- Clear unavailable-state explanation instead of a dead button.

Conversion flow:
- Select operation (save original / MP4 / audio export when supported).
- Select quality only when the source actually exposes valid choices.
- Show estimated size only when the source can provide a reliable estimate.
- Confirm output destination.
- Show job progress, speed only when measurable, cancel/retry actions.
- Completed screen opens the saved file using its content URI.

Design target: premium, modern, restrained media-player UI. Prioritize readable typography, strong contrast, compact controls and excellent small-screen ergonomics. Avoid decorative complexity that hides the player or job state.

## 9. Staged implementation roadmap

### Stage 0 — Repository and build foundation
Deliverables:
- Inspect existing Freeflix Gradle structure and branch status.
- Determine whether the current app module can host StreamVault or whether a clean Android app module is safer.
- Establish package/application ID, minSdk/targetSdk, Kotlin/AGP versions compatible with installed tooling.
- Add CI build + unit-test workflow.
- Add baseline lint and dependency verification.
Acceptance:
- Debug APK builds reproducibly.
- CI builds on a clean runner.
- No changes to the original main branch.

### Stage 1 — Native shell and player proof of concept
Deliverables:
- Compose app shell and navigation.
- Premium player-first home screen.
- YouTube URL parser for youtu.be, youtube.com/watch, shorts and supported embed URLs.
- Official IFrame player host in WebView.
- Loading, invalid URL, unavailable video, network error and WebView failure states.
- Android share-intent support for incoming YouTube links.
Acceptance:
- Valid URL opens correct video.
- Invalid or unsupported URL gives a useful error.
- Player survives rotation/background-resume and process recreation without crashing.
- Player requirements and branding remain visible.
- No download/extraction code is included in this stage.

### Stage 2 — Local media library and playback
Deliverables:
- SAF file picker and MediaStore discovery for app-created files.
- Media3 playback for supported local/direct media.
- Metadata inspection and playback history in Room.
Acceptance:
- User can select and play local files.
- App does not request unnecessary broad storage access.
- Playback state is restored safely.

### Stage 3 — Job manager and downloads foundation
Deliverables:
- Room job schema and migrations.
- WorkManager orchestration.
- Job state machine, unique work IDs, cancellation and retry.
- Downloads UI and structured diagnostic logging.
- Test-only fake provider to exercise jobs before any real source adapter.
Acceptance:
- Jobs survive force-stop/relaunch and device reboot where WorkManager guarantees apply.
- No duplicate jobs from repeated taps.
- Cancellation and retry are deterministic.
- Failed jobs expose actionable error codes.

### Stage 4 — Authorized source import and conversion
Deliverables:
- Local file import pipeline.
- Direct-download provider for explicitly downloadable, permitted resources.
- Format inspection and capability checks.
- Platform remux/transcode pipeline for tested formats.
- MediaStore/SAF output publishing.
Acceptance:
- Test matrix covers MP4, M4A/AAC and MP3 input/output cases actually supported.
- Output files are validated before marking complete.
- No partial/corrupt output is published as completed.
- Unsupported codecs fail clearly without crashing.

### Stage 5 — Search and discovery decision
Deliverables:
- Evaluate YouTube Data API v3 against quota and policy needs.
- If justified, add backend-mediated key protection or carefully scoped API-key restrictions, caching and quota telemetry.
- If quota economics are poor, retain paste/share-first workflow.
Acceptance:
- Search is not shipped until quota behavior and API compliance are understood.
- API keys are not hard-coded as secrets in source control.
- Paging and caching do not silently exhaust quota.

### Stage 6 — Hardening, accessibility and release
Deliverables:
- Crash/ANR review, performance profiling, accessibility pass.
- Device matrix including Android 10+ baseline and current Android versions; test low-RAM devices.
- Network loss, captive portal, storage-full, permission denial, codec absence and process-death tests.
- R8 release build, signing configuration, privacy disclosures and license inventory.
- APK artifact and release notes.
Acceptance:
- CI green.
- No known blocker crashes.
- All critical flows pass on a physical Android device.
- Release APK installs, launches and completes the supported workflows.

## 10. Test strategy

### Unit tests
- URL parsing and canonicalization.
- Source capability decisions.
- Job state transitions and retry rules.
- Format/codec capability mapping.
- Repository behavior and Room migrations.

### Instrumented tests
- WebView/IFrame loading and lifecycle.
- Media3 local playback.
- SAF picker and MediaStore publishing.
- WorkManager cancellation/restart.
- Rotation, background/foreground and low-memory recovery.

### Manual device test matrix
- Android 10, 12, 14 and current target version.
- Wi-Fi, mobile data, offline transitions and slow connections.
- Storage nearly full and destination permission revoked.
- Unsupported/corrupt media.
- Small screen and low-memory hardware.

### Diagnostics
Use structured events such as:
- `PLAYER_LOAD_START`, `PLAYER_READY`, `PLAYER_ERROR`
- `URL_PARSE_FAILED`
- `JOB_ENQUEUED`, `JOB_STARTED`, `JOB_PROGRESS`, `JOB_CANCELLED`
- `MEDIA_PROBE_FAILED`, `OUTPUT_VALIDATION_FAILED`

Never log authentication tokens, private headers or full signed URLs. Add a user-accessible diagnostics export only after redaction is implemented.

## 11. Key risks and mitigations

| Risk | Mitigation |
|---|---|
| YouTube playback integration changes or policy restrictions | Keep adapter isolated; use official embed docs and compliance review |
| YouTube search quota too low | Paste/share-first MVP; evaluate API quota before search feature |
| Mistaking playback for download permission | Separate player and source-provider capabilities |
| Background execution killed by Android | Room-backed state + WorkManager; foreground service only for valid cases |
| Codec differences across phones | Runtime capability checks and real-device test matrix |
| FFmpeg increases APK size/licensing burden | Start with platform APIs; add only after measured need and license review |
| WebView lifecycle crashes | Isolated adapter, explicit lifecycle handling, renderer recovery tests |
| Network and host throttling | Timeouts, bounded retries, clear errors; never hammer hosts |

## 12. Immediate next actions

1. Inspect the current Android project in this branch and establish the actual build baseline.
2. Confirm package ID, SDK/toolchain and whether the branch currently contains a usable Android app module.
3. Implement Stage 0 without disturbing Freeflix main.
4. Build the Stage 1 player proof of concept before implementing conversion.
5. Do not add an extractor dependency until the legal, technical and product capability boundary is explicit.

## 13. Reference documentation

- Android app architecture: https://developer.android.com/topic/architecture
- Android architecture recommendations: https://developer.android.com/topic/architecture/recommendations
- Media3 ExoPlayer: https://developer.android.com/media/media3/exoplayer
- YouTube IFrame Player API: https://developers.google.com/youtube/iframe_api_reference
- YouTube Data API search.list: https://developers.google.com/youtube/v3/docs/search/list
- YouTube quota calculator: https://developers.google.com/youtube/v3/determine_quota_cost
- WorkManager persistent work: https://developer.android.com/develop/background-work/background-tasks/persistent
- Android 14 foreground-service types: https://developer.android.com/about/versions/14/changes/fgs-types-required
- Android storage access: https://developer.android.com/training/data-storage/shared/documents-files
- yt-dlp Android installation notes (Termux, not a native Android integration): https://github.com/yt-dlp/yt-dlp/wiki/Installation

---
This is a staged engineering plan, not a claim that the app has already been implemented. Each stage must pass its acceptance criteria before the next stage is treated as complete.

# YouTube-to-MP4: Native Android Conversion Assessment

Upstream: https://github.com/Diyan4444/YouTube-to-MP4
Imported snapshot: main at a61b549834a85132796d4b6880af89fccdfa058e
Review branch: feature/youtube-to-mp4-native-android-review

## What the upstream project is

StreamVault is a local-first Flask application. Its backend uses yt-dlp to inspect and retrieve media, FFmpeg for merging/transcoding, and SQLite for persistent download-job state. A single-page HTML/CSS/JavaScript frontend calls JSON endpoints for metadata, format selection, job progress, cancellation, and file delivery. It supports MP4 video and MP3 audio output, quality/bitrate selection, progress, retries, and cancellation.

## Native Android direction

Do not ship the Flask server or desktop installers inside the Android app. Rebuild the UI and lifecycle with Kotlin, Jetpack Compose, AndroidX ViewModel, coroutines/Flow, and WorkManager for work that must survive process death. Use Android's Storage Access Framework / MediaStore for user-visible output and app-private storage for temporary fragments.

Suggested modules:
- :app — Compose screens, navigation, permissions, download notifications
- :core:model — typed media metadata, format, job, and error models
- :core:network — HTTP client and upstream metadata integration only where supported
- :core:download — foreground download orchestration, cancellation, retries, progress
- :core:storage — SAF/MediaStore persistence and cleanup
- :core:database — Room job history and state recovery
- :core:media — Android MediaExtractor/MediaMuxer for supported local remux/transcode cases; avoid bundling desktop FFmpeg assumptions

## Architecture mapping

| Upstream | Native replacement |
| --- | --- |
| Flask routes / JSON API | Kotlin use cases + repositories; no localhost server |
| SQLite jobs table | Room database + Flow |
| Python worker threads | WorkManager / foreground service, bounded concurrency |
| yt-dlp Python integration | Evaluate Android-compatible, maintained extraction options and platform terms before implementation; isolate behind MediaSourceAdapter |
| FFmpeg subprocess | Media3/Android media APIs where sufficient; native FFmpeg only if licensing, ABI size, codec, and maintenance costs are accepted |
| HTML frontend | Jetpack Compose |
| Browser file response | SAF create-document / MediaStore |
| in-memory cancellation events | Coroutine Job + cooperative cancellation |

## Initial implementation phases

1. Audit upstream routes, validation, job state transitions, format selection, error paths, and security controls.
2. Define product boundaries: accept only content the user owns, is licensed to download, or is otherwise authorized to save; do not bypass access controls or DRM.
3. Build a native Compose shell and URL validation / metadata state model.
4. Implement format/quality presentation from verified available formats.
5. Implement resumable, bounded download jobs, foreground progress notification, cancellation, retry, and storage export for permitted sources.
6. Add Room history, cleanup policies, and recovery after app/process restart.
7. Add unit, instrumentation, network-failure, cancellation, storage, and regression tests; produce a debug APK for device testing.

## Important engineering findings / risks

- Upstream is a Python desktop/local web app, not an Android project. Its Python dependencies and shell/batch installers are not directly portable to Android.
- FFmpeg is optional for some upstream operations but required for certain merges/conversions; Android codecs and MediaMuxer have format/codec constraints.
- YouTube extraction behavior and availability can change independently of the app. Do not promise a permanent direct-download path.
- A native client should not embed secrets or expose an unauthenticated remote download service.
- Preserve upstream Apache-2.0 license and attribution when reusing or modifying its code. The imported snapshot is kept unchanged for review; Android implementation should be a clean native adaptation.

## First review checklist

- Enumerate every Flask endpoint and request/response contract.
- Trace yt-dlp format selection and FFmpeg post-processing options.
- Inspect queue limits, concurrency, cleanup, TTL, rate limiting, and cancellation races.
- Verify URL allowlisting and output-path protections.
- Compare existing tests against missing edge cases.
- Decide which backend logic can be reimplemented natively and which must be replaced.

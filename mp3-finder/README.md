# MP3 Finder

A standalone native Android app inside the existing FREEFLIX repository.

## Architecture

- Kotlin + Jetpack Compose UI.
- Direct Google HTML search from the phone using Google dork queries.
- On-device HTML parsing and audio-link extraction.
- Native Android DownloadManager for downloads.
- Private SQLite database on the phone for search history and saved audio.
- No FastAPI runtime, hosted backend, paid search API, API key, or separate computer required.

## Search flow

1. The app builds Google dork queries from the artist / track entered.
2. It requests Google's public search HTML over the phone's Wi-Fi or mobile data.
3. It extracts indexed directory-page URLs from search results.
4. It visits those pages and collects links ending in supported audio extensions.
5. It ranks and deduplicates results before showing native download actions.

Google may occasionally show consent or automated-traffic verification pages, or change its HTML. The app reports those conditions rather than requiring a backend.

## Local storage

SQLite database: `mp3_finder.db`

- `search_history`: search terms, result counts, timestamps.
- `saved_audio`: saved audio metadata and direct URLs.

## Build and verification

From this folder:

```bash
gradle assembleDebug
```

The APK is generated at `android/build/outputs/apk/debug/android-debug.apk`.

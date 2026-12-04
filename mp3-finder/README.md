# MP3 Finder

Native Android music-file discovery app, built as an isolated subproject inside FREEFLIX.

## Layout

- `android/`: Kotlin + Jetpack Compose client.
- `backend/`: FastAPI Google directory-search and audio-link extraction service.
- `tests/`: backend tests live in `backend/tests`.

## Sprint 1 status

- [x] Isolated Android Gradle project.
- [x] Compose search screen and result list.
- [x] FastAPI health and search endpoints.
- [x] Google dork generation.
- [x] Directory-page audio-link extraction and URL de-duplication.
- [x] Basic backend tests.
- [ ] Configure Google Programmable Search credentials.
- [ ] Verify CI build and APK artifact.
- [ ] Configure a reachable backend URL for a physical Android device.

See [backend/README.md](backend/README.md) for backend setup.

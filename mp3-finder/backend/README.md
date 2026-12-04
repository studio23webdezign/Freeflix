# MP3 Finder backend

Python 3.12 / FastAPI service that turns artist or track searches into a Google Programmable Search query, discovers indexed directory pages, and extracts linked audio files.

## Run locally

```bash
cd mp3-finder/backend
python -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
export GOOGLE_CSE_API_KEY="..."
export GOOGLE_CSE_ID="..."
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```

Configure a Google Programmable Search Engine that searches the web and provide its API key and search engine ID. Never commit credentials.

## API

- `GET /health`
- `POST /api/search` with JSON `{"query":"artist song"}`

The search endpoint returns de-duplicated direct audio links and source metadata. The Android emulator reaches the host backend at `http://10.0.2.2:8000/`; change `API_BASE_URL` in the Android Gradle config for a deployed or LAN backend.

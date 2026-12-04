from __future__ import annotations

import ipaddress
import os
import socket
from urllib.parse import unquote, urljoin, urlparse

import httpx
from bs4 import BeautifulSoup
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

AUDIO_EXTENSIONS = {".mp3", ".m4a", ".aac", ".flac", ".ogg", ".opus", ".wav", ".wma"}
USER_AGENT = "MP3Finder/0.1 (+directory listing discovery)"
app = FastAPI(title="MP3 Finder API", version="0.1.0")


class SearchRequest(BaseModel):
    query: str = Field(min_length=2, max_length=160)


class AudioItem(BaseModel):
    title: str
    url: str
    source: str
    format: str


def build_dork(query: str) -> str:
    cleaned = " ".join(query.split()).replace('"', "")
    return f'intitle:"index of" ("/music" OR "/mp3" OR "/audio") "{cleaned}"'


def is_public_http_url(url: str) -> bool:
    parsed = urlparse(url)
    if parsed.scheme not in {"http", "https"} or not parsed.hostname:
        return False
    try:
        addresses = socket.getaddrinfo(parsed.hostname, parsed.port or (443 if parsed.scheme == "https" else 80))
        return bool(addresses) and all(
            ipaddress.ip_address(item[4][0]).is_global for item in addresses
        )
    except (OSError, ValueError):
        return False


def audio_format(url: str) -> str | None:
    path = unquote(urlparse(url).path).lower()
    return next((ext[1:] for ext in AUDIO_EXTENSIONS if path.endswith(ext)), None)


async def google_search(query: str) -> list[dict]:
    api_key = os.getenv("GOOGLE_CSE_API_KEY")
    engine_id = os.getenv("GOOGLE_CSE_ID")
    if not api_key or not engine_id:
        raise HTTPException(status_code=503, detail="Google search is not configured. Set GOOGLE_CSE_API_KEY and GOOGLE_CSE_ID.")
    params = {"key": api_key, "cx": engine_id, "q": query, "num": 10}
    async with httpx.AsyncClient(timeout=15, follow_redirects=False) as client:
        response = await client.get("https://www.googleapis.com/customsearch/v1", params=params)
        response.raise_for_status()
        return response.json().get("items", [])


async def extract_audio_links(page_url: str) -> list[AudioItem]:
    if not is_public_http_url(page_url):
        return []
    try:
        async with httpx.AsyncClient(
            timeout=10, follow_redirects=False,
            headers={"User-Agent": USER_AGENT},
        ) as client:
            response = await client.get(page_url)
            if response.status_code != 200 or "text/html" not in response.headers.get("content-type", ""):
                return []
            if len(response.content) > 2_000_000:
                return []
    except httpx.HTTPError:
        return []

    soup = BeautifulSoup(response.text, "html.parser")
    found: dict[str, AudioItem] = {}
    for anchor in soup.find_all("a", href=True):
        href = urljoin(page_url, anchor["href"])
        fmt = audio_format(href)
        if not fmt or not is_public_http_url(href):
            continue
        label = anchor.get_text(" ", strip=True)
        title = label if label and label.lower() not in {"download", "click here"} else unquote(urlparse(href).path.rsplit("/", 1)[-1])
        found[href] = AudioItem(title=title[:180], url=href, source=urlparse(page_url).netloc, format=fmt)
    return list(found.values())


@app.get("/health")
async def health():
    return {"status": "ok", "service": "mp3-finder"}


@app.post("/api/search")
async def search(request: SearchRequest):
    dork = build_dork(request.query)
    try:
        pages = await google_search(dork)
    except HTTPException:
        raise
    except httpx.HTTPError as exc:
        raise HTTPException(status_code=502, detail="Google search request failed") from exc

    results: dict[str, AudioItem] = {}
    for page in pages[:10]:
        page_url = page.get("link", "")
        fmt = audio_format(page_url)
        if fmt and is_public_http_url(page_url):
            item = AudioItem(
                title=page.get("title") or unquote(urlparse(page_url).path.rsplit("/", 1)[-1]),
                url=page_url, source=urlparse(page_url).netloc, format=fmt,
            )
            results[item.url] = item
        else:
            for item in await extract_audio_links(page_url):
                results[item.url] = item

    return {
        "query": request.query,
        "dork": dork,
        "result_count": len(results),
        "results": [item.model_dump() for item in results.values()],
    }

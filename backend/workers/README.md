# FREEFLIX discovery workers

The worker package contains a provider-neutral scanner and a leased job processor.
It uses Python's standard library for its Supabase PostgREST RPC client.

## Safety gates

A connector is called only when its source registry record is enabled,
reviewed as `approved` or `integrated`, has a terms URL and review timestamp,
and explicitly permits metadata discovery. A source's metadata permission does
not grant artwork, embedding, direct playback or commercial-use permission.

Discovered records are accepted only when they have a stable provider ID,
metadata provenance, a supported movie/series/documentary kind, a release year
of 1990 or later, and production countries limited to GB and/or US.

## Worker architecture

- Supabase `claim_scan_jobs` claims at most 10 jobs using row locks with
  `SKIP LOCKED`, assigns a unique claim token and lease expiry.
- Jobs are revalidated against the live source registry at claim time.
- `heartbeat_scan_job` renews only a still-active lease with the matching claim token.
- `complete_scan_job` and `retry_scan_job` reject expired leases as well as stale claim tokens.
- Expired worker leases are returned to retry handling; the worker checks its lease before and after discovery and around persistence.
- Provider connectors are injected. Accepted metadata is persisted through the
  service-role-only `persist_discovered_titles` RPC as an unpublished draft;
  a missing connector or persistence failure never marks a job completed.

The worker does not extract protected media URLs, bypass DRM/paywalls or treat
publicly reachable streams as permission to redistribute them. Draft metadata
is not published to Android and does not create an artwork record, stream offer
or playback URL.

## Configuration

Set these only in the worker host's secret environment:

- `FREEFLIX_SUPABASE_URL`
- `FREEFLIX_SUPABASE_SERVICE_ROLE_KEY`

The service-role key is backend-only. Never add it to Android BuildConfig,
the repository, logs or client-side requests.

## Run tests

From the repository root:

```sh
PYTHONPATH=backend/workers python -m unittest discover -s backend/workers/tests -v
```

No production source is currently approved, and no provider connector or title
persistence adapter is registered. The worker foundation is therefore not yet
a production catalogue ingestion service. Internet Archive and Wikimedia
Commons remain disabled research candidates; the correct production queue is
currently empty.

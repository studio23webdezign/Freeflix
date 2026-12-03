# FREEFLIX discovery workers

The initial worker package is a provider-neutral, deterministic scanner core.
It does not make network requests and does not contain provider-specific
credentials or stream extraction logic.

## Safety gates

A connector is called only when its source registry record is enabled,
reviewed as `approved` or `integrated`, has a terms URL and review timestamp,
and explicitly permits metadata discovery. A source's metadata permission does
not grant artwork, embedding, direct playback or commercial-use permission.

Discovered records are accepted only when they have a stable provider ID,
metadata provenance, a supported movie/series/documentary kind, a release year
of 1990 or later, and production countries limited to GB and/or US.

## Connector contract

Deployment adapters implement the `MetadataConnector` protocol with:
- a `SourceConfig` populated from the trusted private source registry;
- a synchronous `discover()` method that calls only the provider-approved API
  or feed and returns normalized metadata records.

The runner isolates provider failures so one provider outage does not stop
other eligible sources. Persistence, queueing, rate limiting, scheduling,
territory checks and playback verification are separate integrations and are
not represented as complete by this core.

## Run tests

From the repository root:

```sh
PYTHONPATH=backend/workers python -m unittest discover -s backend/workers/tests -v
```

No production source is currently approved, so the present registry correctly
results in zero production connector scans.
\n\n## Scan queue boundary\n\nThe Supabase `scan-enqueue` Edge Function creates idempotent jobs only for approved, enabled sources with reviewed terms and explicit discovery/metadata permission. It is backend-secret protected and does not run connectors. The current source registry has no eligible providers, so it correctly queues zero jobs.\n
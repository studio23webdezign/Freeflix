# Protected scan enqueue endpoint

The `scan-enqueue` Edge Function creates scan-run rows only for sources that
are enabled, approved/integrated, have a terms URL and review timestamp, and
explicitly permit both discovery and metadata access.

## Authentication

- Gateway JWT verification is disabled because this is a backend-to-backend
  endpoint, not a mobile-client API.
- Every request must include `x-freeflix-scan-secret`.
- Configure `FREEFLIX_SCAN_SECRET` as a Supabase Edge Function secret with at
  least 32 characters. Do not put it in Android, GitHub source files, URLs or
  request bodies.
- The function uses the server-side Supabase service-role credential only to
  call a database RPC. That credential must never leave the Edge Function.

Until `FREEFLIX_SCAN_SECRET` is configured, the function fails closed with
HTTP 503. Do not expose this endpoint directly to end users.

## Request

```http
POST /functions/v1/scan-enqueue
Content-Type: application/json
x-freeflix-scan-secret: <backend-only-secret>

{
  "trigger_type": "manual",
  "idempotency_key": "manual-2026-12-03-unique-run"
}
```

`trigger_type` is `manual` or `scheduled`. Reuse the same idempotency key
when retrying the same request. A unique key is applied per source, so retrying
does not create duplicate scan runs.

## Current behaviour and limitations

- The endpoint queues eligible sources; it does not execute provider scans.
- It does not enable or approve sources.
- Internet Archive and Wikimedia Commons remain disabled research candidates,
  so the expected current result is zero queued runs.
- A separate persistent worker must claim queued runs, execute approved
  connectors, write scan events/counters, and complete or fail each run.
- Android's Scan for Updates control must remain disabled until that worker and
  a safe status endpoint are deployed and verified.

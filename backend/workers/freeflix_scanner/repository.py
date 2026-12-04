"""Minimal Supabase PostgREST RPC client for the FREEFLIX worker.

Uses only Python's standard library. The service-role key must be supplied by
the worker runtime environment and must never be packaged in the Android app.
"""
import json
import os
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen


class SupabaseWorkerRepository:
    def __init__(self, url=None, service_role_key=None, timeout=20):
        self.url = (url or os.environ.get("FREEFLIX_SUPABASE_URL", "")).rstrip("/")
        self.key = service_role_key or os.environ.get("FREEFLIX_SUPABASE_SERVICE_ROLE_KEY", "")
        self.timeout = timeout
        if not self.url or not self.key:
            raise ValueError("worker_supabase_configuration_missing")

    def rpc(self, function_name, payload):
        if not function_name.replace("_", "").isalnum():
            raise ValueError("invalid_rpc_name")
        body = json.dumps(payload).encode("utf-8")
        request = Request(
            f"{self.url}/rest/v1/rpc/{function_name}",
            data=body,
            method="POST",
            headers={
                "apikey": self.key,
                "Authorization": f"Bearer {self.key}",
                "Content-Type": "application/json",
                "Accept": "application/json",
            },
        )
        try:
            with urlopen(request, timeout=self.timeout) as response:
                raw = response.read()
                return json.loads(raw.decode("utf-8")) if raw else None
        except HTTPError as exc:
            raise RuntimeError(f"supabase_rpc_http_{exc.code}") from None
        except (URLError, TimeoutError):
            raise RuntimeError("supabase_rpc_network_error") from None

    def claim(self, batch_size=1, lease_seconds=300):
        return self.rpc("claim_scan_jobs", {
            "p_batch_size": batch_size,
            "p_lease_seconds": lease_seconds,
        }) or []

    def heartbeat(self, job, lease_seconds=300):
        return self.rpc("heartbeat_scan_job", {
            "p_scan_run_id": job["scan_run_id"],
            "p_claim_token": job["claim_token"],
            "p_lease_seconds": lease_seconds,
        })

    def complete(self, job, discovered=0, added=0, updated=0, unavailable=0, errors=0):
        return self.rpc("complete_scan_job", {
            "p_scan_run_id": job["scan_run_id"],
            "p_claim_token": job["claim_token"],
            "p_discovered_count": discovered,
            "p_added_count": added,
            "p_updated_count": updated,
            "p_unavailable_count": unavailable,
            "p_error_count": errors,
        })

    def retry(self, job, error_code, delay_seconds=60):
        return self.rpc("retry_scan_job", {
            "p_scan_run_id": job["scan_run_id"],
            "p_claim_token": job["claim_token"],
            "p_error_code": error_code,
            "p_retry_delay_seconds": delay_seconds,
        })

    def persist_titles(self, source_id, titles):
        records = [{
            "provider_title_id": title.provider_title_id,
            "title": title.title,
            "kind": title.kind,
            "release_year": title.release_year,
            "production_countries": list(title.production_countries),
            "metadata_source": title.metadata_source,
            "synopsis": title.synopsis,
        } for title in titles]
        result = self.rpc("persist_discovered_titles", {
            "p_source_id": source_id,
            "p_records": records,
        }) or {}
        from .worker import PersistResult
        return PersistResult(
            added=int(result.get("added_count", 0)),
            updated=int(result.get("updated_count", 0)),
        )

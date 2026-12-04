"""Leased scan-job processor; provider connectors and persistence are injected."""
from dataclasses import dataclass
from datetime import datetime
from typing import Callable, Mapping, Protocol, Sequence

from .models import SourceConfig, SourceReviewStatus
from .runner import MetadataConnector, Scanner


class WorkerRepository(Protocol):
    def claim(self, batch_size: int = 1, lease_seconds: int = 300) -> Sequence[dict]: ...
    def heartbeat(self, job: dict, lease_seconds: int = 300) -> bool: ...
    def complete(self, job: dict, discovered=0, added=0, updated=0, unavailable=0, errors=0): ...
    def retry(self, job: dict, error_code: str, delay_seconds: int = 60): ...


@dataclass(frozen=True)
class PersistResult:
    added: int = 0
    updated: int = 0


def _parse_datetime(value):
    if not value:
        return None
    return datetime.fromisoformat(value.replace("Z", "+00:00"))


def source_config(record: dict, source_id: str | None = None) -> SourceConfig:
    # claim_scan_jobs returns source_id at the job root; its nested source
    # summary intentionally contains no duplicate id field.
    resolved_source_id = source_id or record.get("id")
    if not resolved_source_id:
        raise ValueError("worker_source_id_missing")
    return SourceConfig(
        source_id=resolved_source_id,
        display_name=record["name"],
        review_status=SourceReviewStatus(record["review_status"]),
        enabled=record["enabled"],
        terms_url=record.get("terms_url"),
        terms_reviewed_at=_parse_datetime(record.get("terms_reviewed_at")),
        metadata_discovery_allowed=bool(record.get("metadata_discovery_allowed")),
        artwork_allowed=bool(record.get("artwork_allowed")),
        official_embed_allowed=bool(record.get("official_embed_allowed")),
        direct_playback_allowed=bool(record.get("direct_playback_allowed")),
        provider_sdk_allowed=bool(record.get("provider_sdk_allowed")),
    )


class ScanWorker:
    """Claims bounded batches and refuses work after a lease has expired.

    Connectors are keyed by source slug. Long-running connectors should use
    their own bounded request timeouts; the worker renews immediately before
    and after discovery and around durable persistence.
    """

    def __init__(
        self,
        repository: WorkerRepository,
        connectors: Mapping[str, Callable[[SourceConfig], MetadataConnector]],
        persist_titles: Callable[[str, list], PersistResult],
        batch_size: int = 1,
        lease_seconds: int = 300,
    ):
        self.repository = repository
        self.connectors = connectors
        self.persist_titles = persist_titles
        self.batch_size = max(1, min(batch_size, 10))
        self.lease_seconds = max(60, min(lease_seconds, 1800))

    def _heartbeat(self, job):
        return bool(self.repository.heartbeat(job, self.lease_seconds))

    def _retry(self, job, code, delay, summary):
        outcome = self.repository.retry(job, code, delay)
        if outcome == "claim_lost":
            summary["claim_lost"] += 1
        else:
            summary["retrying"] += 1

    def run_once(self) -> dict:
        jobs = self.repository.claim(self.batch_size, self.lease_seconds)
        summary = {"claimed": len(jobs), "completed": 0, "retrying": 0, "claim_lost": 0}
        for job in jobs:
            try:
                source = source_config(job["source"], job.get("source_id"))
                if source.scan_block_reason():
                    raise RuntimeError("source_no_longer_eligible")
                slug = job["source"]["slug"]
                connector_factory = self.connectors.get(slug)
                if connector_factory is None:
                    self._retry(job, "connector_not_installed", 3600, summary)
                    continue

                if not self._heartbeat(job):
                    summary["claim_lost"] += 1
                    continue

                report = Scanner([connector_factory(source)]).run()
                result = report.source_results[0]
                if not self._heartbeat(job):
                    summary["claim_lost"] += 1
                    continue
                if result.status != "completed":
                    self._retry(job, result.reason or "provider_scan_failed", 120, summary)
                    continue

                titles = [title for _, title in report.accepted_titles]
                persisted = self.persist_titles(source.source_id, titles)
                if not self._heartbeat(job):
                    summary["claim_lost"] += 1
                    continue

                completed = self.repository.complete(
                    job,
                    discovered=result.discovered_count,
                    added=persisted.added,
                    updated=persisted.updated,
                    errors=0,
                )
                if completed:
                    summary["completed"] += 1
                else:
                    summary["claim_lost"] += 1
            except Exception as exc:
                outcome = self.repository.retry(job, type(exc).__name__.lower(), 120)
                if outcome == "claim_lost":
                    summary["claim_lost"] += 1
                else:
                    summary["retrying"] += 1
        return summary

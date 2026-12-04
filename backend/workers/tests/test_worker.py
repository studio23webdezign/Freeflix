import unittest
from datetime import datetime, timezone

from freeflix_scanner.models import DiscoveredTitle
from freeflix_scanner.worker import PersistResult, ScanWorker, source_config


NOW = datetime(2026, 12, 4, tzinfo=timezone.utc)


def source_record(slug="provider"):
    return {
        "slug": slug,
        "name": "Approved Provider",
        "review_status": "approved",
        "enabled": True,
        "terms_url": "https://provider.example/terms",
        "terms_reviewed_at": NOW.isoformat(),
        "metadata_discovery_allowed": True,
        "artwork_allowed": False,
        "official_embed_allowed": False,
        "direct_playback_allowed": False,
        "provider_sdk_allowed": False,
    }


def job(slug="provider"):
    return {
        "scan_run_id": "run-1",
        "source_id": "source-1",
        "claim_token": "claim-1",
        "source": source_record(slug),
    }


class FakeRepository:
    def __init__(self, jobs, heartbeat_results=None):
        self.jobs = jobs
        self.completed = []
        self.retried = []
        self.heartbeat_results = list(heartbeat_results or [True] * 10)
        self.heartbeat_calls = 0

    def claim(self, batch_size=1, lease_seconds=300):
        return self.jobs

    def heartbeat(self, job, lease_seconds=300):
        result = self.heartbeat_results[self.heartbeat_calls]
        self.heartbeat_calls += 1
        return result

    def complete(self, job, **counts):
        self.completed.append((job, counts))
        return True

    def retry(self, job, error_code, delay_seconds=60):
        self.retried.append((job, error_code, delay_seconds))
        return "retry_wait"


class FakeConnector:
    def __init__(self, source):
        self.source = source

    def discover(self):
        return [
            DiscoveredTitle(
                provider_title_id="film-1",
                title="A 1990 Film",
                kind="movie",
                release_year=1990,
                production_countries=("GB",),
                metadata_source="provider",
            )
        ]


class ScanWorkerTests(unittest.TestCase):
    def test_source_config_uses_job_level_source_id(self):
        config = source_config(source_record(), "source-from-job")
        self.assertEqual(config.source_id, "source-from-job")

    def test_source_config_rejects_missing_source_id(self):
        with self.assertRaisesRegex(ValueError, "worker_source_id_missing"):
            source_config(source_record())

    def test_claimed_job_is_persisted_before_completion(self):
        repo = FakeRepository([job()])
        persisted = []

        def persist(source_id, titles):
            persisted.extend(titles)
            return PersistResult(added=len(titles))

        worker = ScanWorker(repo, {"provider": FakeConnector}, persist)
        summary = worker.run_once()

        self.assertEqual(summary["completed"], 1)
        self.assertEqual(len(persisted), 1)
        self.assertEqual(repo.completed[0][1]["added"], 1)
        self.assertEqual(repo.heartbeat_calls, 3)
        self.assertEqual(repo.retried, [])

    def test_expired_lease_after_discovery_prevents_persistence(self):
        repo = FakeRepository([job()], heartbeat_results=[True, False])
        persisted = []
        worker = ScanWorker(
            repo,
            {"provider": FakeConnector},
            lambda source_id, titles: persisted.extend(titles) or PersistResult(),
        )
        summary = worker.run_once()
        self.assertEqual(summary["claim_lost"], 1)
        self.assertEqual(persisted, [])
        self.assertEqual(repo.completed, [])

    def test_missing_connector_is_retried_not_falsely_completed(self):
        repo = FakeRepository([job()])
        worker = ScanWorker(repo, {}, lambda source_id, titles: PersistResult())
        summary = worker.run_once()
        self.assertEqual(summary["retrying"], 1)
        self.assertEqual(repo.retried[0][1], "connector_not_installed")
        self.assertEqual(repo.completed, [])

    def test_persistence_failure_retries_job(self):
        repo = FakeRepository([job()])

        def fail_persist(source_id, titles):
            raise OSError("sensitive provider detail")

        worker = ScanWorker(repo, {"provider": FakeConnector}, fail_persist)
        summary = worker.run_once()
        self.assertEqual(summary["retrying"], 1)
        self.assertEqual(repo.retried[0][1], "oserror")
        self.assertNotIn("sensitive", repo.retried[0][1])

    def test_disabled_source_is_not_processed(self):
        item = job()
        item["source"]["enabled"] = False
        repo = FakeRepository([item])
        worker = ScanWorker(repo, {"provider": FakeConnector}, lambda source_id, titles: PersistResult())
        summary = worker.run_once()
        self.assertEqual(summary["retrying"], 1)
        self.assertEqual(repo.completed, [])


if __name__ == "__main__":
    unittest.main()

import unittest
from datetime import datetime, timezone

from freeflix_scanner import (
    DiscoveredTitle,
    Scanner,
    SourceConfig,
    SourceReviewStatus,
)


NOW = datetime(2026, 12, 3, tzinfo=timezone.utc)


def source(**overrides):
    values = {
        "source_id": "approved-provider",
        "display_name": "Approved Provider",
        "review_status": SourceReviewStatus.APPROVED,
        "enabled": True,
        "terms_url": "https://provider.example/terms",
        "terms_reviewed_at": NOW,
        "metadata_discovery_allowed": True,
    }
    values.update(overrides)
    return SourceConfig(**values)


def title(**overrides):
    values = {
        "provider_title_id": "provider-123",
        "title": "A Sample Film",
        "kind": "movie",
        "release_year": 1990,
        "production_countries": ("GB",),
        "metadata_source": "approved-provider",
    }
    values.update(overrides)
    return DiscoveredTitle(**values)


class FakeConnector:
    def __init__(self, config, records=(), error=None):
        self.source = config
        self.records = records
        self.error = error
        self.called = False

    def discover(self):
        self.called = True
        if self.error:
            raise self.error
        return self.records


class ScannerTests(unittest.TestCase):
    def test_research_candidate_is_never_scanned(self):
        connector = FakeConnector(
            source(review_status=SourceReviewStatus.RESEARCH_REQUIRED),
            [title()],
        )
        report = Scanner([connector]).run()
        self.assertFalse(connector.called)
        self.assertEqual(report.skipped_sources, 1)
        self.assertEqual(report.accepted_titles, [])

    def test_disabled_source_is_never_scanned(self):
        connector = FakeConnector(source(enabled=False), [title()])
        report = Scanner([connector]).run()
        self.assertFalse(connector.called)
        self.assertEqual(report.source_results[0].reason, "source_disabled")

    def test_missing_terms_or_permission_blocks_scan(self):
        for config in (
            source(terms_url=None),
            source(terms_reviewed_at=None),
            source(metadata_discovery_allowed=False),
        ):
            connector = FakeConnector(config, [title()])
            report = Scanner([connector]).run()
            self.assertFalse(connector.called)
            self.assertEqual(report.skipped_sources, 1)

    def test_only_eligible_uk_us_titles_from_1990_are_accepted(self):
        connector = FakeConnector(
            source(),
            [
                title(),
                title(provider_title_id="old", release_year=1989),
                title(provider_title_id="unknown", release_year=None),
                title(provider_title_id="south-african", production_countries=("ZA",)),
                title(provider_title_id="mixed", production_countries=("GB", "ZA")),
                title(provider_title_id="live", kind="live_channel"),
            ],
        )
        report = Scanner([connector]).run()
        self.assertEqual(len(report.accepted_titles), 1)
        self.assertEqual(report.source_results[0].rejected_count, 5)

    def test_duplicate_provider_ids_are_deduplicated(self):
        connector = FakeConnector(source(), [title(), title()])
        report = Scanner([connector]).run()
        self.assertEqual(len(report.accepted_titles), 1)
        self.assertEqual(report.source_results[0].rejected_count, 1)

    def test_provider_failure_does_not_stop_other_connectors(self):
        broken = FakeConnector(source(source_id="broken"), error=TimeoutError())
        healthy = FakeConnector(source(source_id="healthy"), [title()])
        report = Scanner([broken, healthy]).run()
        self.assertEqual(report.failed_sources, 1)
        self.assertEqual(report.scanned_sources, 1)
        self.assertEqual(len(report.accepted_titles), 1)
        self.assertEqual(report.source_results[0].reason, "TimeoutError")


if __name__ == "__main__":
    unittest.main()

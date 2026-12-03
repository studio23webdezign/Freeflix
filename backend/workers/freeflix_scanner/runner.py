"""Safe orchestration for approved FREEFLIX metadata connectors.

Connectors are injected by the deployment layer. This module performs no
network access and never attempts to resolve or extract protected media URLs.
"""

from dataclasses import dataclass, field
from typing import Dict, Iterable, List, Mapping, Protocol, Sequence, Tuple

from .models import DiscoveredTitle, SourceConfig


class MetadataConnector(Protocol):
    source: SourceConfig

    def discover(self) -> Sequence[DiscoveredTitle]:
        """Return metadata obtained through the provider-approved mechanism."""
        ...


@dataclass
class SourceScanResult:
    source_id: str
    status: str
    reason: str = ""
    discovered_count: int = 0
    accepted_count: int = 0
    rejected_count: int = 0


@dataclass
class ScanReport:
    source_results: List[SourceScanResult] = field(default_factory=list)
    accepted_titles: List[Tuple[str, DiscoveredTitle]] = field(default_factory=list)

    @property
    def scanned_sources(self) -> int:
        return sum(result.status == "completed" for result in self.source_results)

    @property
    def failed_sources(self) -> int:
        return sum(result.status == "failed" for result in self.source_results)

    @property
    def skipped_sources(self) -> int:
        return sum(result.status == "skipped" for result in self.source_results)


class Scanner:
    """Runs only connectors whose source permissions pass the registry gate."""

    def __init__(self, connectors: Iterable[MetadataConnector]):
        self._connectors = tuple(connectors)

    def run(self) -> ScanReport:
        report = ScanReport()
        seen: set[Tuple[str, str]] = set()

        for connector in self._connectors:
            source = connector.source
            block_reason = source.scan_block_reason()
            if block_reason:
                report.source_results.append(
                    SourceScanResult(source.source_id, "skipped", reason=block_reason)
                )
                continue

            try:
                discovered = connector.discover()
                accepted = 0
                rejected = 0
                for title in discovered:
                    reason = title.rejection_reason()
                    if reason:
                        rejected += 1
                        continue

                    identity = (source.source_id, title.provider_title_id.strip())
                    if identity in seen:
                        rejected += 1
                        continue

                    seen.add(identity)
                    report.accepted_titles.append((source.source_id, title))
                    accepted += 1

                report.source_results.append(
                    SourceScanResult(
                        source.source_id,
                        "completed",
                        discovered_count=len(discovered),
                        accepted_count=accepted,
                        rejected_count=rejected,
                    )
                )
            except Exception as exc:  # isolate provider outages; do not stop other sources
                report.source_results.append(
                    SourceScanResult(
                        source.source_id,
                        "failed",
                        reason=type(exc).__name__,
                    )
                )

        return report

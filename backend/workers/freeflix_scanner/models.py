"""Typed, provider-neutral models for the FREEFLIX discovery worker."""

from dataclasses import dataclass
from datetime import datetime
from enum import Enum
from typing import Optional, Tuple


class SourceReviewStatus(str, Enum):
    DISCOVERED = "discovered"
    RESEARCH_REQUIRED = "research_required"
    APPROVED = "approved"
    INTEGRATED = "integrated"
    SUSPENDED = "suspended"
    REJECTED = "rejected"


@dataclass(frozen=True)
class SourceConfig:
    source_id: str
    display_name: str
    review_status: SourceReviewStatus
    enabled: bool
    terms_url: Optional[str]
    terms_reviewed_at: Optional[datetime]
    metadata_discovery_allowed: bool
    artwork_allowed: bool = False
    official_embed_allowed: bool = False
    direct_playback_allowed: bool = False
    provider_sdk_allowed: bool = False

    def scan_block_reason(self) -> Optional[str]:
        """Return why this source must not be scanned, or None when eligible."""
        if not self.enabled:
            return "source_disabled"
        if self.review_status not in {
            SourceReviewStatus.APPROVED,
            SourceReviewStatus.INTEGRATED,
        }:
            return "source_not_approved"
        if not self.terms_url or not self.terms_reviewed_at:
            return "terms_review_missing"
        if not self.metadata_discovery_allowed:
            return "metadata_discovery_not_permitted"
        return None


@dataclass(frozen=True)
class DiscoveredTitle:
    provider_title_id: str
    title: str
    kind: str
    release_year: Optional[int]
    production_countries: Tuple[str, ...]
    metadata_source: str
    synopsis: Optional[str] = None

    def rejection_reason(self) -> Optional[str]:
        if not self.provider_title_id.strip() or not self.title.strip():
            return "missing_identity"
        if self.kind not in {"movie", "series", "documentary"}:
            return "unsupported_kind"
        if self.release_year is None or self.release_year < 1990:
            return "outside_release_window"
        countries = {country.upper() for country in self.production_countries}
        if not countries or not countries.issubset({"GB", "US"}) or not countries.intersection({"GB", "US"}):
            return "outside_production_origin"
        if not self.metadata_source.strip():
            return "missing_metadata_provenance"
        return None

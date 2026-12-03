# Internet Archive source qualification

**Decision: research candidate only — not approved for production scans or playback.**

## What is technically available

Internet Archive publishes metadata search and item metadata APIs. The Advanced Search API and cursor-based Scraping API can discover public item records; the item Metadata API can return an item's metadata. Useful metadata fields include title, creator, date, description, license URL, rights statement and media type.

Official documentation:
- [Item Search APIs](https://doc-tools.readthedocs.io/en/ia-test-gsod/item-search-apis.html)
- [Item Metadata API: Read](https://doc-tools.readthedocs.io/en/ia-test-gsod/md-read.html)
- [Internet Archive metadata fields](https://internetarchive.readthedocs.io/en/stable/metadata.html)

Technical API availability is not a grant of copyright, redistribution, commercial, embedding or direct-playback permission.

## Blocking rights and product concerns

Internet Archive's own Rights guidance says it does not guarantee the copyright status of items or the accuracy of rights information supplied on item or collection pages. Uploaders often supply the rights statement or select a Creative Commons licence. The guidance also says many works are offered only for non-commercial use and with attribution. Its explanation specifically treats ad-supported sites offering material as commercial use and says catalog/navigation services can approach re-hosting when they reproduce more than short textual descriptions.

Official guidance: [Internet Archive — Rights](https://archivesupport.zendesk.com/hc/en-us/articles/360014759692-Rights).

That creates a material risk for a consumer streaming app, particularly if the app later uses advertising, subscriptions, promotion or other monetisation. A licenseurl field or a public video player is not enough on its own to establish that the uploader owned the rights or that FREEFLIX may embed or redistribute the work.

## FREEFLIX handling

Keep the existing registry row disabled and in research_required state. Do not set discovery, metadata, artwork, embed, direct-playback, provider-SDK or commercial-use permissions to true based only on API availability.

A future item-level review must establish, at minimum:

1. The work is genuinely a UK- or US-origin production released in 1990 or later.
2. The rights declaration is reliable and covers the underlying audiovisual work, not merely the uploaded copy.
3. The exact licence permits the intended use, territory, attribution, commercial model and any necessary adaptations.
4. The provider's current terms permit FREEFLIX's intended metadata use and any embed/player integration.
5. South African viewing availability is independently confirmed.
6. Any in-app playback path is explicitly permitted; do not extract protected or undocumented media URLs.

Until these checks are documented and approved, Internet Archive may not be used as a production discovery source and no Internet Archive item may be shown as a FREEFLIX playable title.
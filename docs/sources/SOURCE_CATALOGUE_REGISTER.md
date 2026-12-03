# FREEFLIX — Source Catalogue and Qualification Register

This is the register of potential content providers and catalogue feeds. It is deliberately separate from the title catalogue: a provider may be useful for metadata discovery but not grant playback rights, or may allow playback only through its own app/player.

## Status definitions

- **Research required:** candidate only; no approval implied.
- **Metadata only:** may be considered for descriptive catalogue data, subject to terms.
- **Official player / link-out:** users may be directed to the provider's official service; no in-app stream extraction.
- **Approved for in-app playback:** terms and technical method have been reviewed and documented for the specific territory and use.
- **Rejected / suspended:** not eligible or no longer available.

No source in this register is currently approved for FREEFLIX in-app playback. Each provider must be reviewed before integration.

## Initial source candidates

| Source | Origin / scope | Potential value | Initial status | Key qualification |
|---|---|---|---|---|
| Internet Archive | US-based archive; item origins vary | Public-domain and openly licensed film/video candidates; metadata API | Research required | Verify rights on every individual item and version, including soundtrack/restoration; do not assume all Archive media is reusable |
| Wikimedia Commons | International repository; item origins vary | Public-domain/open-licensed video files and rich licence metadata | Research required | Check each file's licence, attribution and share-alike conditions; title must independently meet UK/US origin rule |
| Official YouTube channels | UK/US rights holders and broadcasters | Official full episodes, films and documentaries; potential approved player/embed | Research required | Use official YouTube player/embed and only videos whose owner permits embedding; no extraction of stream URLs |
| Plex free streaming | US-origin service; international service footprint | Ad-supported movies, series and live channels | Research required | Confirm current South Africa catalogue, terms for third-party app integration and permitted playback route |
| Tubi | US-origin service | Free ad-supported movies and series | Research required | Confirm South Africa availability and whether any official partner integration is available; public app/site availability does not grant FREEFLIX playback rights |
| Pluto TV | US-origin service | Free ad-supported live channels and on-demand content | Research required | Confirm territory catalogue and approved SDK/API/player permissions |
| PBS | US public broadcaster | Selected documentaries, series and official video | Research required | Check programme-level rights, territory, player/embed terms and access outside US |
| BBC programme pages / BBC iPlayer | UK broadcaster | UK-origin series, documentaries and archive metadata | Official player / link-out only pending review | iPlayer streaming is UK-restricted; do not claim it is playable in South Africa or circumvent regional controls |
| ITVX | UK broadcaster | UK-origin films and series | Official player / link-out only pending review | Confirm account, ad-tier and UK territory restrictions; no stream extraction |
| Channel 4 | UK broadcaster | UK-origin films, series and documentaries | Official player / link-out only pending review | Confirm territory and player restrictions; no stream extraction |
| The Roku Channel | US-origin service | Ad-supported catalogue | Research required | Verify service availability and legal integration route for South Africa |
| Xumo Play | US-origin service | Free ad-supported channels and on-demand catalogue | Research required | Verify territory and provider integration rights |
| Kanopy / Hoopla | US-origin library platforms | Free-to-user library-licensed titles | Research required | Access depends on participating library membership; not universally free and likely provider-controlled playback |

## Qualification checklist — mandatory for every source

- [ ] Official provider identity and domain confirmed.
- [ ] Source country recorded separately from production country.
- [ ] Current terms of service reviewed and URL recorded.
- [ ] Metadata discovery rights reviewed.
- [ ] Artwork reuse rights reviewed.
- [ ] In-app embedding permission reviewed.
- [ ] Direct playback permission reviewed separately.
- [ ] Provider SDK/API/feed documentation reviewed.
- [ ] South Africa availability confirmed (or exact supported territories recorded).
- [ ] Account, subscription, library-card or licence requirements recorded.
- [ ] Advertising and attribution requirements recorded.
- [ ] Rate limits and automated access rules recorded.
- [ ] Content removal / takedown process recorded.
- [ ] Review date and next review date recorded.
- [ ] Final status and evidence link recorded.

## Per-title catalogue rules

A title may enter the FREEFLIX discovery catalogue only if:
1. Its production origin is the United States or United Kingdom (not merely the source provider's country).
2. Its original release year is 1990 or later.
3. Its title metadata has a reliable provenance.
4. It is deduplicated against existing title records.

A title may be marked **free to watch in South Africa** only if:
1. A current offer is confirmed for South Africa.
2. The offer is genuinely free to the user (ad-supported offers are allowed; trial-only offers are not).
3. Any account, library-card or other eligibility requirement is disclosed.
4. The provider permits the selected playback or handoff method.
5. The offer has a recent successful verification.

## Required title fields

- Canonical title ID
- Display title and original title
- Media kind: movie / series / documentary / live channel
- Original release year
- Production country/countries
- Original language
- Synopsis and genre tags
- Runtime (movie) or season/episode structure (series)
- Cast and crew where licensed metadata permits
- External identifiers (provider IDs and licensed metadata IDs)
- Artwork URL, source and licence/usage basis
- Metadata source and last-updated timestamp
- Provider offer ID and official watch URL
- Offer type: free, free-with-ads, library access, trial, paid
- Playback method: Media3 authorised stream, official embedded player, provider SDK, external handoff
- Rights basis and territory restrictions
- Last availability check and result

## Availability states

- Unknown — not checked yet
- Available free — verified free offer in user's territory
- Available free with ads — verified ad-supported offer
- Library access required — free only with eligible library credentials
- Paid — not a free offer
- Trial only — never advertise as permanently free
- Region restricted — not available in the user's territory
- Unavailable — provider says unavailable
- Expired — previously valid offer has ended
- Rights review — do not expose a playback action until reviewed
- Link-out only — official provider destination, not in-app playback

## Catalogue discovery strategy

1. Discover candidate UK/US titles from licensed metadata and approved provider feeds.
2. Apply origin and year filters before publication.
3. Resolve duplicate titles and remakes with external identifiers and release years.
4. Search qualified provider offers for each title.
5. Verify offer type and South Africa territory independently.
6. Store each provider offer separately; one title can have multiple offers.
7. Only display a playable action when the playback method is approved.
8. Recheck availability on a source-specific schedule and when the user requests a scan.

## Important distinction

A metadata provider, a free streaming service, and a lawful playback integration are three different things. A title's presence in a metadata API does not prove that it is free, available in South Africa, or playable inside FREEFLIX.

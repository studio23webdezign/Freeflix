# FREEFLIX provider qualification review — December 2026

## Decision summary

No reviewed mass-market provider is currently approved as a general-purpose source for FREEFLIX's third-party catalogue and in-app playback. A consumer-facing free service is not automatically an authorised API, catalogue feed, embed target or stream source.

FREEFLIX's initial territory is South Africa (ZA), while its content scope is UK- and US-origin productions released from 1990 onward. These are separate checks: provider availability in ZA does not prove rights for every title, and UK/US catalogue availability does not prove playback is licensed in ZA.

## Candidate findings

| Candidate | What official evidence supports | FREEFLIX decision |
|---|---|---|
| Tubi | Tubi describes its own service as free and ad-supported, with content supplied by studio and independent partners. The public help page is not a third-party catalogue/playback API grant. | Research/partner enquiry only. Do not extract streams, mirror catalogue data or imply ZA availability. |
| Pluto TV | Pluto offers a formal distribution/content partner route. Its terms prohibit copying/stream capture and creating an index of a significant portion of its content unless expressly authorised in writing. | Do not build a scraper or unofficial catalogue connector. Pursue written distribution/technology permission only. |
| Plex free streaming | Plex says its free Live TV service is unavailable in South Africa due to local regulations. This does not establish the status of every other Plex product or title. | Not a viable ZA Live TV source. Reassess other Plex services only with territory and partner/API evidence. |
| BBC shareables / iPlayer | BBC terms allow use of its embed button only for content with an embed button and prohibit taking content out of the player. iPlayer programmes cannot be streamed outside the UK; commercial/business use requires permission. | No iPlayer playback for ZA users. Only consider individually authorised shareable embeds with their original player and explicit permission for the app's use. |
| Internet Archive | Archive permits uploads of works owned by uploaders or in the public domain, but item-level rights data is uploader supplied and not guaranteed. Many works carry non-commercial/attribution conditions. | Remains disabled. Item-by-item evidence and commercial-use permission required; do not treat a playable Archive file as cleared. |
| YouTube | Standard API policies restrict broad aggregation and require use of the official player with its features intact; audiovisual content cannot be extracted for Media3 playback. | Not a general multi-channel source. Narrow authorised channel-owner integrations only if written permission and policy conditions are met. |

## Practical route to a real catalogue

1. Prioritise direct licensing or written distribution agreements with independent UK/US rights-holders and production companies. This is the cleanest route to a catalogue FREEFLIX can actually play.
2. Ask established free-streaming platforms about formal partner/distribution or approved app-integration programmes. A consumer app or public website alone is not sufficient evidence.
3. Keep metadata discovery, artwork rights, promotional embeds, playback rights, advertising rights and territory availability as separate permission flags.
4. For each title/offer, store the rights-holder evidence, allowed territories (including ZA), permitted playback method, ad/commercial conditions, attribution, review date and expiry.
5. If a provider only permits official-player handoff, label it as external viewing; do not claim native in-app playback.

## Source evidence

- Tubi Help Center, “Is Tubi really free and legal?” https://tubitv.com/help-center/About-Tubi/articles/4409975158043
- Pluto TV Terms of Use: https://legal.paramount.com/us/en/plutotv/terms-of-use?r=pluto.tv
- Pluto TV partner programme: https://pluto.tv/partners
- Plex Support, “Frequently Asked Questions — Free Live TV”: https://support.plex.tv/articles/faq-live-tv-on-plex/
- BBC Terms of Use: https://www.bbc.com/usingthebbc/terms-of-use/
- Internet Archive, “Movies and Videos — A Basic Guide”: https://archivesupport.zendesk.com/hc/en-us/articles/360017808151-Movies-and-Videos-A-Basic-Guide
- Internet Archive, “Rights”: https://archivesupport.zendesk.com/hc/en-us/articles/360014759692-Rights
- YouTube API Services Developer Policies: https://developers.google.com/youtube/terms/developer-policies/

## Qualification status

This is a preliminary review of official public-facing materials, not a legal opinion or a provider approval. No candidate in this report is enabled for production scanning or playback. The next source milestone is written permission from a rights-holder or provider plus a documented ZA rights and playback path.

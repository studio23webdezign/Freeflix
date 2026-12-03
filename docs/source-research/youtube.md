# YouTube source qualification

**Decision: not suitable as a general multi-channel FREEFLIX catalogue source under the standard YouTube API terms.**

## Permitted integration shape

YouTube provides the Data API for public video search and the IFrame Player API for embedded playback. Any integration would need to use the official embedded player and preserve its standard controls, branding, links, ads and playback behaviour.

Official documentation:
- [YouTube API Services Developer Policies](https://developers.google.com/youtube/terms/developer-policies/)
- [Developer policy compliance guide](https://developers.google.com/youtube/terms/developer-policies-guide)
- [IFrame Player API](https://developers.google.com/youtube/iframe_api_reference)

## Why this does not meet FREEFLIX's general source requirement

The Developer Policies restrict aggregation of API Data: aggregation is permitted only for channels under the same content owner as recognized by YouTube under content licensing agreements. That is a significant restriction for a catalogue that would otherwise combine unrelated official studios, broadcasters and distributors.

The policies also prohibit downloading, importing, backing up, caching or storing copies of YouTube audiovisual content without prior written approval; offline playback; modifying or blocking player functionality or ads; background playback; and using non-YouTube technologies to access or retrieve API Data or audiovisual content.

Therefore FREEFLIX must not scrape YouTube pages, extract stream URLs, proxy videos, cache video files, remove ads, or use Media3 against YouTube video URLs. The presence of a public video or a channel's claim that it is official does not itself grant FREEFLIX rights to aggregate or redistribute it.

## Possible future exception

A narrowly scoped integration may be evaluated if FREEFLIX obtains written authorization and a qualifying content-owner relationship that covers the exact channels and works. Playback would remain in the official YouTube player and would follow all required player, attribution, ad, privacy, age-rating and API-data policies. It would not be treated as a general-purpose source adapter.

Until then, YouTube is not approved as a FREEFLIX catalogue ingestion or in-app Media3 playback provider.
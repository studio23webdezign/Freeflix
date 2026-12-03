# FREEFLIX Catalogue Domain Model

## Separation of concepts

The domain model keeps four facts independent:

1. **Production origin** determines whether a title meets FREEFLIX's UK/US catalogue scope.
2. **Metadata provenance** identifies where descriptive facts came from.
3. **Provider offer** identifies the service that currently offers the title.
4. **Viewing territory and playback rights** determine whether the user can watch it and which playback method is allowed.

A US-based service offering a French film does not make that film a US production. A UK series listed by a metadata provider is not automatically free to watch. A free offer in the United States is not automatically available in South Africa.

## Scope validation

- Original release year must be known and be 1990 or later.
- At least one production country must be GB or US.
- Display title, canonical ID and metadata source must be present.
- Unknown release year is held for review rather than silently accepted.
- Co-productions qualify when at least one recorded production country is GB or US; country attribution must come from reliable metadata.

## Entity relationships

- catalogue_titles has many catalogue_seasons, catalogue_artwork, stream_offers and external IDs.
- catalogue_seasons belongs to a series title and has many episodes.
- catalogue_episodes belongs to a series and a season.
- stream_offers belongs to one title and one registered source. A title can have multiple offers.
- stream_checks records a time-stamped verification history for an offer.
- Artwork rights are tracked independently from stream rights.

## Availability and playback rules

An offer can be labelled free in a territory only when:
- its offer type is free or free-with-ads;
- the provider confirms availability in that territory;
- rights status is approved;
- the verification timestamp is still fresh;
- account or library eligibility is disclosed.

Native Media3 playback requires a separately approved MEDIA3_AUTHORIZED_STREAM method. Official embeds, provider SDKs and external handoffs must use their own approved routes. A link-out is not an in-app stream.

## Planned relational schema

| Table | Purpose |
|---|---|
| sources | Provider identity, country, official domain and integration status |
| source_terms_reviews | Terms, permissions, territory and review evidence |
| scan_runs | Manual and scheduled scan lifecycle |
| scan_events | Per-source and per-item scan outcomes |
| catalogue_titles | Canonical movie, series, documentary or channel records |
| title_external_ids | Provider and metadata identifiers |
| catalogue_seasons | Series season structure |
| catalogue_episodes | Episode records |
| catalogue_artwork | Artwork provenance, attribution and reuse rights |
| stream_offers | Individual provider offers and playback permission |
| stream_checks | Historical availability verification |
| user_watchlist | User-saved title references |
| user_watch_history | User playback progress and history |

## Implementation status

Kotlin domain models and unit tests are introduced in Sprint 1. The relational schema and Supabase migrations are Sprint 2 work and must be reviewed against current Supabase documentation before deployment.


## Validation rules added in Sprint 1

- Produced catalogue titles require a known original release year of 1990 or later and at least one UK (GB) or US (US) production country. Unknown-year items remain review candidates rather than being admitted.
- Live channels are handled by a separate qualification path; they are not forced into a film/series release-year rule.
- Season numbers may be zero for specials; episode numbers must be positive. Episode records require series and season references, a title, and a valid optional runtime/year.
- Artwork is reusable only when HTTPS source and image URLs are present, rights are approved, and licence or attribution evidence is recorded.
- A free offer requires a fresh, territory-matching provider check, approved rights and a free/free-with-ads offer. Library-membership offers are not labelled generally free.
- Free availability does not automatically mean native playback. Media3 is permitted only for the authorised direct-stream playback method; embeds, SDKs and handoffs remain separate.

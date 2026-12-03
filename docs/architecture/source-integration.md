# FREEFLIX source integration contract

## Provider eligibility

A source can be added only after its terms and technical integration method have
been reviewed. A publicly reachable URL is not, by itself, permission to index,
embed, redistribute or play a stream in another application.

Approved integration methods are represented by `AccessMethod`:
- `OFFICIAL_API`: provider API with permitted catalogue and playback use
- `OFFICIAL_FEED`: provider feed with reuse rights
- `OFFICIAL_EMBED`: provider-authorised embed/player
- `DIRECT_STREAM`: direct playback endpoint explicitly authorised for this use

Every source also records a rights basis and supported territories. Use the
provider's player/SDK when direct Media3 playback is not permitted.

## Scan lifecycle

1. Load enabled sources from the registry.
2. Run each connector using its approved discovery mechanism.
3. Reject entries outside the 1990+ catalogue window.
4. Upsert title, season and episode metadata using stable provider IDs.
5. Record territory and playback method with every playable item.
6. Verify availability without attempting to defeat access controls.
7. Mark expired or unavailable streams; retain catalogue metadata where useful.
8. Persist a scan report and surface warnings to the user.

The Android interfaces in `data/sources` define the first connector contract.
A backend worker and persistent source registry will be added in the next milestone.

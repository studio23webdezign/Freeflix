# FREEFLIX catalogue offers endpoint

**Function:** `GET /functions/v1/catalogue-offers?title_id=<uuid>&territory=ZA`

The endpoint returns only offers that pass every database gate:
- Parent title is published.
- Offer and source are enabled and rights-approved.
- Source has a current terms review and an approved/integrated state.
- Requested territory is enabled and included on the offer.
- Latest territory-specific check is free/free-with-ads and has not expired.
- Offer verification has not expired.
- Playback method is explicitly allowed by the source's reviewed permissions.
- Library-membership-only offers are excluded.

The endpoint defaults to ZA and accepts only ZA, GB or US. It requires the Supabase publishable API key in the `apikey` header. The function itself uses the project service-role key from its server environment; that key is never returned to the client or committed.

For Media3 offers, `direct_stream_uri` is returned only when the source explicitly permits direct playback and the offer has an approved direct-stream route. Other playback methods return the official provider URL and method, never an extracted media URL.

No production offers are seeded yet. An empty response is expected until a source is reviewed, integrated, and a title/offer has passed verification.

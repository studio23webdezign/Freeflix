-- Backend-only row-level security for private ingestion tables.
-- The private schema remains unexposed and has no USAGE grant for client roles.
-- service_role is the only role with an explicit table policy.

ALTER TABLE private.sources ENABLE ROW LEVEL SECURITY;
ALTER TABLE private.source_terms_reviews ENABLE ROW LEVEL SECURITY;
ALTER TABLE private.scan_runs ENABLE ROW LEVEL SECURITY;
ALTER TABLE private.scan_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE private.title_external_ids ENABLE ROW LEVEL SECURITY;
ALTER TABLE private.stream_offers ENABLE ROW LEVEL SECURITY;
ALTER TABLE private.stream_checks ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "service role manages sources" ON private.sources;
CREATE POLICY "service role manages sources"
ON private.sources FOR ALL TO service_role
USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "service role manages source terms reviews" ON private.source_terms_reviews;
CREATE POLICY "service role manages source terms reviews"
ON private.source_terms_reviews FOR ALL TO service_role
USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "service role manages scan runs" ON private.scan_runs;
CREATE POLICY "service role manages scan runs"
ON private.scan_runs FOR ALL TO service_role
USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "service role manages scan events" ON private.scan_events;
CREATE POLICY "service role manages scan events"
ON private.scan_events FOR ALL TO service_role
USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "service role manages title external ids" ON private.title_external_ids;
CREATE POLICY "service role manages title external ids"
ON private.title_external_ids FOR ALL TO service_role
USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "service role manages stream offers" ON private.stream_offers;
CREATE POLICY "service role manages stream offers"
ON private.stream_offers FOR ALL TO service_role
USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "service role manages stream checks" ON private.stream_checks;
CREATE POLICY "service role manages stream checks"
ON private.stream_checks FOR ALL TO service_role
USING (true) WITH CHECK (true);

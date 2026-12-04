-- Transactional smoke test for FREEFLIX leased scan jobs and draft ingestion.
-- Safe to run against a non-production test project: all fixture writes roll back.
begin;
do $test$
declare
  v_source uuid;
  v_run uuid;
  v_job jsonb;
  v_token uuid;
  v_result jsonb;
  v_title_id uuid;
  v_title text;
begin
  insert into private.sources (
    slug, name, provider_country, homepage_url, terms_url, review_status,
    discovery_allowed, metadata_allowed, enabled, last_reviewed_at
  ) values (
    'ci-lease-smoke', 'CI Lease Smoke', 'US',
    'https://provider.example', 'https://provider.example/terms', 'approved',
    true, true, true, now()
  ) returning id into v_source;

  insert into private.scan_runs(source_id, trigger_type)
  values (v_source, 'manual') returning id into v_run;

  select value into v_job from public.claim_scan_jobs(1, 300) as value
  where value->>'scan_run_id' = v_run::text;
  if v_job is null then raise exception 'claim_smoke_failed'; end if;
  v_token := (v_job->>'claim_token')::uuid;

  if not public.heartbeat_scan_job(v_run, v_token, 300) then
    raise exception 'active_heartbeat_failed';
  end if;
  update private.scan_runs set lease_expires_at = now() - interval '1 second'
  where id = v_run;
  if public.heartbeat_scan_job(v_run, v_token, 300) then
    raise exception 'expired_heartbeat_should_fail';
  end if;
  if public.complete_scan_job(v_run, v_token, 0, 0, 0, 0, 0) then
    raise exception 'expired_completion_should_fail';
  end if;
  if public.retry_scan_job(v_run, v_token, 'stale_worker', 60) <> 'claim_lost' then
    raise exception 'expired_retry_should_fail';
  end if;

  perform public.claim_scan_jobs(1, 300);
  if (select status from private.scan_runs where id=v_run) <> 'retry_wait' then
    raise exception 'expired_lease_recovery_failed';
  end if;
  update private.scan_runs set next_attempt_at=now() where id=v_run;
  select value into v_job from public.claim_scan_jobs(1, 300) as value
  where value->>'scan_run_id' = v_run::text;
  if v_job is null then raise exception 'retry_reclaim_failed'; end if;
  v_token := (v_job->>'claim_token')::uuid;
  if public.retry_scan_job(v_run, v_token, 'smoke_retry', 60) <> 'retry_wait' then
    raise exception 'retry_transition_failed';
  end if;

  v_result := public.persist_discovered_titles(v_source, jsonb_build_array(jsonb_build_object(
    'provider_title_id','smoke-film-1','title','Smoke Test Feature',
    'kind','movie','release_year',1990,'production_countries',jsonb_build_array('US'),
    'metadata_source','ci-lease-smoke'
  )));
  if (v_result->>'added_count')::integer <> 1 then
    raise exception 'draft_insert_failed';
  end if;
  select id into v_title_id from public.titles
  where canonical_key='ci-lease-smoke:smoke-film-1';
  if v_title_id is null then raise exception 'draft_not_found'; end if;
  if (select publication_status from public.titles where id=v_title_id) <> 'draft' then
    raise exception 'draft_was_published';
  end if;

  v_result := public.persist_discovered_titles(v_source, jsonb_build_array(jsonb_build_object(
    'provider_title_id','smoke-film-1','title','Smoke Test Feature Updated',
    'kind','movie','release_year',1990,'production_countries',jsonb_build_array('US'),
    'metadata_source','ci-lease-smoke'
  )));
  if (v_result->>'updated_count')::integer <> 1 then
    raise exception 'draft_dedup_update_failed';
  end if;

  v_result := public.persist_discovered_titles(v_source, jsonb_build_array(jsonb_build_object(
    'provider_title_id','smoke-film-invalid','title','Invalid Pre-1990',
    'kind','movie','release_year',1989,'production_countries',jsonb_build_array('US'),
    'metadata_source','ci-lease-smoke'
  )));
  if (v_result->>'rejected_count')::integer <> 1 then
    raise exception 'invalid_title_not_rejected';
  end if;

  update public.titles set publication_status='published' where id=v_title_id;
  perform public.persist_discovered_titles(v_source, jsonb_build_array(jsonb_build_object(
    'provider_title_id','smoke-film-1','title','Must Not Change Published Title',
    'kind','movie','release_year',1990,'production_countries',jsonb_build_array('US'),
    'metadata_source','ci-lease-smoke'
  )));
  select display_title into v_title from public.titles where id=v_title_id;
  if v_title <> 'Smoke Test Feature Updated' then
    raise exception 'published_title_was_modified';
  end if;
end;
$test$;
rollback;

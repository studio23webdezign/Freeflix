-- Durable worker leases, retry metadata and service-role-only queue RPCs.
alter table private.scan_runs
  add column if not exists claim_token uuid,
  add column if not exists lease_expires_at timestamptz,
  add column if not exists attempt_count integer not null default 0,
  add column if not exists max_attempts integer not null default 5,
  add column if not exists next_attempt_at timestamptz not null default now(),
  add column if not exists last_error text;

create index if not exists scan_runs_claimable_idx
  on private.scan_runs (status, next_attempt_at, created_at);

create index if not exists scan_runs_expired_lease_idx
  on private.scan_runs (lease_expires_at)
  where status = 'running';

create or replace function public.claim_scan_jobs(
  p_batch_size integer default 1,
  p_lease_seconds integer default 300
)
returns setof jsonb
language plpgsql
security invoker
set search_path = ''
as $function$
declare
  v_batch integer := greatest(1, least(coalesce(p_batch_size, 1), 10));
  v_lease integer := greatest(60, least(coalesce(p_lease_seconds, 300), 1800));
begin
  update private.scan_runs as r
  set status = case when r.attempt_count >= r.max_attempts then 'dead_letter' else 'retry_wait' end,
      claim_token = null,
      lease_expires_at = null,
      next_attempt_at = now() + interval '30 seconds',
      last_error = coalesce(r.last_error, 'worker_lease_expired')
  where r.status = 'running'
    and r.lease_expires_at is not null
    and r.lease_expires_at <= now();

  return query
  with candidates as (
    select r.id
    from private.scan_runs as r
    join private.sources as s on s.id = r.source_id
    where r.status in ('queued', 'retry_wait')
      and r.next_attempt_at <= now()
      and r.attempt_count < r.max_attempts
      and s.enabled = true
      and s.review_status in ('approved', 'integrated')
      and s.terms_url is not null
      and s.last_reviewed_at is not null
      and s.discovery_allowed = true
      and s.metadata_allowed = true
    order by r.created_at
    for update of r skip locked
    limit v_batch
  ),
  claimed as (
    update private.scan_runs as r
    set status = 'running',
        claim_token = gen_random_uuid(),
        lease_expires_at = now() + make_interval(secs => v_lease),
        started_at = coalesce(r.started_at, now()),
        attempt_count = r.attempt_count + 1,
        last_error = null
    from candidates as c
    where r.id = c.id
    returning r.*
  )
  select jsonb_build_object(
    'scan_run_id', c.id,
    'source_id', c.source_id,
    'trigger_type', c.trigger_type,
    'claim_token', c.claim_token,
    'lease_expires_at', c.lease_expires_at,
    'attempt_count', c.attempt_count,
    'source', jsonb_build_object(
      'slug', s.slug,
      'name', s.name,
      'review_status', s.review_status,
      'enabled', s.enabled,
      'terms_url', s.terms_url,
      'terms_reviewed_at', s.last_reviewed_at,
      'metadata_discovery_allowed', s.metadata_allowed and s.discovery_allowed,
      'artwork_allowed', s.artwork_allowed,
      'official_embed_allowed', s.embed_allowed,
      'direct_playback_allowed', s.direct_playback_allowed,
      'provider_sdk_allowed', s.provider_sdk_allowed
    )
  )
  from claimed as c
  join private.sources as s on s.id = c.source_id;
end;
$function$;

create or replace function public.complete_scan_job(
  p_scan_run_id uuid,
  p_claim_token uuid,
  p_discovered_count integer default 0,
  p_added_count integer default 0,
  p_updated_count integer default 0,
  p_unavailable_count integer default 0,
  p_error_count integer default 0
)
returns boolean
language plpgsql
security invoker
set search_path = ''
as $function$
declare
  v_updated integer;
begin
  if least(p_discovered_count, p_added_count, p_updated_count, p_unavailable_count, p_error_count) < 0 then
    raise exception 'negative_scan_counter';
  end if;

  update private.scan_runs
  set status = case when p_error_count > 0 then 'failed' else 'completed' end,
      discovered_count = p_discovered_count,
      added_count = p_added_count,
      updated_count = p_updated_count,
      unavailable_count = p_unavailable_count,
      error_count = p_error_count,
      finished_at = now(),
      claim_token = null,
      lease_expires_at = null
  where id = p_scan_run_id
    and claim_token = p_claim_token
    and status = 'running';

  get diagnostics v_updated = row_count;
  return v_updated = 1;
end;
$function$;

create or replace function public.retry_scan_job(
  p_scan_run_id uuid,
  p_claim_token uuid,
  p_error_code text,
  p_retry_delay_seconds integer default 60
)
returns text
language plpgsql
security invoker
set search_path = ''
as $function$
declare
  v_status text;
begin
  update private.scan_runs
  set status = case when attempt_count >= max_attempts then 'dead_letter' else 'retry_wait' end,
      next_attempt_at = now() + make_interval(secs => greatest(10, least(coalesce(p_retry_delay_seconds, 60), 3600))),
      last_error = left(coalesce(nullif(p_error_code, ''), 'worker_error'), 120),
      claim_token = null,
      lease_expires_at = null,
      finished_at = case when attempt_count >= max_attempts then now() else null end
  where id = p_scan_run_id
    and claim_token = p_claim_token
    and status = 'running'
  returning status into v_status;

  if not found then
    return 'claim_lost';
  end if;

  insert into private.scan_events (scan_run_id, severity, event_code, message)
  values (
    p_scan_run_id,
    case when v_status = 'dead_letter' then 'error' else 'warning' end,
    case when v_status = 'dead_letter' then 'scan_dead_lettered' else 'scan_retry_scheduled' end,
    left(coalesce(nullif(p_error_code, ''), 'worker_error'), 120)
  );
  return v_status;
end;
$function$;

revoke all on function public.claim_scan_jobs(integer, integer) from public, anon, authenticated;
revoke all on function public.complete_scan_job(uuid, uuid, integer, integer, integer, integer, integer) from public, anon, authenticated;
revoke all on function public.retry_scan_job(uuid, uuid, text, integer) from public, anon, authenticated;
grant execute on function public.claim_scan_jobs(integer, integer) to service_role;
grant execute on function public.complete_scan_job(uuid, uuid, integer, integer, integer, integer, integer) to service_role;
grant execute on function public.retry_scan_job(uuid, uuid, text, integer) to service_role;

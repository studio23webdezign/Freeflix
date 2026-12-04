-- Reject work from expired leases and allow active workers to renew their lease.
create or replace function public.heartbeat_scan_job(
  p_scan_run_id uuid,
  p_claim_token uuid,
  p_lease_seconds integer default 300
)
returns boolean
language plpgsql
security invoker
set search_path = ''
as $function$
declare
  v_updated integer;
  v_lease integer := greatest(60, least(coalesce(p_lease_seconds, 300), 1800));
begin
  update private.scan_runs
  set lease_expires_at = now() + make_interval(secs => v_lease)
  where id = p_scan_run_id
    and claim_token = p_claim_token
    and status = 'running'
    and lease_expires_at > now();

  get diagnostics v_updated = row_count;
  return v_updated = 1;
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
      discovered_count = coalesce(p_discovered_count, 0),
      added_count = coalesce(p_added_count, 0),
      updated_count = coalesce(p_updated_count, 0),
      unavailable_count = coalesce(p_unavailable_count, 0),
      error_count = coalesce(p_error_count, 0),
      finished_at = now(),
      claim_token = null,
      lease_expires_at = null
  where id = p_scan_run_id
    and claim_token = p_claim_token
    and status = 'running'
    and lease_expires_at > now();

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
    and lease_expires_at > now()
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

revoke all on function public.heartbeat_scan_job(uuid, uuid, integer) from public, anon, authenticated;
grant execute on function public.heartbeat_scan_job(uuid, uuid, integer) to service_role;

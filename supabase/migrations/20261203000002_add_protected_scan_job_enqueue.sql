-- Protected, idempotent scan enqueue for trusted backend callers only.
create unique index if not exists scan_runs_source_idempotency_uidx
  on private.scan_runs (source_id, idempotency_key)
  where idempotency_key is not null;

drop function if exists public.enqueue_eligible_source_scans(text, text);

create function public.enqueue_eligible_source_scans(
  p_trigger_type text,
  p_idempotency_key text
)
returns table (
  scan_run_id uuid,
  source_id uuid,
  source_slug text,
  run_status text
)
language plpgsql
security invoker
set search_path = ''
as $function$
begin
  if p_trigger_type not in ('manual', 'scheduled') then
    raise exception 'unsupported_trigger_type';
  end if;

  if p_idempotency_key is null
     or length(btrim(p_idempotency_key)) < 8
     or length(p_idempotency_key) > 160 then
    raise exception 'invalid_idempotency_key';
  end if;

  return query
  with inserted as (
    insert into private.scan_runs (
      source_id,
      trigger_type,
      status,
      idempotency_key
    )
    select
      s.id,
      p_trigger_type,
      'queued',
      p_idempotency_key || ':' || s.slug
    from private.sources as s
    where s.enabled = true
      and s.review_status in ('approved', 'integrated')
      and s.terms_url is not null
      and s.last_reviewed_at is not null
      and s.metadata_allowed = true
      and s.discovery_allowed = true
    on conflict (source_id, idempotency_key)
      where idempotency_key is not null
    do nothing
    returning id, source_id, status
  )
  select i.id, i.source_id, s.slug, i.status
  from inserted as i
  join private.sources as s on s.id = i.source_id;
end;
$function$;

revoke all on function public.enqueue_eligible_source_scans(text, text) from public;
revoke all on function public.enqueue_eligible_source_scans(text, text) from anon, authenticated;
grant execute on function public.enqueue_eligible_source_scans(text, text) to service_role;

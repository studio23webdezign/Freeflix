-- Add a tightly scoped backend-only RPC for verified free offers.
alter table private.sources
  add column provider_sdk_allowed boolean not null default false;

create or replace function public.get_verified_title_offers(
  p_title_id uuid,
  p_territory text
)
returns table (
  offer_id uuid,
  title_id uuid,
  source_name text,
  official_watch_url text,
  offer_type text,
  availability_status text,
  playback_method text,
  account_required boolean,
  direct_stream_uri text,
  checked_at timestamptz,
  expires_at timestamptz
)
language sql
stable
security definer
set search_path = ''
as $$
  with latest_checks as (
    select distinct on (sc.offer_id)
      sc.offer_id, sc.result, sc.checked_at, sc.expires_at
    from private.stream_checks sc
    where sc.territory_code = p_territory
    order by sc.offer_id, sc.checked_at desc
  )
  select
    o.id, o.title_id, s.name, o.official_watch_url, o.offer_type,
    o.availability_status, o.playback_method, o.account_required,
    case
      when o.playback_method = 'media3_authorized_stream' and s.direct_playback_allowed
        then o.direct_stream_uri
      else null
    end,
    lc.checked_at, lc.expires_at
  from private.stream_offers o
  join private.sources s on s.id = o.source_id
  join latest_checks lc on lc.offer_id = o.id
  join public.titles t on t.id = o.title_id
  join public.territories tr on tr.code = p_territory and tr.enabled
  where o.title_id = p_title_id
    and p_territory = any(o.territories)
    and t.publication_status = 'published'
    and o.is_enabled
    and o.rights_status = 'approved'
    and s.enabled
    and s.review_status in ('approved','integrated')
    and s.terms_url is not null
    and s.last_reviewed_at is not null
    and o.offer_type in ('free','free_with_ads')
    and lc.result in ('available_free','available_free_with_ads')
    and lc.expires_at > now()
    and o.verified_until > now()
    and (
      (o.playback_method = 'media3_authorized_stream'
        and s.direct_playback_allowed and o.direct_stream_uri is not null)
      or (o.playback_method = 'official_embed' and s.embed_allowed)
      or (o.playback_method = 'provider_sdk' and s.provider_sdk_allowed)
      or o.playback_method = 'external_handoff'
    )
    and not o.library_membership_required
    and (
      (o.offer_type = 'free' and lc.result = 'available_free')
      or (o.offer_type = 'free_with_ads' and lc.result = 'available_free_with_ads')
    )
  order by s.name;
$$;

revoke all on function public.get_verified_title_offers(uuid,text) from public, anon, authenticated;
grant execute on function public.get_verified_title_offers(uuid,text) to service_role;

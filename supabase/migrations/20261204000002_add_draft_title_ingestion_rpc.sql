-- Persist only vetted metadata as unpublished drafts. This does not create
-- artwork, offers, stream URLs or playable catalogue entries.
create or replace function public.persist_discovered_titles(
  p_source_id uuid,
  p_records jsonb
)
returns jsonb
language plpgsql
security invoker
set search_path = ''
as $function$
declare
  v_source private.sources%rowtype;
  v_record jsonb;
  v_provider_id text;
  v_title text;
  v_kind text;
  v_year integer;
  v_countries text[];
  v_canonical_key text;
  v_title_id uuid;
  v_inserted integer := 0;
  v_updated integer := 0;
  v_rejected integer := 0;
  v_synopsis text;
  v_source_url text;
  v_rows integer;
begin
  if jsonb_typeof(p_records) is distinct from 'array' then
    raise exception 'invalid_title_batch';
  end if;
  if jsonb_array_length(p_records) > 100 then
    raise exception 'invalid_title_batch';
  end if;

  select * into v_source
  from private.sources
  where id = p_source_id
    and enabled = true
    and review_status in ('approved', 'integrated')
    and terms_url is not null
    and last_reviewed_at is not null
    and discovery_allowed = true
    and metadata_allowed = true;

  if not found then
    raise exception 'source_not_eligible';
  end if;

  for v_record in select value from jsonb_array_elements(p_records)
  loop
    if jsonb_typeof(v_record) is distinct from 'object'
       or jsonb_typeof(v_record->'production_countries') is distinct from 'array'
       or jsonb_array_length(v_record->'production_countries') = 0 then
      v_rejected := v_rejected + 1;
      continue;
    end if;

    v_provider_id := nullif(btrim(v_record->>'provider_title_id'), '');
    v_title := nullif(btrim(v_record->>'title'), '');
    v_kind := lower(coalesce(v_record->>'kind', ''));
    v_year := case when coalesce(v_record->>'release_year','') ~ '^[0-9]{4}$'
      then (v_record->>'release_year')::integer else null end;
    v_synopsis := nullif(btrim(v_record->>'synopsis'), '');
    v_source_url := nullif(btrim(v_record->>'metadata_source_url'), '');

    if v_provider_id is null
       or length(v_provider_id) > 200
       or v_title is null
       or length(v_title) > 500
       or v_kind not in ('movie', 'series', 'documentary')
       or v_year is null
       or v_year < 1990
       or v_year > extract(year from now())::integer
       or exists (
         select 1
         from jsonb_array_elements_text(v_record->'production_countries') as country
         where upper(country) not in ('GB', 'US')
       )
       or not exists (
         select 1
         from jsonb_array_elements_text(v_record->'production_countries') as country
         where upper(country) in ('GB', 'US')
       )
       or coalesce(v_record->>'metadata_source','') <> v_source.slug
       or (v_source_url is not null and v_source_url !~ '^https://[^/[:space:]]+') then
      v_rejected := v_rejected + 1;
      continue;
    end if;

    select array_agg(distinct upper(country))
      into v_countries
    from jsonb_array_elements_text(v_record->'production_countries') as country;

    v_canonical_key := lower(v_source.slug) || ':' || v_provider_id;

    insert into public.titles (
      canonical_key,
      display_title,
      kind,
      release_year,
      production_countries,
      synopsis,
      publication_status,
      metadata_source,
      metadata_source_url
    )
    values (
      v_canonical_key,
      v_title,
      v_kind,
      v_year,
      v_countries,
      left(v_synopsis, 10000),
      'draft',
      v_source.slug,
      v_source_url
    )
    on conflict (canonical_key) do nothing
    returning id into v_title_id;

    if v_title_id is null then
      select id into v_title_id
      from public.titles
      where canonical_key = v_canonical_key;

      update public.titles
      set display_title = v_title,
          kind = v_kind,
          release_year = v_year,
          production_countries = v_countries,
          synopsis = left(v_synopsis, 10000),
          metadata_source_url = coalesce(v_source_url, metadata_source_url),
          updated_at = now()
      where id = v_title_id
        and publication_status = 'draft';
      get diagnostics v_rows = row_count;
      v_updated := v_updated + v_rows;
    else
      v_inserted := v_inserted + 1;
    end if;

    insert into private.title_external_ids (
      title_id,
      provider,
      external_id,
      external_url
    )
    values (
      v_title_id,
      v_source.slug,
      v_provider_id,
      v_source_url
    )
    on conflict (provider, external_id)
    do update set external_url = coalesce(excluded.external_url, private.title_external_ids.external_url);
  end loop;

  return jsonb_build_object(
    'added_count', v_inserted,
    'updated_count', v_updated,
    'rejected_count', v_rejected
  );
end;
$function$;

revoke all on function public.persist_discovered_titles(uuid, jsonb) from public, anon, authenticated;
grant execute on function public.persist_discovered_titles(uuid, jsonb) to service_role;

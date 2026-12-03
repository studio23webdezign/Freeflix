-- FREEFLIX initial schema. PEND legacy application objects were cleared before this migration.
create extension if not exists pgcrypto with schema extensions;
create schema if not exists private;
revoke all on schema private from public, anon, authenticated;
grant usage on schema private to service_role;

create table public.territories (
  code text primary key check (code ~ '^[A-Z]{2}$'),
  name text not null,
  enabled boolean not null default true,
  created_at timestamptz not null default now()
);
insert into public.territories(code,name) values
 ('GB','United Kingdom'),('US','United States'),('ZA','South Africa')
on conflict (code) do nothing;

create table public.titles (
  id uuid primary key default gen_random_uuid(),
  canonical_key text not null unique,
  display_title text not null check (length(btrim(display_title)) > 0),
  original_title text,
  kind text not null check (kind in ('movie','series','documentary')),
  release_year integer not null check (release_year >= 1990 and release_year <= 2100),
  production_countries text[] not null check (
    cardinality(production_countries) > 0
    and production_countries <@ array['GB','US']::text[]
    and production_countries && array['GB','US']::text[]
  ),
  original_language text,
  synopsis text,
  genres text[] not null default '{}',
  publication_status text not null default 'draft'
    check (publication_status in ('draft','published','archived')),
  metadata_source text not null,
  metadata_source_url text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index titles_published_year_idx on public.titles(release_year desc, display_title)
  where publication_status = 'published';
create index titles_genres_idx on public.titles using gin(genres);

create table private.title_external_ids (
  id uuid primary key default gen_random_uuid(),
  title_id uuid not null references public.titles(id) on delete cascade,
  provider text not null,
  external_id text not null,
  external_url text,
  created_at timestamptz not null default now(),
  unique(provider, external_id)
);
create index title_external_ids_title_idx on private.title_external_ids(title_id);

create table public.seasons (
  id uuid primary key default gen_random_uuid(),
  series_id uuid not null references public.titles(id) on delete cascade,
  season_number integer not null check (season_number >= 0),
  title text,
  synopsis text,
  release_year integer check (release_year is null or release_year >= 1990),
  created_at timestamptz not null default now(),
  unique(series_id, season_number)
);
create index seasons_series_idx on public.seasons(series_id);

create table public.episodes (
  id uuid primary key default gen_random_uuid(),
  series_id uuid not null references public.titles(id) on delete cascade,
  season_id uuid not null references public.seasons(id) on delete cascade,
  episode_number integer not null check (episode_number > 0),
  display_title text not null,
  synopsis text,
  release_date date,
  runtime_seconds integer check (runtime_seconds is null or runtime_seconds > 0),
  created_at timestamptz not null default now(),
  unique(season_id, episode_number)
);
create index episodes_series_season_idx on public.episodes(series_id, season_id, episode_number);

create table public.artwork (
  id uuid primary key default gen_random_uuid(),
  title_id uuid not null references public.titles(id) on delete cascade,
  artwork_type text not null check (artwork_type in ('poster','backdrop','logo','still')),
  image_url text not null check (image_url ~ '^https://'),
  source_url text check (source_url is null or source_url ~ '^https://'),
  licence_name text,
  licence_url text,
  attribution text,
  rights_status text not null default 'pending_review'
    check (rights_status in ('pending_review','approved','rejected','suspended')),
  is_primary boolean not null default false,
  created_at timestamptz not null default now()
);
create index artwork_title_idx on public.artwork(title_id);

create table private.sources (
  id uuid primary key default gen_random_uuid(),
  slug text not null unique check (slug ~ '^[a-z0-9][a-z0-9-]*$'),
  name text not null,
  provider_country text check (provider_country is null or provider_country in ('GB','US','ZA')),
  homepage_url text not null check (homepage_url ~ '^https://'),
  terms_url text check (terms_url is null or terms_url ~ '^https://'),
  review_status text not null default 'discovered'
    check (review_status in ('discovered','research_required','approved','integrated','suspended','rejected')),
  discovery_allowed boolean not null default false,
  metadata_allowed boolean not null default false,
  artwork_allowed boolean not null default false,
  embed_allowed boolean not null default false,
  direct_playback_allowed boolean not null default false,
  commercial_use_allowed boolean not null default false,
  enabled boolean not null default false,
  last_reviewed_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check (not enabled or (review_status in ('approved','integrated') and terms_url is not null and last_reviewed_at is not null))
);

create table private.source_terms_reviews (
  id uuid primary key default gen_random_uuid(),
  source_id uuid not null references private.sources(id) on delete cascade,
  terms_url text not null check (terms_url ~ '^https://'),
  reviewed_at timestamptz not null default now(),
  reviewer text not null,
  discovery_allowed boolean not null default false,
  metadata_allowed boolean not null default false,
  artwork_allowed boolean not null default false,
  embed_allowed boolean not null default false,
  direct_playback_allowed boolean not null default false,
  commercial_use_allowed boolean not null default false,
  notes text,
  evidence_url text check (evidence_url is null or evidence_url ~ '^https://')
);
create index source_reviews_source_date_idx on private.source_terms_reviews(source_id, reviewed_at desc);

create table private.scan_runs (
  id uuid primary key default gen_random_uuid(),
  source_id uuid not null references private.sources(id) on delete restrict,
  trigger_type text not null check (trigger_type in ('manual','scheduled','retry')),
  status text not null default 'queued'
    check (status in ('queued','running','completed','completed_with_errors','failed','cancelled')),
  idempotency_key text unique,
  started_at timestamptz,
  finished_at timestamptz,
  discovered_count integer not null default 0 check (discovered_count >= 0),
  added_count integer not null default 0 check (added_count >= 0),
  updated_count integer not null default 0 check (updated_count >= 0),
  unavailable_count integer not null default 0 check (unavailable_count >= 0),
  error_count integer not null default 0 check (error_count >= 0),
  created_at timestamptz not null default now()
);
create index scan_runs_source_created_idx on private.scan_runs(source_id, created_at desc);

create table private.scan_events (
  id bigint generated always as identity primary key,
  scan_run_id uuid not null references private.scan_runs(id) on delete cascade,
  severity text not null check (severity in ('debug','info','warning','error')),
  event_code text not null,
  message text not null,
  provider_reference text,
  created_at timestamptz not null default now()
);
create index scan_events_run_created_idx on private.scan_events(scan_run_id, created_at);

create table private.stream_offers (
  id uuid primary key default gen_random_uuid(),
  title_id uuid not null references public.titles(id) on delete cascade,
  source_id uuid not null references private.sources(id) on delete restrict,
  official_watch_url text not null check (official_watch_url ~ '^https://'),
  offer_type text not null check (offer_type in ('free','free_with_ads','library_access','free_trial','paid')),
  availability_status text not null default 'unknown'
    check (availability_status in ('unknown','available_free','available_free_with_ads','library_access_required','paid','trial_only','region_restricted','unavailable','expired','rights_review','link_out_only')),
  playback_method text not null check (playback_method in ('media3_authorized_stream','official_embed','provider_sdk','external_handoff')),
  territories text[] not null default '{}',
  rights_status text not null default 'pending_review'
    check (rights_status in ('pending_review','approved','rejected','suspended')),
  account_required boolean not null default false,
  library_membership_required boolean not null default false,
  direct_stream_uri text,
  verified_at timestamptz,
  verified_until timestamptz,
  is_enabled boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check (direct_stream_uri is null or direct_stream_uri ~ '^https://'),
  check (not is_enabled or (rights_status = 'approved' and verified_at is not null and verified_until is not null))
);
create index stream_offers_title_idx on private.stream_offers(title_id);
create index stream_offers_source_idx on private.stream_offers(source_id);
create index stream_offers_expiry_idx on private.stream_offers(verified_until) where is_enabled;

create table private.stream_checks (
  id uuid primary key default gen_random_uuid(),
  offer_id uuid not null references private.stream_offers(id) on delete cascade,
  territory_code text not null references public.territories(code),
  result text not null check (result in ('available_free','available_free_with_ads','library_access_required','paid','trial_only','region_restricted','unavailable','expired','error')),
  checked_at timestamptz not null default now(),
  expires_at timestamptz,
  http_status integer check (http_status is null or http_status between 100 and 599),
  provider_reference text,
  safe_message text
);
create index stream_checks_latest_idx on private.stream_checks(offer_id, territory_code, checked_at desc);

create table public.user_watchlist (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title_id uuid not null references public.titles(id) on delete cascade,
  created_at timestamptz not null default now(),
  unique(user_id, title_id)
);
create index watchlist_user_created_idx on public.user_watchlist(user_id, created_at desc);

create table public.watch_history (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title_id uuid not null references public.titles(id) on delete cascade,
  episode_id uuid references public.episodes(id) on delete set null,
  progress_seconds integer not null default 0 check (progress_seconds >= 0),
  duration_seconds integer check (duration_seconds is null or duration_seconds > 0),
  completed boolean not null default false,
  last_watched_at timestamptz not null default now(),
  unique(user_id, title_id, episode_id)
);
create index watch_history_user_recent_idx on public.watch_history(user_id, last_watched_at desc);

alter default privileges for role postgres in schema public
  revoke all on tables from anon, authenticated;
alter default privileges for role postgres in schema public
  revoke all on sequences from anon, authenticated;
alter default privileges for role postgres in schema public
  revoke execute on functions from public, anon, authenticated;

revoke all on all tables in schema public from anon, authenticated;
revoke all on all sequences in schema public from anon, authenticated;
revoke all on all functions in schema public from public, anon, authenticated;

grant select on public.territories, public.titles, public.seasons, public.episodes, public.artwork
  to anon, authenticated;
grant select, insert, update, delete on public.user_watchlist, public.watch_history to authenticated;

alter table public.territories enable row level security;
alter table public.titles enable row level security;
alter table public.seasons enable row level security;
alter table public.episodes enable row level security;
alter table public.artwork enable row level security;
alter table public.user_watchlist enable row level security;
alter table public.watch_history enable row level security;

create policy "enabled territories are readable" on public.territories
  for select to anon, authenticated using (enabled);
create policy "published titles are readable" on public.titles
  for select to anon, authenticated using (publication_status = 'published');
create policy "seasons of published series are readable" on public.seasons
  for select to anon, authenticated using (
    exists (select 1 from public.titles t where t.id = series_id and t.publication_status = 'published' and t.kind = 'series')
  );
create policy "episodes of published series are readable" on public.episodes
  for select to anon, authenticated using (
    exists (select 1 from public.titles t where t.id = series_id and t.publication_status = 'published' and t.kind = 'series')
  );
create policy "approved artwork for published titles is readable" on public.artwork
  for select to anon, authenticated using (
    rights_status = 'approved' and exists (
      select 1 from public.titles t where t.id = title_id and t.publication_status = 'published'
    )
  );

create policy "users read their own watchlist" on public.user_watchlist
  for select to authenticated using ((select auth.uid()) = user_id);
create policy "users add to their own watchlist" on public.user_watchlist
  for insert to authenticated with check ((select auth.uid()) = user_id);
create policy "users remove from their own watchlist" on public.user_watchlist
  for delete to authenticated using ((select auth.uid()) = user_id);
create policy "users read their own watch history" on public.watch_history
  for select to authenticated using ((select auth.uid()) = user_id);
create policy "users create their own watch history" on public.watch_history
  for insert to authenticated with check ((select auth.uid()) = user_id);
create policy "users update their own watch history" on public.watch_history
  for update to authenticated using ((select auth.uid()) = user_id)
  with check ((select auth.uid()) = user_id);
create policy "users delete their own watch history" on public.watch_history
  for delete to authenticated using ((select auth.uid()) = user_id);

grant all on all tables in schema private to service_role;
grant all on all sequences in schema private to service_role;
alter default privileges for role postgres in schema private grant all on tables to service_role;
alter default privileges for role postgres in schema private grant all on sequences to service_role;

comment on schema private is 'FREEFLIX internal source registry, ingestion, scan and stream verification data; never expose through the Data API.';
comment on table public.titles is 'Canonical UK/US-origin catalogue metadata; only published rows are public.';
comment on table private.stream_offers is 'Provider offers and rights metadata; read and written only by trusted backend services.';
comment on table private.stream_checks is 'Append-only territory-specific stream availability verification history.';

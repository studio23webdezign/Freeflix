-- Personal watch data is reserved for registered accounts, not anonymous Auth sessions.
drop policy if exists "users read their own watchlist" on public.user_watchlist;
drop policy if exists "users add to their own watchlist" on public.user_watchlist;
drop policy if exists "users remove from their own watchlist" on public.user_watchlist;
drop policy if exists "users read their own watch history" on public.watch_history;
drop policy if exists "users create their own watch history" on public.watch_history;
drop policy if exists "users update their own watch history" on public.watch_history;
drop policy if exists "users delete their own watch history" on public.watch_history;

create policy "registered users read their own watchlist" on public.user_watchlist
  for select to authenticated
  using ((select auth.uid()) = user_id and coalesce(((select auth.jwt())->>'is_anonymous'),'false') <> 'true');
create policy "registered users add to their own watchlist" on public.user_watchlist
  for insert to authenticated
  with check ((select auth.uid()) = user_id and coalesce(((select auth.jwt())->>'is_anonymous'),'false') <> 'true');
create policy "registered users remove from their own watchlist" on public.user_watchlist
  for delete to authenticated
  using ((select auth.uid()) = user_id and coalesce(((select auth.jwt())->>'is_anonymous'),'false') <> 'true');

create policy "registered users read their own watch history" on public.watch_history
  for select to authenticated
  using ((select auth.uid()) = user_id and coalesce(((select auth.jwt())->>'is_anonymous'),'false') <> 'true');
create policy "registered users create their own watch history" on public.watch_history
  for insert to authenticated
  with check ((select auth.uid()) = user_id and coalesce(((select auth.jwt())->>'is_anonymous'),'false') <> 'true');
create policy "registered users update their own watch history" on public.watch_history
  for update to authenticated
  using ((select auth.uid()) = user_id and coalesce(((select auth.jwt())->>'is_anonymous'),'false') <> 'true')
  with check ((select auth.uid()) = user_id and coalesce(((select auth.jwt())->>'is_anonymous'),'false') <> 'true');
create policy "registered users delete their own watch history" on public.watch_history
  for delete to authenticated
  using ((select auth.uid()) = user_id and coalesce(((select auth.jwt())->>'is_anonymous'),'false') <> 'true');

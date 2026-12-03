# FREEFLIX row-level security policy matrix

**Status:** Design specification; policies have not been applied to a live database.

| Data group | anon | authenticated | Trusted backend |
|---|---|---|---|
| Published titles, seasons, episodes, approved artwork | Read published rows only | Read published rows only | Read/write |
| Offers and checks | Read only offers verified for requested territory; never expose private provider payloads | Same as anon | Read/write |
| Territories | Read enabled territories | Read enabled territories | Read/write |
| Sources and terms-review history | No access | No access | Read/write |
| Scan runs and scan events | No access | No access | Read/write |
| User watchlist | No access | Own rows only | Read/write |
| Watch history | No access | Own rows only | Read/write |

## Required policy rules

- Enable RLS on every table in the exposed public schema.
- Grant Data API privileges explicitly; grants control table reachability while RLS controls row visibility.
- Do not grant anon/authenticated INSERT, UPDATE or DELETE on catalogue, source, scan, offer or check tables.
- For user tables, use TO authenticated and (select auth.uid()) = user_id in SELECT/UPDATE/DELETE policies.
- UPDATE policies must include both USING and WITH CHECK ownership predicates.
- Keep provider terms, reviewer notes, internal scan diagnostics and raw provider responses out of public views.
- If a view is exposed, use Postgres 15+ WITH (security_invoker = true) or keep it in a private schema.
- Use service_role only in trusted workers/Edge Functions; never in Android.
- Never authorize admin access from user-editable user_metadata; use trusted server-side authorization or protected app_metadata claims with token-refresh awareness.

## Verification before launch

1. Apply migrations to a dedicated development project.
2. Test anon read access to published catalogue records.
3. Test anon writes are denied on every catalogue/source/scan table.
4. Test authenticated users can read/write only their own watchlist/history.
5. Test one user cannot read, update or delete another user's records.
6. Run Supabase security and performance advisors and resolve relevant findings.

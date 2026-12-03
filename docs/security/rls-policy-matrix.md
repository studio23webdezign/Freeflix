# FREEFLIX row-level security and access matrix

**Status:** Applied in Supabase PEND. Security and performance issue checks currently return no findings.

| Data group | anon | authenticated | Trusted backend |
|---|---|---|---|
| Enabled territories | Read | Read | Read/write |
| Published titles | Read published rows | Read published rows | Read/write |
| Seasons and episodes | Read for published series | Read for published series | Read/write |
| Artwork | Read approved artwork for published titles | Same | Read/write |
| Watchlist | No access | Own rows only; registered users | Full access |
| Watch history | No access | Own rows only; registered users | Full access |
| Sources and terms reviews | No access | No access | Private schema |
| Scan runs and events | No access | No access | Private schema |
| External IDs, offers and checks | No access | No access | Private schema |

## Implementation rules

- Public catalogue tables have RLS enabled and explicit SELECT grants only.
- Client INSERT/UPDATE/DELETE is not granted on catalogue tables.
- Watchlist/history grants are limited to authenticated users; policies require matching `auth.uid()` and reject anonymous Auth sessions.
- Watch-history UPDATE policies include both USING and WITH CHECK.
- The `private` schema is not exposed through the Data API and has no schema USAGE grant for client roles.
- `service_role` credentials stay in trusted backend runtime only.
- Views, if introduced later, must use `security_invoker = true` or remain private.
- Do not authorize privileged operations from user-editable `user_metadata`.

## Remaining hardening

The Supabase table inventory reports RLS disabled on seven tables in the unexposed `private` schema. These are intentionally inaccessible to client roles because schema USAGE is revoked and the schema is not exposed through the Data API. Before enabling RLS there, design explicit backend-only policies and test worker access rather than enabling it blindly.

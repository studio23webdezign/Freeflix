-- Queue worker RPCs use retry_wait and dead_letter; permit those states.
alter table private.scan_runs
  drop constraint if exists scan_runs_status_check;

alter table private.scan_runs
  add constraint scan_runs_status_check
  check (status = any (array[
    'queued'::text,
    'running'::text,
    'retry_wait'::text,
    'completed'::text,
    'completed_with_errors'::text,
    'failed'::text,
    'cancelled'::text,
    'dead_letter'::text
  ]));

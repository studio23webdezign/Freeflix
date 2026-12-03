import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

type TriggerType = "manual" | "scheduled";

function json(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store",
    },
  });
}

Deno.serve(async (request: Request) => {
  if (request.method !== "POST") {
    return json({ error: "method_not_allowed" }, 405);
  }

  // This endpoint deliberately uses a separate high-entropy backend secret.
  // The secret is never accepted from query parameters or request bodies.
  const expectedSecret = Deno.env.get("FREEFLIX_SCAN_SECRET");
  if (!expectedSecret || expectedSecret.length < 32) {
    return json({ error: "scan_endpoint_not_configured" }, 503);
  }

  const suppliedSecret = request.headers.get("x-freeflix-scan-secret") ?? "";
  if (suppliedSecret.length !== expectedSecret.length || suppliedSecret !== expectedSecret) {
    return json({ error: "unauthorized" }, 401);
  }

  const contentType = request.headers.get("content-type") ?? "";
  if (!contentType.toLowerCase().startsWith("application/json")) {
    return json({ error: "expected_json_body" }, 415);
  }

  let payload: unknown;
  try {
    payload = await request.json();
  } catch {
    return json({ error: "invalid_json" }, 400);
  }

  if (!payload || typeof payload !== "object" || Array.isArray(payload)) {
    return json({ error: "invalid_request" }, 400);
  }

  const body = payload as Record<string, unknown>;
  const triggerType = body.trigger_type;
  const idempotencyKey = body.idempotency_key;

  if (triggerType !== "manual" && triggerType !== "scheduled") {
    return json({ error: "invalid_trigger_type" }, 400);
  }
  if (
    typeof idempotencyKey !== "string" ||
    idempotencyKey.length < 8 ||
    idempotencyKey.length > 160 ||
    idempotencyKey.trim() !== idempotencyKey
  ) {
    return json({ error: "invalid_idempotency_key" }, 400);
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  if (!supabaseUrl || !serviceRoleKey) {
    return json({ error: "server_configuration_error" }, 500);
  }

  const admin = createClient(supabaseUrl, serviceRoleKey, {
    auth: { autoRefreshToken: false, persistSession: false },
  });

  const { data, error } = await admin.rpc("enqueue_eligible_source_scans", {
    p_trigger_type: triggerType as TriggerType,
    p_idempotency_key: idempotencyKey,
  });

  if (error) {
    // Keep SQL details, source metadata and credentials out of the response.
    return json({ error: "scan_enqueue_failed" }, 500);
  }

  const queued = data ?? [];
  return json({
    status: queued.length > 0 ? "queued" : "no_approved_sources_or_already_queued",
    queued_count: queued.length,
    runs: queued.map((run: {
      scan_run_id: string;
      source_id: string;
      source_slug: string;
      run_status: string;
    }) => ({
      scan_run_id: run.scan_run_id,
      source_id: run.source_id,
      source_slug: run.source_slug,
      status: run.run_status,
    })),
  }, 202);
});

import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "GET, OPTIONS",
  "Content-Type": "application/json; charset=utf-8",
};

function json(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Cache-Control": "no-store" },
  });
}

Deno.serve(async (request: Request) => {
  if (request.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (request.method !== "GET") return json({ error: "method_not_allowed" }, 405);
  if (!request.headers.get("apikey")) return json({ error: "missing_api_key" }, 401);

  const url = new URL(request.url);
  const titleId = url.searchParams.get("title_id") ?? "";
  const territory = (url.searchParams.get("territory") ?? "ZA").toUpperCase();

  if (!/^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(titleId)) {
    return json({ error: "invalid_title_id" }, 400);
  }
  if (!["ZA", "GB", "US"].includes(territory)) {
    return json({ error: "unsupported_territory" }, 400);
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  if (!supabaseUrl || !serviceRoleKey) return json({ error: "server_configuration_error" }, 500);

  const admin = createClient(supabaseUrl, serviceRoleKey, {
    auth: { autoRefreshToken: false, persistSession: false },
  });
  const { data, error } = await admin.rpc("get_verified_title_offers", {
    p_title_id: titleId,
    p_territory: territory,
  });
  if (error) return json({ error: "offer_lookup_failed" }, 500);

  return json({
    title_id: titleId,
    territory,
    offers: data ?? [],
    checked_at: new Date().toISOString(),
  });
});

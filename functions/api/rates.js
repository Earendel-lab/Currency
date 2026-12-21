const OXR_URL = "https://openexchangerates.org/api/latest.json";
const NEXT_UPDATE_SECONDS = 3600 + 30;
const RETRY_SECONDS = 120;
const KV_KEY = "latest";

const HEADERS = {
  "Content-Type": "application/json; charset=utf-8",
  "Cache-Control": "public, max-age=30",
  "Access-Control-Allow-Origin": "*"
};

function respond(body, status, source) {
  return new Response(body, { status, headers: { ...HEADERS, "X-Rates-Source": source } });
}

export async function onRequestGet({ env, waitUntil }) {
  const now = Math.floor(Date.now() / 1000);
  const stored = await env.RATES_KV.get(KV_KEY, "json");

  const dataIsCurrent = stored && now < stored.data.timestamp + NEXT_UPDATE_SECONDS;
  const checkedRecently = stored && now - stored.checkedAt < RETRY_SECONDS;

  if (dataIsCurrent || checkedRecently) {
    return respond(JSON.stringify(stored.data), 200, "kv");
  }

  try {
    const upstream = await fetch(`${OXR_URL}?app_id=${encodeURIComponent(String(env.OXR_APP_ID).trim())}`, {
      headers: { Accept: "application/json" }
    });
    if (!upstream.ok) throw new Error(`upstream ${upstream.status}`);
    const data = await upstream.json();
    if (!data || !data.rates || !data.timestamp) throw new Error("bad payload");

    const record = JSON.stringify({ data, checkedAt: now });
    waitUntil(env.RATES_KV.put(KV_KEY, record));
    return respond(JSON.stringify(data), 200, "upstream");
  } catch (error) {
    if (stored) {
      waitUntil(
        env.RATES_KV.put(KV_KEY, JSON.stringify({ data: stored.data, checkedAt: now }))
      );
      return respond(JSON.stringify(stored.data), 200, "stale");
    }
    return respond(JSON.stringify({ error: "unavailable" }), 503, "none");
  }
}

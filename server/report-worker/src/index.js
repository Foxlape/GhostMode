// Receives reports that people send from the app with "Send report" and keeps them for 90 days.
// Nothing is sent without that tap. The worker stores no IP addresses: the client IP is used only
// as the rate-limit key and is not saved.

// The app caps the text at 480 000 characters; JSON escaping and non-Latin text make it bigger in bytes.
const MAX_BYTES = 1536 * 1024;
const MAX_TEXT_CHARS = 512 * 1024;
const MAX_COMMENT_CHARS = 2000;
const TTL_SECONDS = 90 * 24 * 60 * 60;
const ID_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
const ID_LENGTH = 6;

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (url.pathname !== "/v1/report") return json({ error: "not_found" }, 404);
    if (request.method !== "POST") return json({ error: "method_not_allowed" }, 405);

    if (env.LIMITER) {
      const key = request.headers.get("CF-Connecting-IP") ?? "unknown";
      const { success } = await env.LIMITER.limit({ key });
      if (!success) return json({ error: "rate_limited" }, 429);
    }

    const declared = Number(request.headers.get("Content-Length") ?? 0);
    if (declared > MAX_BYTES) return json({ error: "too_large" }, 413);
    const raw = await request.arrayBuffer();
    if (raw.byteLength > MAX_BYTES) return json({ error: "too_large" }, 413);

    let body;
    try {
      body = JSON.parse(new TextDecoder().decode(raw));
    } catch {
      return json({ error: "bad_json" }, 400);
    }

    const report = cleanReport(body);
    if (!report) return json({ error: "bad_report" }, 400);

    const id = makeId();
    report.id = id;
    report.received = new Date().toISOString();
    await env.REPORTS.put(`${report.received}_${id}`, JSON.stringify(report), {
      expirationTtl: TTL_SECONDS,
      metadata: {
        v: report.version,
        device: report.device.slice(0, 60),
        sdk: report.sdk,
        preset: report.preset.slice(0, 60),
        comment: report.comment.slice(0, 200),
      },
    });
    return json({ id }, 201);
  },
};

/** Keeps only the fields the app sends, so the store never holds anything else. */
export function cleanReport(body) {
  if (!body || typeof body !== "object" || body.app !== "ghostmode") return null;
  const text = str(body.text, MAX_TEXT_CHARS);
  if (!text) return null;
  return {
    app: "ghostmode",
    version: str(body.version, 32),
    versionCode: Number.isInteger(body.versionCode) ? body.versionCode : 0,
    device: str(body.device, 120),
    sdk: Number.isInteger(body.sdk) ? body.sdk : 0,
    preset: str(body.preset, 120),
    comment: str(body.comment, MAX_COMMENT_CHARS),
    text,
  };
}

function str(value, max) {
  return typeof value === "string" ? value.slice(0, max) : "";
}

/** GM-XXXXXX without look-alike characters, so people can type it into an issue. */
export function makeId() {
  const bytes = crypto.getRandomValues(new Uint8Array(ID_LENGTH));
  let id = "GM-";
  for (const byte of bytes) id += ID_ALPHABET[byte % ID_ALPHABET.length];
  return id;
}

function json(value, status) {
  return new Response(JSON.stringify(value), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}

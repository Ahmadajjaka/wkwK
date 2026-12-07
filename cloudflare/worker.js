
const FIREBASE_PROJECT_ID = "gen-lang-client-0674523557";

const NUMES_API_URL =
  "https://api.numes.ai/api/v1/chat/completions";

const MODEL = "deepseek/deepseek-v4.1-flash:free";

const FIREBASE_JWKS_URL =
  "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";

const CORS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type, Authorization",
};

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      ...CORS,
      "Content-Type": "application/json; charset=utf-8",
    },
  });
}

function decodeBase64Url(value) {
  const normalized = value.replace(/-/g, "+").replace(/_/g, "/");
  const binary = atob(
    normalized + "=".repeat((4 - normalized.length % 4) % 4)
  );

  return Uint8Array.from(binary, c => c.charCodeAt(0));
}

function decodeJwtPart(value) {
  return JSON.parse(
    new TextDecoder().decode(decodeBase64Url(value))
  );
}

async function verifyFirebaseToken(token) {
  const parts = token.split(".");
  if (parts.length !== 3) throw new Error("Invalid token");

  const header = decodeJwtPart(parts[0]);
  const payload = decodeJwtPart(parts[1]);
  const now = Math.floor(Date.now() / 1000);

  if (
    header.alg !== "RS256" ||
    !header.kid ||
    payload.aud !== FIREBASE_PROJECT_ID ||
    payload.iss !==
      `https://securetoken.google.com/${FIREBASE_PROJECT_ID}` ||
    !payload.sub ||
    payload.sub.length === 0 ||
    !payload.exp ||
    payload.exp <= now ||
    !payload.iat ||
    payload.iat > now + 60
  ) {
    throw new Error("Invalid Firebase claims");
  }

  const response = await fetch(FIREBASE_JWKS_URL);
  if (!response.ok) throw new Error("Firebase keys unavailable");

  const jwks = await response.json();
  const jwk = jwks.keys.find(key => key.kid === header.kid);

  if (!jwk) throw new Error("Signing key not found");

  const publicKey = await crypto.subtle.importKey(
    "jwk",
    jwk,
    {
      name: "RSASSA-PKCS1-v1_5",
      hash: "SHA-256",
    },
    false,
    ["verify"]
  );

  const valid = await crypto.subtle.verify(
    "RSASSA-PKCS1-v1_5",
    publicKey,
    decodeBase64Url(parts[2]),
    new TextEncoder().encode(`${parts[0]}.${parts[1]}`)
  );

  if (!valid) throw new Error("Invalid token signature");

  return payload;
}

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return new Response(null, {
        status: 204,
        headers: CORS,
      });
    }

    if (request.method !== "POST") {
      return json({ error: "Method not allowed" }, 405);
    }

    try {
      if (!env.NUMES_API_KEY) {
        return json({ error: "Numes API key is not configured" }, 503);
      }

      const authorization =
        request.headers.get("Authorization") || "";

      const match = authorization.match(/^Bearer\s+(.+)$/i);

      if (!match) {
        return json({ error: "Authentication required" }, 401);
      }

      await verifyFirebaseToken(match[1]);

      const body = await request.json();

      const question =
        typeof body.question === "string"
          ? body.question.trim()
          : "";

      if (!question || question.length > 12000) {
        return json({ error: "Invalid question" }, 400);
      }

      const history = Array.isArray(body.history)
        ? body.history
            .slice(-12)
            .filter(item =>
              item &&
              ["user", "assistant"].includes(item.role) &&
              typeof item.content === "string"
            )
            .map(item => ({
              role: item.role,
              content: item.content.slice(0, 5000),
            }))
        : [];

      const messages = [
        {
          role: "system",
          content:
            "أنت سكينة، مساعد ذكاء اصطناعي عربي. أجب بدقة ووضوح وبأسلوب ودود. استخدم لغة المستخدم.",
        },
        ...history,
        {
          role: "user",
          content: question,
        },
      ];

      const aiResponse = await fetch(NUMES_API_URL, {
        method: "POST",
        headers: {
          "Authorization": `Bearer ${env.NUMES_API_KEY}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          model: MODEL,
          messages,
          stream: true,
          max_tokens: 2048,
          temperature: 0.7,
        }),
      });

      if (!aiResponse.ok) {
        const errorText = await aiResponse.text();

        return json({
          error: "Numes API request failed",
          status: aiResponse.status,
          details: errorText.slice(0, 1500),
        }, aiResponse.status);
      }

      const headers = new Headers(CORS);
      headers.set(
        "Content-Type",
        "text/event-stream; charset=utf-8"
      );
      headers.set("Cache-Control", "no-cache, no-transform");

      return new Response(aiResponse.body, {
        status: 200,
        headers,
      });

    } catch (error) {
      return json({
        error: "Request failed",
        message: error.message || "Unknown error",
      }, 401);
    }
  },
};

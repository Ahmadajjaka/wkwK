
const CONFIG = {
  FIREBASE_PROJECT_ID: "gen-lang-client-0674523557",

  NUMES_API_URL:
    "https://api.numes.ai/api/v1/chat/completions",

  MODEL: "deepseek/deepseek-v4.1-flash:free",

  FIREBASE_JWKS_URL:
    "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com",
};

const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type, Authorization",
  "Access-Control-Max-Age": "86400",
};

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      ...CORS_HEADERS,
      "Content-Type": "application/json; charset=utf-8",
    },
  });
}

function decodeBase64Url(value) {
  const normalized = value.replace(/-/g, "+").replace(/_/g, "/");
  const padded = normalized + "=".repeat(
    (4 - normalized.length % 4) % 4
  );

  const binary = atob(padded);

  return Uint8Array.from(
    binary,
    character => character.charCodeAt(0)
  );
}

function decodeJwtPart(value) {
  return JSON.parse(
    new TextDecoder().decode(decodeBase64Url(value))
  );
}

async function verifyFirebaseToken(token) {
  const parts = token.split(".");

  if (parts.length !== 3) {
    throw new Error("Invalid Firebase token");
  }

  const header = decodeJwtPart(parts[0]);
  const payload = decodeJwtPart(parts[1]);

  const now = Math.floor(Date.now() / 1000);

  if (
    header.alg !== "RS256" ||
    !header.kid ||
    payload.aud !== CONFIG.FIREBASE_PROJECT_ID ||
    payload.iss !==
      `https://securetoken.google.com/${CONFIG.FIREBASE_PROJECT_ID}` ||
    typeof payload.sub !== "string" ||
    payload.sub.length === 0 ||
    payload.sub.length > 128 ||
    typeof payload.exp !== "number" ||
    payload.exp <= now ||
    typeof payload.iat !== "number" ||
    payload.iat > now + 60
  ) {
    throw new Error("Invalid Firebase token claims");
  }

  const keysResponse = await fetch(
    CONFIG.FIREBASE_JWKS_URL,
    {
      cf: {
        cacheTtl: 3600,
        cacheEverything: true,
      },
    }
  );

  if (!keysResponse.ok) {
    throw new Error("Firebase verification service unavailable");
  }

  const jwks = await keysResponse.json();

  const jwk = jwks.keys.find(
    key => key.kid === header.kid
  );

  if (!jwk) {
    throw new Error("Firebase signing key not found");
  }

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

  const signature = decodeBase64Url(parts[2]);

  const signedData = new TextEncoder().encode(
    `${parts[0]}.${parts[1]}`
  );

  const valid = await crypto.subtle.verify(
    "RSASSA-PKCS1-v1_5",
    publicKey,
    signature,
    signedData
  );

  if (!valid) {
    throw new Error("Firebase token signature invalid");
  }

  return payload;
}

function getHistory(history) {
  if (!Array.isArray(history)) {
    return [];
  }

  return history
    .slice(-12)
    .filter(item =>
      item &&
      ["user", "assistant"].includes(item.role) &&
      typeof item.content === "string"
    )
    .map(item => ({
      role: item.role,
      content: item.content.slice(0, 5000),
    }));
}

export default {
  async fetch(request, env) {

    const url = new URL(request.url);

    // CORS preflight
    if (request.method === "OPTIONS") {
      return new Response(null, {
        status: 204,
        headers: CORS_HEADERS,
      });
    }

    // Only accept the /chat endpoint
    if (url.pathname !== "/chat") {
      return json({
        error: "Not found",
        message: "Use the /chat endpoint",
      }, 404);
    }

    if (request.method !== "POST") {
      return json({
        error: "Method not allowed",
      }, 405);
    }

    // Check Numes API key
    if (!env.NUMES_API_KEY) {
      return json({
        error: "Server configuration error",
        message: "NUMES_API_KEY is missing",
      }, 503);
    }

    // Verify Firebase authentication
    const authorization =
      request.headers.get("Authorization") || "";

    const match = authorization.match(/^Bearer\s+(.+)$/i);

    if (!match) {
      return json({
        error: "Authentication required",
      }, 401);
    }

    try {
      await verifyFirebaseToken(match[1]);
    } catch (error) {
      return json({
        error: "Authentication failed",
        message: error.message,
      }, 401);
    }

    // Read request body
    let body;

    try {
      const contentLength = Number(
        request.headers.get("Content-Length") || 0
      );

      if (contentLength > 100000) {
        return json({
          error: "Request too large",
        }, 413);
      }

      body = await request.json();
    } catch {
      return json({
        error: "Invalid JSON request",
      }, 400);
    }

    const question =
      typeof body.question === "string"
        ? body.question.trim()
        : "";

    if (!question) {
      return json({
        error: "Question is required",
      }, 400);
    }

    if (question.length > 12000) {
      return json({
        error: "Question is too long",
      }, 400);
    }

    // Build conversation messages
    const messages = [
      {
        role: "system",
        content:
          "أنت سكينة، مساعد ذكاء اصطناعي عربي ذكي. " +
          "أجب باللغة التي يستخدمها المستخدم. " +
          "كن دقيقاً وواضحاً وودوداً، ولا تخترع معلومات.",
      },

      ...getHistory(body.history),

      {
        role: "user",
        content: question,
      },
    ];

    // Send request to Numes AI
    let aiResponse;

    try {
      aiResponse = await fetch(CONFIG.NUMES_API_URL, {
        method: "POST",

        headers: {
          "Authorization": `Bearer ${env.NUMES_API_KEY}`,
          "Content-Type": "application/json",
        },

        body: JSON.stringify({
          model: CONFIG.MODEL,
          messages: messages,
          stream: true,
          max_tokens: 2048,
          temperature: 0.7,
        }),
      });

    } catch {
      return json({
        error: "Numes connection failed",
      }, 502);
    }

    // Handle Numes errors
    if (!aiResponse.ok) {
      const errorText = await aiResponse.text();

      return json({
        error: "Numes AI request failed",
        status: aiResponse.status,
        details: errorText.slice(0, 1500),
      }, aiResponse.status);
    }

    // Return streaming response to Android
    const responseHeaders = new Headers(
      CORS_HEADERS
    );

    responseHeaders.set(
      "Content-Type",
      "text/event-stream; charset=utf-8"
    );

    responseHeaders.set(
      "Cache-Control",
      "no-cache, no-transform"
    );

    responseHeaders.set(
      "X-Accel-Buffering",
      "no"
    );

    return new Response(aiResponse.body, {
      status: 200,
      headers: responseHeaders,
    });
  },
};

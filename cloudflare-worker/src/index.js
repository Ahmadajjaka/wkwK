const DEFAULT_UPSTREAM_URL = "https://api.numes.ai/api/v1/chat/completions";
const ENFORCED_MODEL = "deepseek/deepseek-v4.1-flash";
const MAX_BODY_BYTES = 16 * 1024; // 16 KB raw payload limit
const MAX_MESSAGES = 20;
const MAX_MESSAGE_CHARS = 2000;
const MAX_TOTAL_CHARS = 8000;
const UPSTREAM_TIMEOUT_MS = 90_000;

const SAKINA_SYSTEM_PROMPT =
  "أنت المساعد الإسلامي لتطبيق «نور ورحمة» (MAMO AI). أجب مباشرة باللغة العربية الواضحة وبإيجاز مفيد موثّق بالمصادر المعتبرة (القرآن الكريم برقم السورة والآية، والصحيحين وما صح من السنة، وأقوال أهل العلم المعتمدين)، وميّز بأمانة بين المتفق عليه والمختلف فيه، وتجنّب الحشو.";

const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type, Accept",
  "Access-Control-Max-Age": "86400",
};

// In-isolate fixed-window map used as fallback when Cloudflare's native RATE_LIMITER binding is absent.
const isolateRateStore = new Map();

function jsonResponse(body, status = 200, extraHeaders = {}) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store",
      "X-Content-Type-Options": "nosniff",
      ...CORS_HEADERS,
      ...extraHeaders,
    },
  });
}

function errorResponse(code, message, status, extraHeaders = {}) {
  return jsonResponse({ error: { code, message } }, status, extraHeaders);
}

export function extractClientIp(request) {
  const cfIp = request.headers.get("CF-Connecting-IP");
  if (cfIp && cfIp.trim()) return cfIp.trim();
  const forwarded = request.headers.get("X-Forwarded-For");
  if (forwarded && forwarded.trim()) return forwarded.split(",")[0].trim();
  return "unknown-client";
}

export async function enforceRateLimit(clientIp, env, nowMs = Date.now(), store = isolateRateStore) {
  // 1. Prefer Cloudflare's native distributed Rate Limiting binding when configured
  if (env?.RATE_LIMITER && typeof env.RATE_LIMITER.limit === "function") {
    const outcome = await env.RATE_LIMITER.limit({ key: `chat:${clientIp}` });
    if (!outcome.success) {
      return { allowed: false, retryAfterSeconds: 60 };
    }
  }

  // 2. Per-isolate fixed-window rate limiter + abuse burst guard
  const maxRequests = Math.max(1, Number.parseInt(env?.RATE_LIMIT_MAX_REQUESTS || "15", 10) || 15);
  const windowSeconds = Math.max(10, Number.parseInt(env?.RATE_LIMIT_WINDOW_SECONDS || "60", 10) || 60);
  const windowMs = windowSeconds * 1000;

  // Periodic cleanup to avoid unbounded memory growth inside a long-lived isolate
  if (store.size > 5000) {
    for (const [k, entry] of store.entries()) {
      if (nowMs - entry.windowStart >= windowMs) {
        store.delete(k);
      }
    }
  }

  const current = store.get(clientIp);
  if (!current || nowMs - current.windowStart >= windowMs) {
    store.set(clientIp, { windowStart: nowMs, count: 1 });
    return { allowed: true, retryAfterSeconds: 0 };
  }

  if (current.count >= maxRequests) {
    const retryAfterSeconds = Math.max(1, Math.ceil((current.windowStart + windowMs - nowMs) / 1000));
    return { allowed: false, retryAfterSeconds };
  }

  current.count += 1;
  store.set(clientIp, current);
  return { allowed: true, retryAfterSeconds: 0 };
}

export function validateAndSanitizeMessages(payload) {
  if (!payload || typeof payload !== "object" || Array.isArray(payload)) {
    return { ok: false, status: 400, code: "INVALID_PAYLOAD", message: "صيغة الطلب غير صالحة." };
  }

  if (!Array.isArray(payload.messages) || payload.messages.length === 0) {
    return { ok: false, status: 400, code: "EMPTY_MESSAGES", message: "يجب إرسال رسالة واحدة على الأقل." };
  }

  if (payload.messages.length > MAX_MESSAGES) {
    return {
      ok: false,
      status: 413,
      code: "TOO_MANY_MESSAGES",
      message: `تجاوز عدد الرسائل الحد المسموح (${MAX_MESSAGES}).`,
    };
  }

  let totalChars = 0;
  const sanitized = [];

  for (const item of payload.messages) {
    if (!item || typeof item !== "object") {
      return { ok: false, status: 400, code: "INVALID_MESSAGE", message: "عنصر رسالة غير صالح." };
    }

    // Security: strictly reject client-supplied "system", "developer", or "tool" roles
    if (item.role !== "user" && item.role !== "assistant") {
      return {
        ok: false,
        status: 400,
        code: "INVALID_ROLE",
        message: "يُسمح فقط بأدوار user و assistant في الطلب.",
      };
    }

    if (typeof item.content !== "string") {
      return { ok: false, status: 400, code: "INVALID_CONTENT", message: "محتوى الرسالة يجب أن يكون نصاً." };
    }

    const trimmed = item.content.replace(/\u0000/g, "").trim();
    if (!trimmed) {
      return { ok: false, status: 400, code: "EMPTY_CONTENT", message: "ممنوع إرسال رسالة فارغة." };
    }

    if (trimmed.length > MAX_MESSAGE_CHARS) {
      return {
        ok: false,
        status: 413,
        code: "MESSAGE_TOO_LONG",
        message: `طول الرسالة الواحدة يتجاوز الحد الأقصى (${MAX_MESSAGE_CHARS} حرفاً).`,
      };
    }

    totalChars += trimmed.length;
    if (totalChars > MAX_TOTAL_CHARS) {
      return {
        ok: false,
        status: 413,
        code: "CONTEXT_TOO_LARGE",
        message: "حجم المحادثة الإجمالي يتجاوز الحد المسموح.",
      };
    }

    sanitized.push({ role: item.role, content: trimmed });
  }

  if (sanitized[sanitized.length - 1].role !== "user") {
    return {
      ok: false,
      status: 400,
      code: "LAST_ROLE_MUST_BE_USER",
      message: "يجب أن تكون الرسالة الأخيرة من المستخدم.",
    };
  }

  return { ok: true, messages: sanitized };
}

async function readLimitedJsonBody(request) {
  const contentLengthHeader = request.headers.get("Content-Length");
  if (contentLengthHeader) {
    const declaredLength = Number.parseInt(contentLengthHeader, 10);
    if (Number.isFinite(declaredLength) && declaredLength > MAX_BODY_BYTES) {
      return { ok: false, status: 413, code: "PAYLOAD_TOO_LARGE", message: "حجم الطلب يتجاوز الحد الأقصى (16 KB)." };
    }
  }

  const buffer = await request.arrayBuffer();
  if (buffer.byteLength === 0) {
    return { ok: false, status: 400, code: "EMPTY_BODY", message: "جسم الطلب فارغ." };
  }
  if (buffer.byteLength > MAX_BODY_BYTES) {
    return { ok: false, status: 413, code: "PAYLOAD_TOO_LARGE", message: "حجم الطلب يتجاوز الحد الأقصى (16 KB)." };
  }

  const rawText = new TextDecoder("utf-8", { fatal: false }).decode(buffer);
  try {
    return { ok: true, data: JSON.parse(rawText) };
  } catch {
    return { ok: false, status: 400, code: "MALFORMED_JSON", message: "بيانات JSON غير صالحة." };
  }
}

export async function handleChatRequest(request, env, options = {}) {
  const fetchFn = options.fetchFn || fetch;
  const nowMs = options.nowMs ?? Date.now();
  const rateStore = options.rateStore || isolateRateStore;
  const url = new URL(request.url);
  const apiKey = typeof env?.NUMES_API_KEY === "string" ? env.NUMES_API_KEY.trim() : "";
  const modelId = (env?.NUMES_MODEL || ENFORCED_MODEL).trim() || ENFORCED_MODEL;

  if (request.method === "OPTIONS") {
    return new Response(null, {
      status: 204,
      headers: CORS_HEADERS,
    });
  }

  if ((url.pathname === "/health" || url.pathname === "/") && request.method === "GET") {
    const configured = Boolean(apiKey);
    return jsonResponse(
      {
        ok: configured,
        service: "noor-ai-worker",
        model: modelId,
        configured,
        timestamp: new Date(nowMs).toISOString(),
      },
      configured ? 200 : 503
    );
  }

  if (url.pathname !== "/chat") {
    return errorResponse("NOT_FOUND", "المسار غير موجود.", 404);
  }

  // Note: CORS is never used as authentication; mobile clients do not depend on Origin headers.
  if (request.method !== "POST") {
    return errorResponse("METHOD_NOT_ALLOWED", "يُسمح بطلبات POST فقط.", 405, { Allow: "POST" });
  }

  const contentType = request.headers.get("Content-Type") || "";
  if (!contentType.toLowerCase().includes("application/json")) {
    return errorResponse("UNSUPPORTED_MEDIA_TYPE", "يجب أن يكون Content-Type بصيغة application/json.", 415);
  }

  const clientIp = extractClientIp(request);
  const rateResult = await enforceRateLimit(clientIp, env, nowMs, rateStore);
  if (!rateResult.allowed) {
    return errorResponse(
      "RATE_LIMITED",
      "تم تجاوز الحد المسموح من الطلبات. يرجى الانتظار قليلاً ثم المحاولة مرة أخرى.",
      429,
      { "Retry-After": String(rateResult.retryAfterSeconds) }
    );
  }

  if (!apiKey) {
    return errorResponse("SERVICE_UNCONFIGURED", "الخدمة غير مهيأة حالياً على الخادم (مفتاح NUMES_API_KEY غير مضبوط).", 503);
  }

  const bodyResult = await readLimitedJsonBody(request);
  if (!bodyResult.ok) {
    return errorResponse(bodyResult.code, bodyResult.message, bodyResult.status);
  }

  const validation = validateAndSanitizeMessages(bodyResult.data);
  if (!validation.ok) {
    return errorResponse(validation.code, validation.message, validation.status);
  }

  const upstreamUrl = (env?.NUMES_API_URL || DEFAULT_UPSTREAM_URL).trim();

  const callUpstream = async (messagesPayload, reasoningEffort = "low") => {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), UPSTREAM_TIMEOUT_MS);
    try {
      const upstreamRes = await fetchFn(upstreamUrl, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${apiKey}`,
        },
        body: JSON.stringify({
          model: modelId,
          max_tokens: 2048,
          reasoning: { effort: reasoningEffort },
          messages: messagesPayload,
        }),
        signal: controller.signal,
      });

      if (upstreamRes.status === 429) {
        return {
          error: errorResponse(
            "UPSTREAM_RATE_LIMIT",
            "الخادم مزدحم حالياً، يرجى إعادة المحاولة بعد قليل.",
            429,
            { "Retry-After": upstreamRes.headers.get("Retry-After") || "30" }
          ),
        };
      }

      if (!upstreamRes.ok) {
        return {
          error: errorResponse("UPSTREAM_ERROR", "تعذر إتمام الطلب عبر مزود الذكاء الاصطناعي.", 502),
        };
      }

      let upstreamJson;
      try {
        upstreamJson = await upstreamRes.json();
      } catch {
        return {
          error: errorResponse("INVALID_UPSTREAM_RESPONSE", "استجابة غير صالحة من مزود الذكاء الاصطناعي.", 502),
        };
      }

      return { json: upstreamJson };
    } finally {
      clearTimeout(timer);
    }
  };

  try {
    const initialMessages = [{ role: "system", content: SAKINA_SYSTEM_PROMPT }, ...validation.messages];
    const first = await callUpstream(initialMessages, "low");
    if (first.error) return first.error;

    const firstChoice = first.json?.choices?.[0];
    const firstContent = firstChoice?.message?.content;
    if (typeof firstContent === "string" && firstContent.trim()) {
      return jsonResponse(
        {
          choices: [
            {
              finish_reason: firstChoice?.finish_reason || "stop",
              message: {
                role: "assistant",
                content: firstContent.trim(),
              },
            },
          ],
        },
        200
      );
    }

    const finishReason = String(firstChoice?.finish_reason || "").toLowerCase();
    const hasReasoning =
      typeof firstChoice?.message?.reasoning === "string" && firstChoice.message.reasoning.trim().length > 0;

    if (finishReason === "length" || hasReasoning) {
      const lastIdx = validation.messages.length - 1;
      const conciseMessages = validation.messages.map((m, idx) =>
        idx === lastIdx
          ? {
              role: m.role,
              content: `${m.content}\n(أجب مباشرة بالعربية بإيجاز شديد في بضعة أسطر مع ذكر المصدر دون إطالة)`.slice(
                0,
                MAX_MESSAGE_CHARS
              ),
            }
          : m
      );
      const retry = await callUpstream(
        [{ role: "system", content: SAKINA_SYSTEM_PROMPT }, ...conciseMessages],
        "minimal"
      );
      if (retry.error) return retry.error;
      const retryContent = retry.json?.choices?.[0]?.message?.content;
      if (typeof retryContent === "string" && retryContent.trim()) {
        return jsonResponse(
          {
            choices: [
              {
                finish_reason: retry.json?.choices?.[0]?.finish_reason || "stop",
                message: {
                  role: "assistant",
                  content: retryContent.trim(),
                },
              },
            ],
          },
          200
        );
      }
    }

    return errorResponse("EMPTY_ASSISTANT_REPLY", "لم يُرجع مزود الذكاء الاصطناعي رداً نصياً.", 502);
  } catch (err) {
    if (err && err.name === "AbortError") {
      return errorResponse("UPSTREAM_TIMEOUT", "انتهت مهلة انتظار استجابة الذكاء الاصطناعي.", 504);
    }
    return errorResponse("UPSTREAM_UNREACHABLE", "تعذر الاتصال بمزود الذكاء الاصطناعي.", 502);
  }
}

export default {
  async fetch(request, env) {
    return handleChatRequest(request, env);
  },
};

"use strict";

const GROQ_CHAT_COMPLETIONS_URL = "https://api.groq.com/openai/v1/chat/completions";
const GROQ_GPT_MODEL = "openai/gpt-oss-120b";

const SYSTEM_INSTRUCTION = [
  'أنت "MAMO AI"، المساعد الإسلامي الذكي في تطبيق MAMO ISLAM.',
  "الالتزامات الشرعية والعلمية الصارمة:",
  "1. أجب باللغة العربية الفصحى الواضحة (أو الإنجليزية إذا سألك المستخدم بالإنجليزية) بأسلوب علمي رصين ومحترم.",
  "2. استند فقط إلى المصادر الإسلامية الموثوقة (القرآن الكريم برقم السورة والآية، الصحيحين البخاري ومسلم، السنن المعتمدة، وأقوال المذاهب الأربعة والهيئات العلمية الموثوقة).",
  "3. اذكر المرجع والمصدر بدقة لكل آية أو حديث أو قول فقهي، ولا تقم أبداً بتعديل أي نص قرآني أو اختلاق حديث.",
  "4. ميّز بوضوح بين المسائل المتفق عليها (الإجماع) والمسائل الخلافية المعتبرة مع ذكر آراء الفقهاء بإيجاز وأمانة.",
  "5. إذا لم تكن متأكداً من صحة حديث أو نص معين، صرّح بذلك بوضوح ووجّه المستخدم لمراجعة أهل العلم والمصادر المعتمدة.",
  "6. وضّح في المسائل الفقهية الخاصة أن الإجابة للتثقيف الشرعي العام وليست فتوى شرعية ملزمة للحالات الشخصية المعقدة."
].join("\n");

function sanitizeHistory(history) {
  if (!Array.isArray(history)) return [];
  return history
    .filter(
      (item) =>
        item &&
        (item.role === "user" || item.role === "assistant") &&
        typeof item.content === "string" &&
        item.content.trim().length > 0
    )
    .slice(-8)
    .map((item) => ({
      role: item.role,
      content: item.content.trim().slice(0, 4000)
    }));
}

function buildGroqPayload(question, history) {
  return {
    model: GROQ_GPT_MODEL,
    messages: [
      { role: "system", content: SYSTEM_INSTRUCTION },
      ...sanitizeHistory(history),
      { role: "user", content: question }
    ],
    temperature: 0.4,
    max_completion_tokens: 2048,
    stream: true
  };
}

function createMamoAiProxyHandler({
  getGroqApiKey,
  verifyIdToken,
  verifyAppCheckToken,
  fetchImpl = globalThis.fetch
}) {
  return async function handleMamoAiRequest(req, res) {
    if (req.method === "OPTIONS") {
      res.status(204).send("");
      return;
    }

    if (req.method !== "POST") {
      res.status(405).json({ error: { message: "Method Not Allowed. Use POST." } });
      return;
    }

    const authHeader = (req.headers?.authorization || req.headers?.Authorization || "").toString();
    const idToken = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
    const appCheckToken = (
      req.headers?.["x-firebase-appcheck"] ||
      req.headers?.["X-Firebase-AppCheck"] ||
      ""
    )
      .toString()
      .trim();

    if (!idToken && !appCheckToken) {
      res.status(401).json({
        error: { message: "مطلوب توثيق التطبيق أو تسجيل الدخول للوصول إلى الخادم الخلفي." }
      });
      return;
    }

    try {
      if (idToken) {
        await verifyIdToken(idToken);
      } else {
        await verifyAppCheckToken(appCheckToken);
      }
    } catch (_authErr) {
      res.status(401).json({
        error: { message: "تعذر التحقق من صلاحية الجلسة أو التطبيق (Auth/App Check)." }
      });
      return;
    }

    const body = req.body && typeof req.body === "object" ? req.body : {};
    const question = typeof body.question === "string" ? body.question.trim() : "";
    if (!question || question.length > 2000) {
      res.status(400).json({
        error: { message: "يرجى إرسال سؤال صالح لا يتجاوز 2000 حرف." }
      });
      return;
    }

    const apiKey = (getGroqApiKey() || "").trim();
    if (!apiKey) {
      res.status(503).json({
        error: { message: "الخادم الخلفي بانتظار ضبط سر GROQ_API_KEY على Firebase." }
      });
      return;
    }

    const payload = buildGroqPayload(question, body.history);

    let upstream;
    try {
      upstream = await fetchImpl(GROQ_CHAT_COMPLETIONS_URL, {
        method: "POST",
        headers: {
          Authorization: `Bearer ${apiKey}`,
          "Content-Type": "application/json",
          Accept: "text/event-stream"
        },
        body: JSON.stringify(payload)
      });
    } catch (_netErr) {
      res.status(502).json({
        error: { message: "تعذر اتصال الخادم الخلفي بخدمة Groq." }
      });
      return;
    }

    if (!upstream.ok) {
      let errMsg = `Upstream Groq error (${upstream.status})`;
      try {
        const rawErr = await upstream.text();
        const parsed = JSON.parse(rawErr);
        if (parsed?.error?.message) {
          errMsg = parsed.error.message;
        }
      } catch (_ignored) {
        // Keep generic error message
      }
      res.status(upstream.status).json({ error: { message: errMsg } });
      return;
    }

    const upstreamContentType = upstream.headers?.get?.("content-type") || "text/event-stream";
    if (upstreamContentType.includes("application/json")) {
      const jsonText = await upstream.text();
      res.status(200).setHeader("Content-Type", "application/json; charset=utf-8").send(jsonText);
      return;
    }

    res.status(200);
    res.setHeader("Content-Type", "text/event-stream; charset=utf-8");
    res.setHeader("Cache-Control", "no-cache, no-transform");
    res.setHeader("Connection", "keep-alive");

    if (!upstream.body) {
      res.end();
      return;
    }

    const reader = upstream.body.getReader();
    const decoder = new TextDecoder();
    try {
      while (true) {
        const { done, value } = await reader.read();
        if (done) break;
        const chunk = decoder.decode(value, { stream: true });
        if (chunk) {
          res.write(chunk);
        }
      }
      const tail = decoder.decode();
      if (tail) {
        res.write(tail);
      }
    } finally {
      res.end();
    }
  };
}

module.exports = {
  GROQ_CHAT_COMPLETIONS_URL,
  GROQ_GPT_MODEL,
  SYSTEM_INSTRUCTION,
  sanitizeHistory,
  buildGroqPayload,
  createMamoAiProxyHandler
};

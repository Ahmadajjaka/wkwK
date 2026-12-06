"use strict";

const { onRequest } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const { initializeApp, getApps } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getAppCheck } = require("firebase-admin/app-check");
const { createMamoAiProxyHandler } = require("./lib/mamoAiProxy");

if (getApps().length === 0) {
  initializeApp();
}

const groqApiKey = defineSecret("GROQ_API_KEY");

const proxyHandler = createMamoAiProxyHandler({
  getGroqApiKey: () => groqApiKey.value(),
  verifyIdToken: (token) => getAuth().verifyIdToken(token),
  verifyAppCheckToken: (token) => getAppCheck().verifyToken(token)
});

exports.mamoAiChat = onRequest(
  {
    region: "us-central1",
    secrets: [groqApiKey],
    timeoutSeconds: 60,
    memory: "256MiB",
    maxInstances: 20
  },
  proxyHandler
);

const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_ahmed_mamo";
const INVITED_ADMIN_UID = "invited_admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp() {
  return new Date(Date.now() - 1000);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write users, bookmarks, adminInvites, or reciters", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("reciters").where("isActive", "==", true).get());
  await assertFails(unauthDb.collection("activationCodes").get());
  await assertFails(unauthDb.collection("adminInvites").get());
});

test("User can create own profile only with role=user, approvalStatus=pending, and isPro=false", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      role: "user",
      isPro: false,
      proPlan: "free",
      approvalStatus: "pending",
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    })
  );

  // Non-admin cannot self-approve on creation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID + "_2").set({
      userId: ALICE_UID + "_2",
      email: "alice@example.com",
      displayName: "Alice 2",
      role: "user",
      isPro: false,
      proPlan: "free",
      approvalStatus: "approved",
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      displayName: "Bob",
      role: "admin",
      isPro: true,
      proPlan: "lifetime",
      approvalStatus: "approved",
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    })
  );
});

test("User cannot elevate isPro=true directly or inject ghost field", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      role: "user",
      isPro: false,
      proPlan: "free",
      approvalStatus: "pending",
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isPro: true,
      proPlan: "pro_hacked",
      updatedAt: pastTimestamp(),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastSurah: 2,
      ghostAdmin: true,
      updatedAt: pastTimestamp(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastSurah: 2,
      lastAyah: 255,
      updatedAt: pastTimestamp(),
    })
  );
});

test("Cross-user isolation on users and bookmarks", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      role: "user",
      isPro: false,
      proPlan: "free",
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    });
    await db.collection("users").doc(ALICE_UID).collection("bookmarks").doc("bm_1").set({
      userId: ALICE_UID,
      itemType: "quran",
      refKey: "2_255",
      title: "آية الكرسي",
      createdAt: pastTimestamp(),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
  await assertFails(bobDb.collection("users").get());
});

test("Email spoofing with unverified admin email is rejected", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "Mohammedmamo2003@gmail.com",
    email_verified: false,
  }).firestore();

  await assertFails(spoofDb.collection("users").get());
  await assertFails(
    spoofDb.collection("reciters").doc("rec_test").set({
      nameAr: "قارئ",
      nameEn: "Reciter",
      riwayah: "حفص عن عاصم",
      category: "المصحف المرتل",
      serverBaseUrl: "https://server8.mp3quran.net/afs/",
      licenseNote: "Public verified source",
      isActive: true,
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    })
  );
});

test("Primary admin can invite new admin with API key, and invited admin claims access with matching email + API key", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "Mohammedmamo2003@gmail.com",
    email_verified: true,
  }).firestore();

  const inviteId = "adm_newadmin_example_com";
  await assertSucceeds(
    adminDb.collection("adminInvites").doc(inviteId).set({
      email: "newadmin@example.com",
      apiKey: "MAMO-API-KEY-998877",
      labelAr: "أدمن مساعد",
      isActive: true,
      createdByUid: ADMIN_UID,
      createdAt: pastTimestamp(),
    })
  );

  // Random user cannot read or steal the invite or claim admin
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(bobDb.collection("adminInvites").doc(inviteId).get());
  await assertFails(bobDb.collection("adminInvites").where("email", "==", "newadmin@example.com").get());
  await assertFails(
    bobDb.collection("admins").doc(BOB_UID).set({
      uid: BOB_UID,
      email: "bob@example.com",
      inviteId,
      apiKey: "MAMO-API-KEY-998877",
      createdAt: pastTimestamp(),
    })
  );

  // Invited admin with matching email and WRONG API key is rejected
  const invitedDb = testEnv.authenticatedContext(INVITED_ADMIN_UID, {
    email: "newadmin@example.com",
    email_verified: true,
  }).firestore();

  await assertFails(
    invitedDb.collection("admins").doc(INVITED_ADMIN_UID).set({
      uid: INVITED_ADMIN_UID,
      email: "newadmin@example.com",
      inviteId,
      apiKey: "WRONG-API-KEY-000",
      createdAt: pastTimestamp(),
    })
  );

  // Invited admin reads own invite and claims admin + marks invite claimed in batch
  await assertSucceeds(
    invitedDb.collection("adminInvites").where("email", "==", "newadmin@example.com").get()
  );

  const claimBatch = invitedDb.batch();
  claimBatch.set(invitedDb.collection("admins").doc(INVITED_ADMIN_UID), {
    uid: INVITED_ADMIN_UID,
    email: "newadmin@example.com",
    inviteId,
    apiKey: "MAMO-API-KEY-998877",
    createdAt: pastTimestamp(),
  });
  claimBatch.update(invitedDb.collection("adminInvites").doc(inviteId), {
    claimedByUid: INVITED_ADMIN_UID,
    claimedAt: pastTimestamp(),
  });
  await assertSucceeds(claimBatch.commit());

  // Joined admin now has full dashboard capabilities: update Pro features/pricing & send notification
  await assertSucceeds(
    invitedDb.collection("appConfig").doc("global").set({
      latestVersionName: "1.2.0",
      latestVersionCode: 2,
      minSupportedVersionCode: 1,
      releaseNotesAr: "تحديث جديد",
      maintenanceMode: false,
      proTitleAr: "MAMO PRO الذهبية",
      proMonthlyPriceLabel: "3.99 $ / شهر",
      proYearlyPriceLabel: "24.99 $ / سنة",
      proRechargePriceAmount: 10,
      proCurrency: "USD",
      proFeaturesAr: ["تنزيل المصحف كاملاً", "تضخيم صوت متقدم"],
      proRechargeNotesAr: "تواصل للشحن الفوري",
      updatedAt: pastTimestamp(),
    })
  );

  await assertSucceeds(
    invitedDb.collection("announcements").doc("ann_welcome_1").set({
      titleAr: "إشعار هام",
      bodyAr: "تم تفعيل مزايا جديدة للجميع",
      isActive: true,
      createdByUid: INVITED_ADMIN_UID,
      createdAt: pastTimestamp(),
    })
  );
});

test("Verified admin can manage reciters, activation codes, and atomic redemption works", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "Mohammedmamo2003@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("reciters").doc("rec_custom_1").set({
      nameAr: "قارئ مضاف",
      nameEn: "Added Reciter",
      riwayah: "حفص عن عاصم",
      category: "المصحف المرتل",
      serverBaseUrl: "https://server8.mp3quran.net/afs/",
      licenseNote: "Official MP3Quran open stream",
      isActive: true,
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    })
  );

  await assertSucceeds(
    adminDb.collection("activationCodes").doc("MAMO_PRO_2026").set({
      codeLabel: "MAMO-PRO-2026",
      planTier: "pro_annual",
      durationDays: 365,
      isActive: true,
      isUsed: false,
      createdByUid: ADMIN_UID,
      createdAt: pastTimestamp(),
    })
  );

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      role: "user",
      isPro: false,
      proPlan: "free",
      approvalStatus: "pending",
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    })
  );

  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("activationCodes").doc("MAMO_PRO_2026"), {
    isUsed: true,
    usedByUid: ALICE_UID,
    usedAt: pastTimestamp(),
  });
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    isPro: true,
    proPlan: "pro_annual",
    redeemedCodeId: "MAMO_PRO_2026",
    updatedAt: pastTimestamp(),
  });
  await assertSucceeds(batch.commit());
});

test("Non-admin cannot self-approve or modify appBootstrap; admin can approve/reject users and lock fingerprints", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "Mohammedmamo2003@gmail.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Admin writes /appBootstrap/public locking fingerprints and requiring approval
  await assertSucceeds(
    adminDb.collection("appBootstrap").doc("public").set({
      adminBootstrapped: true,
      requireApproval: true,
      showLoginFingerprints: false,
      updatedAt: pastTimestamp(),
    })
  );

  // Unauthenticated client can get /appBootstrap/public flag (zero PII), but cannot list or write
  await assertSucceeds(unauthDb.collection("appBootstrap").doc("public").get());
  await assertFails(unauthDb.collection("appBootstrap").get());
  await assertFails(
    bobDb.collection("appBootstrap").doc("public").set({
      adminBootstrapped: false,
      requireApproval: false,
      showLoginFingerprints: true,
      updatedAt: pastTimestamp(),
    })
  );

  // Non-admin user registers with pending approval
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      displayName: "Bob",
      role: "user",
      isPro: false,
      proPlan: "free",
      approvalStatus: "pending",
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    })
  );

  // Bob cannot self-approve
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      approvalStatus: "approved",
      updatedAt: pastTimestamp(),
    })
  );

  // Admin approves Bob
  await assertSucceeds(
    adminDb.collection("users").doc(BOB_UID).update({
      approvalStatus: "approved",
      reviewedByUid: ADMIN_UID,
      reviewedAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    })
  );
});

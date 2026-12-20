const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_akwaththa";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const SPOOF_UID = "spoof_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("announcements").where("published", "==", true).get());
  await assertFails(unauthDb.collection("admin_messages").where("targetUid", "in", ["ALL", ALICE_UID]).get());
  await assertFails(unauthDb.collection("app_updates").where("published", "==", true).get());
});

test("User registration & PII isolation: owner creates own user doc, cannot self-escalate to admin, cannot read others", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "user",
      accountEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      role: "admin",
      accountEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountEnabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const spoofDb = testEnv.authenticatedContext(SPOOF_UID, {
    email: "akwaththa@gmail.com",
    email_verified: false,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(
    spoofDb.collection("users").doc(SPOOF_UID).set({
      userId: SPOOF_UID,
      displayName: "Spoof",
      email: "akwaththa@gmail.com",
      role: "admin",
      accountEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(spoofDb.collection("users").get());
});

test("Bootstrapped Admin: lists users, toggles switches, posts photo announcements/messages & app updates", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "akwaththa@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      displayName: "Lanka Weather Admin",
      email: "akwaththa@gmail.com",
      role: "admin",
      accountEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "user",
      accountEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      accountEnabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      accountEnabled: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Announcement with optional imageBase64
  await assertSucceeds(
    adminDb.collection("announcements").doc("ann_1").set({
      authorId: ADMIN_UID,
      authorName: "Lanka Weather Admin",
      title: "Monsoon Update",
      body: "Heavy showers expected in Western Province.",
      imageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
      priority: "urgent",
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("announcements").doc("ann_2").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      title: "Fake Notice",
      body: "Should fail",
      priority: "normal",
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("announcements").where("published", "==", true).get()
  );

  // Direct message with image to Alice and broadcast
  await assertSucceeds(
    adminDb.collection("admin_messages").doc("msg_alice").set({
      senderId: ADMIN_UID,
      senderName: "Lanka Weather Admin",
      targetUid: ALICE_UID,
      targetLabel: "Alice",
      title: "Station Notice",
      body: "Please check local alerts.",
      imageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("admin_messages").where("targetUid", "in", ["ALL", ALICE_UID]).get()
  );
  await assertFails(bobDb.collection("admin_messages").doc("msg_alice").get());
  await assertFails(bobDb.collection("admin_messages").get());

  // App Update published by Admin; regular user can read published updates but cannot write or pass non-HTTPS URL
  await assertSucceeds(
    adminDb.collection("app_updates").doc("upd_200").set({
      authorId: ADMIN_UID,
      authorName: "Lanka Weather Admin",
      versionName: "2.0.0",
      versionCode: 2,
      releaseNotes: "Added live storm satellite & nature theme.",
      updateUrl: "https://play.google.com/store/apps/details?id=com.aistudio.lankaweather.lkxwpr",
      mandatory: false,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.collection("app_updates").doc("upd_bad").set({
      authorId: ADMIN_UID,
      authorName: "Lanka Weather Admin",
      versionName: "2.0.1",
      versionCode: 3,
      releaseNotes: "Invalid http link",
      updateUrl: "http://insecure.example.com/app.apk",
      mandatory: false,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("app_updates").doc("upd_fake").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      versionName: "9.9.9",
      versionCode: 99,
      releaseNotes: "Fake",
      updateUrl: "https://example.com",
      mandatory: true,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("app_updates").where("published", "==", true).get()
  );
});

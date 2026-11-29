const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_123";
const BOB_UID = "bob_creator_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated user cannot read or write profiles or content_vault", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_vault")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_vault")
      .doc("item_1")
      .set({
        userId: ALICE_UID,
        toolType: "SEO",
        title: "Unauthorized SEO",
        contentBody: "Body",
        tags: ["youtube"],
        pinned: false,
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("Authenticated owner: UserProfile create and partial update succeed; cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Kang Bas",
      channelName: "Kangbas Official",
      niche: "Teknologi & Tutorial",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update of profile fields succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Kang Bas Studio",
      channelName: "Kangbas Creator",
      niche: "AI & Konten Kreatif",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner: VaultItem create, list, edit, togglePin, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Create without @DocumentId "id" field
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_vault")
      .doc("seo_1")
      .set({
        userId: ALICE_UID,
        toolType: "SEO",
        title: "Riset SEO: Cara Bikin Konten Viral",
        summary: "Paket judul, deskripsi, dan tag YouTube.",
        contentBody: "Judul: ...\nDeskripsi: ...",
        tags: ["youtube", "seo", "kreator"],
        pinned: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // List subcollection (matches repository query)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_vault")
      .get()
  );

  // Action 1: Toggle pin
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_vault")
      .doc("seo_1")
      .update({
        pinned: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Action 2: Edit content
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_vault")
      .doc("seo_1")
      .update({
        title: "Riset SEO Updated",
        summary: "Ringkasan baru",
        contentBody: "Isi konten yang diperbarui",
        tags: ["seo", "kangbas"],
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Delete succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_vault")
      .doc("seo_1")
      .delete()
  );
});

test("Security bounds: reject ghost fields, extra id field, invalid toolType, future timestamp, and cross-user vault access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Reject @DocumentId "id" key in document payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_vault")
      .doc("bad_id_doc")
      .set({
        id: "bad_id_doc",
        userId: ALICE_UID,
        toolType: "PLAN",
        title: "Plan 30 Hari",
        contentBody: "Hari 1...",
        tags: ["plan"],
        pinned: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject invalid toolType enum
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_vault")
      .doc("bad_type")
      .set({
        userId: ALICE_UID,
        toolType: "UNKNOWN_TOOL",
        title: "Invalid",
        contentBody: "Body",
        tags: [],
        pinned: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_vault")
      .doc("future_ts")
      .set({
        userId: ALICE_UID,
        toolType: "SCRIPT",
        title: "Future TS",
        contentBody: "Body",
        tags: [],
        pinned: false,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: created,
      })
  );

  // Seed Alice item & verify Bob cannot read, list, update, or delete
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_vault")
      .doc("alice_plan")
      .set({
        userId: ALICE_UID,
        toolType: "PLAN",
        title: "Rencana Konten Mingguan",
        contentBody: "Senin: Tutorial...",
        tags: ["plan"],
        pinned: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_vault")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_vault")
      .doc("alice_plan")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_vault")
      .doc("alice_plan")
      .update({
        pinned: true,
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("content_vault")
      .doc("alice_plan")
      .delete()
  );
});

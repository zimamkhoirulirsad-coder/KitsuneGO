const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_kitsune_01";
const BOB_UID = "bob_kitsune_02";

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

function buildValidProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Ayu Belajar",
    xp: 0,
    gems: 50,
    hearts: 5,
    streakCount: 1,
    todayXp: 0,
    dailyGoalXp: 50,
    lastStudyDate: "2026-12-08",
    showFurigana: true,
    showRomaji: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user cannot read or write any KitsuneGo collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(buildValidProfile(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("unitProgress").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cardMastery").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("kaiwaLogs").get()
  );
});

test("UserProfile create, partial update, shadow field & immutable guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildValidProfile(ALICE_UID, created))
  );

  // Partial update of gamification stats & preferences
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 35,
      todayXp: 35,
      gems: 65,
      hearts: 4,
      showRomaji: false,
      updatedAt: updated,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 40,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject ghost/shadow field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Reject out-of-range hearts
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      hearts: 99,
      updatedAt: updated,
    })
  );

  // Reject listing /users root collection
  await assertFails(aliceDb.collection("users").get());
});

test("UnitProgress create, list, update & cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("unitProgress").doc("L00_U01");
  await assertSucceeds(
    ref.set({
      userId: ALICE_UID,
      unitId: "L00_U01",
      lessonId: "L00",
      completed: true,
      bestScore: 85,
      stars: 2,
      attempts: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Subcollection list query succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("unitProgress").get()
  );

  // Partial update succeeds
  await assertSucceeds(
    ref.update({
      bestScore: 100,
      stars: 3,
      attempts: 2,
      updatedAt: updated,
    })
  );

  // Reject @DocumentId "id" key on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("unitProgress").doc("L00_U02").set({
      id: "L00_U02",
      userId: ALICE_UID,
      unitId: "L00_U02",
      lessonId: "L00",
      completed: true,
      bestScore: 100,
      stars: 3,
      attempts: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user read/write denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("unitProgress").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("unitProgress").doc("L00_U01").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("unitProgress").doc("L00_U01").update({
      stars: 0,
      updatedAt: updated,
    })
  );
});

test("CardMastery create, list, update & enum validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const cardRef = aliceDb.collection("users").doc(ALICE_UID).collection("cardMastery").doc("L00_KOT_01");
  await assertSucceeds(
    cardRef.set({
      userId: ALICE_UID,
      cardId: "L00_KOT_01",
      cardType: "kotoba",
      masteryLevel: 1,
      reviewCount: 1,
      correctCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    cardRef.update({
      masteryLevel: 2,
      reviewCount: 2,
      correctCount: 2,
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cardMastery").get()
  );

  // Reject invalid cardType enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cardMastery").doc("L00_BAD").set({
      userId: ALICE_UID,
      cardId: "L00_BAD",
      cardType: "grammar",
      masteryLevel: 1,
      reviewCount: 1,
      correctCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("KaiwaLogs create, list, immutability & cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("kaiwaLogs").doc("log_01");
  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      scenarioId: "L00_PH_01",
      mode: "pronunciation",
      score: 92,
      xpEarned: 15,
      summary: "Pengucapan sangat jelas!",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner list succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("kaiwaLogs").get()
  );

  // Updates to kaiwaLogs are disallowed
  await assertFails(
    logRef.update({
      score: 100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("kaiwaLogs").doc("log_01").get()
  );
});

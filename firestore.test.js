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
const ADMIN_UID = "admin_kitsune_01";
const ADMIN_EMAIL = "rajeswandi22@gmail.com";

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
    email: "ayu@example.com",
    xp: 0,
    gems: 50,
    hearts: 5,
    streakCount: 1,
    todayXp: 0,
    dailyGoalXp: 100,
    lastStudyDate: "2026-12-10",
    showFurigana: true,
    showRomaji: true,
    onboardingCompleted: false,
    learningGoal: "WORK_IRODORI",
    japaneseLevel: "BASIC_KANA",
    focusCategories: ["IRODORI", "KOTOBA"],
    dailyCardGoal: 20,
    recommendedDeckId: "deck_irodori_01",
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
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("cardMastery").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("customDecks").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("customCards").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("dailyActivity").get());
});

test("UserProfile create, onboarding update, shadow field & immutable guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildValidProfile(ALICE_UID, created))
  );

  // Update onboarding needs & preferences
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Ayu Chan",
      onboardingCompleted: true,
      learningGoal: "JLPT_PREP",
      japaneseLevel: "JLPT_N5",
      focusCategories: ["KANJI", "KOTOBA"],
      dailyCardGoal: 35,
      dailyGoalXp: 175,
      recommendedDeckId: "deck_kanji_n5",
      showFurigana: true,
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

  // Reject invalid learningGoal enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      learningGoal: "INVALID_GOAL",
      updatedAt: updated,
    })
  );

  // Regular user cannot list /users root collection
  await assertFails(aliceDb.collection("users").get());
});

test("Admin verified email can audit all users; unverified spoof email is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildValidProfile(ALICE_UID, created))
  );

  const verifiedAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  await assertSucceeds(verifiedAdminDb.collection("users").get());
  await assertSucceeds(verifiedAdminDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    verifiedAdminDb.collection("users").doc(ALICE_UID).collection("cardMastery").get()
  );

  // Email spoofing test (email_verified == false must be rejected)
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  await assertFails(spoofAdminDb.collection("users").get());
  await assertFails(spoofAdminDb.collection("users").doc(ALICE_UID).get());
});

test("CardMastery full SM-2 sync, update, delete & cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const cardRef = aliceDb.collection("users").doc(ALICE_UID).collection("cardMastery").doc("iro_b01_001");
  await assertSucceeds(
    cardRef.set({
      userId: ALICE_UID,
      cardId: "iro_b01_001",
      cardType: "irodori",
      masteryLevel: 1,
      reviewCount: 1,
      correctCount: 1,
      srsState: "LEARNING",
      easeFactor: 2.5,
      intervalMinutes: 10,
      repetitions: 1,
      lapses: 0,
      nextReviewAtMillis: Date.now() + 600000,
      lastReviewedAtMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    cardRef.update({
      masteryLevel: 3,
      reviewCount: 2,
      correctCount: 2,
      srsState: "REVIEW",
      easeFactor: 2.6,
      intervalMinutes: 1440,
      repetitions: 2,
      lapses: 0,
      nextReviewAtMillis: Date.now() + 86400000,
      lastReviewedAtMillis: Date.now(),
      updatedAt: updated,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cardMastery").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cardMastery").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cardMastery").doc("iro_b01_001").delete());

  // Reject invalid srsState enum
  await assertFails(
    cardRef.update({
      srsState: "SUPER_GOD_MODE",
      updatedAt: updated,
    })
  );
});

test("CustomDecks, CustomCards & DailyActivity CRUD and multi-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const deckRef = aliceDb.collection("users").doc(ALICE_UID).collection("customDecks").doc("custom_deck_1");
  await assertSucceeds(
    deckRef.set({
      userId: ALICE_UID,
      deckId: "custom_deck_1",
      title: "Kosakata Kerja",
      subtitle: "Istilah pabrik harian",
      category: "CUSTOM",
      levelBadge: "Custom",
      accent: "TORII",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(deckRef.update({ title: "Kosakata Pabrik", updatedAt: updated }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customDecks").get());

  const cardRef = aliceDb.collection("users").doc(ALICE_UID).collection("customCards").doc("custom_card_1");
  await assertSucceeds(
    cardRef.set({
      userId: ALICE_UID,
      cardId: "custom_card_1",
      deckId: "custom_deck_1",
      category: "KOTOBA",
      front: "安全",
      reading: "あんぜん",
      romaji: "anzen",
      meaningId: "Keselamatan / aman",
      onyomi: "",
      kunyomi: "",
      exampleJp: "安全第一です。",
      exampleId: "Keselamatan nomor satu.",
      noteId: "Penting di pabrik",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(cardRef.update({ meaningId: "Aman / keselamatan", updatedAt: updated }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customCards").doc("custom_card_1").get());

  const actRef = aliceDb.collection("users").doc(ALICE_UID).collection("dailyActivity").doc("2026-12-10");
  await assertSucceeds(
    actRef.set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      reviewCount: 5,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(actRef.update({ reviewCount: 12, updatedAt: updated }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("dailyActivity").get());
});

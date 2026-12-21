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

test("Announcements and Global Decks/Cards: Admin CRUD vs regular user read-only", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const annRefAdmin = adminDb.collection("announcements").doc("ann_01");
  await assertSucceeds(
    annRefAdmin.set({
      announcementId: "ann_01",
      title: "Tryout JLPT N5 Dibuka!",
      message: "Coba simulasi tryout berwaktu di tab Latihan.",
      accent: "TORII",
      active: true,
      createdBy: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(annRefAdmin.update({ active: false, updatedAt: updated }));

  // Signed-in learner can read, unauth cannot, regular user cannot write/delete
  await assertSucceeds(aliceDb.collection("announcements").get());
  await assertFails(unauthDb.collection("announcements").get());
  await assertFails(
    aliceDb.collection("announcements").doc("ann_02").set({
      announcementId: "ann_02",
      title: "Fake",
      message: "Blocked",
      accent: "TORII",
      active: true,
      createdBy: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(aliceDb.collection("announcements").doc("ann_01").delete());

  // Global Deck & Card
  const deckRefAdmin = adminDb.collection("globalDecks").doc("global_deck_01");
  await assertSucceeds(
    deckRefAdmin.set({
      deckId: "global_deck_01",
      title: "Kosakata Tokutei Ginou",
      subtitle: "Deck resmi persiapan kerja di Jepang",
      category: "IRODORI",
      levelBadge: "Resmi A2",
      accent: "MATCHA",
      createdBy: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  const cardRefAdmin = adminDb.collection("globalCards").doc("global_card_01");
  await assertSucceeds(
    cardRefAdmin.set({
      cardId: "global_card_01",
      deckId: "global_deck_01",
      category: "IRODORI",
      front: "確認する",
      reading: "かくにんする",
      romaji: "kakunin suru",
      meaningId: "Memeriksa / mengonfirmasi",
      onyomi: "",
      kunyomi: "",
      exampleJp: "もう一度確認します。",
      exampleId: "Saya akan memeriksa sekali lagi.",
      noteId: "Sering dipakai di tempat kerja",
      createdBy: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("globalDecks").get());
  await assertSucceeds(aliceDb.collection("globalCards").get());
  await assertFails(aliceDb.collection("globalDecks").doc("global_deck_01").delete());
  await assertFails(aliceDb.collection("globalCards").doc("global_card_01").delete());
  await assertSucceeds(cardRefAdmin.delete());
  await assertSucceeds(deckRefAdmin.delete());
});

test("Leaderboard public PII-free read/write and TryoutLogs/WeeklyQuestClaims isolation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Valid PII-free leaderboard entry
  const lbRef = aliceDb.collection("leaderboard").doc(ALICE_UID);
  await assertSucceeds(
    lbRef.set({
      userId: ALICE_UID,
      displayName: "Ayu Chan",
      xp: 350,
      weeklyXp: 120,
      weekKey: "2026-W50",
      streakCount: 4,
      japaneseLevel: "JLPT_N5",
      masteredCount: 18,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(lbRef.update({ xp: 400, weeklyXp: 170, updatedAt: updated }));

  // Bob can read leaderboard, unauth cannot, Bob cannot write Alice's leaderboard doc
  await assertSucceeds(bobDb.collection("leaderboard").get());
  await assertFails(unauthDb.collection("leaderboard").get());
  await assertFails(bobDb.collection("leaderboard").doc(ALICE_UID).update({ xp: 9999, updatedAt: updated }));

  // Reject PII field (email) on leaderboard!
  await assertFails(
    bobDb.collection("leaderboard").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      xp: 10,
      weeklyXp: 10,
      weekKey: "2026-W50",
      streakCount: 1,
      japaneseLevel: "BASIC_KANA",
      masteredCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // TryoutLog create & isolation
  const tryoutRef = aliceDb.collection("users").doc(ALICE_UID).collection("tryoutLogs").doc("tryout_01");
  await assertSucceeds(
    tryoutRef.set({
      userId: ALICE_UID,
      logId: "tryout_01",
      examType: "JLPT_N5",
      scorePercent: 80,
      correctCount: 12,
      totalQuestions: 15,
      passed: true,
      durationSeconds: 320,
      xpEarned: 85,
      vocabPercent: 80,
      grammarPercent: 80,
      listeningPercent: 80,
      weakestSection: "Tata Bahasa",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).collection("tryoutLogs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tryoutLogs").get());
  await assertFails(tryoutRef.update({ scorePercent: 100, updatedAt: updated }));

  // Verify JLPT_N4 and JLPT_N3 are accepted, while unknown examType is rejected
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tryoutLogs").doc("tryout_n4").set({
      userId: ALICE_UID,
      logId: "tryout_n4",
      examType: "JLPT_N4",
      scorePercent: 70,
      correctCount: 7,
      totalQuestions: 10,
      passed: true,
      durationSeconds: 250,
      xpEarned: 95,
      vocabPercent: 80,
      grammarPercent: 60,
      listeningPercent: 0,
      weakestSection: "Tata Bahasa",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tryoutLogs").doc("tryout_n3").set({
      userId: ALICE_UID,
      logId: "tryout_n3",
      examType: "JLPT_N3",
      scorePercent: 60,
      correctCount: 6,
      totalQuestions: 10,
      passed: false,
      durationSeconds: 300,
      xpEarned: 70,
      vocabPercent: 60,
      grammarPercent: 60,
      listeningPercent: 0,
      weakestSection: "Kanji & Kosakata",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tryoutLogs").doc("tryout_bad").set({
      userId: ALICE_UID,
      logId: "tryout_bad",
      examType: "JLPT_N1",
      scorePercent: 80,
      correctCount: 8,
      totalQuestions: 10,
      passed: true,
      durationSeconds: 200,
      xpEarned: 95,
      vocabPercent: 80,
      grammarPercent: 80,
      listeningPercent: 0,
      weakestSection: "Tata Bahasa",
      createdAt: created,
      updatedAt: created,
    })
  );

  // WeeklyQuestClaim create & isolation
  const claimRef = aliceDb.collection("users").doc(ALICE_UID).collection("weeklyQuestClaims").doc("2026_W50_quest_reviews");
  await assertSucceeds(
    claimRef.set({
      userId: ALICE_UID,
      claimId: "2026_W50_quest_reviews",
      weekKey: "2026-W50",
      questId: "quest_reviews",
      rewardXp: 60,
      rewardGems: 25,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).collection("weeklyQuestClaims").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("weeklyQuestClaims").get());
  await assertFails(claimRef.update({ rewardXp: 999, updatedAt: updated }));
});

test("Voice KaiwaLogs transcripts and SenseiMemory adaptive profile CRUD & cross-user isolation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Voice Kaiwa transcript log
  const kaiwaRef = aliceDb.collection("users").doc(ALICE_UID).collection("kaiwaLogs").doc("voice_log_01");
  await assertSucceeds(
    kaiwaRef.set({
      userId: ALICE_UID,
      scenarioId: "konbini_checkout",
      scenarioTitle: "Belanja di Konbini",
      mode: "voice_tektok",
      score: 88,
      xpEarned: 35,
      summary: "Lancar memesan bento dan menolak kantong plastik.",
      transcriptJson: JSON.stringify([
        { speaker: "sensei", jp: "いらっしゃいませ！お弁当を温めますか？", id: "Selamat datang! Mau dipanaskan?" },
        { speaker: "user", jp: "はい、お願いします。", id: "" }
      ]),
      senseiTakeaway: "Pelafalan sopan bagus, latih partikel を lebih mantap.",
      focusTopics: ["Belanja di Konbini", "Bentuk sopan お願いします"],
      weakPoints: ["Partikel を"],
      turnsCount: 4,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("kaiwaLogs").get());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).collection("kaiwaLogs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("kaiwaLogs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("kaiwaLogs").get());
  await assertFails(kaiwaRef.update({ score: 100, updatedAt: updated }));

  // SenseiMemory create, update, isolation, and shadow-field rejection
  const memRef = aliceDb.collection("users").doc(ALICE_UID).collection("senseiMemory").doc("profile");
  await assertSucceeds(
    memRef.set({
      userId: ALICE_UID,
      coachSummary: "Ayu percaya diri menyapa tapi masih sering ragu memakai partikel に vs で.",
      strengths: ["Salam sopan", "Menjawab pertanyaan kasir"],
      weakAreas: ["Partikel に vs で", "Angka jam & menit"],
      recommendedNextTopic: "Latih menanyakan arah peron & jam kereta di stasiun",
      recommendedScenarioId: "station_directions",
      practicedTopics: ["Belanja di Konbini"],
      totalVoiceSessions: 1,
      totalVoiceTurns: 4,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    memRef.update({
      totalVoiceSessions: 2,
      totalVoiceTurns: 9,
      practicedTopics: ["Belanja di Konbini", "Tanya Arah di Stasiun"],
      updatedAt: updated,
    })
  );
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).collection("senseiMemory").doc("profile").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("senseiMemory").doc("profile").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("senseiMemory").doc("profile").update({ totalVoiceSessions: 99, updatedAt: updated }));
  await assertFails(memRef.update({ hackerFlag: true, updatedAt: updated }));
});


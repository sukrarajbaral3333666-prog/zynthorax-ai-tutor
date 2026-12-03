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

test("Unauthenticated user: cannot read or write any user profile or subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice",
      grade: "Grade 10 (SEE)",
      curriculum: "NEPAL_SEE",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("subjectProgress").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tutorMessages").get()
  );
});

test("Authenticated owner: profile create, read, and partial update succeed; cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const aliceProfileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    aliceProfileRef.set({
      userId: ALICE_UID,
      name: "Alice Sharma",
      email: "alice@example.com",
      grade: "Grade 10 (SEE)",
      curriculum: "NEPAL_SEE",
      targetExam: "SEE Board Exam",
      examDateMillis: 1775000000000,
      dailyStudyGoalMinutes: 60,
      streakDays: 3,
      points: 120,
      totalStudyMinutes: 90,
      preferredLearningStyle: "Visual & Step-by-Step",
      themePalette: "Nova Indigo",
      selectedLanguage: "English",
      voiceType: "FEMALE",
      voicePitch: 1.0,
      voiceSpeed: 1.0,
      friendlyChallengesEnabled: true,
      soundEffectsEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceProfileRef.get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      points: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("users").get());

  await assertSucceeds(
    aliceProfileRef.update({
      points: 150,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Profile validation: rejects @DocumentId id field, wrong userId, oversized strings, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 60000);

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      id: ALICE_UID,
      userId: ALICE_UID,
      name: "Alice",
      grade: "Grade 10 (SEE)",
      curriculum: "NEPAL_SEE",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: BOB_UID,
      name: "Alice",
      grade: "Grade 10 (SEE)",
      curriculum: "NEPAL_SEE",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "A".repeat(120),
      grade: "Grade 10 (SEE)",
      curriculum: "NEPAL_SEE",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice",
      grade: "Grade 10 (SEE)",
      curriculum: "NEPAL_SEE",
      createdAt: future,
      updatedAt: past,
    })
  );
});

test("Subject progress: owner create, list, partial update, and difficulty bounds (1..5)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const progRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("subjectProgress")
    .doc("see_g10_comp_math");

  await assertSucceeds(
    progRef.set({
      userId: ALICE_UID,
      subjectId: "see_g10_comp_math",
      subjectName: "Compulsory Mathematics",
      unlockedLevel: 1,
      currentLevel: 1,
      testsCompleted: 1,
      chaptersCompleted: 2,
      totalQuestionsAnswered: 5,
      totalCorrect: 4,
      bestScore: 80,
      averageAccuracy: 80,
      weakTopics: ["Trigonometry"],
      strongTopics: ["Sets & Venn Diagrams"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjectProgress").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("subjectProgress").get()
  );

  await assertSucceeds(
    progRef.update({
      unlockedLevel: 2,
      currentLevel: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    progRef.update({
      unlockedLevel: 6,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    progRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Subcollections: tutorMessages, seenQuestions, completedChapters, quizAttempts, studyMaterials, flashcards, assignments, pomodoroSessions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tutorMessages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        text: "Explain compound interest for SEE Grade 10.",
        isUser: true,
        mode: "STEP_BY_STEP",
        subjectId: "see_g10_comp_math",
        language: "English",
        timestampMillis: Date.now() - 4000,
        createdAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("seenQuestions")
      .doc("q_see_math_1")
      .set({
        userId: ALICE_UID,
        subjectId: "see_g10_comp_math",
        questionHash: "hash_123",
        difficultyLevel: 1,
        topic: "Sets",
        answeredCorrectly: true,
        createdAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("completedChapters")
      .doc("ch_sets_1")
      .set({
        userId: ALICE_UID,
        subjectId: "see_g10_comp_math",
        chapterId: "ch_sets_1",
        chapterTitle: "Sets and Cardinality",
        createdAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quizAttempts")
      .doc("att_1")
      .set({
        userId: ALICE_UID,
        subjectId: "see_g10_comp_math",
        difficultyLevel: 1,
        score: 4,
        totalQuestions: 5,
        accuracyPercent: 80,
        unlockedNextLevel: true,
        weakTopics: ["Taxation"],
        strongTopics: ["Sets"],
        durationSeconds: 185,
        createdAt: ts,
      })
  );

  const matRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("studyMaterials")
    .doc("mat_1");

  await assertSucceeds(
    matRef.set({
      userId: ALICE_UID,
      title: "CDC Sets Notes",
      subjectId: "see_g10_comp_math",
      curriculumCode: "NEPAL_SEE",
      summary: "Summary of Venn diagram cardinality identities.",
      originalText: "n(A union B) = n(A) + n(B) - n(A intersection B)",
      isBookmarked: true,
      tags: ["Sets", "SEE"],
      formulas: ["n(A U B) = n(A) + n(B) - n(A ∩ B)"],
      keyPoints: ["Disjoint sets have empty intersection"],
      mindMapNodesJson: "[]",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    matRef.update({
      isBookmarked: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("flashcards")
      .doc("fc_1")
      .set({
        userId: ALICE_UID,
        materialId: "mat_1",
        subjectId: "see_g10_comp_math",
        curriculumCode: "NEPAL_SEE",
        front: "Formula for Compound Amount compounded annually?",
        back: "CA = P(1 + R/100)^T",
        hint: "P = Principal, R = Rate, T = Time",
        easeFactor: 2.5,
        intervalDays: 1,
        repetitions: 0,
        nextReviewTimestamp: Date.now(),
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("assignments")
      .doc("asg_1")
      .set({
        userId: ALICE_UID,
        title: "Solve Exercise 2.1",
        subjectId: "see_g10_comp_math",
        dueTimestamp: Date.now() + 86400000,
        isCompleted: false,
        priority: "MEDIUM",
        notes: "Problems 1-5",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pomodoroSessions")
      .doc("pom_1")
      .set({
        userId: ALICE_UID,
        durationMinutes: 25,
        subjectId: "see_g10_comp_math",
        modeLabel: "Deep Focus",
        createdAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tutorMessages").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("studyMaterials").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("quizAttempts").get()
  );
  await assertSucceeds(matRef.delete());
});

const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid, createdAt, updatedAt, includeEmail = true) {
  const base = {
    userId: uid,
    displayName: "Alex Rivera",
    primaryGoal: "Stay consistent with study, movement, and rest",
    preferredStartTime: "18:00",
    preferredEndTime: "21:30",
    defaultEnergyLevel: "MODERATE",
    currentFocus: "Student",
    quickGoalFocus: "Study consistency",
    usualStartTime: "05:30 PM",
    usualEndTime: "09:30 PM",
    themeMode: "LIGHT",
    remindersEnabled: true,
    routineReminderTime: "08:30",
    activityRemindersEnabled: true,
    autoSuggestMinimumMode: true,
    defaultAvailableMinutes: 120,
    calmTapBestScore: 14,
    memoryEchoBestLevel: 5,
    onboardingCompleted: true,
    createdAt,
    updatedAt,
  };
  if (includeEmail) {
    base.email = "alex@example.com";
  }
  return base;
}

function validRoutinePayload(uid, createdAt, updatedAt) {
  return {
    userId: uid,
    name: "Evening Study & Reset",
    goal: "Make steady progress on coursework",
    startTime: "18:00",
    endTime: "20:45",
    preferredDaysCsv: "MON,TUE,WED,THU,FRI",
    activeVersionType: "NORMAL",
    activeToday: true,
    versions: [
      {
        versionType: "NORMAL",
        label: "Normal Flow",
        summary: "Balanced study blocks",
        totalDurationMinutes: 140,
      },
    ],
    activities: [
      {
        versionType: "NORMAL",
        title: "Review Lesson Notes",
        description: "Revisit key concepts",
        category: "STUDY",
        durationMinutes: 20,
        priority: "HIGH",
        startTime: "18:00",
        endTime: "18:20",
        instructions: "Skim headings",
        status: "PENDING",
        sortOrder: 0,
        fixedCommitment: false,
      },
    ],
    createdAt,
    updatedAt,
  };
}

function validLifeRulePayload(uid, createdAt, updatedAt) {
  return {
    userId: uid,
    text: "Never schedule workouts after 9 PM",
    active: true,
    createdAt,
    updatedAt,
  };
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 5000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .set(validUserPayload(ALICE_UID, ts, ts))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("routines").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lifeRules")
      .doc("rule_1")
      .set(validLifeRulePayload(ALICE_UID, ts, ts))
  );
  await assertFails(unauthDb.collection("randomCollection").doc("doc1").get());
});

test("Authenticated owner can create, read, update (preserving createdAt), and delete user profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 15000);
  const updated = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(validUserPayload(ALICE_UID, created, created, false))
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alex Updated",
      email: "alex.new@example.com",
      themeMode: "DARK",
      updatedAt: updated,
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject ghost field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future User",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject invalid enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themeMode: "NEON_INVALID",
      updatedAt: updated,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Cross-user isolation prevents Bob from reading or modifying Alice's profile, routines, or lifeRules", async () => {
  const ts = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .set(validUserPayload(ALICE_UID, ts, ts, true));
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("routine_1")
      .set(validRoutinePayload(ALICE_UID, ts, ts));
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lifeRules")
      .doc("rule_1")
      .set(validLifeRulePayload(ALICE_UID, ts, ts));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("routines").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("routine_1")
      .delete()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("lifeRules").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lifeRules")
      .doc("rule_2")
      .set(validLifeRulePayload(BOB_UID, ts, ts))
  );
});

test("Owner routines & lifeRules CRUD, query listing, and schema bounds succeed/fail as expected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 15000);
  const updated = new Date(Date.now() - 2000);

  // Empty subcollection list succeeds without existing() error
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routines").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lifeRules").get()
  );

  // Create valid routine (without @DocumentId 'id' field)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("routine_1")
      .set(validRoutinePayload(ALICE_UID, created, created))
  );

  // Update routine active version and title
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("routine_1")
      .update({
        activeVersionType: "MINIMUM",
        updatedAt: updated,
      })
  );

  // Reject invalid routine version enum
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("routine_1")
      .update({
        activeVersionType: "ULTRA",
        updatedAt: updated,
      })
  );

  // Reject extra @DocumentId 'id' key on create
  const withId = validRoutinePayload(ALICE_UID, created, created);
  withId.id = "routine_2";
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("routine_2")
      .set(withId)
  );

  // Reject poisoned document ID path
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("bad id with spaces!")
      .set(validRoutinePayload(ALICE_UID, created, created))
  );

  // Life rules create + partial update + list + delete
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lifeRules")
      .doc("rule_no_late_workout")
      .set(validLifeRulePayload(ALICE_UID, created, created))
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lifeRules")
      .doc("rule_no_late_workout")
      .update({
        active: false,
        updatedAt: updated,
      })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lifeRules").get()
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lifeRules")
      .doc("rule_no_late_workout")
      .delete()
  );
});

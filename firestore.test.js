const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_routine_1";
const BOB_UID = "bob_routine_2";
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any user collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauth.collection(`users/${ALICE_UID}/routines`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/logs`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/presets`).get());
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/routines/rtn_1`).set({
      userId: ALICE_UID,
      title: "Morning Run",
      category: "HEALTH",
      startMinute: 420,
      endMinute: 480,
      daysOfWeekCsv: "1,2,3,4,5",
      priority: "HIGH",
      reminderEnabled: true,
      active: true,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner can create, update, list, and delete routines with Kotlin-aligned payload", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/routines/rtn_weekday_1`).set({
      userId: ALICE_UID,
      title: "Deep Work Sprint I",
      category: "WORK",
      startMinute: 510,
      endMinute: 630,
      daysOfWeekCsv: "1,2,3,4,5",
      priority: "HIGH",
      notes: "Phone on DND",
      reminderEnabled: true,
      active: true,
      presetId: "preset_weekday",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query matches Kotlin subcollection read
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/routines`).get());

  // Partial update preserving createdAt
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/routines/rtn_weekday_1`).update({
      title: "Deep Work Sprint Updated",
      startMinute: 525,
      endMinute: 645,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    alice.doc(`users/${ALICE_UID}/routines/rtn_weekday_1`).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra @DocumentId 'id' field on create
  await assertFails(
    alice.doc(`users/${ALICE_UID}/routines/rtn_bad_id`).set({
      id: "rtn_bad_id",
      userId: ALICE_UID,
      title: "Invalid",
      category: "WORK",
      startMinute: 510,
      endMinute: 570,
      daysOfWeekCsv: "1,2,3",
      priority: "LOW",
      reminderEnabled: false,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.doc(`users/${ALICE_UID}/routines/rtn_future`).set({
      userId: ALICE_UID,
      title: "Future",
      category: "WORK",
      startMinute: 510,
      endMinute: 570,
      daysOfWeekCsv: "1,2,3",
      priority: "LOW",
      reminderEnabled: false,
      active: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(alice.doc(`users/${ALICE_UID}/routines/rtn_weekday_1`).delete());
});

test("Logs and presets enforce ownership, enum bounds, and activePreset naming", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/logs/2026-12-27_rtn_1`).set({
      userId: ALICE_UID,
      routineId: "rtn_1",
      routineTitle: "Deep Work Sprint I",
      category: "WORK",
      dateIso: "2026-12-27",
      scheduledStartMinute: 510,
      scheduledEndMinute: 630,
      status: "SKIPPED",
      partialPercent: 0,
      actualMinutes: 0,
      skipReason: "LOW_ENERGY",
      note: "Slept late",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/presets/preset_weekday`).set({
      userId: ALICE_UID,
      name: "Weekday Flow",
      description: "Core weekday rhythm",
      iconKey: "WORK",
      blocksJson: "[]",
      activePreset: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user isolation
  await assertFails(bob.collection(`users/${ALICE_UID}/logs`).get());
  await assertFails(bob.doc(`users/${ALICE_UID}/logs/2026-12-27_rtn_1`).get());
  await assertFails(bob.doc(`users/${ALICE_UID}/logs/2026-12-27_rtn_1`).update({ status: "ON_TIME" }));
  await assertFails(bob.doc(`users/${ALICE_UID}/presets/preset_weekday`).get());

  // Reject invalid status enum & ghost field
  await assertFails(
    alice.doc(`users/${ALICE_UID}/logs/2026-12-27_rtn_2`).set({
      userId: ALICE_UID,
      routineId: "rtn_2",
      routineTitle: "Bad",
      category: "WORK",
      dateIso: "2026-12-27",
      scheduledStartMinute: 510,
      scheduledEndMinute: 570,
      status: "INVALID_STATUS",
      partialPercent: 0,
      actualMinutes: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/presets/preset_ghost`).set({
      userId: ALICE_UID,
      name: "Ghost",
      description: "",
      iconKey: "WORK",
      blocksJson: "[]",
      activePreset: false,
      isAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

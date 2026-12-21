const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_123";
const BOB = "bob_456";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write Pilot collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauth.collection(`users/${ALICE}/tasks`).get());
  await assertFails(unauth.collection(`users/${ALICE}/macros`).get());
  await assertFails(
    unauth.doc(`users/${ALICE}/tasks/t1`).set({
      userId: ALICE,
      command: "Test",
      summary: "Test",
      stepsSummary: "",
      status: "RUNNING",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Owner can create, update, list, and delete tasks with valid Kotlin payload", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE}/tasks/task_1`).set({
      userId: ALICE,
      command: "Notlar aç ve selam yaz",
      summary: "Başlatıldı",
      stepsSummary: "",
      status: "RUNNING",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE}/tasks/task_1`).update({
      summary: "Tamamlandı",
      stepsSummary: "1. Notlar aç → 2. selam yaz",
      status: "SUCCESS",
      updatedAt: updated,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE}/tasks`).get());

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.doc(`users/${ALICE}/tasks/task_1`).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject extra @DocumentId 'id' or ghost field
  await assertFails(
    aliceDb.doc(`users/${ALICE}/tasks/task_2`).set({
      id: "task_2",
      userId: ALICE,
      command: "Bad",
      summary: "Bad",
      stepsSummary: "",
      status: "RUNNING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE}/tasks/task_3`).set({
      userId: ALICE,
      command: "Future",
      summary: "Future",
      stepsSummary: "",
      status: "RUNNING",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(aliceDb.doc(`users/${ALICE}/tasks/task_1`).delete());
});

test("Cross-user access is strictly denied for tasks, macros, and memories", async () => {
  const ts = new Date(Date.now() - 4000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${BOB}/macros/m1`).set({
      userId: BOB,
      name: "Bob Makro",
      triggerPhrase: "başlat",
      commandPrompt: "Spotify aç",
      iconName: "bolt",
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().doc(`users/${BOB}/memories/mem1`).set({
      userId: BOB,
      keyLabel: "Ev",
      valueText: "İstanbul",
      category: "Tercih",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  await assertFails(aliceDb.doc(`users/${BOB}/macros/m1`).get());
  await assertFails(aliceDb.doc(`users/${BOB}/macros/m1`).delete());
  await assertFails(aliceDb.doc(`users/${BOB}/memories/mem1`).get());
  await assertFails(aliceDb.collection(`users/${BOB}/memories`).get());
});

test("Owner can manage macros and memories cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE}/macros/macro_1`).set({
      userId: ALICE,
      name: "Not Al",
      triggerPhrase: "not al",
      commandPrompt: "Notlar uygulamasını aç ve selam yaz",
      iconName: "bolt",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE}/memories/mem_1`).set({
      userId: ALICE,
      keyLabel: "Annem",
      valueText: "Ayşe",
      category: "Kişi",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject invalid empty name
  await assertFails(
    aliceDb.doc(`users/${ALICE}/macros/macro_bad`).set({
      userId: ALICE,
      name: "",
      triggerPhrase: "bad",
      commandPrompt: "bad",
      iconName: "bolt",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

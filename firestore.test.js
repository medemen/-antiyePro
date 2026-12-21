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
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const past = (ms = 10000) => new Date(Date.now() - ms);

function sitePayload(ownerId = ALICE_UID, inviteCode = "AB12CD") {
  const ts = past();
  return {
    name: "Marmara Rezidans A Blok",
    location: "Kadıköy, İstanbul",
    clientName: "Marmara Yapı",
    status: "ACTIVE",
    totalBudget: 2500000,
    progressPercent: 35,
    ownerId,
    memberUids: [ownerId],
    inviteCode,
    createdAt: ts,
    updatedAt: ts,
  };
}

function invitePayload(siteId, ownerId = ALICE_UID) {
  return {
    siteId,
    ownerId,
    siteName: "Marmara Rezidans A Blok",
    active: true,
    createdAt: past(),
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write sites or subcollections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("sites").get());
  await assertFails(unauth.collection("sites").doc("site_1").set(sitePayload()));
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("site_invites").doc("AB12CD").get());
});

test("Users can only read/write their own profile", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = past();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ali Yılmaz",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      activeSiteId: "site_1",
      updatedAt: past(1000),
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: past(500),
    })
  );
});

test("Site creation, filtered listing, unfiltered denial, and invite-code join flow", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(alice.collection("sites").doc("site_1").set(sitePayload()));
  await assertSucceeds(
    alice.collection("site_invites").doc("AB12CD").set(invitePayload("site_1"))
  );

  // Filtered query matches Kotlin SiteRepository
  await assertSucceeds(
    alice.collection("sites").where("memberUids", "array-contains", ALICE_UID).get()
  );
  // Unfiltered list query MUST fail
  await assertFails(alice.collection("sites").get());
  // Invite list query MUST fail (no enumeration)
  await assertFails(bob.collection("site_invites").get());

  // Non-member cannot read site before joining
  await assertFails(bob.collection("sites").doc("site_1").get());

  // Bob looks up invite by exact code and joins site_1
  await assertSucceeds(bob.collection("site_invites").doc("AB12CD").get());
  await assertSucceeds(
    bob.collection("sites").doc("site_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: past(1000),
    })
  );
  await assertSucceeds(bob.collection("sites").doc("site_1").get());

  // Bob CANNOT edit site name/budget (owner only)
  await assertFails(
    bob.collection("sites").doc("site_1").update({
      name: "Hijacked",
      updatedAt: past(500),
    })
  );

  // Charlie cannot read Alice's site
  await assertFails(charlie.collection("sites").doc("site_1").get());

  // Reject future timestamp
  await assertFails(
    alice.collection("sites").doc("site_future").set({
      ...sitePayload(ALICE_UID, "ZZ99AA"),
      createdAt: new Date(Date.now() + 120000),
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Subcollection CRUD, ownership alignment, and cross-user denial", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = past();

  await assertSucceeds(alice.collection("sites").doc("site_1").set(sitePayload()));

  const taskRef = alice.collection("sites").doc("site_1").collection("tasks").doc("task_1");
  await assertSucceeds(
    taskRef.set({
      siteId: "site_1",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      title: "Temel demiri kontrolü",
      description: "B aksı kontrol edilecek",
      phase: "Kaba İnşaat",
      assigneeName: "Ahmet Usta",
      priority: "HIGH",
      status: "IN_PROGRESS",
      progress: 40,
      dueDateText: "2026-12-30",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    taskRef.update({
      status: "DONE",
      progress: 100,
      updatedAt: past(1000),
    })
  );

  // Reject immutable createdAt change
  await assertFails(
    taskRef.update({
      createdAt: past(500),
      updatedAt: past(500),
    })
  );

  // Reject @DocumentId `id` field inside map
  await assertFails(
    alice.collection("sites").doc("site_1").collection("tasks").doc("task_2").set({
      id: "task_2",
      siteId: "site_1",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      title: "Kötü görev",
      description: "",
      phase: "Kaba",
      assigneeName: "",
      priority: "LOW",
      status: "TODO",
      progress: 0,
      dueDateText: "2026-12-30",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered list query succeeds; unfiltered fails
  await assertSucceeds(
    alice
      .collection("sites")
      .doc("site_1")
      .collection("tasks")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(
    alice.collection("sites").doc("site_1").collection("tasks").get()
  );

  // Charlie cannot read or write tasks
  await assertFails(
    charlie.collection("sites").doc("site_1").collection("tasks").doc("task_1").get()
  );

  // Daily log, Safety issue, Worker, Attendance, Material, Expense
  await assertSucceeds(
    alice.collection("sites").doc("site_1").collection("daily_logs").doc("log_1").set({
      siteId: "site_1",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      dateKey: "2026-12-21",
      weather: "SUNNY",
      workerCount: 18,
      summary: "3. kat kolon betonu döküldü",
      notes: "Vibratör kontrolü yapıldı.",
      authorName: "Ali",
      authorId: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("sites").doc("site_1").collection("safety_issues").doc("iss_1").set({
      siteId: "site_1",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      title: "Korkuluk eksik",
      zone: "2. Kat Balkon",
      category: "SAFETY",
      severity: "CRITICAL",
      status: "OPEN",
      description: "Geçici korkuluk kurulmalı.",
      reportedByName: "Ali",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("sites").doc("site_1").collection("workers").doc("wrk_1").set({
      siteId: "site_1",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      fullName: "Mehmet Demir",
      role: "Usta",
      trade: "Kalıpçı",
      dailyRate: 2400,
      phone: "05320000000",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("sites").doc("site_1").collection("attendance").doc("wrk_1_2026-12-21").set({
      siteId: "site_1",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      workerId: "wrk_1",
      workerName: "Mehmet Demir",
      dateKey: "2026-12-21",
      status: "PRESENT",
      dailyWage: 2400,
      note: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("sites").doc("site_1").collection("materials").doc("mat_1").set({
      siteId: "site_1",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      name: "CEM II Çimento",
      category: "Bağlayıcı",
      unit: "Torba",
      quantity: 120,
      minThreshold: 50,
      unitCost: 195,
      lastMovementNote: "Depo girişi",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("sites").doc("site_1").collection("expenses").doc("exp_1").set({
      siteId: "site_1",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      title: "Hazır beton C30",
      category: "MATERIAL",
      amount: 85000,
      dateKey: "2026-12-21",
      vendor: "Akçansa",
      note: "30 m3",
      recordedByName: "Ali",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject negative/zero expense amount
  await assertFails(
    alice.collection("sites").doc("site_1").collection("expenses").doc("exp_bad").set({
      siteId: "site_1",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      title: "Geçersiz gider",
      category: "OTHER",
      amount: 0,
      dateKey: "2026-12-21",
      vendor: "",
      note: "",
      recordedByName: "Ali",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

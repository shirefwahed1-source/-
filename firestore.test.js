const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "lawyer_alice_1";
const BOB_UID = "lawyer_bob_2";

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

function baseCase(userId, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId,
    caseNumber: "2026/104",
    title: "دعوى تعويض عقد توريد",
    clientName: "شركة الأفق للتجارة",
    clientPhone: "01012345678",
    caseType: "COMMERCIAL",
    courtName: "المحكمة الاقتصادية بالقاهرة",
    opponentName: "شركة النيل الحديثة",
    assignedLawyer: "المستشار أحمد النصر",
    status: "OPEN",
    summary: "مطالبة مالية ناتجة عن الإخلال ببنود عقد التوريد.",
    nextHearingDate: "2026-12-29",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function baseConsultation(userId, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId,
    clientName: "محمود علي حسن",
    clientPhone: "01098765432",
    consultationType: "CONTRACT_REVIEW",
    lawyerName: "المستشار أحمد النصر",
    appointmentDate: "2026-12-28",
    appointmentTime: "11:30 ص",
    meetingMode: "IN_OFFICE",
    topic: "مراجعة عقد شراكة تجارية قبل التوقيع.",
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection(`users/${ALICE_UID}/cases`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/hearings`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/documents`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/consultations`).get());
  await assertFails(
    db.doc(`users/${ALICE_UID}/cases/case_1`).set(baseCase(ALICE_UID))
  );
  await assertFails(
    db.doc(`users/${ALICE_UID}/consultations/cons_1`).set(baseConsultation(ALICE_UID))
  );
});

test("Case CRUD, partial update, immutable fields, and archive lock", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const caseRef = db.doc(`users/${ALICE_UID}/cases/case_1`);

  // Create succeeds
  await assertSucceeds(caseRef.set(baseCase(ALICE_UID)));

  // Reject extra ghost field (including @DocumentId id)
  await assertFails(
    db.doc(`users/${ALICE_UID}/cases/case_2`).set(baseCase(ALICE_UID, { id: "case_2" }))
  );

  // Reject future timestamp
  await assertFails(
    db.doc(`users/${ALICE_UID}/cases/case_3`).set(
      baseCase(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // List succeeds for owner (including unfiltered subcollection list)
  await assertSucceeds(db.collection(`users/${ALICE_UID}/cases`).get());

  // Partial update succeeds
  await assertSucceeds(
    caseRef.update({
      status: "IN_HEARING",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot mutate createdAt
  await assertFails(
    caseRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Archive transitions cleanly then locks further updates
  await assertSucceeds(
    caseRef.update({
      status: "ARCHIVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    caseRef.update({
      title: "تعديل بعد الأرشفة",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Hearings and documents require existing parent case and enforce ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Orphan hearing rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/hearings/h_1`).set({
      userId: ALICE_UID,
      caseId: "nonexistent",
      caseTitle: "قضية غير موجودة",
      caseNumber: "1/2026",
      hearingDate: "2026-12-30",
      hearingTime: "09:30 ص",
      courtRoom: "الدائرة الأولى",
      status: "SCHEDULED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Create parent case first
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/cases/case_1`).set(baseCase(ALICE_UID))
  );

  // Hearing creation succeeds with existing parent
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/hearings/h_1`).set({
      userId: ALICE_UID,
      caseId: "case_1",
      caseTitle: "دعوى تعويض عقد توريد",
      caseNumber: "2026/104",
      hearingDate: "2026-12-30",
      hearingTime: "09:30 ص",
      courtRoom: "الدائرة الرابعة التجارية",
      notes: "تقديم المذكرة الختامية",
      status: "SCHEDULED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Document creation succeeds with existing parent
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/documents/d_1`).set({
      userId: ALICE_UID,
      caseId: "case_1",
      caseTitle: "دعوى تعويض عقد توريد",
      title: "صحيفة الدعوى الابتدائية",
      docType: "PLEADING",
      referenceCode: "DOC-104-01",
      notes: "نسخة مختومة من قلم الكتاب",
      addedDate: "2026-12-20",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user isolation enforced
  await assertFails(bobDb.doc(`users/${ALICE_UID}/cases/case_1`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/hearings/h_1`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/documents/d_1`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/cases`).get());
});

test("Consultations CRUD, status transitions, and cancel lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const consRef = aliceDb.doc(`users/${ALICE_UID}/consultations/c_1`);

  await assertSucceeds(consRef.set(baseConsultation(ALICE_UID)));

  // Reject invalid meeting mode
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/consultations/c_bad`).set(
      baseConsultation(ALICE_UID, { meetingMode: "INVALID" })
    )
  );

  // Confirm then cancel
  await assertSucceeds(
    consRef.update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    consRef.update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Locked after CANCELLED
  await assertFails(
    consRef.update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

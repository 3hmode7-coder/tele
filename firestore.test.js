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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function buildValidReportPayload(uid, createdDate, updatedDate) {
  return {
    userId: uid,
    targetUrl: "https://t.me/scam_crypto_vip/402",
    entityHandle: "@scam_crypto_vip",
    linkType: "MESSAGE_POST",
    violationCategory: "SCAM_FRAUD",
    severity: "HIGH",
    status: "SUBMITTED",
    evidenceNotes: "Promotes fake cryptocurrency doubling scheme and phishing links.",
    generatedStatement: "Formal report to Telegram Abuse Team regarding https://t.me/scam_crypto_vip/402 for SCAM_FRAUD.",
    submissionChannels: "IN_APP,BOT,EMAIL",
    reportCount: 1,
    createdAt: createdDate,
    updatedAt: updatedDate,
  };
}

function buildValidTemplatePayload(uid, createdDate, updatedDate) {
  return {
    userId: uid,
    title: "بلاغ انتحال شخصية رسمية",
    violationCategory: "IMPERSONATION",
    bodyText: "Hello Telegram Support, I am reporting {URL} ({HANDLE}) for impersonating an official entity.",
    targetEmail: "abuse@telegram.org",
    createdAt: createdDate,
    updatedAt: updatedDate,
  };
}

test("Unauthenticated user: cannot read or write reports or templates", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("reports").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reports")
      .doc("rep_1")
      .set(buildValidReportPayload(ALICE_UID, now, now))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("templates").get());
});

test("Authenticated owner: valid Kotlin create & partial update payloads for reports succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reports")
      .doc("rep_1")
      .set(buildValidReportPayload(ALICE_UID, created, created))
  );

  // Mirror ReportRepository partial status/escalation update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reports")
      .doc("rep_1")
      .update({
        status: "RESOLVED",
        reportCount: 2,
        submissionChannels: "IN_APP,BOT,EMAIL,WEB",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // List query on user-scoped subcollection succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").get()
  );
});

test("Authenticated owner: rejects extra @DocumentId 'id' field, ghost fields, or immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Extra 'id' field rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reports")
      .doc("rep_bad_id")
      .set({
        id: "rep_bad_id",
        ...buildValidReportPayload(ALICE_UID, created, created),
      })
  );

  // Future timestamp rejected
  const futureDate = new Date(Date.now() + 60000);
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reports")
      .doc("rep_future")
      .set(buildValidReportPayload(ALICE_UID, futureDate, futureDate))
  );

  // Valid initial document for update tests
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reports")
      .doc("rep_2")
      .set(buildValidReportPayload(ALICE_UID, created, created))
  );

  // Immutable targetUrl or createdAt modification rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reports")
      .doc("rep_2")
      .update({
        targetUrl: "https://t.me/different_channel",
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Cross-user isolation: Alice cannot read or modify Bob's reports or templates", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("reports")
      .doc("bob_rep")
      .set(buildValidReportPayload(BOB_UID, created, created));
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("templates")
      .doc("bob_tpl")
      .set(buildValidTemplatePayload(BOB_UID, created, created));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("reports").doc("bob_rep").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("reports").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("reports")
      .doc("bob_rep")
      .update({ status: "RESOLVED", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("templates").doc("bob_tpl").get()
  );
});

test("Authenticated owner: valid custom templates CRUD succeeds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("templates")
      .doc("tpl_1")
      .set(buildValidTemplatePayload(ALICE_UID, created, created))
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("templates")
      .doc("tpl_1")
      .update({
        title: "بلاغ انتحال محدّث",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("templates").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("templates").doc("tpl_1").delete()
  );
});

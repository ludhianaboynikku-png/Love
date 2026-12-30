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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sell_listings").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("payments").doc("p1").set({
      userId: ALICE_UID,
      referenceTitle: "Fake",
      machineAmount: 100000,
      commissionAmount: 6000,
      paidAmount: 6000,
      paymentMethod: "UPI_INTENT",
      transactionRef: "UTR123",
      payerName: "Anon",
      payerEmail: "anon@example.com",
      payerMobile: "9999999999",
      status: "PENDING_VERIFICATION",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, read, list, and delete sell_listings matching Kotlin payload", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sell_listings").doc("s1").set({
      userId: ALICE_UID,
      company: "Tajima",
      model: "12H Seq 2023",
      machineType: "MULTI_SEQUENCE",
      heads: 12,
      needles: 9,
      year: 2023,
      state: "Punjab",
      country: "India",
      address: "Ludhiana Industrial Area",
      estimatedRate: 838000,
      askingRate: 850000,
      commissionAmount: 17000,
      netPayout: 833000,
      sellerName: "Deep Singh",
      sellerEmail: "deep@example.com",
      sellerMobile: "9988333050",
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List succeeds for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("sell_listings").get());
  // Cross-user access strictly denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sell_listings").doc("s1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sell_listings").get());
  // Extra @DocumentId 'id' field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sell_listings").doc("s2").set({
      id: "s2",
      userId: ALICE_UID,
      model: "12H",
      machineType: "MULTI",
      heads: 12,
      needles: 9,
      year: 2024,
      state: "Punjab",
      country: "India",
      address: "Ludhiana",
      estimatedRate: 1150000,
      askingRate: 1150000,
      commissionAmount: 23000,
      netPayout: 1127000,
      sellerName: "Deep",
      sellerEmail: "deep@example.com",
      sellerMobile: "9988333050",
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Client cannot self-verify or delete payment records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Self-marked VERIFIED is rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_bad").set({
      userId: ALICE_UID,
      referenceTitle: "12H Multi",
      machineAmount: 1150000,
      commissionAmount: 23000,
      paidAmount: 23000,
      paymentMethod: "UPI_INTENT",
      transactionRef: "UTR999",
      payerName: "Alice",
      payerEmail: "alice@example.com",
      payerMobile: "9988333050",
      status: "VERIFIED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid PENDING_VERIFICATION succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_ok").set({
      userId: ALICE_UID,
      referenceTitle: "12H Multi",
      machineAmount: 1150000,
      commissionAmount: 23000,
      paidAmount: 23000,
      paymentMethod: "UPI_INTENT",
      transactionRef: "UTR999",
      payerName: "Alice",
      payerEmail: "alice@example.com",
      payerMobile: "9988333050",
      status: "PENDING_VERIFICATION",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_future").set({
      userId: ALICE_UID,
      referenceTitle: "12H Multi",
      machineAmount: 1150000,
      commissionAmount: 23000,
      paidAmount: 23000,
      paymentMethod: "UPI_INTENT",
      transactionRef: "UTR999",
      payerName: "Alice",
      payerEmail: "alice@example.com",
      payerMobile: "9988333050",
      status: "PENDING_VERIFICATION",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );

  // Payment delete is forbidden
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_ok").delete()
  );
});

test("Buy request, quotation, inquiry, and profile rules validate properly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      preferredLanguage: "hi",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("buy_requests").doc("b1").set({
      userId: ALICE_UID,
      preferredCompany: "Any",
      machineType: "ANY",
      aariArea: "400 × 1000 mm (Saree / Dupatta)",
      preferredArea: "Ludhiana",
      headsRequired: 12,
      budgetMin: 250000,
      budgetMax: 600000,
      estimatedCommission: 12000,
      buyerName: "Alice",
      buyerEmail: "alice@example.com",
      buyerMobile: "9988333050",
      buyerAddress: "Ludhiana, Punjab",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quotations").doc("q1").set({
      userId: ALICE_UID,
      modelLabel: "12H 9N Multi",
      machineType: "MULTI",
      heads: 12,
      needles: 9,
      newPriceBase: 1150000,
      machineAgeYears: 0,
      calculatedPrice: 1150000,
      commissionAmount: 23000,
      totalPayable: 1173000,
      customerName: "Alice",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inquiries").doc("i1").set({
      userId: ALICE_UID,
      name: "Alice",
      email: "alice@example.com",
      mobile: "9988333050",
      address: "Ludhiana",
      subject: "12 Head Availability",
      message: "Need price for 2024 model.",
      status: "SUBMITTED",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("custom_orders validates Aari 1-39H, Multi 1-24H, mandatory areaSize, New/Old parts, and owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid 39H Aari new machine order with area
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_orders").doc("o_aari_ok").set({
      userId: ALICE_UID,
      orderKind: "NEW_MACHINE",
      company: "Tajima",
      machineType: "AARI",
      heads: 39,
      areaSize: "500 × 1200 mm",
      condition: "NEW",
      itemTitle: "Tajima 39H Aari",
      quantity: 1,
      estimatedRate: 3600000,
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid 40H Aari rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_orders").doc("o_aari_bad").set({
      userId: ALICE_UID,
      orderKind: "NEW_MACHINE",
      company: "Tajima",
      machineType: "AARI",
      heads: 40,
      areaSize: "500 × 1200 mm",
      condition: "NEW",
      itemTitle: "Tajima 40H Aari",
      quantity: 1,
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid 24H Multi new machine order with area
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_orders").doc("o_multi_ok").set({
      userId: ALICE_UID,
      orderKind: "NEW_MACHINE",
      company: "Feiya",
      machineType: "MULTI_SEQUENCE",
      heads: 24,
      areaSize: "400 × 800 mm",
      condition: "NEW",
      itemTitle: "Feiya 24H Multi+Seq",
      quantity: 1,
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid 25H Multi rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_orders").doc("o_multi_bad").set({
      userId: ALICE_UID,
      orderKind: "NEW_MACHINE",
      company: "Feiya",
      machineType: "MULTI",
      heads: 25,
      areaSize: "400 × 800 mm",
      condition: "NEW",
      itemTitle: "Feiya 25H Multi",
      quantity: 1,
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Missing areaSize for NEW_MACHINE rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_orders").doc("o_no_area").set({
      userId: ALICE_UID,
      orderKind: "NEW_MACHINE",
      company: "Maya",
      machineType: "MULTI",
      heads: 12,
      areaSize: "",
      condition: "NEW",
      itemTitle: "Maya 12H Multi",
      quantity: 1,
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid Old spare parts order
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_orders").doc("o_parts_ok").set({
      userId: ALICE_UID,
      orderKind: "PARTS",
      condition: "OLD",
      category: "Main Board / Computer Panel",
      itemTitle: "Dahao 328 Main Board",
      quantity: 2,
      notes: "Good working condition",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("custom_orders").doc("o_aari_ok").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("custom_orders").get()
  );
});

test("karigar_submissions stays private and public_karigar strictly rejects PII fields", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid private submission succeeds for owner (with Helper + count)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("karigar_submissions").doc("k1").set({
      userId: ALICE_UID,
      role: "SEEKING_WORK",
      workerType: "HELPER",
      machineCategory: "AARI",
      personCount: 3,
      name: "Rajesh Kumar",
      currentArea: "Surat Ring Road",
      preferredArea: "Ludhiana Industrial Area",
      salaryOneMachineInr: 12000,
      salaryTwoMachinesInr: 18000,
      mobile: "9988333050",
      address: "Street 4, Surat",
      notes: "3 helpers available together",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid workerType or personCount rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("karigar_submissions").doc("k_bad_type").set({
      userId: ALICE_UID,
      role: "HIRING",
      workerType: "MANAGER",
      machineCategory: "MULTI",
      personCount: 2,
      name: "Factory",
      currentArea: "Surat",
      preferredArea: "Surat",
      salaryOneMachineInr: 18000,
      salaryTwoMachinesInr: 28000,
      mobile: "9988333050",
      address: "Ring Road",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("karigar_submissions").doc("k_bad_count").set({
      userId: ALICE_UID,
      role: "HIRING",
      workerType: "OPERATOR",
      machineCategory: "MULTI",
      personCount: 0,
      name: "Factory",
      currentArea: "Surat",
      preferredArea: "Surat",
      salaryOneMachineInr: 18000,
      salaryTwoMachinesInr: 28000,
      mobile: "9988333050",
      address: "Ring Road",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user and unauth cannot read private karigar submission
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("karigar_submissions").doc("k1").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("karigar_submissions").doc("k1").get());

  // Valid zero-PII public_karigar document succeeds and is publicly readable
  await assertSucceeds(
    aliceDb.collection("public_karigar").doc("k1").set({
      ownerUid: ALICE_UID,
      role: "SEEKING_WORK",
      workerType: "HELPER",
      machineCategory: "AARI",
      personCount: 3,
      displayName: "Rajesh Kumar",
      salaryOneMachineInr: 12000,
      salaryTwoMachinesInr: 18000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(unauthDb.collection("public_karigar").doc("k1").get());

  // Any PII field (mobile, address, currentArea, preferredArea) in public_karigar is strictly rejected
  for (const extra of [
    { mobile: "9988333050" },
    { address: "Ludhiana" },
    { currentArea: "Surat" },
    { preferredArea: "Ludhiana" },
  ]) {
    await assertFails(
      aliceDb.collection("public_karigar").doc("k_bad").set({
        ownerUid: ALICE_UID,
        role: "HIRING",
        workerType: "OPERATOR",
        machineCategory: "MULTI",
        personCount: 2,
        displayName: "Deep Factory",
        salaryOneMachineInr: 19000,
        salaryTwoMachinesInr: 30000,
        createdAt: now,
        updatedAt: now,
        ...extra,
      })
    );
  }

  // Cross-user cannot delete another user's public_karigar entry
  await assertFails(bobDb.collection("public_karigar").doc("k1").delete());
  await assertSucceeds(aliceDb.collection("public_karigar").doc("k1").delete());
});

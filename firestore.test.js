const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_A = "admin_alpha_1";
const ADMIN_B = "admin_beta_2";
const BOOTSTRAP_EMAIL = "jobcenSaurabhkumar14r@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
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

test("Unauthenticated users cannot read or write any workspace collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate();

  await assertFails(unauthDb.collection(`users/${ADMIN_A}/bookings`).get());
  await assertFails(unauthDb.collection(`users/${ADMIN_A}/services`).get());
  await assertFails(unauthDb.collection(`users/${ADMIN_A}/providers`).get());
  await assertFails(unauthDb.collection(`users/${ADMIN_A}/commissionLedger`).get());
  await assertFails(
    unauthDb.doc(`users/${ADMIN_A}/services/svc_1`).set({
      title: "Residential Cleaning",
      category: "RESIDENTIAL",
      description: "Standard rooftop cleaning",
      active: true,
      quoteRequired: false,
      baseCharge: 200,
      perPanelCharge: 30,
      perKwCharge: 0,
      extraAccessCharge: 50,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Owner can manage services, providers, bookings, settings, and support tickets with Kotlin-aligned payloads", async () => {
  const db = testEnv.authenticatedContext(ADMIN_A).firestore();
  const ts = pastDate(5000);
  const ts2 = pastDate(1000);

  // Admin profile
  await assertSucceeds(
    db.doc(`users/${ADMIN_A}`).set({
      uid: ADMIN_A,
      name: "Saurabh Admin",
      email: "saurabh@example.com",
      preferredLanguage: "EN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Settings
  await assertSucceeds(
    db.doc(`users/${ADMIN_A}/config/admin_settings`).set({
      cashEnabled: true,
      commissionBasis: "SUBTOTAL",
      adminPercent: 40,
      providerPercent: 60,
      taxPercent: 18,
      gatewayFeePercent: 2,
      preferredLanguage: "EN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Service Catalog
  await assertSucceeds(
    db.doc(`users/${ADMIN_A}/services/svc_res`).set({
      title: "Residential Solar Cleaning",
      category: "RESIDENTIAL",
      description: "Soft brush and deionized water panel cleaning",
      active: true,
      quoteRequired: false,
      baseCharge: 200,
      perPanelCharge: 30,
      perKwCharge: 0,
      extraAccessCharge: 100,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    db.doc(`users/${ADMIN_A}/services/svc_res`).update({
      baseCharge: 250,
      active: true,
      updatedAt: ts2,
    })
  );

  // Provider
  await assertSucceeds(
    db.doc(`users/${ADMIN_A}/providers/prov_1`).set({
      name: "Ramesh Verma",
      phone: "+91 9876543210",
      serviceAreas: "Lucknow, Gomti Nagar",
      active: true,
      verificationStatus: "PENDING",
      payoutDetailsReference: "ramesh@upi",
      rating: 4.8,
      completedJobs: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    db.doc(`users/${ADMIN_A}/providers/prov_1`).update({
      verificationStatus: "VERIFIED",
      updatedAt: ts2,
    })
  );

  // Booking create + update
  await assertSucceeds(
    db.doc(`users/${ADMIN_A}/bookings/bk_1`).set({
      bookingCode: "VX12345",
      customerName: "Ankit Sharma",
      customerPhone: "+91 9988776655",
      serviceId: "svc_res",
      serviceTitle: "Residential Solar Cleaning",
      serviceCategory: "RESIDENTIAL",
      panelCount: 10,
      capacityKw: 5.0,
      roofType: "Flat Concrete Roof",
      address: "Sector 4, Gomti Nagar, Lucknow",
      slotDate: "18 Dec 2026",
      slotTime: "10:00 AM - 12:00 PM",
      subtotal: 500,
      discount: 0,
      tax: 0,
      gatewayFee: 0,
      totalAmount: 500,
      paymentMethod: "UPI",
      paymentStatus: "PENDING",
      paymentReference: "",
      status: "PENDING_CONFIRMATION",
      providerId: "",
      providerName: "",
      ledgerCreated: false,
      notes: "2nd floor terrace",
      refundReason: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    db.doc(`users/${ADMIN_A}/bookings/bk_1`).update({
      providerId: "prov_1",
      providerName: "Ramesh Verma",
      status: "COMPLETED",
      paymentStatus: "VERIFIED",
      paymentReference: "UPI-REF-88412",
      ledgerCreated: true,
      updatedAt: ts2,
    })
  );

  // Support ticket
  await assertSucceeds(
    db.doc(`users/${ADMIN_A}/supportTickets/tkt_1`).set({
      customerName: "Ankit Sharma",
      customerPhone: "+91 9988776655",
      bookingCode: "VX12345",
      category: "LATE_ARRIVAL",
      message: "Provider arrived 20 minutes late",
      status: "OPEN",
      adminReply: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // List queries match Kotlin repositories
  await assertSucceeds(db.collection(`users/${ADMIN_A}/services`).get());
  await assertSucceeds(db.collection(`users/${ADMIN_A}/providers`).get());
  await assertSucceeds(db.collection(`users/${ADMIN_A}/bookings`).get());
  await assertSucceeds(db.collection(`users/${ADMIN_A}/commissionLedger`).get());
  await assertSucceeds(db.collection(`users/${ADMIN_A}/supportTickets`).get());
});

test("Commission ledger enforces financial immutability and blocks deletion", async () => {
  const db = testEnv.authenticatedContext(ADMIN_A).firestore();
  const ts = pastDate(5000);
  const ts2 = pastDate(1000);

  await assertSucceeds(
    db.doc(`users/${ADMIN_A}/commissionLedger/led_1`).set({
      bookingId: "bk_1",
      bookingCode: "VX12345",
      providerId: "prov_1",
      providerName: "Ramesh Verma",
      grossBasis: 500,
      admin40: 200,
      provider60: 300,
      gatewayFee: 10,
      tax: 0,
      refundAmount: 0,
      payoutState: "PENDING",
      payoutReference: "",
      adjustmentEntry: false,
      adjustmentOf: "",
      reason: "Completed booking commission",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Allowed payout workflow transition: PENDING -> APPROVED -> PAID
  await assertSucceeds(
    db.doc(`users/${ADMIN_A}/commissionLedger/led_1`).update({
      payoutState: "APPROVED",
      updatedAt: ts2,
    })
  );
  await assertSucceeds(
    db.doc(`users/${ADMIN_A}/commissionLedger/led_1`).update({
      payoutState: "PAID",
      payoutReference: "UTR998877665",
      payoutTimestamp: ts2,
      updatedAt: ts2,
    })
  );

  // Forbidden: silently mutating historical admin40/provider60 amounts
  await assertFails(
    db.doc(`users/${ADMIN_A}/commissionLedger/led_1`).update({
      admin40: 450,
      provider60: 50,
      updatedAt: ts2,
    })
  );

  // Forbidden: deleting historical ledger entries
  await assertFails(db.doc(`users/${ADMIN_A}/commissionLedger/led_1`).delete());
});

test("Cross-user isolation, ghost fields, future timestamps, and unverified email spoofing are rejected", async () => {
  const ts = pastDate(5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${ADMIN_A}/providers/prov_secret`).set({
      name: "Private Provider",
      phone: "+91 9000011111",
      serviceAreas: "Delhi",
      active: true,
      verificationStatus: "VERIFIED",
      payoutDetailsReference: "bank-secret",
      rating: 5,
      completedJobs: 10,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Admin B cannot read/write Admin A's data
  const otherDb = testEnv.authenticatedContext(ADMIN_B).firestore();
  await assertFails(otherDb.doc(`users/${ADMIN_A}/providers/prov_secret`).get());
  await assertFails(otherDb.collection(`users/${ADMIN_A}/providers`).get());
  await assertFails(
    otherDb.doc(`users/${ADMIN_A}/providers/prov_secret`).update({
      name: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );

  // Email spoofing test: matching admin email with email_verified = false MUST FAIL
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", { email: BOOTSTRAP_EMAIL, email_verified: false })
    .firestore();
  await assertFails(spoofDb.doc(`users/${ADMIN_A}/providers/prov_secret`).get());
  await assertFails(spoofDb.collection(`users/${ADMIN_A}/providers`).get());

  // Verified bootstrap admin succeeds
  const verifiedAdminDb = testEnv
    .authenticatedContext("bootstrap_uid", { email: BOOTSTRAP_EMAIL, email_verified: true })
    .firestore();
  await assertSucceeds(verifiedAdminDb.doc(`users/${ADMIN_A}/providers/prov_secret`).get());

  // Shadow update / ghost field & future timestamp rejected
  const ownerDb = testEnv.authenticatedContext(ADMIN_A).firestore();
  await assertFails(
    ownerDb.doc(`users/${ADMIN_A}/services/svc_ghost`).set({
      id: "svc_ghost", // forbidden @DocumentId field in body
      title: "Ghost",
      category: "RESIDENTIAL",
      description: "Test",
      active: true,
      quoteRequired: false,
      baseCharge: 100,
      perPanelCharge: 10,
      perKwCharge: 0,
      extraAccessCharge: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    ownerDb.doc(`users/${ADMIN_A}/services/svc_future`).set({
      title: "Future Service",
      category: "RESIDENTIAL",
      description: "Tampered timestamp",
      active: true,
      quoteRequired: false,
      baseCharge: 100,
      perPanelCharge: 10,
      perKwCharge: 0,
      extraAccessCharge: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

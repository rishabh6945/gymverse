const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const SUPER_ADMIN_EMAIL = "ry6615258@gmail.com";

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

test("Unauthenticated users are blocked from all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("tenants").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Anon",
      activeRole: "CUSTOMER",
      darkThemeEnabled: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile & subcollections enforce strict ownership and Kotlin payload parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aarav Sharma",
      email: "aarav@gymverse.in",
      activeTenantId: "tenant_aurelia",
      activeBranchId: "branch_blr",
      activeRole: "CUSTOMER",
      darkThemeEnabled: true,
      dailyWaterGoalMl: 3000,
      dailyCalorieGoal: 2200,
      dailyProteinGoalG: 150,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeRole: "GYM_OWNER",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read/write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastDate(500),
    })
  );

  // Ghost field & @DocumentId 'id' rejection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("fitnessLogs").doc("log_1").set({
      id: "log_1",
      userId: ALICE_UID,
      logType: "WORKOUT",
      title: "Deadlift",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fitnessLogs").doc("log_1").set({
      userId: ALICE_UID,
      logType: "WORKOUT",
      title: "Deadlift",
      sets: 4,
      reps: 6,
      weightKg: 120.5,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fitnessLogs").get()
  );
});

test("Multi-tenant isolation prevents Gym B from accessing Gym A data and enforces ownerUid filter", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  // Alice creates Tenant A
  await assertSucceeds(
    aliceDb.collection("tenants").doc("tenant_a").set({
      ownerUid: ALICE_UID,
      name: "Aurelia Iron Studio",
      tagline: "Architectural Strength",
      city: "Bengaluru",
      timezone: "Asia/Kolkata",
      currency: "INR",
      gstin: "29AABCU9603R1ZM",
      saasPlanTier: "GROWTH",
      status: "ACTIVE",
      branchLimit: 5,
      memberLimit: 1000,
      monthlyRevenueInr: 425000,
      activeMemberCount: 184,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice creates a branch, plan, and member record inside Tenant A
  await assertSucceeds(
    aliceDb.collection("tenants").doc("tenant_a").collection("branches").doc("branch_1").set({
      tenantId: "tenant_a",
      ownerUid: ALICE_UID,
      name: "Indiranagar Flagship",
      address: "100 Feet Road, Indiranagar",
      city: "Bengaluru",
      openingHours: "05:30 - 22:30 IST",
      capacity: 120,
      activeCheckIns: 38,
      managerName: "Rohan Verma",
      latitude: 12.9784,
      longitude: 77.6408,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("tenants").doc("tenant_a").collection("plans").doc("plan_1").set({
      tenantId: "tenant_a",
      ownerUid: ALICE_UID,
      name: "Copper Annual Elite",
      tier: "ANNUAL",
      description: "All-branch access + recovery zone",
      priceInr: 24999,
      gstPercent: 18,
      durationDays: 365,
      freezeDaysAllowed: 30,
      multiBranchAccess: true,
      ptSessionsIncluded: 4,
      guestPasses: 6,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice filtered list queries succeed
  await assertSucceeds(aliceDb.collection("tenants").where("ownerUid", "==", ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("tenants").doc("tenant_a").collection("branches").where("ownerUid", "==", ALICE_UID).get()
  );

  // Unfiltered top-level list query fails for ordinary user
  await assertFails(aliceDb.collection("tenants").get());

  // Bob (Gym B) cannot read, list, create, update, or delete Alice's Tenant A or its branches/plans
  await assertFails(bobDb.collection("tenants").doc("tenant_a").get());
  await assertFails(bobDb.collection("tenants").where("ownerUid", "==", ALICE_UID).get());
  await assertFails(
    bobDb.collection("tenants").doc("tenant_a").collection("branches").doc("branch_1").get()
  );
  await assertFails(
    bobDb.collection("tenants").doc("tenant_a").collection("branches").doc("branch_hack").set({
      tenantId: "tenant_a",
      ownerUid: BOB_UID,
      name: "Hijack Branch",
      address: "Elsewhere",
      city: "Delhi",
      openingHours: "06:00 - 21:00",
      capacity: 50,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("tenants").doc("tenant_a").update({
      status: "SUSPENDED",
      updatedAt: pastDate(500),
    })
  );
});

test("Payments and audit logs enforce immutability and terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(8000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_1").set({
      userId: ALICE_UID,
      tenantId: "tenant_a",
      tenantName: "Aurelia Iron Studio",
      razorpayOrderId: "order_rzp_1001",
      razorpayPaymentId: "pay_rzp_2001",
      purpose: "Copper Annual Elite",
      method: "UPI",
      baseAmountInr: 24999,
      discountInr: 0,
      gstInr: 4500,
      totalAmountInr: 29499,
      status: "VERIFIED",
      invoiceNumber: "INV-2026-1001",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot tamper with totalAmountInr or delete financial record
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_1").update({
      totalAmountInr: 1,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_1").delete()
  );

  // Valid refund transition succeeds, then subsequent update is locked
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_1").update({
      status: "REFUNDED",
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_1").update({
      status: "VERIFIED",
      updatedAt: pastDate(200),
    })
  );
});

test("Super Admin requires verified email; unverified spoofing fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("tenants").doc("tenant_a").set({
      ownerUid: ALICE_UID,
      name: "Aurelia Iron Studio",
      city: "Bengaluru",
      timezone: "Asia/Kolkata",
      currency: "INR",
      saasPlanTier: "STARTER",
      status: "ACTIVE",
      branchLimit: 2,
      memberLimit: 300,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Spoofed email with email_verified = false must FAIL
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: SUPER_ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofedAdminDb.collection("tenants").get());
  await assertFails(spoofedAdminDb.collection("tenants").doc("tenant_a").get());

  // Verified Super Admin email succeeds
  const realAdminDb = testEnv.authenticatedContext("admin_uid", {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(realAdminDb.collection("tenants").get());
  await assertSucceeds(
    realAdminDb.collection("tenants").doc("tenant_a").update({
      status: "SUSPENDED",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    realAdminDb.collection("tenants").doc("tenant_a").collection("auditLogs").doc("audit_admin_1").set({
      tenantId: "tenant_a",
      ownerUid: ALICE_UID,
      actorUid: "admin_uid",
      actorRole: "SUPER_ADMIN",
      action: "TENANT_SAAS_UPDATED",
      summary: "Suspended tenant for billing check.",
      createdAt: pastDate(400),
    })
  );
});

test("Kotlin-parity subcollections: sessions, staff, members, memberships, attendance, bookings, supportTickets", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(8000);

  // Setup tenant
  await assertSucceeds(
    aliceDb.collection("tenants").doc("tenant_a").set({
      ownerUid: ALICE_UID,
      name: "Aurelia Iron Studio",
      city: "Bengaluru",
      timezone: "Asia/Kolkata",
      currency: "INR",
      saasPlanTier: "ENTERPRISE",
      status: "ACTIVE",
      branchLimit: 10,
      memberLimit: 2500,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Sessions, Staff, Members, AuditLogs
  await assertSucceeds(
    aliceDb.collection("tenants").doc("tenant_a").collection("sessions").doc("sess_1").set({
      tenantId: "tenant_a",
      ownerUid: ALICE_UID,
      branchId: "branch_1",
      branchName: "Indiranagar Flagship",
      title: "Metabolic Copper HIIT",
      category: "HIIT",
      trainerName: "Vikramaditya Rao",
      trainerSpecialty: "CSCS Strength",
      scheduleLabel: "Today • 07:00 PM IST",
      slotKey: "2026_12_06_1900_hiit",
      durationMinutes: 45,
      capacity: 18,
      bookedCount: 14,
      priceInr: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("tenants").doc("tenant_a").collection("staff").doc("staff_1").set({
      tenantId: "tenant_a",
      ownerUid: ALICE_UID,
      fullName: "Vikramaditya Rao",
      roleTitle: "TRAINER",
      branchId: "branch_1",
      branchName: "Indiranagar Flagship",
      specialty: "Hypertrophy",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("tenants").doc("tenant_a").collection("members").doc("mem_1").set({
      tenantId: "tenant_a",
      ownerUid: ALICE_UID,
      fullName: "Siddharth Nair",
      phoneMasked: "+91 98*** **402",
      branchId: "branch_1",
      branchName: "Indiranagar Flagship",
      planName: "Aurelia Annual Elite",
      status: "ACTIVE",
      totalPaidInr: 29499,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("tenants").doc("tenant_a").collection("auditLogs").doc("audit_1").set({
      tenantId: "tenant_a",
      ownerUid: ALICE_UID,
      actorUid: ALICE_UID,
      actorRole: "GYM_OWNER",
      action: "TENANT_CREATED",
      summary: "Created Aurelia Iron Studio",
      createdAt: ts,
    })
  );
  // Audit logs are immutable
  await assertFails(
    aliceDb.collection("tenants").doc("tenant_a").collection("auditLogs").doc("audit_1").update({
      summary: "Tampered",
    })
  );

  // User memberships, attendance, bookings, supportTickets
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memberships").doc("m_1").set({
      userId: ALICE_UID,
      tenantId: "tenant_a",
      tenantName: "Aurelia Iron Studio",
      planId: "plan_1",
      planName: "Copper Quarterly",
      tier: "QUARTERLY",
      homeBranchId: "branch_1",
      homeBranchName: "Indiranagar Flagship",
      multiBranchAccess: false,
      status: "ACTIVE",
      pricePaidInr: 10619,
      freezeDaysRemaining: 10,
      startEpochMillis: 1700000000000,
      endEpochMillis: 1708000000000,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("attendance").doc("att_1").set({
      userId: ALICE_UID,
      tenantId: "tenant_a",
      branchId: "branch_1",
      branchName: "Indiranagar Flagship",
      tokenNonce: "AB12CD34EF56",
      windowEpoch: 58000000,
      method: "QR_PASS",
      status: "CHECKED_IN",
      checkedInEpochMillis: 1765000000000,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookings").doc("book_1").set({
      userId: ALICE_UID,
      tenantId: "tenant_a",
      branchId: "branch_1",
      branchName: "Indiranagar Flagship",
      sessionId: "sess_1",
      sessionTitle: "Metabolic Copper HIIT",
      trainerName: "Vikramaditya Rao",
      category: "HIIT",
      scheduleLabel: "Today • 07:00 PM IST",
      slotKey: "2026_12_06_1900_hiit",
      status: "CONFIRMED",
      priceInr: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("supportTickets").doc("tkt_1").set({
      userId: ALICE_UID,
      tenantId: "tenant_a",
      category: "REVIEW",
      title: "Great equipment",
      message: "Clean Olympic platforms and attentive trainers.",
      rating: 5,
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user isolation on subcollections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("memberships").get());
  await assertFails(bobDb.collection("tenants").doc("tenant_a").collection("members").get());
});


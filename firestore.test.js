const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const ADMIN_UID = "admin_uid_3";
const ADMIN_EMAIL = "raghavabalaji2007@gmail.com";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("shops").where("verified", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("orders").get());
});

test("User profile creation, update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_chennai",
      fullName: "Alice R",
      email: "alice@example.com",
      emailVerified: true,
      phoneVerified: false,
      preferredLanguage: "en",
      subscriptionPlan: "FREE",
      acceptedTerms: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial language update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "ta",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read or overwrite Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ preferredLanguage: "en" }));

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("PrintOrder lifecycle, terminal state locking, and 30-min deletion audit log", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  const validOrder = {
    userId: ALICE_UID,
    orderNumber: "PG-4821",
    shopId: "pilot_ramapuram_balaji",
    shopName: "Sri Balaji Digital Xerox & Prints",
    shopArea: "Ramapuram",
    status: "ORDER_RECEIVED",
    paymentStatus: "CONFIRMED",
    paymentMethod: "UPI",
    paymentRef: "RZP_812345",
    documentName: "Thesis_Final.pdf",
    documentFormat: "PDF",
    documentSizeKb: 1420,
    pageCount: 24,
    copies: 2,
    colorMode: "BW",
    paperSize: "A4",
    duplex: true,
    orientation: "PORTRAIT",
    bindingType: "SPIRAL",
    lamination: false,
    subtotalInr: 55.2,
    finishingInr: 60.0,
    discountInr: 0.0,
    platformFeeInr: 3.0,
    gstInr: 5.91,
    totalInr: 124.11,
    estimatedReadyMinutes: 11,
    pickupTokenHash: "a1b2c3d4e5f60718293a",
    pickupOtp: "482910",
    pickupTokenUsed: false,
    documentDeleted: false,
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").set(validOrder)
  );

  // @DocumentId "id" key must be rejected if sent
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_2").set({
      ...validOrder,
      id: "order_2",
    })
  );

  // Bob cannot list or read Alice's orders
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("orders").get());

  // Progress order through ready -> collected
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").update({
      status: "READY_FOR_PICKUP",
      rackLabel: "Rack A • A1",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").update({
      status: "COLLECTED",
      pickupTokenUsed: true,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Terminal state lock: cannot revert COLLECTED back to ORDER_RECEIVED
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").update({
      status: "ORDER_RECEIVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Can mark documentDeleted = true and write deletion audit log
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").update({
      documentDeleted: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("deletion_logs").doc("log_1").set({
      userId: ALICE_UID,
      orderId: "order_1",
      orderNumber: "PG-4821",
      documentHash: "deadbeef12345678",
      policyReason: "30-min post-collection auto-purge",
      createdAt: new Date(Date.now() - 300),
    })
  );
});

test("Shops discovery, unverified merchant registration, and admin email_verified spoofing guard", async () => {
  const merchantDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext(BOB_UID, { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  const newShop = {
    ownerUserId: ALICE_UID,
    name: "Ramapuram Express Prints",
    area: "Ramapuram",
    city: "Chennai",
    address: "12 Bharathi Salai, Ramapuram, Chennai",
    pincode: "600089",
    latitude: 13.032,
    longitude: 80.181,
    rating: 4.5,
    reviewCount: 0,
    openStatus: "OPEN",
    workingHours: "08:00 AM - 09:00 PM",
    estimatedPrepMinutes: 10,
    bwPricePerSide: 1.5,
    colorPricePerSide: 8.0,
    spiralBindingPrice: 35.0,
    laminationPrice: 25.0,
    supportedServices: ["BW_PRINT", "COLOR_PRINT"],
    supportedSizes: ["A4", "A3"],
    supportsDuplex: true,
    verified: false,
    dailyCapacitySides: 4000,
    usedCapacitySides: 0,
    imageKey: "ramapuram",
    createdAt: now,
    updatedAt: now,
  };

  // Merchant cannot self-verify
  await assertFails(
    merchantDb.collection("shops").doc("shop_1").set({ ...newShop, verified: true })
  );

  // Merchant can register unverified shop
  await assertSucceeds(merchantDb.collection("shops").doc("shop_1").set(newShop));

  // Unfiltered query on /shops rejected; filtered query by ownerUserId or verified succeeds
  await assertFails(merchantDb.collection("shops").get());
  await assertSucceeds(merchantDb.collection("shops").where("ownerUserId", "==", ALICE_UID).get());
  await assertSucceeds(merchantDb.collection("shops").where("verified", "==", true).get());

  // Spoofed admin (email_verified: false) cannot verify shop
  await assertFails(
    spoofedAdminDb.collection("shops").doc("shop_1").update({
      verified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Real verified admin approves shop
  await assertSucceeds(
    realAdminDb.collection("shops").doc("shop_1").update({
      verified: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

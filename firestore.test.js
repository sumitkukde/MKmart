const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_shop_uid_123";
const BOB_UID = "bob_shop_uid_456";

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

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

test("Unauthenticated user cannot read or write any shop data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection(`users/${ALICE_UID}/products`).get());
  await assertFails(db.doc(`users/${ALICE_UID}/store_profile/main`).get());
  await assertFails(
    db.doc(`users/${ALICE_UID}/products/p1`).set({
      userId: ALICE_UID,
      name: "Unauthorized Atta",
      category: "Grains & Staples",
      mrp: 495,
      sellPrice: 429,
      wholesaleCost: 385,
      stock: 5,
      minStock: 10,
      gstRate: 5,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("StoreProfile: owner create, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(15000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/store_profile/main`).set({
      userId: ALICE_UID,
      storeName: "MKmart Nagpur",
      tagline: "Everyday Smart Savings",
      ownerName: "Sumit Kukde",
      phoneNumber: "9876543210",
      addressLine1: "Shop 12, Sitabuldi Main Road",
      cityPincode: "Nagpur, Maharashtra - 440012",
      gstin: "27AABCM1234F1Z5",
      upiId: "mkmart@upi",
      openHours: "8:00 AM - 10:00 PM",
      receiptFooter: "Thank you for visiting!",
      setupCompleted: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update preserving createdAt
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/store_profile/main`).update({
      addressLine1: "Shop 14, Dharampeth Square",
      updatedAt: pastDate(1000),
    })
  );

  // Reject cross-user read & write
  await assertFails(bobDb.doc(`users/${ALICE_UID}/store_profile/main`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/store_profile/main`).update({
      storeName: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/store_profile/main`).update({
      storeName: "Future Shop",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Products: Kotlin create, update, list, extra @DocumentId rejection & validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(15000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_1`).set({
      userId: ALICE_UID,
      name: "Aashirvaad Shudh Chakki Atta",
      brand: "ITC",
      unit: "10 kg",
      category: "Grains & Staples",
      mrp: 495,
      sellPrice: 429,
      wholesaleCost: 385,
      stock: 5,
      minStock: 10,
      dealTag: "DMart Deal",
      barcode: "8901725123456",
      gstRate: 5,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List own products succeeds
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/products`).get());

  // Cross-user list denied
  await assertFails(bobDb.collection(`users/${ALICE_UID}/products`).get());

  // Partial stock update succeeds
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_1`).update({
      stock: 20,
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_1`).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject @DocumentId `id` field inside body
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_2`).set({
      id: "prod_2",
      userId: ALICE_UID,
      name: "Bad Product",
      category: "Grains & Staples",
      mrp: 100,
      sellPrice: 90,
      wholesaleCost: 70,
      stock: 2,
      minStock: 5,
      gstRate: 5,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject negative stock & GST > 28
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_1`).update({
      stock: -1,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_1`).update({
      gstRate: 40,
      updatedAt: pastDate(500),
    })
  );
});

test("Sales, Udhari, Vyapari & Restock Reminders: valid flows and shadow field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  // Sale
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/sales/sale_1`).set({
      userId: ALICE_UID,
      productDocId: "prod_1",
      productName: "Aashirvaad Atta",
      quantity: 2,
      unitSellPrice: 429,
      unitWholesaleCost: 385,
      timestampMillis: Date.now() - 5000,
      invoiceNumber: "INV-261222-1001",
      gstRate: 5,
      customerName: "Walk-in Customer",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Udhari
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/udhari_entries/ud_1`).set({
      userId: ALICE_UID,
      customerName: "Rajesh Sharma",
      mobileNumber: "9820451123",
      itemsNote: "Atta & Ghee",
      totalGiven: 2450,
      amountPaid: 800,
      lastUpdatedMillis: Date.now() - 5000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/udhari_entries/ud_1`).update({
      amountPaid: 2450,
      lastUpdatedMillis: Date.now() - 1000,
      updatedAt: pastDate(1000),
    })
  );
  // Reject overpayment
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/udhari_entries/ud_1`).update({
      amountPaid: 5000,
      updatedAt: pastDate(1000),
    })
  );

  // Vyapari Bill
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/vyapari_bills/vy_1`).set({
      userId: ALICE_UID,
      agencyName: "Shree Ganesh Traders",
      contactPhone: "9822104455",
      billNumber: "SG-101",
      billDateMillis: Date.now() - 86400000,
      dueDateMillis: Date.now() + 86400000 * 7,
      totalAmount: 10000,
      amountPaid: 4000,
      notes: "Rice & Oil",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Restock Reminder
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/restock_reminders/rem_1`).set({
      userId: ALICE_UID,
      productDocId: "prod_1",
      productName: "Aashirvaad Atta",
      targetQty: 15,
      note: "Order from Ganesh Agro",
      reminderDateMillis: Date.now() + 86400000,
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/restock_reminders/rem_1`).update({
      status: "RESTOCKED",
      updatedAt: pastDate(1000),
    })
  );
  // Reject invalid status enum & ghost field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/restock_reminders/rem_1`).update({
      status: "DONE",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/restock_reminders/rem_1`).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );
});

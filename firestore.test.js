const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "owner_uid_001";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const OWNER_EMAIL = "aakash525ab@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function validProductPayload(overrides = {}) {
  const ts = pastDate(5000);
  return {
    name: "Alphonso Mango",
    categoryId: "cat_fruits",
    unit: "1 kg",
    description: "Sweet Ratnagiri mangoes",
    price: 249,
    mrp: 320,
    stockCount: 25,
    inStock: true,
    featured: true,
    vegType: "VEG",
    model3dUrl: "",
    model3dFileName: "",
    model3dFallbackType: "mango",
    model3dColorHex: "#FFB703",
    model3dSecondaryColorHex: "#2D6A4F",
    sortOrder: 1,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validOrderPayload(userId, overrides = {}) {
  const ts = pastDate(3000);
  return {
    userId,
    customerName: "Alice Sharma",
    customerEmail: "alice@example.com",
    orderNumber: "AS-1042",
    status: "PLACED",
    items: [
      {
        productId: "prod_mango",
        name: "Alphonso Mango",
        unit: "1 kg",
        price: 249,
        mrp: 320,
        quantity: 1,
        model3dFallbackType: "mango",
        model3dColorHex: "#FFB703",
      },
    ],
    itemCount: 1,
    subtotal: 249,
    discountAmount: 0,
    couponCode: "",
    deliveryFee: 0,
    handlingFee: 5,
    tipAmount: 0,
    grandTotal: 254,
    deliveryAddress: "42 Indiranagar 100ft Road, Bengaluru",
    addressLabel: "Home",
    paymentMethod: "COD",
    etaMinutes: 10,
    deliveryPartner: "",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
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
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("products").get());
  await assertFails(db.collection("categories").get());
  await assertFails(db.collection("banners").get());
  await assertFails(db.collection("orders").get());
  await assertFails(db.collection("product_margins").get());
  await assertFails(db.collection("products").doc("prod_1").set(validProductPayload()));
});

test("Admin email spoofing with unverified email is rejected", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofDb.collection("products").doc("prod_1").set(validProductPayload()));
  await assertFails(spoofDb.collection("product_margins").doc("prod_1").get());
});

test("Owner (UID doc and verified email) can manage products, margins, categories, banners", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      email: OWNER_EMAIL,
      role: "OWNER",
      createdAt: pastDate(10000),
    });
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const ts = pastDate(4000);

  await assertSucceeds(adminDb.collection("categories").doc("cat_fruits").set({
    name: "Fruits & Vegetables",
    shortName: "Fruits",
    iconKey: "eco",
    tintHex: "#E8F5E9",
    sortOrder: 1,
    active: true,
    createdAt: ts,
    updatedAt: ts,
  }));

  await assertSucceeds(adminDb.collection("products").doc("prod_mango").set(validProductPayload()));

  await assertSucceeds(adminDb.collection("product_margins").doc("prod_mango").set({
    productId: "prod_mango",
    costPrice: 180,
    marginPercent: 27.7,
    supplierName: "Ratnagiri Farms",
    sku: "APNA-MNG-01",
    createdAt: ts,
    updatedAt: ts,
  }));

  await assertSucceeds(adminDb.collection("products").doc("prod_mango").update({
    price: 239,
    updatedAt: pastDate(1000),
  }));

  // Reject ghost field / @DocumentId id key on create
  await assertFails(adminDb.collection("products").doc("prod_bad").set(validProductPayload({ id: "prod_bad" })));
  // Reject future timestamp
  await assertFails(adminDb.collection("products").doc("prod_future").set(validProductPayload({ updatedAt: new Date(Date.now() + 60000) })));
});

test("Verified owner email can bootstrap catalog without prior admins doc", async () => {
  const ownerDb = testEnv.authenticatedContext("owner_new_uid", {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastDate(3000);
  await assertSucceeds(ownerDb.collection("store_config").doc("main").set({
    storeName: "Apna Store",
    deliveryEtaMinutes: 10,
    freeDeliveryThreshold: 199,
    deliveryFee: 25,
    handlingFee: 5,
    storeOpen: true,
    announcement: "Free delivery on orders above ₹199",
    createdAt: ts,
    updatedAt: ts,
  }));
});

test("Regular customer can read catalog but CANNOT mutate catalog or read margins", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const admin = ctx.firestore();
    const ts = pastDate(10000);
    await admin.collection("products").doc("prod_mango").set(validProductPayload({ createdAt: ts, updatedAt: ts }));
    await admin.collection("product_margins").doc("prod_mango").set({
      productId: "prod_mango",
      costPrice: 180,
      marginPercent: 27.7,
      createdAt: ts,
      updatedAt: ts,
    });
    await admin.collection("banners").doc("ban_1").set({
      title: "Fresh Farm Produce",
      subtitle: "Delivered in 10 minutes",
      badgeText: "UP TO 30% OFF",
      promoCode: "FRESH20",
      discountPercent: 20,
      categoryId: "cat_fruits",
      artworkKey: "fresh",
      bgColorHex: "#0C831F",
      textColorHex: "#FFFFFF",
      active: true,
      sortOrder: 1,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("products").get());
  await assertSucceeds(aliceDb.collection("banners").get());
  await assertFails(aliceDb.collection("products").doc("prod_mango").update({ price: 1, updatedAt: pastDate(500) }));
  await assertFails(aliceDb.collection("product_margins").doc("prod_mango").get());
  await assertFails(aliceDb.collection("product_margins").get());
  await assertFails(aliceDb.collection("banners").doc("ban_1").delete());
});

test("Order isolation, customer cancellation, and admin status progression", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      role: "OWNER",
      createdAt: pastDate(10000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();

  // Alice places valid order
  await assertSucceeds(aliceDb.collection("orders").doc("ord_1").set(validOrderPayload(ALICE_UID)));

  // Alice cannot place order with DELIVERED status or for Bob
  await assertFails(aliceDb.collection("orders").doc("ord_2").set(validOrderPayload(ALICE_UID, { status: "DELIVERED" })));
  await assertFails(aliceDb.collection("orders").doc("ord_3").set(validOrderPayload(BOB_UID)));

  // Alice can query her own orders; unfiltered query fails
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get());

  // Bob cannot read or mutate Alice's order
  await assertFails(bobDb.collection("orders").doc("ord_1").get());
  await assertFails(bobDb.collection("orders").doc("ord_1").update({ status: "CANCELLED", updatedAt: pastDate(500) }));

  // Alice cannot self-mark PACKED/DELIVERED
  await assertFails(aliceDb.collection("orders").doc("ord_1").update({ status: "DELIVERED", updatedAt: pastDate(500) }));

  // Admin can query all orders and advance status
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(adminDb.collection("orders").doc("ord_1").update({
    status: "PACKED",
    etaMinutes: 8,
    deliveryPartner: "Ravi K.",
    updatedAt: pastDate(500),
  }));

  // Once PACKED, Alice cannot cancel
  await assertFails(aliceDb.collection("orders").doc("ord_1").update({
    status: "CANCELLED",
    updatedAt: pastDate(300),
  }));

  // No one can delete orders
  await assertFails(adminDb.collection("orders").doc("ord_1").delete());
});

test("User profile PII is strictly isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    displayName: "Alice",
    email: "alice@example.com",
    phone: "9876543210",
    addressLabel: "Home",
    addressLine: "Indiranagar, Bengaluru",
    landmark: "Near Metro",
    createdAt: ts,
    updatedAt: ts,
  }));

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    addressLine: "Koramangala 4th Block",
    updatedAt: pastDate(1000),
  }));
});

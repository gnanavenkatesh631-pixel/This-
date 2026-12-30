const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_customer_1";
const BOB_UID = "bob_customer_2";
const ADMIN_EMAIL = "gnanavenkatesh631@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext("admin_uid_1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function sampleProduct(activeFlag = true) {
  const now = new Date(Date.now() - 2000);
  return {
    name: "Atelier Heavyweight Tee",
    description: "280 GSM combed organic cotton jersey with dropped shoulders.",
    price: 1499,
    originalPrice: 1999,
    discountPercent: 25,
    category: "Oversized",
    sizes: ["S", "M", "L", "XL"],
    colors: ["Cream Ivory", "Espresso"],
    stock: 24,
    rating: 4.8,
    reviewCount: 12,
    imageKey: "cream_oversized",
    featuredFlag: true,
    newArrivalFlag: true,
    bestSellerFlag: false,
    activeFlag,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("products").where("activeFlag", "==", true).get());
  await assertFails(db.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("products").doc("p1").set(sampleProduct()));
});

test("Email spoofing attack without email_verified is denied admin writes", async () => {
  const spoofDb = spoofedAdminContext().firestore();
  await assertFails(spoofDb.collection("products").doc("p1").set(sampleProduct()));
  await assertFails(spoofDb.collection("orders").get());
});

test("Admin can manage products, coupons, store config, and orders", async () => {
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 2000);
  await assertSucceeds(adminDb.collection("products").doc("prod_1").set(sampleProduct(true)));
  await assertSucceeds(adminDb.collection("products").doc("prod_hidden").set(sampleProduct(false)));
  await assertSucceeds(adminDb.collection("products").get());
  await assertSucceeds(
    adminDb.collection("products").doc("prod_1").update({
      stock: 15,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("coupons").doc("TREASURE15").set({
      code: "TREASURE15",
      discountType: "PERCENT",
      discountValue: 15,
      minPurchase: 999,
      expiryDate: "2027-12-31",
      activeFlag: true,
      usageLimit: 500,
      description: "15% off curated essentials",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("store_config").doc("homepage").set({
      heroTitle: "WEAR YOUR STYLE",
      heroSubtitle: "Discover Your Perfect T-Shirt",
      promoBannerText: "Complimentary express shipping above ₹1,499",
      announcementText: "NEW DROP — ATELIER HEAVYWEIGHT 280 GSM",
      supportEmail: "concierge@thetshirttreasure.com",
      supportPhone: "+91 98765 43210",
      storeAddress: "Indiranagar, Bengaluru",
      freeShippingThreshold: 1499,
      deliveryFee: 99,
      updatedAt: now,
    })
  );
});

test("Customer can browse active products only and cannot modify catalog", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("products").doc("p_active").set(sampleProduct(true));
    await ctx.firestore().collection("products").doc("p_hidden").set(sampleProduct(false));
  });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("products").where("activeFlag", "==", true).get());
  await assertFails(aliceDb.collection("products").get());
  await assertFails(aliceDb.collection("products").doc("p_hidden").get());
  await assertFails(aliceDb.collection("products").doc("p_new").set(sampleProduct(true)));
  await assertFails(aliceDb.collection("products").doc("p_active").update({ price: 1, updatedAt: new Date(Date.now() - 500) }));
});

test("User profile, cart, wishlist, and addresses enforce strict ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      accountStatus: "ACTIVE",
      totalSpent: 0,
      ordersCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject cross-user read & role/totalSpent tampering
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    totalSpent: 999999,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Shadow update rejected
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    isAdmin: true,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Cart item CRUD
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("item_1").set({
      userId: ALICE_UID,
      productId: "p_1",
      productName: "Atelier Heavyweight Tee",
      imageKey: "cream_oversized",
      price: 1499,
      originalPrice: 1999,
      selectedSize: "L",
      selectedColor: "Cream Ivory",
      quantity: 2,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cart").get());
});

test("Orders isolate customers while allowing admin fulfillment updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 2000);

  const orderPayload = {
    userId: ALICE_UID,
    customerName: "Alice",
    customerEmail: "alice@example.com",
    items: [{ productId: "p_1", name: "Atelier Tee", size: "M", color: "Espresso", qty: 1, price: 1499, imageKey: "espresso_heavy" }],
    subtotal: 1499,
    discountAmount: 0,
    deliveryCharge: 0,
    totalAmount: 1499,
    paymentMethod: "COD",
    paymentStatus: "PENDING",
    orderStatus: "PENDING",
    shippingName: "Alice",
    shippingPhone: "9876543210",
    shippingAddress: "42 Lavelle Road, Bengaluru 560001",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(aliceDb.collection("orders").doc("ord_1").set(orderPayload));
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get());
  await assertFails(bobDb.collection("orders").doc("ord_1").get());

  // Customer cannot self-mark order as DELIVERED
  await assertFails(aliceDb.collection("orders").doc("ord_1").update({
    orderStatus: "DELIVERED",
    updatedAt: new Date(Date.now() - 500),
  }));

  // Admin can update status and tracking
  await assertSucceeds(adminDb.collection("orders").doc("ord_1").update({
    orderStatus: "SHIPPED",
    trackingNumber: "TTT-992841",
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Future timestamp tampering is rejected", async () => {
  const adminDb = adminContext().firestore();
  const future = new Date(Date.now() + 60000);
  const bad = sampleProduct(true);
  bad.createdAt = future;
  bad.updatedAt = future;
  await assertFails(adminDb.collection("products").doc("p_bad").set(bad));
});

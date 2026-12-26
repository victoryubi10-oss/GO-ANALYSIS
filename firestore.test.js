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
const ADMIN_UID = "admin_789";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("platform_config").doc("global").get());
  await assertFails(unauthDb.collection("audit_logs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("EUR_USD").set({
      symbol: "EUR/USD",
      name: "Euro / US Dollar",
      category: "FOREX",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile lifecycle: create, partial update, cross-user denied, ghost field denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Quant",
      email: "alice@example.com",
      planTier: "FREE",
      virtualCash: 100000.0,
      twoFactorEnabled: false,
      kycStatus: "VERIFIED_DEMO",
      darkThemeEnabled: true,
      riskDisclosureAccepted: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update allowed fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      planTier: "PRO",
      darkThemeEnabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future Alice",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user PII read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hijack" }));
});

test("Watchlist CRUD and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("XAU_USD").set({
      symbol: "XAU/USD",
      name: "Gold Spot",
      category: "COMMODITIES",
      targetAlertPrice: 2700.0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("watchlist").get());

  // Reject @DocumentId "id" key inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("AAPL").set({
      id: "AAPL",
      symbol: "AAPL",
      name: "Apple Inc.",
      category: "STOCKS",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Demo positions enforce PAPER_DEMO mode and terminal lock on CLOSED", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("positions").doc("pos_1").set({
      symbol: "EUR/USD",
      name: "Euro / US Dollar",
      category: "FOREX",
      side: "BUY",
      orderType: "MARKET",
      quantity: 1.5,
      entryPrice: 1.0842,
      stopLoss: 1.0790,
      takeProfit: 1.0940,
      status: "OPEN",
      simulationMode: "PAPER_DEMO",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Close position
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("positions").doc("pos_1").update({
      status: "CLOSED",
      realizedPnl: 245.5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state locked: cannot reopen CLOSED position
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("positions").doc("pos_1").update({
      status: "OPEN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject live trading simulationMode spoof
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("positions").doc("pos_2").set({
      symbol: "AAPL",
      name: "Apple Inc.",
      category: "STOCKS",
      side: "BUY",
      orderType: "MARKET",
      quantity: 5,
      entryPrice: 220,
      status: "OPEN",
      simulationMode: "LIVE_REAL",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Calendar alerts and saved predictions validate strictly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("evt_cpi").set({
      eventId: "evt_cpi",
      title: "US CPI Inflation YoY",
      currency: "USD",
      eventTime: "Thu 13:30 UTC",
      importance: "HIGH",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("predictions").doc("pred_1").set({
      symbol: "XAU/USD",
      timeframe: "4H",
      bias: "BULLISH",
      confidencePercent: 72,
      entryScenario: "2640 - 2652",
      stopLossScenario: "2618",
      takeProfitScenario: "2705",
      riskRewardRatio: "1:2.4",
      summary: "Gold retains upward structure supported by real yield softening.",
      limitations: "Macro surprise risks can invalidate technical setups.",
      createdAt: ts,
    })
  );

  // Saved predictions are immutable
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("predictions").doc("pred_1").update({
      confidencePercent: 99,
    })
  );
});

test("Audit logs require owner filter on list and reject mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("audit_logs").doc("log_1").set({
      userId: ALICE_UID,
      action: "PAPER_ORDER_CREATED",
      details: "Simulated BUY 1.5 EUR/USD at 1.0842",
      severity: "INFO",
      createdAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("audit_logs").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("audit_logs").get());
  await assertFails(aliceDb.collection("audit_logs").doc("log_1").update({ severity: "WARNING" }));
  await assertFails(aliceDb.collection("audit_logs").doc("log_1").delete());
});

test("Platform config enforces verified admin email spoofing guard", async () => {
  const userDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "victoryubi10@gmail.com",
    email_verified: false,
  }).firestore();
  const verifiedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "victoryubi10@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 2000);

  const payload = {
    proMonthlyUsd: 29.0,
    premiumMonthlyUsd: 79.0,
    liveTradingEnabled: false,
    aiEngineStatus: "OPERATIONAL",
    updatedAt: ts,
    updatedBy: ADMIN_UID,
  };

  await assertFails(userDb.collection("platform_config").doc("global").set(payload));
  await assertFails(spoofedAdminDb.collection("platform_config").doc("global").set(payload));
  await assertSucceeds(verifiedAdminDb.collection("platform_config").doc("global").set(payload));
  await assertSucceeds(userDb.collection("platform_config").doc("global").get());

  // RBAC admin registry always denies client writes
  await assertFails(verifiedAdminDb.collection("admins").doc(ALICE_UID).set({ role: "admin" }));
});

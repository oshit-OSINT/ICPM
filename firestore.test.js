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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("parcels").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("parcels")
      .doc("parcel_1")
      .set({
        userId: ALICE_UID,
        trackingNumber: "1Z999AA10123456784",
        label: "Sneakers",
        carrierId: "ups",
        carrierName: "UPS",
        scope: "LOCAL",
        status: "IN_TRANSIT",
        archived: false,
        pinned: false,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Authenticated owner: valid international & local parcels and checkpoints succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const parcelRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("parcels")
    .doc("parcel_intl_1");

  await assertSucceeds(
    parcelRef.set({
      userId: ALICE_UID,
      trackingNumber: "EE123456789JP",
      label: "Custom Mechanical Keycaps",
      carrierId: "japan_post",
      carrierName: "Japan Post EMS",
      scope: "INTERNATIONAL",
      status: "CUSTOMS",
      archived: false,
      pinned: true,
      originCountryCode: "JP",
      originCity: "Tokyo",
      destinationCountryCode: "US",
      destinationCity: "Seattle, WA",
      serviceType: "EMS Express",
      estimatedDeliveryText: "Dec 14, 2026",
      customsStatus: "Cleared Import Customs",
      weightText: "0.8 kg",
      latestEventText: "Released from ISC Los Angeles Customs",
      latestLocation: "Los Angeles, CA",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Checkpoint creation succeeds for existing parcel
  await assertSucceeds(
    parcelRef.collection("checkpoints").doc("cp_1").set({
      userId: ALICE_UID,
      parcelId: "parcel_intl_1",
      title: "Departed outward office of exchange",
      location: "Tokyo Int, JP",
      statusTag: "IN_TRANSIT",
      eventTimeText: "Dec 09, 14:20 JST",
      createdAt: created,
    })
  );

  // Owner list queries succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("parcels").get()
  );
  await assertSucceeds(parcelRef.collection("checkpoints").get());

  // Partial update on active parcel succeeds while preserving immutable fields
  await assertSucceeds(
    parcelRef.update({
      status: "OUT_FOR_DELIVERY",
      latestEventText: "Out for local delivery",
      latestLocation: "Seattle, WA",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Transition to DELIVERED
  await assertSucceeds(
    parcelRef.update({
      status: "DELIVERED",
      latestEventText: "Delivered to front porch",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock: cannot reopen DELIVERED status back to IN_TRANSIT
  await assertFails(
    parcelRef.update({
      status: "IN_TRANSIT",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Terminal state allows organizing (archive / pin / notes / label)
  await assertSucceeds(
    parcelRef.update({
      archived: true,
      pinned: false,
      notes: "Left at side door",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Security bounds: reject cross-user access, ghost fields, @DocumentId id, future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("parcels")
      .doc("parcel_local_1")
      .set({
        userId: ALICE_UID,
        trackingNumber: "9400111899223344556677",
        label: "Local Coffee Beans",
        carrierId: "usps",
        carrierName: "USPS",
        scope: "LOCAL",
        status: "IN_TRANSIT",
        archived: false,
        pinned: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Cross-user read/write/delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("parcels").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("parcels")
      .doc("parcel_local_1")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("parcels")
      .doc("parcel_local_1")
      .update({ label: "Hijacked", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("parcels")
      .doc("parcel_local_1")
      .delete()
  );

  // Reject ghost field & @DocumentId 'id' inside payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("parcels")
      .doc("parcel_bad_id")
      .set({
        id: "parcel_bad_id",
        userId: ALICE_UID,
        trackingNumber: "1Z999AA10123456784",
        label: "Bad Payload",
        carrierId: "ups",
        carrierName: "UPS",
        scope: "LOCAL",
        status: "PENDING",
        archived: false,
        pinned: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject shadow field on update
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("parcels")
      .doc("parcel_local_1")
      .update({
        isVerified: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("parcels")
      .doc("parcel_future")
      .set({
        userId: ALICE_UID,
        trackingNumber: "1Z999AA10123456784",
        label: "Future Parcel",
        carrierId: "ups",
        carrierName: "UPS",
        scope: "LOCAL",
        status: "PENDING",
        archived: false,
        pinned: false,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  // Reject immutable trackingNumber mutation
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("parcels")
      .doc("parcel_local_1")
      .update({
        trackingNumber: "CHANGED12345",
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

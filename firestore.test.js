const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_001";
const BOB = "bob_uid_002";
const CAROL = "carol_uid_003";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTs = () => new Date(Date.now() - 5000);
const futureTs = () => new Date(Date.now() + 60000);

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

function validUserPayload(uid) {
  return {
    userId: uid,
    displayName: "Alice",
    email: "alice@example.com",
    presenceIndicator: "ONLINE",
    customStatusText: "Available",
    selectedTheme: "obsidian_emerald",
    readReceiptsEnabled: true,
    lastSeenVisible: true,
    backupEnabled: true,
    publicKey: "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8A",
    safetyFingerprint: "AABB CCDD EEFF 1122 3344 5566",
    createdAt: pastTs(),
    updatedAt: pastTs(),
  };
}

test("Unauthenticated access denied across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("directory").get());
  await assertFails(db.collection("conversations").where("memberUids", "array-contains", ALICE).get());
  await assertFails(db.collection("statusUpdates").where("viewerUids", "array-contains", ALICE).get());
  await assertFails(db.collection("callLogs").where("participantUids", "array-contains", ALICE).get());
});

test("User profile PII isolation and partial updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE).set(validUserPayload(ALICE)));
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE).update({ displayName: "Hacked", updatedAt: pastTs() })
  );

  // Reject ghost/id field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE + "_bad").set({ ...validUserPayload(ALICE + "_bad"), id: "bad" })
  );

  // Valid partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      selectedTheme: "daylight_sage",
      presenceIndicator: "FOCUS",
      updatedAt: pastTs(),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      selectedTheme: "rose_quartz",
      updatedAt: futureTs(),
    })
  );
});

test("Directory excludes PII email and restricts writes to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();

  const dirEntry = {
    userId: ALICE,
    displayName: "Alice",
    presenceIndicator: "ONLINE",
    publicKey: "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8A",
    safetyFingerprint: "AABB CCDD EEFF 1122 3344 5566",
    discoverable: true,
    updatedAt: pastTs(),
  };

  await assertFails(
    aliceDb.collection("directory").doc(ALICE).set({ ...dirEntry, email: "alice@example.com" })
  );
  await assertSucceeds(aliceDb.collection("directory").doc(ALICE).set(dirEntry));
  await assertSucceeds(bobDb.collection("directory").where("discoverable", "==", true).get());
  await assertFails(bobDb.collection("directory").get());
  await assertFails(bobDb.collection("directory").doc(ALICE).update({ displayName: "Spoof", updatedAt: pastTs() }));
});

test("Linked devices and encrypted cloud backups are strictly owner-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();

  const devRef = aliceDb.collection("users").doc(ALICE).collection("devices").doc("dev_1");
  await assertSucceeds(
    devRef.set({
      userId: ALICE,
      deviceName: "Pixel 9",
      platform: "Android 16",
      keyFingerprint: "AABB CCDD EEFF",
      active: true,
      lastActiveAt: pastTs(),
      createdAt: pastTs(),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE).collection("devices").get());

  const bkRef = aliceDb.collection("users").doc(ALICE).collection("backups").doc("bk_1");
  await assertSucceeds(
    bkRef.set({
      userId: ALICE,
      conversationCount: 3,
      messageCount: 42,
      encryptionAlgorithm: "AES-256-GCM",
      encryptedDigest: "0123456789abcdef0123456789abcdef",
      sizeBytes: 24576,
      createdAt: pastTs(),
    })
  );
  await assertFails(bkRef.update({ messageCount: 99 })); // immutable backup
  await assertFails(bobDb.collection("users").doc(ALICE).collection("backups").get());
});

test("Conversations and messages enforce memberUids query alignment and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL).firestore();

  const convRef = aliceDb.collection("conversations").doc("conv_1");
  await assertSucceeds(
    convRef.set({
      groupChat: true,
      title: "Encrypted Crew",
      avatarAccent: "#10B981",
      memberUids: [ALICE, BOB],
      adminUids: [ALICE],
      memberNames: { [ALICE]: "Alice", [BOB]: "Bob" },
      memberWrappedKeys: { [ALICE]: "wrapA", [BOB]: "wrapB" },
      lastMessageType: "TEXT",
      createdBy: ALICE,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Filtered member query succeeds, unfiltered query fails
  await assertSucceeds(bobDb.collection("conversations").where("memberUids", "array-contains", BOB).get());
  await assertFails(bobDb.collection("conversations").get());
  await assertFails(carolDb.collection("conversations").doc("conv_1").get());

  // Messages subcollection with denormalized memberUids
  const msgRef = convRef.collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      conversationId: "conv_1",
      memberUids: [ALICE, BOB],
      senderId: ALICE,
      senderName: "Alice",
      messageType: "TEXT",
      ciphertext: "encryptedPayloadBase64==",
      iv: "randomIvBase64==",
      deliveryState: "SENT",
      edited: false,
      createdAt: pastTs(),
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_1").collection("messages")
      .where("memberUids", "array-contains", BOB).get()
  );
  await assertFails(
    carolDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").get()
  );
  await assertFails(
    carolDb.collection("conversations").doc("conv_1").collection("messages").get()
  );
  const carolSnap = await assertSucceeds(
    carolDb.collection("conversations").doc("conv_1").collection("messages")
      .where("memberUids", "array-contains", CAROL).get()
  );
  if (carolSnap.size !== 0) {
    throw new Error("Carol should not see Alice/Bob messages");
  }

  // Bob can update read receipt / reaction, cannot edit Alice's ciphertext
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1")
      .update({ deliveryState: "READ" })
  );
  await assertFails(
    bobDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1")
      .update({ ciphertext: "tampered", iv: "tamperedIv", edited: true })
  );
});

test("Status updates enforce viewer scoping", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL).firestore();

  await assertSucceeds(
    aliceDb.collection("statusUpdates").doc("st_1").set({
      authorId: ALICE,
      authorName: "Alice",
      viewerUids: [ALICE, BOB],
      viewedByUids: [ALICE],
      ciphertext: "encStatus==",
      iv: "iv123456",
      accentHex: "#10B981",
      mediaType: "TEXT",
      createdAt: pastTs(),
    })
  );
  await assertSucceeds(
    bobDb.collection("statusUpdates").where("viewerUids", "array-contains", BOB).get()
  );
  await assertFails(carolDb.collection("statusUpdates").doc("st_1").get());
  await assertSucceeds(
    bobDb.collection("statusUpdates").doc("st_1").update({ viewedByUids: [ALICE, BOB] })
  );
});

test("Call logs enforce participant scoping and terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL).firestore();

  await assertSucceeds(
    aliceDb.collection("callLogs").doc("call_1").set({
      callerId: ALICE,
      callerName: "Alice",
      participantUids: [ALICE, BOB],
      conversationTitle: "Alice & Bob",
      callType: "VIDEO",
      callState: "ACTIVE",
      durationSeconds: 0,
      encryptionKeyHash: "AABB CCDD EEFF 1122",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  await assertFails(carolDb.collection("callLogs").doc("call_1").get());
  await assertSucceeds(
    bobDb.collection("callLogs").doc("call_1").update({
      callState: "ENDED",
      durationSeconds: 95,
      updatedAt: pastTs(),
    })
  );
  // Terminal state lock: cannot reopen ENDED call
  await assertFails(
    aliceDb.collection("callLogs").doc("call_1").update({
      callState: "ACTIVE",
      durationSeconds: 100,
      updatedAt: pastTs(),
    })
  );
});

test("Phone directory supports exact E.164 lookup, blocks bulk listing, and prevents hijacking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const anonDb = testEnv.unauthenticatedContext().firestore();

  const phoneKey = "p_2348031234567";
  const phonePayload = {
    userId: ALICE,
    displayName: "Alice",
    phoneNumber: "+2348031234567",
    presenceIndicator: "ONLINE",
    publicKey: "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8A",
    safetyFingerprint: "AABB CCDD EEFF 1122 3344 5566",
    updatedAt: pastTs(),
  };

  // Unauthenticated lookup denied
  await assertFails(anonDb.collection("phoneDirectory").doc(phoneKey).get());

  // Mismatched phone key denied
  await assertFails(
    aliceDb.collection("phoneDirectory").doc("p_14155550199").set(phonePayload)
  );

  // Valid E.164 claim succeeds
  await assertSucceeds(
    aliceDb.collection("phoneDirectory").doc(phoneKey).set(phonePayload)
  );

  // Exact lookup by Bob succeeds, bulk listing fails
  await assertSucceeds(bobDb.collection("phoneDirectory").doc(phoneKey).get());
  await assertFails(bobDb.collection("phoneDirectory").get());

  // Bob cannot overwrite or delete Alice's claimed number
  await assertFails(
    bobDb.collection("phoneDirectory").doc(phoneKey).update({
      displayName: "Hijacked",
      updatedAt: pastTs(),
    })
  );
  await assertFails(bobDb.collection("phoneDirectory").doc(phoneKey).delete());

  // iOS WhatsApp themes and optional phoneNumber allowed on user profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      ...validUserPayload(ALICE),
      selectedTheme: "ios_whatsapp_light",
      phoneNumber: "+2348031234567",
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      selectedTheme: "ios_whatsapp_dark",
      updatedAt: pastTs(),
    })
  );
});


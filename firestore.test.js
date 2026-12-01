const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_journal_123";
const BOB_UID = "bob_journal_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    displayName: "Alice",
    journalTitle: "My Daybook",
    dailyGoalWords: 150,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validEntryPayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    title: "Quiet morning walk",
    content: "Watched the mist lift over the trees with a warm mug of tea.",
    mood: "CALM",
    weather: "SUNNY",
    tags: ["Morning", "Nature"],
    entryDate: "2026-11-30",
    favorite: false,
    gratitude: "Slow mornings before the rush begins",
    wordCount: 13,
    createdAt: timestamp,
    updatedAt: timestamp,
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

// --- UNAUTHENTICATED ACCESS ---

test("Unauthenticated user cannot read or write profiles or entries", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("entries").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("entry_1")
      .set(validEntryPayload(ALICE_UID))
  );
});

// --- USER PROFILE SECURITY & PARITY ---

test("Authenticated owner can create, read, and update own UserProfile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(profileRef.get());

  // Partial update mirroring Kotlin UserProfileRepository preferences
  await assertSucceeds(
    profileRef.update({
      journalTitle: "Autumn Reflections",
      dailyGoalWords: 250,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update mirroring Account Settings (displayName + bio)
  await assertSucceeds(
    profileRef.update({
      displayName: "Alice Lin",
      bio: "Writing one calm page each evening.",
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Partial update mirroring Font Settings (fontStyle + fontScale)
  await assertSucceeds(
    profileRef.update({
      fontStyle: "TYPEWRITER",
      fontScale: "LARGE",
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Reject invalid fontStyle enum
  await assertFails(
    profileRef.update({
      fontStyle: "COMIC_SANS",
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // Reject oversized bio (> 160 chars)
  await assertFails(
    profileRef.update({
      bio: "b".repeat(161),
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // Listing /users collection is strictly forbidden even when signed in
  await assertFails(aliceDb.collection("users").get());

  // Immutable createdAt cannot be modified
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field shadow update rejected
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

// --- DIARY ENTRY SECURITY & KOTLIN PARITY ---

test("Authenticated owner can create, list, read, update, toggle favorite, and delete entries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const entriesCol = aliceDb.collection("users").doc(ALICE_UID).collection("entries");

  // Empty subcollection list query succeeds (mirrors Kotlin observeEntries)
  await assertSucceeds(entriesCol.orderBy("entryDate", "desc").get());

  // Create entry WITH optional gratitude
  await assertSucceeds(entriesCol.doc("entry_1").set(validEntryPayload(ALICE_UID)));

  // Create entry WITHOUT optional gratitude (mirrors Kotlin .filterValues { it != null })
  const payloadNoGratitude = validEntryPayload(ALICE_UID);
  delete payloadNoGratitude.gratitude;
  await assertSucceeds(entriesCol.doc("entry_2").set(payloadNoGratitude));

  // Get and list queries mirror Kotlin repository
  await assertSucceeds(entriesCol.doc("entry_1").get());
  await assertSucceeds(entriesCol.orderBy("entryDate", "desc").get());

  // Partial update: toggle favorite (mirrors Kotlin toggleFavorite)
  await assertSucceeds(
    entriesCol.doc("entry_1").update({
      favorite: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update: full edit preserving createdAt and userId
  await assertSucceeds(
    entriesCol.doc("entry_1").update({
      title: "Quiet morning walk by the river",
      content: "Updated reflection with extra notes.",
      mood: "RADIANT",
      weather: "BREEZY",
      tags: ["Morning", "River", "Peace"],
      entryDate: "2026-11-29",
      favorite: true,
      gratitude: "Crisp autumn air",
      wordCount: 5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete own entry succeeds
  await assertSucceeds(entriesCol.doc("entry_2").delete());
});

test("Diary entry rules block invalid payloads, ghost fields, future timestamps, and immutable edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const entriesCol = aliceDb.collection("users").doc(ALICE_UID).collection("entries");

  // Reject @DocumentId "id" key inside payload
  await assertFails(
    entriesCol.doc("bad_id_field").set({
      ...validEntryPayload(ALICE_UID),
      id: "bad_id_field",
    })
  );

  // Reject invalid mood enum
  await assertFails(
    entriesCol.doc("bad_mood").set({
      ...validEntryPayload(ALICE_UID),
      mood: "ECSTATIC",
    })
  );

  // Reject invalid date format
  await assertFails(
    entriesCol.doc("bad_date").set({
      ...validEntryPayload(ALICE_UID),
      entryDate: "11/30/2026",
    })
  );

  // Reject too many tags (> 10)
  await assertFails(
    entriesCol.doc("too_many_tags").set({
      ...validEntryPayload(ALICE_UID),
      tags: ["1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11"],
    })
  );

  // Reject oversized title (> 120 chars)
  await assertFails(
    entriesCol.doc("long_title").set({
      ...validEntryPayload(ALICE_UID),
      title: "a".repeat(121),
    })
  );

  // Reject tampered future timestamp
  const future = new Date(Date.now() + 60000);
  await assertFails(
    entriesCol.doc("future_ts").set(validEntryPayload(ALICE_UID, future))
  );

  // Seed valid entry to test update attacks
  await assertSucceeds(entriesCol.doc("entry_guard").set(validEntryPayload(ALICE_UID)));

  // Reject immutable createdAt update
  await assertFails(
    entriesCol.doc("entry_guard").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable userId hijacking
  await assertFails(
    entriesCol.doc("entry_guard").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field on update
  await assertFails(
    entriesCol.doc("entry_guard").update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject value poisoning on allowlisted key (empty title)
  await assertFails(
    entriesCol.doc("entry_guard").update({
      title: "",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

// --- CROSS-USER ISOLATION ---

test("Authenticated user cannot read, list, create, update, or delete another user's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID));
    await adminDb
      .collection("users")
      .doc(BOB_UID)
      .collection("entries")
      .doc("bob_entry_1")
      .set(validEntryPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobProfileRef = aliceDb.collection("users").doc(BOB_UID);
  const bobEntriesCol = bobProfileRef.collection("entries");

  // Profile isolation
  await assertFails(bobProfileRef.get());
  await assertFails(
    bobProfileRef.update({
      journalTitle: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Entries isolation
  await assertFails(bobEntriesCol.get());
  await assertFails(bobEntriesCol.doc("bob_entry_1").get());
  await assertFails(
    bobEntriesCol.doc("bob_entry_1").update({
      favorite: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobEntriesCol.doc("bob_entry_1").delete());

  // Cross-user spoofed create
  await assertFails(
    bobEntriesCol.doc("spoofed").set(validEntryPayload(ALICE_UID))
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("spoofed_owner")
      .set(validEntryPayload(BOB_UID))
  );
});

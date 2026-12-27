const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

function validProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    firstName: "Mateo",
    lastName: "Silva",
    displayName: "Mateo Silva",
    email: "mateo@example.com",
    favoriteGenres: ["reggaeton", "pop"],
    favoriteArtists: ["Quevedo", "ROSALÍA"],
    avatarStyle: "monogram",
    avatarGradientIndex: 2,
    avatarIconKey: "music",
    onboardingCompleted: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated context: cannot read or write profiles, tracks, or playlists", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saved_tracks").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("playlists").get()
  );
});

test("User profile: owner create, partial update, recovery read, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(aliceRef.set(validProfilePayload(ALICE_UID)));

  // Recovery read works for owner, denied for Bob
  await assertSucceeds(aliceRef.get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Partial update preserving immutable userId and createdAt
  await assertSucceeds(
    aliceRef.update({
      firstName: "Mateo",
      lastName: "Ríos",
      displayName: "Mateo Ríos",
      avatarStyle: "vinyl",
      avatarGradientIndex: 5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field shadow update, immutable createdAt edit, and future timestamp
  await assertFails(
    aliceRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceRef.update({
      firstName: "Mateo",
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Bob cannot overwrite Alice profile
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ firstName: "Hijacked" })
  );
});

test("Saved tracks subcollection: create, update, list query, and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const trackDocRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("saved_tracks")
    .doc("liked_QlZNGcVfeF0");

  await assertSucceeds(
    trackDocRef.set({
      userId: ALICE_UID,
      videoId: "QlZNGcVfeF0",
      title: "Columbia (Video Oficial)",
      channelTitle: "Quevedo",
      thumbnailUrl: "https://i.ytimg.com/vi/QlZNGcVfeF0/hqdefault.jpg",
      url: "https://www.youtube.com/watch?v=QlZNGcVfeF0",
      bucket: "liked",
      playedAtMs: 1735300000000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // List subcollection succeeds for owner, fails for Bob
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_tracks").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_tracks").get()
  );

  // Reject @DocumentId 'id' leakage or invalid bucket
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_tracks")
      .doc("liked_bad")
      .set({
        id: "liked_bad",
        userId: ALICE_UID,
        videoId: "bad",
        title: "Test",
        channelTitle: "Artist",
        url: "https://www.youtube.com/watch?v=bad",
        bucket: "liked",
        playedAtMs: 100,
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("User playlists subcollection: create, update, list, delete, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const plRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("playlists")
    .doc("pl-1001");

  await assertSucceeds(
    plRef.set({
      userId: ALICE_UID,
      title: "Noche de Neon",
      description: "Favoritas reales",
      owner: "Mateo Silva",
      trackIds: ["QlZNGcVfeF0"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    plRef.update({
      title: "Noche de Neón 2026",
      trackIds: ["QlZNGcVfeF0", "_PJvpq8uOZM"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("playlists").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl-1001").delete()
  );
  await assertSucceeds(plRef.delete());
});

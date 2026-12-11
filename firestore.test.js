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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastDate = (offsetMs = 5000) => new Date(Date.now() - offsetMs);
const futureDate = () => new Date(Date.now() + 60000);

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

// --- 1. UNAUTHENTICATED ACCESS DENIAL ---
test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Anon",
      handle: "@anon",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    unauthDb.collection("videos").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(
    unauthDb.collection("comments").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("subscriptions").get()
  );
});

// --- 2. USER PROFILE ISOLATION & SCHEMA ---
test("UserProfile: owner CRUD succeeds, cross-user and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Creator",
      handle: "@alice_creates",
      bio: "Filmmaker and sound designer",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Updated channel bio",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user PII isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );

  // Shadow/ghost field & future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Future write",
      updatedAt: futureDate(),
    })
  );
  // Immutable createdAt cannot change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

// --- 3. SUBSCRIPTIONS, REACTIONS, WATCH HISTORY, PLAYLISTS ---
test("User subcollections: owner CRUD & list succeed; cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Subscriptions
  const subRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("subscriptions")
    .doc("ch_alpine");
  await assertSucceeds(
    subRef.set({
      channelId: "ch_alpine",
      channelName: "Alpine Cinema Lab",
      channelHandle: "@alpinecinema",
      avatarSeed: "AC",
      subscriberLabel: "1.4M subscribers",
      notificationsEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    subRef.update({
      notificationsEnabled: false,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subscriptions").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("subscriptions").get()
  );

  // Video Reactions
  const reactionRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("videoReactions")
    .doc("vid_alpine_01");
  await assertSucceeds(
    reactionRef.set({
      videoId: "vid_alpine_01",
      reaction: "LIKE",
      title: "Golden Hour Over the Swiss Alps",
      channelName: "Alpine Cinema Lab",
      thumbnailKey: "cinema",
      durationLabel: "09:56",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    reactionRef.update({
      reaction: "SUPERLIKE",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("videoReactions")
      .doc("vid_alpine_01")
      .get()
  );

  // Watch History
  const histRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("watchHistory")
    .doc("vid_alpine_01");
  await assertSucceeds(
    histRef.set({
      videoId: "vid_alpine_01",
      title: "Golden Hour Over the Swiss Alps",
      channelName: "Alpine Cinema Lab",
      thumbnailKey: "cinema",
      durationLabel: "09:56",
      progressSec: 120,
      durationSec: 596,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    histRef.update({
      progressSec: 245,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    histRef.update({
      progressSec: -10,
      updatedAt: pastDate(1000),
    })
  );

  // Playlists
  const plRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("playlists")
    .doc("watch_later");
  await assertSucceeds(
    plRef.set({
      title: "Watch Later",
      description: "Saved for tonight",
      videoIds: ["vid_alpine_01"],
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    plRef.update({
      videoIds: ["vid_alpine_01", "vid_tech_02"],
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("playlists").get()
  );
});

// --- 4. COMMUNITY VIDEOS ---
test("CommunityVideos: filtered queries, owner edits, viewer counters, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  const publicVideoPayload = {
    ownerId: ALICE_UID,
    title: "Building a Custom Mechanical Synth Studio",
    description: "Walkthrough of our analog setup and acoustic panels.",
    channelName: "Alice Creator",
    channelHandle: "@alice_creates",
    category: "Music",
    videoUrl:
      "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
    thumbnailKey: "music",
    durationLabel: "04:18",
    durationSec: 258,
    viewCount: 0,
    likeCount: 0,
    shortForm: false,
    visibility: "PUBLIC",
    createdAt: created,
    updatedAt: created,
  };

  // Valid create succeeds
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_pub_1").set(publicVideoPayload)
  );

  // Unlisted video
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_priv_1").set({
      ...publicVideoPayload,
      title: "Draft Unlisted Cut",
      visibility: "UNLISTED",
    })
  );

  // Spoofed ownerId or inflated initial viewCount fails
  await assertFails(
    bobDb.collection("videos").doc("vid_spoof").set(publicVideoPayload)
  );
  await assertFails(
    aliceDb.collection("videos").doc("vid_inflated").set({
      ...publicVideoPayload,
      viewCount: 99999,
    })
  );

  // Filtered Kotlin queries succeed; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("videos").where("visibility", "==", "PUBLIC").get()
  );
  await assertSucceeds(
    aliceDb.collection("videos").where("ownerId", "==", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("videos").get());

  // Unlisted video cannot be read by another user
  await assertFails(bobDb.collection("videos").doc("vid_priv_1").get());
  await assertSucceeds(aliceDb.collection("videos").doc("vid_priv_1").get());

  // Action-based updates: owner edit, viewer viewCount +1, viewer likeCount +1
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_pub_1").update({
      title: "Building a Custom Synth Studio (Updated)",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_pub_1").update({
      viewCount: 1,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_pub_1").update({
      likeCount: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Viewer cannot hijack title or jump viewCount by +50 or delete Alice's video
  await assertFails(
    bobDb.collection("videos").doc("vid_pub_1").update({
      title: "Hacked Title",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("videos").doc("vid_pub_1").update({
      viewCount: 51,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("videos").doc("vid_pub_1").delete());
  await assertSucceeds(aliceDb.collection("videos").doc("vid_pub_1").delete());
});

// --- 5. VIDEO COMMENTS ---
test("Comments: create, filtered list, author edit/delete, viewer like toggle", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("comments").doc("cmt_01").set({
      videoId: "vid_alpine_01",
      authorId: ALICE_UID,
      authorName: "Alice Creator",
      authorInitials: "AC",
      text: "The color grading at 2:14 is phenomenal!",
      likeCount: 0,
      visibility: "PUBLIC",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Filtered Kotlin query succeeds; unfiltered fails
  await assertSucceeds(
    bobDb
      .collection("comments")
      .where("videoId", "==", "vid_alpine_01")
      .where("visibility", "==", "PUBLIC")
      .get()
  );
  await assertFails(bobDb.collection("comments").get());

  // Viewer can increment likeCount by 1, cannot edit text or delete
  await assertSucceeds(
    bobDb.collection("comments").doc("cmt_01").update({
      likeCount: 1,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("comments").doc("cmt_01").update({
      text: "Tampered comment",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("comments").doc("cmt_01").delete());

  // Author can edit text and delete
  await assertSucceeds(
    aliceDb.collection("comments").doc("cmt_01").update({
      text: "The color grading at 2:14 is truly phenomenal!",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(aliceDb.collection("comments").doc("cmt_01").delete());
});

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
const CHARLIE_UID = "charlie_uid_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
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

function buildUserDoc(uid, now = pastDate()) {
  return {
    userId: uid,
    name: uid === ALICE_UID ? "Alice" : "Bob",
    age: 23,
    bio: "Coffee and music",
    interests: "Music, Travel",
    emoji: "😊",
    note: "Ready to hang out",
    locationVisible: true,
    invisibleMode: false,
    discoveryRadiusKm: 3,
    approxLat: 28.61,
    approxLon: 77.21,
    blockedPhoneHashes: [],
    acceptedFriendUids: [],
    acceptedFriendNames: [],
    createdAt: now,
    updatedAt: now,
  };
}

function buildDiscoveryDoc(uid, discoverable = true, now = pastDate()) {
  return {
    userId: uid,
    name: uid === ALICE_UID ? "Alice" : "Bob",
    age: 23,
    bio: "Coffee and music",
    interests: "Music, Travel",
    emoji: "😊",
    note: "Hello!",
    discoverable,
    online: true,
    approxLat: 28.61,
    approxLon: 77.21,
    blockedPhoneHashes: [],
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated requests are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("discovery_profiles").where("discoverable", "==", true).get());
  await assertFails(unauthDb.collection("groups").where("discoverable", "==", true).get());
  await assertFails(unauthDb.collection("companions").where("active", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(buildUserDoc(ALICE_UID)));
});

test("User profile & private PII subcollection enforce owner-only isolation and reject ghost/future fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(buildUserDoc(ALICE_UID, now)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      phoneNumber: "+919876543210",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Updated bio",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ bio: "Hacked", updatedAt: pastDate(1000) }));

  // Ghost field & future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Family contacts subcollection enforces owner isolation and valid phone length", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_contacts").doc("fc_1").set({
      userId: ALICE_UID,
      phoneNumber: "+919876543210",
      phoneHash: "a1b2c3d4e5f607080910111213141516",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("family_contacts").get());

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("family_contacts").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_contacts").doc("fc_bad").set({
      userId: ALICE_UID,
      phoneNumber: "123",
      phoneHash: "short",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Discovery profiles enforce opt-in visibility and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(aliceDb.collection("discovery_profiles").doc(ALICE_UID).set(buildDiscoveryDoc(ALICE_UID, true, now)));
  await assertSucceeds(bobDb.collection("discovery_profiles").doc(BOB_UID).set(buildDiscoveryDoc(BOB_UID, false, now)));

  // Aligned list query succeeds
  await assertSucceeds(bobDb.collection("discovery_profiles").where("discoverable", "==", true).get());
  // Unfiltered list query fails
  await assertFails(bobDb.collection("discovery_profiles").get());
  // Non-discoverable user cannot be fetched by others
  await assertFails(aliceDb.collection("discovery_profiles").doc(BOB_UID).get());
  // Owner can still read own hidden discovery profile
  await assertSucceeds(bobDb.collection("discovery_profiles").doc(BOB_UID).get());
});

test("Friend requests & private chat with messages enforce participant membership and terminal status", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate();

  await assertSucceeds(bobDb.collection("discovery_profiles").doc(BOB_UID).set(buildDiscoveryDoc(BOB_UID, true, now)));

  const reqId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("friend_requests").doc(reqId).set({
      fromUid: ALICE_UID,
      toUid: BOB_UID,
      fromName: "Alice",
      fromAge: 23,
      fromEmoji: "😊",
      fromInterests: "Music",
      fromNote: "Hi!",
      toName: "Bob",
      toEmoji: "🧑🏻",
      participantUids: [ALICE_UID, BOB_UID],
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Sender cannot accept own request
  await assertFails(
    aliceDb.collection("friend_requests").doc(reqId).update({
      status: "accepted",
      updatedAt: pastDate(1000),
    })
  );

  // Recipient can accept once
  await assertSucceeds(
    bobDb.collection("friend_requests").doc(reqId).update({
      status: "accepted",
      updatedAt: pastDate(1000),
    })
  );

  // Terminal lock: cannot revert accepted -> declined
  await assertFails(
    bobDb.collection("friend_requests").doc(reqId).update({
      status: "declined",
      updatedAt: pastDate(500),
    })
  );

  // Batched chat + welcome message creation works via existsAfter/getAfter
  const chatId = `${ALICE_UID}_${BOB_UID}`;
  const batch = bobDb.batch();
  batch.set(bobDb.collection("chats").doc(chatId), {
    participantUids: [ALICE_UID, BOB_UID],
    user1Uid: ALICE_UID,
    user1Name: "Alice",
    user1Emoji: "😊",
    user2Uid: BOB_UID,
    user2Name: "Bob",
    user2Emoji: "🧑🏻",
    lastMessageText: "Say hello!",
    lastMessageSenderUid: BOB_UID,
    messageCount: 1,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_1"), {
    memberUids: [ALICE_UID, BOB_UID],
    senderUid: BOB_UID,
    senderName: "Bob",
    text: "Say hello!",
    reaction: "",
    callLog: false,
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Participant queries succeed; outsider Charlie fails
  await assertSucceeds(aliceDb.collection("chats").where("participantUids", "array-contains", ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(charlieDb.collection("chats").doc(chatId).get());
  await assertFails(charlieDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").get());
  await assertFails(charlieDb.collection("chats").doc(chatId).collection("messages").get());

  // Alice can react to Bob's message, cannot unsend Bob's message
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").update({
      reaction: "❤️",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").delete());
  await assertSucceeds(bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").delete());
});

test("Groups enforce join/leave/admin boundaries and message membership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_1").set({
      name: "Indie Music",
      desc: "Playlists and gigs",
      icon: "🎧",
      adminUid: ALICE_UID,
      memberUids: [ALICE_UID],
      invitedHandles: [],
      memberCount: 1,
      discoverable: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Aligned group list query
  await assertSucceeds(bobDb.collection("groups").where("discoverable", "==", true).get());
  await assertFails(bobDb.collection("groups").get());

  // Non-member Bob cannot message before joining
  await assertFails(
    bobDb.collection("groups").doc("grp_1").collection("messages").doc("gm_1").set({
      memberUids: [ALICE_UID, BOB_UID],
      senderUid: BOB_UID,
      senderName: "Bob",
      text: "Sneak in",
      reaction: "",
      callLog: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob joins properly
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      memberCount: 2,
      updatedAt: pastDate(1000),
    })
  );

  // Bob can now send group message & read group messages
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_1").collection("messages").doc("gm_2").set({
      memberUids: [ALICE_UID, BOB_UID],
      senderUid: BOB_UID,
      senderName: "Bob",
      text: "Hey everyone!",
      reaction: "",
      callLog: false,
      createdAt: pastDate(900),
      updatedAt: pastDate(900),
    })
  );
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_1").collection("messages").where("memberUids", "array-contains", BOB_UID).get()
  );

  // Bob cannot delete group; Alice (admin) can
  await assertFails(bobDb.collection("groups").doc("grp_1").delete());
  await assertSucceeds(aliceDb.collection("groups").doc("grp_1").delete());
});

test("Posts and Stories enforce visibleToUids privacy and bounded likes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorUid: ALICE_UID,
      authorName: "Alice",
      title: "Coffee walk",
      date: "2026-12-01",
      time: "16:00",
      place: "Blue Tokai",
      note: "Join if free",
      radiusKm: 3,
      recipientUids: [BOB_UID],
      recipientNames: ["Bob"],
      visibleToUids: [ALICE_UID, BOB_UID],
      likedByUids: [],
      likesCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("posts").where("visibleToUids", "array-contains", BOB_UID).get());
  await assertFails(charlieDb.collection("posts").doc("post_1").get());

  // Bob likes post
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likedByUids: [BOB_UID],
      likesCount: 1,
      updatedAt: pastDate(500),
    })
  );
  // Fake like inflation (+5) rejected
  await assertFails(
    aliceDb.collection("posts").doc("post_1").update({
      likedByUids: [BOB_UID, ALICE_UID],
      likesCount: 99,
      updatedAt: pastDate(400),
    })
  );

  await assertSucceeds(
    aliceDb.collection("stories").doc("st_1").set({
      authorUid: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "😊",
      text: "Sunny evening",
      visibleToUids: [ALICE_UID, BOB_UID],
      likedByUids: [],
      viewerNames: [],
      expiresAtMillis: Date.now() + 86400000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("stories").where("visibleToUids", "array-contains", BOB_UID).get());
  await assertFails(charlieDb.collection("stories").doc("st_1").get());
});

test("Companions & Bookings enforce verified atomic rating and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("companions").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice",
      age: 23,
      emoji: "😊",
      interest: "Coffee · Museums",
      pricePerDay: 900,
      ratingSum: 0,
      reviews: 0,
      rating: 0.0,
      active: true,
      blockedPhoneHashes: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("companions").where("active", "==", true).get());

  // Bob books Alice
  await assertSucceeds(
    bobDb.collection("companion_bookings").doc("bk_1").set({
      renterUid: BOB_UID,
      renterName: "Bob",
      companionUid: ALICE_UID,
      companionName: "Alice",
      participantUids: [BOB_UID, ALICE_UID],
      pricePerDay: 900,
      date: "2026-12-02",
      startTime: "11:00",
      status: "requested",
      rated: false,
      ratingGiven: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot rate before completed
  await assertFails(
    bobDb.collection("companion_bookings").doc("bk_1").update({
      rated: true,
      ratingGiven: 5,
      updatedAt: pastDate(500),
    })
  );

  // Fake direct rating without booking batch fails
  await assertFails(
    bobDb.collection("companions").doc(ALICE_UID).update({
      ratingSum: 5,
      reviews: 1,
      rating: 5.0,
      lastRatedBookingId: "bk_1",
      updatedAt: pastDate(500),
    })
  );

  // Complete booking
  await assertSucceeds(
    bobDb.collection("companion_bookings").doc("bk_1").update({
      status: "completed",
      updatedAt: pastDate(400),
    })
  );

  // Atomic batch rating succeeds!
  const rateBatch = bobDb.batch();
  rateBatch.update(bobDb.collection("companion_bookings").doc("bk_1"), {
    rated: true,
    ratingGiven: 5,
    updatedAt: pastDate(200),
  });
  rateBatch.update(bobDb.collection("companions").doc(ALICE_UID), {
    ratingSum: 5,
    reviews: 1,
    rating: 5.0,
    lastRatedBookingId: "bk_1",
    updatedAt: pastDate(200),
  });
  await assertSucceeds(rateBatch.commit());

  // Terminal lock: cannot rate the same booking again
  await assertFails(
    bobDb.collection("companion_bookings").doc("bk_1").update({
      ratingGiven: 1,
      updatedAt: pastDate(100),
    })
  );
});

test("Call signaling enforces ringing -> connected -> ended lifecycle and participant isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").set({
      callerUid: ALICE_UID,
      callerName: "Alice",
      callerEmoji: "😊",
      calleeUid: BOB_UID,
      calleeName: "Bob",
      calleeEmoji: "🧑🏻",
      participantUids: [ALICE_UID, BOB_UID],
      callType: "VIDEO",
      status: "ringing",
      chatId: `${ALICE_UID}_${BOB_UID}`,
      groupId: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(charlieDb.collection("calls").doc("call_1").get());
  await assertSucceeds(bobDb.collection("calls").where("participantUids", "array-contains", BOB_UID).get());
  await assertSucceeds(bobDb.collection("calls").doc("call_1").update({ status: "connected", updatedAt: pastDate(400) }));
  await assertSucceeds(aliceDb.collection("calls").doc("call_1").update({ status: "ended", updatedAt: pastDate(200) }));

  // Terminal lock: ended call cannot restart
  await assertFails(bobDb.collection("calls").doc("call_1").update({ status: "connected", updatedAt: pastDate(100) }));
});

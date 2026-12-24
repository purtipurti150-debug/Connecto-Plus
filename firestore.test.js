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
const CHARLIE_UID = "charlie_789";
const ADMIN_UID = "admin_999";
const ADMIN_EMAIL = "purtipurti150@gmail.com";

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

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("communities").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      targetType: "user",
      targetId: BOB_UID,
      reason: "spam",
      details: "Spamming links",
      status: "pending",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile, private PII settings, and notifications are strictly owner-only (even from admins)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate(5000);

  // Atomic batch creating profile + private settings
  const onboardingBatch = aliceDb.batch();
  onboardingBatch.set(aliceDb.collection("users").doc(ALICE_UID), {
    userId: ALICE_UID,
    handle: "ananya_sharma",
    displayName: "अनन्या शर्मा",
    avatarKey: "photo_community_culture",
    bio: "समुदाय और संगीत प्रेमी",
    bioVisible: true,
    ageConfirmed: true,
    language: "hi",
    interests: ["संस्कृति", "संगीत"],
    profileCompleted: true,
    createdAt: now,
    updatedAt: now,
  });
  onboardingBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("settings"), {
    userId: ALICE_UID,
    email: "ananya@example.com",
    notifyCommunities: true,
    notifyMessages: true,
    notifyModeration: true,
    allowVoiceInvites: true,
    discoverableInCommunities: true,
    blockedUserIds: [],
    updatedAt: now,
  });
  await assertSucceeds(onboardingBatch.commit());

  // Partial update on profile succeeds; immutable userId/createdAt cannot change
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "अनन्या एस",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Cross-user AND admin read/list/write blocked on /users and /private
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(realAdminDb.collection("users").doc(ALICE_UID).get());
  await assertFails(realAdminDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").get());
  await assertFails(realAdminDb.collection("users").get());

  // Strictly owner-only notifications + batch mark-all-read
  await assertSucceeds(
    aliceDb.collection("notifications").doc("notif_1").set({
      userId: ALICE_UID,
      category: "community",
      titleHi: "स्वागत",
      titleEn: "Welcome",
      bodyHi: "कनेक्टो प्लस में स्वागत है",
      bodyEn: "Welcome to Connecto Plus",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("notifications").where("userId", "==", ALICE_UID).orderBy("createdAt", "desc").limit(30).get()
  );
  const readBatch = aliceDb.batch();
  readBatch.update(aliceDb.collection("notifications").doc("notif_1"), {
    read: true,
    updatedAt: pastDate(500),
  });
  await assertSucceeds(readBatch.commit());

  await assertFails(bobDb.collection("notifications").doc("notif_1").get());
  await assertFails(realAdminDb.collection("notifications").doc("notif_1").get());
  await assertFails(
    bobDb.collection("notifications").doc("notif_forged").set({
      userId: ALICE_UID,
      category: "community",
      titleHi: "फ़र्ज़ी",
      titleEn: "Forged",
      bodyHi: "स्पैम",
      bodyEn: "Spam",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Atomic community creation/join/leave, counter tamper guard, and member-only group messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(8000);

  // Atomic community + owner membership batch succeeds
  const createBatch = aliceDb.batch();
  createBatch.set(aliceDb.collection("communities").doc("comm_music"), {
    ownerId: ALICE_UID,
    nameHi: "भारतीय संगीत मंच",
    nameEn: "Indian Music Circle",
    descriptionHi: "शास्त्रीय और आधुनिक संगीत पर चर्चा।",
    descriptionEn: "Discuss classical and modern music.",
    category: "music",
    visibility: "public",
    status: "active",
    bannerKey: "photo_creator_spotlight",
    memberCount: 1,
    moderatorUids: [ALICE_UID],
    guidelinesHi: "सभ्य भाषा का प्रयोग करें।",
    guidelinesEn: "Keep discussions respectful.",
    createdAt: now,
    updatedAt: now,
  });
  createBatch.set(aliceDb.collection("community_members").doc("comm_music_" + ALICE_UID), {
    communityId: "comm_music",
    userId: ALICE_UID,
    displayName: "अनन्या",
    handle: "ananya_sharma",
    avatarKey: "photo_community_culture",
    role: "owner",
    status: "active",
    joinedAt: now,
    updatedAt: now,
  });
  await assertSucceeds(createBatch.commit());

  // Bob cannot tamper with memberCount without creating his own membership doc
  await assertFails(
    bobDb.collection("communities").doc("comm_music").update({
      memberCount: 99,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("communities").doc("comm_music").update({
      memberCount: 2,
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot self-promote to moderator when joining
  await assertFails(
    bobDb.collection("community_members").doc("comm_music_" + BOB_UID).set({
      communityId: "comm_music",
      userId: BOB_UID,
      displayName: "बॉब",
      handle: "bob_k",
      avatarKey: "photo_lifestyle_hub",
      role: "moderator",
      status: "active",
      joinedAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot send or list messages before joining
  await assertFails(
    bobDb.collection("messages").doc("msg_unauth").set({
      communityId: "comm_music",
      senderId: BOB_UID,
      senderName: "बॉब",
      senderAvatarKey: "photo_lifestyle_hub",
      text: "Hello before joining",
      messageType: "text",
      status: "active",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("messages").where("communityId", "==", "comm_music").where("status", "==", "active").get()
  );

  // Bob joins as member + increments memberCount atomically
  const joinBatch = bobDb.batch();
  joinBatch.set(bobDb.collection("community_members").doc("comm_music_" + BOB_UID), {
    communityId: "comm_music",
    userId: BOB_UID,
    displayName: "बॉब",
    handle: "bob_k",
    avatarKey: "photo_lifestyle_hub",
    role: "member",
    status: "active",
    joinedAt: now,
    updatedAt: now,
  });
  joinBatch.update(bobDb.collection("communities").doc("comm_music"), {
    memberCount: 2,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(joinBatch.commit());

  // Member Bob can send & list ordered messages; non-member Charlie still cannot read messages
  await assertSucceeds(
    bobDb.collection("messages").doc("msg_1").set({
      communityId: "comm_music",
      senderId: BOB_UID,
      senderName: "बॉब",
      senderAvatarKey: "photo_lifestyle_hub",
      text: "नमस्ते सभी को!",
      messageType: "text",
      status: "active",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb
      .collection("messages")
      .where("communityId", "==", "comm_music")
      .where("status", "==", "active")
      .orderBy("createdAt", "desc")
      .limit(40)
      .get()
  );
  await assertFails(
    charlieDb.collection("messages").where("communityId", "==", "comm_music").where("status", "==", "active").get()
  );

  // Ordered public community query succeeds; unfiltered list fails
  await assertSucceeds(
    bobDb
      .collection("communities")
      .where("visibility", "==", "public")
      .where("status", "==", "active")
      .orderBy("memberCount", "desc")
      .limit(20)
      .get()
  );
  await assertFails(bobDb.collection("communities").get());

  // Muted/banned Bob cannot send messages or update profile when banned
  await assertSucceeds(
    aliceDb.collection("community_members").doc("comm_music_" + BOB_UID).update({
      status: "banned",
      updatedAt: pastDate(800),
    })
  );
  await assertFails(
    bobDb.collection("messages").doc("msg_banned").set({
      communityId: "comm_music",
      senderId: BOB_UID,
      senderName: "बॉब",
      senderAvatarKey: "photo_lifestyle_hub",
      text: "Should be rejected",
      messageType: "text",
      status: "active",
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("community_members").doc("comm_music_" + BOB_UID).update({
      displayName: "Hacker",
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    bobDb.collection("messages").where("communityId", "==", "comm_music").where("status", "==", "active").get()
  );

  // Leaving community + decrementing memberCount atomically succeeds
  const leaveBatch = bobDb.batch();
  leaveBatch.delete(bobDb.collection("community_members").doc("comm_music_" + BOB_UID));
  leaveBatch.update(bobDb.collection("communities").doc("comm_music"), {
    memberCount: 1,
    updatedAt: pastDate(300),
  });
  await assertSucceeds(leaveBatch.commit());
});

test("Voice rooms atomic creation/join, counter guard, lock/ended enforcement, and role/mute rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(8000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("communities").doc("comm_tech").set({
      ownerId: ALICE_UID,
      nameHi: "टेक चर्चा",
      nameEn: "Tech Talks",
      descriptionHi: "टेक्नोलॉजी और एआई चर्चा।",
      descriptionEn: "Tech and engineering discussions.",
      category: "tech",
      visibility: "public",
      status: "active",
      bannerKey: "photo_city_stories",
      memberCount: 1,
      moderatorUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    });
  });

  // Atomic voice room + host participant creation succeeds
  const createRoomBatch = aliceDb.batch();
  createRoomBatch.set(aliceDb.collection("voice_rooms").doc("room_1"), {
    communityId: "comm_tech",
    hostId: ALICE_UID,
    hostName: "अनन्या",
    titleHi: "शाम की टेक गोष्ठी",
    titleEn: "Evening Tech Lounge",
    topicHi: "Android और Kotlin Compose",
    topicEn: "Android & Kotlin Compose",
    status: "live",
    locked: false,
    speakerLimit: 6,
    participantCount: 1,
    moderatorUids: [ALICE_UID],
    createdAt: now,
    updatedAt: now,
  });
  createRoomBatch.set(aliceDb.collection("voice_rooms").doc("room_1").collection("participants").doc(ALICE_UID), {
    roomId: "room_1",
    userId: ALICE_UID,
    displayName: "अनन्या",
    avatarKey: "photo_community_culture",
    role: "host",
    muted: true,
    handRaised: false,
    speaking: false,
    joinedAt: now,
    updatedAt: now,
  });
  await assertSucceeds(createRoomBatch.commit());

  // Bob cannot tamper with participantCount alone
  await assertFails(
    bobDb.collection("voice_rooms").doc("room_1").update({
      participantCount: 50,
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot join directly as unmuted speaker
  await assertFails(
    bobDb.collection("voice_rooms").doc("room_1").collection("participants").doc(BOB_UID).set({
      roomId: "room_1",
      userId: BOB_UID,
      displayName: "बॉब",
      avatarKey: "photo_lifestyle_hub",
      role: "speaker",
      muted: false,
      handRaised: false,
      speaking: false,
      joinedAt: now,
      updatedAt: now,
    })
  );

  // Bob joins safely as muted listener in atomic batch with participantCount + 1
  const joinRoomBatch = bobDb.batch();
  joinRoomBatch.set(bobDb.collection("voice_rooms").doc("room_1").collection("participants").doc(BOB_UID), {
    roomId: "room_1",
    userId: BOB_UID,
    displayName: "बॉब",
    avatarKey: "photo_lifestyle_hub",
    role: "listener",
    muted: true,
    handRaised: false,
    speaking: false,
    joinedAt: now,
    updatedAt: now,
  });
  joinRoomBatch.update(bobDb.collection("voice_rooms").doc("room_1"), {
    participantCount: 2,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(joinRoomBatch.commit());

  // Ordered subcollection list succeeds without redundant roomId filter
  await assertSucceeds(
    bobDb.collection("voice_rooms").doc("room_1").collection("participants").orderBy("joinedAt", "asc").limit(60).get()
  );

  // Bob cannot self-promote to speaker; Host Alice can promote Bob
  await assertFails(
    bobDb.collection("voice_rooms").doc("room_1").collection("participants").doc(BOB_UID).update({
      role: "speaker",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("voice_rooms").doc("room_1").collection("participants").doc(BOB_UID).update({
      role: "speaker",
      muted: false,
      updatedAt: pastDate(500),
    })
  );

  // Locking room prevents new listener joins
  await assertSucceeds(
    aliceDb.collection("voice_rooms").doc("room_1").update({
      locked: true,
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    charlieDb.collection("voice_rooms").doc("room_1").collection("participants").doc(CHARLIE_UID).set({
      roomId: "room_1",
      userId: CHARLIE_UID,
      displayName: "चार्ली",
      avatarKey: "photo_city_stories",
      role: "listener",
      muted: true,
      handRaised: false,
      speaking: false,
      joinedAt: now,
      updatedAt: now,
    })
  );
});

test("Atomic report + notification submission, email spoofing guard, and admin moderation actions", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const now = pastDate(4000);
  const reportBatch = bobDb.batch();
  reportBatch.set(bobDb.collection("reports").doc("rep_1"), {
    reporterId: BOB_UID,
    targetType: "message",
    targetId: "msg_bad",
    reason: "spam",
    details: "अवांछित प्रचार लिंक भेजा गया।",
    status: "pending",
    createdAt: now,
    updatedAt: now,
  });
  reportBatch.set(bobDb.collection("notifications").doc("notif_rep_1"), {
    userId: BOB_UID,
    category: "moderation",
    titleHi: "रिपोर्ट प्राप्त हुई",
    titleEn: "Report Received",
    bodyHi: "आपकी सुरक्षा रिपोर्ट सफलतापूर्वक दर्ज कर ली गई है।",
    bodyEn: "Your safety report has been logged for moderator review.",
    read: false,
    targetType: "safety_center",
    targetId: "rep_1",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(reportBatch.commit());

  // Non-admin & unverified-email spoof admin cannot list all reports or resolve them
  await assertFails(bobDb.collection("reports").get());
  await assertFails(spoofAdminDb.collection("reports").get());
  await assertFails(
    spoofAdminDb.collection("reports").doc("rep_1").update({
      status: "resolved",
      reviewedBy: "spoof_1",
      updatedAt: pastDate(500),
    })
  );

  // Reporter can query their own reports; verified admin can list all and batch-resolve + log action
  await assertSucceeds(
    bobDb.collection("reports").where("reporterId", "==", BOB_UID).orderBy("createdAt", "desc").limit(30).get()
  );
  await assertSucceeds(realAdminDb.collection("reports").orderBy("createdAt", "desc").limit(30).get());

  const adminBatch = realAdminDb.batch();
  adminBatch.set(realAdminDb.collection("moderation_actions").doc("act_1"), {
    moderatorId: ADMIN_UID,
    moderatorName: "Admin",
    targetType: "message",
    targetId: "msg_bad",
    actionType: "remove_message",
    reason: "Spam link removed",
    reportId: "rep_1",
    createdAt: pastDate(500),
  });
  adminBatch.update(realAdminDb.collection("reports").doc("rep_1"), {
    status: "resolved",
    reviewedBy: ADMIN_UID,
    updatedAt: pastDate(500),
  });
  await assertSucceeds(adminBatch.commit());
});

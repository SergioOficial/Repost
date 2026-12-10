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

function buildProfilePayload(uid, username, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    username,
    usernameLower: username.toLowerCase(),
    displayName: "Alice RPOST",
    bio: "Hola RPOST",
    accountType: "USER",
    activeBadge: "GREEN",
    earlyAdopterGreen: true,
    followersCount: 0,
    followingCount: 1,
    postsCount: 0,
    whoCanReply: "EVERYONE",
    whoCanView: "EVERYONE",
    likesPublic: true,
    isOfficial: false,
    discoverable: true,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function buildPostPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    authorId: uid,
    authorUsername: "alice99",
    authorDisplayName: "Alice RPOST",
    authorBadge: "GREEN",
    authorAccountType: "USER",
    content: "Probando #tecnologia en RPOST!",
    language: "es",
    category: "Tecnología",
    promotion: false,
    hashtags: ["tecnologia"],
    mediaUrls: [],
    mediaType: "NONE",
    pollOptions: [],
    pollVotes: [],
    pollExpiresAtMillis: 0,
    whoCanView: "EVERYONE",
    whoCanReply: "EVERYONE",
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    quotesCount: 0,
    viewsCount: 0,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

test("Unauthenticated user: denied across profiles, users, posts, notifications", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("profiles").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("posts").where("whoCanView", "==", "EVERYONE").get()
  );
  await assertFails(
    unauthDb.collection("notifications").where("recipientId", "==", ALICE_UID).get()
  );
});

test("User PII isolation: Alice can read/write own users/{uid}, Bob cannot", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      birthDateIso: "2000-05-12",
      defaultLanguage: "es",
      understoodLanguages: ["es", "en"],
      autoTranslateEnabled: true,
      interestCategories: ["Tecnología", "Ciencia"],
      darkTheme: true,
      onboardingCompleted: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ defaultLanguage: "en" })
  );
});

test("Public profiles: prevent badge spoofing (WHITE/AI) and ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).set(
      buildProfilePayload(ALICE_UID, "alice99", { activeBadge: "WHITE" })
    )
  );
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).set(
      buildProfilePayload(ALICE_UID, "alice99", { isOfficial: true })
    )
  );
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).set(
      buildProfilePayload(ALICE_UID, "alice99", { ghostField: true })
    )
  );

  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE_UID).set(
      buildProfilePayload(ALICE_UID, "alice99")
    )
  );

  await assertSucceeds(
    aliceDb.collection("profiles").where("discoverable", "==", true).get()
  );
  await assertFails(aliceDb.collection("profiles").get());
});

test("Posts: enforce character limits by accountType, Promotion exclusivity, and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Normal USER > 280 chars fails
  await assertFails(
    aliceDb.collection("posts").doc("post_long").set(
      buildPostPayload(ALICE_UID, { content: "a".repeat(281) })
    )
  );

  // Normal USER cannot publish Promotion
  await assertFails(
    aliceDb.collection("posts").doc("post_promo").set(
      buildPostPayload(ALICE_UID, { promotion: true, category: "Promoción" })
    )
  );

  // PROFESSIONAL up to 1000 chars and Promotion succeeds
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_pro").set(
      buildPostPayload(ALICE_UID, {
        authorAccountType: "PROFESSIONAL",
        content: "a".repeat(600),
        promotion: true,
        category: "Promoción",
        externalLink: "https://rpost.app",
      })
    )
  );

  // Filtered query succeeds, unfiltered fails
  await assertSucceeds(
    bobDb.collection("posts").where("whoCanView", "==", "EVERYONE").get()
  );
  await assertFails(bobDb.collection("posts").get());

  // Bob cannot delete Alice's post
  await assertFails(bobDb.collection("posts").doc("post_pro").delete());
});

test("Comments & @RpostAi reply ownership and translation cache", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set(buildPostPayload(ALICE_UID))
  );

  // Bob comments normally
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorUsername: "bob456",
      authorDisplayName: "Bob",
      authorBadge: "NONE",
      content: "@RpostAi qué opinas de #tecnologia?",
      likesCount: 0,
      pinned: false,
      aiReply: false,
      triggeredByUserId: BOB_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob cannot spoof Alice as comment author
  await assertFails(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_spoof").set({
      postId: "post_1",
      authorId: ALICE_UID,
      authorUsername: "alice99",
      authorDisplayName: "Alice",
      authorBadge: "GREEN",
      content: "Spoofed!",
      likesCount: 0,
      pinned: false,
      aiReply: false,
      triggeredByUserId: BOB_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // @RpostAi reply triggered by Bob succeeds
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c2").set({
      postId: "post_1",
      parentCommentId: "c1",
      authorId: "rpost_ai",
      authorUsername: "RpostAi",
      authorDisplayName: "RPOST AI",
      authorBadge: "AI",
      content: "La tecnología avanza rápido en RPOST.",
      likesCount: 0,
      pinned: false,
      aiReply: true,
      triggeredByUserId: BOB_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Post author Alice can pin c1
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").collection("comments").doc("c1").update({
      pinned: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Translation cache write & read
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("translations").doc("en").set({
      postId: "post_1",
      languageCode: "en",
      sourceLanguage: "es",
      translatedText: "Testing #technology on RPOST!",
      translatedBy: BOB_UID,
      createdAt: past,
    })
  );
});

test("Notifications & Professional Stats strictly scoped to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    bobDb.collection("notifications").doc("n1").set({
      recipientId: ALICE_UID,
      actorId: BOB_UID,
      actorUsername: "bob456",
      actorDisplayName: "Bob",
      type: "LIKE",
      postId: "post_1",
      message: "Le gustó tu publicación",
      read: false,
      createdAt: past,
    })
  );

  // Alice reads own notifications, Bob cannot list Alice's notifications
  await assertSucceeds(
    aliceDb.collection("notifications").where("recipientId", "==", ALICE_UID).get()
  );
  await assertFails(
    bobDb.collection("notifications").where("recipientId", "==", ALICE_UID).get()
  );

  // Professional stats isolated to owner
  await assertSucceeds(
    aliceDb.collection("stats_professional").doc(ALICE_UID).set({
      userId: ALICE_UID,
      views7d: 120,
      interactions7d: 34,
      newFollowers7d: 8,
      dailyViews: [10, 15, 20, 18, 22, 17, 18],
      updatedAt: past,
    })
  );
  await assertFails(bobDb.collection("stats_professional").doc(ALICE_UID).get());
});

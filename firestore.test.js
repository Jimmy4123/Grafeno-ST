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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function futureDate(offsetMs = 60000) {
  return new Date(Date.now() + offsetMs);
}

function validFrameConfig() {
  return {
    shape: "SQUIRCLE",
    strokeStyle: "ROTATING_GRADIENT",
    primaryColorHex: "#33C9FF",
    secondaryColorHex: "#7B4DFF",
    tertiaryColorHex: "#22C55E",
    strokeWidthDp: 3.5,
    glowRadiusDp: 14.0,
    doubleRing: true,
    ornament: "CORNER_SPARKS",
    speedMultiplier: 1.25,
  };
}

function validEffectConfig() {
  return {
    effectType: "ORBIT_HALO",
    accentColorHex: "#33C9FF",
    secondaryColorHex: "#7B4DFF",
    speedMultiplier: 1.2,
    intensity: 0.75,
  };
}

function validBannerGradientConfig(style = "SOFT_FADE") {
  return {
    style,
    topColorHex: "#060E1F",
    midColorHex: "#0A1A36",
    bottomColorHex: "#060B16",
    accentColorHex: "#38BDF8",
    coverage: 0.72,
    intensity: 0.92,
    patternScale: 1.0,
    animated: true,
  };
}

function validUserProfilePayload(uid) {
  const ts = pastDate();
  return {
    userId: uid,
    displayName: "Usuario Kori",
    email: "usuario@example.com",
    photoUrl: "https://lh3.googleusercontent.com/a/avatar",
    themePresetId: "cristal_artico",
    preferredAudio: "SUB",
    preferredServer: "HLS",
    seekSeconds: 10,
    autoPlayNext: true,
    compactGrid: false,
    dailyGoalMinutes: 60,
    updatedAtMs: Date.now(),
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSavedAnimePayload(uid, slug = "sousou-no-frieren") {
  const ts = pastDate();
  return {
    userId: uid,
    slug,
    animeId: "197",
    title: "Sousou no Frieren",
    synopsis: "La maga elfa Frieren emprende un nuevo viaje.",
    categoryId: 1,
    categoryName: "TV Anime",
    posterUrl: "https://cdn.animeav1.com/covers/197.jpg",
    score: 9.1,
    episodesCount: 28,
    watchStatus: "WATCHING",
    lastWatchedEpisode: 4,
    addedAtMs: Date.now() - 100000,
    updatedAtMs: Date.now(),
    createdAt: ts,
    updatedAt: ts,
  };
}

function validWatchHistoryPayload(uid, slug = "sousou-no-frieren", ep = 4) {
  const ts = pastDate();
  return {
    userId: uid,
    entryKey: `${slug}_ep_${ep}`,
    slug,
    animeTitle: "Sousou no Frieren",
    posterUrl: "https://cdn.animeav1.com/covers/197.jpg",
    categoryId: 1,
    episodeNumber: ep,
    positionMs: 420000,
    durationMs: 1440000,
    watchedAtMs: Date.now(),
    completed: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPlaybackSessionPayload(uid, sessionKey = "1700000000000_sousou_no_frieren_1") {
  const ts = pastDate();
  const start = Date.now() - 120000;
  return {
    userId: uid,
    sessionKey,
    slug: "sousou-no-frieren",
    animeTitle: "Sousou no Frieren",
    posterUrl: "https://cdn.animeav1.com/covers/197.jpg",
    categoryId: 1,
    episodeNumber: 4,
    startedAtMs: start,
    endedAtMs: start + 60000,
    watchedDurationMs: 60000,
    playbackSpeed: 1.0,
    dayKey: 20261217,
    hourOfDay: 14,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPublicProfilePayload(uid) {
  const ts = pastDate();
  return {
    userId: uid,
    username: "AliceArtica",
    bio: "Coleccionando fantasía y ciencia ficción.",
    avatarType: "PRESET",
    avatarValue: "avatar_arctic_kitsune",
    bannerType: "PRESET",
    bannerValue: "banner_aurora_sky",
    showPublicLibrary: true,
    visibleStatuses: ["WATCHING", "COMPLETED"],
    badges: ["Coleccionista", "Mecha"],
    activeFrame: validFrameConfig(),
    activeEffect: validEffectConfig(),
    savedCount: 12,
    watchingCount: 4,
    completedCount: 6,
    watchedEpisodesCount: 84,
    updatedAtMs: Date.now(),
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPublicLibraryPayload(uid, slug = "sousou-no-frieren") {
  const ts = pastDate();
  return {
    userId: uid,
    slug,
    title: "Sousou no Frieren",
    categoryId: 1,
    categoryName: "TV Anime",
    posterUrl: "https://cdn.animeav1.com/covers/197.jpg",
    score: 9.1,
    episodesCount: 28,
    watchStatus: "WATCHING",
    lastWatchedEpisode: 8,
    updatedAtMs: Date.now(),
    createdAt: ts,
    updatedAt: ts,
  };
}

function validCommunityCosmeticPayload(cosmeticId, authorId) {
  const ts = pastDate();
  return {
    cosmeticId,
    authorId,
    authorName: "AliceArtica",
    name: "Halo Boreal",
    description: "Marco squircle con destellos polares.",
    kind: "BUNDLE",
    frameConfig: validFrameConfig(),
    effectConfig: validEffectConfig(),
    usageCount: 0,
    updatedAtMs: Date.now(),
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user: cannot read or write private collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saved_anime").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_anime")
      .doc("sousou-no-frieren")
      .set(validSavedAnimePayload(ALICE_UID))
  );
});

test("UserProfile: owner can create, read, and partially update; cross-user and spoofing fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const aliceProfileRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(aliceProfileRef.set(validUserProfilePayload(ALICE_UID)));
  await assertSucceeds(aliceProfileRef.get());

  await assertSucceeds(
    aliceProfileRef.update({
      themePresetId: "obsidiana",
      preferredAudio: "DUB",
      dailyGoalMinutes: 90,
      updatedAtMs: Date.now(),
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(aliceDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      themePresetId: "hijack",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceProfileRef.update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    aliceProfileRef.update({
      isAdmin: true,
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    aliceProfileRef.update({
      themePresetId: "azul_abisal",
      updatedAt: futureDate(),
    })
  );
});

test("SavedAnime: owner CRUD + list empty subcollection + reject @DocumentId field and invalid enum", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceCol = aliceDb.collection("users").doc(ALICE_UID).collection("saved_anime");

  await assertSucceeds(aliceCol.get());

  const noScorePayload = validSavedAnimePayload(ALICE_UID, "dandadan");
  delete noScorePayload.score;
  await assertSucceeds(aliceCol.doc("dandadan").set(noScorePayload));

  await assertSucceeds(
    aliceCol.doc("sousou-no-frieren").set(validSavedAnimePayload(ALICE_UID, "sousou-no-frieren"))
  );

  await assertSucceeds(
    aliceCol.doc("sousou-no-frieren").update({
      watchStatus: "COMPLETED",
      lastWatchedEpisode: 28,
      updatedAtMs: Date.now(),
      updatedAt: pastDate(500),
    })
  );

  await assertFails(
    aliceCol.doc("frieren_bad").set({
      ...validSavedAnimePayload(ALICE_UID, "frieren_bad"),
      id: "frieren_bad",
    })
  );

  await assertFails(
    aliceCol.doc("bad_enum").set({
      ...validSavedAnimePayload(ALICE_UID, "bad_enum"),
      watchStatus: "DROPPED_INVALID",
    })
  );

  await assertFails(
    aliceCol.doc("sousou-no-frieren").update({
      addedAtMs: 12345,
      updatedAt: pastDate(200),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_anime").get());
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_anime")
      .doc("sousou-no-frieren")
      .delete()
  );

  await assertSucceeds(aliceCol.doc("dandadan").delete());
});

test("WatchHistory: owner CRUD + reject immutable slug/episodeNumber mutation + cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceCol = aliceDb.collection("users").doc(ALICE_UID).collection("watch_history");

  await assertSucceeds(aliceCol.get());
  await assertSucceeds(
    aliceCol.doc("sousou-no-frieren_ep_4").set(validWatchHistoryPayload(ALICE_UID, "sousou-no-frieren", 4))
  );

  await assertSucceeds(
    aliceCol.doc("sousou-no-frieren_ep_4").update({
      positionMs: 1400000,
      watchedAtMs: Date.now(),
      completed: true,
      updatedAt: pastDate(500),
    })
  );

  await assertFails(
    aliceCol.doc("sousou-no-frieren_ep_4").update({
      episodeNumber: 5,
      updatedAt: pastDate(300),
    })
  );

  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("watch_history")
      .doc("sousou-no-frieren_ep_4")
      .get()
  );
});

test("PlaybackSessions: owner create/update/list + bounds enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceCol = aliceDb.collection("users").doc(ALICE_UID).collection("playback_sessions");

  await assertSucceeds(aliceCol.get());
  const sessionId = "sess_1700000000_1";
  await assertSucceeds(
    aliceCol.doc(sessionId).set(validPlaybackSessionPayload(ALICE_UID, sessionId))
  );

  await assertSucceeds(
    aliceCol.doc(sessionId).update({
      endedAtMs: Date.now(),
      watchedDurationMs: 120000,
      playbackSpeed: 1.5,
      updatedAt: pastDate(500),
    })
  );

  await assertFails(
    aliceCol.doc("sess_bad").set({
      ...validPlaybackSessionPayload(ALICE_UID, "sess_bad"),
      watchedDurationMs: 0,
    })
  );
  await assertFails(
    aliceCol.doc("sess_bad_speed").set({
      ...validPlaybackSessionPayload(ALICE_UID, "sess_bad_speed"),
      playbackSpeed: 10.0,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("playback_sessions").get());
});

test("PublicProfiles & PublicLibrary: public readable by guests and others; edits strictly owner-only with nested modular schema bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();

  const alicePublicRef = aliceDb.collection("public_profiles").doc(ALICE_UID);
  await assertSucceeds(alicePublicRef.set(validPublicProfilePayload(ALICE_UID)));

  // Public reads succeed for both guests and other signed-in users
  await assertSucceeds(guestDb.collection("public_profiles").get());
  await assertSucceeds(guestDb.collection("public_profiles").doc(ALICE_UID).get());
  await assertSucceeds(bobDb.collection("public_profiles").doc(ALICE_UID).get());

  // Unauthenticated and cross-user writes fail
  await assertFails(
    guestDb.collection("public_profiles").doc(ALICE_UID).update({
      username: "GuestHijack",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).set(validPublicProfilePayload(BOB_UID))
  );
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      bio: "Hacked",
      updatedAt: pastDate(500),
    })
  );

  // Owner partial update succeeds
  await assertSucceeds(
    alicePublicRef.update({
      username: "Alice_Grafeno",
      bio: "Nueva bio pública.",
      updatedAtMs: Date.now(),
      updatedAt: pastDate(400),
    })
  );

  // Reject ghost field inside activeFrame
  const badFrame = validFrameConfig();
  badFrame.isAdminGlow = true;
  await assertFails(
    alicePublicRef.update({
      activeFrame: badFrame,
      updatedAt: pastDate(300),
    })
  );

  // Reject invalid color hex
  const badColorFrame = validFrameConfig();
  badColorFrame.primaryColorHex = "red";
  await assertFails(
    alicePublicRef.update({
      activeFrame: badColorFrame,
      updatedAt: pastDate(300),
    })
  );

  // Public library CRUD
  const aliceLibCol = alicePublicRef.collection("public_library");
  await assertSucceeds(aliceLibCol.doc("sousou-no-frieren").set(validPublicLibraryPayload(ALICE_UID)));
  await assertSucceeds(guestDb.collection("public_profiles").doc(ALICE_UID).collection("public_library").get());
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).collection("public_library").doc("hack").set(
      validPublicLibraryPayload(BOB_UID, "hack")
    )
  );
  await assertSucceeds(
    aliceLibCol.doc("sousou-no-frieren").update({
      watchStatus: "COMPLETED",
      lastWatchedEpisode: 28,
      updatedAtMs: Date.now(),
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(aliceLibCol.doc("sousou-no-frieren").delete());
});

test("CommunityCosmetics: public read, creator create/edit/delete, and +1 usageCount increment rule", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();

  const cosmeticId = "preset_halo_boreal";
  const aliceRef = aliceDb.collection("community_cosmetics").doc(cosmeticId);

  // Guest cannot create
  await assertFails(
    guestDb.collection("community_cosmetics").doc(cosmeticId).set(
      validCommunityCosmeticPayload(cosmeticId, ALICE_UID)
    )
  );

  // Must start with usageCount == 0 and matching authorId
  await assertFails(
    aliceRef.set({
      ...validCommunityCosmeticPayload(cosmeticId, ALICE_UID),
      usageCount: 500,
    })
  );
  await assertFails(
    aliceRef.set(validCommunityCosmeticPayload(cosmeticId, BOB_UID))
  );

  await assertSucceeds(aliceRef.set(validCommunityCosmeticPayload(cosmeticId, ALICE_UID)));

  // Readable by guest and Bob
  await assertSucceeds(guestDb.collection("community_cosmetics").get());
  await assertSucceeds(bobDb.collection("community_cosmetics").doc(cosmeticId).get());

  // Bob can increment usageCount by exactly +1
  await assertSucceeds(
    bobDb.collection("community_cosmetics").doc(cosmeticId).update({
      usageCount: 1,
      updatedAt: pastDate(300),
    })
  );

  // Bob cannot jump usageCount by +5 or modify name/frameConfig
  await assertFails(
    bobDb.collection("community_cosmetics").doc(cosmeticId).update({
      usageCount: 6,
      updatedAt: pastDate(200),
    })
  );
  await assertFails(
    bobDb.collection("community_cosmetics").doc(cosmeticId).update({
      name: "Stolen Preset",
      updatedAt: pastDate(200),
    })
  );
  await assertFails(bobDb.collection("community_cosmetics").doc(cosmeticId).delete());

  // Author can edit and delete
  await assertSucceeds(
    aliceRef.update({
      name: "Halo Boreal v2",
      updatedAtMs: Date.now(),
      updatedAt: pastDate(150),
    })
  );
  await assertSucceeds(aliceRef.delete());
});

test("PublicProfiles extended showcase fields: currentStatus, banner alignment, frameScale, pinnedFavorites, genreStats", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const alicePublicRef = aliceDb.collection("public_profiles").doc(ALICE_UID);

  await assertSucceeds(
    alicePublicRef.set({
      ...validPublicProfilePayload(ALICE_UID),
      currentStatus: "En maratón nocturno",
      bannerAlignX: 0.35,
      bannerAlignY: -0.45,
      frameScale: 1.08,
      pinnedFavorites: [
        {
          slug: "sousou-no-frieren",
          title: "Sousou no Frieren",
          posterUrl: "https://cdn.example.com/frieren.jpg",
          categoryName: "TV Anime",
          score: 9.2,
        },
      ],
      genreStats: [
        { genre: "Fantasía", count: 6, percentage: 60 },
        { genre: "Aventura", count: 4, percentage: 40 },
      ],
      recentActivityTitle: "Sousou no Frieren",
      recentActivityDetail: "Visto episodio 14",
      totalWatchMinutes: 420,
    })
  );

  // Reject out-of-range frameScale
  await assertFails(
    alicePublicRef.update({
      frameScale: 2.5,
      updatedAt: pastDate(200),
    })
  );

  // Reject ghost top-level field on public_profiles
  await assertFails(
    alicePublicRef.update({
      ghostTopField: "nope",
      updatedAt: pastDate(200),
    })
  );

  // Update adding bannerGradient onto existing profile (migrated user flow)
  await assertSucceeds(
    alicePublicRef.update({
      bannerGradient: validBannerGradientConfig("BLOOD_DRIPS"),
      updatedAtMs: Date.now(),
      updatedAt: pastDate(150),
    })
  );

  // Full 28-key toUpdateMap() payload matching Kotlin CommunityProfileRepository.upsertPublicProfile
  await assertSucceeds(
    alicePublicRef.update({
      username: "AliceArtica",
      bio: "Coleccionando fantasía y ciencia ficción.",
      currentStatus: "Editando degradado",
      avatarType: "PRESET",
      avatarValue: "avatar_arctic_kitsune",
      bannerType: "PRESET",
      bannerValue: "banner_aurora_sky",
      bannerAlignX: 0.15,
      bannerAlignY: -0.25,
      frameScale: 1.05,
      showPublicLibrary: true,
      visibleStatuses: ["WATCHING", "COMPLETED"],
      badges: ["Coleccionista", "Mecha"],
      pinnedFavorites: [
        {
          slug: "sousou-no-frieren",
          title: "Sousou no Frieren",
          posterUrl: "https://cdn.example.com/frieren.jpg",
          categoryName: "TV Anime",
          score: 9.2,
        },
      ],
      genreStats: [
        { genre: "Fantasía", count: 6, percentage: 60 },
      ],
      recentActivityTitle: "Sousou no Frieren",
      recentActivityDetail: "Visto episodio 15",
      totalWatchMinutes: 450,
      activeFrame: validFrameConfig(),
      activeEffect: validEffectConfig(),
      bannerGradient: validBannerGradientConfig("CYBERPUNK_GRID"),
      savedCount: 12,
      watchingCount: 4,
      completedCount: 6,
      watchedEpisodesCount: 85,
      updatedAtMs: Date.now(),
      updatedAt: pastDate(100),
    })
  );

  // Full 29-key toCreateMap() payload with bannerGradient for another user
  const bobPublicRef = testEnv.authenticatedContext(BOB_UID).firestore().collection("public_profiles").doc(BOB_UID);
  await assertSucceeds(
    bobPublicRef.set({
      ...validPublicProfilePayload(BOB_UID),
      currentStatus: "En línea",
      bannerAlignX: 0.0,
      bannerAlignY: 0.0,
      frameScale: 1.0,
      pinnedFavorites: [],
      genreStats: [],
      recentActivityTitle: "",
      recentActivityDetail: "",
      totalWatchMinutes: 0,
      bannerGradient: validBannerGradientConfig("AURORA_WAVE"),
    })
  );

  // Reject invalid bannerGradient style, hex, range, and ghost key
  await assertFails(
    alicePublicRef.update({
      bannerGradient: { ...validBannerGradientConfig(), style: "INVALID_STYLE" },
      updatedAt: pastDate(50),
    })
  );
  await assertFails(
    alicePublicRef.update({
      bannerGradient: { ...validBannerGradientConfig(), topColorHex: "blue" },
      updatedAt: pastDate(50),
    })
  );
  await assertFails(
    alicePublicRef.update({
      bannerGradient: { ...validBannerGradientConfig(), coverage: 1.8 },
      updatedAt: pastDate(50),
    })
  );
  await assertFails(
    alicePublicRef.update({
      bannerGradient: { ...validBannerGradientConfig(), extraField: true },
      updatedAt: pastDate(50),
    })
  );
});

test("StoreWallet: owner-only access and non-decreasing spentPoints enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();

  const aliceWalletRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("store_wallet")
    .doc("state");
  const ts = pastDate();

  await assertSucceeds(
    aliceWalletRef.set({
      userId: ALICE_UID,
      ownedItemIds: ["store_frame_cyber_hex"],
      spentPoints: 160,
      updatedAtMs: Date.now(),
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Spend more points succeeds
  await assertSucceeds(
    aliceWalletRef.update({
      ownedItemIds: ["store_frame_cyber_hex", "store_banner_tokyo_rain"],
      spentPoints: 340,
      updatedAtMs: Date.now(),
      updatedAt: pastDate(500),
    })
  );

  // Decreasing spentPoints fails
  await assertFails(
    aliceWalletRef.update({
      spentPoints: 0,
      updatedAtMs: Date.now(),
      updatedAt: pastDate(300),
    })
  );

  // Cross-user and guest denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("store_wallet").doc("state").get()
  );
  await assertFails(
    guestDb.collection("users").doc(ALICE_UID).collection("store_wallet").doc("state").get()
  );
});

test("StoreCosmetics: public read; create/update/delete strictly limited to verified saoblood77@gmail.com", async () => {
  const ADMIN_EMAIL = "saoblood77@gmail.com";
  const adminDb = testEnv
    .authenticatedContext("admin_uid_001", {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const unverifiedAdminDb = testEnv
    .authenticatedContext("admin_uid_unverified", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();

  const ts = pastDate();
  const itemId = "store_frame_admin_obsidian";
  const itemPayload = {
    itemId,
    category: "FRAME",
    title: "Corona Obsidiana",
    description: "Marco curado por administración.",
    rarity: "LIMITED",
    pricePoints: 350,
    mediaType: "PRESET",
    mediaValue: "",
    frameConfig: validFrameConfig(),
    effectConfig: validEffectConfig(),
    active: true,
    featured: true,
    createdBy: ADMIN_EMAIL,
    updatedAtMs: Date.now(),
    createdAt: ts,
    updatedAt: ts,
  };

  // Normal users, unverified admin, and guests cannot create
  await assertFails(guestDb.collection("store_cosmetics").doc(itemId).set(itemPayload));
  await assertFails(aliceDb.collection("store_cosmetics").doc(itemId).set(itemPayload));
  await assertFails(unverifiedAdminDb.collection("store_cosmetics").doc(itemId).set(itemPayload));

  // Verified developer admin succeeds
  await assertSucceeds(adminDb.collection("store_cosmetics").doc(itemId).set(itemPayload));

  // Public reads succeed
  await assertSucceeds(guestDb.collection("store_cosmetics").get());
  await assertSucceeds(aliceDb.collection("store_cosmetics").doc(itemId).get());

  // Regular user cannot update or delete
  await assertFails(
    aliceDb.collection("store_cosmetics").doc(itemId).update({
      pricePoints: 0,
      updatedAtMs: Date.now(),
      updatedAt: pastDate(300),
    })
  );
  await assertFails(aliceDb.collection("store_cosmetics").doc(itemId).delete());

  // Admin can update and delete
  await assertSucceeds(
    adminDb.collection("store_cosmetics").doc(itemId).update({
      pricePoints: 290,
      active: false,
      updatedAtMs: Date.now(),
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(adminDb.collection("store_cosmetics").doc(itemId).delete());
});

test("StoreConfig: public read; deleting/restoring starter IDs strictly restricted to verified saoblood77@gmail.com", async () => {
  const ADMIN_EMAIL = "saoblood77@gmail.com";
  const adminDb = testEnv
    .authenticatedContext("admin_uid_001", {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const unverifiedAdminDb = testEnv
    .authenticatedContext("admin_uid_unverified", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();

  const ts = pastDate();
  const cfgPayload = {
    docId: "catalog",
    deletedItemIds: ["starter_avatar_01", "starter_banner_01"],
    updatedBy: ADMIN_EMAIL,
    updatedAtMs: Date.now(),
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(guestDb.collection("store_config").doc("catalog").set(cfgPayload));
  await assertFails(aliceDb.collection("store_config").doc("catalog").set(cfgPayload));
  await assertFails(unverifiedAdminDb.collection("store_config").doc("catalog").set(cfgPayload));
  await assertFails(
    adminDb.collection("store_config").doc("catalog").set({
      ...cfgPayload,
      ghostField: "nope",
    })
  );

  await assertSucceeds(adminDb.collection("store_config").doc("catalog").set(cfgPayload));
  await assertSucceeds(guestDb.collection("store_config").doc("catalog").get());
  await assertSucceeds(aliceDb.collection("store_config").get());

  await assertSucceeds(
    adminDb.collection("store_config").doc("catalog").update({
      deletedItemIds: [],
      updatedBy: ADMIN_EMAIL,
      updatedAtMs: Date.now(),
      updatedAt: pastDate(200),
    })
  );
  await assertFails(aliceDb.collection("store_config").doc("catalog").delete());
  await assertSucceeds(adminDb.collection("store_config").doc("catalog").delete());
});

test("GlobalEvents: public read; create/update/pin/delete restricted to verified saoblood77@gmail.com with field bounds", async () => {
  const ADMIN_EMAIL = "saoblood77@gmail.com";
  const adminDb = testEnv
    .authenticatedContext("admin_uid_001", {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();

  const ts = pastDate();
  const eventId = "evt_season_launch";
  const payload = {
    eventId,
    title: "Temporada de Estrenos",
    message: "Nuevos marcos disponibles y doble recompensa este fin de semana.",
    badgeLabel: "Evento",
    accentColorHex: "#33C9FF",
    bonusPointsHint: 250,
    active: true,
    pinned: true,
    createdBy: ADMIN_EMAIL,
    updatedAtMs: Date.now(),
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(guestDb.collection("global_events").doc(eventId).set(payload));
  await assertFails(aliceDb.collection("global_events").doc(eventId).set(payload));
  await assertFails(
    adminDb.collection("global_events").doc(eventId).set({
      ...payload,
      accentColorHex: "blue",
    })
  );

  await assertSucceeds(adminDb.collection("global_events").doc(eventId).set(payload));
  await assertSucceeds(guestDb.collection("global_events").get());
  await assertSucceeds(aliceDb.collection("global_events").doc(eventId).get());

  await assertFails(
    aliceDb.collection("global_events").doc(eventId).update({
      pinned: false,
      updatedAtMs: Date.now(),
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(
    adminDb.collection("global_events").doc(eventId).update({
      active: false,
      pinned: false,
      updatedAtMs: Date.now(),
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(adminDb.collection("global_events").doc(eventId).delete());
});

test("AdminGrants: owner and admin can read; only verified admin can list or modify coins & gifted items", async () => {
  const ADMIN_EMAIL = "saoblood77@gmail.com";
  const adminDb = testEnv
    .authenticatedContext("admin_uid_001", {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: "bob@example.com",
      email_verified: true,
    })
    .firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();

  const ts = pastDate();
  const grantPayload = {
    userId: ALICE_UID,
    bonusPoints: 500,
    giftedItemIds: ["store_frame_cyber_hex"],
    lastGiftNote: "Regalo de bienvenida",
    updatedBy: ADMIN_EMAIL,
    updatedAtMs: Date.now(),
    createdAt: ts,
    updatedAt: ts,
  };

  // Owner cannot forge own grant or list collection
  await assertFails(aliceDb.collection("admin_grants").doc(ALICE_UID).set(grantPayload));
  await assertFails(aliceDb.collection("admin_grants").get());

  // Verified admin creates grant
  await assertSucceeds(adminDb.collection("admin_grants").doc(ALICE_UID).set(grantPayload));
  await assertSucceeds(adminDb.collection("admin_grants").get());

  // Owner & admin can read Alice's grant; Bob & guest denied
  await assertSucceeds(aliceDb.collection("admin_grants").doc(ALICE_UID).get());
  await assertSucceeds(adminDb.collection("admin_grants").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("admin_grants").doc(ALICE_UID).get());
  await assertFails(guestDb.collection("admin_grants").doc(ALICE_UID).get());

  // Owner cannot mutate their bonus points
  await assertFails(
    aliceDb.collection("admin_grants").doc(ALICE_UID).update({
      bonusPoints: 999999,
      updatedAtMs: Date.now(),
      updatedAt: pastDate(200),
    })
  );

  // Admin can update and delete
  await assertSucceeds(
    adminDb.collection("admin_grants").doc(ALICE_UID).update({
      bonusPoints: 1000,
      giftedItemIds: ["store_frame_cyber_hex", "store_banner_tokyo_rain"],
      lastGiftNote: "Bonus extra",
      updatedBy: ADMIN_EMAIL,
      updatedAtMs: Date.now(),
      updatedAt: pastDate(150),
    })
  );
  await assertSucceeds(adminDb.collection("admin_grants").doc(ALICE_UID).delete());
});

test("UserBans: admin can ban/unban, purge public profile, and banned users are blocked from public/wallet writes", async () => {
  const ADMIN_EMAIL = "saoblood77@gmail.com";
  const adminDb = testEnv
    .authenticatedContext("admin_uid_001", {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: "bob@example.com",
      email_verified: true,
    })
    .firestore();

  // Alice creates her public profile and wallet while unbanned
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set(validPublicProfilePayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("store_wallet")
      .doc("state")
      .set({
        userId: ALICE_UID,
        ownedItemIds: [],
        spentPoints: 0,
        updatedAtMs: Date.now(),
        createdAt: pastDate(),
        updatedAt: pastDate(),
      })
  );

  const ts = pastDate();
  const banPayload = {
    userId: ALICE_UID,
    username: "AliceArtica",
    banned: true,
    reason: "Abuso en comunidad.",
    bannedBy: ADMIN_EMAIL,
    updatedAtMs: Date.now(),
    createdAt: ts,
    updatedAt: ts,
  };

  // Non-admins cannot ban or list bans
  await assertFails(aliceDb.collection("user_bans").doc(ALICE_UID).set(banPayload));
  await assertFails(bobDb.collection("user_bans").get());

  // Admin bans Alice and deletes her public profile
  await assertSucceeds(adminDb.collection("user_bans").doc(ALICE_UID).set(banPayload));
  await assertSucceeds(adminDb.collection("public_profiles").doc(ALICE_UID).delete());
  await assertSucceeds(adminDb.collection("user_bans").get());

  // Alice can inspect her own ban record, Bob cannot
  await assertSucceeds(aliceDb.collection("user_bans").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("user_bans").doc(ALICE_UID).get());

  // Alice cannot unban herself
  await assertFails(
    aliceDb.collection("user_bans").doc(ALICE_UID).update({
      banned: false,
      updatedAtMs: Date.now(),
      updatedAt: pastDate(200),
    })
  );

  // While banned, Alice cannot recreate public profile, update wallet, or publish community cosmetics
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set(validPublicProfilePayload(ALICE_UID))
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("store_wallet")
      .doc("state")
      .update({
        spentPoints: 50,
        updatedAtMs: Date.now(),
        updatedAt: pastDate(200),
      })
  );
  await assertFails(
    aliceDb
      .collection("community_cosmetics")
      .doc("banned_preset")
      .set(validCommunityCosmeticPayload("banned_preset", ALICE_UID))
  );

  // Admin unbans Alice -> writes succeed again
  await assertSucceeds(
    adminDb.collection("user_bans").doc(ALICE_UID).update({
      banned: false,
      reason: "Revisión completada",
      bannedBy: ADMIN_EMAIL,
      updatedAtMs: Date.now(),
      updatedAt: pastDate(100),
    })
  );
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set(validPublicProfilePayload(ALICE_UID))
  );
});



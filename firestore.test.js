const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_commissioner_123";
const BOB_UID = "bob_member_456";
const EVE_UID = "eve_outsider_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function futureDate(msAhead = 60000) {
  return new Date(Date.now() + msAhead);
}

function makeUserProfile(uid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    displayName: "Justin Moss",
    nickname: "Commish",
    email: "justin@example.com",
    favoriteTeamAbbrev: "OKC",
    bio: "Defending 26-27 wins champ",
    savedLeagueIds: [],
    activeLeagueId: "",
    onboardingComplete: true,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function makeLeague(commissionerUid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    name: "OG NBA Wins League 26-27",
    season: "2026-27",
    inviteCode: "OG26WL",
    commissionerUid,
    commissionerName: "Justin Moss",
    memberUids: [commissionerUid],
    teamsPerManager: 3,
    draftLocked: false,
    managerCount: 2,
    linkedSheetUrl: "",
    linkedSheetId: "",
    linkedSheetGid: "",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function makeInvite(leagueId, commissionerUid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    leagueId,
    leagueName: "OG NBA Wins League 26-27",
    season: "2026-27",
    commissionerUid,
    commissionerName: "Justin Moss",
    managerCount: 2,
    hasLinkedSheet: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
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

// --- 1. USER PROFILE & PII ISOLATION TESTS ---

test("Unauthenticated user cannot read or write profiles, leagues, or invites", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("leagues").get());
  await assertFails(unauthDb.collection("leagueInvites").doc("OG26WL").get());
});

test("User profile: owner can create, read, partial update; cross-user and list denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update allowed fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nickname: "OG Commish",
      favoriteTeamAbbrev: "NYK",
      savedLeagueIds: ["league_1"],
      activeLeagueId: "league_1",
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nickname: "Tampered",
      updatedAt: futureDate(),
    })
  );

  // Cross-user PII read/write & collection list strictly denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ bio: "Hacked", updatedAt: pastDate(500) }));
  await assertFails(aliceDb.collection("users").get());
});

// --- 2. LEAGUE CREATE, INVITE SHARE, SELF-JOIN, SELF-LEAVE & QUERY ALIGNMENT ---

test("League atomic batch creation (league + invite + roster + recaps) succeeds and enforces member queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const ts = pastDate(4000);

  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("leagues").doc("league_og26"), makeLeague(ALICE_UID));
  batch.set(aliceDb.collection("leagueInvites").doc("OG26WL"), makeInvite("league_og26", ALICE_UID));
  batch.set(aliceDb.collection("leagues").doc("league_og26").collection("boards").doc("roster"), {
    leagueId: "league_og26",
    managers: [
      {
        id: "mgr_1",
        displayName: "Justin",
        claimedByUid: ALICE_UID,
        draftOrder: 1,
        teamAbbrevs: ["OKC", "ORL"],
        accentColorKey: "amber",
      },
    ],
    updatedByUid: ALICE_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(aliceDb.collection("leagues").doc("league_og26").collection("boards").doc("recaps"), {
    leagueId: "league_og26",
    entries: [],
    updatedByUid: ALICE_UID,
    createdAt: ts,
    updatedAt: ts,
  });

  await assertSucceeds(batch.commit());

  // Scoped member query matches Kotlin repository
  await assertSucceeds(
    aliceDb.collection("leagues").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Unfiltered league list denied
  await assertFails(aliceDb.collection("leagues").get());

  // Outsider cannot read league or roster before joining
  await assertFails(bobDb.collection("leagues").doc("league_og26").get());
  await assertFails(
    bobDb.collection("leagues").doc("league_og26").collection("boards").doc("roster").get()
  );

  // Invite listing is strictly forbidden, but exact-code get succeeds for authenticated user
  await assertFails(bobDb.collection("leagueInvites").get());
  await assertSucceeds(bobDb.collection("leagueInvites").doc("OG26WL").get());

  // Bob joins league via self-append to memberUids
  await assertSucceeds(
    bobDb.collection("leagues").doc("league_og26").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(1000),
    })
  );

  // Once joined, Bob can read league, roster, recaps, and publish a recap
  await assertSucceeds(bobDb.collection("leagues").doc("league_og26").get());
  await assertSucceeds(
    bobDb.collection("leagues").doc("league_og26").collection("boards").doc("roster").get()
  );
  await assertSucceeds(
    bobDb.collection("leagues").doc("league_og26").collection("boards").doc("recaps").update({
      entries: [
        {
          id: "recap_1",
          title: "Week 1 Broadcast",
          mode: "WEEKLY_RECAP",
          body: "OKC is rolling early!",
          authorUid: BOB_UID,
          authorName: "Bob",
          createdAtMillis: Date.now(),
        },
      ],
      updatedByUid: BOB_UID,
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot hijack commissioner settings or delete league
  await assertFails(
    bobDb.collection("leagues").doc("league_og26").update({
      name: "Hijacked League",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(bobDb.collection("leagues").doc("league_og26").delete());

  // Eve cannot add someone else or drop existing members during join
  await assertFails(
    eveDb.collection("leagues").doc("league_og26").update({
      memberUids: [ALICE_UID, EVE_UID],
      updatedAt: pastDate(500),
    })
  );

  // Bob can leave the league (self-remove)
  await assertSucceeds(
    bobDb.collection("leagues").doc("league_og26").update({
      memberUids: [ALICE_UID],
      updatedAt: pastDate(200),
    })
  );

  // After leaving, Bob immediately loses access to roster board
  await assertFails(
    bobDb.collection("leagues").doc("league_og26").collection("boards").doc("roster").get()
  );
});

test("Commissioner can link Google Sheet URL and update league metadata", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("leagues").doc("league_sheet").set(makeLeague(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("leagues").doc("league_sheet").update({
      linkedSheetUrl: "https://docs.google.com/spreadsheets/d/1AbCdEfGhIjKlMnOp/edit#gid=0",
      linkedSheetId: "1AbCdEfGhIjKlMnOp",
      linkedSheetGid: "0",
      lastSheetSyncAt: pastDate(1000),
      managerCount: 8,
      updatedAt: pastDate(1000),
    })
  );

  // Reject adding extra @DocumentId 'id' field on league create
  await assertFails(
    aliceDb.collection("leagues").doc("league_bad").set({
      ...makeLeague(ALICE_UID),
      id: "league_bad",
    })
  );
});

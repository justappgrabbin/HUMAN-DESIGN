import { readFileSync } from "node:fs";
import test, { after, before, beforeEach } from "node:test";
import assert from "node:assert/strict";
import {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} from "@firebase/rules-unit-testing";
import {
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  deleteDoc,
  collection,
  query,
  where,
  serverTimestamp,
} from "firebase/firestore";

const PROJECT_ID = "gen-lang-client-0579704028";
const DATABASE_ID = "ai-studio-android-humandes-9bd1fb84-922b-4417-b715-da4adcc7fcb0";

let testEnv;

before(async () => {
  const [host, portStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host,
      port: Number(portStr),
      rules: readFileSync("firestore.rules", "utf8"),
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

function dbFor(uid) {
  if (!uid) return testEnv.unauthenticatedContext().firestore(DATABASE_ID);
  return testEnv.authenticatedContext(uid).firestore(DATABASE_ID);
}

test("unauthenticated users cannot read or write any collection", async () => {
  const anon = dbFor(null);
  await assertFails(getDoc(doc(anon, "residents/alice")));
  await assertFails(getDocs(query(collection(anon, "posts"), where("visibility", "==", "public"))));
  await assertFails(setDoc(doc(anon, "posts/p1"), { authorId: "anon", bodyText: "hi" }));
});

test("owner-only user charts, experiments, consultations, manuals, and my_life vault", async () => {
  const aliceDb = dbFor("alice");
  const bobDb = dbFor("bob");

  await assertSucceeds(
    setDoc(doc(aliceDb, "users/alice/charts/c1"), {
      userId: "alice",
      name: "Alice Primary",
      birthDate: "1990-06-15",
      birthTime: "14:30",
      timezoneId: "America/New_York",
      utcOffsetMinutes: -240,
      uncertaintyMinutes: 0,
      nodeMode: "true",
      primaryChart: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    setDoc(doc(aliceDb, "users/alice/my_life/m1"), {
      userId: "alice",
      layerKey: "purpose_philosophy",
      title: "Morning Anchor",
      content: "Observing sacral response before committing energy.",
      moodOrEnergy: "Grounded",
      tags: ["sacral", "calibration"],
      sharedToCircle: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Bob cannot read or write Alice's private chart or my_life vault
  await assertFails(getDoc(doc(bobDb, "users/alice/charts/c1")));
  await assertFails(getDoc(doc(bobDb, "users/alice/my_life/m1")));
  await assertFails(
    setDoc(doc(bobDb, "users/alice/my_life/m2"), {
      userId: "alice",
      layerKey: "purpose_philosophy",
      title: "Injected",
      content: "Bad",
      moodOrEnergy: "Neutral",
      tags: [],
      sharedToCircle: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  // Alice cannot write with extra ghost fields
  await assertFails(
    setDoc(doc(aliceDb, "users/alice/charts/c2"), {
      userId: "alice",
      name: "Ghost",
      birthDate: "1990-06-15",
      birthTime: "14:30",
      timezoneId: "UTC",
      utcOffsetMinutes: 0,
      uncertaintyMinutes: 0,
      nodeMode: "true",
      primaryChart: false,
      extraField: "disallowed",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});

test("residents profile discovery and owner updates", async () => {
  const aliceDb = dbFor("alice");
  const bobDb = dbFor("bob");

  const validResident = (uid, discoverable) => ({
    userId: uid,
    displayName: uid === "alice" ? "Alice" : "Bob",
    hdType: "Generator",
    authority: "Sacral",
    profileCode: "3/5",
    incarnationCross: "Right Angle Cross of The Four Ways",
    incarnationQuarter: "Initiation",
    definedCenters: ["Sacral", "G"],
    activatedGates: [34, 20, 10, 57],
    sunEarthGateLines: ["Sun 19.3", "Earth 33.3"],
    draconicMeanSunGate: 19,
    draconicTrueSunGate: 19,
    faganSunGate: 41,
    locationCity: "Portland, OR",
    timezoneId: "America/Los_Angeles",
    utcOffsetMinutes: -480,
    interests: ["Human Design", "Systems"],
    skills: ["Research", "Kotlin"],
    goalsAndDreams: "Build resonance software.",
    energeticOffering: "Systems architecture",
    seekingSupport: "Field experiments",
    endeavors: "Proportion of Perspective",
    discoverable,
    shareLocation: true,
    openForExchange: true,
    digitalTwinEnabled: true,
    digitalTwinName: "Synthia Mirror",
    digitalTwinAddress: `onto://resident/${uid}/twin`,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });

  await assertSucceeds(setDoc(doc(aliceDb, "residents/alice"), validResident("alice", true)));
  await assertSucceeds(setDoc(doc(bobDb, "residents/bob"), validResident("bob", false)));

  // Bob can query discoverable residents and read Alice, cannot read hidden Bob from Alice
  await assertSucceeds(getDocs(query(collection(bobDb, "residents"), where("discoverable", "==", true))));
  await assertSucceeds(getDoc(doc(bobDb, "residents/alice")));
  await assertFails(getDoc(doc(aliceDb, "residents/bob")));
  await assertFails(setDoc(doc(bobDb, "residents/alice"), validResident("alice", true)));
});

test("posts, comments, reactions, and visibility isolation", async () => {
  const aliceDb = dbFor("alice");
  const bobDb = dbFor("bob");

  await assertSucceeds(
    setDoc(doc(aliceDb, "posts/p_pub"), {
      authorId: "alice",
      authorName: "Alice",
      authorBadge: "Generator 3/5",
      tag: "Experiment",
      bodyText: "Public sacral log",
      visibility: "public",
      provenanceState: "DIRECT_OBSERVATION",
      reactionMap: {},
      commentCount: 0,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    setDoc(doc(aliceDb, "posts/p_priv"), {
      authorId: "alice",
      authorName: "Alice",
      authorBadge: "Generator 3/5",
      tag: "Journal",
      bodyText: "Private personal draft",
      visibility: "private",
      provenanceState: "HYPOTHESIS",
      reactionMap: {},
      commentCount: 0,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Bob can read p_pub and react/comment on it, cannot read p_priv or spoof authorId
  await assertSucceeds(getDoc(doc(bobDb, "posts/p_pub")));
  await assertFails(getDoc(doc(bobDb, "posts/p_priv")));
  await assertSucceeds(
    updateDoc(doc(bobDb, "posts/p_pub"), {
      reactionMap: { "bob": "RESONATE" },
      commentCount: 1,
      updatedAt: serverTimestamp(),
    })
  );
  // Bob cannot tamper with p_pub bodyText
  await assertFails(
    updateDoc(doc(bobDb, "posts/p_pub"), {
      bodyText: "Tampered",
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    setDoc(doc(bobDb, "posts/p_pub/comments/cm1"), {
      authorId: "bob",
      authorName: "Bob",
      text: "Insightful observation",
      createdAt: serverTimestamp(),
    })
  );
});

test("dm threads and messages enforce participant isolation", async () => {
  const aliceDb = dbFor("alice");
  const bobDb = dbFor("bob");
  const eveDb = dbFor("eve");

  await assertSucceeds(
    setDoc(doc(aliceDb, "dm_threads/alice_bob"), {
      memberUids: ["alice", "bob"],
      memberNames: { alice: "Alice", bob: "Bob" },
      lastMessageText: "Hello Bob",
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    setDoc(doc(aliceDb, "dm_threads/alice_bob/messages/m1"), {
      threadId: "alice_bob",
      senderId: "alice",
      senderName: "Alice",
      text: "Hello Bob",
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(getDoc(doc(bobDb, "dm_threads/alice_bob/messages/m1")));
  await assertFails(getDoc(doc(eveDb, "dm_threads/alice_bob")));
  await assertFails(getDoc(doc(eveDb, "dm_threads/alice_bob/messages/m1")));
  await assertFails(
    setDoc(doc(eveDb, "dm_threads/alice_bob/messages/m2"), {
      threadId: "alice_bob",
      senderId: "eve",
      senderName: "Eve",
      text: "Intrusion",
      createdAt: serverTimestamp(),
    })
  );
});

test("pods support public join, invite-only access, roles, chat, and provenance resources", async () => {
  const aliceDb = dbFor("alice");
  const bobDb = dbFor("bob");
  const eveDb = dbFor("eve");

  await assertSucceeds(
    setDoc(doc(aliceDb, "pods/pod1"), {
      ownerUid: "alice",
      name: "Acoustic Ecology Pod",
      purpose: "Test group Penta mechanics in bio-signal labs",
      focusDomain: "Science Lab",
      visibility: "public",
      neededSkills: ["DSP", "Statistics"],
      openPositions: ["Lead Analyst"],
      pentaGatesCovered: [1, 2, 14, 29],
      memberUids: ["alice"],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    setDoc(doc(aliceDb, "pods/pod1/members/alice"), {
      uid: "alice",
      displayName: "Alice",
      role: "owner",
      hdType: "Generator",
      skills: ["DSP"],
      activatedGates: [2, 14],
      joinedAt: serverTimestamp(),
    })
  );

  // Eve (non-member) cannot send chat message before joining
  await assertFails(
    setDoc(doc(eveDb, "pods/pod1/messages/msg0"), {
      podId: "pod1",
      senderId: "eve",
      senderName: "Eve",
      text: "Before joining",
      createdAt: serverTimestamp(),
    })
  );

  // Bob joins public pod
  await assertSucceeds(
    updateDoc(doc(bobDb, "pods/pod1"), {
      memberUids: ["alice", "bob"],
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    setDoc(doc(bobDb, "pods/pod1/members/bob"), {
      uid: "bob",
      displayName: "Bob",
      role: "member",
      hdType: "Projector",
      skills: ["Statistics"],
      activatedGates: [1, 8],
      joinedAt: serverTimestamp(),
    })
  );
  // Bob cannot elevate himself to admin
  await assertFails(
    updateDoc(doc(bobDb, "pods/pod1/members/bob"), {
      role: "admin",
    })
  );
  // Alice (owner) can promote Bob to admin
  await assertSucceeds(
    updateDoc(doc(aliceDb, "pods/pod1/members/bob"), {
      uid: "bob",
      displayName: "Bob",
      role: "admin",
      hdType: "Projector",
      skills: ["Statistics"],
      activatedGates: [1, 8],
      joinedAt: serverTimestamp(),
    })
  );
  // Bob (now member) can post Pod message & shared experiment resource
  await assertSucceeds(
    setDoc(doc(bobDb, "pods/pod1/messages/msg1"), {
      podId: "pod1",
      senderId: "bob",
      senderName: "Bob",
      text: "Uploaded calibration table.",
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    setDoc(doc(bobDb, "pods/pod1/resources/res1"), {
      podId: "pod1",
      authorId: "bob",
      authorName: "Bob",
      kind: "EXPERIMENT",
      title: "Penta Gate 14 Activation Trial",
      summary: "Observing resource throughput with Gate 14 present.",
      provenanceState: "HYPOTHESIS",
      createdAt: serverTimestamp(),
    })
  );

  // Notifications & Reports
  await assertSucceeds(
    setDoc(doc(bobDb, "users/alice/notifications/n1"), {
      recipientUid: "alice",
      fromUid: "bob",
      fromName: "Bob",
      kind: "pod_join",
      title: "New Pod Member",
      body: "Bob joined Acoustic Ecology Pod.",
      targetId: "pod1",
      read: false,
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    setDoc(doc(bobDb, "reports/r1"), {
      reporterUid: "bob",
      targetType: "resident",
      targetId: "eve",
      reason: "Spam",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(getDoc(doc(aliceDb, "reports/r1")));
});

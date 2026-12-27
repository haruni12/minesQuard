const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SUPERVISOR_UID = "sup_001";
const WORKER_UID = "wrk_001";
const OTHER_WORKER_UID = "wrk_002";
const SITE_CODE = "MINE-01";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

async function seedSite() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const now = new Date(Date.now() - 5000);
    await ctx.firestore().collection("sites").doc(SITE_CODE).set({
      siteCode: SITE_CODE,
      mineSiteName: "Alpha Underground",
      supervisorUid: SUPERVISOR_UID,
      supervisorName: "Chief Supervisor",
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("sites").doc(SITE_CODE).get());
  await assertFails(unauth.collection("inspections").where("supervisorUid", "==", SUPERVISOR_UID).get());
  await assertFails(unauth.collection("users").doc(WORKER_UID).get());
});

test("Supervisor creates site and Worker registers linked to that site; role is immutable", async () => {
  const supDb = testEnv.authenticatedContext(SUPERVISOR_UID).firestore();
  const wrkDb = testEnv.authenticatedContext(WORKER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    supDb.collection("sites").doc(SITE_CODE).set({
      siteCode: SITE_CODE,
      mineSiteName: "Alpha Underground",
      supervisorUid: SUPERVISOR_UID,
      supervisorName: "Chief Supervisor",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    supDb.collection("users").doc(SUPERVISOR_UID).set({
      userId: SUPERVISOR_UID,
      displayName: "Chief Supervisor",
      role: "SUPERVISOR",
      siteCode: SITE_CODE,
      supervisorUid: SUPERVISOR_UID,
      mineSiteName: "Alpha Underground",
      badgeId: "SUP-01",
      defaultShift: "MORNING",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    wrkDb.collection("users").doc(WORKER_UID).set({
      userId: WORKER_UID,
      displayName: "Underground Worker",
      role: "WORKER",
      siteCode: SITE_CODE,
      supervisorUid: SUPERVISOR_UID,
      mineSiteName: "Alpha Underground",
      badgeId: "WRK-01",
      defaultShift: "MORNING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Worker cannot self-escalate role on update
  await assertFails(
    wrkDb.collection("users").doc(WORKER_UID).update({
      role: "SUPERVISOR",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user profile read is denied
  await assertFails(wrkDb.collection("users").doc(SUPERVISOR_UID).get());
});

test("Worker submits inspection to Supervisor; Supervisor sees and reviews; other Worker isolated", async () => {
  await seedSite();
  const wrkDb = testEnv.authenticatedContext(WORKER_UID).firestore();
  const supDb = testEnv.authenticatedContext(SUPERVISOR_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_WORKER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    wrkDb.collection("inspections").doc("insp_1").set({
      authorUid: WORKER_UID,
      supervisorUid: SUPERVISOR_UID,
      siteCode: SITE_CODE,
      referenceCode: "INSP-1001",
      zoneName: "Level 2 Drift",
      inspectorName: "Underground Worker",
      shift: "MORNING",
      overallStatus: "CAUTION",
      airQualityStatus: "SAFE",
      oxygenPercent: 20.5,
      methanePpm: 200,
      coPpm: 5,
      temperatureC: 25.0,
      humidityPercent: 60,
      summaryNotes: "Check ventilation fan.",
      items: [{ category: "Air", title: "Airflow", result: "PASS", comment: "", sortOrder: 0 }],
      submittedByRole: "WORKER",
      reviewedBySupervisor: false,
      supervisorName: "",
      supervisorComment: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Worker cannot self-review
  await assertFails(
    wrkDb.collection("inspections").doc("insp_1").update({
      reviewedBySupervisor: true,
      supervisorName: "Fake",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Supervisor queries all reports sent to them
  await assertSucceeds(
    supDb.collection("inspections").where("supervisorUid", "==", SUPERVISOR_UID).get()
  );

  // Supervisor reviews report with feedback
  await assertSucceeds(
    supDb.collection("inspections").doc("insp_1").update({
      reviewedBySupervisor: true,
      supervisorName: "Chief Supervisor",
      supervisorComment: "Fan crew dispatched.",
      reviewedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Worker reads their own report
  await assertSucceeds(wrkDb.collection("inspections").where("authorUid", "==", WORKER_UID).get());

  // Unfiltered query denied
  await assertFails(otherDb.collection("inspections").get());

  // Another worker cannot read or edit
  await assertFails(otherDb.collection("inspections").doc("insp_1").get());
});

test("Worker submits incident and shift note; future timestamps and spoofed supervisorUid denied", async () => {
  await seedSite();
  const wrkDb = testEnv.authenticatedContext(WORKER_UID).firestore();
  const supDb = testEnv.authenticatedContext(SUPERVISOR_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Spoofed supervisorUid rejected
  await assertFails(
    wrkDb.collection("incidents").doc("inc_bad").set({
      authorUid: WORKER_UID,
      supervisorUid: "someone_else",
      siteCode: SITE_CODE,
      referenceCode: "INC-9001",
      title: "Spoof",
      category: "ROCKFALL",
      severity: "HIGH",
      status: "OPEN",
      zoneName: "Level 1",
      depthMeters: 100,
      reportedBy: "Worker",
      description: "Test",
      immediateAction: "",
      submittedByRole: "WORKER",
      reviewedBySupervisor: false,
      supervisorName: "",
      supervisorComment: "",
      resolutionNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    wrkDb.collection("shift_logs").doc("log_future").set({
      authorUid: WORKER_UID,
      supervisorUid: SUPERVISOR_UID,
      siteCode: SITE_CODE,
      authorName: "Worker",
      role: "Mine Worker",
      authorRoleType: "WORKER",
      shift: "MORNING",
      zoneName: "All Zones",
      message: "Future log",
      priority: "INFO",
      acknowledged: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Valid shift note succeeds and Supervisor can acknowledge
  await assertSucceeds(
    wrkDb.collection("shift_logs").doc("log_1").set({
      authorUid: WORKER_UID,
      supervisorUid: SUPERVISOR_UID,
      siteCode: SITE_CODE,
      authorName: "Worker",
      role: "Mine Worker",
      authorRoleType: "WORKER",
      shift: "MORNING",
      zoneName: "All Zones",
      message: "Pump 2 pressure dropping.",
      priority: "URGENT",
      acknowledged: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    supDb.collection("shift_logs").doc("log_1").update({
      acknowledged: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Supervisor creates zones and resolves incidents; Worker reads site zones/briefings but cannot manage zones or resolve incidents", async () => {
  await seedSite();
  const supDb = testEnv.authenticatedContext(SUPERVISOR_UID).firestore();
  const wrkDb = testEnv.authenticatedContext(WORKER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(WORKER_UID).set({
      userId: WORKER_UID,
      displayName: "Underground Worker",
      role: "WORKER",
      siteCode: SITE_CODE,
      supervisorUid: SUPERVISOR_UID,
      mineSiteName: "Alpha Underground",
      badgeId: "WRK-01",
      defaultShift: "MORNING",
      createdAt: now,
      updatedAt: now,
    });
  });

  // Worker cannot create a zone
  await assertFails(
    wrkDb.collection("zones").doc("zone_bad").set({
      authorUid: WORKER_UID,
      supervisorUid: SUPERVISOR_UID,
      siteCode: SITE_CODE,
      code: "Z-BAD",
      name: "Unauthorized Zone",
      sector: "Drift",
      depthMeters: 100,
      activeCrewCount: 2,
      riskLevel: "LOW",
      notes: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Supervisor creates a zone and Worker can list site zones
  await assertSucceeds(
    supDb.collection("zones").doc("zone_1").set({
      authorUid: SUPERVISOR_UID,
      supervisorUid: SUPERVISOR_UID,
      siteCode: SITE_CODE,
      code: "LVL-2N",
      name: "Level 2 North Drift",
      sector: "Extraction",
      depthMeters: 220,
      activeCrewCount: 6,
      riskLevel: "MEDIUM",
      notes: "Scaling complete",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    wrkDb.collection("zones").where("supervisorUid", "==", SUPERVISOR_UID).get()
  );

  // Worker submits OPEN incident, cannot self-resolve; Supervisor resolves it
  await assertSucceeds(
    wrkDb.collection("incidents").doc("inc_1").set({
      authorUid: WORKER_UID,
      supervisorUid: SUPERVISOR_UID,
      siteCode: SITE_CODE,
      referenceCode: "INC-2001",
      title: "Loose Roof Bolt",
      category: "ROCKFALL",
      severity: "HIGH",
      status: "OPEN",
      zoneName: "Level 2 North Drift",
      depthMeters: 220,
      reportedBy: "Underground Worker",
      description: "Bolt plate loose near header.",
      immediateAction: "Area cordoned off",
      submittedByRole: "WORKER",
      reviewedBySupervisor: false,
      supervisorName: "",
      supervisorComment: "",
      resolutionNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    wrkDb.collection("incidents").doc("inc_1").update({
      status: "RESOLVED",
      resolutionNote: "Self-resolved",
      resolvedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    supDb.collection("incidents").doc("inc_1").update({
      status: "RESOLVED",
      resolutionNote: "Bolting team secured plate.",
      resolvedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

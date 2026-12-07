const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const BOOTSTRAP_ADMIN_UID = "admin_bootstrap_1";
const BOOTSTRAP_ADMIN_EMAIL = "mesfindejene94@gmail.com";
const SECOND_ADMIN_UID = "admin_invited_2";
const SECOND_ADMIN_EMAIL = "dean@darolebu.edu.et";
const TRAINER_UID = "trainer_abebe_1";
const TRAINER_EMAIL = "abebe@darolebu.edu.et";
const TRAINEE_UID = "trainee_chaltu_1";
const TRAINEE_EMAIL = "chaltu@darolebu.edu.et";
const OTHER_UID = "staff_bekele_1";
const OTHER_EMAIL = "bekele@darolebu.edu.et";

const pastDate = (offsetMs = 5000) => new Date(Date.now() - offsetMs);

function adminContext() {
  return testEnv.authenticatedContext(BOOTSTRAP_ADMIN_UID, {
    email: BOOTSTRAP_ADMIN_EMAIL,
    email_verified: true,
  });
}

function trainerContext() {
  return testEnv.authenticatedContext(TRAINER_UID, {
    email: TRAINER_EMAIL,
    email_verified: true,
  });
}

function traineeContext() {
  return testEnv.authenticatedContext(TRAINEE_UID, {
    email: TRAINEE_EMAIL,
    email_verified: true,
  });
}

function otherUserContext() {
  return testEnv.authenticatedContext(OTHER_UID, {
    email: OTHER_EMAIL,
    email_verified: true,
  });
}

async function seedCollegeBaseline() {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const t = pastDate(20000);
    await db.collection("admins").doc(BOOTSTRAP_ADMIN_UID).set({
      userId: BOOTSTRAP_ADMIN_UID,
      email: BOOTSTRAP_ADMIN_EMAIL,
      grantedByUid: BOOTSTRAP_ADMIN_UID,
      createdAt: t,
    });
    await db.collection("users").doc(BOOTSTRAP_ADMIN_UID).set({
      userId: BOOTSTRAP_ADMIN_UID,
      fullName: "Mesfin Dejene",
      email: BOOTSTRAP_ADMIN_EMAIL,
      staffOrStudentId: "DLT-ADM-001",
      role: "ADMIN",
      department: "College Administration",
      active: true,
      canSubmitAttendance: true,
      canViewReports: true,
      createdAt: t,
      updatedAt: t,
    });
    await db.collection("users").doc(TRAINER_UID).set({
      userId: TRAINER_UID,
      fullName: "Abebe Tadesse",
      email: TRAINER_EMAIL,
      staffOrStudentId: "DLT-TRN-001",
      role: "TRAINER",
      department: "ICT & Networking",
      active: true,
      canSubmitAttendance: true,
      canViewReports: true,
      createdAt: t,
      updatedAt: t,
    });
    await db.collection("users").doc(TRAINEE_UID).set({
      userId: TRAINEE_UID,
      fullName: "Chaltu Bekele",
      email: TRAINEE_EMAIL,
      staffOrStudentId: "DLT-STU-101",
      role: "TRAINEE",
      department: "ICT & Networking",
      active: true,
      canSubmitAttendance: true,
      canViewReports: false,
      createdAt: t,
      updatedAt: t,
    });
    await db.collection("users").doc(OTHER_UID).set({
      userId: OTHER_UID,
      fullName: "Bekele Lemma",
      email: OTHER_EMAIL,
      staffOrStudentId: "DLT-OTH-010",
      role: "OTHER_USER",
      department: "Campus Library",
      active: true,
      canSubmitAttendance: true,
      canViewReports: false,
      createdAt: t,
      updatedAt: t,
    });
    await db.collection("college_classes").doc("class_ict_l3").set({
      classCode: "ICT-L3-A",
      className: "Network Servicing Level 3",
      department: "ICT & Networking",
      academicTerm: "2026/27 Term I",
      scheduleText: "Mon-Fri Morning & Afternoon",
      trainerId: TRAINER_UID,
      trainerName: "Abebe Tadesse",
      active: true,
      createdAt: t,
      updatedAt: t,
    });
    await db.collection("class_enrollments").doc(`class_ict_l3_${TRAINEE_UID}`).set({
      classId: "class_ict_l3",
      classCode: "ICT-L3-A",
      className: "Network Servicing Level 3",
      department: "ICT & Networking",
      academicTerm: "2026/27 Term I",
      scheduleText: "Mon-Fri Morning & Afternoon",
      trainerId: TRAINER_UID,
      trainerName: "Abebe Tadesse",
      traineeId: TRAINEE_UID,
      traineeName: "Chaltu Bekele",
      traineeCode: "DLT-STU-101",
      enrolledByUid: BOOTSTRAP_ADMIN_UID,
      createdAt: t,
    });
  });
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("college_classes").get());
  await assertFails(unauthDb.collection("attendance_records").get());
  await assertFails(
    unauthDb.collection("attendance_records").doc("fake_doc").set({
      userId: TRAINEE_UID,
      userName: "Fake",
      userEmail: TRAINEE_EMAIL,
      userRole: "TRAINEE",
      classIdKey: "personal",
      className: "Personal",
      attendanceDate: "2026-12-04",
      sessionType: "MORNING",
      attendanceStatus: "PRESENT",
      approvalStatus: "RECORDED",
      submittedAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Bootstrapped Admin requires verified email and can onboard as ADMIN; spoofed unverified claim fails", async () => {
  const t = pastDate();
  const spoofedDb = testEnv.authenticatedContext(BOOTSTRAP_ADMIN_UID, {
    email: BOOTSTRAP_ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofedDb.collection("admins").doc(BOOTSTRAP_ADMIN_UID).set({
      userId: BOOTSTRAP_ADMIN_UID,
      email: BOOTSTRAP_ADMIN_EMAIL,
      grantedByUid: BOOTSTRAP_ADMIN_UID,
      createdAt: t,
    })
  );

  const verifiedAdminDb = adminContext().firestore();
  await assertSucceeds(
    verifiedAdminDb.collection("admins").doc(BOOTSTRAP_ADMIN_UID).set({
      userId: BOOTSTRAP_ADMIN_UID,
      email: BOOTSTRAP_ADMIN_EMAIL,
      grantedByUid: BOOTSTRAP_ADMIN_UID,
      createdAt: t,
    })
  );
  await assertSucceeds(
    verifiedAdminDb.collection("users").doc(BOOTSTRAP_ADMIN_UID).set({
      userId: BOOTSTRAP_ADMIN_UID,
      fullName: "Mesfin Dejene",
      email: BOOTSTRAP_ADMIN_EMAIL,
      staffOrStudentId: "DLT-ADM-001",
      role: "ADMIN",
      department: "College Administration",
      active: true,
      canSubmitAttendance: true,
      canViewReports: true,
      createdAt: t,
      updatedAt: t,
    })
  );
});

test("Self-onboarding allows TRAINEE/OTHER_USER, blocks self-escalation to ADMIN/TRAINER, and supports pre-registered invites", async () => {
  const t = pastDate();
  const traineeDb = traineeContext().firestore();

  // Self-register as TRAINEE succeeds
  await assertSucceeds(
    traineeDb.collection("users").doc(TRAINEE_UID).set({
      userId: TRAINEE_UID,
      fullName: "Chaltu Bekele",
      email: TRAINEE_EMAIL,
      staffOrStudentId: "DLT-STU-101",
      role: "TRAINEE",
      department: "ICT & Networking",
      active: true,
      canSubmitAttendance: true,
      canViewReports: false,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Self-escalation to TRAINER or ADMIN without invite is blocked
  const rogueDb = otherUserContext().firestore();
  await assertFails(
    rogueDb.collection("users").doc(OTHER_UID).set({
      userId: OTHER_UID,
      fullName: "Rogue User",
      email: OTHER_EMAIL,
      staffOrStudentId: "DLT-ROG-001",
      role: "TRAINER",
      department: "ICT",
      active: true,
      canSubmitAttendance: true,
      canViewReports: true,
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertFails(
    rogueDb.collection("users").doc(OTHER_UID).set({
      userId: OTHER_UID,
      fullName: "Rogue Admin",
      email: OTHER_EMAIL,
      staffOrStudentId: "DLT-ROG-002",
      role: "ADMIN",
      department: "Admin",
      active: true,
      canSubmitAttendance: true,
      canViewReports: true,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Admin creates pre-registration invite for SECOND_ADMIN_EMAIL
  await seedCollegeBaseline();
  const adminDb = adminContext().firestore();
  await assertSucceeds(
    adminDb.collection("pre_registrations").doc("invite_admin_2").set({
      email: SECOND_ADMIN_EMAIL,
      fullName: "Academic Dean",
      staffOrStudentId: "DLT-ADM-002",
      role: "ADMIN",
      department: "Academic Affairs",
      active: true,
      canSubmitAttendance: true,
      canViewReports: true,
      createdByUid: BOOTSTRAP_ADMIN_UID,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Invited user queries pre_registrations (matches Kotlin repository query), creates user, creates admin marker, deletes invite
  const invitedDb = testEnv.authenticatedContext(SECOND_ADMIN_UID, {
    email: SECOND_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    invitedDb.collection("pre_registrations").where("email", "==", SECOND_ADMIN_EMAIL).get()
  );
  // Cannot list unfiltered pre_registrations
  await assertFails(invitedDb.collection("pre_registrations").get());

  await assertSucceeds(
    invitedDb.collection("users").doc(SECOND_ADMIN_UID).set({
      userId: SECOND_ADMIN_UID,
      fullName: "Academic Dean",
      email: SECOND_ADMIN_EMAIL,
      staffOrStudentId: "DLT-ADM-002",
      role: "ADMIN",
      department: "Academic Affairs",
      active: true,
      canSubmitAttendance: true,
      canViewReports: true,
      inviteId: "invite_admin_2",
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    invitedDb.collection("admins").doc(SECOND_ADMIN_UID).set({
      userId: SECOND_ADMIN_UID,
      email: SECOND_ADMIN_EMAIL,
      grantedByUid: BOOTSTRAP_ADMIN_UID,
      createdAt: t,
    })
  );
  await assertSucceeds(invitedDb.collection("pre_registrations").doc("invite_admin_2").delete());
});

test("User PII isolation: non-admins cannot read other profiles or list /users or /activity_logs", async () => {
  await seedCollegeBaseline();
  const trainerDb = trainerContext().firestore();
  const traineeDb = traineeContext().firestore();
  const adminDb = adminContext().firestore();

  // Owner can read own profile
  await assertSucceeds(trainerDb.collection("users").doc(TRAINER_UID).get());
  // Non-admin cannot read another user's profile or list all users
  await assertFails(trainerDb.collection("users").doc(TRAINEE_UID).get());
  await assertFails(trainerDb.collection("users").get());
  await assertFails(traineeDb.collection("users").get());
  await assertFails(trainerDb.collection("activity_logs").get());

  // Admin can list all users and activity logs
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(adminDb.collection("activity_logs").orderBy("timestamp", "desc").limit(200).get());
});

test("Deterministic attendance submission, duplicate prevention, enrollment check, and Trainer review + notification flow", async () => {
  await seedCollegeBaseline();
  const t = pastDate();
  const traineeDb = traineeContext().firestore();
  const trainerDb = trainerContext().firestore();
  const otherDb = otherUserContext().firestore();

  const recordId = `${TRAINEE_UID}_2026-12-04_MORNING_class_ict_l3`;
  const traineePayload = {
    userId: TRAINEE_UID,
    userName: "Chaltu Bekele",
    userEmail: TRAINEE_EMAIL,
    userRole: "TRAINEE",
    classIdKey: "class_ict_l3",
    className: "ICT-L3-A – Network Servicing Level 3",
    trainerId: TRAINER_UID,
    attendanceDate: "2026-12-04",
    sessionType: "MORNING",
    attendanceStatus: "PRESENT",
    approvalStatus: "PENDING",
    submittedAt: t,
    updatedAt: t,
  };

  // Enrolled trainee creates MORNING attendance in PENDING state
  await assertSucceeds(traineeDb.collection("attendance_records").doc(recordId).set(traineePayload));

  // Duplicate overwrite for same deterministic ID fails (`allow update` denied to trainee)
  await assertFails(traineeDb.collection("attendance_records").doc(recordId).set(traineePayload));

  // Unenrolled class submission fails
  await assertFails(
    traineeDb.collection("attendance_records").doc(`${TRAINEE_UID}_2026-12-04_MORNING_unregistered_class`).set({
      ...traineePayload,
      classIdKey: "unregistered_class",
    })
  );

  // Trainee trying to bypass approval by submitting APPROVED directly fails
  await assertFails(
    traineeDb.collection("attendance_records").doc(`${TRAINEE_UID}_2026-12-04_AFTERNOON_class_ict_l3`).set({
      ...traineePayload,
      sessionType: "AFTERNOON",
      approvalStatus: "APPROVED",
    })
  );

  // Other user personal daily attendance succeeds with RECORDED status
  await assertSucceeds(
    otherDb.collection("attendance_records").doc(`${OTHER_UID}_2026-12-04_MORNING_personal`).set({
      userId: OTHER_UID,
      userName: "Bekele Lemma",
      userEmail: OTHER_EMAIL,
      userRole: "OTHER_USER",
      classIdKey: "personal",
      className: "Personal Daily Attendance",
      attendanceDate: "2026-12-04",
      sessionType: "MORNING",
      attendanceStatus: "PRESENT",
      approvalStatus: "RECORDED",
      submittedAt: t,
      updatedAt: t,
    })
  );

  // Kotlin repository queries match allow list
  await assertSucceeds(traineeDb.collection("attendance_records").where("userId", "==", TRAINEE_UID).get());
  await assertSucceeds(
    trainerDb.collection("attendance_records")
      .where("trainerId", "==", TRAINER_UID)
      .where("userRole", "==", "TRAINEE")
      .get()
  );
  // Unfiltered attendance list denied for non-admins
  await assertFails(trainerDb.collection("attendance_records").get());

  // Assigned trainer approves PENDING -> APPROVED
  await assertSucceeds(
    trainerDb.collection("attendance_records").doc(recordId).update({
      approvalStatus: "APPROVED",
      reviewedByUserId: TRAINER_UID,
      reviewedByName: "Abebe Tadesse",
      reviewNote: "Verified in workshop",
      reviewedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state lock: trainer cannot re-modify an already APPROVED record
  await assertFails(
    trainerDb.collection("attendance_records").doc(recordId).update({
      approvalStatus: "REJECTED",
      reviewedByUserId: TRAINER_UID,
      reviewedByName: "Abebe Tadesse",
      reviewNote: "Changed mind",
      reviewedAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Trainer queues automated email notification, and recipient marks SENT_VIA_CLIENT
  const notifRef = trainerDb.collection("email_notifications").doc("notif_1");
  await assertSucceeds(
    notifRef.set({
      recipientUserId: TRAINEE_UID,
      recipientName: "Chaltu Bekele",
      recipientEmail: TRAINEE_EMAIL,
      trainerId: TRAINER_UID,
      subject: "[Daro Lebu TVET] Morning Session Attendance Approved (2026-12-04)",
      body: "Dear Chaltu Bekele, Your morning attendance was approved.",
      attendanceRecordId: recordId,
      statusLabel: "QUEUED",
      createdByUid: TRAINER_UID,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(traineeDb.collection("email_notifications").where("recipientUserId", "==", TRAINEE_UID).get());
  await assertSucceeds(
    traineeDb.collection("email_notifications").doc("notif_1").update({
      statusLabel: "SENT_VIA_CLIENT",
      dispatchedAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("Tampered future timestamps and @DocumentId 'id' fields are rejected", async () => {
  await seedCollegeBaseline();
  const traineeDb = traineeContext().firestore();
  const futureTime = new Date(Date.now() + 60000);

  await assertFails(
    traineeDb.collection("attendance_records").doc(`${TRAINEE_UID}_2026-12-05_MORNING_class_ict_l3`).set({
      id: "forbidden_id_key",
      userId: TRAINEE_UID,
      userName: "Chaltu Bekele",
      userEmail: TRAINEE_EMAIL,
      userRole: "TRAINEE",
      classIdKey: "class_ict_l3",
      className: "ICT-L3-A – Network Servicing Level 3",
      trainerId: TRAINER_UID,
      attendanceDate: "2026-12-05",
      sessionType: "MORNING",
      attendanceStatus: "PRESENT",
      approvalStatus: "PENDING",
      submittedAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  await assertFails(
    traineeDb.collection("attendance_records").doc(`${TRAINEE_UID}_2026-12-05_MORNING_class_ict_l3`).set({
      userId: TRAINEE_UID,
      userName: "Chaltu Bekele",
      userEmail: TRAINEE_EMAIL,
      userRole: "TRAINEE",
      classIdKey: "class_ict_l3",
      className: "ICT-L3-A – Network Servicing Level 3",
      trainerId: TRAINER_UID,
      attendanceDate: "2026-12-05",
      sessionType: "MORNING",
      attendanceStatus: "PRESENT",
      approvalStatus: "PENDING",
      submittedAt: futureTime,
      updatedAt: futureTime,
    })
  );
});

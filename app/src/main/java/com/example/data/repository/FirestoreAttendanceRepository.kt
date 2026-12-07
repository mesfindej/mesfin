package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ActivityActionType
import com.example.data.model.ActivityLog
import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.model.ClassEnrollment
import com.example.data.model.CollegeClass
import com.example.data.model.EmailNotification
import com.example.data.model.PreRegistration
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FirestoreAttendanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "mesfindejene94@gmail.com"
    }

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun <T> Flow<T>.handleSnapshotErrors(path: String, operation: OperationType): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val uid = auth.currentUser?.uid
            if (!uid.isNullOrBlank()) {
                handleFirestoreError(firestoreError ?: error, operation, path)
            }
            throw error
        }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .handleSnapshotErrors(path, OperationType.GET)
        )
    }

    fun observeMyPreRegistration(email: String): Flow<PreRegistration?> = flow {
        val cleanEmail = email.trim().lowercase(Locale.ROOT)
        if (cleanEmail.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "pre_registrations"
        emitAll(
            db.collection(path)
                .whereEqualTo("email", cleanEmail)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PreRegistration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .firstOrNull()
                }
                .handleSnapshotErrors(path, OperationType.LIST)
        )
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.role }, { it.fullName }))
                }
                .handleSnapshotErrors(path, OperationType.LIST)
        )
    }

    fun observePreRegistrations(): Flow<List<PreRegistration>> = flow {
        val path = "pre_registrations"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PreRegistration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName }
                }
                .handleSnapshotErrors(path, OperationType.LIST)
        )
    }

    fun observeClassesForAdmin(): Flow<List<CollegeClass>> = flow {
        val path = "college_classes"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CollegeClass::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.classCode }
                }
                .handleSnapshotErrors(path, OperationType.LIST)
        )
    }

    fun observeClassesForTrainer(trainerId: String): Flow<List<CollegeClass>> = flow {
        val path = "college_classes"
        emitAll(
            db.collection(path)
                .whereEqualTo("trainerId", trainerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CollegeClass::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.classCode }
                }
                .handleSnapshotErrors(path, OperationType.LIST)
        )
    }

    fun observeEnrollmentsForAdmin(): Flow<List<ClassEnrollment>> = flow {
        val path = "class_enrollments"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClassEnrollment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleSnapshotErrors(path, OperationType.LIST)
        )
    }

    fun observeEnrollmentsForTrainer(trainerId: String): Flow<List<ClassEnrollment>> = flow {
        val path = "class_enrollments"
        emitAll(
            db.collection(path)
                .whereEqualTo("trainerId", trainerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClassEnrollment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleSnapshotErrors(path, OperationType.LIST)
        )
    }

    fun observeEnrollmentsForTrainee(traineeId: String): Flow<List<ClassEnrollment>> = flow {
        val path = "class_enrollments"
        emitAll(
            db.collection(path)
                .whereEqualTo("traineeId", traineeId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClassEnrollment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.classCode }
                }
                .handleSnapshotErrors(path, OperationType.LIST)
        )
    }

    fun observePersonalAttendance(userId: String): Flow<List<AttendanceRecord>> = flow {
        val path = "attendance_records"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.submittedAt ?: Timestamp(0, 0) }
                }
                .handleSnapshotErrors(path, OperationType.LIST)
        )
    }

    fun observeTrainerClassAttendance(trainerId: String): Flow<List<AttendanceRecord>> = flow {
        val path = "attendance_records"
        emitAll(
            db.collection(path)
                .whereEqualTo("trainerId", trainerId)
                .whereEqualTo("userRole", UserRole.TRAINEE.name)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.submittedAt ?: Timestamp(0, 0) }
                }
                .handleSnapshotErrors(path, OperationType.LIST)
        )
    }

    fun observeAllAttendance(): Flow<List<AttendanceRecord>> = flow {
        val path = "attendance_records"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.submittedAt ?: Timestamp(0, 0) }
                }
                .handleSnapshotErrors(path, OperationType.LIST)
        )
    }

    fun observeNotificationsForAdmin(): Flow<List<EmailNotification>> = flow {
        val path = "email_notifications"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(EmailNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleSnapshotErrors(path, OperationType.LIST)
        )
    }

    fun observeNotificationsForTrainer(trainerId: String): Flow<List<EmailNotification>> = flow {
        val path = "email_notifications"
        emitAll(
            db.collection(path)
                .whereEqualTo("trainerId", trainerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(EmailNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleSnapshotErrors(path, OperationType.LIST)
        )
    }

    fun observeNotificationsForUser(userId: String): Flow<List<EmailNotification>> = flow {
        val path = "email_notifications"
        emitAll(
            db.collection(path)
                .whereEqualTo("recipientUserId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(EmailNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleSnapshotErrors(path, OperationType.LIST)
        )
    }

    fun observeRecentLogs(): Flow<List<ActivityLog>> = flow {
        val path = "activity_logs"
        emitAll(
            db.collection(path)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleSnapshotErrors(path, OperationType.LIST)
        )
    }

    suspend fun completeOnboardingProfile(
        fullName: String,
        staffOrStudentId: String,
        role: UserRole,
        department: String,
        phone: String,
        invite: PreRegistration?
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val firebaseUser = auth.currentUser ?: error("Not signed in")
            val email = (firebaseUser.email ?: "").trim().lowercase(Locale.ROOT)
            require(email.isNotBlank()) { "Verified Google email is required." }

            val isBootstrapAdmin = email == BOOTSTRAP_ADMIN_EMAIL && firebaseUser.isEmailVerified
            val resolvedRole = when {
                invite != null -> invite.roleEnum()
                isBootstrapAdmin -> UserRole.ADMIN
                role == UserRole.TRAINEE || role == UserRole.OTHER_USER -> role
                else -> return Result.failure(
                    SecurityException("Administrator and Trainer accounts require pre-registration by an Administrator.")
                )
            }

            if (fullName.trim().length < 2) {
                return Result.failure(IllegalArgumentException("Full name must be at least 2 characters."))
            }
            if (staffOrStudentId.trim().length < 3) {
                return Result.failure(IllegalArgumentException("College ID must be at least 3 characters."))
            }

            val cleanDept = department.trim().ifBlank { "General TVET" }
            val cleanPhone = phone.trim()

            if (resolvedRole == UserRole.ADMIN && isBootstrapAdmin) {
                val adminRef = db.collection("admins").document(uid)
                path = adminRef.path
                adminRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to email,
                        "grantedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val payload = mapOf(
                "userId" to uid,
                "fullName" to fullName.trim(),
                "email" to email,
                "staffOrStudentId" to staffOrStudentId.trim().uppercase(Locale.ROOT),
                "role" to resolvedRole.name,
                "department" to cleanDept,
                "phone" to cleanPhone.ifBlank { null },
                "active" to (invite?.active ?: true),
                "canSubmitAttendance" to (invite?.canSubmitAttendance ?: true),
                "canViewReports" to (invite?.canViewReports ?: (resolvedRole == UserRole.ADMIN)),
                "inviteId" to invite?.id?.takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            userRef.set(payload).await()

            if (invite != null && invite.id.isNotBlank()) {
                if (resolvedRole == UserRole.ADMIN) {
                    db.collection("admins").document(uid).set(
                        mapOf(
                            "userId" to uid,
                            "email" to email,
                            "grantedByUid" to invite.createdByUid.ifBlank { uid },
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                db.collection("pre_registrations").document(invite.id).delete().await()
            }

            logAction(
                actorId = uid,
                actorName = fullName.trim(),
                actorRole = resolvedRole.badgeLabel,
                actionType = ActivityActionType.USER_CREATED,
                targetSummary = "${fullName.trim()} (${resolvedRole.badgeLabel})",
                details = "Completed Google Sign-In onboarding with ID ${staffOrStudentId.trim().uppercase(Locale.ROOT)}."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminCreatePreRegistration(
        actor: UserProfile,
        fullName: String,
        email: String,
        staffOrStudentId: String,
        role: UserRole,
        department: String,
        phone: String,
        canSubmitAttendance: Boolean,
        canViewReports: Boolean
    ): Result<Unit> {
        var path = "pre_registrations"
        return try {
            val actorUid = requireUserId()
            requireAdmin(actor)
            validateProfileInput(fullName, email, staffOrStudentId)?.let {
                return Result.failure(IllegalArgumentException(it))
            }
            val cleanEmail = email.trim().lowercase(Locale.ROOT)
            val docRef = db.collection("pre_registrations").document()
            path = docRef.path
            val payload = mapOf(
                "email" to cleanEmail,
                "fullName" to fullName.trim(),
                "staffOrStudentId" to staffOrStudentId.trim().uppercase(Locale.ROOT),
                "role" to role.name,
                "department" to department.trim().ifBlank { "General TVET" },
                "phone" to phone.trim().ifBlank { null },
                "active" to true,
                "canSubmitAttendance" to canSubmitAttendance,
                "canViewReports" to (canViewReports || role == UserRole.ADMIN),
                "createdByUid" to actorUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            logAction(
                actorId = actorUid,
                actorName = actor.fullName,
                actorRole = actor.roleEnum().badgeLabel,
                actionType = ActivityActionType.USER_CREATED,
                targetSummary = "${fullName.trim()} (${role.badgeLabel})",
                details = "Pre-registered $cleanEmail (${staffOrStudentId.trim().uppercase(Locale.ROOT)})."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeletePreRegistration(actor: UserProfile, invite: PreRegistration): Result<Unit> {
        val path = "pre_registrations/${invite.id}"
        return try {
            val actorUid = requireUserId()
            requireAdmin(actor)
            db.collection("pre_registrations").document(invite.id).delete().await()
            logAction(
                actorId = actorUid,
                actorName = actor.fullName,
                actorRole = actor.roleEnum().badgeLabel,
                actionType = ActivityActionType.USER_DELETED,
                targetSummary = "${invite.fullName} (Invite)",
                details = "Removed pre-registration for ${invite.email}."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUser(
        actor: UserProfile,
        existingUser: UserProfile,
        fullName: String,
        staffOrStudentId: String,
        role: UserRole,
        department: String,
        phone: String,
        active: Boolean,
        canSubmitAttendance: Boolean,
        canViewReports: Boolean
    ): Result<Unit> {
        val path = "users/${existingUser.userId}"
        return try {
            val actorUid = requireUserId()
            requireAdmin(actor)
            validateProfileInput(fullName, existingUser.email, staffOrStudentId)?.let {
                return Result.failure(IllegalArgumentException(it))
            }
            if (existingUser.userId == actorUid && (!active || role != UserRole.ADMIN)) {
                return Result.failure(IllegalArgumentException("You cannot deactivate or demote your own Admin account."))
            }

            val updates = mapOf(
                "fullName" to fullName.trim(),
                "staffOrStudentId" to staffOrStudentId.trim().uppercase(Locale.ROOT),
                "role" to role.name,
                "department" to department.trim().ifBlank { "General TVET" },
                "phone" to phone.trim(),
                "active" to active,
                "canSubmitAttendance" to canSubmitAttendance,
                "canViewReports" to (canViewReports || role == UserRole.ADMIN),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(existingUser.userId).update(updates).await()

            val adminRef = db.collection("admins").document(existingUser.userId)
            if (role == UserRole.ADMIN && active) {
                if (!adminRef.get().await().exists()) {
                    adminRef.set(
                        mapOf(
                            "userId" to existingUser.userId,
                            "email" to existingUser.email,
                            "grantedByUid" to actorUid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else if (existingUser.userId != actorUid) {
                adminRef.delete().await()
            }

            logAction(
                actorId = actorUid,
                actorName = actor.fullName,
                actorRole = actor.roleEnum().badgeLabel,
                actionType = ActivityActionType.USER_UPDATED,
                targetSummary = "${fullName.trim()} (${role.badgeLabel})",
                details = "Updated account permissions (Active: $active, Dept: $department)."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteUser(actor: UserProfile, target: UserProfile): Result<Unit> {
        val path = "users/${target.userId}"
        return try {
            val actorUid = requireUserId()
            requireAdmin(actor)
            if (target.userId == actorUid) {
                return Result.failure(IllegalArgumentException("Cannot remove your own active Administrator account."))
            }
            db.collection("users").document(target.userId).delete().await()
            db.collection("admins").document(target.userId).delete().await()
            logAction(
                actorId = actorUid,
                actorName = actor.fullName,
                actorRole = actor.roleEnum().badgeLabel,
                actionType = ActivityActionType.USER_DELETED,
                targetSummary = "${target.fullName} (${target.roleEnum().badgeLabel})",
                details = "Removed user ${target.staffOrStudentId} (${target.email})."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createOrUpdateClass(
        actor: UserProfile,
        existingClass: CollegeClass?,
        classCode: String,
        className: String,
        department: String,
        academicTerm: String,
        scheduleText: String,
        trainer: UserProfile?
    ): Result<Unit> {
        var path = "college_classes"
        return try {
            val actorUid = requireUserId()
            requireAdmin(actor)
            if (classCode.trim().length < 2 || className.trim().length < 2) {
                return Result.failure(IllegalArgumentException("Class code and title must be at least 2 characters."))
            }
            if (trainer != null && trainer.roleEnum() != UserRole.TRAINER) {
                return Result.failure(IllegalArgumentException("Assigned instructor must have the Trainer role."))
            }
            val normalizedCode = classCode.trim().uppercase(Locale.ROOT)
            val trainerId = trainer?.userId
            val trainerName = trainer?.fullName ?: "Unassigned"

            if (existingClass == null) {
                val docRef = db.collection("college_classes").document()
                path = docRef.path
                val payload = mapOf(
                    "classCode" to normalizedCode,
                    "className" to className.trim(),
                    "department" to department.trim().ifBlank { "Technical Trade" },
                    "academicTerm" to academicTerm.trim().ifBlank { "2026/27" },
                    "scheduleText" to scheduleText.trim().ifBlank { "Mon–Fri • 08:00–17:30" },
                    "trainerId" to trainerId,
                    "trainerName" to trainerName,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
                logAction(
                    actorId = actorUid,
                    actorName = actor.fullName,
                    actorRole = actor.roleEnum().badgeLabel,
                    actionType = ActivityActionType.CLASS_CREATED,
                    targetSummary = "$normalizedCode – ${className.trim()}",
                    details = "Trainer assigned: $trainerName."
                )
            } else {
                val docRef = db.collection("college_classes").document(existingClass.id)
                path = docRef.path
                val updates = mutableMapOf<String, Any>(
                    "classCode" to normalizedCode,
                    "className" to className.trim(),
                    "department" to department.trim().ifBlank { "Technical Trade" },
                    "academicTerm" to academicTerm.trim().ifBlank { "2026/27" },
                    "scheduleText" to scheduleText.trim().ifBlank { "Mon–Fri • 08:00–17:30" },
                    "trainerName" to trainerName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (trainerId != null) {
                    updates["trainerId"] = trainerId
                } else {
                    updates["trainerId"] = FieldValue.delete()
                }
                docRef.update(updates).await()
                logAction(
                    actorId = actorUid,
                    actorName = actor.fullName,
                    actorRole = actor.roleEnum().badgeLabel,
                    actionType = ActivityActionType.CLASS_UPDATED,
                    targetSummary = "$normalizedCode – ${className.trim()}",
                    details = "Updated class details & trainer ($trainerName)."
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteClass(actor: UserProfile, collegeClass: CollegeClass): Result<Unit> {
        val path = "college_classes/${collegeClass.id}"
        return try {
            val actorUid = requireUserId()
            requireAdmin(actor)
            db.collection("college_classes").document(collegeClass.id).delete().await()
            logAction(
                actorId = actorUid,
                actorName = actor.fullName,
                actorRole = actor.roleEnum().badgeLabel,
                actionType = ActivityActionType.CLASS_DELETED,
                targetSummary = "${collegeClass.classCode} – ${collegeClass.className}",
                details = "Deleted class."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun enrollTrainee(actor: UserProfile, collegeClass: CollegeClass, trainee: UserProfile): Result<Unit> {
        val enrollmentId = "${collegeClass.id}_${trainee.userId}"
        val path = "class_enrollments/$enrollmentId"
        return try {
            val actorUid = requireUserId()
            requireAdmin(actor)
            if (trainee.roleEnum() != UserRole.TRAINEE) {
                return Result.failure(IllegalArgumentException("Only Trainee accounts can be enrolled."))
            }
            val payload = mapOf(
                "classId" to collegeClass.id,
                "classCode" to collegeClass.classCode,
                "className" to collegeClass.className,
                "department" to collegeClass.department,
                "academicTerm" to collegeClass.academicTerm,
                "scheduleText" to collegeClass.scheduleText,
                "trainerId" to collegeClass.trainerId,
                "trainerName" to collegeClass.trainerName,
                "traineeId" to trainee.userId,
                "traineeName" to trainee.fullName,
                "traineeCode" to trainee.staffOrStudentId,
                "enrolledByUid" to actorUid,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            db.collection("class_enrollments").document(enrollmentId).set(payload).await()
            logAction(
                actorId = actorUid,
                actorName = actor.fullName,
                actorRole = actor.roleEnum().badgeLabel,
                actionType = ActivityActionType.TRAINEE_ENROLLED,
                targetSummary = "${trainee.fullName} → ${collegeClass.classCode}",
                details = "Enrolled ${trainee.staffOrStudentId} in ${collegeClass.className}."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun unenrollTrainee(actor: UserProfile, enrollment: ClassEnrollment): Result<Unit> {
        val path = "class_enrollments/${enrollment.id}"
        return try {
            val actorUid = requireUserId()
            requireAdmin(actor)
            db.collection("class_enrollments").document(enrollment.id).delete().await()
            logAction(
                actorId = actorUid,
                actorName = actor.fullName,
                actorRole = actor.roleEnum().badgeLabel,
                actionType = ActivityActionType.TRAINEE_UNENROLLED,
                targetSummary = "${enrollment.traineeName} × ${enrollment.classCode}",
                details = "Removed trainee enrollment from ${enrollment.className}."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitAttendance(
        user: UserProfile,
        dateIso: String,
        session: AttendanceSession,
        status: AttendanceStatus,
        selectedEnrollment: ClassEnrollment?,
        notes: String
    ): Result<Unit> {
        val uid = requireUserId()
        if (!user.active || !user.canSubmitAttendance) {
            return Result.failure(SecurityException("Your account does not have permission to submit attendance."))
        }
        val isTrainee = user.roleEnum() == UserRole.TRAINEE
        if (isTrainee && selectedEnrollment == null) {
            return Result.failure(
                IllegalArgumentException("Please select an enrolled class or ask an Administrator to enroll you.")
            )
        }
        val classIdKey = if (isTrainee && selectedEnrollment != null) selectedEnrollment.classId else "personal"
        val className = if (isTrainee && selectedEnrollment != null) {
            "${selectedEnrollment.classCode} – ${selectedEnrollment.className}"
        } else {
            "Personal Daily Attendance"
        }
        val trainerId = if (isTrainee) selectedEnrollment?.trainerId else null
        val recordId = "${uid}_${dateIso}_${session.name}_${classIdKey}"
        val docRef = db.collection("attendance_records").document(recordId)

        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.failure(
                    IllegalStateException(
                        "Duplicate prevented: You already submitted ${session.displayName} attendance for $dateIso ($className)."
                    )
                )
            }

            val approval = if (isTrainee) ApprovalStatus.PENDING else ApprovalStatus.RECORDED
            val payload = mapOf(
                "userId" to uid,
                "userName" to user.fullName,
                "userEmail" to user.email,
                "userRole" to user.roleEnum().name,
                "classIdKey" to classIdKey,
                "className" to className,
                "trainerId" to trainerId,
                "attendanceDate" to dateIso,
                "sessionType" to session.name,
                "attendanceStatus" to status.name,
                "approvalStatus" to approval.name,
                "notes" to notes.trim().take(300).ifBlank { null },
                "submittedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            logAction(
                actorId = uid,
                actorName = user.fullName,
                actorRole = user.roleEnum().badgeLabel,
                actionType = ActivityActionType.ATTENDANCE_SUBMITTED,
                targetSummary = "${session.displayName} • $dateIso (${status.displayName})",
                details = "Scope: $className | Status: ${approval.displayName}."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun reviewAttendance(
        reviewer: UserProfile,
        record: AttendanceRecord,
        approve: Boolean,
        reviewNote: String
    ): Result<Unit> {
        val path = "attendance_records/${record.id}"
        return try {
            val reviewerUid = requireUserId()
            val reviewerRole = reviewer.roleEnum()
            val isAdmin = reviewerRole == UserRole.ADMIN
            val isAssignedTrainer = reviewerRole == UserRole.TRAINER && record.trainerId == reviewerUid
            if (!isAdmin && !isAssignedTrainer) {
                return Result.failure(
                    SecurityException("Only an Administrator or the assigned Class Trainer can review this submission.")
                )
            }

            val newStatus = if (approve) ApprovalStatus.APPROVED else ApprovalStatus.REJECTED
            val cleanedNote = reviewNote.trim().take(300).ifBlank {
                if (approve) "Verified by ${reviewer.fullName}" else "Rejected during attendance verification"
            }

            db.collection("attendance_records").document(record.id).update(
                mapOf(
                    "approvalStatus" to newStatus.name,
                    "reviewedByUserId" to reviewerUid,
                    "reviewedByName" to reviewer.fullName,
                    "reviewNote" to cleanedNote,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            logAction(
                actorId = reviewerUid,
                actorName = reviewer.fullName,
                actorRole = reviewerRole.badgeLabel,
                actionType = if (approve) ActivityActionType.ATTENDANCE_APPROVED else ActivityActionType.ATTENDANCE_REJECTED,
                targetSummary = "${record.userName} • ${record.sessionEnum().displayName} (${record.attendanceDate})",
                details = "Decision: ${newStatus.displayName}. Remarks: $cleanedNote"
            )

            // Queue automated email notification document in Firestore
            val formattedTime = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date())
            val subject = "[Daro Lebu TVET] ${record.sessionEnum().displayName} Attendance ${newStatus.displayName} (${record.attendanceDate})"
            val body = buildString {
                appendLine("Dear ${record.userName},")
                appendLine()
                appendLine("Your attendance submission at Daro Lebu TVET College has been updated.")
                appendLine("• Date: ${record.attendanceDate}")
                appendLine("• Session: ${record.sessionEnum().displayName} (${record.sessionEnum().windowLabel})")
                appendLine("• Class: ${record.className}")
                appendLine("• Recorded Status: ${record.attendanceStatusEnum().displayName}")
                appendLine("• Approval Decision: ${newStatus.displayName}")
                appendLine("• Reviewed By: ${reviewer.fullName} (${reviewerRole.displayName})")
                appendLine("• Reviewer Remarks: $cleanedNote")
                appendLine("• Updated At: $formattedTime")
                appendLine()
                appendLine("Regards,")
                appendLine("Daro Lebu TVET College Attendance Management System")
            }

            val notifRef = db.collection("email_notifications").document()
            val notifPayload = mapOf(
                "recipientUserId" to record.userId,
                "recipientName" to record.userName,
                "recipientEmail" to record.userEmail,
                "trainerId" to record.trainerId,
                "subject" to subject,
                "body" to body,
                "attendanceRecordId" to record.id,
                "statusLabel" to "QUEUED",
                "createdByUid" to reviewerUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            notifRef.set(notifPayload).await()

            logAction(
                actorId = reviewerUid,
                actorName = reviewer.fullName,
                actorRole = reviewerRole.badgeLabel,
                actionType = ActivityActionType.EMAIL_NOTIFICATION_GENERATED,
                targetSummary = record.userEmail,
                details = "Queued status-update email: $subject"
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markEmailDispatched(actor: UserProfile, notification: EmailNotification): Result<Unit> {
        val path = "email_notifications/${notification.id}"
        return try {
            val actorUid = requireUserId()
            db.collection("email_notifications").document(notification.id).update(
                mapOf(
                    "statusLabel" to "SENT_VIA_CLIENT",
                    "dispatchedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAction(
                actorId = actorUid,
                actorName = actor.fullName,
                actorRole = actor.roleEnum().badgeLabel,
                actionType = ActivityActionType.EMAIL_DISPATCHED,
                targetSummary = notification.recipientEmail,
                details = "Dispatched email via mail client: ${notification.subject}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun buildCsvReport(records: List<AttendanceRecord>): String {
        val header = "Date,Session,User Name,Email,Role,Class,Attendance Status,Approval Status,Reviewed By,Notes"
        val rows = records.joinToString("\n") { r ->
            listOf(
                r.attendanceDate,
                r.sessionEnum().displayName,
                r.userName,
                r.userEmail,
                r.roleEnum().displayName,
                r.className,
                r.attendanceStatusEnum().displayName,
                r.approvalStatusEnum().displayName,
                r.reviewedByName ?: "-",
                r.reviewNote.ifBlank { r.notes }
            ).joinToString(",") { cell ->
                "\"${cell.replace("\"", "\"\"")}\""
            }
        }
        return "$header\n$rows"
    }

    private suspend fun logAction(
        actorId: String,
        actorName: String,
        actorRole: String,
        actionType: ActivityActionType,
        targetSummary: String,
        details: String
    ) {
        try {
            db.collection("activity_logs").document().set(
                mapOf(
                    "actorUserId" to actorId,
                    "actorName" to actorName.take(120),
                    "actorRole" to actorRole.take(40),
                    "actionType" to actionType.name,
                    "targetSummary" to targetSummary.take(240),
                    "details" to details.take(500),
                    "timestamp" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Best-effort audit logging should not crash primary actions
        }
    }

    private fun requireAdmin(actor: UserProfile) {
        if (actor.roleEnum() != UserRole.ADMIN || !actor.active) {
            throw SecurityException("Administrator privileges required for this action.")
        }
    }

    private fun validateProfileInput(fullName: String, email: String, staffId: String): String? {
        if (fullName.trim().length < 2) return "Full name must be at least 2 characters."
        val cleanEmail = email.trim()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) return "Please enter a valid Google email address."
        if (staffId.trim().length < 3) return "College ID must be at least 3 characters."
        return null
    }
}

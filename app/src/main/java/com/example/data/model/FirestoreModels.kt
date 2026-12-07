package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val staffOrStudentId: String = "",
    val role: String = UserRole.OTHER_USER.name,
    val department: String = "",
    val phone: String = "",
    val active: Boolean = true,
    val canSubmitAttendance: Boolean = true,
    val canViewReports: Boolean = false,
    val inviteId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole =
        enumValues<UserRole>().firstOrNull { it.name == role } ?: UserRole.OTHER_USER
}

@Keep
@IgnoreExtraProperties
data class PreRegistration(
    @DocumentId val id: String = "",
    val email: String = "",
    val fullName: String = "",
    val staffOrStudentId: String = "",
    val role: String = UserRole.TRAINEE.name,
    val department: String = "",
    val phone: String = "",
    val active: Boolean = true,
    val canSubmitAttendance: Boolean = true,
    val canViewReports: Boolean = false,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole =
        enumValues<UserRole>().firstOrNull { it.name == role } ?: UserRole.TRAINEE
}

@Keep
@IgnoreExtraProperties
data class CollegeClass(
    @DocumentId val id: String = "",
    val classCode: String = "",
    val className: String = "",
    val department: String = "",
    val academicTerm: String = "",
    val scheduleText: String = "",
    val trainerId: String? = null,
    val trainerName: String = "Unassigned",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClassEnrollment(
    @DocumentId val id: String = "",
    val classId: String = "",
    val classCode: String = "",
    val className: String = "",
    val department: String = "",
    val academicTerm: String = "",
    val scheduleText: String = "",
    val trainerId: String? = null,
    val trainerName: String = "Unassigned",
    val traineeId: String = "",
    val traineeName: String = "",
    val traineeCode: String = "",
    val enrolledByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val userRole: String = UserRole.OTHER_USER.name,
    val classIdKey: String = "personal",
    val className: String = "Personal Daily Attendance",
    val trainerId: String? = null,
    val attendanceDate: String = "",
    val sessionType: String = AttendanceSession.MORNING.name,
    val attendanceStatus: String = AttendanceStatus.PRESENT.name,
    val approvalStatus: String = ApprovalStatus.PENDING.name,
    val notes: String = "",
    @ServerTimestamp val submittedAt: Timestamp? = null,
    val reviewedByUserId: String? = null,
    val reviewedByName: String? = null,
    val reviewNote: String = "",
    val reviewedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole =
        enumValues<UserRole>().firstOrNull { it.name == userRole } ?: UserRole.OTHER_USER

    fun sessionEnum(): AttendanceSession =
        enumValues<AttendanceSession>().firstOrNull { it.name == sessionType } ?: AttendanceSession.MORNING

    fun attendanceStatusEnum(): AttendanceStatus =
        enumValues<AttendanceStatus>().firstOrNull { it.name == attendanceStatus } ?: AttendanceStatus.PRESENT

    fun approvalStatusEnum(): ApprovalStatus =
        enumValues<ApprovalStatus>().firstOrNull { it.name == approvalStatus } ?: ApprovalStatus.PENDING
}

@Keep
@IgnoreExtraProperties
data class EmailNotification(
    @DocumentId val id: String = "",
    val recipientUserId: String = "",
    val recipientName: String = "",
    val recipientEmail: String = "",
    val trainerId: String? = null,
    val subject: String = "",
    val body: String = "",
    val attendanceRecordId: String? = null,
    val statusLabel: String = "QUEUED",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val dispatchedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val actorUserId: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val actionType: String = ActivityActionType.LOGIN.name,
    val targetSummary: String = "",
    val details: String = "",
    @ServerTimestamp val timestamp: Timestamp? = null
) {
    fun actionEnum(): ActivityActionType =
        enumValues<ActivityActionType>().firstOrNull { it.name == actionType } ?: ActivityActionType.LOGIN
}

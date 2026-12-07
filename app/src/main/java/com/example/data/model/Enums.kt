package com.example.data.model

enum class UserRole(
    val displayName: String,
    val badgeLabel: String,
    val description: String
) {
    ADMIN(
        displayName = "Administrator",
        badgeLabel = "ADMIN",
        description = "Full system control, user & class management, and audit oversight"
    ),
    TRAINER(
        displayName = "Trainer (Staff)",
        badgeLabel = "TRAINER",
        description = "Manages assigned classes, trainee enrollment view, and attendance approvals"
    ),
    TRAINEE(
        displayName = "Trainee (Student)",
        badgeLabel = "TRAINEE",
        description = "Submits daily morning/afternoon attendance and tracks approval status"
    ),
    OTHER_USER(
        displayName = "Other Staff / User",
        badgeLabel = "STAFF",
        description = "Records daily morning/afternoon personal attendance and views history"
    )
}

enum class AttendanceSession(
    val displayName: String,
    val windowLabel: String
) {
    MORNING("Morning", "08:00 AM – 12:00 PM"),
    AFTERNOON("Afternoon", "01:30 PM – 05:30 PM")
}

enum class AttendanceStatus(val displayName: String) {
    PRESENT("Present"),
    LATE("Late"),
    ABSENT("Absent"),
    EXCUSED("Excused")
}

enum class ApprovalStatus(val displayName: String) {
    PENDING("Pending Review"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    RECORDED("Recorded")
}

enum class ActivityActionType(val label: String) {
    SYSTEM_INIT("System Initialized"),
    LOGIN("User Login"),
    LOGOUT("User Logout"),
    USER_CREATED("User Registered"),
    USER_UPDATED("User Updated"),
    USER_DELETED("User Removed"),
    CLASS_CREATED("Class Created"),
    CLASS_UPDATED("Class Updated"),
    CLASS_DELETED("Class Removed"),
    TRAINEE_ENROLLED("Trainee Enrolled"),
    TRAINEE_UNENROLLED("Trainee Unenrolled"),
    ATTENDANCE_SUBMITTED("Attendance Submitted"),
    ATTENDANCE_APPROVED("Attendance Approved"),
    ATTENDANCE_REJECTED("Attendance Rejected"),
    EMAIL_NOTIFICATION_GENERATED("Email Alert Queued"),
    EMAIL_DISPATCHED("Email Alert Sent")
}

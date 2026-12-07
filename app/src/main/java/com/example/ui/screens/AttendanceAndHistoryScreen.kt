package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.model.ClassEnrollment
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.ApprovalStatusBadge
import com.example.ui.components.AttendanceStatusPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.SessionChip
import com.example.ui.components.StatMetricCard
import com.example.ui.components.formatTimestamp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceAndHistoryScreen(
    currentUser: UserProfile,
    todayIso: String,
    enrolledClasses: List<ClassEnrollment>,
    personalRecords: List<AttendanceRecord>,
    isBusy: Boolean,
    adminTotalUsers: Int = 0,
    adminTotalClasses: Int = 0,
    pendingApprovalCount: Int = 0,
    onSubmitAttendance: (
        dateIso: String,
        session: AttendanceSession,
        status: AttendanceStatus,
        selectedEnrollment: ClassEnrollment?,
        notes: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSession by rememberSaveable { mutableStateOf(AttendanceSession.MORNING) }
    var selectedStatus by rememberSaveable { mutableStateOf(AttendanceStatus.PRESENT) }
    var selectedClassId by rememberSaveable { mutableStateOf<String?>(null) }
    var notes by rememberSaveable { mutableStateOf("") }
    var historyFilter by rememberSaveable { mutableStateOf("ALL") }

    val activeEnrollment = remember(enrolledClasses, selectedClassId) {
        enrolledClasses.firstOrNull { it.classId == selectedClassId } ?: enrolledClasses.firstOrNull()
    }

    val role = currentUser.roleEnum()
    val targetClassIdKey = if (role == UserRole.TRAINEE && activeEnrollment != null) {
        activeEnrollment.classId
    } else {
        "personal"
    }
    val alreadySubmittedSelected = remember(personalRecords, todayIso, selectedSession, targetClassIdKey) {
        personalRecords.any {
            it.attendanceDate == todayIso &&
                it.sessionEnum() == selectedSession &&
                it.classIdKey == targetClassIdKey
        }
    }

    val filteredHistory = remember(personalRecords, historyFilter) {
        when (historyFilter) {
            "MORNING" -> personalRecords.filter { it.sessionEnum() == AttendanceSession.MORNING }
            "AFTERNOON" -> personalRecords.filter { it.sessionEnum() == AttendanceSession.AFTERNOON }
            "PENDING" -> personalRecords.filter { it.approvalStatusEnum() == ApprovalStatus.PENDING }
            "APPROVED" -> personalRecords.filter { it.approvalStatusEnum() == ApprovalStatus.APPROVED }
            "REJECTED" -> personalRecords.filter { it.approvalStatusEnum() == ApprovalStatus.REJECTED }
            else -> personalRecords
        }
    }

    val approvedOrRecorded = personalRecords.count {
        val status = it.approvalStatusEnum()
        status == ApprovalStatus.APPROVED || status == ApprovalStatus.RECORDED
    }
    val personalPending = personalRecords.count { it.approvalStatusEnum() == ApprovalStatus.PENDING }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Welcome, ${currentUser.fullName}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${currentUser.staffOrStudentId} • ${currentUser.department}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            RoleBadge(role = role)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    when (role) {
                        UserRole.ADMIN -> {
                            StatMetricCard(
                                title = "Registered Users",
                                value = adminTotalUsers.toString(),
                                subtitle = "$adminTotalClasses active classes",
                                icon = Icons.Rounded.Class,
                                modifier = Modifier.weight(1f)
                            )
                            StatMetricCard(
                                title = "Pending Reviews",
                                value = pendingApprovalCount.toString(),
                                subtitle = "Trainee submissions",
                                icon = Icons.Rounded.PendingActions,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        UserRole.TRAINER -> {
                            StatMetricCard(
                                title = "Pending Approvals",
                                value = pendingApprovalCount.toString(),
                                subtitle = "In assigned classes",
                                icon = Icons.Rounded.PendingActions,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            StatMetricCard(
                                title = "My Attendance",
                                value = personalRecords.size.toString(),
                                subtitle = "Sessions recorded",
                                icon = Icons.Rounded.EventAvailable,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        else -> {
                            StatMetricCard(
                                title = "Total Check-Ins",
                                value = personalRecords.size.toString(),
                                subtitle = "$approvedOrRecorded verified",
                                icon = Icons.Rounded.EventAvailable,
                                modifier = Modifier.weight(1f)
                            )
                            StatMetricCard(
                                title = "Pending Review",
                                value = personalPending.toString(),
                                subtitle = "Awaiting trainer",
                                icon = Icons.Rounded.HourglassTop,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = "Daily Attendance Check-In",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Date: $todayIso",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        if (role == UserRole.TRAINEE) {
                            Text(
                                text = "Enrolled Class",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            if (enrolledClasses.isEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "You are not yet enrolled in any class. Ask an Administrator to enroll you before submitting trainee attendance.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    enrolledClasses.forEach { enrollment ->
                                        FilterChip(
                                            selected = activeEnrollment?.classId == enrollment.classId,
                                            onClick = { selectedClassId = enrollment.classId },
                                            label = { Text("${enrollment.classCode} • ${enrollment.className}") }
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }

                        Text(
                            text = "Select Session",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AttendanceSession.entries.forEach { session ->
                                val isSelected = selectedSession == session
                                val isDone = personalRecords.any {
                                    it.attendanceDate == todayIso &&
                                        it.sessionEnum() == session &&
                                        it.classIdKey == targetClassIdKey
                                }
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedSession = session },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isDone) Icons.Rounded.CheckCircle
                                            else if (session == AttendanceSession.MORNING) Icons.Rounded.WbSunny
                                            else Icons.Rounded.NightsStay,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            if (isDone) "${session.displayName} (Done)"
                                            else session.displayName
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("session_chip_${session.name.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = selectedSession.windowLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Attendance Status",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(AttendanceStatus.PRESENT, AttendanceStatus.LATE).forEach { status ->
                                FilterChip(
                                    selected = selectedStatus == status,
                                    onClick = { selectedStatus = status },
                                    label = { Text(status.displayName) },
                                    modifier = Modifier.testTag("status_chip_${status.name.lowercase()}")
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Remarks / Activity Note (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {
                                onSubmitAttendance(todayIso, selectedSession, selectedStatus, activeEnrollment, notes)
                                notes = ""
                            },
                            enabled = !isBusy &&
                                !alreadySubmittedSelected &&
                                currentUser.canSubmitAttendance &&
                                (role != UserRole.TRAINEE || activeEnrollment != null),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("submit_attendance_button")
                        ) {
                            Text(
                                when {
                                    !currentUser.canSubmitAttendance -> "Attendance Disabled by Admin"
                                    alreadySubmittedSelected -> "${selectedSession.displayName} Already Submitted Today"
                                    role == UserRole.TRAINEE && activeEnrollment == null -> "Enrollment Required"
                                    else -> "Submit ${selectedSession.displayName} Attendance"
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = "My Attendance History (${filteredHistory.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val filters = listOf(
                        "ALL" to "All",
                        "MORNING" to "Morning",
                        "AFTERNOON" to "Afternoon",
                        "PENDING" to "Pending",
                        "APPROVED" to "Approved",
                        "REJECTED" to "Rejected"
                    )
                    filters.forEach { (key, label) ->
                        FilterChip(
                            selected = historyFilter == key,
                            onClick = { historyFilter = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        if (filteredHistory.isEmpty()) {
            item {
                Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    EmptyStateCard(
                        title = "No Attendance Records Yet",
                        subtitle = "Submit your Morning or Afternoon session check-in above to start tracking your daily attendance."
                    )
                }
            }
        } else {
            items(filteredHistory, key = { it.id }) { record ->
                Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    AttendanceHistoryCard(record = record)
                }
            }
        }
    }
}

@Composable
fun AttendanceHistoryCard(
    record: AttendanceRecord,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = record.attendanceDate,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    SessionChip(session = record.sessionEnum())
                }
                ApprovalStatusBadge(status = record.approvalStatusEnum())
            }
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = record.className,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                AttendanceStatusPill(status = record.attendanceStatusEnum())
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Submitted: ${formatTimestamp(record.submittedAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (record.notes.isNotBlank()) {
                Text(
                    text = "Note: ${record.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (!record.reviewedByName.isNullOrBlank()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    text = "Reviewed by ${record.reviewedByName}: ${record.reviewNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

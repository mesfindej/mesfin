package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityLog
import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceSession
import com.example.data.model.EmailNotification
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.ApprovalStatusBadge
import com.example.ui.components.AttendanceBreakdownBar
import com.example.ui.components.AttendanceStatusPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.SessionChip
import com.example.ui.components.StatMetricCard
import com.example.ui.components.formatTimestamp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsAndMonitorScreen(
    title: String,
    subtitle: String,
    records: List<AttendanceRecord>,
    allowAdminActions: Boolean,
    onReviewAttendance: (AttendanceRecord, Boolean, String) -> Unit,
    onBuildCsv: (List<AttendanceRecord>) -> String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var sessionFilter by rememberSaveable { mutableStateOf("ALL") }
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }

    val filtered = remember(records, sessionFilter, statusFilter) {
        records.filter { r ->
            val session = r.sessionEnum()
            val approval = r.approvalStatusEnum()
            val matchSession = when (sessionFilter) {
                "MORNING" -> session == AttendanceSession.MORNING
                "AFTERNOON" -> session == AttendanceSession.AFTERNOON
                else -> true
            }
            val matchStatus = when (statusFilter) {
                "PENDING" -> approval == ApprovalStatus.PENDING
                "APPROVED" -> approval == ApprovalStatus.APPROVED
                "REJECTED" -> approval == ApprovalStatus.REJECTED
                "RECORDED" -> approval == ApprovalStatus.RECORDED
                else -> true
            }
            matchSession && matchStatus
        }
    }

    val approvedCount = records.count { it.approvalStatusEnum() == ApprovalStatus.APPROVED }
    val recordedCount = records.count { it.approvalStatusEnum() == ApprovalStatus.RECORDED }
    val pendingCount = records.count { it.approvalStatusEnum() == ApprovalStatus.PENDING }
    val rejectedCount = records.count { it.approvalStatusEnum() == ApprovalStatus.REJECTED }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val csv = onBuildCsv(filtered)
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_SUBJECT, "Daro Lebu TVET Attendance Report")
                                putExtra(Intent.EXTRA_TEXT, csv)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Export Attendance CSV"))
                        },
                        enabled = filtered.isNotEmpty(),
                        modifier = Modifier.testTag("export_csv_button")
                    ) {
                        Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("CSV")
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMetricCard(
                        title = "Total Entries",
                        value = records.size.toString(),
                        subtitle = "${records.count { it.sessionEnum() == AttendanceSession.MORNING }} AM • ${records.count { it.sessionEnum() == AttendanceSession.AFTERNOON }} PM",
                        icon = Icons.Rounded.Assessment,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        title = "Verified",
                        value = "${approvedCount + recordedCount}",
                        subtitle = "$pendingCount pending • $rejectedCount rejected",
                        icon = Icons.Rounded.Check,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(12.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Status Distribution", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        AttendanceBreakdownBar(
                            approved = approvedCount,
                            recorded = recordedCount,
                            pending = pendingCount,
                            rejected = rejectedCount
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("ALL" to "All Sessions", "MORNING" to "Morning", "AFTERNOON" to "Afternoon").forEach { (k, lbl) ->
                        FilterChip(selected = sessionFilter == k, onClick = { sessionFilter = k }, label = { Text(lbl) })
                    }
                    listOf("PENDING" to "Pending", "APPROVED" to "Approved", "REJECTED" to "Rejected").forEach { (k, lbl) ->
                        FilterChip(
                            selected = statusFilter == k,
                            onClick = { statusFilter = if (statusFilter == k) "ALL" else k },
                            label = { Text(lbl) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    EmptyStateCard(
                        title = "No Records Match Filter",
                        subtitle = "Adjust your session or status filters above to inspect attendance records."
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { record ->
                val approvalStatus = record.approvalStatusEnum()
                val role = record.roleEnum()
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(record.userName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${role.displayName} • ${record.className}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            ApprovalStatusBadge(status = approvalStatus)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(record.attendanceDate, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            SessionChip(session = record.sessionEnum())
                            AttendanceStatusPill(status = record.attendanceStatusEnum())
                        }
                        if (allowAdminActions && role == UserRole.TRAINEE && approvalStatus == ApprovalStatus.PENDING) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { onReviewAttendance(record, false, "Rejected by Administrator") },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Close, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reject")
                                }
                                Button(
                                    onClick = { onReviewAttendance(record, true, "Approved by Administrator") },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Check, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Approve")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsAndAuditScreen(
    currentUser: UserProfile,
    notifications: List<EmailNotification>,
    activityLogs: List<ActivityLog>,
    onMarkEmailDispatched: (EmailNotification) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isAdmin = currentUser.roleEnum() == UserRole.ADMIN
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Email Notifications, 1 = System Activity Logs (Admin)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text(
                    text = if (isAdmin) "Audit Logs & Email Alerts" else "Attendance Email Notifications",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Automated status-update emails generated on approval or rejection decisions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isAdmin) {
                    Spacer(Modifier.height(10.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(0, 2)
                        ) {
                            Text("Email Alerts (${notifications.size})")
                        }
                        SegmentedButton(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(1, 2)
                        ) {
                            Text("System Activity (${activityLogs.size})")
                        }
                    }
                }
            }
        }

        if (selectedTab == 0 || !isAdmin) {
            if (notifications.isEmpty()) {
                item {
                    Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                        EmptyStateCard(
                            title = "No Email Alerts Yet",
                            subtitle = "When a Trainer or Administrator approves or rejects trainee attendance, an automated email notification is queued here."
                        )
                    }
                }
            } else {
                items(notifications, key = { it.id }) { alert ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.medium,
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = if (alert.statusLabel == "SENT_VIA_CLIENT") Icons.Rounded.MarkEmailRead else Icons.Rounded.Email,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "To: ${alert.recipientEmail}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = if (alert.statusLabel == "SENT_VIA_CLIENT") "SENT" else "QUEUED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(alert.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(alert.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = formatTimestamp(alert.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        val uri = Uri.parse(
                                            "mailto:${Uri.encode(alert.recipientEmail)}?subject=${Uri.encode(alert.subject)}&body=${Uri.encode(alert.body)}"
                                        )
                                        val mailIntent = Intent(Intent.ACTION_SENDTO, uri)
                                        try {
                                            context.startActivity(mailIntent)
                                            onMarkEmailDispatched(alert)
                                        } catch (_: Exception) {
                                            val fallback = Intent(Intent.ACTION_SEND).apply {
                                                type = "message/rfc822"
                                                putExtra(Intent.EXTRA_EMAIL, arrayOf(alert.recipientEmail))
                                                putExtra(Intent.EXTRA_SUBJECT, alert.subject)
                                                putExtra(Intent.EXTRA_TEXT, alert.body)
                                            }
                                            context.startActivity(Intent.createChooser(fallback, "Send Status Email"))
                                            onMarkEmailDispatched(alert)
                                        }
                                    }
                                ) {
                                    Text("Send via Email App")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (activityLogs.isEmpty()) {
                item {
                    Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                        EmptyStateCard(
                            title = "No Activity Logs",
                            subtitle = "All logins, registrations, class assignments, and attendance reviews are audited here."
                        )
                    }
                }
            } else {
                items(activityLogs, key = { it.id }) { log ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.History, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = log.actionEnum().label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = log.actorRole,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("${log.actorName} → ${log.targetSummary}", style = MaterialTheme.typography.bodyMedium)
                            Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = formatTimestamp(log.timestamp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountProfileScreen(
    currentUser: UserProfile,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val role = currentUser.roleEnum()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(currentUser.fullName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(currentUser.staffOrStudentId, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    RoleBadge(role = role)
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                ProfileDetailRow("Email", currentUser.email)
                ProfileDetailRow("Department", currentUser.department)
                ProfileDetailRow("Phone", currentUser.phone.ifBlank { "Not provided" })
                ProfileDetailRow("Role Privileges", role.description)
                ProfileDetailRow("Attendance Access", if (currentUser.canSubmitAttendance) "Enabled" else "Restricted")
                ProfileDetailRow("Account Created", formatTimestamp(currentUser.createdAt))
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out Securely")
                }
            }
        }
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.ClassEnrollment
import com.example.data.model.CollegeClass
import com.example.data.model.PreRegistration
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoleBadge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminUsersScreen(
    currentAdmin: UserProfile,
    users: List<UserProfile>,
    invites: List<PreRegistration>,
    onCreateInvite: (
        fullName: String,
        email: String,
        staffOrStudentId: String,
        role: UserRole,
        department: String,
        phone: String,
        canSubmitAttendance: Boolean,
        canViewReports: Boolean,
        onComplete: () -> Unit
    ) -> Unit,
    onDeleteInvite: (PreRegistration) -> Unit,
    onUpdateUser: (
        existingUser: UserProfile,
        fullName: String,
        staffOrStudentId: String,
        role: UserRole,
        department: String,
        phone: String,
        active: Boolean,
        canSubmitAttendance: Boolean,
        canViewReports: Boolean,
        onComplete: () -> Unit
    ) -> Unit,
    onDeleteUser: (UserProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var roleFilter by rememberSaveable { mutableStateOf<UserRole?>(null) }
    var editingUser by remember { mutableStateOf<UserProfile?>(null) }
    var showInviteDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<UserProfile?>(null) }

    val filteredUsers = remember(users, searchQuery, roleFilter) {
        users.filter { u ->
            val matchesRole = roleFilter == null || u.roleEnum() == roleFilter
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                u.fullName.lowercase().contains(q) ||
                u.email.lowercase().contains(q) ||
                u.staffOrStudentId.lowercase().contains(q) ||
                u.department.lowercase().contains(q)
            matchesRole && matchesQuery
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Text(
                        text = "User & Role Management",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pre-register users by Google email before their first sign-in, or edit active accounts and permissions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search name, ID, email, or department") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = roleFilter == null,
                            onClick = { roleFilter = null },
                            label = { Text("All (${users.size})") }
                        )
                        UserRole.entries.forEach { role ->
                            val count = users.count { it.roleEnum() == role }
                            FilterChip(
                                selected = roleFilter == role,
                                onClick = { roleFilter = role },
                                label = { Text("${role.badgeLabel} ($count)") }
                            )
                        }
                    }
                }
            }

            if (invites.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Pending Pre-Registrations (${invites.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                items(invites, key = { "inv_${it.id}" }) { invite ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(12.dp).fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.HourglassEmpty, null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${invite.fullName} (${invite.staffOrStudentId})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${invite.email} • ${invite.department}", style = MaterialTheme.typography.bodySmall)
                            }
                            RoleBadge(role = invite.roleEnum())
                            IconButton(onClick = { onDeleteInvite(invite) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Cancel invite", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            if (filteredUsers.isEmpty()) {
                item {
                    Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                        EmptyStateCard(
                            title = "No Active Users Match",
                            subtitle = "Tap + to pre-register a Trainer, Trainee, Administrator, or Staff email."
                        )
                    }
                }
            } else {
                items(filteredUsers, key = { it.userId }) { user ->
                    val role = user.roleEnum()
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
                                    Text(
                                        text = user.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${user.staffOrStudentId} • ${user.department}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                RoleBadge(role = role)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = user.email + if (user.phone.isNotBlank()) " • ${user.phone}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = buildString {
                                        append(if (user.active) "Active" else "Suspended")
                                        append(" • Attend: ${if (user.canSubmitAttendance) "Yes" else "No"}")
                                        append(" • Reports: ${if (user.canViewReports) "Yes" else "No"}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (user.active) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                                )
                                Row {
                                    IconButton(onClick = { editingUser = user }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit ${user.fullName}")
                                    }
                                    if (user.userId != currentAdmin.userId) {
                                        IconButton(onClick = { deleteCandidate = user }) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = "Remove ${user.fullName}",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showInviteDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_user_fab")
        ) {
            Icon(Icons.Rounded.PersonAdd, contentDescription = "Register User by Email")
        }
    }

    if (showInviteDialog) {
        InviteUserDialog(
            onDismiss = { showInviteDialog = false },
            onCreate = { name, email, idNo, role, dept, phone, canAttend, canReports ->
                onCreateInvite(name, email, idNo, role, dept, phone, canAttend, canReports) {
                    showInviteDialog = false
                }
            }
        )
    }

    editingUser?.let { target ->
        EditUserDialog(
            existingUser = target,
            onDismiss = { editingUser = null },
            onSave = { name, idNo, role, dept, phone, active, canAttend, canReports ->
                onUpdateUser(target, name, idNo, role, dept, phone, active, canAttend, canReports) {
                    editingUser = null
                }
            }
        )
    }

    deleteCandidate?.let { user ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Remove User Account") },
            text = { Text("Remove ${user.fullName} (${user.roleEnum().displayName}) from Daro Lebu TVET?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteUser(user)
                        deleteCandidate = null
                    }
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InviteUserDialog(
    onDismiss: () -> Unit,
    onCreate: (
        fullName: String,
        email: String,
        idNo: String,
        role: UserRole,
        department: String,
        phone: String,
        canSubmitAttendance: Boolean,
        canViewReports: Boolean
    ) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var idNo by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(UserRole.TRAINER) }
    var department by remember { mutableStateOf("ICT & Networking") }
    var phone by remember { mutableStateOf("") }
    var canAttend by remember { mutableStateOf(true) }
    var canReports by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pre-Register User (Google Email)") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Assigned Role", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    UserRole.entries.forEach { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = {
                                role = r
                                canReports = r == UserRole.ADMIN || r == UserRole.TRAINER
                            },
                            label = { Text(r.badgeLabel) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Google Email Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = idNo, onValueChange = { idNo = it }, label = { Text("Staff / Trainee ID") }, placeholder = { Text("DLT-TRN-001") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = department, onValueChange = { department = it }, label = { Text("Department") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Can Submit Daily Attendance", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = canAttend, onCheckedChange = { canAttend = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Can View Reports", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = canReports || role == UserRole.ADMIN, onCheckedChange = { canReports = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(fullName, email, idNo, role, department, phone, canAttend, canReports) }) {
                Text("Register")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditUserDialog(
    existingUser: UserProfile,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        idNo: String,
        role: UserRole,
        department: String,
        phone: String,
        active: Boolean,
        canSubmitAttendance: Boolean,
        canViewReports: Boolean
    ) -> Unit
) {
    var fullName by remember { mutableStateOf(existingUser.fullName) }
    var idNo by remember { mutableStateOf(existingUser.staffOrStudentId) }
    var role by remember { mutableStateOf(existingUser.roleEnum()) }
    var department by remember { mutableStateOf(existingUser.department) }
    var phone by remember { mutableStateOf(existingUser.phone) }
    var active by remember { mutableStateOf(existingUser.active) }
    var canAttend by remember { mutableStateOf(existingUser.canSubmitAttendance) }
    var canReports by remember { mutableStateOf(existingUser.canViewReports) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit User & Permissions") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(existingUser.email, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    UserRole.entries.forEach { r ->
                        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.badgeLabel) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = idNo, onValueChange = { idNo = it }, label = { Text("Staff / Trainee ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = department, onValueChange = { department = it }, label = { Text("Department") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Account Active", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Can Submit Daily Attendance", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = canAttend, onCheckedChange = { canAttend = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Can View Reports", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = canReports || role == UserRole.ADMIN, onCheckedChange = { canReports = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(fullName, idNo, role, department, phone, active, canAttend, canReports) }) {
                Text("Save Changes")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdminClassesScreen(
    classes: List<CollegeClass>,
    trainers: List<UserProfile>,
    trainees: List<UserProfile>,
    enrollments: List<ClassEnrollment>,
    onSaveClass: (
        existingClass: CollegeClass?,
        classCode: String,
        className: String,
        department: String,
        academicTerm: String,
        scheduleText: String,
        trainer: UserProfile?,
        onComplete: () -> Unit
    ) -> Unit,
    onDeleteClass: (CollegeClass) -> Unit,
    onEnrollTrainee: (CollegeClass, UserProfile) -> Unit,
    onUnenrollTrainee: (ClassEnrollment) -> Unit,
    modifier: Modifier = Modifier
) {
    var showClassDialog by remember { mutableStateOf(false) }
    var editingClass by remember { mutableStateOf<CollegeClass?>(null) }
    var managingEnrollmentClass by remember { mutableStateOf<CollegeClass?>(null) }
    var deleteCandidate by remember { mutableStateOf<CollegeClass?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Text("Classes & Enrollments", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Create TVET trade classes, assign trainers, and enroll trainees.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (classes.isEmpty()) {
                item {
                    Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                        EmptyStateCard("No Classes Created Yet", "Tap + to create a TVET class, assign a Trainer, and enroll Trainees.")
                    }
                }
            } else {
                items(classes, key = { it.id }) { collegeClass ->
                    val classEnrollments = remember(enrollments, collegeClass.id) {
                        enrollments.filter { it.classId == collegeClass.id }
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.medium,
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("${collegeClass.classCode} • ${collegeClass.academicTerm}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Row {
                                    IconButton(onClick = { editingClass = collegeClass; showClassDialog = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit class")
                                    }
                                    IconButton(onClick = { deleteCandidate = collegeClass }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete class", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            Text(collegeClass.className, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${collegeClass.department} • ${collegeClass.scheduleText}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Text("Assigned Trainer: ${collegeClass.trainerName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { managingEnrollmentClass = collegeClass },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.GroupAdd, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Manage Trainee Enrollments (${classEnrollments.size})")
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { editingClass = null; showClassDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_class_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create New Class")
        }
    }

    if (showClassDialog) {
        ClassFormDialog(
            existingClass = editingClass,
            trainers = trainers,
            onDismiss = { showClassDialog = false },
            onSave = { code, name, dept, term, schedule, trainer ->
                onSaveClass(editingClass, code, name, dept, term, schedule, trainer) { showClassDialog = false }
            }
        )
    }

    managingEnrollmentClass?.let { targetClass ->
        val classEnrollments = enrollments.filter { it.classId == targetClass.id }
        val enrollmentByTraineeId = classEnrollments.associateBy { it.traineeId }
        AlertDialog(
            onDismissRequest = { managingEnrollmentClass = null },
            title = { Text("Enroll Trainees • ${targetClass.classCode}") },
            text = {
                if (trainees.isEmpty()) {
                    Text("No active Trainee profiles found yet. Trainees appear here after signing in with Google.")
                } else {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        trainees.forEach { trainee ->
                            val existingEnrollment = enrollmentByTraineeId[trainee.userId]
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = existingEnrollment != null,
                                    onCheckedChange = { checked ->
                                        if (checked) onEnrollTrainee(targetClass, trainee)
                                        else if (existingEnrollment != null) onUnenrollTrainee(existingEnrollment)
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(trainee.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${trainee.staffOrStudentId} • ${trainee.department}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { managingEnrollmentClass = null }) { Text("Done") } }
        )
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Class") },
            text = { Text("Delete ${target.classCode} (${target.className})?") },
            confirmButton = {
                Button(onClick = { onDeleteClass(target); deleteCandidate = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClassFormDialog(
    existingClass: CollegeClass?,
    trainers: List<UserProfile>,
    onDismiss: () -> Unit,
    onSave: (
        classCode: String,
        className: String,
        department: String,
        academicTerm: String,
        scheduleText: String,
        trainer: UserProfile?
    ) -> Unit
) {
    var classCode by remember { mutableStateOf(existingClass?.classCode ?: "") }
    var className by remember { mutableStateOf(existingClass?.className ?: "") }
    var department by remember { mutableStateOf(existingClass?.department ?: "ICT & Networking") }
    var academicTerm by remember { mutableStateOf(existingClass?.academicTerm ?: "2026/27 Term I") }
    var scheduleText by remember { mutableStateOf(existingClass?.scheduleText ?: "Mon–Fri • Morning & Afternoon") }
    var selectedTrainerId by remember { mutableStateOf(existingClass?.trainerId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingClass == null) "Create Class" else "Edit Class") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = classCode, onValueChange = { classCode = it }, label = { Text("Class Code (e.g. ICT-L3-A)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("Class Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = department, onValueChange = { department = it }, label = { Text("Department / Trade") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = academicTerm, onValueChange = { academicTerm = it }, label = { Text("Academic Term") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = scheduleText, onValueChange = { scheduleText = it }, label = { Text("Schedule") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Text("Assign Trainer (Staff)", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                if (trainers.isEmpty()) {
                    Text("No active Trainers have signed in yet. You can assign a Trainer later.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(selected = selectedTrainerId == null, onClick = { selectedTrainerId = null }, label = { Text("Unassigned") })
                        trainers.forEach { trainer ->
                            FilterChip(selected = selectedTrainerId == trainer.userId, onClick = { selectedTrainerId = trainer.userId }, label = { Text(trainer.fullName) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val trainer = trainers.firstOrNull { it.userId == selectedTrainerId }
                onSave(classCode, className, department, academicTerm, scheduleText, trainer)
            }) { Text(if (existingClass == null) "Create" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

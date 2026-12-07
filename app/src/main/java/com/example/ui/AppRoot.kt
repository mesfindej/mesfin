package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.ApprovalStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.FirestoreAttendanceRepository
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOutWithCredentialClear
import com.example.ui.components.FeedbackBannerHost
import com.example.ui.components.RoleBadge
import com.example.ui.screens.AccountProfileScreen
import com.example.ui.screens.AdminClassesScreen
import com.example.ui.screens.AdminUsersScreen
import com.example.ui.screens.AttendanceAndHistoryScreen
import com.example.ui.screens.CampusOnboardingScreen
import com.example.ui.screens.GoogleSignInScreen
import com.example.ui.screens.NotificationsAndAuditScreen
import com.example.ui.screens.ReportsAndMonitorScreen
import com.example.ui.screens.TraineeEnrolledClassesScreen
import com.example.ui.screens.TrainerApprovalsScreen
import com.example.ui.screens.TrainerAssignedClassesScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

private enum class AppTab(val label: String, val icon: ImageVector) {
    ATTENDANCE("Attend", Icons.Rounded.EventAvailable),
    APPROVALS("Approvals", Icons.Rounded.FactCheck),
    USERS("Users", Icons.Rounded.ManageAccounts),
    CLASSES("Classes", Icons.Rounded.Class),
    REPORTS("Reports", Icons.Rounded.Assessment),
    ALERTS("Alerts", Icons.Rounded.NotificationsActive),
    PROFILE("Account", Icons.Rounded.AccountCircle)
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var checkingAutoSignIn by remember { mutableStateOf(currentUser == null) }
    var authFeedback by remember { mutableStateOf<FeedbackBanner?>(null) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { checkingAutoSignIn = false },
                onUnauthenticated = { checkingAutoSignIn = false },
                scope = scope
            )
        } else {
            checkingAutoSignIn = false
        }
    }

    LaunchedEffect(authFeedback) {
        if (authFeedback != null) {
            delay(4200L)
            authFeedback = null
        }
    }

    val firebaseUser = currentUser
    if (firebaseUser == null) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (checkingAutoSignIn) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    GoogleSignInScreen(
                        onAuthSuccess = { authFeedback = null },
                        onAuthError = { msg -> authFeedback = FeedbackBanner(msg, isError = true) }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                FeedbackBannerHost(
                    feedback = authFeedback,
                    onDismiss = { authFeedback = null }
                )
            }
        }
    } else {
        key(firebaseUser.uid) {
            val appContext = context.applicationContext
            val mainViewModel: MainViewModel = viewModel(
                key = firebaseUser.uid,
                factory = viewModelFactory {
                    initializer {
                        val db = FirebaseFirestore.getInstance(
                            appContext.getString(R.string.firestore_database_id)
                        )
                        MainViewModel(
                            repository = FirestoreAttendanceRepository(db),
                            currentUserId = firebaseUser.uid,
                            currentUserEmail = firebaseUser.email.orEmpty(),
                            isEmailVerified = firebaseUser.isEmailVerified
                        )
                    }
                }
            )
            SignedInHost(
                viewModel = mainViewModel,
                email = firebaseUser.email.orEmpty(),
                defaultDisplayName = firebaseUser.displayName.orEmpty(),
                onSignOut = { signOutWithCredentialClear(credentialManager, scope) }
            )
        }
    }
}

@Composable
private fun SignedInHost(
    viewModel: MainViewModel,
    email: String,
    defaultDisplayName: String,
    onSignOut: () -> Unit
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()

    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(4200L)
            viewModel.clearFeedback()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val state = profileState) {
            ProfileGateState.Loading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    CircularProgressIndicator()
                }
            }

            is ProfileGateState.NeedsOnboarding -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    CampusOnboardingScreen(
                        email = email,
                        defaultDisplayName = defaultDisplayName,
                        invite = state.invite,
                        isBootstrapAdmin = state.isBootstrapAdmin,
                        isBusy = isBusy,
                        onCompleteOnboarding = viewModel::completeOnboarding,
                        onSignOut = onSignOut
                    )
                }
            }

            is ProfileGateState.Suspended -> {
                GateStatusCardScreen(
                    icon = Icons.Rounded.Block,
                    title = "Account Suspended",
                    message = "The account for ${state.profile.fullName} ($email) has been suspended by a College Administrator. Please contact Daro Lebu TVET administration for assistance.",
                    onSignOut = onSignOut
                )
            }

            is ProfileGateState.Error -> {
                GateStatusCardScreen(
                    icon = Icons.Rounded.ErrorOutline,
                    title = "Unable to Load Profile",
                    message = state.message,
                    onSignOut = onSignOut
                )
            }

            is ProfileGateState.Ready -> {
                AuthenticatedPortal(
                    currentUser = state.profile,
                    viewModel = viewModel,
                    isBusy = isBusy,
                    onSignOut = onSignOut
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            FeedbackBannerHost(
                feedback = feedback,
                onDismiss = viewModel::clearFeedback
            )
        }
    }
}

@Composable
private fun GateStatusCardScreen(
    icon: ImageVector,
    title: String,
    message: String,
    onSignOut: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("gate_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Text(" Sign Out", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedPortal(
    currentUser: UserProfile,
    viewModel: MainViewModel,
    isBusy: Boolean,
    onSignOut: () -> Unit
) {
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val preRegistrations by viewModel.preRegistrations.collectAsStateWithLifecycle()
    val trainers by viewModel.trainers.collectAsStateWithLifecycle()
    val trainees by viewModel.trainees.collectAsStateWithLifecycle()
    val adminClasses by viewModel.adminClasses.collectAsStateWithLifecycle()
    val enrollments by viewModel.enrollments.collectAsStateWithLifecycle()
    val personalAttendance by viewModel.personalAttendance.collectAsStateWithLifecycle()
    val trainerClassAttendance by viewModel.trainerClassAttendance.collectAsStateWithLifecycle()
    val allAttendance by viewModel.allAttendance.collectAsStateWithLifecycle()
    val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    val role = currentUser.roleEnum()
    val tabs = remember(role) {
        when (role) {
            UserRole.ADMIN -> listOf(
                AppTab.ATTENDANCE,
                AppTab.USERS,
                AppTab.CLASSES,
                AppTab.REPORTS,
                AppTab.ALERTS
            )
            UserRole.TRAINER -> listOf(
                AppTab.ATTENDANCE,
                AppTab.APPROVALS,
                AppTab.CLASSES,
                AppTab.REPORTS,
                AppTab.ALERTS
            )
            UserRole.TRAINEE -> listOf(
                AppTab.ATTENDANCE,
                AppTab.CLASSES,
                AppTab.ALERTS,
                AppTab.PROFILE
            )
            UserRole.OTHER_USER -> listOf(
                AppTab.ATTENDANCE,
                AppTab.REPORTS,
                AppTab.PROFILE
            )
        }
    }

    var currentTab by rememberSaveable(currentUser.userId) { mutableStateOf(AppTab.ATTENDANCE) }

    if (currentTab != AppTab.ATTENDANCE) {
        BackHandler { currentTab = AppTab.ATTENDANCE }
    }

    val pendingCount = remember(role, trainerClassAttendance, allAttendance) {
        when (role) {
            UserRole.TRAINER -> trainerClassAttendance.count { it.approvalStatusEnum() == ApprovalStatus.PENDING }
            UserRole.ADMIN -> allAttendance.count { it.approvalStatusEnum() == ApprovalStatus.PENDING }
            else -> 0
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Daro Lebu TVET",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = role.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        RoleBadge(role = role)
                        IconButton(
                            onClick = { currentTab = AppTab.PROFILE },
                            modifier = Modifier.testTag("profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = "Account Profile & Sign Out",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        tabs.forEach { tab ->
                            val showBadge = tab == AppTab.APPROVALS && pendingCount > 0
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (showBadge) {
                                        BadgedBox(badge = { Badge { Text(pendingCount.toString()) } }) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        tabs.forEach { tab ->
                            val showBadge = tab == AppTab.APPROVALS && pendingCount > 0
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (showBadge) {
                                        BadgedBox(badge = { Badge { Text(pendingCount.toString()) } }) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        AppTab.ATTENDANCE -> {
                            AttendanceAndHistoryScreen(
                                currentUser = currentUser,
                                todayIso = viewModel.todayIso(),
                                enrolledClasses = enrollments,
                                personalRecords = personalAttendance,
                                isBusy = isBusy,
                                adminTotalUsers = allUsers.size,
                                adminTotalClasses = adminClasses.size,
                                pendingApprovalCount = pendingCount,
                                onSubmitAttendance = viewModel::submitAttendance
                            )
                        }

                        AppTab.APPROVALS -> {
                            TrainerApprovalsScreen(
                                records = trainerClassAttendance,
                                onReviewAttendance = viewModel::reviewAttendance
                            )
                        }

                        AppTab.USERS -> {
                            if (role == UserRole.ADMIN) {
                                AdminUsersScreen(
                                    currentAdmin = currentUser,
                                    users = allUsers,
                                    invites = preRegistrations,
                                    onCreateInvite = viewModel::adminCreateInvite,
                                    onDeleteInvite = viewModel::adminDeleteInvite,
                                    onUpdateUser = viewModel::adminUpdateUser,
                                    onDeleteUser = viewModel::adminDeleteUser
                                )
                            }
                        }

                        AppTab.CLASSES -> {
                            when (role) {
                                UserRole.ADMIN -> AdminClassesScreen(
                                    classes = adminClasses,
                                    trainers = trainers,
                                    trainees = trainees,
                                    enrollments = enrollments,
                                    onSaveClass = viewModel::saveCollegeClass,
                                    onDeleteClass = viewModel::deleteCollegeClass,
                                    onEnrollTrainee = viewModel::enrollTrainee,
                                    onUnenrollTrainee = viewModel::unenrollTrainee
                                )
                                UserRole.TRAINER -> TrainerAssignedClassesScreen(
                                    classes = adminClasses,
                                    enrollments = enrollments
                                )
                                else -> TraineeEnrolledClassesScreen(
                                    enrollments = enrollments
                                )
                            }
                        }

                        AppTab.REPORTS -> {
                            val reportRecords = when (role) {
                                UserRole.ADMIN -> allAttendance
                                UserRole.TRAINER -> trainerClassAttendance
                                else -> personalAttendance
                            }
                            val reportTitle = when (role) {
                                UserRole.ADMIN -> "College Attendance Monitor"
                                UserRole.TRAINER -> "Class Attendance Reports"
                                else -> "Personal Attendance Report"
                            }
                            val reportSubtitle = when (role) {
                                UserRole.ADMIN -> "Monitor, review, and export attendance across all roles and classes."
                                UserRole.TRAINER -> "Attendance history and status analytics for your assigned classes."
                                else -> "Summary of your morning and afternoon attendance records."
                            }
                            ReportsAndMonitorScreen(
                                title = reportTitle,
                                subtitle = reportSubtitle,
                                records = reportRecords,
                                allowAdminActions = role == UserRole.ADMIN,
                                onReviewAttendance = viewModel::reviewAttendance,
                                onBuildCsv = viewModel::buildCsvReport
                            )
                        }

                        AppTab.ALERTS -> {
                            NotificationsAndAuditScreen(
                                currentUser = currentUser,
                                notifications = notifications,
                                activityLogs = activityLogs,
                                onMarkEmailDispatched = viewModel::markEmailDispatched
                            )
                        }

                        AppTab.PROFILE -> {
                            AccountProfileScreen(
                                currentUser = currentUser,
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }
}

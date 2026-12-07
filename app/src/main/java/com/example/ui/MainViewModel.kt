package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ActivityLog
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.model.ClassEnrollment
import com.example.data.model.CollegeClass
import com.example.data.model.EmailNotification
import com.example.data.model.PreRegistration
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.FirestoreAttendanceRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface ProfileGateState {
    data object Loading : ProfileGateState
    data class NeedsOnboarding(val invite: PreRegistration?, val isBootstrapAdmin: Boolean) : ProfileGateState
    data class Suspended(val profile: UserProfile) : ProfileGateState
    data class Ready(val profile: UserProfile) : ProfileGateState
    data class Error(val message: String) : ProfileGateState
}

data class FeedbackBanner(
    val message: String,
    val isError: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: FirestoreAttendanceRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val isEmailVerified: Boolean
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedback = MutableStateFlow<FeedbackBanner?>(null)
    val feedback: StateFlow<FeedbackBanner?> = _feedback.asStateFlow()

    private fun <T> Flow<T>.toSafeStateFlow(
        tag: String,
        fallbackMessage: String,
        defaultValue: T
    ): StateFlow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(tag, fallbackMessage, rootError)
            emit(defaultValue)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = defaultValue
        )

    val profileState: StateFlow<ProfileGateState> = combine(
        repository.observeUserProfile(currentUserId),
        repository.observeMyPreRegistration(currentUserEmail)
    ) { profile, invite ->
        val isBootstrap = currentUserEmail.equals(FirestoreAttendanceRepository.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && isEmailVerified
        when {
            profile == null -> ProfileGateState.NeedsOnboarding(invite, isBootstrap)
            !profile.active -> ProfileGateState.Suspended(profile)
            else -> ProfileGateState.Ready(profile)
        }
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error loading user profile", rootError)
        emit(ProfileGateState.Error(rootError.message ?: "Failed to load user profile"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ProfileGateState.Loading
    )

    private val readyProfileFlow: Flow<UserProfile?> = profileState.map {
        (it as? ProfileGateState.Ready)?.profile
    }

    val allUsers: StateFlow<List<UserProfile>> = readyProfileFlow.flatMapLatest { profile ->
        if (profile?.roleEnum() == UserRole.ADMIN) repository.observeAllUsers() else flowOf(emptyList())
    }.toSafeStateFlow(TAG, "Error observing users", emptyList())

    val preRegistrations: StateFlow<List<PreRegistration>> = readyProfileFlow.flatMapLatest { profile ->
        if (profile?.roleEnum() == UserRole.ADMIN) repository.observePreRegistrations() else flowOf(emptyList())
    }.toSafeStateFlow(TAG, "Error observing invites", emptyList())

    val trainers: StateFlow<List<UserProfile>> = allUsers.map { users ->
        users.filter { it.roleEnum() == UserRole.TRAINER && it.active }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val trainees: StateFlow<List<UserProfile>> = allUsers.map { users ->
        users.filter { it.roleEnum() == UserRole.TRAINEE && it.active }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val adminClasses: StateFlow<List<CollegeClass>> = readyProfileFlow.flatMapLatest { profile ->
        when (profile?.roleEnum()) {
            UserRole.ADMIN -> repository.observeClassesForAdmin()
            UserRole.TRAINER -> repository.observeClassesForTrainer(profile.userId)
            else -> flowOf(emptyList())
        }
    }.toSafeStateFlow(TAG, "Error observing classes", emptyList())

    val enrollments: StateFlow<List<ClassEnrollment>> = readyProfileFlow.flatMapLatest { profile ->
        when (profile?.roleEnum()) {
            UserRole.ADMIN -> repository.observeEnrollmentsForAdmin()
            UserRole.TRAINER -> repository.observeEnrollmentsForTrainer(profile.userId)
            UserRole.TRAINEE -> repository.observeEnrollmentsForTrainee(profile.userId)
            else -> flowOf(emptyList())
        }
    }.toSafeStateFlow(TAG, "Error observing enrollments", emptyList())

    val personalAttendance: StateFlow<List<AttendanceRecord>> = readyProfileFlow.flatMapLatest { profile ->
        if (profile != null) repository.observePersonalAttendance(profile.userId) else flowOf(emptyList())
    }.toSafeStateFlow(TAG, "Error observing personal attendance", emptyList())

    val trainerClassAttendance: StateFlow<List<AttendanceRecord>> = readyProfileFlow.flatMapLatest { profile ->
        if (profile?.roleEnum() == UserRole.TRAINER) {
            repository.observeTrainerClassAttendance(profile.userId)
        } else {
            flowOf(emptyList())
        }
    }.toSafeStateFlow(TAG, "Error observing trainer attendance", emptyList())

    val allAttendance: StateFlow<List<AttendanceRecord>> = readyProfileFlow.flatMapLatest { profile ->
        if (profile?.roleEnum() == UserRole.ADMIN) repository.observeAllAttendance() else flowOf(emptyList())
    }.toSafeStateFlow(TAG, "Error observing all attendance", emptyList())

    val activityLogs: StateFlow<List<ActivityLog>> = readyProfileFlow.flatMapLatest { profile ->
        if (profile?.roleEnum() == UserRole.ADMIN) repository.observeRecentLogs() else flowOf(emptyList())
    }.toSafeStateFlow(TAG, "Error observing activity logs", emptyList())

    val notifications: StateFlow<List<EmailNotification>> = readyProfileFlow.flatMapLatest { profile ->
        when (profile?.roleEnum()) {
            null -> flowOf(emptyList())
            UserRole.ADMIN -> repository.observeNotificationsForAdmin()
            UserRole.TRAINER -> repository.observeNotificationsForTrainer(profile.userId)
            else -> repository.observeNotificationsForUser(profile.userId)
        }
    }.toSafeStateFlow(TAG, "Error observing notifications", emptyList())

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun clearFeedback() {
        _feedback.value = null
    }

    fun completeOnboarding(
        fullName: String,
        staffOrStudentId: String,
        role: UserRole,
        department: String,
        phone: String,
        invite: PreRegistration?
    ) {
        launchAction("Welcome to Daro Lebu TVET Portal!") {
            repository.completeOnboardingProfile(fullName, staffOrStudentId, role, department, phone, invite)
        }
    }

    fun adminCreateInvite(
        fullName: String,
        email: String,
        staffOrStudentId: String,
        role: UserRole,
        department: String,
        phone: String,
        canSubmitAttendance: Boolean,
        canViewReports: Boolean,
        onComplete: () -> Unit
    ) {
        val actor = (profileState.value as? ProfileGateState.Ready)?.profile ?: return
        launchAction("User pre-registered. They will receive this role on Google Sign-In.", onComplete) {
            repository.adminCreatePreRegistration(
                actor, fullName, email, staffOrStudentId, role, department, phone, canSubmitAttendance, canViewReports
            )
        }
    }

    fun adminDeleteInvite(invite: PreRegistration) {
        val actor = (profileState.value as? ProfileGateState.Ready)?.profile ?: return
        launchAction("Removed pending registration for ${invite.email}.") {
            repository.adminDeletePreRegistration(actor, invite)
        }
    }

    fun adminUpdateUser(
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
    ) {
        val actor = (profileState.value as? ProfileGateState.Ready)?.profile ?: return
        launchAction("User account updated.", onComplete) {
            repository.adminUpdateUser(
                actor, existingUser, fullName, staffOrStudentId, role, department, phone, active, canSubmitAttendance, canViewReports
            )
        }
    }

    fun adminDeleteUser(target: UserProfile) {
        val actor = (profileState.value as? ProfileGateState.Ready)?.profile ?: return
        launchAction("Removed ${target.fullName}.") {
            repository.adminDeleteUser(actor, target)
        }
    }

    fun saveCollegeClass(
        existingClass: CollegeClass?,
        classCode: String,
        className: String,
        department: String,
        academicTerm: String,
        scheduleText: String,
        trainer: UserProfile?,
        onComplete: () -> Unit
    ) {
        val actor = (profileState.value as? ProfileGateState.Ready)?.profile ?: return
        launchAction(if (existingClass == null) "Class created." else "Class updated.", onComplete) {
            repository.createOrUpdateClass(
                actor, existingClass, classCode, className, department, academicTerm, scheduleText, trainer
            )
        }
    }

    fun deleteCollegeClass(collegeClass: CollegeClass) {
        val actor = (profileState.value as? ProfileGateState.Ready)?.profile ?: return
        launchAction("Removed ${collegeClass.classCode}.") {
            repository.deleteClass(actor, collegeClass)
        }
    }

    fun enrollTrainee(collegeClass: CollegeClass, trainee: UserProfile) {
        val actor = (profileState.value as? ProfileGateState.Ready)?.profile ?: return
        launchAction("${trainee.fullName} enrolled in ${collegeClass.classCode}.") {
            repository.enrollTrainee(actor, collegeClass, trainee)
        }
    }

    fun unenrollTrainee(enrollment: ClassEnrollment) {
        val actor = (profileState.value as? ProfileGateState.Ready)?.profile ?: return
        launchAction("Removed ${enrollment.traineeName} from ${enrollment.classCode}.") {
            repository.unenrollTrainee(actor, enrollment)
        }
    }

    fun submitAttendance(
        dateIso: String,
        session: AttendanceSession,
        status: AttendanceStatus,
        selectedEnrollment: ClassEnrollment?,
        notes: String
    ) {
        val user = (profileState.value as? ProfileGateState.Ready)?.profile ?: return
        launchAction("${session.displayName} attendance submitted for $dateIso.") {
            repository.submitAttendance(user, dateIso, session, status, selectedEnrollment, notes)
        }
    }

    fun reviewAttendance(
        record: AttendanceRecord,
        approve: Boolean,
        reviewNote: String
    ) {
        val reviewer = (profileState.value as? ProfileGateState.Ready)?.profile ?: return
        val word = if (approve) "approved" else "rejected"
        launchAction("Attendance $word & email notification queued for ${record.userName}.") {
            repository.reviewAttendance(reviewer, record, approve, reviewNote)
        }
    }

    fun markEmailDispatched(notification: EmailNotification) {
        val actor = (profileState.value as? ProfileGateState.Ready)?.profile ?: return
        viewModelScope.launch {
            repository.markEmailDispatched(actor, notification)
        }
    }

    fun buildCsvReport(records: List<AttendanceRecord>): String =
        repository.buildCsvReport(records)

    private fun <T> launchAction(
        successMessage: String?,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<T>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    if (successMessage != null) {
                        _feedback.value = FeedbackBanner(successMessage, isError = false)
                    }
                    onSuccess()
                },
                onFailure = { error ->
                    _feedback.value = FeedbackBanner(
                        error.message ?: "Operation could not be completed.",
                        isError = true
                    )
                }
            )
        }
    }

    private companion object {
        const val TAG = "MainVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

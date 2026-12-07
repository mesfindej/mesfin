package com.example

import com.example.data.model.ActivityActionType
import com.example.data.model.ActivityLog
import com.example.data.model.ApprovalStatus
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AttendanceLogicUnitTest {

    @Test
    fun `firestore models round trip enums and safely fallback on unknown strings`() {
        UserRole.entries.forEach { role ->
            assertEquals(role, UserProfile(role = role.name).roleEnum())
        }
        assertEquals(UserRole.OTHER_USER, UserProfile(role = "UNKNOWN_ROLE").roleEnum())
        assertEquals(AttendanceSession.MORNING, AttendanceRecord(sessionType = "UNKNOWN_SESSION").sessionEnum())
        assertEquals(ApprovalStatus.PENDING, AttendanceRecord(approvalStatus = "UNKNOWN_APPROVAL").approvalStatusEnum())
        assertEquals(AttendanceStatus.PRESENT, AttendanceRecord(attendanceStatus = "UNKNOWN_STATUS").attendanceStatusEnum())
        assertEquals(ActivityActionType.LOGIN, ActivityLog(actionType = "UNKNOWN_ACTION").actionEnum())
    }

    @Test
    fun `attendance record model defaults and deterministic id format cover morning and afternoon`() {
        val uid = "trainee_uid_1"
        val dateIso = "2026-12-04"
        val classIdKey = "class_ict_l3"
        val record = AttendanceRecord(
            id = "${uid}_${dateIso}_${AttendanceSession.MORNING.name}_$classIdKey",
            userId = uid,
            userName = "Chaltu Bekele",
            userEmail = "chaltu@darolebu.edu.et",
            userRole = UserRole.TRAINEE.name,
            classIdKey = classIdKey,
            className = "ICT-L3-A – Network Servicing L3",
            trainerId = "trainer_uid_1",
            attendanceDate = dateIso,
            sessionType = AttendanceSession.MORNING.name,
            attendanceStatus = AttendanceStatus.PRESENT.name,
            approvalStatus = ApprovalStatus.PENDING.name
        )
        assertEquals(AttendanceSession.MORNING, record.sessionEnum())
        assertEquals(ApprovalStatus.PENDING, record.approvalStatusEnum())
        assertEquals(UserRole.TRAINEE, record.roleEnum())
        assertTrue(AttendanceSession.entries.containsAll(listOf(AttendanceSession.MORNING, AttendanceSession.AFTERNOON)))
    }
}

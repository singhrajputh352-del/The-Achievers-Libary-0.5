package com.example.data.model

import com.example.data.local.MembershipEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.StudentEntity

data class MembershipWithPayments(
    val membership: MembershipEntity,
    val payments: List<PaymentEntity>,
    val paidAmount: Double,
    val dueAmount: Double,
    val daysRemaining: Long,
    val status: MembershipStatus,
    val isExpiringToday: Boolean
)

data class StudentSummary(
    val student: StudentEntity,
    val currentMembership: MembershipWithPayments?,
    val membershipHistory: List<MembershipWithPayments>,
    val allPayments: List<PaymentEntity>,
    val totalFee: Double,
    val totalPaid: Double,
    val totalDue: Double
) {
    val status: MembershipStatus
        get() = currentMembership?.status ?: MembershipStatus.NONE

    val daysRemaining: Long?
        get() = currentMembership?.daysRemaining

    val isExpiringToday: Boolean
        get() = currentMembership?.isExpiringToday == true

    val paymentCount: Int
        get() = allPayments.size
}

data class PaymentRecordDetail(
    val payment: PaymentEntity,
    val studentName: String,
    val registrationNumber: String,
    val seatNumber: String,
    val studentArchived: Boolean,
    val isDeletedStudent: Boolean,
    val membershipPeriodLabel: String
)

data class DashboardStats(
    val totalStudents: Int = 0,
    val archivedStudents: Int = 0,
    val activeMemberships: Int = 0,
    val expiredMemberships: Int = 0,
    val expiringTodayCount: Int = 0,
    val totalDueAmount: Double = 0.0,
    val todaysCollection: Double = 0.0,
    val todaysUpiCollection: Double = 0.0,
    val todaysCashCollection: Double = 0.0,
    val expiringTodayAndSoonList: List<StudentSummary> = emptyList(),
    val outstandingDueList: List<StudentSummary> = emptyList()
)

data class DailyBarPoint(
    val dayOfMonth: Int,
    val upiAmount: Double,
    val cashAmount: Double
) {
    val total: Double get() = upiAmount + cashAmount
}

data class ReportSnapshot(
    val selectedDateEpochDay: Long,
    val dailyTotal: Double,
    val dailyUpi: Double,
    val dailyCash: Double,
    val dailyPayments: List<PaymentRecordDetail>,
    val selectedYear: Int,
    val selectedMonth: Int,
    val monthlyTotal: Double,
    val monthlyUpi: Double,
    val monthlyCash: Double,
    val monthlyPaymentCount: Int,
    val monthlyDailyBars: List<DailyBarPoint>,
    val allTimeUpi: Double,
    val allTimeCash: Double,
    val allTimeTotal: Double,
    val totalOutstandingDue: Double,
    val outstandingStudents: List<StudentSummary>
)

data class BackupPreview(
    val jsonContent: String,
    val exportedDateText: String,
    val studentCount: Int,
    val membershipCount: Int,
    val paymentCount: Int
)

data class SecurityPinStatus(
    val isConfigured: Boolean = false,
    val lockedUntilMillis: Long = 0L
) {
    fun isLockedAt(nowMillis: Long): Boolean = lockedUntilMillis > nowMillis
}

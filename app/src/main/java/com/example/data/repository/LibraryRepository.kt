package com.example.data.repository

import com.example.data.local.LibraryDao
import com.example.data.local.LibraryInfoEntity
import com.example.data.local.MembershipEntity
import com.example.data.local.PaymentAuditLogEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentSecurityPinEntity
import com.example.data.local.SeatBookingEntity
import com.example.data.local.StudentEntity
import com.example.data.model.BackupPreview
import com.example.data.model.DailyBarPoint
import com.example.data.model.DashboardStats
import com.example.data.model.MembershipStatus
import com.example.data.model.MembershipWithPayments
import com.example.data.model.PaymentAuditAction
import com.example.data.model.PaymentCategory
import com.example.data.model.PaymentMode
import com.example.data.model.PaymentRecordDetail
import com.example.data.model.ReportSnapshot
import com.example.data.model.SeatBookingResult
import com.example.data.model.SeatDotColor
import com.example.data.model.SeatShiftSlot
import com.example.data.model.SeatState
import com.example.data.model.SeatUtils
import com.example.data.model.SecurityPinStatus
import com.example.data.model.ShiftTime
import com.example.data.model.StudentSummary
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import com.example.util.PinSecurityUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

sealed interface DeleteStudentResult {
    data object Deleted : DeleteStudentResult
    data class BlockedByPayments(val paymentCount: Int, val totalPaid: Double) : DeleteStudentResult
}

sealed interface PinOperationResult {
    data object Success : PinOperationResult
    data class Error(val message: String) : PinOperationResult
    data class Locked(val remainingSeconds: Int) : PinOperationResult
}

sealed interface PaymentMutationResult {
    data object Success : PaymentMutationResult
    data class AuthFailed(val message: String, val lockedRemainingSeconds: Int? = null) : PaymentMutationResult
    data class ValidationError(val message: String) : PaymentMutationResult
}

class LibraryRepository(
    private val dao: LibraryDao,
    private val todayProvider: () -> Long = { DateUtils.todayEpochDay() },
    private val nowMillisProvider: () -> Long = { System.currentTimeMillis() },
    private val pinIterations: Int = PinSecurityUtils.DEFAULT_ITERATIONS
) {

    val libraryInfo: Flow<LibraryInfoEntity> = dao.observeLibraryInfo()
        .map { it ?: LibraryInfoEntity() }

    val securityPinStatus: Flow<SecurityPinStatus> = dao.observeSecurityPin()
        .map { entity ->
            if (entity == null) {
                SecurityPinStatus(isConfigured = false, lockedUntilMillis = 0L)
            } else {
                SecurityPinStatus(isConfigured = true, lockedUntilMillis = entity.lockedUntilMillis)
            }
        }

    val auditLogs: Flow<List<PaymentAuditLogEntity>> = dao.observeAllAuditLogs()

    val studentSummaries: Flow<List<StudentSummary>> = combine(
        dao.observeAllStudents(),
        dao.observeAllMemberships(),
        dao.observeAllPayments()
    ) { students, memberships, payments ->
        val today = todayProvider()
        buildStudentSummaries(students, memberships, payments, today)
    }

    val allPaymentDetails: Flow<List<PaymentRecordDetail>> = combine(
        dao.observeAllStudents(),
        dao.observeAllMemberships(),
        dao.observeAllPayments()
    ) { students, memberships, payments ->
        buildPaymentDetails(students, memberships, payments)
    }

    val seatStates: Flow<List<SeatState>> = combine(
        dao.observeAllSeatBookings(),
        dao.observeAllStudents()
    ) { bookings, students ->
        buildSeatStates(bookings, students)
    }

    val dashboardStats: Flow<DashboardStats> = combine(
        studentSummaries,
        dao.observeAllPayments()
    ) { summaries, payments ->
        val today = todayProvider()
        val nonArchived = summaries.filter { !it.student.isArchived }
        val archivedCount = summaries.count { it.student.isArchived }

        val activeCount = nonArchived.count {
            it.status == MembershipStatus.ACTIVE || it.status == MembershipStatus.EXPIRING_SOON
        }
        val expiredCount = nonArchived.count { it.status == MembershipStatus.EXPIRED }
        val expiringTodayCount = nonArchived.count { it.isExpiringToday }
        val totalDue = nonArchived.sumOf { it.totalDue }

        val todaysPayments = payments.filter { it.paymentEpochDay == today }
        val todaysUpi = todaysPayments.filter { it.paymentMode == PaymentMode.UPI }.sumOf { it.amount }
        val todaysCash = todaysPayments.filter { it.paymentMode == PaymentMode.CASH }.sumOf { it.amount }

        val expiringSoonList = nonArchived
            .filter { it.status == MembershipStatus.EXPIRING_SOON }
            .sortedBy { it.daysRemaining ?: Long.MAX_VALUE }

        val outstandingList = nonArchived
            .filter { it.totalDue > 0.0 }
            .sortedByDescending { it.totalDue }

        DashboardStats(
            totalStudents = nonArchived.size,
            archivedStudents = archivedCount,
            activeMemberships = activeCount,
            expiredMemberships = expiredCount,
            expiringTodayCount = expiringTodayCount,
            totalDueAmount = totalDue,
            todaysCollection = todaysUpi + todaysCash,
            todaysUpiCollection = todaysUpi,
            todaysCashCollection = todaysCash,
            expiringTodayAndSoonList = expiringSoonList,
            outstandingDueList = outstandingList
        )
    }

    fun observeStudentDetail(studentId: Long): Flow<StudentSummary?> =
        studentSummaries.map { list -> list.firstOrNull { it.student.id == studentId } }

    fun observeReportSnapshot(
        selectedDateFlow: Flow<Long>,
        selectedYearMonthFlow: Flow<Pair<Int, Int>>
    ): Flow<ReportSnapshot> {
        return combine(
            studentSummaries,
            allPaymentDetails,
            selectedDateFlow,
            selectedYearMonthFlow
        ) { summaries, paymentDetails, selectedDate, yearMonth ->
            val (year, month) = yearMonth
            val (monthStart, monthEnd) = DateUtils.monthBoundsEpochDays(year, month)

            val dailyPayments = paymentDetails.filter { it.payment.paymentEpochDay == selectedDate }
            val dailyUpi = dailyPayments.filter { it.payment.paymentMode == PaymentMode.UPI }
                .sumOf { it.payment.amount }
            val dailyCash = dailyPayments.filter { it.payment.paymentMode == PaymentMode.CASH }
                .sumOf { it.payment.amount }

            val monthlyPayments = paymentDetails.filter {
                it.payment.paymentEpochDay in monthStart..monthEnd
            }
            val monthlyUpi = monthlyPayments.filter { it.payment.paymentMode == PaymentMode.UPI }
                .sumOf { it.payment.amount }
            val monthlyCash = monthlyPayments.filter { it.payment.paymentMode == PaymentMode.CASH }
                .sumOf { it.payment.amount }

            val daysCount = DateUtils.daysInMonth(year, month)
            val groupedByDay = monthlyPayments.groupBy {
                DateUtils.fromEpochDay(it.payment.paymentEpochDay).third
            }
            val bars = (1..daysCount).map { day ->
                val dayEntries = groupedByDay[day].orEmpty()
                DailyBarPoint(
                    dayOfMonth = day,
                    upiAmount = dayEntries.filter { it.payment.paymentMode == PaymentMode.UPI }
                        .sumOf { it.payment.amount },
                    cashAmount = dayEntries.filter { it.payment.paymentMode == PaymentMode.CASH }
                        .sumOf { it.payment.amount }
                )
            }

            val allTimeUpi = paymentDetails.filter { it.payment.paymentMode == PaymentMode.UPI }
                .sumOf { it.payment.amount }
            val allTimeCash = paymentDetails.filter { it.payment.paymentMode == PaymentMode.CASH }
                .sumOf { it.payment.amount }

            val outstanding = summaries
                .filter { it.totalDue > 0.0 }
                .sortedWith(compareBy<StudentSummary> { it.student.isArchived }.thenByDescending { it.totalDue })

            ReportSnapshot(
                selectedDateEpochDay = selectedDate,
                dailyTotal = dailyUpi + dailyCash,
                dailyUpi = dailyUpi,
                dailyCash = dailyCash,
                dailyPayments = dailyPayments,
                selectedYear = year,
                selectedMonth = month,
                monthlyTotal = monthlyUpi + monthlyCash,
                monthlyUpi = monthlyUpi,
                monthlyCash = monthlyCash,
                monthlyPaymentCount = monthlyPayments.size,
                monthlyDailyBars = bars,
                allTimeUpi = allTimeUpi,
                allTimeCash = allTimeCash,
                allTimeTotal = allTimeUpi + allTimeCash,
                totalOutstandingDue = outstanding.sumOf { it.totalDue },
                outstandingStudents = outstanding
            )
        }
    }

    suspend fun addStudent(
        fullName: String,
        mobileNumber: String,
        registrationNumber: String,
        seatNumber: String,
        shiftTimes: List<ShiftTime>,
        notes: String,
        assignMembership: Boolean,
        planLabel: String,
        startEpochDay: Long,
        expiryEpochDay: Long,
        totalFee: Double,
        discountAmount: Double = 0.0,
        initialPaidAmount: Double,
        paymentMode: PaymentMode,
        paymentEpochDay: Long,
        upiTransactionId: String,
        paymentNote: String
    ): Long {
        val cleanTxnId = if (paymentMode == PaymentMode.UPI) upiTransactionId.trim() else ""
        if (assignMembership && initialPaidAmount > 0.0 && cleanTxnId.isNotEmpty()) {
            val dupCount = dao.countDuplicateUpiTransaction(cleanTxnId)
            require(dupCount == 0) { "A payment with UPI Transaction ID '$cleanTxnId' already exists." }
        }

        val now = nowMillisProvider()
        val periodSnapshot = if (assignMembership) {
            "${DateUtils.formatDdMmYyyy(startEpochDay)} – ${DateUtils.formatDdMmYyyy(expiryEpochDay)}"
        } else {
            ""
        }
        val student = StudentEntity(
            fullName = fullName.trim(),
            mobileNumber = mobileNumber.trim(),
            registrationNumber = registrationNumber.trim(),
            seatNumber = seatNumber.trim(),
            shiftTimes = ShiftTime.normalize(shiftTimes),
            notes = notes.trim(),
            isArchived = false,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        val membership = if (assignMembership) {
            MembershipEntity(
                studentId = 0L,
                planLabel = planLabel.trim().ifBlank { "Monthly" },
                startEpochDay = startEpochDay,
                expiryEpochDay = expiryEpochDay,
                totalFee = totalFee,
                discountAmount = discountAmount.coerceAtLeast(0.0),
                createdAtMillis = now
            )
        } else {
            null
        }
        val initialPayment = if (assignMembership && initialPaidAmount > 0.0) {
            PaymentEntity(
                studentId = null,
                membershipId = null,
                studentName = student.fullName,
                registrationNumber = student.registrationNumber,
                amount = initialPaidAmount,
                paymentMode = paymentMode,
                paymentCategory = PaymentCategory.NEW_MEMBERSHIP,
                paymentEpochDay = paymentEpochDay,
                upiTransactionId = cleanTxnId,
                note = paymentNote.trim(),
                isDeletedStudent = false,
                deletedStudentAtMillis = null,
                seatNumberSnapshot = student.seatNumber,
                membershipPeriodSnapshot = periodSnapshot,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        } else {
            null
        }
        return dao.addStudentWithOptionalPlan(
            student = student,
            membership = membership,
            initialPayment = initialPayment,
            auditBuilder = { paymentId, _ ->
                PaymentAuditLogEntity(
                    paymentId = paymentId,
                    studentId = null,
                    studentName = student.fullName,
                    registrationNumber = student.registrationNumber,
                    originalAmount = initialPaidAmount,
                    updatedAmount = null,
                    paymentMode = paymentMode,
                    paymentCategory = PaymentCategory.NEW_MEMBERSHIP,
                    action = PaymentAuditAction.CREATED,
                    timestampMillis = now,
                    modificationDetails = buildCreatedDetails(
                        category = PaymentCategory.NEW_MEMBERSHIP,
                        mode = paymentMode,
                        paymentEpochDay = paymentEpochDay,
                        upiTxnId = cleanTxnId,
                        note = paymentNote.trim()
                    ),
                    isDeletedStudent = false
                )
            }
        )
    }

    suspend fun updateStudent(
        studentId: Long,
        fullName: String,
        mobileNumber: String,
        registrationNumber: String,
        seatNumber: String,
        shiftTimes: List<ShiftTime>,
        notes: String
    ) {
        val existing = dao.getStudentById(studentId) ?: return
        dao.updateStudent(
            existing.copy(
                fullName = fullName.trim(),
                mobileNumber = mobileNumber.trim(),
                registrationNumber = registrationNumber.trim(),
                seatNumber = seatNumber.trim(),
                shiftTimes = ShiftTime.normalize(shiftTimes),
                notes = notes.trim(),
                updatedAtMillis = nowMillisProvider()
            )
        )
    }

    suspend fun setStudentArchived(studentId: Long, archived: Boolean) {
        dao.setStudentArchived(studentId, archived, nowMillisProvider())
    }

    suspend fun deleteStudentProtected(studentId: Long): DeleteStudentResult {
        val paymentCount = dao.countPaymentsForStudent(studentId)
        if (paymentCount > 0) {
            val totalPaid = dao.sumPaymentsForStudent(studentId)
            return DeleteStudentResult.BlockedByPayments(paymentCount, totalPaid)
        }
        dao.deleteStudentById(studentId)
        return DeleteStudentResult.Deleted
    }

    /**
     * Deletes the student profile and unpaid/linked memberships while preserving all
     * historical payment records independently with full student snapshot metadata.
     */
    suspend fun deleteStudentPreservingPayments(studentId: Long) {
        val memberships = dao.getMembershipsForStudentOnce(studentId)
        val periodMap = memberships.associate { m ->
            m.id to "${DateUtils.formatDdMmYyyy(m.startEpochDay)} – ${DateUtils.formatDdMmYyyy(m.expiryEpochDay)}"
        }
        dao.deleteStudentPreservingPayments(
            studentId = studentId,
            deletedAtMillis = nowMillisProvider(),
            membershipPeriods = periodMap
        )
    }

    /**
     * Preserved entry point delegating to independent payment preservation.
     */
    suspend fun forceDeleteStudent(studentId: Long) {
        deleteStudentPreservingPayments(studentId)
    }

    suspend fun renewMembership(
        studentId: Long,
        planLabel: String,
        startEpochDay: Long,
        expiryEpochDay: Long,
        totalFee: Double,
        discountAmount: Double = 0.0,
        initialPaidAmount: Double,
        paymentMode: PaymentMode,
        paymentEpochDay: Long,
        upiTransactionId: String,
        paymentNote: String
    ): Long {
        val cleanTxnId = if (paymentMode == PaymentMode.UPI) upiTransactionId.trim() else ""
        if (initialPaidAmount > 0.0 && cleanTxnId.isNotEmpty()) {
            val dupCount = dao.countDuplicateUpiTransaction(cleanTxnId)
            require(dupCount == 0) { "A payment with UPI Transaction ID '$cleanTxnId' already exists." }
        }
        val now = nowMillisProvider()
        val periodSnapshot = "${DateUtils.formatDdMmYyyy(startEpochDay)} – ${DateUtils.formatDdMmYyyy(expiryEpochDay)}"
        val membership = MembershipEntity(
            studentId = studentId,
            planLabel = planLabel.trim().ifBlank { "Renewal" },
            startEpochDay = startEpochDay,
            expiryEpochDay = expiryEpochDay,
            totalFee = totalFee,
            discountAmount = discountAmount.coerceAtLeast(0.0),
            createdAtMillis = now
        )
        val student = dao.getStudentById(studentId)
        val snapshotName = student?.fullName ?: ""
        val snapshotReg = student?.registrationNumber ?: ""
        val initialPayment = if (initialPaidAmount > 0.0) {
            PaymentEntity(
                studentId = studentId,
                membershipId = null,
                studentName = snapshotName,
                registrationNumber = snapshotReg,
                amount = initialPaidAmount,
                paymentMode = paymentMode,
                paymentCategory = PaymentCategory.RENEWAL,
                paymentEpochDay = paymentEpochDay,
                upiTransactionId = cleanTxnId,
                note = paymentNote.trim(),
                isDeletedStudent = false,
                deletedStudentAtMillis = null,
                seatNumberSnapshot = student?.seatNumber ?: "",
                membershipPeriodSnapshot = periodSnapshot,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        } else {
            null
        }
        return dao.renewMembershipWithOptionalPayment(
            membership = membership,
            initialPayment = initialPayment,
            auditBuilder = { paymentId ->
                PaymentAuditLogEntity(
                    paymentId = paymentId,
                    studentId = studentId,
                    studentName = snapshotName,
                    registrationNumber = snapshotReg,
                    originalAmount = initialPaidAmount,
                    updatedAmount = null,
                    paymentMode = paymentMode,
                    paymentCategory = PaymentCategory.RENEWAL,
                    action = PaymentAuditAction.CREATED,
                    timestampMillis = now,
                    modificationDetails = buildCreatedDetails(
                        category = PaymentCategory.RENEWAL,
                        mode = paymentMode,
                        paymentEpochDay = paymentEpochDay,
                        upiTxnId = cleanTxnId,
                        note = paymentNote.trim()
                    ),
                    isDeletedStudent = false
                )
            }
        )
    }

    suspend fun recordPayment(
        studentId: Long,
        membershipId: Long,
        amount: Double,
        paymentMode: PaymentMode,
        paymentEpochDay: Long,
        upiTransactionId: String,
        note: String
    ): Long {
        val cleanTxnId = if (paymentMode == PaymentMode.UPI) upiTransactionId.trim() else ""
        if (cleanTxnId.isNotEmpty()) {
            val dupCount = dao.countDuplicateUpiTransaction(cleanTxnId)
            require(dupCount == 0) { "A payment with UPI Transaction ID '$cleanTxnId' already exists." }
        }
        val now = nowMillisProvider()
        val recentDup = dao.countRecentDuplicatePayment(
            studentId = studentId,
            membershipId = membershipId,
            amount = amount,
            paymentMode = paymentMode.name,
            paymentEpochDay = paymentEpochDay,
            sinceMillis = now - DUPLICATE_WINDOW_MILLIS
        )
        require(recentDup == 0) { "Duplicate payment blocked. Please wait a moment before recording the same entry again." }

        val student = dao.getStudentById(studentId)
        val membership = dao.getMembershipById(membershipId)
        val periodSnapshot = membership?.let {
            "${DateUtils.formatDdMmYyyy(it.startEpochDay)} – ${DateUtils.formatDdMmYyyy(it.expiryEpochDay)}"
        }.orEmpty()
        val snapshotName = student?.fullName ?: ""
        val snapshotReg = student?.registrationNumber ?: ""

        val payment = PaymentEntity(
            studentId = studentId,
            membershipId = membershipId,
            studentName = snapshotName,
            registrationNumber = snapshotReg,
            amount = amount,
            paymentMode = paymentMode,
            paymentCategory = PaymentCategory.DUES_CLEARANCE,
            paymentEpochDay = paymentEpochDay,
            upiTransactionId = cleanTxnId,
            note = note.trim(),
            isDeletedStudent = false,
            deletedStudentAtMillis = null,
            seatNumberSnapshot = student?.seatNumber ?: "",
            membershipPeriodSnapshot = periodSnapshot,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        return dao.insertPaymentWithAudit(payment) { paymentId ->
            PaymentAuditLogEntity(
                paymentId = paymentId,
                studentId = studentId,
                studentName = snapshotName,
                registrationNumber = snapshotReg,
                originalAmount = amount,
                updatedAmount = null,
                paymentMode = paymentMode,
                paymentCategory = PaymentCategory.DUES_CLEARANCE,
                action = PaymentAuditAction.CREATED,
                timestampMillis = now,
                modificationDetails = buildCreatedDetails(
                    category = PaymentCategory.DUES_CLEARANCE,
                    mode = paymentMode,
                    paymentEpochDay = paymentEpochDay,
                    upiTxnId = cleanTxnId,
                    note = note.trim()
                ),
                isDeletedStudent = false
            )
        }
    }

    // ---- Payment Security PIN (PBKDF2-HMAC-SHA256 + Random Salt + Lockout) ----

    suspend fun isSecurityPinConfigured(): Boolean = dao.getSecurityPinOnce() != null

    suspend fun setupInitialSecurityPin(pin: String, confirmPin: String): PinOperationResult {
        if (dao.getSecurityPinOnce() != null) {
            return PinOperationResult.Error("Security PIN is already configured. Use Change PIN after verifying the current PIN.")
        }
        if (!PinSecurityUtils.isValidPinFormat(pin)) {
            return PinOperationResult.Error("Security PIN must be exactly 6 numeric digits.")
        }
        if (pin != confirmPin) {
            return PinOperationResult.Error("PIN entries do not match. Please enter the same 6-digit PIN twice.")
        }
        val now = nowMillisProvider()
        val hashed = withContext(Dispatchers.Default) {
            PinSecurityUtils.hashPin(pin, iterations = pinIterations)
        }
        dao.upsertSecurityPin(
            PaymentSecurityPinEntity(
                id = 1,
                pinHashHex = hashed.hashHex,
                saltHex = hashed.saltHex,
                iterations = hashed.iterations,
                failedAttempts = 0,
                lockedUntilMillis = 0L,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        return PinOperationResult.Success
    }

    suspend fun verifySecurityPin(pin: String): PinOperationResult {
        val stored = dao.getSecurityPinOnce()
            ?: return PinOperationResult.Error("Security PIN is not set up yet.")
        val now = nowMillisProvider()
        if (stored.lockedUntilMillis > now) {
            val remaining = (((stored.lockedUntilMillis - now) + 999L) / 1000L).toInt().coerceAtLeast(1)
            return PinOperationResult.Locked(remaining)
        }
        val valid = withContext(Dispatchers.Default) {
            PinSecurityUtils.verifyPin(
                pin = pin,
                storedHashHex = stored.pinHashHex,
                storedSaltHex = stored.saltHex,
                iterations = stored.iterations
            )
        }
        return if (valid) {
            if (stored.failedAttempts != 0 || stored.lockedUntilMillis != 0L) {
                dao.upsertSecurityPin(
                    stored.copy(
                        failedAttempts = 0,
                        lockedUntilMillis = 0L,
                        updatedAtMillis = now
                    )
                )
            }
            PinOperationResult.Success
        } else {
            val currentAttempts = if (stored.lockedUntilMillis in 1..now) 0 else stored.failedAttempts
            val nextAttempts = currentAttempts + 1
            if (nextAttempts >= MAX_FAILED_PIN_ATTEMPTS) {
                val lockUntil = now + PIN_LOCKOUT_MILLIS
                dao.upsertSecurityPin(
                    stored.copy(
                        failedAttempts = nextAttempts,
                        lockedUntilMillis = lockUntil,
                        updatedAtMillis = now
                    )
                )
                PinOperationResult.Locked((PIN_LOCKOUT_MILLIS / 1000L).toInt())
            } else {
                val left = MAX_FAILED_PIN_ATTEMPTS - nextAttempts
                dao.upsertSecurityPin(
                    stored.copy(
                        failedAttempts = nextAttempts,
                        lockedUntilMillis = 0L,
                        updatedAtMillis = now
                    )
                )
                PinOperationResult.Error("Incorrect PIN. $left attempt(s) remaining before temporary lock.")
            }
        }
    }

    suspend fun changeSecurityPin(
        currentPin: String,
        newPin: String,
        confirmNewPin: String
    ): PinOperationResult {
        when (val verify = verifySecurityPin(currentPin)) {
            is PinOperationResult.Success -> Unit
            is PinOperationResult.Error -> return verify
            is PinOperationResult.Locked -> return verify
        }
        if (!PinSecurityUtils.isValidPinFormat(newPin)) {
            return PinOperationResult.Error("New Security PIN must be exactly 6 numeric digits.")
        }
        if (newPin != confirmNewPin) {
            return PinOperationResult.Error("New PIN entries do not match.")
        }
        if (newPin == currentPin) {
            return PinOperationResult.Error("New PIN must be different from your current PIN.")
        }
        val existing = dao.getSecurityPinOnce()
            ?: return PinOperationResult.Error("Security PIN is not configured.")
        val now = nowMillisProvider()
        val hashed = withContext(Dispatchers.Default) {
            PinSecurityUtils.hashPin(newPin, iterations = pinIterations)
        }
        dao.upsertSecurityPin(
            existing.copy(
                pinHashHex = hashed.hashHex,
                saltHex = hashed.saltHex,
                iterations = hashed.iterations,
                failedAttempts = 0,
                lockedUntilMillis = 0L,
                updatedAtMillis = now
            )
        )
        return PinOperationResult.Success
    }

    // ---- PIN-Authorized Payment Change & Delete with Immutable Audit Trail ----

    suspend fun updatePaymentAuthorized(
        securityPin: String,
        paymentId: Long,
        amount: Double,
        paymentMode: PaymentMode,
        paymentCategory: PaymentCategory,
        paymentEpochDay: Long,
        upiTransactionId: String,
        note: String
    ): PaymentMutationResult {
        when (val auth = verifySecurityPin(securityPin)) {
            is PinOperationResult.Success -> Unit
            is PinOperationResult.Error -> return PaymentMutationResult.AuthFailed(auth.message)
            is PinOperationResult.Locked -> return PaymentMutationResult.AuthFailed(
                message = "Too many failed attempts. Try again in ${auth.remainingSeconds}s.",
                lockedRemainingSeconds = auth.remainingSeconds
            )
        }

        if (amount <= 0.0 || amount.isNaN() || amount.isInfinite()) {
            return PaymentMutationResult.ValidationError("Enter a valid payment amount greater than ₹0.")
        }
        val cleanTxnId = if (paymentMode == PaymentMode.UPI) upiTransactionId.trim() else ""
        if (paymentMode == PaymentMode.UPI && cleanTxnId.isEmpty()) {
            return PaymentMutationResult.ValidationError("Enter the UPI Transaction ID for UPI payments.")
        }
        if (cleanTxnId.isNotEmpty() && dao.countDuplicateUpiTransaction(cleanTxnId, excludePaymentId = paymentId) > 0) {
            return PaymentMutationResult.ValidationError("Another payment already uses UPI Transaction ID '$cleanTxnId'.")
        }

        val existing = dao.getPaymentById(paymentId)
            ?: return PaymentMutationResult.ValidationError("Payment record not found.")

        val cleanNote = note.trim()
        val changes = mutableListOf<String>()
        if (kotlin.math.abs(existing.amount - amount) >= 0.001) {
            changes.add("Amount: ${CurrencyUtils.formatInr(existing.amount)} → ${CurrencyUtils.formatInr(amount)}")
        }
        if (existing.paymentMode != paymentMode) {
            changes.add("Mode: ${existing.paymentMode.label} → ${paymentMode.label}")
        }
        if (existing.paymentCategory != paymentCategory) {
            changes.add("Type: ${existing.paymentCategory.label} → ${paymentCategory.label}")
        }
        if (existing.paymentEpochDay != paymentEpochDay) {
            changes.add("Date: ${DateUtils.formatDdMmYyyy(existing.paymentEpochDay)} → ${DateUtils.formatDdMmYyyy(paymentEpochDay)}")
        }
        if (existing.upiTransactionId != cleanTxnId) {
            changes.add("Ref: ${existing.upiTransactionId.ifBlank { "-" }} → ${cleanTxnId.ifBlank { "-" }}")
        }
        if (existing.note != cleanNote) {
            changes.add("Note: ${existing.note.ifBlank { "-" }} → ${cleanNote.ifBlank { "-" }}")
        }
        if (changes.isEmpty()) {
            return PaymentMutationResult.ValidationError("No changes were made to this payment.")
        }

        val student = existing.studentId?.let { dao.getStudentById(it) }
        val resolvedName = student?.fullName ?: existing.studentName.ifBlank { "Unknown" }
        val resolvedReg = student?.registrationNumber ?: existing.registrationNumber.ifBlank { "-" }
        val deletedFlag = existing.isDeletedStudent || existing.studentId == null || student == null
        val now = nowMillisProvider()

        val updatedPayment = existing.copy(
            amount = amount,
            paymentMode = paymentMode,
            paymentCategory = paymentCategory,
            paymentEpochDay = paymentEpochDay,
            upiTransactionId = cleanTxnId,
            note = cleanNote,
            studentName = existing.studentName.ifBlank { resolvedName },
            registrationNumber = existing.registrationNumber.ifBlank { resolvedReg },
            updatedAtMillis = now
        )
        val auditLog = PaymentAuditLogEntity(
            paymentId = existing.id,
            studentId = existing.studentId,
            studentName = resolvedName,
            registrationNumber = resolvedReg,
            originalAmount = existing.amount,
            updatedAmount = amount,
            paymentMode = paymentMode,
            paymentCategory = paymentCategory,
            action = PaymentAuditAction.CHANGED,
            timestampMillis = now,
            modificationDetails = changes.joinToString("; "),
            isDeletedStudent = deletedFlag
        )
        dao.updatePaymentWithAudit(updatedPayment, auditLog)
        return PaymentMutationResult.Success
    }

    suspend fun deletePaymentAuthorized(
        securityPin: String,
        paymentId: Long,
        reason: String = ""
    ): PaymentMutationResult {
        when (val auth = verifySecurityPin(securityPin)) {
            is PinOperationResult.Success -> Unit
            is PinOperationResult.Error -> return PaymentMutationResult.AuthFailed(auth.message)
            is PinOperationResult.Locked -> return PaymentMutationResult.AuthFailed(
                message = "Too many failed attempts. Try again in ${auth.remainingSeconds}s.",
                lockedRemainingSeconds = auth.remainingSeconds
            )
        }

        val existing = dao.getPaymentById(paymentId)
            ?: return PaymentMutationResult.ValidationError("Payment record not found.")

        val student = existing.studentId?.let { dao.getStudentById(it) }
        val resolvedName = student?.fullName ?: existing.studentName.ifBlank { "Unknown" }
        val resolvedReg = student?.registrationNumber ?: existing.registrationNumber.ifBlank { "-" }
        val deletedFlag = existing.isDeletedStudent || existing.studentId == null || student == null
        val now = nowMillisProvider()

        val detailParts = buildList {
            add("Deleted ${existing.paymentCategory.label} payment of ${CurrencyUtils.formatInr(existing.amount)}")
            add("Mode: ${existing.paymentMode.label}")
            add("Date: ${DateUtils.formatDdMmYyyy(existing.paymentEpochDay)}")
            if (existing.upiTransactionId.isNotBlank()) add("Ref: ${existing.upiTransactionId}")
            if (existing.note.isNotBlank()) add("Note: ${existing.note}")
            if (deletedFlag) add("Student Status: Deleted Student")
            if (reason.isNotBlank()) add("Reason: ${reason.trim()}")
        }

        val auditLog = PaymentAuditLogEntity(
            paymentId = existing.id,
            studentId = existing.studentId,
            studentName = resolvedName,
            registrationNumber = resolvedReg,
            originalAmount = existing.amount,
            updatedAmount = null,
            paymentMode = existing.paymentMode,
            paymentCategory = existing.paymentCategory,
            action = PaymentAuditAction.DELETED,
            timestampMillis = now,
            modificationDetails = detailParts.joinToString(" • "),
            isDeletedStudent = deletedFlag
        )
        dao.deletePaymentWithAudit(paymentId = existing.id, auditLog = auditLog)
        return PaymentMutationResult.Success
    }

    // ---- Seat Management (103 fixed seats × 5 independent shifts) ----

    suspend fun assignSeatShift(
        seatNumber: Int,
        shift: ShiftTime,
        studentId: Long
    ): SeatBookingResult {
        return try {
            val error = dao.bookSeatShiftTx(
                seatNumber = seatNumber,
                shiftTime = shift,
                studentId = studentId,
                createdAtMillis = nowMillisProvider()
            )
            if (error == null) {
                SeatBookingResult.Success
            } else {
                SeatBookingResult.Error(error)
            }
        } catch (e: Exception) {
            SeatBookingResult.Error(
                e.localizedMessage ?: "Could not assign seat due to a conflicting booking."
            )
        }
    }

    suspend fun releaseSeatShift(
        seatNumber: Int,
        shift: ShiftTime
    ): SeatBookingResult {
        if (seatNumber !in SeatUtils.MIN_SEAT_NUMBER..SeatUtils.TOTAL_SEATS) {
            return SeatBookingResult.Error("Invalid seat number.")
        }
        dao.deleteSeatBooking(seatNumber, shift)
        return SeatBookingResult.Success
    }

    suspend fun saveLibraryInfo(info: LibraryInfoEntity) {
        dao.upsertLibraryInfo(info.copy(id = 1))
    }

    suspend fun createBackupJson(): String {
        val info = dao.getLibraryInfoOnce() ?: LibraryInfoEntity()
        val students = dao.getAllStudentsOnce()
        val memberships = dao.getAllMembershipsOnce()
        val payments = dao.getAllPaymentsOnce()
        val auditLogsList = dao.getAllAuditLogsOnce()
        val seatBookingsList = dao.getAllSeatBookingsOnce()

        val root = JSONObject().apply {
            put("app", "The Archivers Library")
            put("schemaVersion", 2)
            put("exportedAtEpochDay", todayProvider())
            put("exportedDate", DateUtils.formatDdMmYyyy(todayProvider()))
            put("libraryInfo", JSONObject().apply {
                put("libraryName", info.libraryName)
                put("ownerName", info.ownerName)
                put("phone", info.phone)
                put("address", info.address)
                put("totalSeats", info.totalSeats)
                put("defaultMonthlyFee", info.defaultMonthlyFee)
                put("upiId", info.upiId)
                put("morningShiftPrice", info.morningShiftPrice)
                put("noonShiftPrice", info.noonShiftPrice)
                put("afternoonShiftPrice", info.afternoonShiftPrice)
                put("eveningShiftPrice", info.eveningShiftPrice)
                put("fullDayShiftPrice", info.fullDayShiftPrice)
            })
            put("students", JSONArray().apply {
                students.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("fullName", s.fullName)
                        put("mobileNumber", s.mobileNumber)
                        put("registrationNumber", s.registrationNumber)
                        put("seatNumber", s.seatNumber)
                        put("shiftTime", ShiftTime.normalize(s.shiftTimes).joinToString(",") { it.name })
                        put("notes", s.notes)
                        put("isArchived", s.isArchived)
                        put("createdAtMillis", s.createdAtMillis)
                        put("updatedAtMillis", s.updatedAtMillis)
                    })
                }
            })
            put("memberships", JSONArray().apply {
                memberships.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("studentId", m.studentId)
                        put("planLabel", m.planLabel)
                        put("startEpochDay", m.startEpochDay)
                        put("expiryEpochDay", m.expiryEpochDay)
                        put("totalFee", m.totalFee)
                        put("discountAmount", m.discountAmount)
                        put("createdAtMillis", m.createdAtMillis)
                    })
                }
            })
            put("payments", JSONArray().apply {
                payments.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("studentId", p.studentId ?: JSONObject.NULL)
                        put("membershipId", p.membershipId ?: JSONObject.NULL)
                        put("studentName", p.studentName)
                        put("registrationNumber", p.registrationNumber)
                        put("amount", p.amount)
                        put("paymentMode", p.paymentMode.name)
                        put("paymentCategory", p.paymentCategory.name)
                        put("paymentEpochDay", p.paymentEpochDay)
                        put("upiTransactionId", p.upiTransactionId)
                        put("note", p.note)
                        put("isDeletedStudent", p.isDeletedStudent)
                        put("deletedStudentAtMillis", p.deletedStudentAtMillis ?: JSONObject.NULL)
                        put("seatNumberSnapshot", p.seatNumberSnapshot)
                        put("membershipPeriodSnapshot", p.membershipPeriodSnapshot)
                        put("createdAtMillis", p.createdAtMillis)
                        put("updatedAtMillis", p.updatedAtMillis)
                    })
                }
            })
            put("auditLogs", JSONArray().apply {
                auditLogsList.forEach { log ->
                    put(JSONObject().apply {
                        put("id", log.id)
                        put("paymentId", log.paymentId ?: JSONObject.NULL)
                        put("studentId", log.studentId ?: JSONObject.NULL)
                        put("studentName", log.studentName)
                        put("registrationNumber", log.registrationNumber)
                        put("originalAmount", log.originalAmount)
                        put("updatedAmount", log.updatedAmount ?: JSONObject.NULL)
                        put("paymentMode", log.paymentMode.name)
                        put("paymentCategory", log.paymentCategory.name)
                        put("action", log.action.name)
                        put("timestampMillis", log.timestampMillis)
                        put("modificationDetails", log.modificationDetails)
                        put("isDeletedStudent", log.isDeletedStudent)
                    })
                }
            })
            put("seatBookings", JSONArray().apply {
                seatBookingsList.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("seatNumber", b.seatNumber)
                        put("shiftTime", b.shiftTime.name)
                        put("studentId", b.studentId)
                        put("createdAtMillis", b.createdAtMillis)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun parseBackupPreview(jsonContent: String): BackupPreview {
        val root = JSONObject(jsonContent)
        require(root.optString("app") == "The Archivers Library") {
            "This file is not a valid The Archivers Library backup."
        }
        val students = root.getJSONArray("students")
        val memberships = root.getJSONArray("memberships")
        val payments = root.getJSONArray("payments")
        val exportedDate = root.optString("exportedDate", "Unknown")
        return BackupPreview(
            jsonContent = jsonContent,
            exportedDateText = exportedDate,
            studentCount = students.length(),
            membershipCount = memberships.length(),
            paymentCount = payments.length()
        )
    }

    suspend fun restoreFromBackupJson(jsonContent: String) {
        val root = JSONObject(jsonContent)
        require(root.optString("app") == "The Archivers Library") {
            "Invalid backup format."
        }
        val infoObj = root.optJSONObject("libraryInfo")
        val info = if (infoObj != null) {
            LibraryInfoEntity(
                id = 1,
                libraryName = infoObj.optString("libraryName", "The Archivers Library"),
                ownerName = infoObj.optString("ownerName", ""),
                phone = infoObj.optString("phone", ""),
                address = infoObj.optString("address", ""),
                totalSeats = infoObj.optInt("totalSeats", 50),
                defaultMonthlyFee = infoObj.optDouble("defaultMonthlyFee", 0.0).coerceAtLeast(0.0),
                upiId = infoObj.optString("upiId", ""),
                morningShiftPrice = infoObj.optDouble("morningShiftPrice", 0.0).coerceAtLeast(0.0),
                noonShiftPrice = infoObj.optDouble("noonShiftPrice", 0.0).coerceAtLeast(0.0),
                afternoonShiftPrice = infoObj.optDouble("afternoonShiftPrice", 0.0).coerceAtLeast(0.0),
                eveningShiftPrice = infoObj.optDouble("eveningShiftPrice", 0.0).coerceAtLeast(0.0),
                fullDayShiftPrice = infoObj.optDouble("fullDayShiftPrice", 0.0).coerceAtLeast(0.0)
            )
        } else {
            LibraryInfoEntity()
        }

        val studentsArr = root.getJSONArray("students")
        val students = (0 until studentsArr.length()).map { idx ->
            val o = studentsArr.getJSONObject(idx)
            val rawShifts = o.optString("shiftTime", ShiftTime.FULL_DAY.name)
            val parsedShifts = rawShifts.split(",")
                .mapNotNull { token ->
                    val trimmed = token.trim()
                    if (trimmed.isEmpty()) null else runCatching { ShiftTime.valueOf(trimmed) }.getOrNull()
                }
                .ifEmpty { listOf(ShiftTime.FULL_DAY) }
            StudentEntity(
                id = o.getLong("id"),
                fullName = o.getString("fullName"),
                mobileNumber = o.getString("mobileNumber"),
                registrationNumber = o.getString("registrationNumber"),
                seatNumber = o.getString("seatNumber"),
                shiftTimes = ShiftTime.normalize(parsedShifts),
                notes = o.optString("notes", ""),
                isArchived = o.optBoolean("isArchived", false),
                createdAtMillis = o.optLong("createdAtMillis", nowMillisProvider()),
                updatedAtMillis = o.optLong("updatedAtMillis", nowMillisProvider())
            )
        }

        val membershipsArr = root.getJSONArray("memberships")
        val memberships = (0 until membershipsArr.length()).map { idx ->
            val o = membershipsArr.getJSONObject(idx)
            MembershipEntity(
                id = o.getLong("id"),
                studentId = o.getLong("studentId"),
                planLabel = o.optString("planLabel", "Monthly"),
                startEpochDay = o.getLong("startEpochDay"),
                expiryEpochDay = o.getLong("expiryEpochDay"),
                totalFee = o.getDouble("totalFee"),
                discountAmount = o.optDouble("discountAmount", 0.0).coerceAtLeast(0.0),
                createdAtMillis = o.optLong("createdAtMillis", nowMillisProvider())
            )
        }

        val studentById = students.associateBy { it.id }
        val membershipById = memberships.associateBy { it.id }
        val paymentsArr = root.getJSONArray("payments")
        val payments = (0 until paymentsArr.length()).map { idx ->
            val o = paymentsArr.getJSONObject(idx)
            val studentId = if (o.isNull("studentId")) null else o.optLong("studentId").takeIf { studentById.containsKey(it) }
            val membershipId = if (o.isNull("membershipId")) null else o.optLong("membershipId").takeIf { membershipById.containsKey(it) }
            val studentMatch = studentId?.let { studentById[it] }
            val mode = runCatching {
                PaymentMode.valueOf(o.getString("paymentMode"))
            }.getOrDefault(PaymentMode.CASH)
            val category = runCatching {
                PaymentCategory.valueOf(o.optString("paymentCategory", PaymentCategory.DUES_CLEARANCE.name))
            }.getOrDefault(PaymentCategory.DUES_CLEARANCE)
            val created = o.optLong("createdAtMillis", nowMillisProvider())
            PaymentEntity(
                id = o.getLong("id"),
                studentId = studentId,
                membershipId = membershipId,
                studentName = o.optString("studentName", studentMatch?.fullName ?: ""),
                registrationNumber = o.optString("registrationNumber", studentMatch?.registrationNumber ?: ""),
                amount = o.getDouble("amount"),
                paymentMode = mode,
                paymentCategory = category,
                paymentEpochDay = o.getLong("paymentEpochDay"),
                upiTransactionId = o.optString("upiTransactionId", ""),
                note = o.optString("note", ""),
                isDeletedStudent = o.optBoolean("isDeletedStudent", studentMatch == null),
                deletedStudentAtMillis = if (o.isNull("deletedStudentAtMillis")) null else o.optLong("deletedStudentAtMillis"),
                seatNumberSnapshot = o.optString("seatNumberSnapshot", studentMatch?.seatNumber ?: ""),
                membershipPeriodSnapshot = o.optString("membershipPeriodSnapshot", ""),
                createdAtMillis = created,
                updatedAtMillis = o.optLong("updatedAtMillis", created)
            )
        }

        val auditArr = root.optJSONArray("auditLogs")
        val restoredAuditLogs = if (auditArr != null) {
            (0 until auditArr.length()).map { idx ->
                val o = auditArr.getJSONObject(idx)
                PaymentAuditLogEntity(
                    id = o.optLong("id", 0L),
                    paymentId = if (o.isNull("paymentId")) null else o.optLong("paymentId"),
                    studentId = if (o.isNull("studentId")) null else o.optLong("studentId"),
                    studentName = o.optString("studentName", ""),
                    registrationNumber = o.optString("registrationNumber", ""),
                    originalAmount = o.optDouble("originalAmount", 0.0),
                    updatedAmount = if (o.isNull("updatedAmount")) null else o.optDouble("updatedAmount"),
                    paymentMode = runCatching { PaymentMode.valueOf(o.getString("paymentMode")) }.getOrDefault(PaymentMode.CASH),
                    paymentCategory = runCatching { PaymentCategory.valueOf(o.getString("paymentCategory")) }.getOrDefault(PaymentCategory.DUES_CLEARANCE),
                    action = runCatching { PaymentAuditAction.valueOf(o.getString("action")) }.getOrDefault(PaymentAuditAction.CREATED),
                    timestampMillis = o.optLong("timestampMillis", nowMillisProvider()),
                    modificationDetails = o.optString("modificationDetails", ""),
                    isDeletedStudent = o.optBoolean("isDeletedStudent", false)
                )
            }
        } else {
            emptyList()
        }

        val seatBookingsArr = root.optJSONArray("seatBookings")
        val restoredSeatBookings = if (seatBookingsArr != null) {
            (0 until seatBookingsArr.length()).mapNotNull { idx ->
                val o = seatBookingsArr.getJSONObject(idx)
                val seatNum = o.optInt("seatNumber", -1)
                val studentId = o.optLong("studentId", -1L)
                val shift = runCatching { ShiftTime.valueOf(o.getString("shiftTime")) }.getOrNull()
                if (seatNum in SeatUtils.MIN_SEAT_NUMBER..SeatUtils.TOTAL_SEATS &&
                    shift != null &&
                    studentById.containsKey(studentId)
                ) {
                    SeatBookingEntity(
                        id = o.optLong("id", 0L),
                        seatNumber = seatNum,
                        shiftTime = shift,
                        studentId = studentId,
                        createdAtMillis = o.optLong("createdAtMillis", nowMillisProvider())
                    )
                } else {
                    null
                }
            }
        } else {
            emptyList()
        }

        dao.replaceAllFromBackup(
            libraryInfo = info,
            students = students,
            memberships = memberships,
            payments = payments,
            auditLogs = restoredAuditLogs,
            seatBookings = restoredSeatBookings
        )
    }

    suspend fun exportStudentsCsv(): String {
        val students = dao.getAllStudentsOnce()
        val memberships = dao.getAllMembershipsOnce()
        val payments = dao.getAllPaymentsOnce()
        val summaries = buildStudentSummaries(students, memberships, payments, todayProvider())

        val sb = StringBuilder()
        sb.appendLine(
            "Registration No,Seat No,Shift Time,Full Name,Mobile Number,Archive State,Membership Status,Plan,Start Date,Expiry Date,Days Remaining,Total Fee (INR),Discount (INR),Final Payable (INR),Paid Amount (INR),Due Amount (INR)"
        )
        summaries.forEach { s ->
            val current = s.currentMembership
            val startStr = current?.let { DateUtils.formatDdMmYyyy(it.membership.startEpochDay) } ?: "-"
            val expiryStr = current?.let { DateUtils.formatDdMmYyyy(it.membership.expiryEpochDay) } ?: "-"
            val daysStr = current?.daysRemaining?.toString() ?: "-"
            val planStr = current?.membership?.planLabel ?: "-"
            val archiveStr = if (s.student.isArchived) "Archived" else "Active Roster"
            val totalGrossFee = s.membershipHistory.sumOf { it.membership.originalTotalFee }
            val totalDiscount = s.membershipHistory.sumOf { it.membership.discountAmount }
            sb.appendLine(
                listOf(
                    csvCell(s.student.registrationNumber),
                    csvCell(s.student.seatNumber),
                    csvCell(s.student.shiftDisplayLabel),
                    csvCell(s.student.fullName),
                    csvCell(s.student.mobileNumber),
                    csvCell(archiveStr),
                    csvCell(s.status.label),
                    csvCell(planStr),
                    csvCell(startStr),
                    csvCell(expiryStr),
                    csvCell(daysStr),
                    csvCell(totalGrossFee.toString()),
                    csvCell(totalDiscount.toString()),
                    csvCell(s.totalFee.toString()),
                    csvCell(s.totalPaid.toString()),
                    csvCell(s.totalDue.toString())
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    suspend fun exportPaymentsCsv(): String {
        val students = dao.getAllStudentsOnce()
        val memberships = dao.getAllMembershipsOnce()
        val payments = dao.getAllPaymentsOnce()
        val details = buildPaymentDetails(students, memberships, payments)

        val sb = StringBuilder()
        sb.appendLine(
            "Payment ID,Payment Date,Transaction Type,Student Name,Registration No,Seat No,Student Status,Amount (INR),Mode,UPI Transaction ID,Membership Period,Note"
        )
        details.forEach { d ->
            val studentStatus = when {
                d.isDeletedStudent -> "Deleted Student"
                d.studentArchived -> "Archived"
                else -> "Active"
            }
            sb.appendLine(
                listOf(
                    csvCell(d.payment.id.toString()),
                    csvCell(DateUtils.formatDdMmYyyy(d.payment.paymentEpochDay)),
                    csvCell(d.payment.paymentCategory.label),
                    csvCell(d.studentName),
                    csvCell(d.registrationNumber),
                    csvCell(d.seatNumber),
                    csvCell(studentStatus),
                    csvCell(d.payment.amount.toString()),
                    csvCell(d.payment.paymentMode.label),
                    csvCell(d.payment.upiTransactionId),
                    csvCell(d.membershipPeriodLabel),
                    csvCell(d.payment.note)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun buildCreatedDetails(
        category: PaymentCategory,
        mode: PaymentMode,
        paymentEpochDay: Long,
        upiTxnId: String,
        note: String
    ): String = buildList {
        add("Recorded ${category.label} via ${mode.label}")
        add("Date: ${DateUtils.formatDdMmYyyy(paymentEpochDay)}")
        if (upiTxnId.isNotBlank()) add("Ref: $upiTxnId")
        if (note.isNotBlank()) add("Note: $note")
    }.joinToString(" • ")

    private fun csvCell(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun buildStudentSummaries(
        students: List<StudentEntity>,
        memberships: List<MembershipEntity>,
        payments: List<PaymentEntity>,
        today: Long
    ): List<StudentSummary> {
        val membershipsByStudent = memberships.groupBy { it.studentId }
        val paymentsByMembership = payments.filter { it.membershipId != null }.groupBy { it.membershipId!! }
        val paymentsByStudent = payments.filter { it.studentId != null }.groupBy { it.studentId!! }

        return students.map { student ->
            val studentMemberships = membershipsByStudent[student.id]
                .orEmpty()
                .sortedWith(compareByDescending<MembershipEntity> { it.expiryEpochDay }.thenByDescending { it.id })

            val membershipModels = studentMemberships.map { m ->
                val mPayments = paymentsByMembership[m.id]
                    .orEmpty()
                    .sortedWith(compareByDescending<PaymentEntity> { it.paymentEpochDay }.thenByDescending { it.id })
                val paid = mPayments.sumOf { it.amount }
                val due = (m.totalFee - paid).coerceAtLeast(0.0)
                val daysRemaining = m.expiryEpochDay - today
                val status = when {
                    daysRemaining < 0L -> MembershipStatus.EXPIRED
                    daysRemaining <= EXPIRING_SOON_THRESHOLD_DAYS -> MembershipStatus.EXPIRING_SOON
                    else -> MembershipStatus.ACTIVE
                }
                MembershipWithPayments(
                    membership = m,
                    payments = mPayments,
                    paidAmount = paid,
                    dueAmount = due,
                    daysRemaining = daysRemaining,
                    status = status,
                    isExpiringToday = daysRemaining == 0L
                )
            }

            val allStudentPayments = paymentsByStudent[student.id]
                .orEmpty()
                .sortedWith(compareByDescending<PaymentEntity> { it.paymentEpochDay }.thenByDescending { it.id })

            StudentSummary(
                student = student,
                currentMembership = membershipModels.firstOrNull(),
                membershipHistory = membershipModels,
                allPayments = allStudentPayments,
                totalFee = membershipModels.sumOf { it.membership.totalFee },
                totalPaid = membershipModels.sumOf { it.paidAmount },
                totalDue = membershipModels.sumOf { it.dueAmount }
            )
        }
    }

    private fun buildPaymentDetails(
        students: List<StudentEntity>,
        memberships: List<MembershipEntity>,
        payments: List<PaymentEntity>
    ): List<PaymentRecordDetail> {
        val studentMap = students.associateBy { it.id }
        val membershipMap = memberships.associateBy { it.id }

        return payments
            .sortedWith(compareByDescending<PaymentEntity> { it.paymentEpochDay }.thenByDescending { it.id })
            .map { payment ->
                val student = payment.studentId?.let { studentMap[it] }
                val membership = payment.membershipId?.let { membershipMap[it] }
                val isDeleted = payment.isDeletedStudent || payment.studentId == null || student == null
                val periodLabel = when {
                    membership != null -> "${DateUtils.formatDdMmYyyy(membership.startEpochDay)} – ${DateUtils.formatDdMmYyyy(membership.expiryEpochDay)}"
                    payment.membershipPeriodSnapshot.isNotBlank() -> payment.membershipPeriodSnapshot
                    else -> "-"
                }
                PaymentRecordDetail(
                    payment = payment,
                    studentName = student?.fullName ?: payment.studentName.ifBlank { "Unknown" },
                    registrationNumber = student?.registrationNumber ?: payment.registrationNumber.ifBlank { "-" },
                    seatNumber = student?.seatNumber ?: payment.seatNumberSnapshot.ifBlank { "-" },
                    studentArchived = student?.isArchived == true,
                    isDeletedStudent = isDeleted,
                    membershipPeriodLabel = periodLabel
                )
            }
    }

    companion object {
        const val EXPIRING_SOON_THRESHOLD_DAYS = 5L
        const val MAX_FAILED_PIN_ATTEMPTS = 5
        const val PIN_LOCKOUT_MILLIS = 30_000L
        const val DUPLICATE_WINDOW_MILLIS = 3_000L

        fun buildSeatStates(
            bookings: List<SeatBookingEntity>,
            students: List<StudentEntity>
        ): List<SeatState> {
            val studentMap = students.associateBy { it.id }
            val bookingsBySeat = bookings.groupBy { it.seatNumber }

            return SeatUtils.ALL_SEAT_NUMBERS.map { seatNumber ->
                val seatBookings = bookingsBySeat[seatNumber].orEmpty()
                val byShift = seatBookings.associateBy { it.shiftTime }
                val hasFullDay = byShift.containsKey(ShiftTime.FULL_DAY)
                val hasIndividual = seatBookings.any { it.shiftTime != ShiftTime.FULL_DAY }

                val slots = SeatUtils.SHIFT_ORDER.map { shift ->
                    val booking = byShift[shift]
                    val student = booking?.let { studentMap[it.studentId] }
                    val dotColor = when {
                        hasFullDay -> SeatDotColor.GREEN
                        booking != null -> SeatDotColor.YELLOW
                        else -> SeatDotColor.GREY
                    }
                    SeatShiftSlot(
                        shift = shift,
                        bookingId = booking?.id,
                        studentId = booking?.studentId,
                        studentName = student?.fullName,
                        registrationNumber = student?.registrationNumber,
                        isBlockedByFullDay = shift != ShiftTime.FULL_DAY && hasFullDay,
                        isBlockedByIndividualShifts = shift == ShiftTime.FULL_DAY && hasIndividual,
                        dotColor = dotColor
                    )
                }
                SeatState(seatNumber = seatNumber, slots = slots)
            }
        }
    }
}

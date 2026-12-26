package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.LibraryInfoEntity
import com.example.data.local.PaymentAuditLogEntity
import com.example.data.model.BackupPreview
import com.example.data.model.DashboardStats
import com.example.data.model.MembershipStatus
import com.example.data.model.PaymentCategory
import com.example.data.model.PaymentMode
import com.example.data.model.PaymentRecordDetail
import com.example.data.model.ReportSnapshot
import com.example.data.model.SeatBookingResult
import com.example.data.model.SeatState
import com.example.data.model.SeatUtils
import com.example.data.model.SecurityPinStatus
import com.example.data.model.ShiftTime
import com.example.data.model.StudentSummary
import com.example.data.repository.DeleteStudentResult
import com.example.data.repository.LibraryRepository
import com.example.data.repository.PaymentMutationResult
import com.example.data.repository.PinOperationResult
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StudentFilter(val label: String) {
    ACTIVE_ROSTER("Active Roster"),
    EXPIRING_SOON("Expiring Soon"),
    EXPIRED("Expired"),
    PENDING_DUES("Pending Dues"),
    ARCHIVED("Archived")
}

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
    data class StudentDeleteBlocked(
        val studentId: Long,
        val studentName: String,
        val paymentCount: Int,
        val totalPaid: Double
    ) : UiEvent
    data object StudentDeletedSuccess : UiEvent
}

class LibraryViewModel(
    private val repository: LibraryRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _studentFilter = MutableStateFlow(StudentFilter.ACTIVE_ROSTER)
    val studentFilter: StateFlow<StudentFilter> = _studentFilter.asStateFlow()

    private val _selectedReportDate = MutableStateFlow(DateUtils.todayEpochDay())
    val selectedReportDate: StateFlow<Long> = _selectedReportDate.asStateFlow()

    private val _selectedReportYearMonth = MutableStateFlow(DateUtils.currentYearMonth())
    val selectedReportYearMonth: StateFlow<Pair<Int, Int>> = _selectedReportYearMonth.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    val libraryInfo: StateFlow<LibraryInfoEntity> = repository.libraryInfo
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryInfoEntity())

    val securityPinStatus: StateFlow<SecurityPinStatus> = repository.securityPinStatus
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SecurityPinStatus())

    val auditLogs: StateFlow<List<PaymentAuditLogEntity>> = repository.auditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardStats: StateFlow<DashboardStats> = repository.dashboardStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    val allStudents: StateFlow<List<StudentSummary>> = repository.studentSummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredStudents: StateFlow<List<StudentSummary>> = combine(
        repository.studentSummaries,
        _searchQuery,
        _studentFilter
    ) { list, query, filter ->
        val filteredByCategory = when (filter) {
            StudentFilter.ACTIVE_ROSTER -> list.filter { !it.student.isArchived }
            StudentFilter.EXPIRING_SOON -> list.filter {
                !it.student.isArchived && it.status == MembershipStatus.EXPIRING_SOON
            }
            StudentFilter.EXPIRED -> list.filter {
                !it.student.isArchived && it.status == MembershipStatus.EXPIRED
            }
            StudentFilter.PENDING_DUES -> list.filter {
                !it.student.isArchived && it.totalDue > 0.0
            }
            StudentFilter.ARCHIVED -> list.filter { it.student.isArchived }
        }
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            filteredByCategory
        } else {
            filteredByCategory.filter { summary ->
                summary.student.fullName.lowercase().contains(q) ||
                    summary.student.mobileNumber.lowercase().contains(q) ||
                    summary.student.registrationNumber.lowercase().contains(q) ||
                    summary.student.seatNumber.lowercase().contains(q) ||
                    summary.student.shiftDisplayLabel.lowercase().contains(q)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPaymentDetails: StateFlow<List<PaymentRecordDetail>> = repository.allPaymentDetails
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seatStates: StateFlow<List<SeatState>> = repository.seatStates
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            LibraryRepository.buildSeatStates(emptyList(), emptyList())
        )

    val reportSnapshot: StateFlow<ReportSnapshot> = repository.observeReportSnapshot(
        _selectedReportDate,
        _selectedReportYearMonth
    ).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ReportSnapshot(
            selectedDateEpochDay = DateUtils.todayEpochDay(),
            dailyTotal = 0.0,
            dailyUpi = 0.0,
            dailyCash = 0.0,
            dailyPayments = emptyList(),
            selectedYear = DateUtils.currentYearMonth().first,
            selectedMonth = DateUtils.currentYearMonth().second,
            monthlyTotal = 0.0,
            monthlyUpi = 0.0,
            monthlyCash = 0.0,
            monthlyPaymentCount = 0,
            monthlyDailyBars = emptyList(),
            allTimeUpi = 0.0,
            allTimeCash = 0.0,
            allTimeTotal = 0.0,
            totalOutstandingDue = 0.0,
            outstandingStudents = emptyList()
        )
    )

    fun observeStudentDetail(studentId: Long): Flow<StudentSummary?> =
        repository.observeStudentDetail(studentId)

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateStudentFilter(filter: StudentFilter) {
        _studentFilter.value = filter
    }

    fun updateReportDate(epochDay: Long) {
        _selectedReportDate.value = epochDay
    }

    fun shiftReportMonth(delta: Int) {
        val (y, m) = _selectedReportYearMonth.value
        _selectedReportYearMonth.value = DateUtils.shiftYearMonth(y, m, delta)
    }

    fun addStudent(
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
        paymentNote: String,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                repository.addStudent(
                    fullName = fullName,
                    mobileNumber = mobileNumber,
                    registrationNumber = registrationNumber,
                    seatNumber = seatNumber,
                    shiftTimes = shiftTimes,
                    notes = notes,
                    assignMembership = assignMembership,
                    planLabel = planLabel,
                    startEpochDay = startEpochDay,
                    expiryEpochDay = expiryEpochDay,
                    totalFee = totalFee,
                    discountAmount = discountAmount,
                    initialPaidAmount = initialPaidAmount,
                    paymentMode = paymentMode,
                    paymentEpochDay = paymentEpochDay,
                    upiTransactionId = upiTransactionId,
                    paymentNote = paymentNote
                )
            }.onSuccess { id ->
                _events.emit(UiEvent.ShowMessage("Added $fullName to The Archivers Library"))
                onSaved(id)
            }.onFailure { err ->
                _events.emit(UiEvent.ShowMessage(err.message ?: "Could not save student"))
            }
        }
    }

    fun updateStudent(
        studentId: Long,
        fullName: String,
        mobileNumber: String,
        registrationNumber: String,
        seatNumber: String,
        shiftTimes: List<ShiftTime>,
        notes: String,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            repository.updateStudent(
                studentId = studentId,
                fullName = fullName,
                mobileNumber = mobileNumber,
                registrationNumber = registrationNumber,
                seatNumber = seatNumber,
                shiftTimes = shiftTimes,
                notes = notes
            )
            _events.emit(UiEvent.ShowMessage("Updated profile for $fullName"))
            onSaved()
        }
    }

    fun setStudentArchived(studentId: Long, studentName: String, archived: Boolean) {
        viewModelScope.launch {
            repository.setStudentArchived(studentId, archived)
            val msg = if (archived) {
                "$studentName archived. Payment history preserved."
            } else {
                "$studentName restored to active roster."
            }
            _events.emit(UiEvent.ShowMessage(msg))
        }
    }

    fun deleteStudent(studentId: Long, studentName: String) {
        viewModelScope.launch {
            when (val result = repository.deleteStudentProtected(studentId)) {
                is DeleteStudentResult.Deleted -> {
                    _events.emit(UiEvent.ShowMessage("Deleted $studentName"))
                    _events.emit(UiEvent.StudentDeletedSuccess)
                }
                is DeleteStudentResult.BlockedByPayments -> {
                    _events.emit(
                        UiEvent.StudentDeleteBlocked(
                            studentId = studentId,
                            studentName = studentName,
                            paymentCount = result.paymentCount,
                            totalPaid = result.totalPaid
                        )
                    )
                }
            }
        }
    }

    fun deleteStudentPreservingPayments(studentId: Long, studentName: String) {
        viewModelScope.launch {
            repository.deleteStudentPreservingPayments(studentId)
            _events.emit(
                UiEvent.ShowMessage(
                    "Deleted $studentName. All historical payment records were preserved."
                )
            )
            _events.emit(UiEvent.StudentDeletedSuccess)
        }
    }

    fun forceDeleteStudent(studentId: Long, studentName: String) {
        deleteStudentPreservingPayments(studentId, studentName)
    }

    fun renewMembership(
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
    ) {
        viewModelScope.launch {
            runCatching {
                repository.renewMembership(
                    studentId = studentId,
                    planLabel = planLabel,
                    startEpochDay = startEpochDay,
                    expiryEpochDay = expiryEpochDay,
                    totalFee = totalFee,
                    discountAmount = discountAmount,
                    initialPaidAmount = initialPaidAmount,
                    paymentMode = paymentMode,
                    paymentEpochDay = paymentEpochDay,
                    upiTransactionId = upiTransactionId,
                    paymentNote = paymentNote
                )
            }.onSuccess {
                _events.emit(
                    UiEvent.ShowMessage(
                        "Membership renewed until ${DateUtils.formatDdMmYyyy(expiryEpochDay)}"
                    )
                )
            }.onFailure { err ->
                _events.emit(UiEvent.ShowMessage(err.message ?: "Could not renew membership"))
            }
        }
    }

    fun recordPayment(
        studentId: Long,
        membershipId: Long,
        amount: Double,
        paymentMode: PaymentMode,
        paymentEpochDay: Long,
        upiTransactionId: String,
        note: String
    ) {
        viewModelScope.launch {
            runCatching {
                repository.recordPayment(
                    studentId = studentId,
                    membershipId = membershipId,
                    amount = amount,
                    paymentMode = paymentMode,
                    paymentEpochDay = paymentEpochDay,
                    upiTransactionId = upiTransactionId,
                    note = note
                )
            }.onSuccess {
                _events.emit(
                    UiEvent.ShowMessage(
                        "Recorded ${CurrencyUtils.formatInr(amount)} via ${paymentMode.label}"
                    )
                )
            }.onFailure { err ->
                _events.emit(UiEvent.ShowMessage(err.message ?: "Could not record payment"))
            }
        }
    }

    suspend fun setupInitialSecurityPin(pin: String, confirmPin: String): PinOperationResult {
        val result = repository.setupInitialSecurityPin(pin, confirmPin)
        if (result is PinOperationResult.Success) {
            _events.emit(UiEvent.ShowMessage("Payment Security PIN created securely"))
        }
        return result
    }

    suspend fun verifySecurityPin(pin: String): PinOperationResult =
        repository.verifySecurityPin(pin)

    suspend fun changeSecurityPin(
        currentPin: String,
        newPin: String,
        confirmNewPin: String
    ): PinOperationResult {
        val result = repository.changeSecurityPin(currentPin, newPin, confirmNewPin)
        if (result is PinOperationResult.Success) {
            _events.emit(UiEvent.ShowMessage("Payment Security PIN updated"))
        }
        return result
    }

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
        val result = repository.updatePaymentAuthorized(
            securityPin = securityPin,
            paymentId = paymentId,
            amount = amount,
            paymentMode = paymentMode,
            paymentCategory = paymentCategory,
            paymentEpochDay = paymentEpochDay,
            upiTransactionId = upiTransactionId,
            note = note
        )
        if (result is PaymentMutationResult.Success) {
            _events.emit(UiEvent.ShowMessage("Payment updated and recorded in Activity Log"))
        }
        return result
    }

    suspend fun deletePaymentAuthorized(
        securityPin: String,
        paymentId: Long,
        reason: String
    ): PaymentMutationResult {
        val result = repository.deletePaymentAuthorized(
            securityPin = securityPin,
            paymentId = paymentId,
            reason = reason
        )
        if (result is PaymentMutationResult.Success) {
            _events.emit(UiEvent.ShowMessage("Payment deleted and preserved in Activity Log"))
        }
        return result
    }

    suspend fun assignSeatShift(
        seatNumber: Int,
        shift: ShiftTime,
        studentId: Long
    ): SeatBookingResult {
        val result = repository.assignSeatShift(seatNumber, shift, studentId)
        if (result is SeatBookingResult.Success) {
            val label = SeatUtils.formatSeatNumber(seatNumber)
            _events.emit(UiEvent.ShowMessage("Seat $label (${shift.label}) booked"))
        }
        return result
    }

    suspend fun releaseSeatShift(
        seatNumber: Int,
        shift: ShiftTime
    ): SeatBookingResult {
        val result = repository.releaseSeatShift(seatNumber, shift)
        if (result is SeatBookingResult.Success) {
            val label = SeatUtils.formatSeatNumber(seatNumber)
            val msg = if (shift == ShiftTime.FULL_DAY) {
                "Full Day booking cancelled for Seat $label"
            } else {
                "Released Seat $label (${shift.label})"
            }
            _events.emit(UiEvent.ShowMessage(msg))
        }
        return result
    }

    fun saveLibraryInfo(info: LibraryInfoEntity) {
        viewModelScope.launch {
            repository.saveLibraryInfo(info)
            _events.emit(UiEvent.ShowMessage("Library information & shift prices saved"))
        }
    }

    suspend fun generateBackupJson(): String = repository.createBackupJson()

    fun parseBackupPreview(jsonContent: String): Result<BackupPreview> =
        runCatching { repository.parseBackupPreview(jsonContent) }

    fun restoreFromBackup(jsonContent: String) {
        viewModelScope.launch {
            runCatching {
                repository.restoreFromBackupJson(jsonContent)
            }.onSuccess {
                _events.emit(UiEvent.ShowMessage("Database restored successfully"))
            }.onFailure { err ->
                _events.emit(UiEvent.ShowMessage("Restore failed: ${err.localizedMessage ?: "Invalid file"}"))
            }
        }
    }

    suspend fun generateStudentsCsv(): String = repository.exportStudentsCsv()

    suspend fun generatePaymentsCsv(): String = repository.exportPaymentsCsv()

    fun notifyMessage(message: String) {
        viewModelScope.launch {
            _events.emit(UiEvent.ShowMessage(message))
        }
    }

    class Factory(private val repository: LibraryRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(LibraryViewModel::class.java)) {
                return LibraryViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

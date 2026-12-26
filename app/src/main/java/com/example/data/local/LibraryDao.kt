package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.SeatUtils
import com.example.data.model.ShiftTime
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {

    @Query("SELECT * FROM students ORDER BY fullName COLLATE NOCASE ASC")
    fun observeAllStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students ORDER BY id ASC")
    suspend fun getAllStudentsOnce(): List<StudentEntity>

    @Query("SELECT * FROM students WHERE id = :studentId")
    suspend fun getStudentById(studentId: Long): StudentEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStudent(student: StudentEntity): Long

    @Update
    suspend fun updateStudent(student: StudentEntity)

    @Query("UPDATE students SET isArchived = :archived, updatedAtMillis = :updatedAt WHERE id = :studentId")
    suspend fun setStudentArchived(studentId: Long, archived: Boolean, updatedAt: Long)

    @Query("DELETE FROM students WHERE id = :studentId")
    suspend fun deleteStudentById(studentId: Long)

    @Query("SELECT * FROM memberships ORDER BY expiryEpochDay DESC, id DESC")
    fun observeAllMemberships(): Flow<List<MembershipEntity>>

    @Query("SELECT * FROM memberships WHERE studentId = :studentId")
    suspend fun getMembershipsForStudentOnce(studentId: Long): List<MembershipEntity>

    @Query("SELECT * FROM memberships ORDER BY id ASC")
    suspend fun getAllMembershipsOnce(): List<MembershipEntity>

    @Query("SELECT * FROM memberships WHERE id = :membershipId")
    suspend fun getMembershipById(membershipId: Long): MembershipEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMembership(membership: MembershipEntity): Long

    @Query("SELECT * FROM payments ORDER BY paymentEpochDay DESC, id DESC")
    fun observeAllPayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY id ASC")
    suspend fun getAllPaymentsOnce(): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE id = :paymentId")
    suspend fun getPaymentById(paymentId: Long): PaymentEntity?

    @Query("SELECT * FROM payments WHERE studentId = :studentId")
    suspend fun getPaymentsForStudentOnce(studentId: Long): List<PaymentEntity>

    @Query("SELECT COUNT(*) FROM payments WHERE studentId = :studentId")
    suspend fun countPaymentsForStudent(studentId: Long): Int

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM payments WHERE studentId = :studentId")
    suspend fun sumPaymentsForStudent(studentId: Long): Double

    @Query(
        """
        SELECT COUNT(*) FROM payments
        WHERE LOWER(TRIM(upiTransactionId)) = LOWER(TRIM(:upiTxnId))
          AND TRIM(:upiTxnId) != ''
          AND id != :excludePaymentId
        """
    )
    suspend fun countDuplicateUpiTransaction(upiTxnId: String, excludePaymentId: Long = -1L): Int

    @Query(
        """
        SELECT COUNT(*) FROM payments
        WHERE studentId = :studentId
          AND membershipId = :membershipId
          AND ABS(amount - :amount) < 0.001
          AND paymentMode = :paymentMode
          AND paymentEpochDay = :paymentEpochDay
          AND createdAtMillis >= :sinceMillis
        """
    )
    suspend fun countRecentDuplicatePayment(
        studentId: Long,
        membershipId: Long,
        amount: Double,
        paymentMode: String,
        paymentEpochDay: Long,
        sinceMillis: Long
    ): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Update
    suspend fun updatePayment(payment: PaymentEntity)

    @Query("DELETE FROM payments WHERE id = :paymentId")
    suspend fun deletePaymentById(paymentId: Long)

    // Immutable Payment Activity Log (NO update or delete DAO methods allowed!)
    @Query("SELECT * FROM payment_audit_logs ORDER BY timestampMillis DESC, id DESC")
    fun observeAllAuditLogs(): Flow<List<PaymentAuditLogEntity>>

    @Query("SELECT * FROM payment_audit_logs ORDER BY id ASC")
    suspend fun getAllAuditLogsOnce(): List<PaymentAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAuditLog(entry: PaymentAuditLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAuditLogsIgnore(entries: List<PaymentAuditLogEntity>)

    // Single-owner Payment Security PIN (stored hashed with random salt)
    @Query("SELECT * FROM payment_security_pin WHERE id = 1")
    fun observeSecurityPin(): Flow<PaymentSecurityPinEntity?>

    @Query("SELECT * FROM payment_security_pin WHERE id = 1")
    suspend fun getSecurityPinOnce(): PaymentSecurityPinEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSecurityPin(pin: PaymentSecurityPinEntity)

    @Query("SELECT * FROM library_info WHERE id = 1")
    fun observeLibraryInfo(): Flow<LibraryInfoEntity?>

    @Query("SELECT * FROM library_info WHERE id = 1")
    suspend fun getLibraryInfoOnce(): LibraryInfoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLibraryInfo(info: LibraryInfoEntity)

    @Query("DELETE FROM payments")
    suspend fun clearPayments()

    @Query("DELETE FROM memberships")
    suspend fun clearMemberships()

    @Query("DELETE FROM students")
    suspend fun clearStudents()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudentsRaw(students: List<StudentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembershipsRaw(memberships: List<MembershipEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaymentsRaw(payments: List<PaymentEntity>)

    // ---- Seat Bookings (103 fixed seats × 5 independent shifts) ----

    @Query("SELECT * FROM seat_bookings ORDER BY seatNumber ASC, id ASC")
    fun observeAllSeatBookings(): Flow<List<SeatBookingEntity>>

    @Query("SELECT * FROM seat_bookings ORDER BY seatNumber ASC, id ASC")
    suspend fun getAllSeatBookingsOnce(): List<SeatBookingEntity>

    @Query("SELECT * FROM seat_bookings WHERE seatNumber = :seatNumber")
    suspend fun getSeatBookingsForSeatOnce(seatNumber: Int): List<SeatBookingEntity>

    @Query("SELECT * FROM seat_bookings WHERE studentId = :studentId")
    suspend fun getSeatBookingsForStudentOnce(studentId: Long): List<SeatBookingEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSeatBooking(booking: SeatBookingEntity): Long

    @Query("DELETE FROM seat_bookings WHERE seatNumber = :seatNumber AND shiftTime = :shiftTime")
    suspend fun deleteSeatBooking(seatNumber: Int, shiftTime: ShiftTime)

    @Query("DELETE FROM seat_bookings WHERE studentId = :studentId")
    suspend fun deleteSeatBookingsForStudent(studentId: Long)

    @Query("DELETE FROM seat_bookings")
    suspend fun clearSeatBookings()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSeatBookingsRaw(bookings: List<SeatBookingEntity>)

    @Transaction
    suspend fun bookSeatShiftTx(
        seatNumber: Int,
        shiftTime: ShiftTime,
        studentId: Long,
        createdAtMillis: Long
    ): String? {
        if (seatNumber !in SeatUtils.MIN_SEAT_NUMBER..SeatUtils.TOTAL_SEATS) {
            return "Invalid seat number. Choose a seat between 01 and 103."
        }
        val student = getStudentById(studentId)
            ?: return "Selected student was not found."
        if (student.isArchived) {
            return "${student.fullName} is archived. Restore the student before assigning a seat."
        }

        val seatLabel = SeatUtils.formatSeatNumber(seatNumber)
        val seatBookings = getSeatBookingsForSeatOnce(seatNumber)
        if (shiftTime == ShiftTime.FULL_DAY) {
            if (seatBookings.any { it.shiftTime == ShiftTime.FULL_DAY }) {
                return "Seat $seatLabel is already booked for Full Day."
            }
            if (seatBookings.isNotEmpty()) {
                val activeShifts = seatBookings.joinToString(", ") { it.shiftTime.label }
                return "Cannot book Full Day on Seat $seatLabel. Resolve existing shift booking(s) first: $activeShifts."
            }
        } else {
            if (seatBookings.any { it.shiftTime == ShiftTime.FULL_DAY }) {
                return "Seat $seatLabel is occupied by a Full Day booking."
            }
            if (seatBookings.any { it.shiftTime == shiftTime }) {
                return "Seat $seatLabel (${shiftTime.label}) is already booked."
            }
        }

        val studentBookings = getSeatBookingsForStudentOnce(studentId)
        if (shiftTime == ShiftTime.FULL_DAY) {
            val conflict = studentBookings.firstOrNull()
            if (conflict != null) {
                val conflictLabel = SeatUtils.formatSeatNumber(conflict.seatNumber)
                return "${student.fullName} already has ${conflict.shiftTime.label} booked on Seat $conflictLabel."
            }
        } else {
            val fullDayConflict = studentBookings.firstOrNull { it.shiftTime == ShiftTime.FULL_DAY }
            if (fullDayConflict != null) {
                val conflictLabel = SeatUtils.formatSeatNumber(fullDayConflict.seatNumber)
                return "${student.fullName} already has a Full Day booking on Seat $conflictLabel."
            }
            val sameShiftConflict = studentBookings.firstOrNull { it.shiftTime == shiftTime }
            if (sameShiftConflict != null) {
                val conflictLabel = SeatUtils.formatSeatNumber(sameShiftConflict.seatNumber)
                return "${student.fullName} is already assigned to Seat $conflictLabel for ${shiftTime.label}."
            }
        }

        insertSeatBooking(
            SeatBookingEntity(
                seatNumber = seatNumber,
                shiftTime = shiftTime,
                studentId = studentId,
                createdAtMillis = createdAtMillis
            )
        )
        return null
    }

    @Transaction
    suspend fun deleteStudentPreservingPayments(
        studentId: Long,
        deletedAtMillis: Long,
        membershipPeriods: Map<Long, String>
    ) {
        val student = getStudentById(studentId) ?: return
        val existingPayments = getPaymentsForStudentOnce(studentId)
        existingPayments.forEach { payment ->
            val periodSnapshot = payment.membershipPeriodSnapshot.ifBlank {
                payment.membershipId?.let { membershipPeriods[it] }.orEmpty()
            }
            updatePayment(
                payment.copy(
                    studentId = null,
                    membershipId = null,
                    studentName = payment.studentName.ifBlank { student.fullName },
                    registrationNumber = payment.registrationNumber.ifBlank { student.registrationNumber },
                    seatNumberSnapshot = payment.seatNumberSnapshot.ifBlank { student.seatNumber },
                    membershipPeriodSnapshot = periodSnapshot,
                    isDeletedStudent = true,
                    deletedStudentAtMillis = deletedAtMillis
                )
            )
        }
        deleteStudentById(studentId)
    }

    @Transaction
    suspend fun insertPaymentWithAudit(
        payment: PaymentEntity,
        auditBuilder: (Long) -> PaymentAuditLogEntity
    ): Long {
        val paymentId = insertPayment(payment)
        insertAuditLog(auditBuilder(paymentId))
        return paymentId
    }

    @Transaction
    suspend fun updatePaymentWithAudit(
        updatedPayment: PaymentEntity,
        auditLog: PaymentAuditLogEntity
    ) {
        updatePayment(updatedPayment)
        insertAuditLog(auditLog)
    }

    @Transaction
    suspend fun deletePaymentWithAudit(
        paymentId: Long,
        auditLog: PaymentAuditLogEntity
    ) {
        insertAuditLog(auditLog)
        deletePaymentById(paymentId)
    }

    @Transaction
    suspend fun addStudentWithOptionalPlan(
        student: StudentEntity,
        membership: MembershipEntity?,
        initialPayment: PaymentEntity?,
        auditBuilder: ((Long, String) -> PaymentAuditLogEntity)? = null
    ): Long {
        val studentId = insertStudent(student)
        if (membership != null) {
            val membershipId = insertMembership(membership.copy(studentId = studentId))
            if (initialPayment != null && initialPayment.amount > 0.0) {
                val paymentId = insertPayment(
                    initialPayment.copy(
                        studentId = studentId,
                        membershipId = membershipId
                    )
                )
                auditBuilder?.let { insertAuditLog(it(paymentId, initialPayment.membershipPeriodSnapshot)) }
            }
        }
        return studentId
    }

    @Transaction
    suspend fun renewMembershipWithOptionalPayment(
        membership: MembershipEntity,
        initialPayment: PaymentEntity?,
        auditBuilder: ((Long) -> PaymentAuditLogEntity)? = null
    ): Long {
        val membershipId = insertMembership(membership)
        if (initialPayment != null && initialPayment.amount > 0.0) {
            val paymentId = insertPayment(
                initialPayment.copy(
                    studentId = membership.studentId,
                    membershipId = membershipId
                )
            )
            auditBuilder?.let { insertAuditLog(it(paymentId)) }
        }
        return membershipId
    }

    @Transaction
    suspend fun replaceAllFromBackup(
        libraryInfo: LibraryInfoEntity,
        students: List<StudentEntity>,
        memberships: List<MembershipEntity>,
        payments: List<PaymentEntity>,
        auditLogs: List<PaymentAuditLogEntity>,
        seatBookings: List<SeatBookingEntity> = emptyList()
    ) {
        // Clear child records BEFORE parent students so preserve trigger does not alter backup rows.
        clearSeatBookings()
        clearPayments()
        clearMemberships()
        clearStudents()
        upsertLibraryInfo(libraryInfo)
        if (students.isNotEmpty()) insertStudentsRaw(students)
        if (memberships.isNotEmpty()) insertMembershipsRaw(memberships)
        if (payments.isNotEmpty()) insertPaymentsRaw(payments)
        if (seatBookings.isNotEmpty()) insertSeatBookingsRaw(seatBookings)
        // Audit logs remain append-only even across backup restores.
        if (auditLogs.isNotEmpty()) insertAuditLogsIgnore(auditLogs)
    }
}

package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.PaymentAuditAction
import com.example.data.model.PaymentCategory
import com.example.data.model.PaymentMode
import com.example.data.model.ShiftTime
import com.example.util.DateUtils
import kotlin.math.round

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val mobileNumber: String,
    val registrationNumber: String,
    val seatNumber: String,
    @ColumnInfo(name = "shiftTime")
    val shiftTimes: List<ShiftTime> = listOf(ShiftTime.FULL_DAY),
    val notes: String = "",
    val isArchived: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val shiftDisplayLabel: String
        get() = ShiftTime.formatLabels(shiftTimes)
}

@Entity(
    tableName = "memberships",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["studentId"])]
)
data class MembershipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val planLabel: String,
    val startEpochDay: Long,
    val expiryEpochDay: Long,
    val totalFee: Double,
    val discountAmount: Double = 0.0,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val originalTotalFee: Double
        get() = (totalFee + discountAmount.coerceAtLeast(0.0)).coerceAtLeast(0.0)

    val finalPayableFee: Double
        get() = totalFee.coerceAtLeast(0.0)

    companion object {
        fun calculateFinalPayableAmount(totalFee: Double, discountAmount: Double): Double =
            (totalFee.coerceAtLeast(0.0) - discountAmount.coerceAtLeast(0.0)).coerceAtLeast(0.0)
    }
}

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = MembershipEntity::class,
            parentColumns = ["id"],
            childColumns = ["membershipId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["studentId"]),
        Index(value = ["membershipId"]),
        Index(value = ["paymentEpochDay"])
    ]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long?,
    val membershipId: Long?,
    val studentName: String = "",
    val registrationNumber: String = "",
    val amount: Double,
    val paymentMode: PaymentMode,
    val paymentCategory: PaymentCategory = PaymentCategory.DUES_CLEARANCE,
    val paymentEpochDay: Long,
    val upiTransactionId: String = "",
    val note: String = "",
    val isDeletedStudent: Boolean = false,
    val deletedStudentAtMillis: Long? = null,
    val seatNumberSnapshot: String = "",
    val membershipPeriodSnapshot: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = createdAtMillis
)

@Entity(
    tableName = "payment_audit_logs",
    indices = [
        Index(value = ["paymentId"]),
        Index(value = ["timestampMillis"]),
        Index(value = ["action"])
    ]
)
data class PaymentAuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val paymentId: Long?,
    val studentId: Long?,
    val studentName: String,
    val registrationNumber: String,
    val originalAmount: Double,
    val updatedAmount: Double?,
    val paymentMode: PaymentMode,
    val paymentCategory: PaymentCategory,
    val action: PaymentAuditAction,
    val timestampMillis: Long,
    val modificationDetails: String,
    val isDeletedStudent: Boolean = false
)

@Entity(tableName = "payment_security_pin")
data class PaymentSecurityPinEntity(
    @PrimaryKey val id: Int = 1,
    val pinHashHex: String,
    val saltHex: String,
    val iterations: Int,
    val failedAttempts: Int = 0,
    val lockedUntilMillis: Long = 0L,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(
    tableName = "seat_bookings",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["seatNumber", "shiftTime"], unique = true),
        Index(value = ["studentId"])
    ]
)
data class SeatBookingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val seatNumber: Int,
    val shiftTime: ShiftTime,
    val studentId: Long,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "library_info")
data class LibraryInfoEntity(
    @PrimaryKey val id: Int = 1,
    val libraryName: String = "The Archivers Library",
    val ownerName: String = "",
    val phone: String = "",
    val address: String = "",
    val totalSeats: Int = 50,
    val defaultMonthlyFee: Double = 0.0,
    val upiId: String = "",
    val morningShiftPrice: Double = 0.0,
    val noonShiftPrice: Double = 0.0,
    val afternoonShiftPrice: Double = 0.0,
    val eveningShiftPrice: Double = 0.0,
    val fullDayShiftPrice: Double = 0.0
) {
    fun priceForShift(shift: ShiftTime): Double = when (shift) {
        ShiftTime.MORNING -> morningShiftPrice
        ShiftTime.NOON -> noonShiftPrice
        ShiftTime.AFTERNOON -> afternoonShiftPrice
        ShiftTime.EVENING -> eveningShiftPrice
        ShiftTime.FULL_DAY -> fullDayShiftPrice
    }.coerceAtLeast(0.0)

    fun calculateMonthlyShiftPrice(shifts: List<ShiftTime>): Double {
        val normalized = ShiftTime.normalize(shifts)
        return if (ShiftTime.FULL_DAY in normalized) {
            fullDayShiftPrice.coerceAtLeast(0.0)
        } else {
            normalized.sumOf { priceForShift(it) }
        }
    }

    fun billableMonthsForDuration(months: Int): Int = when {
        months == 3 -> 2
        else -> months.coerceAtLeast(1)
    }

    fun calculatePlanFee(shifts: List<ShiftTime>, months: Int): Double {
        val monthly = calculateMonthlyShiftPrice(shifts)
        val billableMonths = billableMonthsForDuration(months)
        return (monthly * billableMonths).coerceAtLeast(0.0)
    }

    fun calculateCustomFee(
        shifts: List<ShiftTime>,
        startEpochDay: Long,
        expiryEpochDay: Long
    ): Double {
        val monthly = calculateMonthlyShiftPrice(shifts)
        if (monthly <= 0.0 || expiryEpochDay < startEpochDay) return 0.0
        for (m in 1..24) {
            if (DateUtils.addMonths(startEpochDay, m) == expiryEpochDay) {
                return calculatePlanFee(shifts, m)
            }
        }
        val days = (expiryEpochDay - startEpochDay).coerceAtLeast(1L)
        return round(monthly * (days / 30.0))
    }
}

package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.PaymentAuditAction
import com.example.data.model.PaymentCategory
import com.example.data.model.PaymentMode
import com.example.data.model.ShiftTime

class Converters {
    @TypeConverter
    fun fromPaymentMode(mode: PaymentMode): String = mode.name

    @TypeConverter
    fun toPaymentMode(value: String): PaymentMode {
        return runCatching { PaymentMode.valueOf(value) }.getOrDefault(PaymentMode.CASH)
    }

    @TypeConverter
    fun fromPaymentCategory(category: PaymentCategory): String = category.name

    @TypeConverter
    fun toPaymentCategory(value: String): PaymentCategory {
        return runCatching { PaymentCategory.valueOf(value) }.getOrDefault(PaymentCategory.DUES_CLEARANCE)
    }

    @TypeConverter
    fun fromPaymentAuditAction(action: PaymentAuditAction): String = action.name

    @TypeConverter
    fun toPaymentAuditAction(value: String): PaymentAuditAction {
        return runCatching { PaymentAuditAction.valueOf(value) }.getOrDefault(PaymentAuditAction.CREATED)
    }

    @TypeConverter
    fun fromShiftTimeList(shifts: List<ShiftTime>): String {
        return ShiftTime.normalize(shifts).joinToString(",") { it.name }
    }

    @TypeConverter
    fun toShiftTimeList(value: String): List<ShiftTime> {
        val parsed = value.split(",")
            .mapNotNull { token ->
                val trimmed = token.trim()
                if (trimmed.isEmpty()) null else runCatching { ShiftTime.valueOf(trimmed) }.getOrNull()
            }
        return if (parsed.isEmpty()) listOf(ShiftTime.FULL_DAY) else ShiftTime.normalize(parsed)
    }
}

package com.example.data.model

object SeatUtils {
    const val TOTAL_SEATS = 103
    const val MIN_SEAT_NUMBER = 1

    val SHIFT_ORDER: List<ShiftTime> = listOf(
        ShiftTime.MORNING,
        ShiftTime.NOON,
        ShiftTime.AFTERNOON,
        ShiftTime.EVENING,
        ShiftTime.FULL_DAY
    )

    val ALL_SEAT_NUMBERS: List<Int> = (MIN_SEAT_NUMBER..TOTAL_SEATS).toList()

    fun formatSeatNumber(seatNumber: Int): String =
        if (seatNumber in 1..99) seatNumber.toString().padStart(2, '0') else seatNumber.toString()

    fun parseSeatNumber(raw: String): Int? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || !trimmed.all { it.isDigit() }) return null
        val parsed = trimmed.toIntOrNull() ?: return null
        return parsed.takeIf { it in MIN_SEAT_NUMBER..TOTAL_SEATS }
    }
}

enum class SeatDotColor {
    GREY,
    YELLOW,
    GREEN
}

data class SeatShiftSlot(
    val shift: ShiftTime,
    val bookingId: Long? = null,
    val studentId: Long? = null,
    val studentName: String? = null,
    val registrationNumber: String? = null,
    val isBlockedByFullDay: Boolean = false,
    val isBlockedByIndividualShifts: Boolean = false,
    val dotColor: SeatDotColor = SeatDotColor.GREY
) {
    val isBooked: Boolean get() = bookingId != null
    val isAvailable: Boolean get() = !isBooked && !isBlockedByFullDay && !isBlockedByIndividualShifts
}

data class SeatState(
    val seatNumber: Int,
    val slots: List<SeatShiftSlot>
) {
    val seatLabel: String = SeatUtils.formatSeatNumber(seatNumber)
    val isFullDay: Boolean = slots.any { it.shift == ShiftTime.FULL_DAY && it.isBooked }
    val bookedIndividualCount: Int = slots.count { it.shift != ShiftTime.FULL_DAY && it.isBooked }
    val hasAnyBooking: Boolean = isFullDay || bookedIndividualCount > 0

    fun slotFor(shift: ShiftTime): SeatShiftSlot =
        slots.first { it.shift == shift }

    fun dotColorFor(shift: ShiftTime): SeatDotColor = when {
        isFullDay -> SeatDotColor.GREEN
        slotFor(shift).isBooked -> SeatDotColor.YELLOW
        else -> SeatDotColor.GREY
    }
}

sealed interface SeatBookingResult {
    data object Success : SeatBookingResult
    data class Error(val message: String) : SeatBookingResult
}

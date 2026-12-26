package com.example.util

import java.util.Calendar
import java.util.Locale

object DateUtils {
    private const val MILLIS_PER_DAY = 86_400_000L

    private val MONTH_SHORT_NAMES = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    private val MONTH_FULL_NAMES = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        return toEpochDay(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun currentYearMonth(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun toEpochDay(year: Int, month: Int, day: Int): Long {
        var y = year.toLong()
        val m = month.toLong()
        val d = day.toLong()
        if (m <= 2) y -= 1
        val era = if (y >= 0) y / 400 else (y - 399) / 400
        val yoe = y - era * 400
        val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    fun fromEpochDay(epochDay: Long): Triple<Int, Int, Int> {
        val z = epochDay + 719468
        val era = if (z >= 0) z / 146097 else (z - 146096) / 146097
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        var y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = mp + (if (mp < 10) 3 else -9)
        if (m <= 2) y += 1
        return Triple(y.toInt(), m.toInt(), d.toInt())
    }

    fun formatDdMmYyyy(epochDay: Long): String {
        val (y, m, d) = fromEpochDay(epochDay)
        return String.format(Locale.US, "%02d/%02d/%04d", d, m, y)
    }

    fun formatCompactFileDate(epochDay: Long): String {
        val (y, m, d) = fromEpochDay(epochDay)
        return String.format(Locale.US, "%02d%02d%04d", d, m, y)
    }

    fun formatReadableDate(epochDay: Long): String {
        val (y, m, d) = fromEpochDay(epochDay)
        val monthName = MONTH_SHORT_NAMES.getOrElse(m - 1) { "" }
        return String.format(Locale.US, "%02d %s %04d", d, monthName, y)
    }

    fun formatMonthYear(year: Int, month: Int): String {
        val monthName = MONTH_FULL_NAMES.getOrElse(month - 1) { "" }
        return "$monthName $year"
    }

    fun formatDateTimeDdMmYyyyHhMm(epochMillis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        return String.format(Locale.US, "%02d/%02d/%04d %02d:%02d", day, month, year, hour, minute)
    }

    fun parseDdMmYyyy(input: String): Long? {
        val trimmed = input.trim()
        val parts = trimmed.split("/")
        if (parts.size != 3) return null
        val d = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val y = parts[2].toIntOrNull() ?: return null
        if (y !in 1970..2100 || m !in 1..12) return null
        val maxDay = daysInMonth(y, m)
        if (d !in 1..maxDay) return null
        return toEpochDay(y, m, d)
    }

    fun daysInMonth(year: Int, month: Int): Int {
        return when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> 30
        }
    }

    private fun isLeapYear(year: Int): Boolean {
        return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
    }

    fun addMonths(epochDay: Long, monthsToAdd: Int): Long {
        val (y, m, d) = fromEpochDay(epochDay)
        val totalMonths = (y * 12) + (m - 1) + monthsToAdd
        val newYear = totalMonths / 12
        val newMonth = (totalMonths % 12) + 1
        val clampedDay = d.coerceAtMost(daysInMonth(newYear, newMonth))
        return toEpochDay(newYear, newMonth, clampedDay)
    }

    fun monthBoundsEpochDays(year: Int, month: Int): Pair<Long, Long> {
        val start = toEpochDay(year, month, 1)
        val end = toEpochDay(year, month, daysInMonth(year, month))
        return start to end
    }

    fun shiftYearMonth(year: Int, month: Int, deltaMonths: Int): Pair<Int, Int> {
        val total = year * 12 + (month - 1) + deltaMonths
        val newYear = Math.floorDiv(total, 12)
        val newMonth = Math.floorMod(total, 12) + 1
        return newYear to newMonth
    }

    fun toPickerMillis(epochDay: Long): Long = epochDay * MILLIS_PER_DAY

    fun fromPickerMillis(utcMillis: Long): Long = Math.floorDiv(utcMillis, MILLIS_PER_DAY)
}

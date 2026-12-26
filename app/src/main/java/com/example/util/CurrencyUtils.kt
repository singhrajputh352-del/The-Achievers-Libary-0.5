package com.example.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

object CurrencyUtils {

    fun formatInr(amount: Double): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        val negative = safe < 0.0
        val absVal = BigDecimal.valueOf(kotlin.math.abs(safe))
            .setScale(2, RoundingMode.HALF_UP)
            .stripTrailingZeros()

        val plain = absVal.toPlainString()
        val parts = plain.split(".")
        val intPart = parts[0]
        val decPart = if (parts.size > 1) parts[1] else null

        val grouped = formatIndianGrouping(intPart)
        val sign = if (negative) "-" else ""
        return if (decPart != null && decPart.isNotEmpty()) {
            "${sign}₹$grouped.$decPart"
        } else {
            "${sign}₹$grouped"
        }
    }

    private fun formatIndianGrouping(digits: String): String {
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val remaining = digits.dropLast(3)
        val pairs = StringBuilder()
        var i = remaining.length
        while (i > 0) {
            val start = (i - 2).coerceAtLeast(0)
            if (pairs.isNotEmpty()) pairs.insert(0, ",")
            pairs.insert(0, remaining.substring(start, i))
            i = start
        }
        return "$pairs,$lastThree"
    }

    fun formatInrInput(amount: Double): String {
        if (amount <= 0.0) return ""
        return if (amount % 1.0 == 0.0) {
            amount.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", amount)
        }
    }

    fun formatPriceInput(amount: Double): String {
        val safe = amount.coerceAtLeast(0.0)
        return if (safe % 1.0 == 0.0) {
            safe.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", safe)
        }
    }
}

package com.example.data.model

enum class ShiftTime(val label: String) {
    MORNING("Morning"),
    NOON("Noon"),
    AFTERNOON("Afternoon"),
    EVENING("Evening"),
    FULL_DAY("Full Day");

    companion object {
        fun normalize(shifts: List<ShiftTime>): List<ShiftTime> {
            val distinct = shifts.distinct()
            if (distinct.isEmpty()) return listOf(MORNING)
            if (FULL_DAY in distinct) return listOf(FULL_DAY)
            return entries.filter { it in distinct }
        }

        fun toggleSelection(current: List<ShiftTime>, clicked: ShiftTime): List<ShiftTime> {
            if (clicked == FULL_DAY) {
                return listOf(FULL_DAY)
            }
            val base = current.filter { it != FULL_DAY }
            val updated = if (clicked in base) {
                if (base.size > 1) base - clicked else base
            } else {
                base + clicked
            }
            return normalize(updated)
        }

        fun formatLabels(shifts: List<ShiftTime>): String {
            return normalize(shifts).joinToString(" + ") { it.label }
        }
    }
}

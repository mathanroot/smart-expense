package com.smartexpense.core.utils

import java.util.Calendar

sealed class DateFilter {
    object AllTime : DateFilter()

    data class MonthYear(
        val year: Int,
        val monthZeroBased: Int
    ) : DateFilter()

    data class DateRange(
        val startMillis: Long,
        val endMillis: Long
    ) : DateFilter()

    data class SingleDate(
        val dateMillis: Long
    ) : DateFilter()

    fun toMillisRange(): Pair<Long, Long>? {
        return when (this) {
            is AllTime -> null
            is MonthYear -> DateTimeUtils.getStartOfMonth(year, monthZeroBased) to
                DateTimeUtils.getEndOfMonth(year, monthZeroBased)
            is DateRange -> DateTimeUtils.getStartOfDay(startMillis) to
                DateTimeUtils.getEndOfDay(endMillis)
            is SingleDate -> DateTimeUtils.getStartOfDay(dateMillis) to
                DateTimeUtils.getEndOfDay(dateMillis)
        }
    }

    fun displayLabel(): String {
        return when (this) {
            is AllTime -> "All Time"
            is MonthYear -> DateTimeUtils.formatMonthYear(year, monthZeroBased, "MMMM yyyy")
            is DateRange -> {
                val startStr = DateTimeUtils.formatDate(startMillis, "dd MMM")
                val endStr = DateTimeUtils.formatDate(endMillis, "dd MMM yyyy")
                "$startStr – $endStr"
            }
            is SingleDate -> DateTimeUtils.formatDate(dateMillis, "dd MMM yyyy")
        }
    }

    fun shortLabel(): String {
        return when (this) {
            is AllTime -> "All"
            is MonthYear -> DateTimeUtils.formatMonthYear(year, monthZeroBased, "MMM yyyy")
            is DateRange -> {
                val startStr = DateTimeUtils.formatDate(startMillis, "dd MMM")
                val endStr = DateTimeUtils.formatDate(endMillis, "dd MMM")
                "$startStr – $endStr"
            }
            is SingleDate -> DateTimeUtils.formatDate(dateMillis, "dd MMM")
        }
    }

    companion object {
        fun currentMonth(): MonthYear {
            val cal = Calendar.getInstance()
            return MonthYear(
                year = cal.get(Calendar.YEAR),
                monthZeroBased = cal.get(Calendar.MONTH)
            )
        }
    }
}

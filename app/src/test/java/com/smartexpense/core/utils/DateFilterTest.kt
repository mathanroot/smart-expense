package com.smartexpense.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DateFilterTest {

    @Test
    fun testAllTimeReturnsNullRange() {
        assertNull(DateFilter.AllTime.toMillisRange())
        assertEquals("All Time", DateFilter.AllTime.displayLabel())
    }

    @Test
    fun testMonthYearNovember2026Range() {
        val novFilter = DateFilter.MonthYear(year = 2026, monthZeroBased = Calendar.NOVEMBER)
        val range = novFilter.toMillisRange()
        assertNotNull(range)

        val (start, end) = range!!
        val days = DateTimeUtils.getDaysBetweenInclusive(start, end)
        assertEquals(30, days)

        val startCal = Calendar.getInstance().apply { timeInMillis = start }
        assertEquals(2026, startCal.get(Calendar.YEAR))
        assertEquals(Calendar.NOVEMBER, startCal.get(Calendar.MONTH))
        assertEquals(1, startCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, startCal.get(Calendar.HOUR_OF_DAY))

        val endCal = Calendar.getInstance().apply { timeInMillis = end }
        assertEquals(2026, endCal.get(Calendar.YEAR))
        assertEquals(Calendar.NOVEMBER, endCal.get(Calendar.MONTH))
        assertEquals(30, endCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(23, endCal.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun testDateRange1To10Days() {
        val utcCal1 = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, Calendar.NOVEMBER, 1, 0, 0, 0)
        }
        val utcCal10 = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, Calendar.NOVEMBER, 10, 0, 0, 0)
        }

        val localStart = DateTimeUtils.utcPickerMillisToLocalDay(utcCal1.timeInMillis, endOfDay = false)
        val localEnd = DateTimeUtils.utcPickerMillisToLocalDay(utcCal10.timeInMillis, endOfDay = true)

        val rangeFilter = DateFilter.DateRange(localStart, localEnd)
        val (start, end) = rangeFilter.toMillisRange()!!

        assertEquals(10, DateTimeUtils.getDaysBetweenInclusive(start, end))
        assertTrue(rangeFilter.displayLabel().contains("Nov"))
    }
}

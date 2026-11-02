package com.smartexpense.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DateTimeUtilsTest {

    @Test
    fun testStartOfDay() {
        val now = System.currentTimeMillis()
        val startOfDay = DateTimeUtils.getStartOfDay(now)
        val endOfDay = DateTimeUtils.getEndOfDay(now)

        assertTrue(startOfDay <= now)
        assertTrue(endOfDay >= now)
        assertTrue(startOfDay < endOfDay)

        val cal = Calendar.getInstance().apply { timeInMillis = startOfDay }
        assertEquals(0, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
        assertEquals(0, cal.get(Calendar.SECOND))
    }

    @Test
    fun testFormatHeaderDateForToday() {
        val now = System.currentTimeMillis()
        val header = DateTimeUtils.formatHeaderDate(now)
        assertTrue(header.startsWith("TODAY"))
    }
}

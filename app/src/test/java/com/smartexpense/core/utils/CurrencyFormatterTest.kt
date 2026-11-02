package com.smartexpense.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyFormatterTest {

    @Test
    fun testCurrencyFormattingContainsRupeeSymbol() {
        val result = CurrencyFormatter.format(250.0)
        assertTrue(result.contains("₹"))
    }

    @Test
    fun testCompactFormatting() {
        val thousands = CurrencyFormatter.formatCompact(1500.0)
        assertTrue(thousands.contains("1.5") || thousands.contains("1,500"))

        val lakhs = CurrencyFormatter.formatCompact(250000.0)
        assertTrue(lakhs.contains("2.50 L"))

        val crores = CurrencyFormatter.formatCompact(15000000.0)
        assertTrue(crores.contains("1.50 Cr"))
    }
}

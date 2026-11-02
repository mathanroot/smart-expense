package com.smartexpense.core.utils

import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale

object CurrencyFormatter {

    fun format(amount: Double, symbol: String = "₹"): String {
        return try {
            val format = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
            val formatted = format.format(amount)
            // Replace standard INR symbol if needed or keep default
            if (symbol == "₹") {
                formatted
            } else {
                formatted.replace("₹", symbol)
            }
        } catch (e: Exception) {
            val df = DecimalFormat("#,##,##0.00")
            "$symbol ${df.format(amount)}"
        }
    }

    fun formatCompact(amount: Double, symbol: String = "₹"): String {
        return when {
            amount >= 10000000 -> String.format(Locale("en", "IN"), "%s %.2f Cr", symbol, amount / 10000000)
            amount >= 100000 -> String.format(Locale("en", "IN"), "%s %.2f L", symbol, amount / 100000)
            amount >= 1000 -> String.format(Locale("en", "IN"), "%s %.1f k", symbol, amount / 1000)
            else -> format(amount, symbol)
        }
    }
}

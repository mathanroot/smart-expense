package com.smartexpense.data.model

data class FinancialSummary(
    val todayTotal: Double = 0.0,
    val yesterdayTotal: Double = 0.0,
    val weekTotal: Double = 0.0,
    val monthTotal: Double = 0.0,
    val allTimeTotal: Double = 0.0,
    val averageDaily: Double = 0.0,
    val highestExpense: Double = 0.0,
    val totalTransactions: Int = 0
)

data class DailySpending(
    val timestamp: Long,
    val label: String,
    val amount: Double
)

data class CategorySpending(
    val categoryId: Long,
    val categoryName: String,
    val color: String,
    val amount: Double,
    val percentage: Float
)

data class PaymentMethodSpending(
    val paymentMethodId: Long,
    val paymentMethodName: String,
    val amount: Double,
    val percentage: Float
)

package com.smartexpense.data.repository

import com.smartexpense.data.entity.ExpenseEntity
import com.smartexpense.data.model.CategorySpending
import com.smartexpense.data.model.DailySpending
import com.smartexpense.data.model.ExpenseWithDetails
import com.smartexpense.data.model.FinancialSummary
import com.smartexpense.data.model.PaymentMethodSpending
import kotlinx.coroutines.flow.Flow

interface ExpenseRepository {
    fun getAllExpenses(): Flow<List<ExpenseWithDetails>>
    fun getExpensesBetween(start: Long, end: Long): Flow<List<ExpenseWithDetails>>
    suspend fun getExpensesBetweenSync(start: Long, end: Long): List<ExpenseWithDetails>
    suspend fun getAllExpensesSync(): List<ExpenseWithDetails>
    suspend fun insertExpense(expense: ExpenseEntity): Long
    suspend fun updateExpense(expense: ExpenseEntity)
    suspend fun deleteExpense(expense: ExpenseEntity)
    suspend fun getFinancialSummary(): FinancialSummary
    suspend fun getFilteredSummary(startDate: Long, endDate: Long): FinancialSummary
    suspend fun getDailySpending(days: Int): List<DailySpending>
    suspend fun getDailySpendingBetween(startDate: Long, endDate: Long): List<DailySpending>
    suspend fun getWeeklySpending(weeks: Int): List<DailySpending>
    suspend fun getCategorySpending(startDate: Long = 0, endDate: Long = Long.MAX_VALUE): List<CategorySpending>
    suspend fun getPaymentMethodSpending(startDate: Long = 0, endDate: Long = Long.MAX_VALUE): List<PaymentMethodSpending>
    suspend fun countExpensesForCategory(categoryId: Long): Int
    suspend fun reassignCategory(oldCategoryId: Long, newCategoryId: Long)
    suspend fun deleteAllExpenses()
    suspend fun insertAll(expenses: List<ExpenseEntity>)
}

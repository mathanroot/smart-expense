package com.smartexpense.data.repository

import android.content.Context
import com.smartexpense.core.utils.DateTimeUtils
import com.smartexpense.data.dao.ExpenseDao
import com.smartexpense.data.entity.ExpenseEntity
import com.smartexpense.data.model.CategorySpending
import com.smartexpense.data.model.DailySpending
import com.smartexpense.data.model.ExpenseWithDetails
import com.smartexpense.data.model.FinancialSummary
import com.smartexpense.data.model.PaymentMethodSpending
import com.smartexpense.widget.SmartExpenseWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

class ExpenseRepositoryImpl(
    private val expenseDao: ExpenseDao,
    private val appContext: Context? = null
) : ExpenseRepository {

    override fun getAllExpenses(): Flow<List<ExpenseWithDetails>> =
        expenseDao.getAllExpensesWithDetails()

    override fun getExpensesBetween(start: Long, end: Long): Flow<List<ExpenseWithDetails>> =
        expenseDao.getExpensesBetweenDates(start, end)

    override suspend fun getExpensesBetweenSync(start: Long, end: Long): List<ExpenseWithDetails> =
        withContext(Dispatchers.IO) {
            expenseDao.getExpensesBetweenDatesSync(start, end)
        }

    override suspend fun getAllExpensesSync(): List<ExpenseWithDetails> =
        withContext(Dispatchers.IO) {
            expenseDao.getAllExpensesSync()
        }

    override suspend fun insertExpense(expense: ExpenseEntity): Long =
        withContext(Dispatchers.IO) {
            val id = expenseDao.insertExpense(expense)
            appContext?.let { SmartExpenseWidgetProvider.refreshAll(it) }
            id
        }

    override suspend fun updateExpense(expense: ExpenseEntity) =
        withContext(Dispatchers.IO) {
            expenseDao.updateExpense(expense)
            appContext?.let { SmartExpenseWidgetProvider.refreshAll(it) }
            Unit
        }

    override suspend fun deleteExpense(expense: ExpenseEntity) =
        withContext(Dispatchers.IO) {
            expenseDao.deleteExpense(expense)
            appContext?.let { SmartExpenseWidgetProvider.refreshAll(it) }
            Unit
        }

    override suspend fun getFinancialSummary(): FinancialSummary = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val todayStart = DateTimeUtils.getStartOfDay(now)
        val todayEnd = DateTimeUtils.getEndOfDay(now)

        val yesterdayStart = DateTimeUtils.getStartOfYesterday()
        val yesterdayEnd = DateTimeUtils.getEndOfYesterday()

        val weekStart = DateTimeUtils.getStartOfWeek()
        val monthStart = DateTimeUtils.getStartOfMonth()

        val todaySum = expenseDao.getSumBetweenDatesSync(todayStart, todayEnd) ?: 0.0
        val yesterdaySum = expenseDao.getSumBetweenDatesSync(yesterdayStart, yesterdayEnd) ?: 0.0
        val weekSum = expenseDao.getSumBetweenDatesSync(weekStart, todayEnd) ?: 0.0
        val monthSum = expenseDao.getSumBetweenDatesSync(monthStart, todayEnd) ?: 0.0
        val allTimeSum = expenseDao.getAllTimeSumSync() ?: 0.0
        val highest = expenseDao.getHighestExpenseSync() ?: 0.0
        val totalCount = expenseDao.getTotalExpenseCountSync()

        // Calculate average daily spending
        val earliestDate = expenseDao.getEarliestExpenseDateSync()
        val daysActive = if (earliestDate != null && earliestDate > 0) {
            val diff = (todayEnd - earliestDate) / (1000 * 60 * 60 * 24)
            maxOf(1L, diff + 1)
        } else {
            1L
        }
        val averageDaily = if (daysActive > 0) allTimeSum / daysActive else 0.0

        FinancialSummary(
            todayTotal = todaySum,
            yesterdayTotal = yesterdaySum,
            weekTotal = weekSum,
            monthTotal = monthSum,
            allTimeTotal = allTimeSum,
            averageDaily = averageDaily,
            highestExpense = highest,
            totalTransactions = totalCount
        )
    }

    override suspend fun getFilteredSummary(startDate: Long, endDate: Long): FinancialSummary =
        withContext(Dispatchers.IO) {
            val expenses = expenseDao.getExpensesBetweenDatesSync(startDate, endDate)
            val total = expenses.sumOf { it.expense.amount }
            val count = expenses.size
            val highest = expenses.maxOfOrNull { it.expense.amount } ?: 0.0
            val daysCount = DateTimeUtils.getDaysBetweenInclusive(startDate, endDate).coerceAtLeast(1)
            val avgDaily = total / daysCount

            FinancialSummary(
                todayTotal = total,
                monthTotal = total,
                allTimeTotal = total,
                averageDaily = avgDaily,
                highestExpense = highest,
                totalTransactions = count
            )
        }

    override suspend fun getDailySpending(days: Int): List<DailySpending> = withContext(Dispatchers.IO) {
        val result = mutableListOf<DailySpending>()
        val cal = Calendar.getInstance()

        for (i in (days - 1) downTo 0) {
            val dayCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -i)
            }
            val start = DateTimeUtils.getStartOfDay(dayCal.timeInMillis)
            val end = DateTimeUtils.getEndOfDay(dayCal.timeInMillis)
            val sum = expenseDao.getSumBetweenDatesSync(start, end) ?: 0.0
            val label = DateTimeUtils.formatDate(start, "EEE")
            result.add(DailySpending(timestamp = start, label = label, amount = sum))
        }
        result
    }

    override suspend fun getDailySpendingBetween(startDate: Long, endDate: Long): List<DailySpending> =
        withContext(Dispatchers.IO) {
            val expenses = expenseDao.getExpensesBetweenDatesSync(startDate, endDate)
            val groupedByDayStart = expenses.groupBy { DateTimeUtils.getStartOfDay(it.expense.expenseDate) }

            val startDay = DateTimeUtils.getStartOfDay(startDate)
            val endDay = DateTimeUtils.getStartOfDay(endDate)
            val totalDays = DateTimeUtils.getDaysBetweenInclusive(startDay, endDay)

            // If range is <= 35 days (e.g., 1-10 days or a full month), show every day in the range
            if (totalDays <= 35) {
                val result = mutableListOf<DailySpending>()
                val cal = Calendar.getInstance().apply { timeInMillis = startDay }
                for (i in 0 until totalDays) {
                    val dayStart = DateTimeUtils.getStartOfDay(cal.timeInMillis)
                    val daySum = groupedByDayStart[dayStart]?.sumOf { it.expense.amount } ?: 0.0
                    val label = DateTimeUtils.formatDate(dayStart, "dd")
                    result.add(DailySpending(timestamp = dayStart, label = label, amount = daySum))
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
                result
            } else {
                // For larger ranges, show days that have expenses
                groupedByDayStart.entries
                    .sortedBy { it.key }
                    .map { (dayStart, list) ->
                        DailySpending(
                            timestamp = dayStart,
                            label = DateTimeUtils.formatDate(dayStart, "dd MMM"),
                            amount = list.sumOf { it.expense.amount }
                        )
                    }
            }
        }

    override suspend fun getWeeklySpending(weeks: Int): List<DailySpending> = withContext(Dispatchers.IO) {
        val result = mutableListOf<DailySpending>()
        for (i in (weeks - 1) downTo 0) {
            val startCal = Calendar.getInstance().apply {
                firstDayOfWeek = Calendar.MONDAY
                add(Calendar.WEEK_OF_YEAR, -i)
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endCal = Calendar.getInstance().apply {
                firstDayOfWeek = Calendar.MONDAY
                add(Calendar.WEEK_OF_YEAR, -i)
                set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }
            val sum = expenseDao.getSumBetweenDatesSync(startCal.timeInMillis, endCal.timeInMillis) ?: 0.0
            val label = "Wk ${startCal.get(Calendar.WEEK_OF_YEAR)}"
            result.add(DailySpending(timestamp = startCal.timeInMillis, label = label, amount = sum))
        }
        result
    }

    override suspend fun getCategorySpending(startDate: Long, endDate: Long): List<CategorySpending> =
        withContext(Dispatchers.IO) {
            val expenses = expenseDao.getExpensesBetweenDatesSync(startDate, endDate)
            val total = expenses.sumOf { it.expense.amount }
            if (total <= 0.0) return@withContext emptyList()

            expenses.groupBy { it.category }
                .map { (cat, list) ->
                    val catTotal = list.sumOf { it.expense.amount }
                    val percent = (catTotal / total * 100).toFloat()
                    CategorySpending(
                        categoryId = cat?.id ?: 0L,
                        categoryName = cat?.name ?: "Other",
                        color = cat?.color ?: "#7E57C2",
                        amount = catTotal,
                        percentage = percent
                    )
                }
                .sortedByDescending { it.amount }
        }

    override suspend fun getPaymentMethodSpending(startDate: Long, endDate: Long): List<PaymentMethodSpending> =
        withContext(Dispatchers.IO) {
            val expenses = expenseDao.getExpensesBetweenDatesSync(startDate, endDate)
            val total = expenses.sumOf { it.expense.amount }
            if (total <= 0.0) return@withContext emptyList()

            expenses.groupBy { it.paymentMethod }
                .map { (method, list) ->
                    val methodTotal = list.sumOf { it.expense.amount }
                    val percent = (methodTotal / total * 100).toFloat()
                    PaymentMethodSpending(
                        paymentMethodId = method?.id ?: 0L,
                        paymentMethodName = method?.name ?: "Other",
                        amount = methodTotal,
                        percentage = percent
                    )
                }
                .sortedByDescending { it.amount }
        }

    override suspend fun countExpensesForCategory(categoryId: Long): Int =
        withContext(Dispatchers.IO) {
            expenseDao.countExpensesForCategory(categoryId)
        }

    override suspend fun reassignCategory(oldCategoryId: Long, newCategoryId: Long) =
        withContext(Dispatchers.IO) {
            expenseDao.reassignCategory(oldCategoryId, newCategoryId)
        }

    override suspend fun deleteAllExpenses() = withContext(Dispatchers.IO) {
        expenseDao.deleteAllExpenses()
        appContext?.let { SmartExpenseWidgetProvider.refreshAll(it) }
        Unit
    }

    override suspend fun insertAll(expenses: List<ExpenseEntity>) = withContext(Dispatchers.IO) {
        expenseDao.insertAll(expenses)
        appContext?.let { SmartExpenseWidgetProvider.refreshAll(it) }
        Unit
    }
}

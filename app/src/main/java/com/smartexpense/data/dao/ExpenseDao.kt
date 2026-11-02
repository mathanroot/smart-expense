package com.smartexpense.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.smartexpense.data.entity.ExpenseEntity
import com.smartexpense.data.model.ExpenseWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Transaction
    @Query("SELECT * FROM expenses ORDER BY expenseDate DESC")
    fun getAllExpensesWithDetails(): Flow<List<ExpenseWithDetails>>

    @Transaction
    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getExpenseByIdWithDetails(id: Long): ExpenseWithDetails?

    @Transaction
    @Query("SELECT * FROM expenses WHERE expenseDate >= :startDate AND expenseDate <= :endDate ORDER BY expenseDate DESC")
    fun getExpensesBetweenDates(startDate: Long, endDate: Long): Flow<List<ExpenseWithDetails>>

    @Transaction
    @Query("SELECT * FROM expenses WHERE expenseDate >= :startDate AND expenseDate <= :endDate ORDER BY expenseDate DESC")
    suspend fun getExpensesBetweenDatesSync(startDate: Long, endDate: Long): List<ExpenseWithDetails>

    @Transaction
    @Query("SELECT * FROM expenses ORDER BY expenseDate DESC")
    suspend fun getAllExpensesSync(): List<ExpenseWithDetails>

    @Query("SELECT SUM(amount) FROM expenses WHERE expenseDate >= :startDate AND expenseDate <= :endDate")
    fun getSumBetweenDates(startDate: Long, endDate: Long): Flow<Double?>

    @Query("SELECT SUM(amount) FROM expenses WHERE expenseDate >= :startDate AND expenseDate <= :endDate")
    suspend fun getSumBetweenDatesSync(startDate: Long, endDate: Long): Double?

    @Query("SELECT SUM(amount) FROM expenses")
    suspend fun getAllTimeSumSync(): Double?

    @Query("SELECT MAX(amount) FROM expenses")
    suspend fun getHighestExpenseSync(): Double?

    @Query("SELECT COUNT(*) FROM expenses")
    suspend fun getTotalExpenseCountSync(): Int

    @Query("SELECT MIN(expenseDate) FROM expenses")
    suspend fun getEarliestExpenseDateSync(): Long?

    @Query("SELECT COUNT(*) FROM expenses WHERE categoryId = :categoryId")
    suspend fun countExpensesForCategory(categoryId: Long): Int

    @Query("UPDATE expenses SET categoryId = :newCategoryId WHERE categoryId = :oldCategoryId")
    suspend fun reassignCategory(oldCategoryId: Long, newCategoryId: Long)

    @Query("SELECT COUNT(*) FROM expenses WHERE paymentMethodId = :paymentMethodId")
    suspend fun countExpensesForPaymentMethod(paymentMethodId: Long): Int

    @Query("DELETE FROM expenses")
    suspend fun deleteAllExpenses()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<ExpenseEntity>)
}

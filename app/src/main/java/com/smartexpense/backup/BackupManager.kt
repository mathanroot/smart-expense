package com.smartexpense.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.smartexpense.core.utils.DateTimeUtils
import com.smartexpense.data.entity.CategoryEntity
import com.smartexpense.data.entity.ExpenseEntity
import com.smartexpense.data.entity.PaymentMethodEntity
import com.smartexpense.data.repository.CategoryRepository
import com.smartexpense.data.repository.ExpenseRepository
import com.smartexpense.data.repository.PaymentMethodRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.util.Locale

data class BackupMetadata(
    val appVersion: String = "1.0.0",
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val deviceModel: String = "${Build.MANUFACTURER} ${Build.MODEL}",
    val totalExpenses: Int = 0,
    val totalAmount: Double = 0.0
)

data class BackupPayload(
    val metadata: BackupMetadata,
    val categories: List<CategoryEntity>,
    val paymentMethods: List<PaymentMethodEntity>,
    val expenses: List<ExpenseEntity>
)

data class RestorePreview(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val metadata: BackupMetadata? = null,
    val newExpensesCount: Int = 0,
    val duplicateExpensesCount: Int = 0,
    val categoriesCount: Int = 0,
    val paymentMethodsCount: Int = 0
)

class BackupManager(
    private val context: Context,
    private val expenseRepository: ExpenseRepository,
    private val categoryRepository: CategoryRepository,
    private val paymentMethodRepository: PaymentMethodRepository
) {
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    suspend fun exportCsv(): File = withContext(Dispatchers.IO) {
        val expenses = expenseRepository.getAllExpensesSync()
        val backupsDir = File(context.cacheDir, "backups").apply { mkdirs() }
        val file = File(backupsDir, "smart_expense_${System.currentTimeMillis()}.csv")

        FileOutputStream(file).use { out ->
            // Write UTF-8 BOM for Microsoft Excel compatibility
            out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            val writer = out.bufferedWriter(Charsets.UTF_8)

            // Header row
            writer.write("ID,Date,Time,Amount,Currency,Reason,Category,Payment Method,Notes\n")

            // Rows
            expenses.forEach { item ->
                val dateStr = DateTimeUtils.formatDate(item.expense.expenseDate, "dd-MM-yyyy")
                val timeStr = DateTimeUtils.formatTime(item.expense.expenseDate, "hh:mm a")
                val amt = String.format(Locale.US, "%.2f", item.expense.amount)
                val reason = escapeCsv(item.expense.reason)
                val category = escapeCsv(item.category?.name ?: "Other")
                val payment = escapeCsv(item.paymentMethod?.name ?: "Other")
                val notes = escapeCsv(item.expense.notes ?: "")

                writer.write("${item.expense.id},\"$dateStr\",\"$timeStr\",$amt,INR,\"$reason\",\"$category\",\"$payment\",\"$notes\"\n")
            }
            writer.flush()
        }
        file
    }

    suspend fun exportJson(): File = withContext(Dispatchers.IO) {
        val expenses = expenseRepository.getAllExpensesSync().map { it.expense }
        val categories = categoryRepository.getAllCategoriesSync()
        val paymentMethods = paymentMethodRepository.getAllPaymentMethodsSync()

        val totalAmount = expenses.sumOf { it.amount }

        val payload = BackupPayload(
            metadata = BackupMetadata(
                totalExpenses = expenses.size,
                totalAmount = totalAmount
            ),
            categories = categories,
            paymentMethods = paymentMethods,
            expenses = expenses
        )

        val backupsDir = File(context.cacheDir, "backups").apply { mkdirs() }
        val file = File(backupsDir, "smart_expense_backup_${System.currentTimeMillis()}.json")

        file.writeText(gson.toJson(payload), Charsets.UTF_8)
        file
    }

    suspend fun previewRestore(uri: Uri): RestorePreview = withContext(Dispatchers.IO) {
        try {
            val jsonString = context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
            } ?: return@withContext RestorePreview(isValid = false, errorMessage = "Could not read backup file")

            val payload = gson.fromJson(jsonString, BackupPayload::class.java)
                ?: return@withContext RestorePreview(isValid = false, errorMessage = "Invalid backup format")

            if (payload.metadata.schemaVersion > 1) {
                return@withContext RestorePreview(
                    isValid = false,
                    errorMessage = "Backup created with a newer app version (${payload.metadata.schemaVersion}). Please update the app."
                )
            }

            val existingExpenses = expenseRepository.getAllExpensesSync()
            val existingKeys = existingExpenses.map {
                "${it.expense.amount}_${it.expense.reason.trim()}_${it.expense.expenseDate}"
            }.toSet()

            var duplicates = 0
            var newCount = 0

            payload.expenses.forEach { exp ->
                val key = "${exp.amount}_${exp.reason.trim()}_${exp.expenseDate}"
                if (existingKeys.contains(key)) {
                    duplicates++
                } else {
                    newCount++
                }
            }

            RestorePreview(
                isValid = true,
                metadata = payload.metadata,
                newExpensesCount = newCount,
                duplicateExpensesCount = duplicates,
                categoriesCount = payload.categories.size,
                paymentMethodsCount = payload.paymentMethods.size
            )
        } catch (e: Exception) {
            RestorePreview(isValid = false, errorMessage = "Failed to parse backup: ${e.message}")
        }
    }

    suspend fun executeRestore(uri: Uri, replaceAll: Boolean): Boolean = withContext(Dispatchers.IO) {
        try {
            val jsonString = context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
            } ?: return@withContext false

            val payload = gson.fromJson(jsonString, BackupPayload::class.java) ?: return@withContext false

            if (replaceAll) {
                expenseRepository.deleteAllExpenses()
            }

            // Restore / merge categories
            payload.categories.forEach { cat ->
                val existing = categoryRepository.getCategoryById(cat.id)
                if (existing == null) {
                    categoryRepository.insertCategory(cat)
                }
            }

            // Restore / merge payment methods
            payload.paymentMethods.forEach { method ->
                val existing = paymentMethodRepository.getPaymentMethodById(method.id)
                if (existing == null) {
                    paymentMethodRepository.insertPaymentMethod(method)
                }
            }

            // Restore expenses
            val existingExpenses = expenseRepository.getAllExpensesSync()
            val existingKeys = existingExpenses.map {
                "${it.expense.amount}_${it.expense.reason.trim()}_${it.expense.expenseDate}"
            }.toSet()

            val toInsert = if (replaceAll) {
                payload.expenses
            } else {
                payload.expenses.filter { exp ->
                    val key = "${exp.amount}_${exp.reason.trim()}_${exp.expenseDate}"
                    !existingKeys.contains(key)
                }
            }

            toInsert.forEach { exp ->
                expenseRepository.insertExpense(exp.copy(id = 0)) // Auto-generate clean IDs
            }

            true
        } catch (e: Exception) {
            false
        }
    }

    fun shareFile(file: File, mimeType: String, subject: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Export").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun escapeCsv(value: String): String {
        return value.replace("\"", "\"\"")
    }
}

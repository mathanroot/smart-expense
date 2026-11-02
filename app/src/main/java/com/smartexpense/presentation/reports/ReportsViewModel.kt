package com.smartexpense.presentation.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartexpense.backup.BackupManager
import com.smartexpense.core.utils.DateTimeUtils
import com.smartexpense.data.model.CategorySpending
import com.smartexpense.data.model.ExpenseWithDetails
import com.smartexpense.data.repository.ExpenseRepository
import com.smartexpense.pdf.ExpensePdfGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

enum class ReportPeriod(val title: String) {
    TODAY("Today's Report"),
    YESTERDAY("Yesterday's Report"),
    THIS_WEEK("Weekly Report"),
    THIS_MONTH("Monthly Report"),
    THIS_YEAR("Yearly Report"),
    ALL_TIME("All-Time Report")
}

data class ReportsUiState(
    val selectedPeriod: ReportPeriod = ReportPeriod.THIS_MONTH,
    val previewExpenses: List<ExpenseWithDetails> = emptyList(),
    val previewCategorySummary: List<CategorySpending> = emptyList(),
    val totalAmount: Double = 0.0,
    val transactionCount: Int = 0,
    val isGenerating: Boolean = false,
    val generatedPdfFile: File? = null,
    val message: String? = null
)

class ReportsViewModel(
    private val expenseRepository: ExpenseRepository,
    private val pdfGenerator: ExpensePdfGenerator,
    private val backupManager: BackupManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportsUiState())
    val uiState: StateFlow<ReportsUiState> = _uiState.asStateFlow()

    init {
        loadPeriodData(ReportPeriod.THIS_MONTH)
    }

    fun selectPeriod(period: ReportPeriod) {
        _uiState.value = _uiState.value.copy(selectedPeriod = period)
        loadPeriodData(period)
    }

    private fun loadPeriodData(period: ReportPeriod) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val (start, end) = when (period) {
                ReportPeriod.TODAY -> DateTimeUtils.getStartOfDay(now) to DateTimeUtils.getEndOfDay(now)
                ReportPeriod.YESTERDAY -> DateTimeUtils.getStartOfYesterday() to DateTimeUtils.getEndOfYesterday()
                ReportPeriod.THIS_WEEK -> DateTimeUtils.getStartOfWeek() to DateTimeUtils.getEndOfDay(now)
                ReportPeriod.THIS_MONTH -> DateTimeUtils.getStartOfMonth() to DateTimeUtils.getEndOfDay(now)
                ReportPeriod.THIS_YEAR -> DateTimeUtils.getStartOfYear() to DateTimeUtils.getEndOfDay(now)
                ReportPeriod.ALL_TIME -> 0L to Long.MAX_VALUE
            }

            val expenses = expenseRepository.getExpensesBetweenSync(start, end)
            val catSummary = expenseRepository.getCategorySpending(start, end)
            val total = expenses.sumOf { it.expense.amount }

            _uiState.value = _uiState.value.copy(
                previewExpenses = expenses,
                previewCategorySummary = catSummary,
                totalAmount = total,
                transactionCount = expenses.size
            )
        }
    }

    fun generateAndSharePdf() {
        val state = _uiState.value
        if (state.previewExpenses.isEmpty()) {
            _uiState.value = state.copy(message = "No transactions found in this period to export")
            return
        }

        _uiState.value = state.copy(isGenerating = true, message = null)

        viewModelScope.launch {
            try {
                val dateLabel = state.selectedPeriod.title
                val file = pdfGenerator.generateReportPdf(
                    reportTitle = state.selectedPeriod.title,
                    dateRangeLabel = dateLabel,
                    expenses = state.previewExpenses,
                    categorySummary = state.previewCategorySummary
                )

                _uiState.value = _uiState.value.copy(
                    isGenerating = false,
                    generatedPdfFile = file
                )

                pdfGenerator.sharePdf(file)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isGenerating = false,
                    message = "Failed to generate PDF: ${e.message}"
                )
            }
        }
    }

    fun exportCsv() {
        viewModelScope.launch {
            try {
                val file = backupManager.exportCsv()
                backupManager.shareFile(file, "text/csv", "Smart Expense CSV Export")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(message = "CSV export failed: ${e.message}")
            }
        }
    }

    fun clearMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    class Factory(
        private val expenseRepository: ExpenseRepository,
        private val pdfGenerator: ExpensePdfGenerator,
        private val backupManager: BackupManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReportsViewModel(expenseRepository, pdfGenerator, backupManager) as T
        }
    }
}

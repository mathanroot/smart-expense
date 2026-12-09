package com.smartexpense.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartexpense.core.datastore.PreferencesManager
import com.smartexpense.core.utils.DateFilter
import com.smartexpense.data.model.CategorySpending
import com.smartexpense.data.model.DailySpending
import com.smartexpense.data.model.FinancialSummary
import com.smartexpense.data.model.PaymentMethodSpending
import com.smartexpense.data.repository.ExpenseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class DashboardUiState(
    val summary: FinancialSummary = FinancialSummary(),
    val filteredSummary: FinancialSummary = FinancialSummary(),
    val dailySpending: List<DailySpending> = emptyList(),
    val filteredDailySpending: List<DailySpending> = emptyList(),
    val weeklySpending: List<DailySpending> = emptyList(),
    val categorySpending: List<CategorySpending> = emptyList(),
    val paymentMethodSpending: List<PaymentMethodSpending> = emptyList(),
    val selectedFilter: DateFilter = DateFilter.AllTime,
    val currencySymbol: String = "₹",
    val isLoading: Boolean = true
)

class DashboardViewModel(
    private val expenseRepository: ExpenseRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        observeExpenses()
        observePreferences()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesManager.currencySymbolFlow.collectLatest { symbol ->
                _uiState.value = _uiState.value.copy(currencySymbol = symbol)
            }
        }
    }

    fun observeExpenses() {
        viewModelScope.launch {
            // Reactive re-calculation whenever any transaction is inserted, updated, or deleted
            expenseRepository.getAllExpenses().collectLatest {
                loadMetrics()
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            loadMetrics()
        }
    }

    fun onDateFilterChanged(filter: DateFilter) {
        _uiState.value = _uiState.value.copy(selectedFilter = filter)
        viewModelScope.launch {
            loadMetrics()
        }
    }

    private suspend fun loadMetrics() {
        val currentFilter = _uiState.value.selectedFilter
        val range = currentFilter.toMillisRange()

        val summary = expenseRepository.getFinancialSummary()
        val daily = expenseRepository.getDailySpending(7)
        val weekly = expenseRepository.getWeeklySpending(4)

        if (range == null) {
            val categories = expenseRepository.getCategorySpending()
            val paymentMethods = expenseRepository.getPaymentMethodSpending()

            _uiState.value = _uiState.value.copy(
                summary = summary,
                dailySpending = daily,
                weeklySpending = weekly,
                categorySpending = categories,
                paymentMethodSpending = paymentMethods,
                isLoading = false
            )
        } else {
            val (start, end) = range
            val filteredSummary = expenseRepository.getFilteredSummary(start, end)
            val filteredDaily = expenseRepository.getDailySpendingBetween(start, end)
            val categories = expenseRepository.getCategorySpending(start, end)
            val paymentMethods = expenseRepository.getPaymentMethodSpending(start, end)

            _uiState.value = _uiState.value.copy(
                summary = summary,
                filteredSummary = filteredSummary,
                dailySpending = daily,
                filteredDailySpending = filteredDaily,
                weeklySpending = weekly,
                categorySpending = categories,
                paymentMethodSpending = paymentMethods,
                isLoading = false
            )
        }
    }

    class Factory(
        private val expenseRepository: ExpenseRepository,
        private val preferencesManager: PreferencesManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(expenseRepository, preferencesManager) as T
        }
    }
}

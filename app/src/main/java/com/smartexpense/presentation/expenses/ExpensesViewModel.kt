package com.smartexpense.presentation.expenses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartexpense.core.datastore.PreferencesManager
import com.smartexpense.core.utils.DateFilter
import com.smartexpense.data.entity.CategoryEntity
import com.smartexpense.data.entity.ExpenseEntity
import com.smartexpense.data.entity.PaymentMethodEntity
import com.smartexpense.data.model.ExpenseWithDetails
import com.smartexpense.data.repository.CategoryRepository
import com.smartexpense.data.repository.ExpenseRepository
import com.smartexpense.data.repository.PaymentMethodRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

enum class SortOrder {
    NEWEST_FIRST,
    OLDEST_FIRST,
    HIGHEST_FIRST,
    LOWEST_FIRST
}

data class ExpensesUiState(
    val allExpenses: List<ExpenseWithDetails> = emptyList(),
    val filteredExpenses: List<ExpenseWithDetails> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val paymentMethods: List<PaymentMethodEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedCategoryId: Long? = null,
    val selectedPaymentMethodId: Long? = null,
    val startDate: Long? = null,
    val endDate: Long? = null,
    val selectedDateFilter: DateFilter = DateFilter.AllTime,
    val filteredTotalAmount: Double = 0.0,
    val sortOrder: SortOrder = SortOrder.NEWEST_FIRST,
    val expenseToEdit: ExpenseWithDetails? = null,
    val expenseToDelete: ExpenseWithDetails? = null,
    val currencySymbol: String = "₹",
    val isLoading: Boolean = true
)

class ExpensesViewModel(
    private val expenseRepository: ExpenseRepository,
    private val categoryRepository: CategoryRepository,
    private val paymentMethodRepository: PaymentMethodRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExpensesUiState())
    val uiState: StateFlow<ExpensesUiState> = _uiState.asStateFlow()

    init {
        loadMetadata()
        observeExpenses()
        observePreferences()
    }

    private fun loadMetadata() {
        viewModelScope.launch {
            val categories = categoryRepository.getAllCategoriesSync()
            val paymentMethods = paymentMethodRepository.getAllPaymentMethodsSync()
            _uiState.value = _uiState.value.copy(
                categories = categories,
                paymentMethods = paymentMethods
            )
        }
    }

    private fun observeExpenses() {
        viewModelScope.launch {
            expenseRepository.getAllExpenses().collectLatest { list ->
                _uiState.value = _uiState.value.copy(
                    allExpenses = list,
                    isLoading = false
                )
                applyFiltersAndSorting()
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesManager.currencySymbolFlow.collectLatest { symbol ->
                _uiState.value = _uiState.value.copy(currencySymbol = symbol)
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        applyFiltersAndSorting()
    }

    fun onCategoryFilterChanged(categoryId: Long?) {
        _uiState.value = _uiState.value.copy(selectedCategoryId = categoryId)
        applyFiltersAndSorting()
    }

    fun onPaymentMethodFilterChanged(methodId: Long?) {
        _uiState.value = _uiState.value.copy(selectedPaymentMethodId = methodId)
        applyFiltersAndSorting()
    }

    fun onDateRangeFilterChanged(start: Long?, end: Long?) {
        _uiState.value = _uiState.value.copy(startDate = start, endDate = end)
        applyFiltersAndSorting()
    }

    fun onDateFilterChanged(filter: DateFilter) {
        val range = filter.toMillisRange()
        _uiState.value = _uiState.value.copy(
            selectedDateFilter = filter,
            startDate = range?.first,
            endDate = range?.second
        )
        applyFiltersAndSorting()
    }

    fun onSortOrderChanged(order: SortOrder) {
        _uiState.value = _uiState.value.copy(sortOrder = order)
        applyFiltersAndSorting()
    }

    fun clearFilters() {
        _uiState.value = _uiState.value.copy(
            searchQuery = "",
            selectedCategoryId = null,
            selectedPaymentMethodId = null,
            startDate = null,
            endDate = null,
            selectedDateFilter = DateFilter.AllTime,
            sortOrder = SortOrder.NEWEST_FIRST
        )
        applyFiltersAndSorting()
    }

    private fun applyFiltersAndSorting() {
        val state = _uiState.value
        var result = state.allExpenses

        // Filter by search query
        if (state.searchQuery.isNotBlank()) {
            val query = state.searchQuery.trim().lowercase()
            result = result.filter { item ->
                item.expense.reason.lowercase().contains(query) ||
                        (item.expense.notes?.lowercase()?.contains(query) == true) ||
                        (item.category?.name?.lowercase()?.contains(query) == true) ||
                        item.expense.amount.toString().contains(query)
            }
        }

        // Filter by category
        if (state.selectedCategoryId != null) {
            result = result.filter { it.expense.categoryId == state.selectedCategoryId }
        }

        // Filter by payment method
        if (state.selectedPaymentMethodId != null) {
            result = result.filter { it.expense.paymentMethodId == state.selectedPaymentMethodId }
        }

        // Filter by date range
        if (state.startDate != null) {
            result = result.filter { it.expense.expenseDate >= state.startDate }
        }
        if (state.endDate != null) {
            result = result.filter { it.expense.expenseDate <= state.endDate }
        }

        // Sort
        result = when (state.sortOrder) {
            SortOrder.NEWEST_FIRST -> result.sortedByDescending { it.expense.expenseDate }
            SortOrder.OLDEST_FIRST -> result.sortedBy { it.expense.expenseDate }
            SortOrder.HIGHEST_FIRST -> result.sortedByDescending { it.expense.amount }
            SortOrder.LOWEST_FIRST -> result.sortedBy { it.expense.amount }
        }

        val total = result.sumOf { it.expense.amount }
        _uiState.value = state.copy(
            filteredExpenses = result,
            filteredTotalAmount = total
        )
    }

    fun onEditExpenseClicked(expense: ExpenseWithDetails) {
        _uiState.value = _uiState.value.copy(expenseToEdit = expense)
    }

    fun onDismissEditDialog() {
        _uiState.value = _uiState.value.copy(expenseToEdit = null)
    }

    fun updateExpense(updated: ExpenseEntity) {
        viewModelScope.launch {
            expenseRepository.updateExpense(updated)
            _uiState.value = _uiState.value.copy(expenseToEdit = null)
        }
    }

    fun onDeleteExpenseClicked(expense: ExpenseWithDetails) {
        _uiState.value = _uiState.value.copy(expenseToDelete = expense)
    }

    fun onDismissDeleteDialog() {
        _uiState.value = _uiState.value.copy(expenseToDelete = null)
    }

    fun confirmDeleteExpense() {
        val toDelete = _uiState.value.expenseToDelete ?: return
        viewModelScope.launch {
            expenseRepository.deleteExpense(toDelete.expense)
            _uiState.value = _uiState.value.copy(expenseToDelete = null)
        }
    }

    class Factory(
        private val expenseRepository: ExpenseRepository,
        private val categoryRepository: CategoryRepository,
        private val paymentMethodRepository: PaymentMethodRepository,
        private val preferencesManager: PreferencesManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExpensesViewModel(
                expenseRepository,
                categoryRepository,
                paymentMethodRepository,
                preferencesManager
            ) as T
        }
    }
}

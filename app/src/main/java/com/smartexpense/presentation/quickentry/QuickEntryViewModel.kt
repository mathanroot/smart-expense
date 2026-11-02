package com.smartexpense.presentation.quickentry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartexpense.core.datastore.PreferencesManager
import com.smartexpense.data.entity.CategoryEntity
import com.smartexpense.data.entity.ExpenseEntity
import com.smartexpense.data.entity.PaymentMethodEntity
import com.smartexpense.data.repository.CategoryRepository
import com.smartexpense.data.repository.ExpenseRepository
import com.smartexpense.data.repository.PaymentMethodRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class QuickEntryUiState(
    val amount: String = "",
    val reason: String = "",
    val notes: String = "",
    val selectedCategory: CategoryEntity? = null,
    val selectedPaymentMethod: PaymentMethodEntity? = null,
    val categories: List<CategoryEntity> = emptyList(),
    val paymentMethods: List<PaymentMethodEntity> = emptyList(),
    val isSaving: Boolean = false,
    val isSavedSuccess: Boolean = false,
    val isAmountPrefilled: Boolean = false,
    val errorMessage: String? = null
)

class QuickEntryViewModel(
    private val expenseRepository: ExpenseRepository,
    private val categoryRepository: CategoryRepository,
    private val paymentMethodRepository: PaymentMethodRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuickEntryUiState())
    val uiState: StateFlow<QuickEntryUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun initFromIntent(prefilledAmount: Double?, prefilledReason: String?, prefilledPayment: String?) {
        viewModelScope.launch {
            val categories = categoryRepository.getAllCategoriesSync()
            val paymentMethods = paymentMethodRepository.getAllPaymentMethodsSync()

            val lastCategoryId = preferencesManager.lastUsedCategoryIdFlow.first()
            val initialCategory = categories.find { it.id == lastCategoryId }
                ?: categories.firstOrNull { it.isDefault }
                ?: categories.firstOrNull()

            val matchedMethod = if (!prefilledPayment.isNullOrBlank()) {
                paymentMethods.find { it.name.equals(prefilledPayment, ignoreCase = true) }
            } else null

            val initialMethod = matchedMethod
                ?: paymentMethods.find { it.id == preferencesManager.lastUsedPaymentMethodIdFlow.first() }
                ?: paymentMethods.firstOrNull { it.isDefault }
                ?: paymentMethods.firstOrNull()

            val amountStr = if (prefilledAmount != null && prefilledAmount > 0.0) {
                if (prefilledAmount % 1.0 == 0.0) {
                    prefilledAmount.toLong().toString()
                } else {
                    String.format(java.util.Locale.US, "%.2f", prefilledAmount)
                }
            } else ""

            _uiState.value = _uiState.value.copy(
                amount = amountStr,
                reason = prefilledReason ?: "",
                selectedCategory = initialCategory,
                selectedPaymentMethod = initialMethod,
                categories = categories,
                paymentMethods = paymentMethods,
                isAmountPrefilled = amountStr.isNotEmpty()
            )
        }
    }

    private fun loadData() {
        viewModelScope.launch {
            val categories = categoryRepository.getAllCategoriesSync()
            val paymentMethods = paymentMethodRepository.getAllPaymentMethodsSync()

            val lastCategoryId = preferencesManager.lastUsedCategoryIdFlow.first()
            val lastMethodId = preferencesManager.lastUsedPaymentMethodIdFlow.first()

            val initialCategory = categories.find { it.id == lastCategoryId }
                ?: categories.firstOrNull { it.isDefault }
                ?: categories.firstOrNull()

            val initialMethod = paymentMethods.find { it.id == lastMethodId }
                ?: paymentMethods.firstOrNull { it.isDefault }
                ?: paymentMethods.firstOrNull()

            _uiState.value = _uiState.value.copy(
                categories = categories,
                paymentMethods = paymentMethods,
                selectedCategory = initialCategory,
                selectedPaymentMethod = initialMethod
            )
        }
    }

    fun onAmountChanged(amount: String) {
        // Allow only valid decimal numbers with max 2 decimal places
        if (amount.isEmpty() || amount.matches(Regex("^\\d*(\\.\\d{0,2})?$"))) {
            _uiState.value = _uiState.value.copy(amount = amount, errorMessage = null)
        }
    }

    fun onReasonChanged(reason: String) {
        _uiState.value = _uiState.value.copy(reason = reason, errorMessage = null)
    }

    fun onNotesChanged(notes: String) {
        _uiState.value = _uiState.value.copy(notes = notes)
    }

    fun onCategorySelected(category: CategoryEntity) {
        _uiState.value = _uiState.value.copy(selectedCategory = category)
    }

    fun onPaymentMethodSelected(method: PaymentMethodEntity) {
        _uiState.value = _uiState.value.copy(selectedPaymentMethod = method)
    }

    fun saveExpense(onSuccess: () -> Unit) {
        val state = _uiState.value
        if (state.isSaving || state.isSavedSuccess) return

        val parsedAmount = state.amount.toDoubleOrNull()
        if (parsedAmount == null || parsedAmount <= 0.0) {
            _uiState.value = state.copy(errorMessage = "Please enter a valid amount")
            return
        }

        val trimmedReason = state.reason.trim()
        if (trimmedReason.isEmpty()) {
            _uiState.value = state.copy(errorMessage = "Please enter what you spent on")
            return
        }

        val categoryId = state.selectedCategory?.id ?: 1L
        val methodId = state.selectedPaymentMethod?.id ?: 1L

        _uiState.value = state.copy(isSaving = true, errorMessage = null)

        viewModelScope.launch {
            try {
                val expense = ExpenseEntity(
                    amount = parsedAmount,
                    reason = trimmedReason,
                    categoryId = categoryId,
                    paymentMethodId = methodId,
                    notes = state.notes.trim().ifEmpty { null },
                    expenseDate = System.currentTimeMillis()
                )

                expenseRepository.insertExpense(expense)

                // Remember last used category and payment method
                preferencesManager.setLastUsedCategory(categoryId)
                preferencesManager.setLastUsedPaymentMethod(methodId)

                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    isSavedSuccess = true
                )
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    errorMessage = e.message ?: "Failed to save expense"
                )
            }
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
            return QuickEntryViewModel(
                expenseRepository,
                categoryRepository,
                paymentMethodRepository,
                preferencesManager
            ) as T
        }
    }
}

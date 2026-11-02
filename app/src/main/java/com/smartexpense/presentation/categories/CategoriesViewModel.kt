package com.smartexpense.presentation.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartexpense.data.entity.CategoryEntity
import com.smartexpense.data.model.CategorySpending
import com.smartexpense.data.repository.CategoryRepository
import com.smartexpense.data.repository.ExpenseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class CategoriesUiState(
    val categories: List<CategoryEntity> = emptyList(),
    val categorySpendings: Map<Long, Double> = emptyMap(),
    val showAddDialog: Boolean = false,
    val categoryToEdit: CategoryEntity? = null,
    val categoryToDelete: CategoryEntity? = null,
    val deleteErrorMessage: String? = null,
    val isLoading: Boolean = true
)

class CategoriesViewModel(
    private val categoryRepository: CategoryRepository,
    private val expenseRepository: ExpenseRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CategoriesUiState())
    val uiState: StateFlow<CategoriesUiState> = _uiState.asStateFlow()

    init {
        observeCategories()
    }

    private fun observeCategories() {
        viewModelScope.launch {
            categoryRepository.getAllCategories().collectLatest { list ->
                val spendings = expenseRepository.getCategorySpending().associate { it.categoryId to it.amount }
                _uiState.value = _uiState.value.copy(
                    categories = list,
                    categorySpendings = spendings,
                    isLoading = false
                )
            }
        }
    }

    fun onAddCategoryClicked() {
        _uiState.value = _uiState.value.copy(showAddDialog = true)
    }

    fun onDismissAddDialog() {
        _uiState.value = _uiState.value.copy(showAddDialog = false, categoryToEdit = null)
    }

    fun saveCategory(name: String, color: String, icon: String) {
        viewModelScope.launch {
            val toEdit = _uiState.value.categoryToEdit
            if (toEdit != null) {
                categoryRepository.updateCategory(toEdit.copy(name = name, color = color, icon = icon))
            } else {
                val newCat = CategoryEntity(name = name, color = color, icon = icon, isDefault = false)
                categoryRepository.insertCategory(newCat)
            }
            onDismissAddDialog()
        }
    }

    fun onEditCategory(category: CategoryEntity) {
        _uiState.value = _uiState.value.copy(categoryToEdit = category, showAddDialog = true)
    }

    fun onDeleteCategoryClicked(category: CategoryEntity) {
        viewModelScope.launch {
            val count = expenseRepository.countExpensesForCategory(category.id)
            if (count > 0) {
                _uiState.value = _uiState.value.copy(
                    categoryToDelete = category,
                    deleteErrorMessage = "Cannot delete '${category.name}' because $count transactions depend on it. Please reassign transactions first or edit its name."
                )
            } else {
                _uiState.value = _uiState.value.copy(categoryToDelete = category, deleteErrorMessage = null)
            }
        }
    }

    fun onDismissDeleteDialog() {
        _uiState.value = _uiState.value.copy(categoryToDelete = null, deleteErrorMessage = null)
    }

    fun confirmDeleteCategory() {
        val cat = _uiState.value.categoryToDelete ?: return
        viewModelScope.launch {
            categoryRepository.deleteCategory(cat)
            onDismissDeleteDialog()
        }
    }

    class Factory(
        private val categoryRepository: CategoryRepository,
        private val expenseRepository: ExpenseRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CategoriesViewModel(categoryRepository, expenseRepository) as T
        }
    }
}

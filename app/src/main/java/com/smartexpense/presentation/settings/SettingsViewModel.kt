package com.smartexpense.presentation.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartexpense.backup.BackupManager
import com.smartexpense.backup.RestorePreview
import com.smartexpense.core.datastore.PreferencesManager
import com.smartexpense.data.repository.ExpenseRepository
import com.smartexpense.integration.backtap.BackTapCompatibility
import com.smartexpense.integration.backtap.BackTapIntegration
import com.smartexpense.integration.dynamicbutton.DynamicButtonConfig
import com.smartexpense.integration.dynamicbutton.DynamicButtonIntegration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class SettingsUiState(
    val currencySymbol: String = "₹",
    val theme: String = "SYSTEM",
    val rememberLastUsed: Boolean = true,
    val autoCloseQuickEntry: Boolean = true,
    val backTapCompatibility: BackTapCompatibility? = null,
    val dynamicButtonConfig: DynamicButtonConfig? = null,
    val restorePreview: RestorePreview? = null,
    val pendingRestoreUri: Uri? = null,
    val isBackingUp: Boolean = false,
    val showClearDataDialog: Boolean = false,
    val message: String? = null
)

class SettingsViewModel(
    private val context: Context,
    private val preferencesManager: PreferencesManager,
    private val expenseRepository: ExpenseRepository,
    private val backupManager: BackupManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        observePreferences()
        loadHardwareConfigs()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesManager.currencySymbolFlow.collectLatest { symbol ->
                _uiState.value = _uiState.value.copy(currencySymbol = symbol)
            }
        }
        viewModelScope.launch {
            preferencesManager.themeFlow.collectLatest { theme ->
                _uiState.value = _uiState.value.copy(theme = theme)
            }
        }
        viewModelScope.launch {
            preferencesManager.rememberLastUsedFlow.collectLatest { remember ->
                _uiState.value = _uiState.value.copy(rememberLastUsed = remember)
            }
        }
        viewModelScope.launch {
            preferencesManager.autoCloseQuickEntryFlow.collectLatest { autoClose ->
                _uiState.value = _uiState.value.copy(autoCloseQuickEntry = autoClose)
            }
        }
    }

    private fun loadHardwareConfigs() {
        val backTap = BackTapIntegration.checkCompatibility(context)
        val dynamicButton = DynamicButtonIntegration.getConfig()
        _uiState.value = _uiState.value.copy(
            backTapCompatibility = backTap,
            dynamicButtonConfig = dynamicButton
        )
    }

    fun setRememberLastUsed(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setRememberLastUsed(enabled)
        }
    }

    fun setAutoCloseQuickEntry(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setAutoCloseQuickEntry(enabled)
        }
    }

    fun setTheme(theme: String) {
        viewModelScope.launch {
            preferencesManager.setTheme(theme)
        }
    }

    fun testDynamicButtonLaunch() {
        DynamicButtonIntegration.launchQuickEntryTest(context)
    }

    fun testSmsSimulation(sampleText: String) {
        val parsed = com.smartexpense.integration.sms.SmsDebitParser.parse(sampleText)
        if (parsed != null) {
            val intent = android.content.Intent(context, com.smartexpense.presentation.quickentry.QuickEntryActivity::class.java).apply {
                flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(com.smartexpense.integration.sms.SmsReceiver.EXTRA_PREFILLED_AMOUNT, parsed.amount)
                putExtra(com.smartexpense.integration.sms.SmsReceiver.EXTRA_PREFILLED_REASON, parsed.merchant ?: "")
                putExtra(com.smartexpense.integration.sms.SmsReceiver.EXTRA_PREFILLED_PAYMENT, parsed.paymentMethodName)
            }
            context.startActivity(intent)
        } else {
            _uiState.value = _uiState.value.copy(
                message = "Could not detect debit amount in sample message. Make sure it contains 'debited by Rs...' or 'paid Rs...'"
            )
        }
    }

    fun exportJsonBackup() {
        _uiState.value = _uiState.value.copy(isBackingUp = true)
        viewModelScope.launch {
            try {
                val file = backupManager.exportJson()
                _uiState.value = _uiState.value.copy(isBackingUp = false)
                backupManager.shareFile(file, "application/json", "Smart Expense JSON Backup")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isBackingUp = false,
                    message = "Backup failed: ${e.message}"
                )
            }
        }
    }

    fun onRestoreFileSelected(uri: Uri) {
        viewModelScope.launch {
            val preview = backupManager.previewRestore(uri)
            _uiState.value = _uiState.value.copy(
                restorePreview = preview,
                pendingRestoreUri = uri
            )
        }
    }

    fun confirmRestore(replaceAll: Boolean) {
        val uri = _uiState.value.pendingRestoreUri ?: return
        viewModelScope.launch {
            val success = backupManager.executeRestore(uri, replaceAll)
            _uiState.value = _uiState.value.copy(
                restorePreview = null,
                pendingRestoreUri = null,
                message = if (success) "Backup restored successfully!" else "Failed to restore backup"
            )
        }
    }

    fun dismissRestoreDialog() {
        _uiState.value = _uiState.value.copy(
            restorePreview = null,
            pendingRestoreUri = null
        )
    }

    fun showClearDataConfirmation() {
        _uiState.value = _uiState.value.copy(showClearDataDialog = true)
    }

    fun dismissClearDataDialog() {
        _uiState.value = _uiState.value.copy(showClearDataDialog = false)
    }

    fun clearAllData() {
        viewModelScope.launch {
            expenseRepository.deleteAllExpenses()
            _uiState.value = _uiState.value.copy(
                showClearDataDialog = false,
                message = "All expense records deleted"
            )
        }
    }

    fun clearMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    class Factory(
        private val context: Context,
        private val preferencesManager: PreferencesManager,
        private val expenseRepository: ExpenseRepository,
        private val backupManager: BackupManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                context,
                preferencesManager,
                expenseRepository,
                backupManager
            ) as T
        }
    }
}

package com.smartexpense.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_expense_prefs")

class PreferencesManager(private val context: Context) {

    companion object {
        val KEY_CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val KEY_DEFAULT_CATEGORY_ID = longPreferencesKey("default_category_id")
        val KEY_DEFAULT_PAYMENT_METHOD_ID = longPreferencesKey("default_payment_method_id")
        val KEY_LAST_USED_CATEGORY_ID = longPreferencesKey("last_used_category_id")
        val KEY_LAST_USED_PAYMENT_METHOD_ID = longPreferencesKey("last_used_payment_method_id")
        val KEY_REMEMBER_LAST_USED = booleanPreferencesKey("remember_last_used")
        val KEY_AUTO_CLOSE_QUICK_ENTRY = booleanPreferencesKey("auto_close_quick_entry")
        val KEY_THEME = stringPreferencesKey("app_theme")
        val KEY_DATE_FORMAT = stringPreferencesKey("date_format")
        val KEY_LAST_DETECTION_LOG = stringPreferencesKey("last_detection_log")
    }

    val currencySymbolFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_CURRENCY_SYMBOL] ?: "₹"
    }

    val defaultCategoryIdFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_DEFAULT_CATEGORY_ID] ?: 1L
    }

    val defaultPaymentMethodIdFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_DEFAULT_PAYMENT_METHOD_ID] ?: 1L
    }

    val lastUsedCategoryIdFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_USED_CATEGORY_ID] ?: 1L
    }

    val lastUsedPaymentMethodIdFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_USED_PAYMENT_METHOD_ID] ?: 1L
    }

    val rememberLastUsedFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_REMEMBER_LAST_USED] ?: true
    }

    val autoCloseQuickEntryFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_AUTO_CLOSE_QUICK_ENTRY] ?: true
    }

    val themeFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_THEME] ?: "SYSTEM"
    }

    val lastDetectionLogFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_DETECTION_LOG] ?: "No SMS or payment notification processed yet."
    }

    suspend fun setCurrencySymbol(symbol: String) {
        context.dataStore.edit { it[KEY_CURRENCY_SYMBOL] = symbol }
    }

    suspend fun setLastUsedCategory(categoryId: Long) {
        context.dataStore.edit { it[KEY_LAST_USED_CATEGORY_ID] = categoryId }
    }

    suspend fun setLastUsedPaymentMethod(methodId: Long) {
        context.dataStore.edit { it[KEY_LAST_USED_PAYMENT_METHOD_ID] = methodId }
    }

    suspend fun setRememberLastUsed(enabled: Boolean) {
        context.dataStore.edit { it[KEY_REMEMBER_LAST_USED] = enabled }
    }

    suspend fun setAutoCloseQuickEntry(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_CLOSE_QUICK_ENTRY] = enabled }
    }

    suspend fun setTheme(theme: String) {
        context.dataStore.edit { it[KEY_THEME] = theme }
    }

    suspend fun setLastDetectionLog(log: String) {
        context.dataStore.edit { it[KEY_LAST_DETECTION_LOG] = log }
    }
}

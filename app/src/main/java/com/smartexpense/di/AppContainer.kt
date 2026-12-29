package com.smartexpense.di

import android.content.Context
import com.smartexpense.backup.BackupManager
import com.smartexpense.core.database.ExpenseDatabase
import com.smartexpense.core.datastore.PreferencesManager
import com.smartexpense.data.repository.CategoryRepository
import com.smartexpense.data.repository.CategoryRepositoryImpl
import com.smartexpense.data.repository.ExpenseRepository
import com.smartexpense.data.repository.ExpenseRepositoryImpl
import com.smartexpense.data.repository.PaymentMethodRepository
import com.smartexpense.data.repository.PaymentMethodRepositoryImpl
import com.smartexpense.pdf.ExpensePdfGenerator

class AppContainer(private val context: Context) {

    val database: ExpenseDatabase by lazy {
        ExpenseDatabase.getInstance(context)
    }

    val preferencesManager: PreferencesManager by lazy {
        PreferencesManager(context)
    }

    val expenseRepository: ExpenseRepository by lazy {
        ExpenseRepositoryImpl(database.expenseDao(), context.applicationContext)
    }

    val categoryRepository: CategoryRepository by lazy {
        CategoryRepositoryImpl(database.categoryDao())
    }

    val paymentMethodRepository: PaymentMethodRepository by lazy {
        PaymentMethodRepositoryImpl(database.paymentMethodDao())
    }

    val pdfGenerator: ExpensePdfGenerator by lazy {
        ExpensePdfGenerator(context)
    }

    val backupManager: BackupManager by lazy {
        BackupManager(
            context = context,
            expenseRepository = expenseRepository,
            categoryRepository = categoryRepository,
            paymentMethodRepository = paymentMethodRepository
        )
    }
}

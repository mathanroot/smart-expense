package com.smartexpense

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.navigation.compose.rememberNavController
import com.smartexpense.presentation.categories.CategoriesViewModel
import com.smartexpense.presentation.dashboard.DashboardViewModel
import com.smartexpense.presentation.expenses.ExpensesViewModel
import com.smartexpense.presentation.navigation.AppNavigation
import com.smartexpense.presentation.quickentry.QuickEntryActivity
import com.smartexpense.presentation.reports.ReportsViewModel
import com.smartexpense.presentation.settings.SettingsViewModel
import com.smartexpense.ui.theme.SmartExpenseTheme

class MainActivity : ComponentActivity() {

    private val appContainer by lazy {
        (application as SmartExpenseApp).container
    }

    private val dashboardViewModel: DashboardViewModel by viewModels {
        DashboardViewModel.Factory(
            expenseRepository = appContainer.expenseRepository,
            preferencesManager = appContainer.preferencesManager
        )
    }

    private val expensesViewModel: ExpensesViewModel by viewModels {
        ExpensesViewModel.Factory(
            expenseRepository = appContainer.expenseRepository,
            categoryRepository = appContainer.categoryRepository,
            paymentMethodRepository = appContainer.paymentMethodRepository,
            preferencesManager = appContainer.preferencesManager
        )
    }

    private val reportsViewModel: ReportsViewModel by viewModels {
        ReportsViewModel.Factory(
            expenseRepository = appContainer.expenseRepository,
            pdfGenerator = appContainer.pdfGenerator,
            backupManager = appContainer.backupManager
        )
    }

    private val settingsViewModel: SettingsViewModel by viewModels {
        SettingsViewModel.Factory(
            context = this,
            preferencesManager = appContainer.preferencesManager,
            expenseRepository = appContainer.expenseRepository,
            backupManager = appContainer.backupManager
        )
    }

    private val categoriesViewModel: CategoriesViewModel by viewModels {
        CategoriesViewModel.Factory(
            categoryRepository = appContainer.categoryRepository,
            expenseRepository = appContainer.expenseRepository
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SmartExpenseTheme(darkTheme = true) {
                val navController = rememberNavController()
                AppNavigation(
                    navController = navController,
                    dashboardViewModel = dashboardViewModel,
                    expensesViewModel = expensesViewModel,
                    reportsViewModel = reportsViewModel,
                    settingsViewModel = settingsViewModel,
                    categoriesViewModel = categoriesViewModel,
                    onLaunchQuickEntry = {
                        val intent = Intent(this, QuickEntryActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        startActivity(intent)
                    }
                )
            }
        }
    }
}

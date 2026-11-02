package com.smartexpense.presentation.quickentry

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.smartexpense.SmartExpenseApp
import com.smartexpense.ui.theme.SmartExpenseTheme

class QuickEntryActivity : ComponentActivity() {

    private val viewModel: QuickEntryViewModel by viewModels {
        val app = application as SmartExpenseApp
        QuickEntryViewModel.Factory(
            expenseRepository = app.container.expenseRepository,
            categoryRepository = app.container.categoryRepository,
            paymentMethodRepository = app.container.paymentMethodRepository,
            preferencesManager = app.container.preferencesManager
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Make window translucent with dimmed background
        window.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.55f)
        }

        setContent {
            SmartExpenseTheme(darkTheme = true) {
                QuickExpenseOverlay(
                    viewModel = viewModel,
                    onDismiss = {
                        finish()
                        overridePendingTransition(0, android.R.anim.fade_out)
                    }
                )
            }
        }
    }

    override fun finish() {
        super.finish()
        overridePendingTransition(0, android.R.anim.fade_out)
    }
}

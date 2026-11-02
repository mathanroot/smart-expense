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

        // Enable display over lock-screen for instant quick entry gesture
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        // Make window translucent with dimmed background
        window.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.55f)
        }

        handleIntentExtras(intent)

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

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntentExtras(intent)
    }

    private fun handleIntentExtras(intent: android.content.Intent?) {
        if (intent == null) return
        val amount = if (intent.hasExtra(com.smartexpense.integration.sms.SmsReceiver.EXTRA_PREFILLED_AMOUNT)) {
            intent.getDoubleExtra(com.smartexpense.integration.sms.SmsReceiver.EXTRA_PREFILLED_AMOUNT, 0.0)
        } else null
        val reason = intent.getStringExtra(com.smartexpense.integration.sms.SmsReceiver.EXTRA_PREFILLED_REASON)
        val payment = intent.getStringExtra(com.smartexpense.integration.sms.SmsReceiver.EXTRA_PREFILLED_PAYMENT)

        if (amount != null || reason != null || payment != null) {
            viewModel.initFromIntent(amount, reason, payment)
        }
    }

    override fun finish() {
        super.finish()
        overridePendingTransition(0, android.R.anim.fade_out)
    }
}

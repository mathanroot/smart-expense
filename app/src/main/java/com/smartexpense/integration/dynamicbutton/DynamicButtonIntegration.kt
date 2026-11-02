package com.smartexpense.integration.dynamicbutton

import android.content.Context
import android.content.Intent
import android.os.Build
import com.smartexpense.presentation.quickentry.QuickEntryActivity

data class DynamicButtonConfig(
    val isRealmeDevice: Boolean,
    val isDynamicButtonSupported: Boolean,
    val setupSteps: List<String>
)

object DynamicButtonIntegration {

    fun getConfig(): DynamicButtonConfig {
        val manufacturer = Build.MANUFACTURER
        val isRealme = manufacturer.equals("realme", ignoreCase = true) ||
                manufacturer.equals("oppo", ignoreCase = true)

        val steps = listOf(
            "Open your phone's Settings app.",
            "Scroll down and tap on 'Special features'.",
            "Select 'Dynamic Button' (or 'Power button' on some Realme UI versions).",
            "Under 'Double press' or 'Press and hold', choose 'Open app'.",
            "Select 'Smart Expense' from your list of installed apps.",
            "Done! Double-pressing your power button now immediately launches the Quick Expense overlay."
        )

        return DynamicButtonConfig(
            isRealmeDevice = isRealme,
            isDynamicButtonSupported = isRealme,
            setupSteps = steps
        )
    }

    fun launchQuickEntryTest(context: Context) {
        val intent = Intent(context, QuickEntryActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        context.startActivity(intent)
    }
}

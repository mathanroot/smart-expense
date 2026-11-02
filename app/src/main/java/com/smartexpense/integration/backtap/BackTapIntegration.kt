package com.smartexpense.integration.backtap

import android.content.Context
import android.os.Build

data class BackTapCompatibility(
    val deviceModel: String,
    val manufacturer: String,
    val androidVersion: Int,
    val isRealmeDevice: Boolean,
    val supportsVendorBackTap: Boolean,
    val isCustomAppSelectionSupported: Boolean,
    val statusDescription: String,
    val recommendation: String
)

object BackTapIntegration {

    fun checkCompatibility(context: Context): BackTapCompatibility {
        val manufacturer = Build.MANUFACTURER
        val model = Build.MODEL
        val sdkInt = Build.VERSION.SDK_INT
        val isRealme = manufacturer.equals("realme", ignoreCase = true) ||
                manufacturer.equals("oppo", ignoreCase = true)

        // In Realme UI 4.0, 5.0, and 6.0 (ColorOS base), Back Tap (Double tap back) is implemented
        // at the proprietary firmware/system settings layer (com.coloros.gesture / com.oplus.gesture).
        // The system settings only expose hardcoded payment whitelisted apps (Google Pay, PhonePe, Paytm QR).
        // It does NOT expose a public Android intent filter or broadcast receiver for 3rd-party custom app binding.
        val supportsVendor = isRealme && sdkInt >= Build.VERSION_CODES.TIRAMISU // Android 13+
        val customAppAllowed = false // Realme UI firmware whitelist restriction

        val statusDescription = if (isRealme) {
            "Realme UI restricts native Back Tap gestures to vendor-whitelisted payment apps (Google Pay, PhonePe, Paytm). Third-party custom app registration is blocked by system firmware without root/ROM modification."
        } else {
            "Non-Realme device detected. Universal Android Back Tap is not standardized across OEMs."
        }

        val recommendation = if (isRealme) {
            "Use the Realme Dynamic Button (Power button double-press) or the Quick Settings Tile ('Add Expense') for instant 1-tap overlay entry."
        } else {
            "Use the Quick Settings Tile or App Shortcut."
        }

        return BackTapCompatibility(
            deviceModel = model,
            manufacturer = manufacturer,
            androidVersion = sdkInt,
            isRealmeDevice = isRealme,
            supportsVendorBackTap = supportsVendor,
            isCustomAppSelectionSupported = customAppAllowed,
            statusDescription = statusDescription,
            recommendation = recommendation
        )
    }

    const val SETUP_GUIDE = """
REALME BACK TAP INTEGRATION ANALYSIS:

1. Device: Realme Narzo 70 Turbo 5G (Realme UI / ColorOS Core)
2. Native Gesture: Double-tap back (Settings -> Special features -> Gestures & motions)
3. Firmware Whitelist: Realme firmware restricts this event to system payment apps (GPay / PhonePe QR Scan).
4. Public API: No Android API is currently exposed to register third-party expense apps into that proprietary menu.
5. Reliable Fallbacks:
   - Realme Dynamic Button: Settings -> Special features -> Dynamic Button -> Assign 'Smart Expense'.
   - Quick Settings Tile: Pull down notification shade -> Tap 'Add Expense' tile.
   - Long-press App Shortcut on Home Screen.
"""
}

package com.kieronquinn.app.taptap.utils.realme

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.appcompat.app.AlertDialog
import com.kieronquinn.app.taptap.R

object RealmeOverlayHelper {

    /**
     * Checks whether the application has the Display over other apps (SYSTEM_ALERT_WINDOW) permission.
     */
    fun canDrawOverlays(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    /**
     * Safely opens the Display over other apps permission settings with multiple fallbacks.
     * Handles ActivityNotFoundException, manufacturer intent blocking, and provides manual guidance.
     */
    fun openOverlaySettings(context: Context): Boolean {
        // Attempt 1: Direct app-specific overlay settings
        try {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return true
        } catch (e: Exception) {
            // Log and try next fallback
        }

        // Attempt 2: Generic overlay settings list
        try {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return true
        } catch (e: Exception) {
            // Log and try next fallback
        }

        // Attempt 3: Application Details Settings (App Info) where restricted settings can be unblocked
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return true
        } catch (e: Exception) {
            // Fallback to general settings
        }

        // Attempt 4: General system settings
        return try {
            val intent = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Displays clear instructions for granting overlay permission on Realme UI 7.0 / Android 13+,
     * including resolving the "Restricted setting" barrier on sideloaded APKs.
     */
    fun showOverlayInstructionsDialog(activity: Activity, onProceed: () -> Unit) {
        val title = activity.getString(R.string.realme_overlay_dialog_title)
        val message = activity.getString(R.string.realme_overlay_dialog_message)

        AlertDialog.Builder(activity)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.realme_overlay_open_settings) { dialog, _ ->
                dialog.dismiss()
                onProceed()
            }
            .setNeutralButton(R.string.realme_overlay_manual_info) { dialog, _ ->
                dialog.dismiss()
                showRestrictedSettingsGuide(activity)
            }
            .setNegativeButton(android.R.string.cancel) { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    /**
     * Shows detailed step-by-step guidance for unblocking Android 13/14/15 Restricted Settings on Realme UI.
     */
    fun showRestrictedSettingsGuide(activity: Activity) {
        AlertDialog.Builder(activity)
            .setTitle(R.string.realme_restricted_settings_title)
            .setMessage(R.string.realme_restricted_settings_guide)
            .setPositiveButton(R.string.realme_open_app_info) { dialog, _ ->
                dialog.dismiss()
                openAppInfo(activity)
            }
            .setNegativeButton(R.string.close) { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    /**
     * Navigates directly to the Application Details Settings (App Info) screen.
     */
    fun openAppInfo(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

}

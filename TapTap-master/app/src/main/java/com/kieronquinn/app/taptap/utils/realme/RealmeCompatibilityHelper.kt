package com.kieronquinn.app.taptap.utils.realme

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.appcompat.app.AlertDialog
import com.judemanutd.autostarter.AutoStartPermissionHelper
import com.kieronquinn.app.taptap.BuildConfig
import com.kieronquinn.app.taptap.R
import com.kieronquinn.app.taptap.service.foreground.TapTapForegroundService
import com.kieronquinn.app.taptap.utils.extensions.isServiceRunning

object RealmeCompatibilityHelper {

    enum class PermissionStatus {
        GRANTED,
        NOT_GRANTED,
        RESTRICTED_BY_SYSTEM,
        UNSUPPORTED,
        NEEDS_MANUAL_CONFIGURATION
    }

    data class CompatibilityReport(
        val serviceStatus: PermissionStatus,
        val batteryOptimizationStatus: PermissionStatus,
        val overlayStatus: PermissionStatus,
        val notificationStatus: PermissionStatus,
        val autoStartStatus: PermissionStatus,
        val expenseAppStatus: PermissionStatus,
        val deviceModel: String,
        val androidVersion: String,
        val osBuild: String
    )

    fun getCompatibilityReport(context: Context): CompatibilityReport {
        val pm = context.packageManager
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // 1. Service Running Status
        val isServiceActive = context.isServiceRunning(TapTapForegroundService::class.java)
        val serviceStatus = if (isServiceActive) PermissionStatus.GRANTED else PermissionStatus.NOT_GRANTED

        // 2. Battery Optimization
        val isIgnoringBattery = powerManager.isIgnoringBatteryOptimizations(BuildConfig.APPLICATION_ID)
        val batteryStatus = if (isIgnoringBattery) PermissionStatus.GRANTED else PermissionStatus.NOT_GRANTED

        // 3. Overlay (Display over other apps)
        val overlayStatus = if (Settings.canDrawOverlays(context)) {
            PermissionStatus.GRANTED
        } else {
            // Sideloaded apps on Android 13+ default to restricted setting
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionStatus.RESTRICTED_BY_SYSTEM
            } else {
                PermissionStatus.NOT_GRANTED
            }
        }

        // 4. Notifications
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationManager.areNotificationsEnabled()
        } else {
            true
        }
        val notificationStatus = if (notifGranted) PermissionStatus.GRANTED else PermissionStatus.NOT_GRANTED

        // 5. Auto-start / Background activity
        val autoStartAvailable = AutoStartPermissionHelper.getInstance().isAutoStartPermissionAvailable(context)
        val autoStartStatus = if (autoStartAvailable) {
            PermissionStatus.NEEDS_MANUAL_CONFIGURATION
        } else {
            PermissionStatus.UNSUPPORTED
        }

        // 6. Expense Tracker Installed Check
        val expenseInstalled = try {
            pm.getPackageInfo("com.smartexpense", 0) != null ||
            pm.getPackageInfo("com.smartexpense.debug", 0) != null ||
            pm.getPackageInfo("com.example.smartexpense", 0) != null
        } catch (e: Exception) {
            false
        }
        val expenseAppStatus = if (expenseInstalled) PermissionStatus.GRANTED else PermissionStatus.NOT_GRANTED

        return CompatibilityReport(
            serviceStatus = serviceStatus,
            batteryOptimizationStatus = batteryStatus,
            overlayStatus = overlayStatus,
            notificationStatus = notificationStatus,
            autoStartStatus = autoStartStatus,
            expenseAppStatus = expenseAppStatus,
            deviceModel = "${Build.MANUFACTURER.uppercase()} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
            osBuild = Build.DISPLAY ?: Build.ID
        )
    }

    /**
     * Shows a rich modal dialog reporting all Realme UI 7.0 system statuses and guidance options.
     */
    fun showCompatibilityDialog(activity: Activity) {
        val report = getCompatibilityReport(activity)

        fun statusText(status: PermissionStatus): String = when (status) {
            PermissionStatus.GRANTED -> activity.getString(R.string.realme_status_granted)
            PermissionStatus.NOT_GRANTED -> activity.getString(R.string.realme_status_not_granted)
            PermissionStatus.RESTRICTED_BY_SYSTEM -> activity.getString(R.string.realme_status_restricted)
            PermissionStatus.UNSUPPORTED -> activity.getString(R.string.realme_status_unsupported)
            PermissionStatus.NEEDS_MANUAL_CONFIGURATION -> activity.getString(R.string.realme_status_manual)
        }

        val details = StringBuilder().apply {
            append("<b>Device:</b> ${report.deviceModel}<br>")
            append("<b>OS:</b> ${report.androidVersion}<br>")
            append("<b>Build:</b> ${report.osBuild}<br><br>")
            append("<b>• Background Service:</b> ${statusText(report.serviceStatus)}<br>")
            append("<b>• Battery Optimization:</b> ${statusText(report.batteryOptimizationStatus)}<br>")
            append("<b>• Overlay (Display Over Apps):</b> ${statusText(report.overlayStatus)}<br>")
            append("<b>• Notifications:</b> ${statusText(report.notificationStatus)}<br>")
            append("<b>• Auto-Start / Background Activity:</b> ${statusText(report.autoStartStatus)}<br>")
            append("<b>• Expense Tracker Installed:</b> ${statusText(report.expenseAppStatus)}<br><br>")
            append("<i>Tip: On Realme UI 7.0, tap 'Unblock Guide' to allow restricted settings for overlay and background sensors.</i>")
        }.toString()

        AlertDialog.Builder(activity)
            .setTitle(R.string.realme_compat_title)
            .setMessage(android.text.Html.fromHtml(details, android.text.Html.FROM_HTML_MODE_COMPACT))
            .setPositiveButton("Unblock Guide") { dialog, _ ->
                dialog.dismiss()
                RealmeOverlayHelper.showRestrictedSettingsGuide(activity)
            }
            .setNeutralButton("Battery Settings") { dialog, _ ->
                dialog.dismiss()
                openBatterySettings(activity)
            }
            .setNegativeButton(R.string.close) { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    fun openBatterySettings(context: Context): Boolean {
        // Try OEM AutoStart / Battery Manager first
        try {
            if (AutoStartPermissionHelper.getInstance().getAutoStartPermission(context, open = true, newTask = true)) {
                return true
            }
        } catch (e: Exception) {}

        // Fallback to Android Ignore Battery Optimizations
        try {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return true
        } catch (e: Exception) {}

        // Fallback to App Info
        return RealmeOverlayHelper.openAppInfo(context)
    }

}

package com.kieronquinn.app.taptap.components.columbus.actions.custom

import android.app.KeyguardManager
import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import com.google.android.columbus.feedback.FeedbackEffect
import com.google.android.columbus.sensors.GestureSensor
import com.kieronquinn.app.taptap.R
import com.kieronquinn.app.taptap.components.accessibility.TapTapAccessibilityRouter
import com.kieronquinn.app.taptap.components.columbus.actions.TapTapAction
import com.kieronquinn.app.taptap.components.columbus.gates.TapTapWhenGate
import com.kieronquinn.app.taptap.components.settings.TapTapSettings
import com.kieronquinn.app.taptap.service.accessibility.TapTapAccessibilityService
import com.kieronquinn.app.taptap.utils.notifications.TapTapNotificationChannel
import com.kieronquinn.app.taptap.utils.notifications.TapTapNotificationId
import com.kieronquinn.app.taptap.utils.realme.RealmeOverlayHelper
import com.kieronquinn.app.taptap.utils.extensions.isServiceRunning
import org.koin.core.component.inject

/**
 * Action to launch the Smart Expense tracker APK.
 * Supports:
 * - Quick Entry Activity (Double Back Tap)
 * - Main Dashboard Activity (Triple Back Tap)
 * - Package visibility and installation verification
 * - Secure lockscreen handling (Keyguard dismissal / authentication enforcement)
 * - Duplicate launch debounce protection
 * - Background activity launch fallback via Notification when BAL is restricted
 */
class LaunchSmartExpenseAction(
    serviceLifecycle: Lifecycle,
    private val context: Context,
    private val isQuickExpense: Boolean,
    whenGates: List<TapTapWhenGate>,
    effects: Set<FeedbackEffect>
) : TapTapAction(
    serviceLifecycle, context, whenGates, effects, requiresWake = true
) {

    override val tag = if (isQuickExpense) "LaunchSmartExpenseQuickAction" else "LaunchSmartExpenseMainAction"

    private val settings by inject<TapTapSettings>()
    private val accessibilityRouter by inject<TapTapAccessibilityRouter>()

    companion object {
        private const val LAUNCH_DEBOUNCE_MS = 1000L
        private var lastLaunchTimestamp = 0L

        // Known candidate package names for Smart Expense
        private val FALLBACK_PACKAGES = arrayOf(
            "com.smartexpense",
            "com.smartexpense.debug",
            "com.example.smartexpense"
        )

        // Known candidate activities for Quick Entry
        private val QUICK_ACTIVITIES = arrayOf(
            "com.smartexpense.presentation.quickentry.QuickEntryActivity",
            "com.example.smartexpense.QuickExpenseActivity",
            "com.smartexpense.QuickExpenseActivity"
        )

        // Known candidate activities for Main Dashboard
        private val MAIN_ACTIVITIES = arrayOf(
            "com.smartexpense.MainActivity",
            "com.example.smartexpense.MainActivity"
        )
    }

    /**
     * Resolves the installed package name from settings with fallback detection.
     */
    private fun resolveTargetPackage(): String? {
        val configured = settings.smartExpensePackageName.getSync()
        if (isPackageInstalled(configured)) return configured

        for (pkg in FALLBACK_PACKAGES) {
            if (isPackageInstalled(pkg)) return pkg
        }
        return null
    }

    private fun isPackageInstalled(packageName: String): Boolean {
        return try {
            val pm = context.packageManager
            val info = pm.getPackageInfo(packageName, 0)
            info.applicationInfo?.enabled ?: false
        } catch (e: PackageManager.NameNotFoundException) {
            false
        } catch (e: Exception) {
            false
        }
    }

    override fun isAvailable(): Boolean {
        // App is available if package is found or can be configured
        return super.isAvailable()
    }

    override suspend fun onTriggered(
        detectionProperties: GestureSensor.DetectionProperties,
        isTripleTap: Boolean
    ) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastLaunchTimestamp < LAUNCH_DEBOUNCE_MS) {
            Log.d(tag, "Debounced duplicate expense launch request")
            return
        }

        val targetPackage = resolveTargetPackage()
        if (targetPackage == null) {
            showAppNotInstalledNotification()
            return
        }

        lastLaunchTimestamp = now

        val targetIntent = createTargetIntent(targetPackage)
        if (targetIntent == null) {
            showAppNotInstalledNotification()
            return
        }

        executeLaunchFlow(targetIntent)
    }

    /**
     * Builds explicit intent for Quick Entry or Main Dashboard
     */
    private fun createTargetIntent(packageName: String): Intent? {
        val pm = context.packageManager

        if (isQuickExpense) {
            // Priority 1: Check configured quick activity
            val configuredQuick = settings.smartExpenseQuickActivity.getSync()
            if (isComponentValid(packageName, configuredQuick)) {
                return Intent().apply {
                    component = ComponentName(packageName, configuredQuick)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            }

            // Priority 2: Check known quick activities
            for (activity in QUICK_ACTIVITIES) {
                if (isComponentValid(packageName, activity)) {
                    return Intent().apply {
                        component = ComponentName(packageName, activity)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                }
            }

            // Priority 3: Check custom action intent
            val actionIntent = Intent("com.smartexpense.action.QUICK_ENTRY").apply {
                `package` = packageName
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            if (pm.queryIntentActivities(actionIntent, 0).isNotEmpty()) {
                return actionIntent
            }
        }

        // Main Activity launch or fallback to package launcher
        val configuredMain = settings.smartExpenseMainActivity.getSync()
        if (isComponentValid(packageName, configuredMain)) {
            return Intent().apply {
                component = ComponentName(packageName, configuredMain)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        }

        for (activity in MAIN_ACTIVITIES) {
            if (isComponentValid(packageName, activity)) {
                return Intent().apply {
                    component = ComponentName(packageName, activity)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
            }
        }

        return pm.getLaunchIntentForPackage(packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
    }

    private fun isComponentValid(packageName: String, className: String): Boolean {
        return try {
            val component = ComponentName(packageName, className)
            context.packageManager.getActivityInfo(component, 0).isEnabled
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Executes the launch respecting lockscreen security and Android background activity launch (BAL) rules.
     */
    private fun executeLaunchFlow(launchIntent: Intent) {
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isLocked = keyguardManager?.isKeyguardLocked == true

        // If device is locked and this is the main dashboard, require authentication first (do not leak financial data)
        if (isLocked && !isQuickExpense) {
            Log.d(tag, "Device is locked. Requiring authentication before opening main dashboard.")
            // Use WakeUpActivity to prompt keyguard dismissal / unlock authentication
            val unlockIntent = Intent(context, com.kieronquinn.app.taptap.ui.activities.WakeUpActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(com.kieronquinn.app.taptap.ui.activities.WakeUpActivity.EXTRA_UNLOCK, true)
            }
            try {
                context.startActivity(unlockIntent)
            } catch (e: Exception) {
                // If direct start blocked, show notification
            }
            showUnlockNotification(launchIntent)
            return
        }

        // Verify BAL permission: AccessibilityService or Overlay
        val hasOverlay = RealmeOverlayHelper.canDrawOverlays(context)
        val hasAccessibility = context.isServiceRunning(TapTapAccessibilityService::class.java)

        if (hasOverlay || hasAccessibility) {
            try {
                context.startActivity(launchIntent)
                return
            } catch (e: Exception) {
                Log.e(tag, "Error starting activity directly: ${e.message}")
            }
        }

        // If background activity launch is blocked, notify user with heads-up notification (supported launch mechanism)
        showLaunchPendingNotification(launchIntent)
    }

    private fun showLaunchPendingNotification(launchIntent: Intent) {
        val pendingIntent = PendingIntent.getActivity(
            context,
            if (isQuickExpense) 1001 else 1002,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = if (isQuickExpense) {
            context.getString(R.string.smart_expense_quick_title)
        } else {
            context.getString(R.string.smart_expense_main_title)
        }
        val content = context.getString(R.string.smart_expense_tap_to_open)

        TapTapNotificationChannel.Action.showNotification(context, TapTapNotificationId.ACTION) {
            it.setSmallIcon(TapTapNotificationChannel.NOTIFICATION_ICON)
            it.setContentTitle(title)
            it.setContentText(content)
            it.setContentIntent(pendingIntent)
            it.setAutoCancel(true)
            it.priority = NotificationCompat.PRIORITY_HIGH
            it.setCategory(Notification.CATEGORY_SERVICE)
        }
    }

    private fun showUnlockNotification(launchIntent: Intent) {
        val pendingIntent = PendingIntent.getActivity(
            context,
            1003,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        TapTapNotificationChannel.Action.showNotification(context, TapTapNotificationId.ACTION) {
            it.setSmallIcon(TapTapNotificationChannel.NOTIFICATION_ICON)
            it.setContentTitle(context.getString(R.string.smart_expense_auth_required_title))
            it.setContentText(context.getString(R.string.smart_expense_auth_required_content))
            it.setContentIntent(pendingIntent)
            it.setAutoCancel(true)
            it.priority = NotificationCompat.PRIORITY_HIGH
        }
    }

    private fun showAppNotInstalledNotification() {
        TapTapNotificationChannel.Action.showNotification(context, TapTapNotificationId.ACTION) {
            it.setSmallIcon(TapTapNotificationChannel.NOTIFICATION_ICON)
            it.setContentTitle(context.getString(R.string.smart_expense_not_installed_title))
            it.setContentText(context.getString(R.string.smart_expense_not_installed_content))
            it.setAutoCancel(true)
            it.priority = NotificationCompat.PRIORITY_HIGH
        }
    }

}

package com.smartexpense.integration.sms

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.smartexpense.core.datastore.PreferencesManager
import com.smartexpense.core.utils.CurrencyFormatter
import com.smartexpense.core.utils.DateTimeUtils
import com.smartexpense.presentation.quickentry.FloatingQuickExpenseService
import com.smartexpense.presentation.quickentry.QuickEntryActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Coordinates launching the Quick Expense overlay and heads-up notification from
 * both Bank SMS and UPI App Notifications, suppressing duplicates within a 10-second window.
 */
object DebitTriggerCoordinator {

    private const val DEDUP_WINDOW_MS = 10_000L

    private var lastAmount: Double? = null
    private var lastTimestampMs: Long = 0L

    fun recordLog(context: Context, status: String) {
        val time = DateTimeUtils.formatTime(System.currentTimeMillis())
        CoroutineScope(Dispatchers.IO).launch {
            try {
                PreferencesManager(context.applicationContext)
                    .setLastDetectionLog("[$time] $status")
            } catch (_: Exception) {}
        }
    }

    @Synchronized
    fun triggerQuickEntry(
        context: Context,
        debitInfo: ParsedDebitInfo,
        source: String = "SMS"
    ) {
        val now = System.currentTimeMillis()
        if (lastAmount == debitInfo.amount && (now - lastTimestampMs) < DEDUP_WINDOW_MS) {
            return
        }

        val quickEntryIntent = Intent(context, QuickEntryActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            putExtra(SmsReceiver.EXTRA_PREFILLED_AMOUNT, debitInfo.amount)
            putExtra(SmsReceiver.EXTRA_PREFILLED_REASON, debitInfo.merchant ?: "")
            putExtra(SmsReceiver.EXTRA_PREFILLED_PAYMENT, debitInfo.paymentMethodName)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            now.toInt(),
            quickEntryIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canDrawOverlays = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }

        var popupLaunched = false
        val statusMsg = StringBuilder("$source matched ₹${debitInfo.amount}")

        if (canDrawOverlays) {
            try {
                val overlayServiceIntent = Intent(context, FloatingQuickExpenseService::class.java).apply {
                    putExtra(SmsReceiver.EXTRA_PREFILLED_AMOUNT, debitInfo.amount)
                    putExtra(SmsReceiver.EXTRA_PREFILLED_REASON, debitInfo.merchant ?: "")
                    putExtra(SmsReceiver.EXTRA_PREFILLED_PAYMENT, debitInfo.paymentMethodName)
                }
                ContextCompat.startForegroundService(context, overlayServiceIntent)
                popupLaunched = true
                statusMsg.append(" → Overlay started")
            } catch (e: Exception) {
                statusMsg.append(" → Overlay FGS failed (${e.javaClass.simpleName})")
                try {
                    context.startActivity(quickEntryIntent)
                    popupLaunched = true
                    statusMsg.append(" → Fallback Activity started")
                } catch (ae: Exception) {
                    statusMsg.append(" → Activity blocked (${ae.javaClass.simpleName})")
                }
            }
        } else {
            statusMsg.append(" → Overlay permission OFF (notification only)")
        }

        // Only lock out duplicates if popup actually launched (so SMS_RECEIVED can still rescue a blocked Notification trigger)
        if (popupLaunched) {
            lastAmount = debitInfo.amount
            lastTimestampMs = now
        }

        recordLog(context, statusMsg.toString())
        showHeadsUpNotification(context, debitInfo, pendingIntent)
    }

    private fun showHeadsUpNotification(
        context: Context,
        debitInfo: ParsedDebitInfo,
        pendingIntent: PendingIntent
    ) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                SmsReceiver.CHANNEL_ID,
                SmsReceiver.CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies when a bank SMS or UPI payment notification is detected"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val formattedAmount = CurrencyFormatter.format(debitInfo.amount)
        val title = "$formattedAmount Debited via ${debitInfo.paymentMethodName}"
        val text = if (!debitInfo.merchant.isNullOrBlank()) {
            "At ${debitInfo.merchant} • Tap to confirm name & save"
        } else {
            "Tap to name your expense and save"
        }

        val notification = NotificationCompat.Builder(context, SmsReceiver.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_input_add)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, false)
            .addAction(android.R.drawable.ic_menu_save, "Save Expense", pendingIntent)
            .build()

        notificationManager.notify(SmsReceiver.NOTIFICATION_ID, notification)
    }
}

package com.smartexpense.integration.sms

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.provider.Telephony
import androidx.core.app.NotificationCompat
import com.smartexpense.core.utils.CurrencyFormatter
import com.smartexpense.presentation.quickentry.QuickEntryActivity

class SmsReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_ID = "bank_debit_alerts"
        const val CHANNEL_NAME = "Bank & UPI Debit Alerts"
        const val NOTIFICATION_ID = 2001

        const val EXTRA_PREFILLED_AMOUNT = "extra_prefilled_amount"
        const val EXTRA_PREFILLED_REASON = "extra_prefilled_reason"
        const val EXTRA_PREFILLED_PAYMENT = "extra_prefilled_payment"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        try {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            if (messages.isNullOrEmpty()) return

            val fullMessage = StringBuilder()
            var sender = ""

            for (sms in messages) {
                fullMessage.append(sms.displayMessageBody)
                if (sender.isEmpty()) {
                    sender = sms.displayOriginatingAddress ?: ""
                }
            }

            val parsedInfo = SmsDebitParser.parse(fullMessage.toString()) ?: return

            // Launch floating Quick Entry overlay directly or via Heads-up Notification
            handleDebitDetected(context, parsedInfo)
        } catch (_: Exception) {
            // Fail safely without crashing the system SMS dispatcher
        }
    }

    private fun handleDebitDetected(context: Context, debitInfo: ParsedDebitInfo) {
        val quickEntryIntent = Intent(context, QuickEntryActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            putExtra(EXTRA_PREFILLED_AMOUNT, debitInfo.amount)
            putExtra(EXTRA_PREFILLED_REASON, debitInfo.merchant ?: "")
            putExtra(EXTRA_PREFILLED_PAYMENT, debitInfo.paymentMethodName)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            System.currentTimeMillis().toInt(),
            quickEntryIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // If Display Over Other Apps permission is granted, launch popup directly over active app!
        val canDrawOverlays = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }

        if (canDrawOverlays) {
            try {
                context.startActivity(quickEntryIntent)
            } catch (_: Exception) {
                // If direct activity launch was blocked by Android 10+ background restriction,
                // the notification below guarantees 1-tap popup access!
            }
        }

        // Always show a high-priority heads-up notification with action button
        showHeadsUpNotification(context, debitInfo, pendingIntent)
    }

    private fun showHeadsUpNotification(
        context: Context,
        debitInfo: ParsedDebitInfo,
        pendingIntent: PendingIntent
    ) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies when a bank or UPI debit SMS is detected"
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

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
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

        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}

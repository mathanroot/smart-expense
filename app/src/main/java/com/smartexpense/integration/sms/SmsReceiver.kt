package com.smartexpense.integration.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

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
            for (sms in messages) {
                fullMessage.append(sms.displayMessageBody)
            }

            val parsedInfo = SmsDebitParser.parse(fullMessage.toString())
            if (parsedInfo == null) {
                DebitTriggerCoordinator.recordLog(context, "SMS received → Ignored (not a debit alert)")
                return
            }
            DebitTriggerCoordinator.triggerQuickEntry(context, parsedInfo, source = "SMS")
        } catch (_: Exception) {
            // Fail safely without crashing the system SMS dispatcher
        }
    }
}

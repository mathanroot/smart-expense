package com.smartexpense.integration.notifications

import android.app.Notification
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.smartexpense.integration.sms.DebitTriggerCoordinator
import com.smartexpense.integration.sms.SmsDebitParser

/**
 * Listens exclusively to notifications from known UPI and banking apps
 * so payments under ₹500 (when banks skip SMS) are still auto-detected.
 */
class PaymentNotificationListenerService : NotificationListenerService() {

    companion object {
        private val SUPPORTED_PAYMENT_PACKAGES = setOf(
            "com.google.android.apps.nbu.paisa.user", // Google Pay
            "com.phonepe.app",                         // PhonePe
            "net.one97.paytm",                         // Paytm
            "in.org.npci.upiapp",                      // BHIM UPI
            "in.amazon.mShop.android.shopping",        // Amazon Pay
            "com.dreamplug.androidapp",                // CRED
            "com.mobikwik_new",                        // MobiKwik
            "com.freecharge.android",                  // Freecharge
            "money.super.payments",                    // super.money
            "com.naviapp",                             // Navi UPI
            "com.sbi.lotusintouch",                    // YONO SBI
            "com.sbi.SBIFreedomPlus",                  // YONO Lite SBI
            "com.snapwork.hdfc",                       // HDFC Bank
            "com.csam.icici.bank.imobile",             // iMobile Pay (ICICI)
            "com.axis.mobile",                         // Axis Mobile
            "com.msf.kbank.mobile",                    // Kotak Mobile Banking
            "com.bankofbaroda.mconnect",               // bob World
            "com.fss.pnbpsp",                          // PNB One / UPI
            "com.google.android.apps.messaging",       // Google Messages (catches RCS bank alerts)
            "com.android.mms"                          // System Messages app
        )

        fun isNotificationAccessEnabled(context: Context): Boolean {
            return NotificationManagerCompat
                .getEnabledListenerPackages(context)
                .contains(context.packageName)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        if (pkg !in SUPPORTED_PAYMENT_PACKAGES) return

        val notification = sbn.notification ?: return
        // Skip summary or persistent/ongoing notifications
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()

        val combined = buildString {
            if (title.isNotBlank()) append(title).append(' ')
            if (bigText.isNotBlank()) append(bigText) else if (text.isNotBlank()) append(text)
        }.trim()

        if (combined.isBlank()) return

        val parsedInfo = SmsDebitParser.parse(combined) ?: return
        DebitTriggerCoordinator.triggerQuickEntry(applicationContext, parsedInfo, source = "Notification")
    }
}

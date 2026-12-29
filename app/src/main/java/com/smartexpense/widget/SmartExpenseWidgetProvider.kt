package com.smartexpense.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.smartexpense.MainActivity
import com.smartexpense.R
import com.smartexpense.core.database.ExpenseDatabase
import com.smartexpense.core.datastore.PreferencesManager
import com.smartexpense.core.utils.CurrencyFormatter
import com.smartexpense.core.utils.DateTimeUtils
import com.smartexpense.presentation.quickentry.QuickEntryActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Dark-emerald Home Screen Widget compatible with Android 10 (API 29) through Android 15/16+.
 * Displays Today's Spend, This Month's Total, and a 1-tap '+' button to open Quick Entry.
 */
class SmartExpenseWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, SmartExpenseWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return

            CoroutineScope(Dispatchers.IO).launch {
                updateWidgets(appContext, manager, ids)
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val dao = ExpenseDatabase.getInstance(context).expenseDao()
            val currencySymbol = try {
                PreferencesManager(context).currencySymbolFlow.first()
            } catch (_: Exception) {
                "₹"
            }

            val now = System.currentTimeMillis()
            val todayStart = DateTimeUtils.getStartOfDay(now)
            val todayEnd = DateTimeUtils.getEndOfDay(now)
            val monthStart = DateTimeUtils.getStartOfMonth()

            val todayTotal = dao.getSumBetweenDatesSync(todayStart, todayEnd) ?: 0.0
            val monthTotal = dao.getSumBetweenDatesSync(monthStart, todayEnd) ?: 0.0

            val todayFormatted = CurrencyFormatter.format(todayTotal, currencySymbol)
            val monthFormatted = CurrencyFormatter.format(monthTotal, currencySymbol)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                1001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val quickEntryIntent = Intent(context, QuickEntryActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            }
            val quickEntryPendingIntent = PendingIntent.getActivity(
                context,
                1002,
                quickEntryIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_smart_expense).apply {
                    setTextViewText(R.id.widget_today_amount, todayFormatted)
                    setTextViewText(R.id.widget_month_amount, monthFormatted)
                    setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)
                    setOnClickPendingIntent(R.id.widget_add_button, quickEntryPendingIntent)
                }
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}

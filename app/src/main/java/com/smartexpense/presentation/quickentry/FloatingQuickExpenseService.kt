package com.smartexpense.presentation.quickentry

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.smartexpense.R
import com.smartexpense.SmartExpenseApp
import com.smartexpense.integration.sms.SmsReceiver
import com.smartexpense.ui.theme.SmartExpenseTheme

/**
 * Displays the Quick Expense floating Dynamic Island card directly via WindowManager
 * (TYPE_APPLICATION_OVERLAY) when a bank debit SMS or UPI notification arrives.
 * Bypasses Android 14/15 Background Activity Launch (BAL) restrictions reliably.
 */
class FloatingQuickExpenseService : Service(), LifecycleOwner, SavedStateRegistryOwner {

    companion object {
        private const val FGS_CHANNEL_ID = "quick_entry_overlay_fgs"
        private const val FGS_NOTIFICATION_ID = 2002
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private var windowManager: WindowManager? = null
    private var rootContainer: FrameLayout? = null
    private var viewModel: QuickEntryViewModel? = null

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        promoteToForeground()

        val app = application as SmartExpenseApp
        val vm = viewModel ?: QuickEntryViewModel(
            expenseRepository = app.container.expenseRepository,
            categoryRepository = app.container.categoryRepository,
            paymentMethodRepository = app.container.paymentMethodRepository,
            preferencesManager = app.container.preferencesManager
        ).also { viewModel = it }

        val amount = if (intent?.hasExtra(SmsReceiver.EXTRA_PREFILLED_AMOUNT) == true) {
            intent.getDoubleExtra(SmsReceiver.EXTRA_PREFILLED_AMOUNT, 0.0)
        } else null
        val reason = intent?.getStringExtra(SmsReceiver.EXTRA_PREFILLED_REASON)
        val payment = intent?.getStringExtra(SmsReceiver.EXTRA_PREFILLED_PAYMENT)

        if (amount != null || reason != null || payment != null) {
            vm.initFromIntent(amount, reason, payment)
        }

        if (rootContainer == null) {
            showOverlay(vm)
        }

        return START_NOT_STICKY
    }

    private fun promoteToForeground() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                FGS_CHANNEL_ID,
                "Quick Expense Overlay",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active while the Quick Expense floating popup is open"
            }
            nm.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, FGS_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_input_add)
            .setContentTitle("Smart Expense Quick Entry")
            .setContentText("Tap to record your debited expense")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                FGS_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(FGS_NOTIFICATION_ID, notification)
        }
    }

    private fun showOverlay(vm: QuickEntryViewModel) {
        val themedContext = ContextThemeWrapper(this, R.style.Theme_SmartExpense)

        val container = object : FrameLayout(themedContext) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    dismissOverlay()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }

        container.setViewTreeLifecycleOwner(this)
        container.setViewTreeSavedStateRegistryOwner(this)

        val composeView = ComposeView(themedContext).apply {
            setContent {
                SmartExpenseTheme(darkTheme = true) {
                    QuickExpenseOverlay(
                        viewModel = vm,
                        onDismiss = { dismissOverlay() }
                    )
                }
            }
        }
        container.addView(composeView)

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_DIM_BEHIND or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            dimAmount = 0.55f
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }

        try {
            windowManager?.addView(container, params)
            rootContainer = container
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        } catch (e: Exception) {
            com.smartexpense.integration.sms.DebitTriggerCoordinator.recordLog(
                this,
                "Overlay addView failed (${e.javaClass.simpleName}: ${e.message})"
            )
            // Fallback to QuickEntryActivity if WindowManager.addView fails
            try {
                val fallback = Intent(this, QuickEntryActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                startActivity(fallback)
            } catch (_: Exception) {}
            stopSelf()
        }
    }

    private fun dismissOverlay() {
        removeOverlayView()
        stopSelf()
    }

    private fun removeOverlayView() {
        val container = rootContainer ?: return
        rootContainer = null
        try {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            windowManager?.removeViewImmediate(container)
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        removeOverlayView()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

package com.kieronquinn.app.taptap.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kieronquinn.app.taptap.components.settings.TapTapSettings
import com.kieronquinn.app.taptap.service.foreground.TapTapForegroundService
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class TapTapBootReceiver : BroadcastReceiver(), KoinComponent {

    private val settings by inject<TapTapSettings>()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (settings.serviceEnabled.getSync()) {
            TapTapForegroundService.start(context)
        }
    }

}

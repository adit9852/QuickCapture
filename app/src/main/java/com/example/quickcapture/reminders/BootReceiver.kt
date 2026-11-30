package com.example.quickcapture.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.quickcapture.appContainer
import kotlinx.coroutines.launch

/**
 * Alarms are lost on reboot and on app update, and exact alarms need re-setting when the
 * "Alarms & reminders" permission changes. This puts every pending reminder back.
 * Reminders whose time passed while the phone was off fire straight away.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        val container = context.appContainer
        val pending = goAsync()
        container.appScope.launch {
            try {
                container.repository.pendingReminders().forEach(container.reminderScheduler::schedule)
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
        )
    }
}

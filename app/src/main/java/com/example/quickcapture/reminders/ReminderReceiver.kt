package com.example.quickcapture.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.quickcapture.appContainer
import kotlinx.coroutines.launch

/** Receives the alarm for a reminder and the "Done" button of its notification. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ITEM_ID, -1)
        if (id < 0) return
        val container = context.appContainer
        val pending = goAsync()
        container.appScope.launch {
            try {
                when (intent.action) {
                    ACTION_FIRE -> {
                        val item = container.repository.getItem(id)
                        if (item != null && !item.done && item.reminderAt != null) {
                            Notifications.showReminder(context, item)
                            container.repository.markReminderNotified(id)
                        }
                    }
                    ACTION_DONE -> {
                        container.repository.setDone(id, true)
                        Notifications.cancel(context, id)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE = "com.example.quickcapture.action.REMINDER_FIRE"
        const val ACTION_DONE = "com.example.quickcapture.action.REMINDER_DONE"
        const val EXTRA_ITEM_ID = "item_id"
    }
}

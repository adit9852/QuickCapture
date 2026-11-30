package com.example.quickcapture.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import android.os.Build
import com.example.quickcapture.data.Item
import com.example.quickcapture.data.ReminderScheduling

/**
 * Sets one alarm per reminder. Uses an exact alarm when the system allows it and
 * falls back to an inexact one (may be a few minutes late) when it does not.
 */
class ReminderScheduler(private val context: Context) : ReminderScheduling {

    private val alarmManager: AlarmManager? get() = context.getSystemService(AlarmManager::class.java)

    /** False on Android 12+ when the user has not allowed "Alarms & reminders" for this app. */
    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager?.canScheduleExactAlarms() == true

    override fun schedule(item: Item) {
        val at = item.reminderAt ?: return
        val am = alarmManager ?: return
        val intent = firePendingIntent(item.id)
        try {
            if (canScheduleExact()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
            }
        } catch (_: SecurityException) {
            // Permission was revoked between the check and the call.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }
    }

    override fun cancel(itemId: Long) {
        alarmManager?.cancel(firePendingIntent(itemId))
        Notifications.cancel(context, itemId)
    }

    private fun firePendingIntent(itemId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ReminderReceiver.ACTION_FIRE)
            // A unique data URI makes each reminder its own PendingIntent.
            .setData("quickcapture://reminder/$itemId".toUri())
            .putExtra(ReminderReceiver.EXTRA_ITEM_ID, itemId)
        return PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

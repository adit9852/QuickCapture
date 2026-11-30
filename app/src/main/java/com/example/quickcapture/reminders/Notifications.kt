package com.example.quickcapture.reminders

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.net.toUri
import android.os.Build
import com.example.quickcapture.R
import com.example.quickcapture.data.Item
import com.example.quickcapture.ui.main.MainActivity

/** Builds and posts reminder notifications. */
object Notifications {

    private const val CHANNEL_ID = "reminders"

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_reminders),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = context.getString(R.string.channel_reminders_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** True when the app may post notifications (permission granted and not blocked in settings). */
    fun canPost(context: Context): Boolean {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return granted && context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    }

    fun showReminder(context: Context, item: Item) {
        if (!canPost(context)) return
        ensureChannel(context)

        val open = PendingIntent.getActivity(
            context,
            0,
            MainActivity.openItemIntent(context, item.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val done = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java)
                .setAction(ReminderReceiver.ACTION_DONE)
                .setData("quickcapture://reminder/${item.id}".toUri())
                .putExtra(ReminderReceiver.EXTRA_ITEM_ID, item.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_dot)
            .setColor(context.getColor(R.color.qc_primary))
            .setContentTitle(context.getString(R.string.notification_reminder_title))
            .setContentText(item.text)
            .setStyle(Notification.BigTextStyle().bigText(item.text))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .addAction(
                Notification.Action.Builder(null, context.getString(R.string.action_mark_done), done).build(),
            )
            .build()

        context.getSystemService(NotificationManager::class.java).notify(notificationId(item.id), notification)
    }

    fun cancel(context: Context, itemId: Long) {
        context.getSystemService(NotificationManager::class.java).cancel(notificationId(itemId))
    }

    private fun notificationId(itemId: Long) = (itemId % Int.MAX_VALUE).toInt()
}

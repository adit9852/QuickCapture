package com.example.quickcapture.util

import android.content.Context
import android.text.format.DateFormat
import com.example.quickcapture.R
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Small date and time helpers shared by the app, the widget and notifications. */
object Format {

    /** "0:07", "12:34". */
    fun duration(ms: Long): String {
        val totalSeconds = (ms / 1000).coerceAtLeast(0)
        return String.format(Locale.getDefault(), "%d:%02d", totalSeconds / 60, totalSeconds % 60)
    }

    /** Clock time in the user's 12/24-hour preference. */
    fun time(context: Context, millis: Long): String {
        val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"
        return local(millis).format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
    }

    /** Short date such as "3 Mar". */
    fun date(millis: Long): String =
        local(millis).format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))

    /** Compact stamp for list rows: the time if it is today, otherwise the date. */
    fun short(context: Context, millis: Long, now: Long = System.currentTimeMillis()): String =
        if (local(millis).toLocalDate() == local(now).toLocalDate()) time(context, millis) else date(millis)

    /** "Today", "Tomorrow" or a short date with weekday. */
    fun day(context: Context, millis: Long, now: Long = System.currentTimeMillis()): String {
        val day = local(millis).toLocalDate()
        val today = local(now).toLocalDate()
        return when (ChronoUnit.DAYS.between(today, day)) {
            0L -> context.getString(R.string.today)
            1L -> context.getString(R.string.tomorrow)
            else -> day.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault()))
        }
    }

    /** "Today, 14:00". */
    fun dayAndTime(context: Context, millis: Long, now: Long = System.currentTimeMillis()): String =
        "${day(context, millis, now)}, ${time(context, millis)}"

    /** Default reminder time: the next full hour. */
    fun nextFullHour(now: Long = System.currentTimeMillis()): Long =
        local(now).truncatedTo(ChronoUnit.HOURS).plusHours(1).toMillis()

    /** Replaces the date part of [millis]. [utcMidnight] is what the Material date picker returns. */
    fun withDate(millis: Long, utcMidnight: Long): Long {
        val date = Instant.ofEpochMilli(utcMidnight).atZone(ZoneOffset.UTC).toLocalDate()
        return LocalDateTime.of(date, local(millis).toLocalTime()).toMillis()
    }

    /** Replaces the time part of [millis]. */
    fun withTime(millis: Long, hour: Int, minute: Int): Long =
        LocalDateTime.of(local(millis).toLocalDate(), LocalTime.of(hour, minute)).toMillis()

    /** The local date of [millis] as UTC midnight, which is what the Material date picker expects. */
    fun toPickerDate(millis: Long): Long =
        local(millis).toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun todayPickerDate(now: Long = System.currentTimeMillis()): Long = toPickerDate(now)

    fun hourOf(millis: Long): Int = local(millis).hour
    fun minuteOf(millis: Long): Int = local(millis).minute

    private fun local(millis: Long): LocalDateTime =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()

    private fun LocalDateTime.toMillis(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

}

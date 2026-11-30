package com.example.quickcapture.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import android.text.format.DateFormat
import com.example.quickcapture.R
import com.example.quickcapture.data.ItemType
import com.example.quickcapture.ui.theme.LocalTypeColors
import com.example.quickcapture.util.Format

/**
 * Date pill + time pill for a reminder. Tapping one opens the Material date or time picker.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderPills(reminderAt: Long, onChange: (Long) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var showDate by rememberSaveable { mutableStateOf(false) }
    var showTime by rememberSaveable { mutableStateOf(false) }

    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill(
            icon = R.drawable.ic_calendar,
            label = Format.day(context, reminderAt),
            description = stringResource(R.string.cd_change_date),
            onClick = { showDate = true },
        )
        Pill(
            icon = R.drawable.ic_clock,
            label = Format.time(context, reminderAt),
            description = stringResource(R.string.cd_change_time),
            onClick = { showTime = true },
        )
    }

    if (showDate) {
        val today = Format.todayPickerDate()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = Format.toPickerDate(reminderAt).coerceAtLeast(today),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= today
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(Format.withDate(reminderAt, it)) }
                    showDate = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDate = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) { DatePicker(state = state) }
    }

    if (showTime) {
        val state = rememberTimePickerState(
            initialHour = Format.hourOf(reminderAt),
            initialMinute = Format.minuteOf(reminderAt),
            is24Hour = DateFormat.is24HourFormat(context),
        )
        AlertDialog(
            onDismissRequest = { showTime = false },
            confirmButton = {
                TextButton(onClick = {
                    onChange(Format.withTime(reminderAt, state.hour, state.minute))
                    showTime = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showTime = false }) { Text(stringResource(R.string.cancel)) }
            },
            title = { Text(stringResource(R.string.pick_time), style = MaterialTheme.typography.labelLarge) },
            text = { TimePicker(state = state) },
        )
    }
}

@Composable
private fun Pill(icon: Int, label: String, description: String, onClick: () -> Unit) {
    val colors = LocalTypeColors.current.of(ItemType.REMINDER)
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp)
            .clip(CircleShape)
            .background(colors.container)
            .clickable(onClickLabel = description, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QcIcon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.content)
        Text(label, style = MaterialTheme.typography.labelLarge, color = colors.content, maxLines = 1)
    }
}

package com.example.quickcapture.ui.main

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.quickcapture.R
import com.example.quickcapture.appContainer
import com.example.quickcapture.data.AppSettings
import com.example.quickcapture.data.ThemeMode
import com.example.quickcapture.reminders.Notifications
import com.example.quickcapture.ui.components.PillChip
import com.example.quickcapture.ui.components.QcIcon
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onThemeMode: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onTranslucentWidget: (Boolean) -> Unit,
    exportText: suspend () -> String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    // Permission states can change while the user is in system settings, so re-read on every resume.
    var exactAlarms by remember { mutableStateOf(true) }
    var notifications by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) {
        exactAlarms = context.appContainer.reminderScheduler.canScheduleExact()
        notifications = Notifications.canPost(context)
        onPauseOrDispose { }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onBack) { QcIcon(R.drawable.ic_back, stringResource(R.string.cd_back)) }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionTitle(stringResource(R.string.settings_look))
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            PillChip(
                                label = stringResource(
                                    when (mode) {
                                        ThemeMode.SYSTEM -> R.string.theme_system
                                        ThemeMode.LIGHT -> R.string.theme_light
                                        ThemeMode.DARK -> R.string.theme_dark
                                    },
                                ),
                                selected = settings.themeMode == mode,
                                onClick = { onThemeMode(mode) },
                                idleContainer = MaterialTheme.colorScheme.surfaceContainerHigh,
                            )
                        }
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Card {
                    SwitchRow(
                        title = stringResource(R.string.settings_dynamic),
                        body = stringResource(R.string.settings_dynamic_body),
                        checked = settings.dynamicColor,
                        onChange = onDynamicColor,
                    )
                }
            }

            Card {
                SwitchRow(
                    title = stringResource(R.string.settings_translucent),
                    body = stringResource(R.string.settings_translucent_body),
                    checked = settings.translucentWidget,
                    onChange = onTranslucentWidget,
                )
            }

            SectionTitle(stringResource(R.string.settings_reminders))
            Card {
                StatusRow(
                    title = stringResource(R.string.settings_notifications),
                    body = stringResource(if (notifications) R.string.settings_notifications_on else R.string.settings_notifications_off),
                    action = stringResource(R.string.turn_on).takeIf { !notifications },
                    onClick = { context.openNotificationSettings() },
                )
            }
            Card {
                StatusRow(
                    title = stringResource(R.string.settings_exact),
                    body = stringResource(if (exactAlarms) R.string.settings_exact_on else R.string.settings_exact_off),
                    action = stringResource(R.string.allow).takeIf { !exactAlarms },
                    onClick = { context.openExactAlarmSettings() },
                )
            }

            SectionTitle(stringResource(R.string.settings_data))
            Card {
                val nothing = stringResource(R.string.export_nothing)
                val chooserTitle = stringResource(R.string.settings_export)
                StatusRow(
                    title = stringResource(R.string.settings_export),
                    body = stringResource(R.string.settings_export_body),
                    action = stringResource(R.string.export),
                    icon = R.drawable.ic_share,
                    onClick = {
                        scope.launch {
                            val text = exportText()
                            if (text.isBlank()) {
                                snackbar.showSnackbar(nothing)
                            } else {
                                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                                context.startActivity(Intent.createChooser(send, chooserTitle))
                            }
                        }
                    },
                )
            }

            SectionTitle(stringResource(R.string.settings_about))
            Card {
                Text(
                    stringResource(R.string.settings_about_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp).semantics { heading() },
    )
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) { content() }
}

@Composable
private fun SwitchRow(title: String, body: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(16.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** A row that shows a status and, when [action] is set, acts as a button to fix or run it. */
@Composable
private fun StatusRow(title: String, body: String, action: String?, onClick: () -> Unit, icon: Int? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(if (action != null) Modifier.clickable(onClickLabel = action, role = Role.Button, onClick = onClick) else Modifier)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (action != null) {
            Spacer(Modifier.width(16.dp))
            if (icon != null) {
                QcIcon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            } else {
                Text(action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

private fun Context.openNotificationSettings() {
    startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
    )
}

private fun Context.openExactAlarmSettings() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    startActivity(
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", packageName, null)),
    )
}

package com.example.quickcapture.ui.main

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.quickcapture.R
import com.example.quickcapture.ai.AssistAction
import com.example.quickcapture.ai.AssistAvailability
import com.example.quickcapture.appContainer
import com.example.quickcapture.data.AppSettings
import com.example.quickcapture.data.ThemeMode
import com.example.quickcapture.data.WidgetBackground
import com.example.quickcapture.reminders.Notifications
import com.example.quickcapture.ui.components.AuraBackdrop
import com.example.quickcapture.ui.components.PhotoThumbnail
import com.example.quickcapture.ui.components.PillChip
import com.example.quickcapture.ui.components.QcIcon
import com.example.quickcapture.ui.theme.LocalTypeColors
import com.example.quickcapture.widget.WidgetBackdrops
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onThemeMode: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onTranslucentWidget: (Boolean) -> Unit,
    onWidgetBackground: (WidgetBackground) -> Unit,
    onWidgetPhoto: (Uri) -> Unit,
    onWidgetPhotoBlur: (Boolean) -> Unit,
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

    val pickWidgetPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onWidgetPhoto(uri)
    }

    // Null while the phone is still being asked.
    val writingHelp by produceState<AssistAvailability?>(null) {
        val assistant = context.appContainer.textAssistant
        val states = AssistAction.entries.map { assistant.availability(it) }
        value = when {
            AssistAvailability.READY in states -> AssistAvailability.READY
            AssistAvailability.NEEDS_DOWNLOAD in states -> AssistAvailability.NEEDS_DOWNLOAD
            else -> AssistAvailability.UNAVAILABLE
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    // The same glows as the home screen, but fainter: this screen is for reading, not for show.
    AuraBackdrop(
        colors = listOf(MaterialTheme.colorScheme.primaryContainer, LocalTypeColors.current.voice.container),
        strength = 0.45f,
    )
    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) { QcIcon(R.drawable.ic_back, stringResource(R.string.cd_back)) }
                },
            )
        },
    ) { padding ->
        Column(
            // Only the top is held back: the list scrolls on behind the gesture bar and ends above it.
            modifier = Modifier
                .padding(top = padding.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .padding(bottom = padding.calculateBottomPadding()),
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

            SectionTitle(stringResource(R.string.settings_widget))
            Card {
                Text(
                    stringResource(R.string.settings_widget_background),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
                )
                WidgetBackgroundPicker(
                    selected = settings.widgetBackground,
                    photoPath = settings.widgetPhotoPath,
                    onSelect = onWidgetBackground,
                )
                StatusRow(
                    title = stringResource(R.string.settings_widget_photo),
                    body = stringResource(R.string.settings_widget_photo_body),
                    action = stringResource(
                        if (settings.widgetPhotoPath == null) R.string.choose else R.string.change,
                    ),
                    onClick = {
                        pickWidgetPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                )
                if (settings.widgetBackground == WidgetBackground.PHOTO) {
                    SwitchRow(
                        title = stringResource(R.string.settings_widget_blur),
                        body = stringResource(R.string.settings_widget_blur_body),
                        checked = settings.widgetPhotoBlur,
                        onChange = onWidgetPhotoBlur,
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

            SectionTitle(stringResource(R.string.settings_writing_help))
            Card {
                StatusRow(
                    title = stringResource(R.string.settings_writing_help_title),
                    body = stringResource(
                        when (writingHelp) {
                            AssistAvailability.READY -> R.string.settings_writing_help_ready
                            AssistAvailability.NEEDS_DOWNLOAD -> R.string.settings_writing_help_download
                            AssistAvailability.UNAVAILABLE -> R.string.settings_writing_help_unavailable
                            null -> R.string.settings_writing_help_checking
                        },
                    ),
                    action = null,
                    onClick = {},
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
}

/** One tile per background: the plain colour, the built-in pictures and, once chosen, the user's photo. */
@Composable
private fun WidgetBackgroundPicker(
    selected: WidgetBackground,
    photoPath: String?,
    onSelect: (WidgetBackground) -> Unit,
) {
    val choices = remember(photoPath) {
        WidgetBackground.entries.filter { it != WidgetBackground.PHOTO || photoPath != null }
    }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(choices, key = { it.name }) { choice ->
            val isSelected = choice == selected
            val shape = RoundedCornerShape(18.dp)
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(choice) }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = shape,
                        )
                        .padding(if (isSelected) 6.dp else 1.dp)
                        .clip(RoundedCornerShape(if (isSelected) 12.dp else 17.dp))
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        choice == WidgetBackground.PHOTO && photoPath != null ->
                            PhotoThumbnail(path = photoPath, contentDescription = null, modifier = Modifier.size(72.dp))
                        choice.isPreset -> {
                            val picture = remember(choice) { WidgetBackdrops.preset(choice, side = 96)?.asImageBitmap() }
                            if (picture != null) {
                                Image(
                                    bitmap = picture,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(72.dp),
                                )
                            }
                        }
                    }
                    if (isSelected) {
                        Box(
                            modifier = Modifier.size(24.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            QcIcon(
                                R.drawable.ic_check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
                Text(
                    stringResource(choice.labelRes()),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }
    }
}

private fun WidgetBackground.labelRes(): Int = when (this) {
    WidgetBackground.PLAIN -> R.string.widget_bg_plain
    WidgetBackground.DAWN -> R.string.widget_bg_dawn
    WidgetBackground.LAGOON -> R.string.widget_bg_lagoon
    WidgetBackground.BLOSSOM -> R.string.widget_bg_blossom
    WidgetBackground.MEADOW -> R.string.widget_bg_meadow
    WidgetBackground.DUSK -> R.string.widget_bg_dusk
    WidgetBackground.SUNSET -> R.string.widget_bg_sunset
    WidgetBackground.PHOTO -> R.string.widget_bg_photo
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

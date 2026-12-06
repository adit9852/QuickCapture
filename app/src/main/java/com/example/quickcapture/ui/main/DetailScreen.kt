package com.example.quickcapture.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.selection.toggleable
import com.example.quickcapture.R
import com.example.quickcapture.ai.AssistAction
import com.example.quickcapture.ai.AssistAvailability
import com.example.quickcapture.ai.AssistFailure
import com.example.quickcapture.ai.AssistProgress
import com.example.quickcapture.appContainer
import com.example.quickcapture.audio.VoicePlayer
import com.example.quickcapture.data.Item
import com.example.quickcapture.data.ItemType
import com.example.quickcapture.ui.components.AuraBackdrop
import com.example.quickcapture.ui.components.PhotoStrip
import com.example.quickcapture.ui.components.PhotoViewer
import com.example.quickcapture.ui.components.PillButton
import com.example.quickcapture.ui.components.QcIcon
import com.example.quickcapture.ui.components.ReminderPills
import com.example.quickcapture.ui.components.SketchImage
import com.example.quickcapture.ui.components.TypeChip
import com.example.quickcapture.ui.components.rememberPhotoPickers
import com.example.quickcapture.ui.theme.LocalTypeColors
import com.example.quickcapture.util.Format
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val EDIT_TYPES = listOf(ItemType.IDEA, ItemType.TASK, ItemType.SHOPPING, ItemType.REMINDER)

/** Loads one item and shows the editor. Closes itself if the item no longer exists. */
@Composable
fun DetailScreen(itemId: Long, viewModel: MainViewModel, player: VoicePlayer, onClose: () -> Unit) {
    var item by remember(itemId) { mutableStateOf<Item?>(null) }
    LaunchedEffect(itemId) {
        val loaded = viewModel.getItem(itemId)
        if (loaded == null) onClose() else item = loaded
    }
    val loaded = item
    if (loaded == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
    } else {
        DetailEditor(
            original = loaded,
            player = player,
            onSave = viewModel::saveEdit,
            onPinned = { viewModel.setPinned(loaded.id, it) },
            onDelete = {
                player.stop()
                viewModel.delete(loaded.id)
                onClose()
            },
            onClose = onClose,
        )
    }
}

/**
 * Edit screen. Leaving with back saves valid changes, like a notes app;
 * the Save button does the same and is there for clarity.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailEditor(
    original: Item,
    player: VoicePlayer,
    onSave: (Item) -> Unit,
    onPinned: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var text by rememberSaveable { mutableStateOf(original.text) }
    var type by rememberSaveable { mutableStateOf(original.type) }
    var done by rememberSaveable { mutableStateOf(original.done) }
    var pinned by rememberSaveable { mutableStateOf(original.pinned) }
    var reminderAt by rememberSaveable { mutableLongStateOf(original.reminderAt ?: Format.nextFullHour()) }
    var photos by rememberSaveable { mutableStateOf<List<String>>(ArrayList(original.photos)) }
    /** Index of the photo shown full screen, if any. */
    var viewing by rememberSaveable { mutableStateOf<Int?>(null) }

    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val photoStore = remember { context.appContainer.photoStore }
    val noCameraMessage = stringResource(R.string.no_camera_app)
    val pickers = rememberPhotoPickers(
        store = photoStore,
        onAdded = { photos = ArrayList(photos + it) },
        onNoCamera = { scope.launch { snackbar.showSnackbar(noCameraMessage) } },
    )

    // After a long time away with unsaved photos, the app's clean-up may have removed their
    // files. Such a photo is dropped here instead of being saved as an empty frame.
    LaunchedEffect(Unit) {
        val kept = withContext(Dispatchers.IO) { photos.filter { it in original.photos || File(it).exists() } }
        if (kept.size != photos.size) photos = ArrayList(photos.filter { it in kept })
    }

    // Writing help. The buttons only appear on phones that have an on-device language model.
    val assistant = remember { context.appContainer.textAssistant }
    val canProofread by produceState(false) {
        value = assistant.availability(AssistAction.PROOFREAD) != AssistAvailability.UNAVAILABLE
    }
    val canSummarize by produceState(false) {
        value = assistant.availability(AssistAction.SUMMARIZE) != AssistAvailability.UNAVAILABLE
    }
    var assist by remember { mutableStateOf<AssistUi?>(null) }
    var assistJob by remember { mutableStateOf<Job?>(null) }
    val replacedMessage = stringResource(R.string.assist_replaced)
    val undoLabel = stringResource(R.string.undo)

    fun runAssist(action: AssistAction) {
        val source = text
        assistJob?.cancel()
        assist = AssistUi.Running(action)
        assistJob = scope.launch {
            assistant.run(action, source).collect { step ->
                assist = when (step) {
                    is AssistProgress.Downloading -> AssistUi.Running(action, downloading = true, fraction = step.fraction)
                    AssistProgress.Working -> AssistUi.Running(action)
                    is AssistProgress.Done -> AssistUi.Result(
                        action = action,
                        text = step.text,
                        unchanged = action == AssistAction.PROOFREAD && step.text.trim() == source.trim(),
                    )
                    is AssistProgress.Failed -> AssistUi.Failed(action, step.reason)
                }
            }
            // The model went quiet without an answer: say so instead of spinning for ever.
            if (assist is AssistUi.Running) assist = AssistUi.Failed(action, AssistFailure.OTHER)
        }
    }

    fun closeAssist() {
        assistJob?.cancel()
        assist = null
    }

    /** Puts the suggestion into the note and offers a way back, because the old text is gone otherwise. */
    fun applyAssist(newText: String) {
        val before = text
        text = newText
        closeAssist()
        // An earlier Undo would no longer lead back to what is on screen now.
        snackbar.currentSnackbarData?.dismiss()
        scope.launch {
            val result = snackbar.showSnackbar(replacedMessage, actionLabel = undoLabel, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed && text == newText) text = before
        }
    }

    val isVoice = original.type == ItemType.VOICE
    val canSave = isVoice || original.imagePath != null || photos.isNotEmpty() || text.isNotBlank()

    fun saveAndClose() {
        val edited = original.copy(
            text = text,
            type = type,
            done = done,
            pinned = pinned,
            reminderAt = reminderAt.takeIf { type == ItemType.REMINDER },
            photos = photos.toList(),
        )
        if (canSave && edited != original.copy(pinned = pinned)) onSave(edited)
        onClose()
    }
    BackHandler(onBack = ::saveAndClose)

    // A wash in the colour of the note's type, which follows the type chips.
    val wash by animateColorAsState(
        targetValue = LocalTypeColors.current.of(if (isVoice) ItemType.VOICE else type).container,
        animationSpec = tween(durationMillis = 350),
        label = "wash",
    )
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AuraBackdrop(colors = listOf(wash), strength = 0.6f)

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                TopAppBar(
                    title = {},
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                    ),
                    navigationIcon = {
                        IconButton(onClick = ::saveAndClose) { QcIcon(R.drawable.ic_back, stringResource(R.string.cd_back)) }
                    },
                    actions = {
                        IconButton(onClick = {
                            pinned = !pinned
                            onPinned(pinned)
                        }) {
                            QcIcon(
                                R.drawable.ic_pin,
                                stringResource(if (pinned) R.string.cd_unpin else R.string.cd_pin),
                                tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = onDelete) { QcIcon(R.drawable.ic_trash, stringResource(R.string.cd_delete)) }
                    },
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (isVoice) {
                    VoicePlayerBar(original, player)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EDIT_TYPES.forEach { TypeChip(type = it, selected = type == it, onClick = { type = it }) }
                    }
                }

                original.imagePath?.let { path ->
                    SketchImage(path = path, contentDescription = stringResource(R.string.cd_sketch))
                }

                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                    textStyle = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    decorationBox = { inner ->
                        Box {
                            if (text.isEmpty()) {
                                Text(
                                    stringResource(if (isVoice) R.string.voice_title_hint else R.string.quick_write_hint),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            inner()
                        }
                    },
                )

                if (!isVoice && text.isNotBlank() && (canProofread || canSummarize)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (canProofread) {
                            PillButton(
                                label = stringResource(R.string.assist_fix),
                                icon = R.drawable.ic_sparkle,
                                container = MaterialTheme.colorScheme.primaryContainer,
                                content = MaterialTheme.colorScheme.onPrimaryContainer,
                                onClick = { runAssist(AssistAction.PROOFREAD) },
                            )
                        }
                        if (canSummarize) {
                            PillButton(
                                label = stringResource(R.string.assist_summarise),
                                icon = R.drawable.ic_sparkle,
                                container = MaterialTheme.colorScheme.primaryContainer,
                                content = MaterialTheme.colorScheme.onPrimaryContainer,
                                onClick = { runAssist(AssistAction.SUMMARIZE) },
                            )
                        }
                    }
                }

                if (photos.isNotEmpty() || pickers.importing) {
                    PhotoStrip(
                        photos = photos,
                        pending = pickers.importing,
                        onOpen = { viewing = it },
                        onRemove = { path ->
                            photos = ArrayList(photos - path)
                            // A photo that was added just now and never saved has no other owner.
                            if (path !in original.photos) scope.launch { photoStore.delete(listOf(path)) }
                        },
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (pickers.hasCamera) {
                        PillButton(stringResource(R.string.add_photo_camera), icon = R.drawable.ic_camera, onClick = pickers.takePhoto)
                    }
                    PillButton(stringResource(R.string.add_photo_gallery), icon = R.drawable.ic_image, onClick = pickers.pickFromGallery)
                }

                if (type == ItemType.REMINDER) {
                    ReminderPills(reminderAt = reminderAt, onChange = { reminderAt = it })
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium)
                        .toggleable(value = done, role = Role.Switch, onValueChange = { done = it })
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.mark_as_done),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = done, onCheckedChange = null)
                }

                Text(
                    stringResource(R.string.created_at, Format.dayAndTime(context, original.createdAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Button(
                    onClick = ::saveAndClose,
                    // Photos that are still being copied in would be left out.
                    enabled = canSave && !pickers.importing,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = CircleShape,
                ) { Text(stringResource(R.string.save), style = MaterialTheme.typography.labelLarge) }
            }
        }
    }

    viewing?.let { index ->
        if (index in photos.indices) PhotoViewer(photos = photos, startIndex = index, onClose = { viewing = null })
    }

    assist?.let { state ->
        AssistSheet(
            state = state,
            onReplace = ::applyAssist,
            onAddAbove = { summary -> applyAssist(summary + "\n\n" + text) },
            onDismiss = ::closeAssist,
        )
    }
}

@Composable
private fun VoicePlayerBar(item: Item, player: VoicePlayer) {
    val playback by player.state.collectAsStateWithLifecycle()
    val mine = playback.itemId == item.id
    val playing = mine && playback.isPlaying
    val colors = LocalTypeColors.current.voice

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.container, MaterialTheme.shapes.medium)
            .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { player.toggle(item) }) {
            QcIcon(
                if (playing) R.drawable.ic_pause else R.drawable.ic_play,
                stringResource(if (playing) R.string.cd_pause else R.string.cd_play),
                modifier = Modifier.size(24.dp),
                tint = colors.content,
            )
        }
        LinearProgressIndicator(
            progress = { if (mine) playback.progress else 0f },
            modifier = Modifier.weight(1f),
            color = colors.content,
            trackColor = colors.content.copy(alpha = 0.2f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            Format.duration(if (mine) playback.positionMs else item.audioDurationMs ?: 0),
            style = MaterialTheme.typography.labelLarge,
            color = colors.content,
        )
    }
}

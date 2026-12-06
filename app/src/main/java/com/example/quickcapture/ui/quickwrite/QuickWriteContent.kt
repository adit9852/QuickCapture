package com.example.quickcapture.ui.quickwrite

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.quickcapture.R
import com.example.quickcapture.data.ItemType
import com.example.quickcapture.ui.components.InkPad
import com.example.quickcapture.ui.components.InkState
import com.example.quickcapture.ui.components.PhotoPickers
import com.example.quickcapture.ui.components.PhotoStrip
import com.example.quickcapture.ui.components.QcIcon
import com.example.quickcapture.ui.components.ReminderPills
import com.example.quickcapture.ui.components.TypeChip
import com.example.quickcapture.ui.theme.CaptureColors
import com.example.quickcapture.ui.theme.QuickWriteTextStyle

/** Types offered in the pen dialog. Voice notes have their own mic button. */
private val WRITE_TYPES = listOf(ItemType.IDEA, ItemType.TASK, ItemType.SHOPPING, ItemType.REMINDER)

object QuickWriteTags {
    const val FIELD = "quick_write_field"
    const val SAVE = "quick_write_save"
    const val DRAW = "quick_write_draw"
    const val CAMERA = "quick_write_camera"
    const val GALLERY = "quick_write_gallery"
}

/**
 * The pen dialog: a pure-black card docked above the keyboard.
 * Stateless, so it can be previewed and UI-tested without a database.
 */
@Composable
fun QuickWriteContent(
    state: QuickWriteState,
    onTextChange: (String) -> Unit,
    onTypeChange: (ItemType) -> Unit,
    onReminderChange: (Long) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    ink: InkState = remember { InkState() },
    onToggleDrawing: () -> Unit = {},
    /** Camera and gallery buttons; left out when null. */
    pickers: PhotoPickers? = null,
    onRemovePhoto: (String) -> Unit = {},
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    // Keyboard for typing, no keyboard for handwriting. Runs on open and on every switch.
    LaunchedEffect(state.drawing) {
        if (state.drawing) {
            keyboard?.hide()
        } else {
            focus.requestFocus()
            keyboard?.show()
        }
    }

    // The field keeps its own cursor. When text arrives from outside (a restored draft),
    // the cursor goes to the end so the user can carry on typing.
    var field by remember { mutableStateOf(TextFieldValue(state.text, TextRange(state.text.length))) }
    if (field.text != state.text) field = TextFieldValue(state.text, TextRange(state.text.length))

    Box(
        modifier = modifier
            .fillMaxSize()
            // Tapping the dimmed area closes the dialog (the text is kept as a draft).
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = stringResource(R.string.cd_close),
                onClick = onDismiss,
            )
            .systemBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier.padding(12.dp).widthIn(max = 560.dp).fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = CaptureColors.Card,
            contentColor = CaptureColors.Text,
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.drawing) {
                    if (state.text.isNotBlank()) {
                        // Text typed before switching stays with the note as its caption.
                        Text(
                            state.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CaptureColors.Hint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    InkPad(state = ink, modifier = Modifier.fillMaxWidth().height(220.dp))
                } else BasicTextField(
                    value = field,
                    onValueChange = {
                        field = it
                        if (it.text != state.text) onTextChange(it.text)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp, max = 190.dp)
                        .focusRequester(focus)
                        .testTag(QuickWriteTags.FIELD),
                    textStyle = QuickWriteTextStyle.copy(color = CaptureColors.Text),
                    cursorBrush = SolidColor(CaptureColors.Save),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    decorationBox = { inner ->
                        Box {
                            if (state.text.isEmpty()) {
                                Text(
                                    stringResource(R.string.quick_write_hint),
                                    style = QuickWriteTextStyle,
                                    color = CaptureColors.Hint,
                                )
                            }
                            inner()
                        }
                    },
                )

                if (state.photos.isNotEmpty() || pickers?.importing == true) {
                    PhotoStrip(
                        photos = state.photos,
                        pending = pickers?.importing == true,
                        tile = 64.dp,
                        placeholder = CaptureColors.ChipIdle,
                        onRemove = onRemovePhoto,
                    )
                }

                AnimatedVisibility(visible = state.type == ItemType.REMINDER) {
                    ReminderPills(reminderAt = state.reminderAt, onChange = onReminderChange)
                }

                // Wraps onto a second line on narrow screens or with large fonts, so no chip is hidden.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WRITE_TYPES.forEach { type ->
                        TypeChip(
                            type = type,
                            selected = state.type == type,
                            onClick = { onTypeChange(type) },
                            idleContainer = CaptureColors.ChipIdle,
                            idleContent = CaptureColors.ChipIdleText,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Switch between typing and handwriting. A stylus switches to handwriting by itself.
                    IconButton(onClick = onToggleDrawing, modifier = Modifier.testTag(QuickWriteTags.DRAW)) {
                        QcIcon(
                            if (state.drawing) R.drawable.ic_keyboard else R.drawable.ic_draw,
                            stringResource(if (state.drawing) R.string.cd_use_keyboard else R.string.cd_use_pen),
                            tint = CaptureColors.ChipIdleText,
                        )
                    }
                    if (pickers != null) {
                        if (pickers.hasCamera) {
                            IconButton(onClick = pickers.takePhoto, modifier = Modifier.testTag(QuickWriteTags.CAMERA)) {
                                QcIcon(R.drawable.ic_camera, stringResource(R.string.cd_add_photo_camera), tint = CaptureColors.ChipIdleText)
                            }
                        }
                        IconButton(onClick = pickers.pickFromGallery, modifier = Modifier.testTag(QuickWriteTags.GALLERY)) {
                            QcIcon(R.drawable.ic_image, stringResource(R.string.cd_add_photo_gallery), tint = CaptureColors.ChipIdleText)
                        }
                    }
                    if (state.draftRestored && !state.drawing) {
                        Text(
                            stringResource(R.string.draft_restored),
                            style = MaterialTheme.typography.labelMedium,
                            color = CaptureColors.Hint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    Button(
                        onClick = onSave,
                        // Photos that are still being copied in would be left out of the note.
                        enabled = (if (state.drawing) !ink.isEmpty else state.canSave) && pickers?.importing != true,
                        modifier = Modifier.heightIn(min = 48.dp).testTag(QuickWriteTags.SAVE),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CaptureColors.Save,
                            contentColor = CaptureColors.OnSave,
                            disabledContainerColor = CaptureColors.ChipIdle,
                            disabledContentColor = CaptureColors.Hint,
                        ),
                    ) {
                        Text(stringResource(R.string.save), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

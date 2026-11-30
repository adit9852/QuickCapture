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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.quickcapture.R
import com.example.quickcapture.data.ItemType
import com.example.quickcapture.ui.components.ReminderPills
import com.example.quickcapture.ui.components.TypeChip
import com.example.quickcapture.ui.theme.CaptureColors
import com.example.quickcapture.ui.theme.QuickWriteTextStyle

/** Types offered in the pen dialog. Voice notes have their own mic button. */
private val WRITE_TYPES = listOf(ItemType.IDEA, ItemType.TASK, ItemType.SHOPPING, ItemType.REMINDER)

object QuickWriteTags {
    const val FIELD = "quick_write_field"
    const val SAVE = "quick_write_save"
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
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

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
                BasicTextField(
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
                    if (state.draftRestored) {
                        Text(
                            stringResource(R.string.draft_restored),
                            style = MaterialTheme.typography.labelMedium,
                            color = CaptureColors.Hint,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = onSave,
                        enabled = state.canSave,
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

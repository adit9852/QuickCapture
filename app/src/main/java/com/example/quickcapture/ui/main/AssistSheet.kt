package com.example.quickcapture.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quickcapture.R
import com.example.quickcapture.ai.AssistAction
import com.example.quickcapture.ai.AssistFailure
import com.example.quickcapture.ui.components.QcIcon

/** What the writing-help sheet is showing. */
sealed interface AssistUi {
    val action: AssistAction

    /** [downloading] is true while the phone fetches its language model; [fraction] is 0..1 once known. */
    data class Running(override val action: AssistAction, val downloading: Boolean = false, val fraction: Float? = null) : AssistUi

    /** [unchanged] means the proofreader found nothing to fix. */
    data class Result(override val action: AssistAction, val text: String, val unchanged: Boolean) : AssistUi

    data class Failed(override val action: AssistAction, val reason: AssistFailure) : AssistUi
}

/**
 * Bottom sheet for "Fix mistakes" and "Summarise". The result is only a suggestion:
 * nothing in the note changes until the user picks one of the buttons.
 *
 * @param onReplace put the suggestion in place of the note's text
 * @param onAddAbove keep the note and put the summary above it
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistSheet(
    state: AssistUi,
    onReplace: (String) -> Unit,
    onAddAbove: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp).padding(bottom = 16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                QcIcon(R.drawable.ic_sparkle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Text(
                    stringResource(
                        when (state.action) {
                            AssistAction.PROOFREAD -> R.string.assist_fix
                            AssistAction.SUMMARIZE -> R.string.assist_summary_title
                        },
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
            }

            when (state) {
                is AssistUi.Running -> {
                    Text(
                        stringResource(
                            when {
                                state.downloading -> R.string.assist_downloading
                                state.action == AssistAction.PROOFREAD -> R.string.assist_working_fix
                                else -> R.string.assist_working_summary
                            },
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val fraction = state.fraction
                    if (fraction != null) {
                        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.size(8.dp))
                }

                is AssistUi.Result -> if (state.unchanged) {
                    Message(stringResource(R.string.assist_no_mistakes))
                    SheetButtons { PrimaryButton(stringResource(R.string.ok), onDismiss) }
                } else {
                    SelectionContainer {
                        Text(
                            state.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.medium)
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                        )
                    }
                    SheetButtons {
                        if (state.action == AssistAction.SUMMARIZE) {
                            FilledTonalButton(
                                onClick = { onReplace(state.text) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = CircleShape,
                            ) { Text(stringResource(R.string.assist_replace_note), style = MaterialTheme.typography.labelLarge) }
                            PrimaryButton(stringResource(R.string.assist_add_above)) { onAddAbove(state.text) }
                        } else {
                            FilledTonalButton(
                                onClick = onDismiss,
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = CircleShape,
                            ) { Text(stringResource(R.string.cancel), style = MaterialTheme.typography.labelLarge) }
                            PrimaryButton(stringResource(R.string.assist_use_fix)) { onReplace(state.text) }
                        }
                    }
                }

                is AssistUi.Failed -> {
                    Message(
                        stringResource(
                            when (state.reason) {
                                AssistFailure.TOO_SHORT -> R.string.assist_too_short
                                AssistFailure.TOO_LONG -> R.string.assist_too_long
                                AssistFailure.BUSY -> R.string.assist_busy
                                AssistFailure.NO_SPACE -> R.string.assist_no_space
                                AssistFailure.UNAVAILABLE -> R.string.assist_unavailable
                                AssistFailure.OTHER -> R.string.assist_failed
                            },
                        ),
                    )
                    SheetButtons { PrimaryButton(stringResource(R.string.ok), onDismiss) }
                }
            }

            Text(
                stringResource(R.string.assist_private),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Message(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun SheetButtons(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun PrimaryButton(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp), shape = CircleShape) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

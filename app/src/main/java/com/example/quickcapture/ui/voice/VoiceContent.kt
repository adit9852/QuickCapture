package com.example.quickcapture.ui.voice

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quickcapture.R
import com.example.quickcapture.data.ItemType
import com.example.quickcapture.ui.components.QcIcon
import com.example.quickcapture.ui.components.TypeBadge
import com.example.quickcapture.ui.theme.CaptureColors
import com.example.quickcapture.ui.theme.LocalTypeColors
import com.example.quickcapture.util.Format

/** What the recorder card should show about the microphone permission. */
enum class MicPermission { GRANTED, EXPLAIN, BLOCKED }

/** The voice recorder card: permission explanation, or timer + waveform while recording. */
@Composable
fun VoiceContent(
    permission: MicPermission,
    state: VoiceState,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
    onStop: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = stringResource(R.string.cd_close),
                onClick = onDismiss,
            )
            .systemBarsPadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier.padding(12.dp).widthIn(max = 560.dp).fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = CaptureColors.Card,
            contentColor = CaptureColors.Text,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when {
                    permission == MicPermission.EXPLAIN -> Message(
                        title = stringResource(R.string.mic_explain_title),
                        body = stringResource(R.string.mic_explain_body),
                        button = stringResource(R.string.mic_allow),
                        onButton = onAllow,
                        onCancel = onDismiss,
                    )
                    permission == MicPermission.BLOCKED -> Message(
                        title = stringResource(R.string.mic_blocked_title),
                        body = stringResource(R.string.mic_blocked_body),
                        button = stringResource(R.string.open_settings),
                        onButton = onOpenSettings,
                        onCancel = onDismiss,
                    )
                    state.phase == VoicePhase.FAILED -> Message(
                        title = stringResource(R.string.mic_failed_title),
                        body = stringResource(R.string.mic_failed_body),
                        button = stringResource(R.string.try_again),
                        onButton = onRetry,
                        onCancel = onDismiss,
                    )
                    else -> Recording(state, onStop, onDiscard)
                }
            }
        }
    }
}

@Composable
private fun Recording(state: VoiceState, onStop: () -> Unit, onDiscard: () -> Unit) {
    val pink = LocalTypeColors.current.of(ItemType.VOICE)
    val timeLabel = Format.duration(state.elapsedMs)
    val recordingLabel = stringResource(R.string.recording)

    Text(
        recordingLabel,
        style = MaterialTheme.typography.labelLarge,
        color = pink.container,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
    Text(
        timeLabel,
        fontSize = 40.sp,
        style = MaterialTheme.typography.displaySmall,
        // Announce the timer on focus only, not every tick.
        modifier = Modifier.clearAndSetSemantics { contentDescription = timeLabel },
    )
    Waveform(levels = state.levels, color = pink.container, modifier = Modifier.fillMaxWidth().height(64.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onDiscard, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.discard), color = CaptureColors.ChipIdleText)
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onStop,
            modifier = Modifier.heightIn(min = 48.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = pink.container, contentColor = pink.content),
        ) {
            QcIcon(R.drawable.ic_stop, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.stop_and_save), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Bars growing from the centre line; the newest sample is on the right. */
@Composable
private fun Waveform(levels: List<Float>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.clearAndSetSemantics { }) {
        val slots = 48
        val step = size.width / slots
        val bar = step * 0.5f
        val offset = slots - levels.size
        for (i in 0 until slots) {
            val level = levels.getOrNull(i - offset) ?: 0f
            val h = (size.height * level).coerceAtLeast(bar)
            val x = step * i + step / 2
            drawLine(
                color = color.copy(alpha = if (i < offset) 0.3f else 1f),
                start = Offset(x, (size.height - h) / 2),
                end = Offset(x, (size.height + h) / 2),
                strokeWidth = bar,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun Message(title: String, body: String, button: String, onButton: () -> Unit, onCancel: () -> Unit) {
    TypeBadge(ItemType.VOICE, size = 56.dp)
    Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
    Text(body, style = MaterialTheme.typography.bodyLarge, color = CaptureColors.ChipIdleText, textAlign = TextAlign.Center)
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.not_now), color = CaptureColors.ChipIdleText)
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onButton,
            modifier = Modifier.heightIn(min = 48.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = CaptureColors.Save, contentColor = CaptureColors.OnSave),
        ) { Text(button, style = MaterialTheme.typography.labelLarge) }
    }
}

package com.example.quickcapture.ui.main

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.quickcapture.R
import com.example.quickcapture.audio.Playback
import com.example.quickcapture.data.Item
import com.example.quickcapture.data.ItemType
import com.example.quickcapture.ui.components.QcIcon
import com.example.quickcapture.ui.components.SketchImage
import com.example.quickcapture.ui.components.TypeBadge
import com.example.quickcapture.ui.theme.LocalTypeColors
import com.example.quickcapture.util.Format

/** One item in the main list. */
@Composable
fun ItemCard(
    item: Item,
    playback: Playback,
    onClick: () -> Unit,
    onToggleDone: () -> Unit,
    onTogglePin: () -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val typeColors = LocalTypeColors.current.of(item.type)
    val isThisPlaying = playback.itemId == item.id

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                item.type.isCheckable -> {
                    // Tick springs a little when it flips.
                    val scale by animateFloatAsState(
                        targetValue = if (item.done) 1.1f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "tick",
                    )
                    IconButton(onClick = onToggleDone) {
                        QcIcon(
                            if (item.done) R.drawable.ic_task else R.drawable.ic_box,
                            contentDescription = stringResource(
                                if (item.done) R.string.cd_mark_not_done else R.string.cd_mark_done,
                            ),
                            modifier = Modifier.scale(scale),
                            tint = typeColors.content.takeIf { !item.done } ?: MaterialTheme.colorScheme.outline,
                        )
                    }
                }
                item.type == ItemType.VOICE -> {
                    val playing = isThisPlaying && playback.isPlaying
                    // The pastel badge itself is the play/pause button.
                    IconButton(onClick = onTogglePlay) {
                        Box(
                            modifier = Modifier.size(40.dp).background(typeColors.container, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            QcIcon(
                                if (playing) R.drawable.ic_pause else R.drawable.ic_play,
                                contentDescription = stringResource(if (playing) R.string.cd_pause else R.string.cd_play),
                                modifier = Modifier.size(20.dp),
                                tint = typeColors.content,
                            )
                        }
                    }
                }
                else -> Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { TypeBadge(item.type, size = 40.dp) }
            }

            Spacer(Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f).alpha(if (item.done) 0.6f else 1f)) {
                Text(
                    text = item.text.ifBlank { stringResource(R.string.voice_note_default) },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (item.done) TextDecoration.LineThrough else null,
                )
                Text(
                    text = metaLine(item, context),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                item.imagePath?.let { path ->
                    SketchImage(
                        path = path,
                        contentDescription = stringResource(R.string.cd_sketch),
                        // Width-limited so the picture keeps its shape and never grows taller than a few lines.
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp).widthIn(max = 280.dp),
                    )
                }
                if (isThisPlaying) {
                    LinearProgressIndicator(
                        progress = { playback.progress },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        color = typeColors.content,
                        trackColor = typeColors.container,
                    )
                }
            }

            IconButton(onClick = onTogglePin) {
                QcIcon(
                    R.drawable.ic_pin,
                    contentDescription = stringResource(if (item.pinned) R.string.cd_unpin else R.string.cd_pin),
                    tint = if (item.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

/** "14:05 · Today, 18:00 · 0:42" – created time, reminder time and voice length, as available. */
private fun metaLine(item: Item, context: android.content.Context): String = buildList {
    add(Format.short(context, item.createdAt))
    item.reminderAt?.let { add(context.getString(R.string.meta_reminder, Format.dayAndTime(context, it))) }
    item.audioDurationMs?.let { add(Format.duration(it)) }
    if (item.pinned) add(context.getString(R.string.meta_pinned))
}.joinToString(" · ")

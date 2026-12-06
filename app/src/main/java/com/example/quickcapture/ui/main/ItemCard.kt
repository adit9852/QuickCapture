package com.example.quickcapture.ui.main

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.quickcapture.R
import com.example.quickcapture.audio.Playback
import com.example.quickcapture.data.Item
import com.example.quickcapture.data.ItemType
import com.example.quickcapture.ui.components.PhotoThumbnail
import com.example.quickcapture.ui.components.QcIcon
import com.example.quickcapture.ui.components.SketchImage
import com.example.quickcapture.ui.components.TypeBadge
import com.example.quickcapture.ui.theme.LocalTypeColors
import com.example.quickcapture.util.Format
import com.example.quickcapture.util.displayText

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
        // A hairline keeps the card apart from the ground, which is nearly the same colour.
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
    ) {
        // Beside a picture the badge and pin stay level with the first line of text.
        val hasPicture = item.imagePath != null || item.photos.isNotEmpty()
        Row(
            modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = if (hasPicture) Alignment.Top else Alignment.CenterVertically,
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
                    text = item.displayText(context),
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
                if (item.photos.isNotEmpty()) PhotoPreview(item.photos)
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

/**
 * The first few photos of a note. One photo is shown as a wide picture, two or three share the
 * width; the last one counts the photos that did not fit.
 */
@Composable
private fun PhotoPreview(photos: List<String>) {
    val shown = photos.take(PREVIEW_PHOTOS)
    val hidden = photos.size - shown.size
    Row(
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp).widthIn(max = 360.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val ratio = when (shown.size) {
            1 -> 16f / 9f
            2 -> 4f / 3f
            else -> 1f
        }
        shown.forEachIndexed { index, path ->
            Box(Modifier.weight(1f).aspectRatio(ratio), contentAlignment = Alignment.Center) {
                PhotoThumbnail(
                    path = path,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    // A single wide picture is shown much larger than a square in a row of three.
                    maxSide = if (shown.size == 1) 720 else 400,
                    corner = PreviewCorner,
                )
                if (hidden > 0 && index == shown.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(PreviewCorner)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("+$hidden", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                }
            }
        }
    }
}

private val PreviewCorner = 14.dp
private const val PREVIEW_PHOTOS = 3

/** "14:05 · Today, 18:00 · 0:42" – created time, reminder time and voice length, as available. */
private fun metaLine(item: Item, context: android.content.Context): String = buildList {
    add(Format.short(context, item.createdAt))
    item.reminderAt?.let { add(context.getString(R.string.meta_reminder, Format.dayAndTime(context, it))) }
    item.audioDurationMs?.let { add(Format.duration(it)) }
    if (item.photos.isNotEmpty()) {
        add(context.resources.getQuantityString(R.plurals.meta_photos, item.photos.size, item.photos.size))
    }
    if (item.pinned) add(context.getString(R.string.meta_pinned))
}.joinToString(" · ")

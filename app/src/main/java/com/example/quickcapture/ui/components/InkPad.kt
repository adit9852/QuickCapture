package com.example.quickcapture.ui.components

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.quickcapture.R
import com.example.quickcapture.ui.theme.CaptureColors

/** One sampled point of a stroke. [width] is 0..1 and comes from pen pressure. */
class InkPoint(val x: Float, val y: Float, val width: Float)

/**
 * The strokes of a handwritten note. Lives in the ViewModel so a rotation does not wipe the drawing.
 */
@Stable
class InkState {
    /** Finished strokes, oldest first. */
    val strokes = mutableStateListOf<List<InkPoint>>()

    /** The stroke under the pen right now. */
    val current = mutableStateListOf<InkPoint>()

    var size by mutableStateOf(IntSize.Zero)
        internal set

    val isEmpty: Boolean get() = strokes.isEmpty() && current.isEmpty()

    fun add(x: Float, y: Float, width: Float) {
        current += InkPoint(x, y, width)
    }

    fun endStroke() {
        if (current.isNotEmpty()) strokes += current.toList()
        current.clear()
    }

    fun undo() {
        if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex)
    }

    fun clear() {
        strokes.clear()
        current.clear()
    }

    /**
     * Renders the drawing as white ink on black, the same as it looks in the dialog.
     * Returns null when there is nothing to save.
     */
    fun toBitmap(maxStrokePx: Float): Bitmap? {
        if (strokes.isEmpty() || size.width <= 0 || size.height <= 0) return null
        val bitmap = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(CaptureColors.Card.toArgb())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CaptureColors.Text.toArgb()
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        strokes.forEach { stroke ->
            forEachSegment(stroke, maxStrokePx) { from, to, width ->
                paint.strokeWidth = width
                canvas.drawLine(from.x, from.y, to.x, to.y, paint)
            }
        }
        return bitmap
    }
}

/** Walks a stroke as line segments; a single tap becomes a dot. */
private inline fun forEachSegment(
    stroke: List<InkPoint>,
    maxStrokePx: Float,
    draw: (from: InkPoint, to: InkPoint, width: Float) -> Unit,
) {
    if (stroke.size == 1) {
        draw(stroke[0], stroke[0], stroke[0].width * maxStrokePx)
        return
    }
    for (i in 1 until stroke.size) {
        draw(stroke[i - 1], stroke[i], (stroke[i - 1].width + stroke[i].width) / 2 * maxStrokePx)
    }
}

object InkPadTags {
    const val PAD = "ink_pad"
}

/** Stroke width at full pressure. */
val InkMaxStroke = 5.dp

/**
 * A pad for writing or drawing with a stylus (S Pen) or a finger.
 * A stylus draws pressure-sensitive lines; a finger draws at a steady width.
 */
@Composable
fun InkPad(state: InkState, modifier: Modifier = Modifier) {
    val maxStrokePx = with(LocalDensity.current) { InkMaxStroke.toPx() }
    val description = stringResource(R.string.cd_ink_pad)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, CaptureColors.Hairline, RoundedCornerShape(20.dp)),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag(InkPadTags.PAD)
                .semantics { contentDescription = description }
                .onSizeChanged { state.size = it }
                .pointerInput(state) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        // Pressure matters for a pen; fingers report it too unevenly to be useful.
                        fun widthOf(pressure: Float, type: PointerType) =
                            if (type == PointerType.Stylus) (0.35f + pressure).coerceIn(0.35f, 1f) else 0.7f
                        state.add(down.position.x, down.position.y, widthOf(down.pressure, down.type))
                        down.consume()
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            val width = widthOf(change.pressure, change.type)
                            // Historical points keep fast pen strokes smooth.
                            change.historical.forEach { state.add(it.position.x, it.position.y, width) }
                            state.add(change.position.x, change.position.y, width)
                            change.consume()
                            if (!change.pressed) break
                        }
                        state.endStroke()
                    }
                },
        ) {
            val drawStroke: (List<InkPoint>) -> Unit = { stroke ->
                forEachSegment(stroke, maxStrokePx) { from, to, width ->
                    drawLine(
                        color = CaptureColors.Text,
                        start = Offset(from.x, from.y),
                        end = Offset(to.x, to.y),
                        strokeWidth = width,
                        cap = StrokeCap.Round,
                    )
                }
            }
            state.strokes.forEach(drawStroke)
            if (state.current.isNotEmpty()) drawStroke(state.current)
        }

        if (state.isEmpty) {
            Text(
                stringResource(R.string.ink_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = CaptureColors.Hint,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            Row(modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                IconButton(onClick = state::undo) {
                    QcIcon(R.drawable.ic_undo, stringResource(R.string.cd_ink_undo), tint = CaptureColors.Hint)
                }
                IconButton(onClick = state::clear) {
                    QcIcon(R.drawable.ic_trash, stringResource(R.string.cd_ink_clear), tint = CaptureColors.Hint)
                }
            }
        }
    }
}

/** Colour of saved sketches' background, for placeholders while a sketch loads. */
val SketchBackground: Color = CaptureColors.Card

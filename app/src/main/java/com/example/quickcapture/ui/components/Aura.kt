package com.example.quickcapture.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.min

/**
 * Soft glows of colour at the top of a screen that fade into the background, like the colour
 * washes of the widget. Purely decorative: it sits behind the content and takes no touches.
 *
 * @param colors one colour per glow (left, right, middle); fewer colours are reused in turn
 * @param strength how strong the glows are at their centre, 0..1
 */
@Composable
fun AuraBackdrop(colors: List<Color>, modifier: Modifier = Modifier, strength: Float = 0.7f) {
    if (colors.isEmpty()) return
    Canvas(modifier.fillMaxSize()) {
        // Glows are sized from the width, but not beyond a phone's, so a tablet is not flooded.
        val unit = min(size.width, MaxUnit.toPx())
        Glows.forEachIndexed { index, glow ->
            val color = colors[index % colors.size]
            val peak = strength * glow.weight
            val center = Offset(size.width * glow.x, unit * glow.y)
            val radius = unit * glow.radius
            drawCircle(
                brush = Brush.radialGradient(
                    0f to color.copy(alpha = peak),
                    0.55f to color.copy(alpha = peak * 0.35f),
                    1f to color.copy(alpha = 0f),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
        }
    }
}

/** Where one glow sits: [x] across the width, [y] and [radius] in widths, [weight] of the strength. */
private class Glow(val x: Float, val y: Float, val radius: Float, val weight: Float)

private val Glows = listOf(
    Glow(x = 0.05f, y = 0.00f, radius = 0.85f, weight = 1.00f),
    Glow(x = 1.00f, y = 0.12f, radius = 0.75f, weight = 0.90f),
    Glow(x = 0.55f, y = 0.50f, radius = 0.60f, weight = 0.50f),
)

private val MaxUnit = 520.dp

/**
 * Lets a row inside a padded list reach both screen edges: the row is measured [by] wider on
 * each side, so its own content padding lines it up with the rest while it scrolls edge to edge.
 */
fun Modifier.bleed(by: Dp): Modifier = layout { measurable, constraints ->
    val extra = by.roundToPx()
    val placeable = measurable.measure(constraints.copy(maxWidth = constraints.maxWidth + extra * 2))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
}

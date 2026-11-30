package com.example.quickcapture.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.quickcapture.data.ItemType

// Hand-picked pastel fallback palette (see DESIGN.md section 2).
val LightColors = lightColorScheme(
    primary = Color(0xFF6750C4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE7DFFF),
    onPrimaryContainer = Color(0xFF22105C),
    secondaryContainer = Color(0xFFE7DFFF),
    onSecondaryContainer = Color(0xFF22105C),
    background = Color(0xFFFBF8FF),
    onBackground = Color(0xFF1D1A24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1D1A24),
    surfaceVariant = Color(0xFFF2ECFA),
    onSurfaceVariant = Color(0xFF4A4458),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F2FC),
    surfaceContainer = Color(0xFFF2ECFA),
    surfaceContainerHigh = Color(0xFFE9E1F5),
    surfaceContainerHighest = Color(0xFFE2D9F0),
    outline = Color(0xFF7A7289),
    outlineVariant = Color(0xFFCFC6DC),
    error = Color(0xFFB3261E),
)

val DarkColors = darkColorScheme(
    primary = Color(0xFFCDBEFF),
    onPrimary = Color(0xFF32207A),
    primaryContainer = Color(0xFF4A3A9B),
    onPrimaryContainer = Color(0xFFE7DFFF),
    secondaryContainer = Color(0xFF4A3A9B),
    onSecondaryContainer = Color(0xFFE7DFFF),
    background = Color(0xFF14121A),
    onBackground = Color(0xFFE9E3F2),
    surface = Color(0xFF1D1A24),
    onSurface = Color(0xFFE9E3F2),
    surfaceVariant = Color(0xFF26222F),
    onSurfaceVariant = Color(0xFFCAC3D6),
    surfaceContainerLowest = Color(0xFF100E15),
    surfaceContainerLow = Color(0xFF1D1A24),
    surfaceContainer = Color(0xFF26222F),
    surfaceContainerHigh = Color(0xFF312C3B),
    surfaceContainerHighest = Color(0xFF3C3647),
    outline = Color(0xFF948DA3),
    outlineVariant = Color(0xFF494456),
    error = Color(0xFFF2B8B5),
)

/** Background and content colour for one item type. */
@Immutable
data class TypeColor(val container: Color, val content: Color)

/** The five type pastels for one brightness. */
@Immutable
data class TypeColors(
    val idea: TypeColor,
    val task: TypeColor,
    val shopping: TypeColor,
    val reminder: TypeColor,
    val voice: TypeColor,
) {
    fun of(type: ItemType) = when (type) {
        ItemType.IDEA -> idea
        ItemType.TASK -> task
        ItemType.SHOPPING -> shopping
        ItemType.REMINDER -> reminder
        ItemType.VOICE -> voice
    }
}

val LightTypeColors = TypeColors(
    idea = TypeColor(Color(0xFFFFE9A8), Color(0xFF5C4300)),
    task = TypeColor(Color(0xFFC4F0D4), Color(0xFF0B4F2C)),
    shopping = TypeColor(Color(0xFFFFD6C2), Color(0xFF6B2A0E)),
    reminder = TypeColor(Color(0xFFCBE4FF), Color(0xFF0B3D6B)),
    voice = TypeColor(Color(0xFFFFD3E4), Color(0xFF6B1238)),
)

val DarkTypeColors = TypeColors(
    idea = TypeColor(Color(0xFF4D3F0F), Color(0xFFFFE9A8)),
    task = TypeColor(Color(0xFF14472C), Color(0xFFC4F0D4)),
    shopping = TypeColor(Color(0xFF5A2A14), Color(0xFFFFD6C2)),
    reminder = TypeColor(Color(0xFF123F66), Color(0xFFCBE4FF)),
    voice = TypeColor(Color(0xFF5C1B38), Color(0xFFFFD3E4)),
)

val LocalTypeColors = staticCompositionLocalOf { LightTypeColors }

/** Fixed colours of the pen dialog and voice recorder, which are black in both modes. */
object CaptureColors {
    val Card = Color(0xFF000000)
    val Text = Color(0xFFFFFFFF)
    val Hint = Color(0xFFA6A0B3)
    val Hairline = Color(0xFF2A2733)
    val ChipIdle = Color(0xFF1D1A24)
    val ChipIdleText = Color(0xFFE9E3F2)
    val Save = Color(0xFFCDBEFF)
    val OnSave = Color(0xFF22105C)
}

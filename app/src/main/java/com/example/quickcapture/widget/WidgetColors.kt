package com.example.quickcapture.widget

import androidx.glance.color.ColorProvider
import androidx.glance.material3.ColorProviders
import androidx.glance.unit.ColorProvider
import com.example.quickcapture.R
import com.example.quickcapture.data.ItemType
import com.example.quickcapture.ui.theme.DarkColors
import com.example.quickcapture.ui.theme.DarkTypeColors
import com.example.quickcapture.ui.theme.LightColors
import com.example.quickcapture.ui.theme.LightTypeColors

/** Widget colours: the pastel fallback scheme and day/night type pastels. */
object WidgetColors {

    val fallback = ColorProviders(light = LightColors, dark = DarkColors)

    /**
     * See-through widget background for the pastel palette. It keeps the theme's colour but
     * lets the wallpaper show, so the widget sits in the home screen instead of on it.
     * (With wallpaper colours the same thing comes from R.color.widget_bg_translucent,
     * which the launcher resolves for day and night.)
     */
    val translucentFallback: ColorProvider = ColorProvider(
        day = LightColors.surface.copy(alpha = 0.8f),
        night = DarkColors.surface.copy(alpha = 0.72f),
    )

    /**
     * The veil laid over a background picture, for the pastel palette. Light enough to let the
     * picture through, strong enough to keep the notes readable. The user's own photo gets the
     * stronger one because it can be any colour; the built-in pictures are all light.
     * (With wallpaper colours the same comes from R.color.widget_veil_soft / _strong.)
     */
    fun veil(strong: Boolean): ColorProvider = ColorProvider(
        day = LightColors.surface.copy(alpha = if (strong) 0.5f else 0.22f),
        night = DarkColors.surface.copy(alpha = if (strong) 0.56f else 0.62f),
    )

    fun container(type: ItemType): ColorProvider =
        ColorProvider(day = LightTypeColors.of(type).container, night = DarkTypeColors.of(type).container)

    fun content(type: ItemType): ColorProvider =
        ColorProvider(day = LightTypeColors.of(type).content, night = DarkTypeColors.of(type).content)

    fun icon(type: ItemType): Int = when (type) {
        ItemType.IDEA -> R.drawable.ic_bulb
        ItemType.TASK -> R.drawable.ic_task
        ItemType.SHOPPING -> R.drawable.ic_cart
        ItemType.REMINDER -> R.drawable.ic_bell
        ItemType.VOICE -> R.drawable.ic_mic
    }
}

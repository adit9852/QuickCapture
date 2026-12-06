package com.example.quickcapture.widget

import android.content.Context
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LocalAppWidgetOptions
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.quickcapture.R
import com.example.quickcapture.appContainer
import com.example.quickcapture.data.AppSettings
import com.example.quickcapture.data.Item
import com.example.quickcapture.data.ItemType
import com.example.quickcapture.data.WidgetBackground
import com.example.quickcapture.ui.main.MainActivity
import com.example.quickcapture.ui.quickwrite.QuickWriteActivity
import com.example.quickcapture.ui.voice.VoiceRecordActivity
import com.example.quickcapture.util.Format
import com.example.quickcapture.util.displayText
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The home-screen widget: a row of capture buttons and, when there is room, the latest items.
 *
 * Layout rules (DESIGN.md section 6):
 *  - the action row is always shown; narrow widgets show fewer buttons
 *  - item rows are added only while they fit the height, so nothing is ever clipped
 */
class QuickCaptureWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(WidgetLayout.SIZES)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = context.appContainer
        val recent = container.repository.observeRecent(WidgetLayout.MAX_ROWS)
        // Load once up front so the first frame already has content.
        val initialItems = recent.first()
        // Settings travel together with the background picture they ask for, so the widget never
        // shows a new setting with an old picture.
        val looks = container.settings.settings.map { Look(it, container.widgetBackdrops.pictureFor(it)) }
        val initialLook = looks.first()

        provideContent {
            val items by recent.collectAsState(initialItems)
            val look by looks.collectAsState(initialLook)
            WidgetTheme(look.settings) {
                WidgetContent(items, look.settings, look.picture)
            }
        }
    }
}

/** The settings and the background picture (if any) that goes with them. */
private class Look(val settings: AppSettings, val picture: Bitmap?)

class QuickCaptureWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickCaptureWidget()
}

/** Ticks or unticks an item straight from the widget. */
class ToggleDoneAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[ITEM_ID] ?: return
        // The repository refreshes the widget after the write.
        context.appContainer.repository.toggleDone(id)
    }

    companion object {
        val ITEM_ID = ActionParameters.Key<Long>("item_id")
    }
}

/** Pure sizing rules, kept apart from the UI so they can be unit tested. */
object WidgetLayout {
    const val MAX_ROWS = 6
    val PADDING = 8.dp
    val ACTION_ROW = 48.dp
    val ITEM_ROW = 44.dp

    private val WIDTHS = listOf(110.dp, 180.dp, 260.dp)
    // 40 = action row only; then exactly 1 to 6 item rows (padding 16 + actions 48 + gap 4 + 44 per row).
    private val HEIGHTS = listOf(40.dp, 112.dp, 156.dp, 200.dp, 244.dp, 288.dp, 332.dp)

    /** Sizes Glance prepares layouts for. The launcher picks the largest one that fits. */
    val SIZES: Set<DpSize> = buildSet {
        // Narrow widgets only need a few heights; 16 sizes is the platform limit.
        add(DpSize(WIDTHS[0], HEIGHTS[0]))
        add(DpSize(WIDTHS[0], HEIGHTS[2]))
        WIDTHS.drop(1).forEach { w -> HEIGHTS.forEach { h -> add(DpSize(w, h)) } }
    }

    /** How many item rows fit under the action row at this height. */
    fun rowsFor(height: Dp): Int {
        val free = height - PADDING * 2 - ACTION_ROW - 4.dp
        return (free.value / ITEM_ROW.value).toInt().coerceIn(0, MAX_ROWS)
    }

    /** Narrow widgets drop the cart and bell so the remaining buttons stay easy to hit. */
    fun actionCountFor(width: Dp): Int = if (width < 180.dp) 3 else 5

    fun showLogo(width: Dp): Boolean = width >= 260.dp
}

@Composable
private fun WidgetTheme(settings: AppSettings, content: @Composable () -> Unit) {
    if (settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        GlanceTheme(content = content) // Material You colours from the wallpaper
    } else {
        GlanceTheme(colors = WidgetColors.fallback, content = content)
    }
}

@Composable
private fun WidgetContent(items: List<Item>, settings: AppSettings, picture: Bitmap?) {
    val size = LocalSize.current
    val rows = WidgetLayout.rowsFor(size.height)
    // Wallpaper colours exist from Android 12, which is also where cornerRadius() works.
    val dynamic = settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val alignment = if (rows == 0) Alignment.CenterVertically else Alignment.Top

    if (picture == null) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .then(
                    when {
                        !settings.translucentWidget -> GlanceModifier.rounded(GlanceTheme.colors.widgetBackground, 28.dp)
                        dynamic -> GlanceModifier.background(R.color.widget_bg_translucent).cornerRadius(28.dp)
                        else -> GlanceModifier.rounded(WidgetColors.translucentFallback, 28.dp)
                    },
                )
                .padding(WidgetLayout.PADDING),
            verticalAlignment = alignment,
        ) {
            WidgetBody(items, rows, size.width, strongStamps = settings.translucentWidget)
        }
    } else {
        // Three layers: the picture, a see-through veil in the theme colour, then the content.
        // The veil is what keeps the notes readable whatever the picture looks like.
        val strong = settings.widgetBackground == WidgetBackground.PHOTO
        val clipsCorners = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        Box(modifier = GlanceModifier.fillMaxSize().appWidgetBackground().cornerRadius(28.dp)) {
            Image(
                provider = ImageProvider(if (clipsCorners) picture else roundedForOldAndroid(picture)),
                contentDescription = null,
                contentScale = if (clipsCorners) ContentScale.Crop else ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxSize(),
            )
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .then(
                        if (dynamic) {
                            GlanceModifier.background(if (strong) R.color.widget_veil_strong else R.color.widget_veil_soft)
                        } else {
                            GlanceModifier.rounded(WidgetColors.veil(strong), 28.dp)
                        },
                    )
                    .padding(WidgetLayout.PADDING),
                verticalAlignment = alignment,
            ) {
                WidgetBody(items, rows, size.width, strongStamps = true)
            }
        }
    }
}

/** The capture buttons and, when there is room, the latest items. */
@Composable
private fun WidgetBody(items: List<Item>, rows: Int, width: Dp, strongStamps: Boolean) {
    val context = LocalContext.current
    ActionRow(context, width)
    if (rows > 0) {
        Spacer(GlanceModifier.height(4.dp))
        if (items.isEmpty()) {
            EmptyRow(context, strongStamps)
        } else {
            items.take(rows).forEach { ItemRow(context, it, strongStamps) }
        }
    }
}

/**
 * Android 8 to 11 cannot clip a widget's corners, so there the picture itself is cut to the
 * widget's shape with round corners. The size comes from the launcher; the picture is kept
 * small because it only has to look soft.
 */
@Composable
private fun roundedForOldAndroid(picture: Bitmap): Bitmap {
    val context = LocalContext.current
    val options = LocalAppWidgetOptions.current
    val fallback = LocalSize.current
    val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: fallback.width.value.roundToInt()
    val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: fallback.height.value.roundToInt()
    return remember(picture, widthDp, heightDp) {
        val density = context.resources.displayMetrics.density
        // Work at a reduced scale: at most 480 px on the longer side.
        val scale = (480f / (max(widthDp, heightDp) * density)).coerceAtMost(1f) * density
        WidgetBackdrops.fitted(
            source = picture,
            width = (widthDp * scale).roundToInt().coerceAtLeast(1),
            height = (heightDp * scale).roundToInt().coerceAtLeast(1),
            radius = 24 * scale, // matches widget_round_bg.xml
        )
    }
}

@Composable
private fun ActionRow(context: Context, width: Dp) {
    val count = WidgetLayout.actionCountFor(width)
    Row(
        modifier = GlanceModifier.fillMaxWidth().height(WidgetLayout.ACTION_ROW),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (WidgetLayout.showLogo(width)) {
            Box(
                modifier = GlanceModifier
                    .size(48.dp)
                    .clickable(actionStartActivity(MainActivity.intent(context))),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_logo),
                    contentDescription = context.getString(R.string.cd_open_app),
                    modifier = GlanceModifier.size(36.dp),
                )
            }
        }
        ACTIONS.take(count).forEach { action ->
            Box(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding(horizontal = 3.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .rounded(action.container(), 22.dp)
                        .clickable(actionStartActivity(action.intent(context))),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(action.icon),
                        contentDescription = context.getString(action.label),
                        modifier = GlanceModifier.size(22.dp),
                        colorFilter = ColorFilter.tint(action.content()),
                    )
                }
            }
        }
    }
}

@Composable
private fun ItemRow(context: Context, item: Item, strongStamps: Boolean) {
    val textColor = if (item.done) GlanceTheme.colors.onSurfaceVariant else GlanceTheme.colors.onSurface
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(WidgetLayout.ITEM_ROW)
            .clickable(actionStartActivity(MainActivity.openItemIntent(context, item.id))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (item.type.isCheckable) {
            // The whole 44dp square is the tick target, not just the glyph.
            Box(
                modifier = GlanceModifier
                    .size(WidgetLayout.ITEM_ROW)
                    .clickable(actionRunCallback<ToggleDoneAction>(actionParametersOf(ToggleDoneAction.ITEM_ID to item.id))),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(if (item.done) R.drawable.ic_task else R.drawable.ic_box),
                    contentDescription = context.getString(
                        if (item.done) R.string.cd_mark_not_done else R.string.cd_mark_done,
                    ),
                    modifier = GlanceModifier.size(24.dp),
                    colorFilter = ColorFilter.tint(WidgetColors.content(item.type)),
                )
            }
        } else {
            Box(modifier = GlanceModifier.size(WidgetLayout.ITEM_ROW), contentAlignment = Alignment.Center) {
                Box(
                    modifier = GlanceModifier.size(28.dp).rounded(WidgetColors.container(item.type), 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(WidgetColors.icon(item.type)),
                        contentDescription = null,
                        modifier = GlanceModifier.size(16.dp),
                        colorFilter = ColorFilter.tint(WidgetColors.content(item.type)),
                    )
                }
            }
        }
        Text(
            text = item.displayText(context),
            modifier = GlanceModifier.defaultWeight().padding(start = 4.dp),
            maxLines = 1,
            style = TextStyle(
                color = textColor,
                fontSize = 14.sp,
                textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
            ),
        )
        Text(
            text = Format.short(context, item.reminderAt ?: item.createdAt),
            modifier = GlanceModifier.padding(start = 8.dp, end = 6.dp),
            maxLines = 1,
            style = TextStyle(
                // Over a see-through background or a picture the softer grey can get lost.
                color = if (strongStamps) GlanceTheme.colors.onSurface else GlanceTheme.colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            ),
        )
    }
}

@Composable
private fun EmptyRow(context: Context, strong: Boolean) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionStartActivity(QuickWriteActivity.intent(context, null))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = context.getString(R.string.widget_empty),
            modifier = GlanceModifier.padding(horizontal = 12.dp),
            maxLines = 3,
            style = TextStyle(
                color = if (strong) GlanceTheme.colors.onSurface else GlanceTheme.colors.onSurfaceVariant,
                fontSize = 14.sp,
            ),
        )
    }
}

/** Rounded background. cornerRadius() needs Android 12; older versions get a tinted shape drawable. */
private fun GlanceModifier.rounded(color: ColorProvider, radius: Dp): GlanceModifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        background(color).cornerRadius(radius)
    } else {
        background(ImageProvider(R.drawable.widget_round_bg), colorFilter = ColorFilter.tint(color))
    }

/** One capture button of the action row. */
private class WidgetAction(
    val icon: Int,
    val label: Int,
    /** Null means the pen: it uses the theme's primary container instead of a type pastel. */
    val type: ItemType?,
    val intent: (Context) -> Intent,
) {
    @Composable
    fun container(): ColorProvider = type?.let(WidgetColors::container) ?: GlanceTheme.colors.primaryContainer

    @Composable
    fun content(): ColorProvider = type?.let(WidgetColors::content) ?: GlanceTheme.colors.onPrimaryContainer
}

private val ACTIONS = listOf(
    WidgetAction(R.drawable.ic_pen, R.string.cd_write, null) { QuickWriteActivity.intent(it, null) },
    WidgetAction(R.drawable.ic_mic, R.string.cd_record, ItemType.VOICE) { VoiceRecordActivity.intent(it) },
    WidgetAction(R.drawable.ic_task, R.string.cd_add_task, ItemType.TASK) { QuickWriteActivity.intent(it, ItemType.TASK) },
    WidgetAction(R.drawable.ic_cart, R.string.cd_add_shopping, ItemType.SHOPPING) { QuickWriteActivity.intent(it, ItemType.SHOPPING) },
    WidgetAction(R.drawable.ic_bell, R.string.cd_add_reminder, ItemType.REMINDER) { QuickWriteActivity.intent(it, ItemType.REMINDER) },
)

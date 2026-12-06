package com.example.quickcapture.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.example.quickcapture.data.AppSettings
import com.example.quickcapture.data.WidgetBackground
import com.example.quickcapture.util.Images
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pictures that can sit behind the widget: six soft colour washes drawn in code, and the
 * user's own photo. A see-through veil in the theme colour is laid over the picture by the
 * widget itself (see QuickCaptureWidget), which keeps the notes readable on any picture.
 */
class WidgetBackdrops(private val context: Context, private val dir: File) {

    private data class Key(val background: WidgetBackground, val photo: String?, val blur: Boolean, val faded: Boolean)

    private val lock = Mutex()
    private var cachedKey: Key? = null
    private var cached: Bitmap? = null

    /**
     * The picture for these settings, or null for the plain background (also when the chosen
     * photo has gone missing). The last result is kept, so repeated widget updates cost nothing.
     */
    suspend fun pictureFor(settings: AppSettings): Bitmap? {
        val background = settings.widgetBackground
        if (background == WidgetBackground.PLAIN) return null
        val isPhoto = background == WidgetBackground.PHOTO
        val key = Key(
            background = background,
            photo = settings.widgetPhotoPath.takeIf { isPhoto },
            blur = isPhoto && settings.widgetPhotoBlur,
            faded = settings.translucentWidget,
        )
        return lock.withLock {
            if (key != cachedKey) {
                cached = withContext(Dispatchers.Default) { render(key) }
                cachedKey = key
            }
            cached
        }
    }

    /**
     * Keeps a private, scaled-down copy of a picture chosen in the gallery and returns its path.
     * Returns null if the picture cannot be read. Earlier photos stay until [keepOnly] is called,
     * so the one in use is never missing while the setting still points at it.
     */
    suspend fun importPhoto(uri: Uri): String? = withContext(Dispatchers.IO) {
        val bitmap = Images.decode(PHOTO_STORE_SIDE) { context.contentResolver.openInputStream(uri) }
            ?: return@withContext null
        val file = File(dir, "photo_${System.currentTimeMillis()}.jpg")
        val saved = Images.saveJpeg(bitmap, file, quality = 90)
        bitmap.recycle()
        file.absolutePath.takeIf { saved }
    }

    /** Removes every stored photo except the one at [path], once the setting points at it. */
    suspend fun keepOnly(path: String) = withContext(Dispatchers.IO) {
        dir.listFiles()?.filter { it.absolutePath != path }?.forEach { it.delete() }
        Unit
    }

    private fun render(key: Key): Bitmap? {
        val base = if (key.background == WidgetBackground.PHOTO) {
            val path = key.photo ?: return null
            if (key.blur) {
                Images.decodeFile(path, BLUR_SIDE)?.let { soften(scaledTo(it, BLUR_SIDE)) }
            } else {
                Images.decodeFile(path, PHOTO_SIDE)?.let { scaledTo(it, PHOTO_SIDE) }
            }
        } else {
            preset(key.background)
        } ?: return null
        return if (key.faded) faded(base, SEE_THROUGH_ALPHA) else base
    }

    companion object {
        /** Stored copy of the user's photo: sharp enough for a full-width widget on a large phone. */
        private const val PHOTO_STORE_SIDE = 1080

        // Sizes of the bitmap handed to the launcher. Small on purpose: it travels to another
        // process on every widget update, and a soft background does not need many pixels.
        private const val PHOTO_SIDE = 720
        private const val BLUR_SIDE = 180
        private const val PRESET_SIDE = 240

        /** How much of the picture is kept when the widget is see-through; the rest is wallpaper. */
        private const val SEE_THROUGH_ALPHA = 0.86f

        /** One of the built-in colour washes, or null for PLAIN and PHOTO. */
        fun preset(background: WidgetBackground, side: Int = PRESET_SIDE): Bitmap? {
            val aura = AURAS[background] ?: return null
            val bitmap = createBitmap(side, side)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
            val s = side.toFloat()
            paint.shader = LinearGradient(0f, 0f, s, s, aura.from, aura.to, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, s, s, paint)
            aura.glows.forEach { glow ->
                paint.shader = RadialGradient(
                    glow.x * s, glow.y * s, glow.radius * s,
                    intArrayOf(glow.color, glow.color and 0x00FFFFFF),
                    null,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(0f, 0f, s, s, paint)
            }
            return bitmap
        }

        /**
         * Crops [source] to [width] x [height] around its centre and rounds the corners.
         * Only needed before Android 12, where a widget cannot clip its own corners.
         */
        fun fitted(source: Bitmap, width: Int, height: Int, radius: Float): Bitmap {
            val out = createBitmap(width, height)
            val scale = max(width / source.width.toFloat(), height / source.height.toFloat())
            val matrix = Matrix().apply {
                setScale(scale, scale)
                postTranslate((width - source.width * scale) / 2f, (height - source.height * scale) / 2f)
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(matrix) }
            }
            Canvas(out).drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, paint)
            return out
        }

        /** Scales down so the longer side is exactly [side]; smaller pictures are left alone. */
        private fun scaledTo(bitmap: Bitmap, side: Int): Bitmap {
            val longer = max(bitmap.width, bitmap.height)
            if (longer <= side) return bitmap
            val factor = side.toFloat() / longer
            val scaled = bitmap.scale(
                (bitmap.width * factor).roundToInt().coerceAtLeast(1),
                (bitmap.height * factor).roundToInt().coerceAtLeast(1),
            )
            if (scaled !== bitmap) bitmap.recycle()
            return scaled
        }

        /** The same picture with every pixel made partly transparent. */
        private fun faded(bitmap: Bitmap, alpha: Float): Bitmap {
            val out = createBitmap(bitmap.width, bitmap.height)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { this.alpha = (alpha * 255).roundToInt() }
            Canvas(out).drawBitmap(bitmap, 0f, 0f, paint)
            bitmap.recycle()
            return out
        }

        /**
         * A soft blur: three box blurs in a row come very close to a Gaussian blur.
         * Done by hand because the platform's blur effects are not available to widgets.
         */
        private fun soften(bitmap: Bitmap, radius: Int = 6, passes: Int = 3): Bitmap {
            val w = bitmap.width
            val h = bitmap.height
            var a = IntArray(w * h)
            var b = IntArray(w * h)
            bitmap.getPixels(a, 0, w, 0, 0, w, h)
            bitmap.recycle()
            repeat(passes) {
                boxBlur(a, b, lines = h, length = w, lineStep = w, pixelStep = 1, radius = radius)
                boxBlur(b, a, lines = w, length = h, lineStep = 1, pixelStep = w, radius = radius)
            }
            return Bitmap.createBitmap(a, w, h, Bitmap.Config.ARGB_8888)
        }

        /** One direction of a box blur, with a sliding window. Edges repeat the outermost pixel. */
        private fun boxBlur(src: IntArray, dst: IntArray, lines: Int, length: Int, lineStep: Int, pixelStep: Int, radius: Int) {
            val window = radius * 2 + 1
            val last = length - 1
            for (line in 0 until lines) {
                val start = line * lineStep
                var r = 0
                var g = 0
                var bl = 0
                for (i in -radius..radius) {
                    val p = src[start + i.coerceIn(0, last) * pixelStep]
                    r += (p shr 16) and 0xFF
                    g += (p shr 8) and 0xFF
                    bl += p and 0xFF
                }
                for (i in 0 until length) {
                    dst[start + i * pixelStep] =
                        (0xFF shl 24) or ((r / window) shl 16) or ((g / window) shl 8) or (bl / window)
                    val leaving = src[start + (i - radius).coerceIn(0, last) * pixelStep]
                    val entering = src[start + (i + radius + 1).coerceIn(0, last) * pixelStep]
                    r += ((entering shr 16) and 0xFF) - ((leaving shr 16) and 0xFF)
                    g += ((entering shr 8) and 0xFF) - ((leaving shr 8) and 0xFF)
                    bl += (entering and 0xFF) - (leaving and 0xFF)
                }
            }
        }

        /** A patch of colour that fades out from its centre. Positions and radius are fractions of the picture. */
        private class Glow(val color: Int, val x: Float, val y: Float, val radius: Float)

        /** A colour wash: a diagonal gradient with a few glows on top. */
        private class Aura(val from: Int, val to: Int, val glows: List<Glow>)

        // All six stay light, so the dark text of the light theme reads well on them;
        // in the dark theme the widget lays a deeper veil over the top instead.
        private val AURAS: Map<WidgetBackground, Aura> = mapOf(
            WidgetBackground.DAWN to Aura(
                0xFFFFD9C7.toInt(), 0xFFF3C7EA.toInt(),
                listOf(
                    Glow(0xFFFFE9A8.toInt(), 0.12f, 0.18f, 0.60f),
                    Glow(0xFFFFB3C7.toInt(), 0.88f, 0.82f, 0.62f),
                    Glow(0xFFD9C8FF.toInt(), 0.90f, 0.10f, 0.52f),
                ),
            ),
            WidgetBackground.LAGOON to Aura(
                0xFFBDEBFF.toInt(), 0xFFC9D6FF.toInt(),
                listOf(
                    Glow(0xFFA5F0DD.toInt(), 0.10f, 0.80f, 0.62f),
                    Glow(0xFF9CC9FF.toInt(), 0.85f, 0.20f, 0.60f),
                    Glow(0xFFE2D5FF.toInt(), 0.92f, 0.92f, 0.48f),
                ),
            ),
            WidgetBackground.BLOSSOM to Aura(
                0xFFFFD3E4.toInt(), 0xFFFFE6D6.toInt(),
                listOf(
                    Glow(0xFFFFB5CF.toInt(), 0.15f, 0.20f, 0.58f),
                    Glow(0xFFFFF0C2.toInt(), 0.85f, 0.25f, 0.55f),
                    Glow(0xFFE5C6FF.toInt(), 0.60f, 0.95f, 0.60f),
                ),
            ),
            WidgetBackground.MEADOW to Aura(
                0xFFCFF5D8.toInt(), 0xFFE9F7C0.toInt(),
                listOf(
                    Glow(0xFFA6EAC4.toInt(), 0.12f, 0.25f, 0.60f),
                    Glow(0xFFFFF3B0.toInt(), 0.88f, 0.15f, 0.55f),
                    Glow(0xFFBDE8F5.toInt(), 0.80f, 0.90f, 0.58f),
                ),
            ),
            WidgetBackground.DUSK to Aura(
                0xFFD9CCFF.toInt(), 0xFFF3C6F0.toInt(),
                listOf(
                    Glow(0xFFB6B1FF.toInt(), 0.10f, 0.15f, 0.62f),
                    Glow(0xFFFFC2DC.toInt(), 0.90f, 0.85f, 0.60f),
                    Glow(0xFFC2E0FF.toInt(), 0.85f, 0.10f, 0.50f),
                ),
            ),
            WidgetBackground.SUNSET to Aura(
                0xFFFFCBA8.toInt(), 0xFFFFB3BF.toInt(),
                listOf(
                    Glow(0xFFFFE19A.toInt(), 0.15f, 0.15f, 0.60f),
                    Glow(0xFFFF9F9F.toInt(), 0.50f, 0.95f, 0.58f),
                    Glow(0xFFE8B9FF.toInt(), 0.92f, 0.30f, 0.56f),
                ),
            ),
        )
    }
}

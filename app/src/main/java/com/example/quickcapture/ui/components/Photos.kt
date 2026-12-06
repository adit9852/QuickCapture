package com.example.quickcapture.ui.components

import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.quickcapture.R
import com.example.quickcapture.data.PhotoStore
import com.example.quickcapture.util.Images
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Decoded photos, shared by every screen so scrolling a list does not decode them again. */
private object PhotoCache {
    private val cache = object : LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    fun get(key: String): ImageBitmap? = cache.get(key)

    suspend fun load(path: String, maxSide: Int): ImageBitmap? {
        val key = "$path@$maxSide"
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) { Images.decodeFile(path, maxSide)?.asImageBitmap() }
            ?.also { cache.put(key, it) }
    }
}

/** A photo from the app's storage, decoded off the main thread. Null until it is ready, or if the file is gone. */
@Composable
fun rememberPhoto(path: String, maxSide: Int): ImageBitmap? {
    // Keyed on the path: a tile that is handed another photo must not keep showing the old one.
    var image by remember(path, maxSide) { mutableStateOf(PhotoCache.get("$path@$maxSide")) }
    LaunchedEffect(path, maxSide) {
        if (image == null) image = PhotoCache.load(path, maxSide)
    }
    return image
}

/**
 * A row of square photo thumbnails that scrolls sideways.
 *
 * @param onOpen when set, tapping a thumbnail calls it with the photo's position
 * @param onRemove when set, every thumbnail gets a small remove button
 * @param pending shows one more, empty tile with a spinner: photos that are still being copied in
 */
@Composable
fun PhotoStrip(
    photos: List<String>,
    modifier: Modifier = Modifier,
    onOpen: ((Int) -> Unit)? = null,
    tile: Dp = 96.dp,
    placeholder: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    onRemove: ((String) -> Unit)? = null,
    pending: Boolean = false,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        photos.forEachIndexed { index, path ->
            key(path) {
            Box(Modifier.size(tile)) {
                PhotoThumbnail(
                    path = path,
                    contentDescription = stringResource(R.string.cd_photo_n, index + 1, photos.size),
                    placeholder = placeholder,
                    modifier = Modifier.fillMaxSize().then(
                        if (onOpen != null) Modifier.clip(RoundedCornerShape(12.dp)).clickable { onOpen(index) } else Modifier,
                    ),
                )
                if (onRemove != null) {
                    // A dark dot so the cross shows on any photo; the tap area is larger than the dot.
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(onClickLabel = stringResource(R.string.cd_remove_photo)) { onRemove(path) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier.size(24.dp).background(Color.Black.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            QcIcon(
                                R.drawable.ic_close,
                                stringResource(R.string.cd_remove_photo),
                                modifier = Modifier.size(14.dp),
                                tint = Color.White,
                            )
                        }
                    }
                }
            }
            }
        }
        if (pending) {
            Box(
                modifier = Modifier.size(tile).clip(RoundedCornerShape(12.dp)).background(placeholder),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            }
        }
    }
}

/** One photo, cropped to fill its box, with rounded corners. */
@Composable
fun PhotoThumbnail(
    path: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    placeholder: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    maxSide: Int = 320,
    corner: Dp = 12.dp,
) {
    val image = rememberPhoto(path, maxSide)
    val shape = RoundedCornerShape(corner)
    if (image == null) {
        Box(modifier.clip(shape).background(placeholder))
    } else {
        Image(
            bitmap = image,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(shape).background(placeholder),
        )
    }
}

/** Ways to add a photo to a note. */
class PhotoPickers(
    /** False on devices without any camera; the camera button should then be left out. */
    val hasCamera: Boolean,
    val takePhoto: () -> Unit,
    val pickFromGallery: () -> Unit,
    private val busy: State<Boolean>,
) {
    /** True while chosen photos are still being copied in. Saving should wait for them. */
    val importing: Boolean get() = busy.value
}

/**
 * Opens the camera app or the system photo picker and hands back private copies of the result.
 * Neither needs a permission: the camera app takes the picture, and the picker only shares
 * what the user taps.
 *
 * @param onAdded paths of the new copies (never empty)
 * @param onNoCamera the device has a camera but no app that can take a picture
 * @param scope where the copying runs. The default stops when the screen goes away (and with
 *   it on rotation); pass a longer-lived scope when [onAdded] outlives the screen too.
 */
@Composable
fun rememberPhotoPickers(
    store: PhotoStore,
    onAdded: (List<String>) -> Unit,
    onNoCamera: () -> Unit = {},
    scope: CoroutineScope = rememberCoroutineScope(),
): PhotoPickers {
    val context = LocalContext.current
    val added by rememberUpdatedState(onAdded)
    val noCamera by rememberUpdatedState(onNoCamera)
    var running by remember { mutableIntStateOf(0) }
    val busy = remember { derivedStateOf { running > 0 } }

    /** Copies photos in, counted in [running] for as long as it takes. */
    fun import(copy: suspend () -> List<String>) {
        running++
        scope.launch {
            try {
                copy().takeIf { it.isNotEmpty() }?.let(added)
            } finally {
                running--
            }
        }
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_PICKS)) { uris ->
        if (uris.isNotEmpty()) import { store.import(uris) }
    }

    // Saved, because the app can be put away (even killed) while the camera app is open.
    var pendingShot by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val path = pendingShot ?: return@rememberLauncherForActivityResult
        pendingShot = null
        if (taken) {
            import { listOfNotNull(store.importCameraShot(path)) }
        } else {
            store.discardCameraShot(path)
        }
    }

    return remember(store, gallery, camera) {
        PhotoPickers(
            busy = busy,
            hasCamera = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY),
            takePhoto = {
                val shot = store.newCameraShot()
                pendingShot = shot.path
                try {
                    camera.launch(shot.uri)
                } catch (_: ActivityNotFoundException) {
                    pendingShot = null
                    store.discardCameraShot(shot.path)
                    noCamera()
                }
            },
            pickFromGallery = {
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
        )
    }
}

private const val MAX_PICKS = 10

/**
 * Full-screen photo viewer: swipe between photos, pinch or double-tap to zoom.
 */
@Composable
fun PhotoViewer(photos: List<String>, startIndex: Int, onClose: () -> Unit) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        // Whatever the dialog does not cover (the strips behind the system bars on some
        // Android versions) is dimmed to full black, so the viewer is black edge to edge.
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(1f) }
        val pager = rememberPagerState(initialPage = startIndex.coerceIn(0, photos.lastIndex)) { photos.size }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                ZoomablePhoto(
                    path = photos[page],
                    contentDescription = stringResource(R.string.cd_photo_n, page + 1, photos.size),
                    // A photo that was zoomed goes back to normal once it is swiped away.
                    active = pager.currentPage == page,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().systemBarsPadding().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    QcIcon(R.drawable.ic_close, stringResource(R.string.cd_close), tint = Color.White)
                }
                if (photos.size > 1) {
                    Text(
                        stringResource(R.string.photo_position, pager.currentPage + 1, photos.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomablePhoto(path: String, contentDescription: String, active: Boolean) {
    val image = rememberPhoto(path, maxSide = 2048)
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var box by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(active) {
        if (!active) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    /** Keeps the zoomed photo from being dragged off the screen. */
    fun clamp(value: Offset, atScale: Float): Offset {
        val maxX = box.width * (atScale - 1f) / 2f
        val maxY = box.height * (atScale - 1f) / 2f
        return Offset(value.x.coerceIn(-maxX, maxX), value.y.coerceIn(-maxY, maxY))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { box = it }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        scale = if (scale > 1f) 1f else 2.5f
                        offset = Offset.Zero
                    },
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        // One finger on an unzoomed photo is left alone, so it can swipe to the next photo.
                        if (event.changes.size > 1 || scale > 1f) {
                            scale = (scale * event.calculateZoom()).coerceIn(1f, 5f)
                            offset = clamp(offset + event.calculatePan(), scale)
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
            )
        }
    }
}

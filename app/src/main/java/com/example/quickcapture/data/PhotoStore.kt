package com.example.quickcapture.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.quickcapture.util.Images
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/**
 * Keeps the photos attached to notes as private copies inside the app's storage, so a note
 * still shows its pictures after the originals are moved or deleted from the gallery.
 *
 * Copies are scaled down to [MAX_SIDE] pixels: plenty for reading a photographed page, and a
 * fraction of the size of a full camera picture.
 */
class PhotoStore(private val context: Context, val dir: File) {

    private val cameraDir = File(context.cacheDir, "camera")
    private val counter = AtomicInteger()

    /** Copies a picture chosen in the gallery. Returns the copy's path, or null if it cannot be read. */
    suspend fun import(uri: Uri): String? = withContext(Dispatchers.IO) {
        save { context.contentResolver.openInputStream(uri) }
    }

    /**
     * Copies several pictures, skipping any that cannot be read. If the caller goes away half
     * way, the copies made so far are removed again, since nobody will receive them.
     */
    suspend fun import(uris: List<Uri>): List<String> {
        val copies = mutableListOf<String>()
        try {
            for (uri in uris) import(uri)?.let(copies::add)
        } catch (e: CancellationException) {
            withContext(NonCancellable) { delete(copies) }
            throw e
        }
        return copies
    }

    /** An empty file for the camera app to write into, with the address the camera app is given. */
    fun newCameraShot(): CameraShot {
        cameraDir.mkdirs()
        val file = File(cameraDir, "shot_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        return CameraShot(file.absolutePath, uri)
    }

    /** Moves a finished camera shot into the photo folder. The temporary file is removed either way. */
    suspend fun importCameraShot(path: String): String? = withContext(Dispatchers.IO) {
        val shot = File(path)
        try {
            save { shot.inputStream() }
        } finally {
            shot.delete()
        }
    }

    /** Throws away a camera shot that was cancelled. */
    fun discardCameraShot(path: String) {
        File(path).delete()
    }

    /** Deletes photos that were attached to a note which was then never saved. */
    suspend fun delete(paths: List<String>) = withContext(Dispatchers.IO) {
        paths.forEach { File(it).delete() }
    }

    private fun save(open: () -> java.io.InputStream?): String? {
        val bitmap = Images.decode(MAX_SIDE, open) ?: return null
        val file = File(dir, "photo_${System.currentTimeMillis()}_${counter.incrementAndGet()}.jpg")
        val saved = Images.saveJpeg(bitmap, file)
        bitmap.recycle()
        return file.absolutePath.takeIf { saved }
    }

    private companion object {
        const val MAX_SIDE = 2048
    }
}

/** A photo about to be taken: where it will be stored, and the address handed to the camera app. */
class CameraShot(val path: String, val uri: Uri)

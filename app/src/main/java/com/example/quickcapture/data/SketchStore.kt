package com.example.quickcapture.data

import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Saves handwritten notes as PNG files inside the app's private storage. */
class SketchStore(val dir: File) {

    /** Writes [bitmap] and returns the file's absolute path, or null if it could not be written. */
    suspend fun save(bitmap: Bitmap, now: Long = System.currentTimeMillis()): String? = withContext(Dispatchers.IO) {
        try {
            dir.mkdirs()
            val file = File(dir, "sketch_$now.png")
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}

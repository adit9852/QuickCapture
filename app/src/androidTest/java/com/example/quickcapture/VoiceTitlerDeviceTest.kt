package com.example.quickcapture

import android.Manifest
import android.os.Build
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.quickcapture.audio.OnDeviceVoiceTitler
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeNotNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Runs the real on-device speech recogniser on a spoken sample
 * ("Remember to buy oat milk and call the vet tomorrow").
 * Skipped on devices without on-device recognition or without an English speech model.
 */
@RunWith(AndroidJUnit4::class)
class VoiceTitlerDeviceTest {

    @Test
    fun spokenNote_getsATitleFromItsWords() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        assumeTrue(SpeechRecognizer.isOnDeviceRecognitionAvailable(context))
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.RECORD_AUDIO)

        val audio = File(context.cacheDir, "spoken_note.m4a")
        instrumentation.context.assets.open("spoken_note.m4a").use { input ->
            audio.outputStream().use { input.copyTo(it) }
        }

        val title = runBlocking { OnDeviceVoiceTitler(context).titleFor(audio) }
        Log.i("VoiceTitlerDeviceTest", "title = $title")
        assumeNotNull(title) // null means no speech model for this language is installed

        assertTrue("unexpected title: $title", title!!.contains("milk", ignoreCase = true))
    }
}

package com.example.quickcapture.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import java.io.File

/** What the recording screen needs from a recorder. Faked in tests. */
interface AudioRecorder {
    /** Starts recording into [file]. Returns false if the microphone could not be opened. */
    fun start(file: File): Boolean

    /** Loudness since the last call, 0f..1f. */
    fun amplitude(): Float

    /** Stops and returns the length in milliseconds. */
    fun stop(): Long
}

/** Records AAC audio into an .m4a file with the platform MediaRecorder. */
class VoiceRecorder(private val context: Context) : AudioRecorder {

    private var recorder: MediaRecorder? = null
    private var startedAt = 0L

    override fun start(file: File): Boolean {
        val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else {
            @Suppress("DEPRECATION") MediaRecorder()
        }
        return try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44_100)
            r.setAudioEncodingBitRate(96_000)
            r.setAudioChannels(1)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            startedAt = SystemClock.elapsedRealtime()
            true
        } catch (_: Exception) {
            r.release()
            false
        }
    }

    override fun amplitude(): Float {
        val raw = try {
            recorder?.maxAmplitude ?: 0
        } catch (_: IllegalStateException) {
            0
        }
        // Square root makes quiet speech visible on the waveform.
        return kotlin.math.sqrt(raw / 32_767f).coerceIn(0f, 1f)
    }

    override fun stop(): Long {
        val r = recorder ?: return 0
        recorder = null
        val duration = SystemClock.elapsedRealtime() - startedAt
        return try {
            r.stop()
            duration
        } catch (_: RuntimeException) {
            // stop() throws if nothing was recorded (stopped too quickly).
            0
        } finally {
            r.release()
        }
    }
}

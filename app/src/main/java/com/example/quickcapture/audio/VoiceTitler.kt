package com.example.quickcapture.audio

import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.resume

/** Suggests a title for a finished recording, or null when it cannot. Faked in tests. */
fun interface VoiceTitler {
    suspend fun titleFor(audio: File): String?
}

/** Turns a transcript into a short title. Pure, so it is unit tested on the JVM. */
object TitleMaker {
    private const val MAX_WORDS = 7
    private const val MAX_CHARS = 42

    fun fromTranscript(transcript: String?): String? {
        val words = transcript.orEmpty().trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return null
        val kept = mutableListOf<String>()
        for (word in words) {
            if (kept.size == MAX_WORDS) break
            if (kept.isNotEmpty() && kept.sumOf { it.length + 1 } + word.length > MAX_CHARS) break
            kept += word
        }
        // A single very long "word" still has to fit.
        val title = kept.joinToString(" ").take(MAX_CHARS).replaceFirstChar { it.uppercase() }
        return if (kept.size < words.size) "$title…" else title
    }
}

/**
 * Names a voice note from what was said, using the phone's ON-DEVICE speech recogniser.
 *
 * The audio never leaves the phone: the app has no internet permission and only the on-device
 * recogniser is used. It needs Android 13+, and the speech model for the phone's language has to
 * be installed. When any of that is missing this quietly returns null and the note keeps its
 * default name.
 */
class OnDeviceVoiceTitler(private val context: Context) : VoiceTitler {

    override suspend fun titleFor(audio: File): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        if (!SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) return null
        return try {
            withTimeoutOrNull(TIMEOUT_MS) { TitleMaker.fromTranscript(transcribe(audio)) }
        } catch (_: Exception) {
            null
        }
    }

    /** Streams the recording into the recogniser through a pipe and waits for the final text. */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private suspend fun transcribe(audio: File): String? = withContext(Dispatchers.Main) {
        val (readEnd, writeEnd) = ParcelFileDescriptor.createPipe()
        val feeder: Job = CoroutineScope(Dispatchers.IO).launch {
            ParcelFileDescriptor.AutoCloseOutputStream(writeEnd).use { out ->
                runCatching { decodeTo16kMono(audio, out) }
            }
        }
        val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        try {
            // Some recognisers (seen on Pixel, Android 17) send the words only as partial results and
            // then an empty final result, so the latest partial is kept as the answer of last resort.
            var lastPartial: String? = null
            suspendCancellableCoroutine { continuation ->
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onResults(results: Bundle?) {
                        if (continuation.isActive) continuation.resume(results.firstText() ?: lastPartial)
                    }

                    override fun onError(error: Int) {
                        if (continuation.isActive) continuation.resume(lastPartial)
                    }

                    override fun onReadyForSpeech(params: Bundle?) = Unit
                    override fun onBeginningOfSpeech() = Unit
                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() = Unit
                    override fun onPartialResults(partialResults: Bundle?) {
                        partialResults.firstText()?.let { lastPartial = it }
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
                recognizer.startListening(
                    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                        .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                        .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, readEnd)
                        .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
                        .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                        .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, TARGET_RATE),
                )
            }
        } finally {
            feeder.cancel()
            recognizer.destroy()
            runCatching { readEnd.close() }
        }
    }

    private fun Bundle?.firstText(): String? =
        this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.isNotBlank() }

    /**
     * Decodes the .m4a and writes 16 kHz mono 16-bit PCM, the format speech recognisers expect.
     * Only the first [MAX_SECONDS] are sent; a title needs no more.
     */
    private fun decodeTo16kMono(audio: File, out: OutputStream) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(audio.absolutePath)
            val track = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: return
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)
            codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!).apply {
                configure(format, null, null, 0)
                start()
            }
            var rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var position = 0.0 // read position in source frames, carried across buffers
            var written = 0L
            val limit = TARGET_RATE.toLong() * MAX_SECONDS

            while (written < limit) {
                if (!inputDone) {
                    val index = codec.dequeueInputBuffer(10_000)
                    if (index >= 0) {
                        val size = extractor.readSampleData(codec.getInputBuffer(index)!!, 0)
                        if (size < 0) {
                            codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val index = codec.dequeueOutputBuffer(info, 10_000)
                if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    rate = codec.outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    channels = codec.outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                } else if (index >= 0) {
                    val samples = codec.getOutputBuffer(index)!!.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                    val frames = samples.remaining() / channels
                    val step = rate.toDouble() / TARGET_RATE
                    val chunk = ByteBuffer.allocate(((frames / step).toInt() + 2) * 2).order(ByteOrder.LITTLE_ENDIAN)
                    // Nearest-sample resampling with channels averaged: plenty for speech recognition.
                    while (position < frames) {
                        val frame = position.toInt()
                        var sum = 0
                        for (c in 0 until channels) sum += samples.get(frame * channels + c)
                        chunk.putShort((sum / channels).toShort())
                        position += step
                    }
                    position -= frames
                    out.write(chunk.array(), 0, chunk.position())
                    written += chunk.position() / 2
                    codec.releaseOutputBuffer(index, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                }
            }
            out.flush()
        } finally {
            runCatching { codec?.stop() }
            codec?.release()
            extractor.release()
        }
    }

    private companion object {
        const val TARGET_RATE = 16_000
        const val MAX_SECONDS = 20
        const val TIMEOUT_MS = 45_000L
    }
}

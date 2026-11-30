package com.example.quickcapture.ui.voice

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.quickcapture.audio.AudioRecorder
import com.example.quickcapture.audio.VoiceTitler
import com.example.quickcapture.data.ItemRepository
import com.example.quickcapture.data.ItemType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

enum class VoicePhase { IDLE, RECORDING, FAILED }

data class VoiceState(
    val phase: VoicePhase = VoicePhase.IDLE,
    val elapsedMs: Long = 0,
    /** Recent loudness samples (0..1), oldest first, for the waveform. */
    val levels: List<Float> = emptyList(),
)

/** Drives one voice recording: start, live levels and timer, then save or discard. */
class VoiceRecordViewModel(
    private val repository: ItemRepository,
    private val recorder: AudioRecorder,
    private val audioDir: File,
    private val appScope: CoroutineScope,
    private val defaultTitle: String,
    /** Suggests a name from what was said. Null turns automatic naming off. */
    private val titler: VoiceTitler? = null,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    var state by mutableStateOf(VoiceState())
        private set

    private var file: File? = null
    private var ticker: Job? = null

    fun start() {
        if (state.phase == VoicePhase.RECORDING) return
        audioDir.mkdirs()
        val target = File(audioDir, "voice_${clock()}.m4a")
        if (!recorder.start(target)) {
            target.delete()
            state = VoiceState(phase = VoicePhase.FAILED)
            return
        }
        file = target
        val startedAt = clock()
        state = VoiceState(phase = VoicePhase.RECORDING)
        ticker = viewModelScope.launch {
            while (isActive) {
                delay(TICK_MS)
                state = state.copy(
                    elapsedMs = clock() - startedAt,
                    levels = (state.levels + recorder.amplitude()).takeLast(MAX_LEVELS),
                )
            }
        }
    }

    /** Stops and saves the note. Recordings too short to be useful are thrown away. */
    fun stopAndSave() {
        val target = finish() ?: return
        val (recorded, duration) = target
        if (duration < MIN_DURATION_MS) {
            recorded.delete()
            return
        }
        appScope.launch {
            // Save first so the note shows up at once; the name follows a moment later.
            val id = repository.add(
                type = ItemType.VOICE,
                text = defaultTitle,
                audioPath = recorded.absolutePath,
                audioDurationMs = duration,
            ) ?: return@launch
            val title = titler?.titleFor(recorded) ?: return@launch
            val item = repository.getItem(id) ?: return@launch
            // Leave it alone if the user renamed the note in the meantime.
            if (item.text == defaultTitle) repository.update(item.copy(text = title))
        }
    }

    fun discard() {
        finish()?.first?.delete()
    }

    private fun finish(): Pair<File, Long>? {
        if (state.phase != VoicePhase.RECORDING) return null
        ticker?.cancel()
        val duration = recorder.stop()
        state = VoiceState()
        return file?.let { it to duration }.also { file = null }
    }

    override fun onCleared() {
        // Safety net: never leave the microphone open.
        stopAndSave()
    }

    private companion object {
        const val TICK_MS = 50L
        const val MAX_LEVELS = 48
        const val MIN_DURATION_MS = 500L
    }
}

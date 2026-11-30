package com.example.quickcapture.audio

import android.media.MediaPlayer
import com.example.quickcapture.data.Item
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Which voice note is playing and how far along it is. */
data class Playback(
    val itemId: Long? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
) {
    val progress: Float get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

/** Plays one voice note at a time. Call from the main thread. */
class VoicePlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var player: MediaPlayer? = null
    private var ticker: Job? = null

    private val _state = MutableStateFlow(Playback())
    val state: StateFlow<Playback> = _state.asStateFlow()

    /** Play, pause or resume [item]. Starting another item stops the current one. */
    fun toggle(item: Item) {
        val path = item.audioPath ?: return
        val current = player
        if (current != null && _state.value.itemId == item.id) {
            if (current.isPlaying) {
                current.pause()
                _state.value = _state.value.copy(isPlaying = false)
            } else {
                current.start()
                _state.value = _state.value.copy(isPlaying = true)
                startTicker()
            }
            return
        }
        stop()
        try {
            val p = MediaPlayer()
            p.setDataSource(path)
            p.setOnCompletionListener { stop() }
            p.prepare()
            p.start()
            player = p
            _state.value = Playback(item.id, true, 0, p.duration.toLong())
            startTicker()
        } catch (_: Exception) {
            // Missing or unreadable file: stay stopped.
            stop()
        }
    }

    fun stop() {
        ticker?.cancel()
        player?.release()
        player = null
        _state.value = Playback()
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (isActive) {
                val p = player ?: break
                if (!p.isPlaying) break
                _state.value = _state.value.copy(positionMs = p.currentPosition.toLong())
                delay(100)
            }
        }
    }
}

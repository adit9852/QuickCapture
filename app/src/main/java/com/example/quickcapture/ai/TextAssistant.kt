package com.example.quickcapture.ai

import kotlinx.coroutines.flow.Flow

/** What the writing help can do with a note. */
enum class AssistAction { PROOFREAD, SUMMARIZE }

/** Whether the phone can run the writing help. */
enum class AssistAvailability {
    /** This phone has no on-device language model. */
    UNAVAILABLE,

    /** Supported, but the phone has to fetch the model first. That starts on first use. */
    NEEDS_DOWNLOAD,

    READY,
}

/** Why a request did not produce a result. */
enum class AssistFailure { UNAVAILABLE, TOO_SHORT, TOO_LONG, BUSY, NO_SPACE, OTHER }

/** Steps of one request, in the order they happen. */
sealed interface AssistProgress {
    /** The phone is fetching the language model. [fraction] is 0..1, or null while the size is unknown. */
    data class Downloading(val fraction: Float?) : AssistProgress

    data object Working : AssistProgress

    data class Done(val text: String) : AssistProgress

    data class Failed(val reason: AssistFailure) : AssistProgress
}

/**
 * Fixes mistakes in a note or sums it up. Implemented with the phone's own language model
 * (see OnDeviceTextAssistant), so the text of a note never leaves the device.
 */
interface TextAssistant {
    suspend fun availability(action: AssistAction): AssistAvailability

    /** Runs one request. The flow always ends with [AssistProgress.Done] or [AssistProgress.Failed]. */
    fun run(action: AssistAction, text: String): Flow<AssistProgress>
}

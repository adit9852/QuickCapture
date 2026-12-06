package com.example.quickcapture.ai

import android.content.Context
import com.google.common.util.concurrent.ListenableFuture
import com.google.mlkit.genai.common.DownloadCallback
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.proofreading.Proofreader
import com.google.mlkit.genai.proofreading.ProofreaderOptions
import com.google.mlkit.genai.proofreading.Proofreading
import com.google.mlkit.genai.proofreading.ProofreadingRequest
import com.google.mlkit.genai.summarization.Summarization
import com.google.mlkit.genai.summarization.SummarizationRequest
import com.google.mlkit.genai.summarization.Summarizer
import com.google.mlkit.genai.summarization.SummarizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.ExecutionException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Writing help that runs on the phone itself, through ML Kit's GenAI APIs and the system's
 * Gemini Nano model. The text of a note is handed to that system service and nowhere else:
 * the app still has no internet permission.
 *
 * Only newer phones have the model. Everywhere else [availability] says UNAVAILABLE and the
 * app hides the feature.
 */
class OnDeviceTextAssistant(context: Context) : TextAssistant {

    private val context = context.applicationContext

    override suspend fun availability(action: AssistAction): AssistAvailability = withContext(Dispatchers.Default) {
        try {
            when (action) {
                AssistAction.PROOFREAD -> proofreader().use { it.checkFeatureStatus().await() }
                AssistAction.SUMMARIZE -> summarizer(points = 1).use { it.checkFeatureStatus().await() }
            }.toAvailability()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // No AICore on this phone, or one too old to answer.
            AssistAvailability.UNAVAILABLE
        }
    }

    override fun run(action: AssistAction, text: String): Flow<AssistProgress> = channelFlow {
        try {
            val result = when (action) {
                AssistAction.PROOFREAD -> proofreader().use { client ->
                    prepare({ client.checkFeatureStatus().await() }, client::downloadFeature)
                    proofread(client, text)
                }
                AssistAction.SUMMARIZE -> summarizer(TextShaping.summaryPoints(text)).use { client ->
                    prepare({ client.checkFeatureStatus().await() }, client::downloadFeature)
                    val summary = client.runInference(SummarizationRequest.builder(text).build()).await()
                    TextShaping.tidySummary(summary.summary)
                }
            }
            send(if (result.isBlank()) AssistProgress.Failed(AssistFailure.OTHER) else AssistProgress.Done(result))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            send(AssistProgress.Failed(e.toFailure()))
        }
    }.flowOn(Dispatchers.Default)

    /** Makes sure the model is on the phone, reporting download progress, then announces the real work. */
    private suspend fun ProducerScope<AssistProgress>.prepare(
        status: suspend () -> Int,
        download: (DownloadCallback) -> ListenableFuture<Void>,
    ) {
        when (status()) {
            FeatureStatus.AVAILABLE -> {}
            FeatureStatus.DOWNLOADABLE -> {
                send(AssistProgress.Downloading(null))
                awaitDownload(download, status) { trySend(AssistProgress.Downloading(it)) }
            }
            // Someone else already started the download. The request below waits for it.
            FeatureStatus.DOWNLOADING -> {
                send(AssistProgress.Downloading(null))
                return
            }
            else -> throw Unavailable()
        }
        send(AssistProgress.Working)
    }

    /** Corrects a note piece by piece (the model takes short inputs) and puts it back together. */
    private suspend fun proofread(client: Proofreader, text: String): String {
        val out = StringBuilder(text.length + 16)
        for (piece in TextShaping.split(text, TextShaping.proofreadLimit(Locale.getDefault().language))) {
            if (!piece.proofread) {
                out.append(piece.text)
                continue
            }
            // A note of many lines is many requests in a row, which the system may slow down.
            val result = retryWhenBusy {
                client.runInference(ProofreadingRequest.builder(piece.text).build()).await()
            }
            // The list's own type is hidden by the library; it is a plain List underneath.
            val best = (result.results as List<*>).firstOrNull()
                ?.let { (it as com.google.mlkit.genai.proofreading.ProofreadingSuggestion).text }
            out.append(best?.trim()?.takeIf { TextShaping.isPlausibleFix(piece.text, it) } ?: piece.text)
        }
        return out.toString()
    }

    private fun proofreader(): Proofreader = Proofreading.getClient(
        ProofreaderOptions.builder(context)
            .setInputType(ProofreaderOptions.InputType.KEYBOARD)
            .setLanguage(
                when (Locale.getDefault().language) {
                    "ja" -> ProofreaderOptions.Language.JAPANESE
                    "de" -> ProofreaderOptions.Language.GERMAN
                    "fr" -> ProofreaderOptions.Language.FRENCH
                    "it" -> ProofreaderOptions.Language.ITALIAN
                    "es" -> ProofreaderOptions.Language.SPANISH
                    "ko" -> ProofreaderOptions.Language.KOREAN
                    else -> ProofreaderOptions.Language.ENGLISH
                },
            )
            .build(),
    )

    private fun summarizer(points: Int): Summarizer = Summarization.getClient(
        SummarizerOptions.builder(context)
            .setInputType(SummarizerOptions.InputType.ARTICLE)
            .setOutputType(
                when (points) {
                    1 -> SummarizerOptions.OutputType.ONE_BULLET
                    2 -> SummarizerOptions.OutputType.TWO_BULLETS
                    else -> SummarizerOptions.OutputType.THREE_BULLETS
                },
            )
            .setLanguage(
                when (Locale.getDefault().language) {
                    "ja" -> SummarizerOptions.Language.JAPANESE
                    "ko" -> SummarizerOptions.Language.KOREAN
                    else -> SummarizerOptions.Language.ENGLISH
                },
            )
            // Very long notes are cut to what the model can take instead of failing.
            .setLongInputAutoTruncationEnabled(true)
            .build(),
    )

    private class Unavailable : Exception()

    private fun Int.toAvailability() = when (this) {
        FeatureStatus.AVAILABLE -> AssistAvailability.READY
        FeatureStatus.DOWNLOADABLE, FeatureStatus.DOWNLOADING -> AssistAvailability.NEEDS_DOWNLOAD
        else -> AssistAvailability.UNAVAILABLE
    }

    private fun Throwable.toFailure(): AssistFailure = when (this) {
        is Unavailable -> AssistFailure.UNAVAILABLE
        is GenAiException -> when (errorCode) {
            GenAiException.ErrorCode.REQUEST_TOO_SMALL -> AssistFailure.TOO_SHORT
            GenAiException.ErrorCode.REQUEST_TOO_LARGE -> AssistFailure.TOO_LONG
            GenAiException.ErrorCode.BUSY -> AssistFailure.BUSY
            GenAiException.ErrorCode.NOT_ENOUGH_DISK_SPACE -> AssistFailure.NO_SPACE
            GenAiException.ErrorCode.NOT_AVAILABLE,
            GenAiException.ErrorCode.NEEDS_SYSTEM_UPDATE,
            GenAiException.ErrorCode.AICORE_INCOMPATIBLE,
            -> AssistFailure.UNAVAILABLE
            else -> AssistFailure.OTHER
        }
        else -> AssistFailure.OTHER
    }

}

/** Runs [block] again, after a growing pause, while the system says it is busy. Gives up after three pauses. */
private suspend fun <T> retryWhenBusy(block: suspend () -> T): T {
    var pause = 700L
    repeat(3) {
        try {
            return block()
        } catch (e: GenAiException) {
            if (e.errorCode != GenAiException.ErrorCode.BUSY) throw e
        }
        delay(pause)
        pause *= 2
    }
    return block()
}

/** Runs [block] and closes the client afterwards, whatever happens. */
private inline fun <R> Proofreader.use(block: (Proofreader) -> R): R = try {
    block(this)
} finally {
    runCatching { close() }
}

private inline fun <R> Summarizer.use(block: (Summarizer) -> R): R = try {
    block(this)
} finally {
    runCatching { close() }
}

/**
 * Starts a model download and waits until it is over, passing on progress as a fraction once
 * the total size is known. The callback is the signal that counts; the returned future is
 * watched as well, in case it fails or finishes without the callback being told.
 */
private suspend fun awaitDownload(
    start: (DownloadCallback) -> ListenableFuture<Void>,
    status: suspend () -> Int,
    onProgress: (Float) -> Unit,
) {
    val finished = CompletableDeferred<Unit>()
    var total = 0L
    val future = start(object : DownloadCallback {
        override fun onDownloadStarted(bytesToDownload: Long) {
            total = bytesToDownload
        }

        override fun onDownloadProgress(totalBytesDownloaded: Long) {
            if (total > 0) onProgress((totalBytesDownloaded.toFloat() / total).coerceIn(0f, 1f))
        }

        override fun onDownloadCompleted() {
            finished.complete(Unit)
        }

        override fun onDownloadFailed(e: GenAiException) {
            finished.completeExceptionally(e)
        }
    })
    try {
        coroutineScope {
            // The future is only watched on the side, so a future that never ends cannot hold
            // up a download the callback has already reported as done or failed.
            val watcher = launch {
                try {
                    future.await()
                    if (status() == FeatureStatus.AVAILABLE) finished.complete(Unit)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    finished.completeExceptionally(e)
                }
            }
            try {
                finished.await()
            } finally {
                watcher.cancel()
            }
        }
    } catch (e: CancellationException) {
        future.cancel(true)
        throw e
    }
}

/** Suspends until the future is done. Failures surface as the original exception. */
private suspend fun <T> ListenableFuture<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addListener(
        {
            try {
                continuation.resume(get())
            } catch (e: ExecutionException) {
                continuation.resumeWithException(e.cause ?: e)
            } catch (e: CancellationException) {
                // The library gave up on its own. Passed on as a plain failure: as a
                // cancellation it would end the request without telling anyone.
                continuation.resumeWithException(IllegalStateException("cancelled by the system", e))
            } catch (e: Throwable) {
                continuation.resumeWithException(e)
            }
        },
        { it.run() },
    )
    continuation.invokeOnCancellation { cancel(true) }
}

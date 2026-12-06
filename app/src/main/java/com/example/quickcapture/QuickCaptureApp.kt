package com.example.quickcapture

import android.app.Application
import android.content.Context
import androidx.glance.appwidget.updateAll
import com.example.quickcapture.ai.OnDeviceTextAssistant
import com.example.quickcapture.ai.TextAssistant
import com.example.quickcapture.audio.VoicePlayer
import com.example.quickcapture.data.AppDatabase
import com.example.quickcapture.data.DefaultItemRepository
import com.example.quickcapture.data.ItemRepository
import com.example.quickcapture.data.PhotoStore
import com.example.quickcapture.data.SettingsStore
import com.example.quickcapture.data.SketchStore
import com.example.quickcapture.reminders.Notifications
import com.example.quickcapture.reminders.ReminderScheduler
import com.example.quickcapture.widget.QuickCaptureWidget
import com.example.quickcapture.widget.WidgetBackdrops
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

/**
 * Manual dependency injection: one object that builds and holds the app's singletons.
 * Everything is lazy so receivers and the widget start fast.
 */
class AppContainer(private val context: Context) {

    /** Outlives screens, so a save started just before a dialog closes still finishes. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val audioDir: File by lazy { File(context.filesDir, "voice").apply { mkdirs() } }

    val sketchStore: SketchStore by lazy { SketchStore(File(context.filesDir, "sketches")) }

    val photoStore: PhotoStore by lazy { PhotoStore(context, File(context.filesDir, "photos")) }

    val widgetBackdrops: WidgetBackdrops by lazy { WidgetBackdrops(context, File(context.filesDir, "widget")) }

    /** Fixes and sums up notes with the phone's own language model, where the phone has one. */
    val textAssistant: TextAssistant by lazy { OnDeviceTextAssistant(context) }

    val settings: SettingsStore by lazy { SettingsStore(context) }

    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(context) }

    val repository: ItemRepository by lazy {
        DefaultItemRepository(
            dao = AppDatabase.create(context).itemDao(),
            reminders = reminderScheduler,
            audioDir = audioDir,
            sketchDir = sketchStore.dir,
            photoDir = photoStore.dir,
            onChanged = { QuickCaptureWidget().updateAll(context) },
        )
    }

    val voicePlayer: VoicePlayer by lazy { VoicePlayer() }
}

class QuickCaptureApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Notifications.ensureChannel(this)
        container.appScope.launch { container.repository.sweepOrphanFiles() }
    }
}

/** Shortcut to the container from any Context. */
val Context.appContainer: AppContainer
    get() = (applicationContext as QuickCaptureApp).container

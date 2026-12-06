package com.example.quickcapture.ui.quickwrite

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.quickcapture.R
import com.example.quickcapture.appContainer
import com.example.quickcapture.ui.components.InkMaxStroke
import com.example.quickcapture.ui.components.rememberPhotoPickers
import com.example.quickcapture.data.ItemType
import com.example.quickcapture.ui.theme.CaptureTheme
import java.io.File

/**
 * The floating pen dialog. A see-through activity, because home-screen widgets
 * cannot host a text field themselves.
 */
class QuickWriteActivity : ComponentActivity() {

    private val viewModel: QuickWriteViewModel by viewModels {
        viewModelFactory {
            initializer {
                QuickWriteViewModel(
                    repository = appContainer.repository,
                    drafts = appContainer.settings,
                    appScope = appContainer.appScope,
                    requestedType = requestedType(intent),
                    sketchTitle = getString(R.string.sketch_default),
                    photoTitle = getString(R.string.photo_note_default),
                    deletePhotos = appContainer.photoStore::delete,
                )
            }
        }
    }

    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        // Nothing to do: a denied reminder is still saved, and Settings explains how to turn alerts on.
    }
    private var askedNotifications = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw behind the system bars so the card can sit right above the keyboard.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        askedNotifications = savedInstanceState?.getBoolean(KEY_ASKED) ?: false
        // Back after the system closed the app behind the camera or gallery: the photos that
        // were already attached come back. (After a rotation the view model still has them.)
        if (viewModel.state.photos.isEmpty()) {
            savedInstanceState?.getStringArrayList(KEY_PHOTOS)
                ?.filter { File(it).exists() }
                ?.takeIf { it.isNotEmpty() }
                ?.let(viewModel::addPhotos)
        }

        setContent {
            CaptureTheme {
                val state = viewModel.state
                val maxStrokePx = with(LocalDensity.current) { InkMaxStroke.toPx() }
                LaunchedEffect(state.type) {
                    if (state.type == ItemType.REMINDER) askForNotificationsOnce()
                }
                val pickers = rememberPhotoPickers(
                    store = appContainer.photoStore,
                    onAdded = viewModel::addPhotos,
                    onNoCamera = { Toast.makeText(this, R.string.no_camera_app, Toast.LENGTH_SHORT).show() },
                    // Outlives a rotation, so photos picked just before one still arrive.
                    scope = viewModel.viewModelScope,
                )
                QuickWriteContent(
                    state = state,
                    onTextChange = viewModel::onTextChange,
                    onTypeChange = viewModel::onTypeChange,
                    onReminderChange = viewModel::onReminderChange,
                    ink = viewModel.ink,
                    onToggleDrawing = viewModel::toggleDrawing,
                    pickers = pickers,
                    onRemovePhoto = viewModel::removePhoto,
                    onSave = { if (save(maxStrokePx)) finish() },
                    onDismiss = ::finish,
                )
            }
        }
    }

    /** Saves typed text, or the drawing when the handwriting pad is showing. */
    private fun save(maxStrokePx: Float): Boolean {
        if (!viewModel.state.drawing) return viewModel.save()
        val bitmap = viewModel.ink.toBitmap(maxStrokePx) ?: return false
        return viewModel.save(writeSketch = { appContainer.sketchStore.save(bitmap) })
    }

    // A stylus near the screen (hover) or on it (touch) switches the dialog to the handwriting pad.
    // On a Galaxy S with an S Pen this means: tap the widget with the pen and just start writing.
    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        noticeStylus(event)
        return super.dispatchGenericMotionEvent(event)
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        noticeStylus(event)
        return super.dispatchTouchEvent(event)
    }

    private fun noticeStylus(event: MotionEvent) {
        if (event.pointerCount > 0 && event.getToolType(0) == MotionEvent.TOOL_TYPE_STYLUS) viewModel.onStylusNearby()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Dialog already open and another widget button was tapped: just switch the type.
        requestedType(intent)?.let(viewModel::onTypeChange)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) viewModel.persistDraft()
        // Leaving for the camera or the gallery also stops the dialog; only a real close drops the photos.
        if (isFinishing) viewModel.discardPhotos()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_ASKED, askedNotifications)
        outState.putStringArrayList(KEY_PHOTOS, ArrayList(viewModel.state.photos))
    }

    private fun askForNotificationsOnce() {
        if (askedNotifications || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        askedNotifications = true
        askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun requestedType(intent: Intent?): ItemType? =
        intent?.getStringExtra(EXTRA_TYPE)?.let { name -> ItemType.entries.firstOrNull { it.name == name } }

    companion object {
        private const val EXTRA_TYPE = "type"
        private const val KEY_ASKED = "asked_notifications"
        private const val KEY_PHOTOS = "photos"

        /** @param type preselected type, or null to use the draft's type (or Idea). */
        fun intent(context: Context, type: ItemType?): Intent =
            Intent(context, QuickWriteActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                // Distinct action per type so the widget's buttons get distinct PendingIntents.
                .setAction("com.example.quickcapture.action.WRITE_${type?.name ?: "ANY"}")
                .apply { if (type != null) putExtra(EXTRA_TYPE, type.name) }
    }
}

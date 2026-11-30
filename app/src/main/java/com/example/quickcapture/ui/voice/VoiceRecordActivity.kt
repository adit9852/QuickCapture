package com.example.quickcapture.ui.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.quickcapture.R
import com.example.quickcapture.appContainer
import com.example.quickcapture.audio.OnDeviceVoiceTitler
import com.example.quickcapture.audio.VoiceRecorder
import com.example.quickcapture.ui.theme.CaptureTheme

/**
 * Floating voice recorder opened by the widget's mic button.
 * Recording starts as soon as the microphone permission is there, and is saved
 * when the user taps Stop, taps outside, presses back or leaves the screen.
 */
class VoiceRecordActivity : ComponentActivity() {

    private val viewModel: VoiceRecordViewModel by viewModels {
        viewModelFactory {
            initializer {
                VoiceRecordViewModel(
                    repository = appContainer.repository,
                    recorder = VoiceRecorder(applicationContext),
                    audioDir = appContainer.audioDir,
                    appScope = appContainer.appScope,
                    defaultTitle = getString(R.string.voice_note_default),
                    titler = OnDeviceVoiceTitler(applicationContext),
                )
            }
        }
    }

    private var permission by mutableStateOf(MicPermission.EXPLAIN)

    private val askMic = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permission = when {
            granted -> MicPermission.GRANTED
            // No rationale after a denial means "don't ask again": only Settings can fix it.
            !shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO) -> MicPermission.BLOCKED
            else -> MicPermission.EXPLAIN
        }
        if (granted) viewModel.start()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            CaptureTheme {
                VoiceContent(
                    permission = permission,
                    state = viewModel.state,
                    onAllow = { askMic.launch(Manifest.permission.RECORD_AUDIO) },
                    onOpenSettings = ::openAppSettings,
                    onRetry = viewModel::start,
                    onStop = ::saveAndClose,
                    onDiscard = {
                        viewModel.discard()
                        finish()
                    },
                    onDismiss = ::saveAndClose,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Re-check every time: the user may be coming back from system settings.
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            permission = MicPermission.GRANTED
            viewModel.start()
        }
    }

    override fun onStop() {
        super.onStop()
        // Leaving the dialog ends the recording; there is no background recording.
        if (!isChangingConfigurations && viewModel.state.phase == VoicePhase.RECORDING) saveAndClose()
    }

    private fun saveAndClose() {
        viewModel.stopAndSave()
        finish()
    }

    private fun openAppSettings() {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
        )
    }

    companion object {
        fun intent(context: Context): Intent =
            Intent(context, VoiceRecordActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

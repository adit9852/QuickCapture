package com.example.quickcapture.ui.main

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.quickcapture.appContainer
import com.example.quickcapture.ui.quickwrite.QuickWriteActivity
import com.example.quickcapture.ui.theme.QuickCaptureTheme
import com.example.quickcapture.ui.voice.VoiceRecordActivity
import com.example.quickcapture.widget.QuickCaptureWidget
import androidx.glance.appwidget.updateAll

/** The main app: the full list, item detail and settings. */
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        viewModelFactory { initializer { MainViewModel(appContainer.repository, appContainer.appScope) } }
    }
    private val settingsViewModel: SettingsViewModel by viewModels {
        viewModelFactory {
            initializer {
                SettingsViewModel(appContainer.settings, refreshWidget = { QuickCaptureWidget().updateAll(applicationContext) })
            }
        }
    }

    /** Item to open, set by a tap on a widget row or a reminder notification. */
    private var pendingItemId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) pendingItemId = itemIdOf(intent)

        setContent {
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            val current = settings ?: return@setContent // one frame at most; the window background covers it

            QuickCaptureTheme(themeMode = current.themeMode, dynamicColor = current.dynamicColor) {
                // Three screens, so plain saved state is enough; no navigation library.
                var detailId by rememberSaveable { mutableStateOf<Long?>(null) }
                var showSettings by rememberSaveable { mutableStateOf(false) }

                pendingItemId?.let {
                    detailId = it
                    showSettings = false
                    pendingItemId = null
                }

                val openDetail = detailId
                when {
                    openDetail != null -> {
                        BackHandler { detailId = null }
                        DetailScreen(
                            itemId = openDetail,
                            viewModel = viewModel,
                            player = appContainer.voicePlayer,
                            onClose = { detailId = null },
                        )
                    }
                    showSettings -> {
                        BackHandler { showSettings = false }
                        SettingsScreen(
                            settings = current,
                            onThemeMode = settingsViewModel::setThemeMode,
                            onDynamicColor = settingsViewModel::setDynamicColor,
                            onTranslucentWidget = settingsViewModel::setTranslucentWidget,
                            exportText = viewModel::exportText,
                            onBack = { showSettings = false },
                        )
                    }
                    else -> HomeScreen(
                        viewModel = viewModel,
                        player = appContainer.voicePlayer,
                        onOpenItem = { detailId = it },
                        onOpenSettings = { showSettings = true },
                        onWrite = { startActivity(QuickWriteActivity.intent(this, null)) },
                        onRecord = { startActivity(VoiceRecordActivity.intent(this)) },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        itemIdOf(intent)?.let { pendingItemId = it }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) appContainer.voicePlayer.stop()
    }

    private fun itemIdOf(intent: Intent?): Long? =
        intent?.getLongExtra(EXTRA_ITEM_ID, -1)?.takeIf { it >= 0 }

    companion object {
        private const val EXTRA_ITEM_ID = "item_id"

        fun intent(context: Context): Intent =
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        /** Opens the app on one item. The data URI keeps PendingIntents for different items apart. */
        fun openItemIntent(context: Context, itemId: Long): Intent =
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .setData("quickcapture://item/$itemId".toUri())
                .putExtra(EXTRA_ITEM_ID, itemId)
    }
}

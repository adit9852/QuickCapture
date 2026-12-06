package com.example.quickcapture.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.quickcapture.data.AppSettings
import com.example.quickcapture.data.SettingsStore
import com.example.quickcapture.data.ThemeMode
import com.example.quickcapture.data.WidgetBackground
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Theme settings. Null until the stored values have been read, so the UI does not flash the wrong theme. */
class SettingsViewModel(
    private val store: SettingsStore,
    /** Called after a setting that the widget shows has changed. */
    private val refreshWidget: suspend () -> Unit = {},
) : ViewModel() {

    val settings: StateFlow<AppSettings?> =
        store.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { store.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            store.setDynamicColor(enabled)
            refreshWidget()
        }
    }

    fun setTranslucentWidget(enabled: Boolean) {
        viewModelScope.launch {
            store.setTranslucentWidget(enabled)
            refreshWidget()
        }
    }

    fun setWidgetBackground(background: WidgetBackground) {
        viewModelScope.launch {
            store.setWidgetBackground(background)
            refreshWidget()
        }
    }

    /**
     * Uses a photo from the gallery as the widget background.
     *
     * @param import copies the chosen picture into the app and returns the copy's path,
     *   or null when the picture could not be read (then nothing changes)
     * @param cleanUp removes the photos used before, given the path of the one to keep
     */
    fun setWidgetPhoto(import: suspend () -> String?, cleanUp: suspend (String) -> Unit = {}) {
        viewModelScope.launch {
            val path = import() ?: return@launch
            // From here on it runs to the end even if the screen closes: the old photo may only
            // go once the setting names the new one.
            withContext(NonCancellable) {
                store.setWidgetPhoto(path)
                cleanUp(path)
                refreshWidget()
            }
        }
    }

    fun setWidgetPhotoBlur(enabled: Boolean) {
        viewModelScope.launch {
            store.setWidgetPhotoBlur(enabled)
            refreshWidget()
        }
    }
}

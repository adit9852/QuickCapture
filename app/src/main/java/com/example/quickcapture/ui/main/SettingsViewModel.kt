package com.example.quickcapture.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.quickcapture.data.AppSettings
import com.example.quickcapture.data.SettingsStore
import com.example.quickcapture.data.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
}

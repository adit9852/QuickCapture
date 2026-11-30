package com.example.quickcapture.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    /** Widget background lets the wallpaper show through. */
    val translucentWidget: Boolean = true,
)

/** Unsaved text from the pen dialog. */
data class Draft(val text: String, val type: ItemType)

/** Where the pen dialog keeps its draft. Split out so the ViewModel can be tested with a fake. */
interface DraftStore {
    suspend fun loadDraft(): Draft?
    suspend fun saveDraft(draft: Draft)
    suspend fun clearDraft()
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** App settings and the quick-write draft, stored with DataStore. */
class SettingsStore(private val context: Context) : DraftStore {

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[THEME]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: ThemeMode.SYSTEM,
            dynamicColor = prefs[DYNAMIC] ?: true,
            translucentWidget = prefs[TRANSLUCENT] ?: true,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[THEME] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[DYNAMIC] = enabled }
    }

    suspend fun setTranslucentWidget(enabled: Boolean) {
        context.dataStore.edit { it[TRANSLUCENT] = enabled }
    }

    override suspend fun loadDraft(): Draft? {
        val prefs = context.dataStore.data.first()
        val text = prefs[DRAFT_TEXT].orEmpty()
        if (text.isBlank()) return null
        val type = ItemType.entries.firstOrNull { it.name == prefs[DRAFT_TYPE] } ?: ItemType.IDEA
        return Draft(text, type)
    }

    override suspend fun saveDraft(draft: Draft) {
        context.dataStore.edit {
            it[DRAFT_TEXT] = draft.text
            it[DRAFT_TYPE] = draft.type.name
        }
    }

    override suspend fun clearDraft() {
        context.dataStore.edit {
            it.remove(DRAFT_TEXT)
            it.remove(DRAFT_TYPE)
        }
    }

    private companion object {
        val THEME = stringPreferencesKey("theme_mode")
        val DYNAMIC = booleanPreferencesKey("dynamic_color")
        val TRANSLUCENT = booleanPreferencesKey("translucent_widget")
        val DRAFT_TEXT = stringPreferencesKey("draft_text")
        val DRAFT_TYPE = stringPreferencesKey("draft_type")
    }
}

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

/** What sits behind the widget: the plain theme colour, one of the built-in pictures, or the user's photo. */
enum class WidgetBackground {
    PLAIN, DAWN, LAGOON, BLOSSOM, MEADOW, DUSK, SUNSET, PHOTO;

    /** True for the pictures that ship with the app. */
    val isPreset: Boolean get() = this != PLAIN && this != PHOTO
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    /** Widget background lets the wallpaper show through. */
    val translucentWidget: Boolean = true,
    val widgetBackground: WidgetBackground = WidgetBackground.PLAIN,
    /** The photo picked for the widget (a private copy), kept even while another background is chosen. */
    val widgetPhotoPath: String? = null,
    /** Softens the photo so the notes on top stay easy to read. */
    val widgetPhotoBlur: Boolean = true,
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
            widgetBackground = prefs[WIDGET_BG]?.let { name -> WidgetBackground.entries.firstOrNull { it.name == name } }
                ?: WidgetBackground.PLAIN,
            widgetPhotoPath = prefs[WIDGET_PHOTO],
            widgetPhotoBlur = prefs[WIDGET_BLUR] ?: true,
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

    suspend fun setWidgetBackground(background: WidgetBackground) {
        context.dataStore.edit { it[WIDGET_BG] = background.name }
    }

    /** Stores the picked photo and switches the widget to it. */
    suspend fun setWidgetPhoto(path: String) {
        context.dataStore.edit {
            it[WIDGET_PHOTO] = path
            it[WIDGET_BG] = WidgetBackground.PHOTO.name
        }
    }

    suspend fun setWidgetPhotoBlur(enabled: Boolean) {
        context.dataStore.edit { it[WIDGET_BLUR] = enabled }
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
        val WIDGET_BG = stringPreferencesKey("widget_background")
        val WIDGET_PHOTO = stringPreferencesKey("widget_photo")
        val WIDGET_BLUR = booleanPreferencesKey("widget_photo_blur")
        val DRAFT_TEXT = stringPreferencesKey("draft_text")
        val DRAFT_TYPE = stringPreferencesKey("draft_type")
    }
}

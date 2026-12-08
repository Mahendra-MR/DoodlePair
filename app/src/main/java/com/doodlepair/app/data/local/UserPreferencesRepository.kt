package com.doodlepair.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.doodlepair.app.data.model.FadeOption
import com.doodlepair.app.data.model.PenStyle
import com.doodlepair.app.data.model.ShortcutOption
import com.doodlepair.app.data.model.ShortcutSettings
import com.doodlepair.app.data.model.WallpaperBackground
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences",
)

class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {

    private val preferences: Flow<Preferences> = dataStore.data.catch { error ->
        // A corrupt or unreadable file falls back to defaults instead of crashing the app.
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val pairCode: Flow<String?> = preferences
        .map { it[PAIR_CODE] }
        .distinctUntilChanged()

    val penColor: Flow<Int> = preferences
        .map { it[PEN_COLOR] ?: PenStyle.defaultColor }
        .distinctUntilChanged()

    val penWidth: Flow<Float> = preferences
        .map { it[PEN_WIDTH]?.takeIf { width -> width in PenStyle.widths } ?: PenStyle.defaultWidth }
        .distinctUntilChanged()

    /** This user's optional display name; "" when none is set. */
    val displayName: Flow<String> = preferences
        .map { it[DISPLAY_NAME].orEmpty() }
        .distinctUntilChanged()

    val fadeOption: Flow<FadeOption> = preferences
        .map { FadeOption.fromKey(it[FADE_OPTION]) }
        .distinctUntilChanged()

    val wallpaperBackground: Flow<WallpaperBackground> = preferences
        .map { WallpaperBackground.fromKey(it[WALLPAPER_BACKGROUND]) }
        .distinctUntilChanged()

    suspend fun saveFadeOption(option: FadeOption) {
        dataStore.edit { it[FADE_OPTION] = option.key }
    }

    suspend fun saveWallpaperBackground(background: WallpaperBackground) {
        dataStore.edit { it[WALLPAPER_BACKGROUND] = background.key }
    }

    /** Which ways to open and finish drawing are switched on. */
    val shortcutSettings: Flow<ShortcutSettings> = preferences
        .map { prefs ->
            ShortcutSettings(
                ShortcutOption.entries.mapNotNull { option ->
                    prefs[shortcutKey(option)]?.let { option to it }
                }.toMap(),
            )
        }
        .distinctUntilChanged()

    suspend fun saveShortcut(option: ShortcutOption, enabled: Boolean) {
        dataStore.edit { it[shortcutKey(option)] = enabled }
    }

    private fun shortcutKey(option: ShortcutOption) = booleanPreferencesKey("shortcut_${option.key}")

    suspend fun saveDisplayName(name: String) {
        dataStore.edit { it[DISPLAY_NAME] = name }
    }

    suspend fun savePairCode(code: String) {
        dataStore.edit { it[PAIR_CODE] = code }
    }

    suspend fun clearPairCode() {
        dataStore.edit { it.remove(PAIR_CODE) }
    }

    suspend fun savePenColor(color: Int) {
        dataStore.edit { it[PEN_COLOR] = color }
    }

    suspend fun savePenWidth(width: Float) {
        dataStore.edit { it[PEN_WIDTH] = width }
    }

    private companion object {
        val PAIR_CODE = stringPreferencesKey("pair_code")
        val PEN_COLOR = intPreferencesKey("pen_color")
        val PEN_WIDTH = floatPreferencesKey("pen_width")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val FADE_OPTION = stringPreferencesKey("fade_option")
        val WALLPAPER_BACKGROUND = stringPreferencesKey("wallpaper_background")
    }
}

package com.doodlepair.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.doodlepair.app.data.model.PenStyle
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
    }
}

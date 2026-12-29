package com.glassui.app.theme

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.settings by preferencesDataStore("settings")
private val ThemeKey = stringPreferencesKey("theme")
private val DesignsKey = stringPreferencesKey("designs")
private val EnabledKey = booleanPreferencesKey("enabled")
private val json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true // A choice from another version becomes the default one.
}

/** Remembers the look and the main switch across restarts. */
class ThemeStore(private val data: DataStore<Preferences>) {
    val theme: Flow<GlassTheme> = data.data.map { prefs ->
        prefs[ThemeKey]
            ?.let { runCatching { json.decodeFromString<GlassTheme>(it) }.getOrNull() }
            ?.sanitized()
            ?: Presets.CLEAR
    }.distinctUntilChanged()

    /** Designs the user saved, oldest first. */
    val designs: Flow<List<GlassTheme>> = data.data.map { prefs ->
        prefs[DesignsKey]
            ?.let { runCatching { json.decodeFromString<List<GlassTheme>>(it) }.getOrNull() }
            ?.map { it.sanitized() }
            .orEmpty()
    }.distinctUntilChanged()

    val enabled: Flow<Boolean> = data.data.map { it[EnabledKey] ?: true }.distinctUntilChanged()

    suspend fun save(theme: GlassTheme) {
        data.edit { it[ThemeKey] = json.encodeToString(theme) }
    }

    suspend fun saveDesigns(designs: List<GlassTheme>) {
        data.edit { it[DesignsKey] = json.encodeToString(designs) }
    }

    suspend fun setEnabled(enabled: Boolean) {
        data.edit { it[EnabledKey] = enabled }
    }

    companion object {
        fun of(context: Context) = ThemeStore(context.applicationContext.settings)
    }
}

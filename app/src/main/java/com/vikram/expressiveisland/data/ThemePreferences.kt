package com.vikram.expressiveisland.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vikram.expressiveisland.ui.theme.AppTheme
import com.vikram.expressiveisland.ui.theme.ThemeColorPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_prefs")

/** Persists the selected app theme and coordinated primary/secondary colour preset. */
class ThemePreferences(private val context: Context) : JsonSerializable {
    val theme: Flow<AppTheme> = context.appDataStore.data.map { prefs ->
        prefs[THEME]?.let { runCatching { AppTheme.valueOf(it) }.getOrNull() } ?: AppTheme.SYSTEM
    }

    val colorPreset: Flow<ThemeColorPreset> = context.appDataStore.data.map { prefs ->
        prefs[COLOR_PRESET]?.let { runCatching { ThemeColorPreset.valueOf(it) }.getOrNull() }
            ?: ThemeColorPreset.SYSTEM
    }

    suspend fun setTheme(theme: AppTheme) = context.appDataStore.edit { prefs ->
        prefs[THEME] = theme.name
    }

    suspend fun setColorPreset(preset: ThemeColorPreset) = context.appDataStore.edit { prefs ->
        prefs[COLOR_PRESET] = preset.name
    }

    suspend fun setThemeByName(name: String) {
        val theme = AppTheme.entries.first { it.name == name }
        setTheme(theme)
    }

    private companion object {
        val THEME = stringPreferencesKey("app_theme")
        val COLOR_PRESET = stringPreferencesKey("theme_color_preset")
    }

    override suspend fun toJson(): String {
        val t = theme.first()
        val preset = colorPreset.first()
        return JSONObject().apply {
            put("theme", t.name)
            put("colorPreset", preset.name)
        }.toString()
    }

    /** Missing palette values in older backups leave the current palette unchanged. */
    override suspend fun fromJson(json: String) {
        val obj = JSONObject(json)
        val name = obj.optString("theme").takeIf { it.isNotEmpty() }
        name?.let { runCatching { AppTheme.valueOf(it) }.getOrNull() }?.let { setTheme(it) }
        val presetName = obj.optString("colorPreset").takeIf { it.isNotEmpty() }
        presetName?.let { runCatching { ThemeColorPreset.valueOf(it) }.getOrNull() }
            ?.let { setColorPreset(it) }
    }
}

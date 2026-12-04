package com.vikram.expressiveisland.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.torchTileDataStore: DataStore<Preferences> by preferencesDataStore(name = "torch_tile_prefs")

data class TorchTileSettings(
    val alwaysOn: Boolean = true,
    /** Zero means never time out. */
    val timeoutSeconds: Int = 10,
) {
    companion object {
        const val MIN_TIMEOUT_SECONDS = 5
        const val MAX_TIMEOUT_SECONDS = 120
    }
}

/** Persistent-display behaviour for the Torch tile, separate from hardware torch state. */
class TorchTilePreferences(private val context: Context) : JsonSerializable {
    val settings: Flow<TorchTileSettings> = context.torchTileDataStore.data.map { prefs ->
        TorchTileSettings(
            alwaysOn = prefs[ALWAYS_ON] ?: true,
            timeoutSeconds = (prefs[TIMEOUT_SECONDS] ?: 10).let { seconds ->
                if (seconds == 0) 0 else seconds.coerceIn(
                    TorchTileSettings.MIN_TIMEOUT_SECONDS,
                    TorchTileSettings.MAX_TIMEOUT_SECONDS,
                )
            },
        )
    }

    suspend fun setAlwaysOn(enabled: Boolean) = context.torchTileDataStore.edit {
        it[ALWAYS_ON] = enabled
    }

    suspend fun setTimeoutSeconds(seconds: Int) = context.torchTileDataStore.edit {
        it[TIMEOUT_SECONDS] = if (seconds <= 0) 0 else seconds.coerceIn(
            TorchTileSettings.MIN_TIMEOUT_SECONDS,
            TorchTileSettings.MAX_TIMEOUT_SECONDS,
        )
    }

    override suspend fun toJson(): String {
        val current = settings.first()
        return JSONObject().put("alwaysOn", current.alwaysOn)
            .put("timeoutSeconds", current.timeoutSeconds).toString()
    }

    override suspend fun fromJson(json: String) {
        val value = JSONObject(json)
        context.torchTileDataStore.edit { prefs ->
            if (value.has("alwaysOn")) prefs[ALWAYS_ON] = value.optBoolean("alwaysOn", true)
            if (value.has("timeoutSeconds")) {
                val seconds = value.optInt("timeoutSeconds", 10)
                prefs[TIMEOUT_SECONDS] = if (seconds <= 0) 0 else seconds.coerceIn(
                    TorchTileSettings.MIN_TIMEOUT_SECONDS,
                    TorchTileSettings.MAX_TIMEOUT_SECONDS,
                )
            }
        }
    }

    private companion object {
        val ALWAYS_ON = booleanPreferencesKey("always_on")
        val TIMEOUT_SECONDS = intPreferencesKey("timeout_seconds")
    }
}

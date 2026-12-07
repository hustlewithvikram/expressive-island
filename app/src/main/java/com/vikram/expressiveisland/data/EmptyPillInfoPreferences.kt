package com.vikram.expressiveisland.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vikram.expressiveisland.swe.SweWidget
import com.vikram.expressiveisland.swe.SweWidgets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.emptyPillDataStore: DataStore<Preferences> by preferencesDataStore(name = "empty_pill_info_prefs")

data class EmptyPillInfoSettings(
    val left: List<SweWidget> = emptyList(),
    val right: List<SweWidget> = emptyList(),
)

class EmptyPillInfoPreferences(private val context: Context) : JsonSerializable {
    val settings: Flow<EmptyPillInfoSettings> = context.emptyPillDataStore.data.map { prefs ->
        EmptyPillInfoSettings(
            left = SweWidgets.decode(prefs[LEFT_WIDGETS]),
            right = SweWidgets.decode(prefs[RIGHT_WIDGETS]),
        )
    }

    suspend fun update(transform: (EmptyPillInfoSettings) -> EmptyPillInfoSettings) {
        context.emptyPillDataStore.edit { prefs ->
            val current = EmptyPillInfoSettings(
                SweWidgets.decode(prefs[LEFT_WIDGETS]),
                SweWidgets.decode(prefs[RIGHT_WIDGETS]),
            )
            val next = transform(current)
            prefs[LEFT_WIDGETS] = SweWidgets.encode(next.left)
            prefs[RIGHT_WIDGETS] = SweWidgets.encode(next.right)
        }
    }

    override suspend fun toJson(): String {
        val current = settings.first()
        return JSONObject().put("leftWidgets", SweWidgets.encode(current.left))
            .put("rightWidgets", SweWidgets.encode(current.right)).toString()
    }

    override suspend fun fromJson(json: String) {
        val obj = runCatching { JSONObject(json) }.getOrNull() ?: return
        val left = SweWidgets.decode(obj.optString("leftWidgets").takeIf { obj.has("leftWidgets") })
        val right = SweWidgets.decode(obj.optString("rightWidgets").takeIf { obj.has("rightWidgets") })
        context.emptyPillDataStore.edit { prefs ->
            if (obj.has("leftWidgets")) prefs[LEFT_WIDGETS] = SweWidgets.encode(left)
            if (obj.has("rightWidgets")) prefs[RIGHT_WIDGETS] = SweWidgets.encode(right)
        }
    }

    private companion object {
        val LEFT_WIDGETS = stringPreferencesKey("left_widgets")
        val RIGHT_WIDGETS = stringPreferencesKey("right_widgets")
    }
}

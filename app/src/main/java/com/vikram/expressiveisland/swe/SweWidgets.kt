package com.vikram.expressiveisland.swe

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Registry and resilient JSON codec for configurable resting-pill widgets. */
object SweWidgets {
    fun newId(): String = UUID.randomUUID().toString()

    fun decode(raw: String?): List<SweWidget> {
        if (raw.isNullOrBlank()) return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            val id = obj.optString("id").takeIf(String::isNotBlank) ?: return@mapNotNull null
            when (SweWidgetType.fromTag(obj.optString("type"))) {
                SweWidgetType.CUSTOM_TEXT -> SweCustomText(
                    id = id,
                    text = obj.optString("text").take(64),
                    sizeSp = obj.optInt("sizeSp", 12).coerceIn(8, 24),
                    bold = obj.optBoolean("bold", false),
                )
                SweWidgetType.SPACER -> SweSpacer(
                    id = id,
                    width = obj.optInt("width", 12).coerceIn(0, 160),
                    flexible = obj.optBoolean("flexible", false),
                )
                null -> null
                else -> SweSimpleWidget(id, SweWidgetType.fromTag(obj.optString("type"))!!)
            }
        }
    }

    fun encode(widgets: List<SweWidget>): String =
        JSONArray().apply { widgets.forEach { put(it.toJson()) } }.toString()

    fun create(type: SweWidgetType): SweWidget = when (type) {
        SweWidgetType.CUSTOM_TEXT -> SweCustomText(newId(), "Text")
        SweWidgetType.SPACER -> SweSpacer(newId())
        else -> SweSimpleWidget(newId(), type)
    }
}

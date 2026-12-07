package com.vikram.expressiveisland.swe

import com.vikram.expressiveisland.data.NetworkSpeedFormat
import com.vikram.expressiveisland.data.PillBatteryStyle
import com.vikram.expressiveisland.data.PillClockFormat
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** JSON registry. UUIDs identify instances and survive reorder/edit/export/import. */
object SweWidgets {
    fun newId(): String = UUID.randomUUID().toString()

    fun decode(raw: String?): List<SweWidget> {
        if (raw.isNullOrBlank()) return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            val id = obj.optString("id").takeIf(String::isNotBlank) ?: return@mapNotNull null
            when (SweWidgetType.fromTag(obj.optString("type"))) {
                SweWidgetType.CUSTOM_TEXT -> SweCustomText(id, obj.optString("text").take(64),
                    obj.optInt("sizeSp", 12).coerceIn(8, 24), obj.optBoolean("bold", false), obj.optString("colorHex", "#FFFFFFFF").take(9))
                SweWidgetType.SPACER -> SweSpacer(id, obj.optInt("width", 12).coerceIn(0, 160),
                    obj.optBoolean("flexible", false))
                null -> null
                else -> {
                    fun <T : Enum<T>> enumValue(enumClass: Class<T>, key: String, fallback: T): T =
                        runCatching { java.lang.Enum.valueOf(enumClass, obj.optString(key)) }.getOrDefault(fallback)
                    SweSimpleWidget(
                        id = id,
                        type = SweWidgetType.fromTag(obj.optString("type"))!!,
                        batteryStyle = enumValue(PillBatteryStyle::class.java, "batteryStyle", PillBatteryStyle.PERCENTAGE),
                        animateIcon = obj.optBoolean("animateIcon", false),
                        speedFormat = enumValue(NetworkSpeedFormat::class.java, "speedFormat", NetworkSpeedFormat.AUTO),
                        clockFormat = enumValue(PillClockFormat::class.java, "clockFormat", PillClockFormat.HOUR_24),
                        showAmPm = obj.optBoolean("showAmPm", true),
                        dateStyle = obj.optString("dateStyle", "FULL").takeIf { it in setOf("FULL", "PARTIAL") } ?: "FULL",
                        textSizeSp = obj.optInt("textSizeSp", 10).coerceIn(8, 16),
                        bold = obj.optBoolean("bold", true),
                        showIcon = obj.optBoolean("showIcon", true),
                        compact = obj.optBoolean("compact", false),
                        iconName = obj.optString("iconName", "star").take(48),\n                        iconSizeDp = obj.optInt("iconSizeDp", 18).coerceIn(12, 36),
                    )
                }
            }
        }.distinctBy { it.id }
    }

    fun encode(widgets: List<SweWidget>): String =
        JSONArray().apply { widgets.forEach { put(it.toJson()) } }.toString()

    fun create(type: SweWidgetType): SweWidget = when (type) {
        SweWidgetType.CUSTOM_TEXT -> SweCustomText(newId(), "Text")
        SweWidgetType.SPACER -> SweSpacer(newId())
        else -> SweSimpleWidget(newId(), type)
    }
}

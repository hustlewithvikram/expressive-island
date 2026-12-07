package com.vikram.expressiveisland.swe

import org.json.JSONObject

/** Immutable configuration for one resting-pill widget. IDs remain stable across edits/reordering. */
sealed interface SweWidget {
    val id: String
    val type: SweWidgetType
    fun toJson(): JSONObject
    fun isVisible(data: SweData): Boolean = true
    fun widthDp(heightDp: Int): Float
}

enum class SweWidgetType(val title: String) {
    BATTERY("Battery"),
    SOUND_MODE("Sound mode"),
    WIFI("Wi-Fi"),
    MOBILE_NETWORK("Mobile network"),
    NETWORK_SPEED("Network speed"),
    CLOCK("Clock"),
    CUSTOM_TEXT("Custom text"),
    SPACER("Spacer");

    companion object {
        fun fromTag(tag: String): SweWidgetType? = entries.firstOrNull { it.name == tag }
    }
}

data class SweCustomText(
    override val id: String,
    val text: String,
    val sizeSp: Int = 12,
    val bold: Boolean = false,
) : SweWidget {
    override val type = SweWidgetType.CUSTOM_TEXT
    override fun toJson() = JSONObject().put("id", id).put("type", type.name)
        .put("text", text).put("sizeSp", sizeSp).put("bold", bold)
    override fun widthDp(heightDp: Int) = (text.length.coerceIn(1, 32) * sizeSp * 0.58f + 4f)
}

data class SweSpacer(
    override val id: String,
    val width: Int = 12,
    val flexible: Boolean = false,
) : SweWidget {
    override val type = SweWidgetType.SPACER
    override fun toJson() = JSONObject().put("id", id).put("type", type.name)
        .put("width", width).put("flexible", flexible)
    override fun widthDp(heightDp: Int) = if (flexible) 0f else width.coerceIn(0, 160).toFloat()
}

data class SweSimpleWidget(
    override val id: String,
    override val type: SweWidgetType,
) : SweWidget {
    override fun toJson() = JSONObject().put("id", id).put("type", type.name)
    override fun isVisible(data: SweData): Boolean = when (type) {
        SweWidgetType.BATTERY -> data.batteryPercent != null
        SweWidgetType.WIFI -> data.wifiEnabled
        SweWidgetType.MOBILE_NETWORK -> data.mobileConnected
        else -> true
    }
    override fun widthDp(heightDp: Int) = when (type) {
        SweWidgetType.BATTERY -> 38f
        SweWidgetType.SOUND_MODE -> heightDp * 0.7f
        SweWidgetType.WIFI, SweWidgetType.MOBILE_NETWORK -> heightDp * 0.7f
        SweWidgetType.NETWORK_SPEED -> 56f
        SweWidgetType.CLOCK -> 48f
        else -> heightDp * 0.7f
    }
}

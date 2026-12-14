package com.vikram.expressiveisland.swe

import com.vikram.expressiveisland.data.NetworkSpeedFormat
import com.vikram.expressiveisland.data.PillBatteryStyle
import com.vikram.expressiveisland.data.PillClockFormat
import org.json.JSONObject

/** Stable UUID identity belongs to each widget instance, not its position or type. */
sealed interface SweWidget {
    val id: String
    val type: SweWidgetType
    fun toJson(): JSONObject
    fun isVisible(data: SweData): Boolean = true
    fun widthDp(heightDp: Int): Float
}

enum class SweWidgetType(val title: String) {
    BATTERY("Battery"), SOUND_MODE("Sound mode"), WIFI("Wi-Fi"),
    MOBILE_NETWORK("Mobile network"), NETWORK_SPEED("Network speed"),
    CLOCK("Clock"), DATE("Date"), WEEKDAY("Weekday"),
    CHARGING("Charging status"), NETWORK_TYPE("Network type"), STORAGE("Device storage"), MEMORY("Memory usage"), ICON("Icon"),
    CUSTOM_TEXT("Custom text"), SPACER("Spacer");
    companion object { fun fromTag(tag: String) = entries.firstOrNull { it.name == tag } }
}

data class SweCustomText(
    override val id: String, val text: String, val sizeSp: Int = 12, val bold: Boolean = false, val colorHex: String = "#FFFFFFFF",
) : SweWidget {
    override val type = SweWidgetType.CUSTOM_TEXT
    override fun toJson() = JSONObject().put("id", id).put("type", type.name)
        .put("text", text).put("sizeSp", sizeSp).put("bold", bold).put("colorHex", colorHex)
    override fun widthDp(heightDp: Int) = (text.length.coerceIn(1, 32) * sizeSp * 0.58f + 4f)
}

data class SweSpacer(
    override val id: String, val width: Int = 12, val flexible: Boolean = false,
) : SweWidget {
    override val type = SweWidgetType.SPACER
    override fun toJson() = JSONObject().put("id", id).put("type", type.name)
        .put("width", width).put("flexible", flexible)
    override fun widthDp(heightDp: Int) = if (flexible) 0f else width.coerceIn(0, 160).toFloat()
}

data class SweSimpleWidget(
    override val id: String,
    override val type: SweWidgetType,
    val batteryStyle: PillBatteryStyle = PillBatteryStyle.PERCENTAGE,
    val animateIcon: Boolean = false,
    val speedFormat: NetworkSpeedFormat = NetworkSpeedFormat.AUTO,
    val clockFormat: PillClockFormat = PillClockFormat.HOUR_24,
    val showAmPm: Boolean = true,
    val dateStyle: String = "FULL",
    val textSizeSp: Int = 10,
    val bold: Boolean = true,
    val showIcon: Boolean = true,
    val compact: Boolean = false,
    val iconName: String = "star",
    val iconSizeDp: Int = 18,
) : SweWidget {
    override fun toJson() = JSONObject().put("id", id).put("type", type.name)
        .put("batteryStyle", batteryStyle.name).put("animateIcon", animateIcon)
        .put("speedFormat", speedFormat.name).put("clockFormat", clockFormat.name)
        .put("showAmPm", showAmPm).put("dateStyle", dateStyle)
        .put("textSizeSp", textSizeSp).put("bold", bold).put("showIcon", showIcon).put("compact", compact).put("iconName", iconName).put("iconSizeDp", iconSizeDp)
    override fun isVisible(data: SweData): Boolean = when (type) {
        SweWidgetType.BATTERY -> data.batteryPercent != null
        SweWidgetType.WIFI -> data.wifiEnabled
        SweWidgetType.MOBILE_NETWORK -> data.mobileConnected
        else -> true
    }
    override fun widthDp(heightDp: Int) = when (type) {
        SweWidgetType.BATTERY -> when (batteryStyle) { PillBatteryStyle.IPHONE_VERTICAL -> 22f; PillBatteryStyle.IPHONE_HORIZONTAL -> 38f; else -> 42f }
        SweWidgetType.SOUND_MODE, SweWidgetType.WIFI, SweWidgetType.MOBILE_NETWORK -> heightDp * 0.7f
        SweWidgetType.NETWORK_SPEED -> 58f
        SweWidgetType.CLOCK -> 52f
        SweWidgetType.DATE, SweWidgetType.WEEKDAY, SweWidgetType.CHARGING, SweWidgetType.NETWORK_TYPE, SweWidgetType.STORAGE, SweWidgetType.MEMORY -> 64f
        else -> heightDp * 0.7f
    }
}

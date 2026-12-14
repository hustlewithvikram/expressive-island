package com.vikram.expressiveisland.swe

/** Snapshot consumed by resting-pill widgets. Values are nullable until Android reports them. */
data class SweData(
    val batteryPercent: Int? = null,
    val charging: Boolean = false,
    val wifiEnabled: Boolean = false,
    val wifiLevel: Int? = null,
    val mobileConnected: Boolean = false,
    val mobileLevel: Int? = null,
    val soundMode: SoundMode = SoundMode.NORMAL,
    val networkSpeedBytesPerSecond: Long = 0L,
    val unreadCount: Int = 0,
)

enum class SoundMode { NORMAL, VIBRATE, SILENT }

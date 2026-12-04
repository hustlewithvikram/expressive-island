package com.vikram.expressiveisland.core

import android.app.PendingIntent
import android.app.RemoteInput
import android.graphics.drawable.Icon
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Adb
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AirplanemodeInactive
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.DoNotDisturbOff
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.DataSaverOff
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.ScreenLockRotation
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HeadsetOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerOff
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.VpnKeyOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.WifiTetheringOff
import androidx.compose.ui.graphics.vector.ImageVector
import com.vikram.expressiveisland.R
import com.vikram.expressiveisland.service.ProgressData

/**
 * A raw, source-agnostic trigger emitted onto the [IslandEventBus]. Producers (the
 * notification listener, the system-event monitor) stay free of any UI or icon logic;
 * resolving a signal into something displayable is the overlay's responsibility.
 */
/** Distinguishes a live microphone session from a visible typed-prompt interface. */
enum class AssistantInteractionMode { UNKNOWN, VOICE, PROMPT }

sealed interface CutoutSignal {

    /** A notification was posted by another app. */
    data class Notification(
        val packageName: String,
        val title: String?,
        val text: String? = null,
        /** Time the system posted this notification, in wall-clock milliseconds. */
        val postTimeMs: Long = java.lang.System.currentTimeMillis(),
        /** The posting notification's stable key, used to dismiss it from the system. */
        val key: String? = null,
        /** The notification's tap action, fired when the user taps the expanded island. */
        val contentIntent: PendingIntent? = null,
        /** The notification's action buttons (e.g. "Archive", "Mark read"), if any. */
        val actions: List<Action> = emptyList(),
        /**
         * The notification's own large icon — full-colour art the posting app chose for this specific
         * notification (a sender's photo, a podcast cover). Null when it set none.
         */
        val largeIcon: Icon? = null,
        /**
         * The notification's own small icon: the monochrome glyph the status bar shows. Always set by
         * a valid notification, and the fallback when [largeIcon] is null.
         */
        val smallIcon: Icon? = null,
        val progressData: ProgressData? = null,
        val isSilent: Boolean = false,
    ) : CutoutSignal {

        /**
         * A single notification action button. When [reply] is non-null the action expects typed
         * text (a messaging "Reply"); the island shows an inline text field and sends the result
         * through [intent]. When null the action fires [intent] directly.
         */
        data class Action(
            val title: String,
            val intent: PendingIntent,
            val reply: ReplyInput? = null,
        )

        /**
         * The pieces needed to fulfil an inline reply: the [resultKey] the receiving app reads the
         * text under, every [remoteInputs] the action declared (all must be filled in), and an
         * optional [hint] to show in the field.
         */
        data class ReplyInput(
            val resultKey: String,
            val remoteInputs: List<RemoteInput>,
            val hint: String?,
        )
    }

    /** A device-level event occurred. */
    data class System(
        val type: SystemEventType,
        /** Monotonic-in-process sequence assigned by IslandEventBus to distinguish fresh events from replay. */
        val eventId: Long = 0L,
        /** Settings-page test events bypass the persistent-tile duplicate-event filter. */
        val isTest: Boolean = false,
    ) : CutoutSignal

    /** Media started playing on the device (surfaced from any app's media session). */
    data class Music(
        val packageName: String,
        val title: String?,
        val artist: String? = null,
        /** The media session's activity, opened when the user taps the expanded island. */
        val contentIntent: PendingIntent? = null,
    ) : CutoutSignal

    /**
     * A phone call is in progress (surfaced from the dialer's ongoing-call notification). [actions]
     * are the call's own buttons (Hang up, and Answer / Decline / Mute / … when the dialer exposes
     * them), reusing this file's [Notification.Action] so the overlay fires them like any
     * notification action (calls never carry a reply).
     */
    data class Call(
        val packageName: String,
        val callerLabel: String,
        /** The call notification's key, so a tap can open it and removal can end the tile. */
        val key: String? = null,
        /** The dialer's tap action, opened when the user taps the expanded island. */
        val contentIntent: PendingIntent? = null,
        val actions: List<Notification.Action> = emptyList(),
        /** True for a connected call, false while it is still ringing / incoming. */
        val ongoing: Boolean = true,
    ) : CutoutSignal

    /**
     * A countdown timer is running (surfaced from the clock app's ongoing count-down notification).
     * The live remaining time is held on [RunningTimerBus]; [actions] are the notification's own
     * buttons (typically "+ 1:00" and Reset / Stop), reusing [Notification.Action] so the overlay
     * fires them like any notification action (timers never carry a reply).
     */
    data class Timer(
        val packageName: String,
        /** The timer's name when the clock app supplies one, else null. */
        val label: String? = null,
        /** The notification's key, so a tap can open it and removal can clear the tile. */
        val key: String? = null,
        /** The clock app's tap action, opened when the user taps the expanded island. */
        val contentIntent: PendingIntent? = null,
        val actions: List<Notification.Action> = emptyList(),
    ) : CutoutSignal

    /** A live download / transfer notification, kept independent of its notification lifecycle. */
    data class Download(
        val packageName: String,
        val title: String?,
        val text: String? = null,
        val key: String,
        val progressData: ProgressData? = null,
        val contentIntent: PendingIntent? = null,
        val actions: List<Notification.Action> = emptyList(),
        val active: Boolean = true,
    ) : CutoutSignal

    /** Voice assistant activity or response (surfaced from voice assistant media session / app). */
    data class Assistant(
        val packageName: String,
        val title: String? = null,
        val text: String? = null,
        val contentIntent: PendingIntent? = null,
        val active: Boolean = true,
        val interactionMode: AssistantInteractionMode = AssistantInteractionMode.UNKNOWN,
    ) : CutoutSignal
}

/**
 * The closed set of system events the island reacts to. Each carries a default icon and
 * a human-readable label; the default icon may be overridden per-type by the user.
 */
enum class SystemEventType(
    val defaultIcon: ImageVector,
    @param:StringRes val labelRes: Int,
    val accent: Long,
    @param:StringRes val tabLabelRes: Int = labelRes,
) {
    CHARGING_STARTED(
        Icons.Rounded.BatteryChargingFull,
        R.string.event_charging_started,
        0xFF4ADE80
    ),
    CHARGING_STOPPED(Icons.Rounded.PowerOff, R.string.event_charging_stopped, 0xFF94A3B8),
    CHARGING_COMPLETE(
        Icons.Rounded.BatteryChargingFull,
        R.string.event_charging_complete,
        0xFF4ADE80
    ),
    BATTERY_LOW(Icons.Rounded.BatteryAlert, R.string.event_battery_low, 0xFFF87171),
    WIFI_CONNECTED(Icons.Rounded.Wifi, R.string.event_wifi_connected, 0xFF60A5FA),
    WIFI_DISCONNECTED(Icons.Rounded.WifiOff, R.string.event_wifi_disconnected, 0xFF94A3B8),
    USB_MOUNTED(Icons.Rounded.Usb, R.string.event_usb_mounted, 0xFF38BDF8),
    USB_UNMOUNTED(Icons.Rounded.Usb, R.string.event_usb_unmounted, 0xFF94A3B8),
    DEVICE_LOCKED(Icons.Rounded.Lock, R.string.event_device_locked, 0xFFFACC15),
    DEVICE_UNLOCKED(Icons.Rounded.LockOpen, R.string.event_device_unlocked, 0xFFFACC15),
    VPN_CONNECTED(Icons.Rounded.VpnKey, R.string.event_vpn_connected, 0xFF38BDF8),
    VPN_DISCONNECTED(Icons.Rounded.VpnKeyOff, R.string.event_vpn_disconnected, 0xFFF87171),

    ADB_CONNECTED(
        Icons.Rounded.Adb,
        R.string.event_adb_connected,
        0xFF4ADE80,
        R.string.event_adb_connected,
    ),

    ADB_DISCONNECTED(
        Icons.Rounded.Adb,
        R.string.event_adb_disconnected,
        0xFFF87171,
        R.string.event_adb_disconnected,
    ),

    WIRELESS_DEBUGGING_CONNECTED(
        Icons.Rounded.Adb,
        R.string.event_wireless_debugging_connected,
        0xFF38BDF8,
        R.string.event_wireless_debugging_connected,
    ),

    WIRELESS_DEBUGGING_DISCONNECTED(
        Icons.Rounded.Adb,
        R.string.event_wireless_debugging_disconnected,
        0xFFF87171,
    ),
    BLUETOOTH_CONNECTED(
        Icons.Rounded.BluetoothConnected,
        R.string.event_bluetooth_connected,
        0xFF38BDF8
    ),
    BLUETOOTH_DISCONNECTED(
        Icons.Rounded.BluetoothDisabled,
        R.string.event_bluetooth_disconnected,
        0xFFF87171
    ),
    HOTSPOT_ENABLED(Icons.Rounded.WifiTethering, R.string.event_hotspot_enabled, 0xFF4ADE80),
    HOTSPOT_DISABLED(Icons.Rounded.WifiTetheringOff, R.string.event_hotspot_disabled, 0xFFF87171),
    RINGER_NORMAL(Icons.Rounded.VolumeUp, R.string.event_ringer_normal, 0xFF4ADE80),
    RINGER_VIBRATE(Icons.Rounded.Vibration, R.string.event_ringer_vibrate, 0xFFFACC15),
    RINGER_SILENT(Icons.Rounded.VolumeOff, R.string.event_ringer_silent, 0xFFF87171),
    AIRPLANE_MODE_ENABLED(Icons.Rounded.AirplanemodeActive, R.string.event_airplane_enabled, 0xFF60A5FA),
    AIRPLANE_MODE_DISABLED(Icons.Rounded.AirplanemodeInactive, R.string.event_airplane_disabled, 0xFF4ADE80),
    DND_ENABLED(Icons.Rounded.DoNotDisturbOn, R.string.event_dnd_enabled, 0xFFA78BFA),
    DND_DISABLED(Icons.Rounded.DoNotDisturbOff, R.string.event_dnd_disabled, 0xFF4ADE80),
    BATTERY_SAVER_ENABLED(Icons.Rounded.BatterySaver, R.string.event_battery_saver_enabled, 0xFFFACC15),
    BATTERY_SAVER_DISABLED(Icons.Rounded.BatteryFull, R.string.event_battery_saver_disabled, 0xFF4ADE80),
    NFC_ENABLED(Icons.Rounded.Nfc, R.string.event_nfc_enabled, 0xFF60A5FA),
    NFC_DISABLED(Icons.Rounded.Nfc, R.string.event_nfc_disabled, 0xFF94A3B8),
    LOCATION_ENABLED(Icons.Rounded.LocationOn, R.string.event_location_enabled, 0xFF60A5FA),
    LOCATION_DISABLED(Icons.Rounded.LocationOff, R.string.event_location_disabled, 0xFF94A3B8),
    FLASHLIGHT_ENABLED(Icons.Rounded.FlashOn, R.string.event_flashlight_enabled, 0xFFFACC15),
    FLASHLIGHT_DISABLED(Icons.Rounded.FlashOff, R.string.event_flashlight_disabled, 0xFF94A3B8),
    DATA_SAVER_ENABLED(Icons.Rounded.DataSaverOn, R.string.event_data_saver_enabled, 0xFF60A5FA),
    DATA_SAVER_DISABLED(Icons.Rounded.DataSaverOff, R.string.event_data_saver_disabled, 0xFF94A3B8),
    AUTO_ROTATE_ENABLED(Icons.Rounded.ScreenRotation, R.string.event_auto_rotate_enabled, 0xFF60A5FA),
    AUTO_ROTATE_DISABLED(Icons.Rounded.ScreenLockRotation, R.string.event_auto_rotate_disabled, 0xFF94A3B8),
    THERMAL_WARNING(Icons.Rounded.DeviceThermostat, R.string.event_thermal_warning, 0xFFF87171),
    THERMAL_NORMAL(Icons.Rounded.DeviceThermostat, R.string.event_thermal_normal, 0xFF4ADE80),
}

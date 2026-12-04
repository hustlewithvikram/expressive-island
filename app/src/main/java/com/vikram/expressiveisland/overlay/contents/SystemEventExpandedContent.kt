package com.vikram.expressiveisland.overlay.contents

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vikram.expressiveisland.core.SystemEventType
import com.vikram.expressiveisland.core.TorchStateBus
import com.vikram.expressiveisland.core.CenterShortcutExecutor

private val SystemEventNotchSafeSpace = 36.dp

/**
 * Shared, transparent system-event layout. The island owns the background; event content only
 * presents the event's primary state and the most useful information available for that event.
 */
@Composable
fun SystemEventExpandedContent(
    type: SystemEventType,
    deviceName: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val title = stringResource(type.labelRes)
    val presentation = systemEventPresentation(type, deviceName)
    val isTorchEvent = type == SystemEventType.FLASHLIGHT_ENABLED || type == SystemEventType.FLASHLIGHT_DISABLED
    val torchState by TorchStateBus.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Torch controls must be the first thing users see. The generic system-event layout
    // reserves space for the notch and several metadata rows, which can push controls
    // below the visible viewport on shorter expanded islands.
    if (isTorchEvent) {
        TorchExpandedControls(
            isOn = torchState.isOn,
            strengthLevel = torchState.strengthLevel,
            maxStrengthLevel = torchState.maxStrengthLevel,
            onToggle = { CenterShortcutExecutor.setTorchEnabled(context, it) },
            onStrengthChange = { CenterShortcutExecutor.setTorchStrength(context, it) },
        )
        return
    }

    var sliderValue by remember(torchState.maxStrengthLevel) { mutableFloatStateOf(torchState.strengthLevel.toFloat()) }
    var sliderDragging by remember { mutableStateOf(false) }
    LaunchedEffect(torchState.strengthLevel) {
        if (!sliderDragging) sliderValue = torchState.strengthLevel.toFloat()
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        val safeInset = SystemEventNotchSafeSpace.coerceAtMost(maxHeight)
        val contentHeight = (maxHeight - safeInset).coerceAtLeast(0.dp)
        val compact = contentHeight < 116.dp
        val veryCompact = contentHeight < 78.dp

        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(safeInset))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = contentHeight)
                    .height(contentHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(if (veryCompact) 6.dp else 9.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (veryCompact) 34.dp else if (compact) 40.dp else 46.dp)
                                .clip(CircleShape)
                                .background(colors.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                type.defaultIcon,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(if (veryCompact) 19.dp else 23.dp),
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                title,
                                color = colors.onSurface,
                                fontSize = if (veryCompact) 13.sp else if (compact) 15.sp else 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    Modifier.size(6.dp).clip(CircleShape).background(colors.primary),
                                )
                                Text(
                                    presentation.status,
                                    color = colors.primary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (!veryCompact) {
                        HorizontalDivider(
                            color = colors.outlineVariant.copy(alpha = 0.55f),
                            thickness = 0.7.dp,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                presentation.detailLabel,
                                color = colors.onSurfaceVariant,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                            )
                            Text(
                                presentation.detailValue,
                                color = colors.onSurface,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                    }

                    if (isTorchEvent) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                            color = colors.surfaceContainerLow,
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Torch power", color = colors.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text(if (torchState.isOn) "Flashlight is on" else "Flashlight is off", color = colors.onSurfaceVariant, fontSize = 10.sp)
                                    }
                                    Switch(
                                        checked = torchState.isOn,
                                        onCheckedChange = { CenterShortcutExecutor.setTorchEnabled(context, it) },
                                    )
                                }
                                if (torchState.maxStrengthLevel > 1) {
                                    val max = torchState.maxStrengthLevel
                                    val percent = (((sliderValue - 1f) / (max - 1f)) * 100f).toInt().coerceIn(0, 100)
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text("Intensity", color = colors.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                        Spacer(Modifier.weight(1f))
                                        Text("$percent%", color = colors.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Slider(
                                        value = sliderValue.coerceIn(1f, max.toFloat()),
                                        onValueChange = { sliderDragging = true; sliderValue = it },
                                        onValueChangeFinished = {
                                            sliderDragging = false
                                            CenterShortcutExecutor.setTorchStrength(context, sliderValue.toInt())
                                        },
                                        valueRange = 1f..max.toFloat(),
                                        steps = (max - 2).coerceAtLeast(0),
                                        enabled = torchState.isOn,
                                    )
                                    if (!torchState.isOn) {
                                        Text("Turn on the torch to adjust its intensity.", color = colors.onSurfaceVariant, fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                    }
                    if (!compact) {
                        Text(
                            presentation.description,
                            color = colors.onSurfaceVariant,
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private data class EventPresentation(
    val status: String,
    val description: String,
    val detailLabel: String,
    val detailValue: String,
)

private fun systemEventPresentation(
    type: SystemEventType,
    deviceName: String?,
): EventPresentation {
    val enabled = when (type) {
        SystemEventType.DEVICE_UNLOCKED,
        SystemEventType.VPN_CONNECTED,
        SystemEventType.ADB_CONNECTED,
        SystemEventType.WIRELESS_DEBUGGING_CONNECTED,
        SystemEventType.BLUETOOTH_CONNECTED,
        SystemEventType.HOTSPOT_ENABLED,
        SystemEventType.AIRPLANE_MODE_ENABLED,
        SystemEventType.DND_ENABLED,
        SystemEventType.BATTERY_SAVER_ENABLED,
        SystemEventType.NFC_ENABLED,
        SystemEventType.LOCATION_ENABLED,
        SystemEventType.FLASHLIGHT_ENABLED,
        SystemEventType.DATA_SAVER_ENABLED,
        SystemEventType.AUTO_ROTATE_ENABLED,
        SystemEventType.THERMAL_WARNING,
        SystemEventType.RINGER_NORMAL,
        SystemEventType.RINGER_VIBRATE -> true
        else -> false
    }

    val status = when (type) {
        SystemEventType.THERMAL_WARNING -> "Temperature elevated"
        SystemEventType.THERMAL_NORMAL -> "Temperature normal"
        SystemEventType.RINGER_NORMAL -> "Ring mode"
        SystemEventType.RINGER_VIBRATE -> "Vibrate mode"
        SystemEventType.RINGER_SILENT -> "Silent mode"
        SystemEventType.DEVICE_LOCKED -> "Device locked"
        SystemEventType.DEVICE_UNLOCKED -> "Device unlocked"
        SystemEventType.BLUETOOTH_CONNECTED -> "Connected"
        SystemEventType.BLUETOOTH_DISCONNECTED -> "Disconnected"
        else -> if (enabled) "Active" else "Inactive"
    }

    val description = when (type) {
        SystemEventType.DEVICE_LOCKED -> "Your phone is now secured. Notifications and protected content follow your lock-screen settings."
        SystemEventType.DEVICE_UNLOCKED -> "Your phone is unlocked and ready to use."
        SystemEventType.VPN_CONNECTED -> "Your active network is using a VPN tunnel."
        SystemEventType.VPN_DISCONNECTED -> "No active VPN tunnel was detected. Your network is using its normal route."
        SystemEventType.ADB_CONNECTED -> "Android Debug Bridge is available over a USB debugging connection."
        SystemEventType.ADB_DISCONNECTED -> "The USB debugging connection is no longer active."
        SystemEventType.WIRELESS_DEBUGGING_CONNECTED -> "Wireless debugging is active and can accept authorized debugging connections."
        SystemEventType.WIRELESS_DEBUGGING_DISCONNECTED -> "Wireless debugging is no longer active."
        SystemEventType.BLUETOOTH_CONNECTED -> "A Bluetooth accessory is connected to your phone."
        SystemEventType.BLUETOOTH_DISCONNECTED -> "The Bluetooth accessory connection has ended."
        SystemEventType.HOTSPOT_ENABLED -> "Your phone is sharing its mobile connection with nearby devices."
        SystemEventType.HOTSPOT_DISABLED -> "Your phone is no longer sharing its mobile connection."
        SystemEventType.AIRPLANE_MODE_ENABLED -> "Wireless connectivity is restricted by airplane mode."
        SystemEventType.AIRPLANE_MODE_DISABLED -> "Airplane mode is off and wireless radios can operate normally."
        SystemEventType.DND_ENABLED -> "Calls, alerts and notifications are being filtered by Do Not Disturb."
        SystemEventType.DND_DISABLED -> "Do Not Disturb is off. Your normal interruption settings apply."
        SystemEventType.BATTERY_SAVER_ENABLED -> "Background activity and selected visual effects are restricted to reduce power use."
        SystemEventType.BATTERY_SAVER_DISABLED -> "Standard background activity and power settings are restored."
        SystemEventType.NFC_ENABLED -> "Near-field communication is ready for supported taps and payments."
        SystemEventType.NFC_DISABLED -> "Near-field communication is turned off."
        SystemEventType.LOCATION_ENABLED -> "Apps with location permission can access the device's location."
        SystemEventType.LOCATION_DISABLED -> "Device location is turned off for apps and system services."
        SystemEventType.FLASHLIGHT_ENABLED -> "The rear camera flash is currently being used as a torch."
        SystemEventType.FLASHLIGHT_DISABLED -> "The camera torch is turned off."
        SystemEventType.DATA_SAVER_ENABLED -> "Background mobile data is restricted for apps where supported."
        SystemEventType.DATA_SAVER_DISABLED -> "Data Saver restrictions are turned off."
        SystemEventType.AUTO_ROTATE_ENABLED -> "The screen can rotate when you change the device orientation."
        SystemEventType.AUTO_ROTATE_DISABLED -> "The screen orientation is currently locked."
        SystemEventType.THERMAL_WARNING -> "Android reports elevated device temperature. Performance may be reduced to protect the hardware."
        SystemEventType.THERMAL_NORMAL -> "Android reports that device temperature has returned to a normal range."
        SystemEventType.RINGER_NORMAL -> "Incoming calls and alerts can play their configured sounds."
        SystemEventType.RINGER_VIBRATE -> "Incoming calls and alerts use vibration instead of a ringtone."
        SystemEventType.RINGER_SILENT -> "The ringer is muted."
        else -> "The system setting has changed."
    }

    val detailLabel = when (type) {
        SystemEventType.DEVICE_LOCKED, SystemEventType.DEVICE_UNLOCKED -> "Security"
        SystemEventType.VPN_CONNECTED, SystemEventType.VPN_DISCONNECTED -> "Network route"
        SystemEventType.ADB_CONNECTED, SystemEventType.ADB_DISCONNECTED -> "Debug bridge"
        SystemEventType.WIRELESS_DEBUGGING_CONNECTED, SystemEventType.WIRELESS_DEBUGGING_DISCONNECTED -> "Connection"
        SystemEventType.BLUETOOTH_CONNECTED, SystemEventType.BLUETOOTH_DISCONNECTED -> "Device"
        SystemEventType.HOTSPOT_ENABLED, SystemEventType.HOTSPOT_DISABLED -> "Sharing"
        SystemEventType.AIRPLANE_MODE_ENABLED, SystemEventType.AIRPLANE_MODE_DISABLED -> "Wireless radios"
        SystemEventType.DND_ENABLED, SystemEventType.DND_DISABLED -> "Interruption filter"
        SystemEventType.BATTERY_SAVER_ENABLED, SystemEventType.BATTERY_SAVER_DISABLED -> "Power profile"
        SystemEventType.NFC_ENABLED, SystemEventType.NFC_DISABLED -> "Contactless"
        SystemEventType.LOCATION_ENABLED, SystemEventType.LOCATION_DISABLED -> "Location access"
        SystemEventType.FLASHLIGHT_ENABLED, SystemEventType.FLASHLIGHT_DISABLED -> "Torch"
        SystemEventType.DATA_SAVER_ENABLED, SystemEventType.DATA_SAVER_DISABLED -> "Background data"
        SystemEventType.AUTO_ROTATE_ENABLED, SystemEventType.AUTO_ROTATE_DISABLED -> "Orientation"
        SystemEventType.THERMAL_WARNING, SystemEventType.THERMAL_NORMAL -> "Thermal state"
        SystemEventType.RINGER_NORMAL, SystemEventType.RINGER_VIBRATE, SystemEventType.RINGER_SILENT -> "Sound profile"
        else -> "Current state"
    }

    val detailValue = when (type) {
        SystemEventType.RINGER_NORMAL -> "Ring"
        SystemEventType.RINGER_VIBRATE -> "Vibrate"
        SystemEventType.RINGER_SILENT -> "Silent"
        SystemEventType.THERMAL_WARNING -> "Elevated"
        SystemEventType.THERMAL_NORMAL -> "Normal"
        SystemEventType.DEVICE_LOCKED -> "Secured"
        SystemEventType.DEVICE_UNLOCKED -> "Unlocked"
        SystemEventType.VPN_CONNECTED -> "VPN tunnel"
        SystemEventType.VPN_DISCONNECTED -> "Direct network"
        SystemEventType.ADB_CONNECTED -> "USB debugging"
        SystemEventType.ADB_DISCONNECTED -> "Not connected"
        SystemEventType.WIRELESS_DEBUGGING_CONNECTED -> "Wireless"
        SystemEventType.WIRELESS_DEBUGGING_DISCONNECTED -> "Off"
        SystemEventType.BLUETOOTH_CONNECTED -> deviceName?.takeIf { it.isNotBlank() } ?: "Bluetooth accessory"
        SystemEventType.BLUETOOTH_DISCONNECTED -> deviceName?.takeIf { it.isNotBlank() } ?: "Not connected"
        SystemEventType.HOTSPOT_ENABLED -> "Sharing on"
        SystemEventType.HOTSPOT_DISABLED -> "Off"
        SystemEventType.AIRPLANE_MODE_ENABLED -> "Restricted"
        SystemEventType.AIRPLANE_MODE_DISABLED -> "Available"
        SystemEventType.DND_ENABLED -> "Filtering"
        SystemEventType.DND_DISABLED -> "Allowing alerts"
        SystemEventType.BATTERY_SAVER_ENABLED -> "Power saving"
        SystemEventType.BATTERY_SAVER_DISABLED -> "Standard"
        SystemEventType.NFC_ENABLED -> "Ready"
        SystemEventType.NFC_DISABLED -> "Off"
        SystemEventType.LOCATION_ENABLED -> "Available"
        SystemEventType.LOCATION_DISABLED -> "Off"
        SystemEventType.FLASHLIGHT_ENABLED -> "On"
        SystemEventType.FLASHLIGHT_DISABLED -> "Off"
        SystemEventType.DATA_SAVER_ENABLED -> "Restricted"
        SystemEventType.DATA_SAVER_DISABLED -> "Unrestricted"
        SystemEventType.AUTO_ROTATE_ENABLED -> "Auto rotate"
        SystemEventType.AUTO_ROTATE_DISABLED -> "Locked"
        else -> status
    }

    return EventPresentation(status, description, detailLabel, detailValue)
}


@Composable
private fun TorchExpandedControls(
    isOn: Boolean,
    strengthLevel: Int,
    maxStrengthLevel: Int,
    onToggle: (Boolean) -> Unit,
    onStrengthChange: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val max = maxStrengthLevel.coerceAtLeast(1)
    var sliderValue by remember(max) {
        mutableFloatStateOf(strengthLevel.toFloat().coerceIn(1f, max.toFloat()))
    }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(strengthLevel) {
        if (!dragging) sliderValue = strengthLevel.toFloat().coerceIn(1f, max.toFloat())
    }
    val percent = if (max > 1) {
        (((sliderValue - 1f) / (max - 1f)) * 100f).roundToInt().coerceIn(0, 100)
    } else 100

    Column(
        modifier = Modifier.fillMaxSize()
            .padding(horizontal = 18.dp)
            .padding(top = 38.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isOn) SystemEventType.FLASHLIGHT_ENABLED.defaultIcon
                    else SystemEventType.FLASHLIGHT_DISABLED.defaultIcon,
                contentDescription = null,
                tint = if (isOn) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(25.dp),
            )
            Column(
                modifier = Modifier.weight(1f).padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    "Torch",
                    color = colors.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    if (isOn) "On · Rear flash active" else "Off · Ready",
                    color = colors.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            }
            Switch(checked = isOn, onCheckedChange = onToggle)
        }

        Spacer(Modifier.height(20.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Intensity",
                color = colors.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.weight(1f))
            Text(
                if (max > 1) "$percent%" else "Fixed level",
                color = colors.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Spacer(Modifier.height(2.dp))

        TorchIntensitySlider(
            value = sliderValue,
            valueRange = 1f..max.toFloat(),
            enabled = isOn && max > 1,
            onValueChange = {
                dragging = true
                sliderValue = it
            },
            onValueChangeFinished = {
                dragging = false
                if (max > 1) onStrengthChange(sliderValue.roundToInt().coerceIn(1, max))
            },
        )

        if (max <= 1 || !isOn) {
            Text(
                if (max <= 1) "This device supports one torch brightness level."
                else "Turn on the torch to adjust brightness.",
                color = colors.onSurfaceVariant,
                fontSize = 10.sp,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/**
 * A tactile, tick-based intensity control. The tick marks grow around the selected position and
 * taper toward both ends, with a raised centre marker inspired by the iPhone timer wheel.
 */
@Composable
private fun TorchIntensitySlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val latestValueChange by rememberUpdatedState(onValueChange)
    val latestFinished by rememberUpdatedState(onValueChangeFinished)
    val fraction = if (valueRange.endInclusive > valueRange.start) {
        ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    } else 0f

    val interactionModifier = Modifier
        .pointerInput(valueRange, enabled) {
            if (!enabled) return@pointerInput
            var lastTick = value.roundToInt()
            fun updateAt(x: Float) {
                val nextFraction = (x / size.width.toFloat()).coerceIn(0f, 1f)
                val next = valueRange.start + nextFraction * (valueRange.endInclusive - valueRange.start)
                val tick = next.roundToInt()
                if (tick != lastTick) {
                    haptics.performHapticFeedback(
                        androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove,
                    )
                    lastTick = tick
                }
                latestValueChange(next)
            }
            detectTapGestures(
                onTap = {
                    updateAt(it.x)
                    latestFinished()
                },
            )
        }
        .pointerInput(valueRange, enabled) {
            if (!enabled) return@pointerInput
            var lastTick = value.roundToInt()
            detectDragGestures(
                onDragStart = { point ->
                    val nextFraction = (point.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val next = valueRange.start + nextFraction * (valueRange.endInclusive - valueRange.start)
                    latestValueChange(next)
                    lastTick = next.roundToInt()
                },
                onDragEnd = { latestFinished() },
                onDragCancel = { latestFinished() },
            ) { change, _ ->
                change.consume()
                val nextFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                val next = valueRange.start + nextFraction * (valueRange.endInclusive - valueRange.start)
                val tick = next.roundToInt()
                if (tick != lastTick) {
                    haptics.performHapticFeedback(
                        androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove,
                    )
                    lastTick = tick
                }
                latestValueChange(next)
            }
        }

    androidx.compose.foundation.Canvas(
        modifier = Modifier.fillMaxWidth().height(54.dp).then(interactionModifier),
    ) {
        val centerY = size.height / 2f
        val trackStart = 4.dp.toPx()
        val trackEnd = size.width - trackStart
        val trackWidth = (trackEnd - trackStart).coerceAtLeast(1f)
        val selectedX = trackStart + trackWidth * fraction
        val inactive = colors.outlineVariant.copy(alpha = if (enabled) 0.8f else 0.35f)
        val active = colors.primary.copy(alpha = if (enabled) 1f else 0.4f)

        drawLine(
            color = inactive.copy(alpha = 0.45f),
            start = androidx.compose.ui.geometry.Offset(trackStart, centerY),
            end = androidx.compose.ui.geometry.Offset(trackEnd, centerY),
            strokeWidth = 2.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )

        val tickCount =  fortyOneTicks
        for (index in 0 until tickCount) {
            val tickFraction = index / (tickCount - 1f)
            val x = trackStart + trackWidth * tickFraction
            val distance = kotlin.math.abs(x - selectedX) / trackWidth
            val emphasis = (1f - distance * 2.25f).coerceIn(0f, 1f)
            val tickHeight = 5.dp.toPx() + 15.dp.toPx() * emphasis
            val tickColor = if (tickFraction <= fraction) active else inactive
            drawLine(
                color = tickColor,
                start = androidx.compose.ui.geometry.Offset(x, centerY - tickHeight / 2f),
                end = androidx.compose.ui.geometry.Offset(x, centerY + tickHeight / 2f),
                strokeWidth = if (emphasis > 0.75f) 2.dp.toPx() else 1.4.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
        }

        drawRoundRect(
            color = colors.primary,
            topLeft = androidx.compose.ui.geometry.Offset(selectedX - 2.dp.toPx(), centerY - 15.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(4.dp.toPx(), 30.dp.toPx()),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
            alpha = if (enabled) 1f else 0.45f,
        )
        drawCircle(
            color = colors.primary.copy(alpha = if (enabled) 0.14f else 0.06f),
            radius = 13.dp.toPx(),
            center = androidx.compose.ui.geometry.Offset(selectedX, centerY),
        )
    }
}

private const val fortyOneTicks = 41

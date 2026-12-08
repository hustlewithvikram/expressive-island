package com.vikram.expressiveisland.overlay.contents

import android.Manifest
import android.content.Context
import android.net.TrafficStats
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.telephony.TelephonyManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.StatFs
import android.os.Environment
import android.app.ActivityManager
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.core.content.ContextCompat
import com.vikram.expressiveisland.data.CutoutColor
import com.vikram.expressiveisland.data.IconSource
import com.vikram.expressiveisland.data.NetworkSpeedFormat
import com.vikram.expressiveisland.data.PillWidgetType
import com.vikram.expressiveisland.data.PillBatteryStyle
import com.vikram.expressiveisland.data.PillClockFormat
import com.vikram.expressiveisland.data.EmptyPillInfoPreferences
import com.vikram.expressiveisland.swe.SweCustomText
import com.vikram.expressiveisland.swe.SweSimpleWidget
import com.vikram.expressiveisland.swe.SweSpacer
import com.vikram.expressiveisland.swe.SweWidget
import com.vikram.expressiveisland.swe.SweWidgetType
import com.vikram.expressiveisland.overlay.MaterialIconCatalog
import com.vikram.expressiveisland.overlay.loadImageBitmapOrNull
import com.vikram.expressiveisland.overlay.resolve
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

@Composable
fun EmptyPillContent(
    icon: IconSource?,
    containerColor: CutoutColor?,
    leftWidget: PillWidgetType,
    rightWidget: PillWidgetType,
    speedFormat: NetworkSpeedFormat,
    heightDp: Int,
    leftPosition: Float = 0.5f,
    rightPosition: Float = 0.5f,
    batteryStyle: PillBatteryStyle = PillBatteryStyle.PERCENTAGE,
    clockFormat: PillClockFormat = PillClockFormat.HOUR_24,
) {
    val context = LocalContext.current
    val swePreferences = remember(context) { EmptyPillInfoPreferences(context) }
    val sweSettings by swePreferences.settings.collectAsState(initial = com.vikram.expressiveisland.data.EmptyPillInfoSettings())
    val disc = containerColor?.resolve()
    val glyphColor = if (disc != null && disc.luminance() > 0.5f) PillTextColorDark
        else if (disc != null) PillTextColor else LocalContentColor.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = icon) {
        value = when (icon) {
            is IconSource.Image -> withContext(Dispatchers.IO) { icon.uri.toUri().loadImageBitmapOrNull(context) }
            else -> null
        }
    }
    val materialIcon = (icon as? IconSource.Material)?.let { MaterialIconCatalog.iconFor(it.iconName) }
    val speedBytes by produceState(0.0, context) {
        var previousRx = TrafficStats.getTotalRxBytes()
        var previousTx = TrafficStats.getTotalTxBytes()
        while (true) {
            delay(1000)
            val rx = TrafficStats.getTotalRxBytes()
            val tx = TrafficStats.getTotalTxBytes()
            value = (max(0L, rx - previousRx) + max(0L, tx - previousTx)).toDouble()
            previousRx = rx
            previousTx = tx
        }
    }
    val battery by produceState(100, context) {
        val manager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        while (true) {
            val level = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            if (level in 0..100) value = level
            delay(5_000)
        }
    }
    val isCharging by produceState(false, context) {
        val manager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        while (true) {
            value = runCatching { manager.isCharging }.getOrDefault(false)
            delay(2_000)
        }
    }
    val now by produceState(System.currentTimeMillis(), context) {
        while (true) { value = System.currentTimeMillis(); delay(15_000) }
    }
    val networkTransport by produceState("none", context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        while (true) {
            val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            value = when {
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "wifi"
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "cellular"
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "ethernet"
                else -> "none"
            }
            delay(2_000)
        }
    }
    val wifiSignalLevel by produceState(0, context) {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        while (true) {
            val rssi = runCatching { wifi.connectionInfo?.rssi ?: -100 }.getOrDefault(-100)
            value = if (rssi <= -100) 0 else WifiManager.calculateSignalLevel(rssi, 5).coerceIn(0, 4)
            delay(2_000)
        }
    }
    val mobileSignalLevel by produceState(0, context) {
        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        while (true) {
            value = if (android.os.Build.VERSION.SDK_INT >= 28 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == android.content.pm.PackageManager.PERMISSION_GRANTED
            ) runCatching { telephony.signalStrength?.level?.coerceIn(0, 4) ?: 0 }.getOrDefault(0) else 0
            delay(3_000)
        }
    }
    val pulse = rememberInfiniteTransition(label = "persistent-pill-pulse")
    val pulseScale by pulse.animateFloat(0.88f, 1.12f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse),
        label = "persistent-pill-icon-pulse")

    Row(Modifier.fillMaxSize().padding(horizontal = (heightDp * 0.30f).dp),
        verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            sweSettings.left.forEach { widget -> SwePillWidget(widget, heightDp, battery, speedBytes, now, context, networkTransport, wifiSignalLevel, mobileSignalLevel, isCharging) }
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
            sweSettings.right.asReversed().forEach { widget -> SwePillWidget(widget, heightDp, battery, speedBytes, now, context, networkTransport, wifiSignalLevel, mobileSignalLevel, isCharging) }
        }
    }
}


@Composable
private fun IPhoneBatteryIndicator(
    percent: Int,
    charging: Boolean,
    vertical: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val fraction = (percent.coerceIn(0, 100) / 100f)
    val fillColor = when {
        charging -> Color(0xFF34C759)
        percent <= 20 -> Color(0xFFFF453A)
        else -> tint
    }
    val outline = tint.copy(alpha = 0.92f)
    val labelColor = if (fraction > 0.52f && !charging && percent > 20) Color.Black else tint

    Box(
        modifier = modifier.size(
            width = if (vertical) 20.dp else 36.dp,
            height = if (vertical) 30.dp else 17.dp,
        ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = (size.minDimension * 0.085f).coerceAtLeast(1.dp.toPx())
            if (!vertical) {
                val terminalW = size.width * 0.075f
                val bodyRight = size.width - terminalW
                val body = androidx.compose.ui.geometry.Rect(
                    stroke / 2, stroke / 2, bodyRight - stroke / 2, size.height - stroke / 2
                )
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(body.left, body.top),
                    size = Size(body.width, body.height),
                    cornerRadius = CornerRadius(size.height * 0.24f),
                    style = Stroke(stroke),
                )
                val inset = stroke * 1.8f
                val innerWidth = (body.width - inset * 2).coerceAtLeast(0f)
                clipRect(body.left + inset, body.top + inset, body.right - inset, body.bottom - inset) {
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(body.left + inset, body.top + inset),
                        size = Size(innerWidth * fraction, (body.height - inset * 2).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(size.height * 0.16f),
                    )
                }
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(bodyRight, size.height * 0.34f),
                    size = Size(terminalW * 0.65f, size.height * 0.32f),
                    cornerRadius = CornerRadius(size.height * 0.1f),
                )
            } else {
                val terminalH = size.height * 0.07f
                val bodyTop = terminalH
                val body = androidx.compose.ui.geometry.Rect(
                    stroke / 2, bodyTop + stroke / 2, size.width - stroke / 2, size.height - stroke / 2
                )
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(body.left, body.top),
                    size = Size(body.width, body.height),
                    cornerRadius = CornerRadius(size.width * 0.22f),
                    style = Stroke(stroke),
                )
                val inset = stroke * 1.8f
                val innerHeight = (body.height - inset * 2).coerceAtLeast(0f)
                clipRect(body.left + inset, body.top + inset, body.right - inset, body.bottom - inset) {
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(body.left + inset, body.bottom - inset - innerHeight * fraction),
                        size = Size((body.width - inset * 2).coerceAtLeast(0f), innerHeight * fraction),
                        cornerRadius = CornerRadius(size.width * 0.14f),
                    )
                }
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(size.width * 0.34f, 0f),
                    size = Size(size.width * 0.32f, terminalH),
                    cornerRadius = CornerRadius(size.width * 0.08f),
                )
            }
        }
        Text(
            text = "$percent",
            color = labelColor,
            fontSize = if (vertical) 7.sp else 8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
    }
}


@Composable
private fun RowScope.SwePillWidget(
    widget: SweWidget, heightDp: Int, battery: Int, speedBytes: Double, now: Long, context: Context,
    networkTransport: String, wifiSignalLevel: Int, mobileSignalLevel: Int, isCharging: Boolean,
) {
    val color = LocalContentColor.current
    val simple = widget as? SweSimpleWidget
    val fontSize = (simple?.textSizeSp ?: 10).sp
    val fontWeight = if (simple?.bold != false) FontWeight.SemiBold else FontWeight.Normal
    val pulse = rememberInfiniteTransition(label = "swe-widget-${widget.id}")
    val pulseScale by pulse.animateFloat(0.9f, 1.08f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "swe-widget-pulse-${widget.id}")
    when (widget) {
        is SweSpacer -> if (widget.flexible) Spacer(Modifier.weight(1f)) else Spacer(Modifier.width(widget.width.dp))
        is SweCustomText -> Text(widget.text,
            color = Color(runCatching { android.graphics.Color.parseColor(widget.colorHex) }.getOrDefault(android.graphics.Color.WHITE)),
            fontSize = widget.sizeSp.sp,
            fontWeight = if (widget.bold) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
        is SweSimpleWidget -> when (widget.type) {
            SweWidgetType.ICON -> {
                val chosen = MaterialIconCatalog.iconFor(widget.iconName)
                if (chosen != null) Icon(chosen, contentDescription = widget.iconName, tint = color, modifier = Modifier.size(widget.iconSizeDp.dp))
                else Text("★", color = color, fontSize = fontSize, fontWeight = fontWeight)
            }
            SweWidgetType.BATTERY -> {
                if (widget.batteryStyle == PillBatteryStyle.IPHONE_HORIZONTAL ||
                    widget.batteryStyle == PillBatteryStyle.IPHONE_VERTICAL
                ) {
                    IPhoneBatteryIndicator(
                        percent = battery,
                        charging = isCharging,
                        vertical = widget.batteryStyle == PillBatteryStyle.IPHONE_VERTICAL,
                        tint = color,
                        modifier = Modifier.graphicsLayer {
                            if (widget.animateIcon && isCharging) { scaleX = pulseScale; scaleY = pulseScale }
                        },
                    )
                } else {
                    val label = when (widget.batteryStyle) {
                        PillBatteryStyle.PERCENTAGE -> "$battery%"
                        PillBatteryStyle.ICON_WITH_PERCENTAGE -> "▰ $battery%"
                        PillBatteryStyle.VERTICAL -> "▮ $battery"
                        PillBatteryStyle.HORIZONTAL_FILL -> "▰ $battery%"
                        else -> "$battery%"
                    }
                    Text(label, color = color, fontSize = fontSize, fontWeight = fontWeight, maxLines = 1,
                        modifier = Modifier.graphicsLayer { if (widget.animateIcon) { scaleX = pulseScale; scaleY = pulseScale } })
                }
            }
            SweWidgetType.SOUND_MODE -> {
                val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                val label = when (audio.ringerMode) {
                    AudioManager.RINGER_MODE_SILENT -> "Silent"
                    AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
                    else -> "Sound"
                }
                Text(label, color = color, fontSize = fontSize, fontWeight = fontWeight, maxLines = 1)
            }
            SweWidgetType.WIFI -> {
                if (networkTransport == "wifi") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Rounded.Wifi, contentDescription = "Wi-Fi", tint = color, modifier = Modifier.size(16.dp))
                        SignalStrengthBars(wifiSignalLevel, color)
                    }
                }
            }
            SweWidgetType.MOBILE_NETWORK -> SignalStrengthBars(mobileSignalLevel, color)
            SweWidgetType.NETWORK_SPEED -> Text(formatPillSpeed(speedBytes, widget.speedFormat),
                color = color, fontSize = fontSize, fontWeight = fontWeight, maxLines = 1)
            SweWidgetType.CLOCK -> {
                val pattern = if (widget.clockFormat == PillClockFormat.HOUR_12) {
                    if (widget.showAmPm) "hh:mm a" else "hh:mm"
                } else "HH:mm"
                Text(SimpleDateFormat(pattern, Locale.getDefault()).format(Date(now)),
                    color = color, fontSize = fontSize, fontWeight = fontWeight, maxLines = 1)
            }
            SweWidgetType.DATE -> {
                val pattern = if (widget.dateStyle == "PARTIAL") "d MMM" else "d MMM yyyy"
                Text(SimpleDateFormat(pattern, Locale.getDefault()).format(Date(now)),
                    color = color, fontSize = fontSize, fontWeight = fontWeight, maxLines = 1)
            }
            SweWidgetType.WEEKDAY -> Text(SimpleDateFormat("EEE", Locale.getDefault()).format(Date(now)),
                color = color, fontSize = fontSize, fontWeight = fontWeight, maxLines = 1)
            SweWidgetType.CHARGING -> {
                val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
                val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
                Text(if (charging) "Charging" else "On battery", color = color, fontSize = fontSize,
                    fontWeight = fontWeight, maxLines = 1)
            }
            SweWidgetType.NETWORK_TYPE -> when (networkTransport) {
                "wifi" -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Rounded.Wifi, contentDescription = "Wi-Fi", tint = color, modifier = Modifier.size(16.dp))
                    SignalStrengthBars(wifiSignalLevel, color)
                }
                "cellular" -> SignalStrengthBars(mobileSignalLevel, color)
                "ethernet" -> Text("Ethernet", color = color, fontSize = fontSize, fontWeight = fontWeight, maxLines = 1)
                else -> Text("Offline", color = color, fontSize = fontSize, fontWeight = fontWeight, maxLines = 1)
            }
            SweWidgetType.STORAGE -> {
                val stat = StatFs(Environment.getDataDirectory().path)
                val used = stat.totalBytes - stat.availableBytes
                val percent = if (stat.totalBytes > 0) (used * 100 / stat.totalBytes).toInt() else 0
                Text(if (widget.compact) "$percent%" else "Storage $percent%", color = color,
                    fontSize = fontSize, fontWeight = fontWeight, maxLines = 1)
            }
            SweWidgetType.MEMORY -> {
                val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                val info = ActivityManager.MemoryInfo()
                manager.getMemoryInfo(info)
                val used = info.totalMem - info.availMem
                val percent = if (info.totalMem > 0) (used * 100 / info.totalMem).toInt() else 0
                Text(if (widget.compact) "$percent%" else "RAM $percent%", color = color,
                    fontSize = fontSize, fontWeight = fontWeight, maxLines = 1)
            }
            else -> Unit
        }
    }
}

@Composable
private fun PillWidget(
    type: PillWidgetType,
    bitmap: ImageBitmap?,
    materialIcon: androidx.compose.ui.graphics.vector.ImageVector?,
    disc: androidx.compose.ui.graphics.Color?,
    glyphColor: androidx.compose.ui.graphics.Color,
    heightDp: Int,
    pulseScale: Float,
    speed: String,
    battery: Int,
    clock: String,
    batteryStyle: PillBatteryStyle,
    slotModifier: Modifier,
    position: Float,
) {
    Box(slotModifier.fillMaxSize(), contentAlignment = BiasAlignment(horizontalBias = (position.coerceIn(0f, 1f) * 2f - 1f), verticalBias = 0f)) {
    when (type) {
        PillWidgetType.NONE -> Unit
        PillWidgetType.ICON, PillWidgetType.ANIMATED_ICON -> {
            val iconSize = (heightDp * 0.48f).dp
            Box(Modifier.size((heightDp * 0.72f).dp).clip(CircleShape)
                .then(if (disc != null) Modifier.background(disc) else Modifier)
                .graphicsLayer {
                    if (type == PillWidgetType.ANIMATED_ICON) {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                }, contentAlignment = Alignment.Center) {
                when {
                    bitmap != null -> Image(bitmap, null, contentScale = ContentScale.Crop,
                        modifier = Modifier.size(iconSize).clip(CircleShape))
                    materialIcon != null -> Icon(materialIcon, null, tint = glyphColor, modifier = Modifier.size(iconSize))
                    else -> Text("★", color = glyphColor, fontSize = 16.sp)
                }
            }
        }
        PillWidgetType.NETWORK_SPEED -> Text(speed, color = LocalContentColor.current,
            fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        PillWidgetType.BATTERY -> when (batteryStyle) {
            PillBatteryStyle.PERCENTAGE -> Text(
                "$battery%",
                color = LocalContentColor.current,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            PillBatteryStyle.ICON_WITH_PERCENTAGE -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    Modifier.size(width = 22.dp, height = 11.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .border(1.dp, LocalContentColor.current, RoundedCornerShape(3.dp))
                        .padding(2.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        Modifier.fillMaxSize()
                            .graphicsLayer {
                                scaleX = battery / 100f
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                            }
                            .clip(RoundedCornerShape(1.dp))
                            .background(LocalContentColor.current.copy(alpha = 0.72f)),
                    )
                }
                Text("$battery%", color = LocalContentColor.current, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            PillBatteryStyle.VERTICAL -> Box(
                Modifier.size(width = 17.dp, height = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.align(Alignment.TopCenter)
                        .size(width = 7.dp, height = 2.dp)
                        .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                        .background(LocalContentColor.current),
                )
                Box(
                    Modifier.align(Alignment.BottomCenter)
                        .padding(top = 3.dp)
                        .size(width = 15.dp, height = 20.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .border(1.dp, LocalContentColor.current, RoundedCornerShape(3.dp))
                        .padding(2.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        Modifier.fillMaxSize()
                            .graphicsLayer {
                                scaleY = battery / 100f
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                            }
                            .clip(RoundedCornerShape(1.dp))
                            .background(LocalContentColor.current.copy(alpha = 0.72f)),
                    )
                    Text(
                        "$battery",
                        color = if (battery >= 50) androidx.compose.ui.graphics.Color.Black else LocalContentColor.current,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
            PillBatteryStyle.IPHONE_HORIZONTAL -> IPhoneBatteryIndicator(
                percent = battery,
                charging = false,
                vertical = false,
                tint = LocalContentColor.current,
            )
            PillBatteryStyle.IPHONE_VERTICAL -> IPhoneBatteryIndicator(
                percent = battery,
                charging = false,
                vertical = true,
                tint = LocalContentColor.current,
            )
            PillBatteryStyle.HORIZONTAL_FILL -> Box(
                Modifier.size(width = 34.dp, height = 15.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .border(1.dp, LocalContentColor.current, RoundedCornerShape(4.dp))
                    .padding(2.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    Modifier.fillMaxSize()
                        .graphicsLayer {
                            scaleX = battery / 100f
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                        }
                        .clip(RoundedCornerShape(2.dp))
                        .background(LocalContentColor.current.copy(alpha = 0.62f)),
                )
                Text(
                    "$battery%",
                    modifier = Modifier.align(Alignment.Center),
                    color = LocalContentColor.current,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
        PillWidgetType.DATE -> Text(SimpleDateFormat("d MMM", Locale.getDefault()).format(Date()), color = LocalContentColor.current, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        PillWidgetType.WEEKDAY -> Text(SimpleDateFormat("EEE", Locale.getDefault()).format(Date()), color = LocalContentColor.current, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        PillWidgetType.CLOCK -> Text(clock, color = LocalContentColor.current,
            fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
    }
}

private fun formatPillSpeed(bytesPerSecond: Double, format: NetworkSpeedFormat): String {
    val kb = bytesPerSecond / 1024.0
    return when (format) {
        NetworkSpeedFormat.AUTO -> if (kb >= 1024) String.format(Locale.getDefault(), "%.1f MB/s", kb / 1024)
            else String.format(Locale.getDefault(), "%.0f KB/s", kb)
        NetworkSpeedFormat.KBPS -> String.format(Locale.getDefault(), "%.0f KB/s", kb)
        NetworkSpeedFormat.MBPS -> String.format(Locale.getDefault(), "%.2f MB/s", kb / 1024)
    }
}


@Composable
private fun SignalStrengthBars(level: Int, color: Color) {
    Row(
        modifier = Modifier.semantics { contentDescription = "Signal strength: ${level.coerceIn(0, 4)} of 4 bars" },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        for (index in 1..4) {
            Box(
                Modifier
                    .width(3.dp)
                    .height((4 + index * 3).dp)
                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                    .background(if (index <= level.coerceIn(0, 4)) color else color.copy(alpha = 0.24f))
            )
        }
    }
}

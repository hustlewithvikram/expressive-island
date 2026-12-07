package com.vikram.expressiveisland.overlay.contents

import android.content.Context
import android.net.TrafficStats
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.media.AudioManager
import android.os.BatteryManager
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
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
    val speed by produceState("0 KB/s", speedFormat) {
        var previousRx = TrafficStats.getTotalRxBytes()
        var previousTx = TrafficStats.getTotalTxBytes()
        while (true) {
            delay(1000)
            val rx = TrafficStats.getTotalRxBytes()
            val tx = TrafficStats.getTotalTxBytes()
            val rate = (max(0L, rx - previousRx) + max(0L, tx - previousTx)).toDouble()
            previousRx = rx
            previousTx = tx
            value = formatPillSpeed(rate, speedFormat)
        }
    }
    val battery by produceState(100, context) {
        val manager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        while (true) {
            val level = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            if (level in 0..100) value = level
            delay(30_000)
        }
    }
    val clock by produceState("", context, clockFormat) {
        while (true) {
            value = SimpleDateFormat(if (clockFormat == PillClockFormat.HOUR_12) "hh:mm a" else "HH:mm", Locale.getDefault()).format(Date())
            delay(15_000)
        }
    }
    val pulse = rememberInfiniteTransition(label = "persistent-pill-pulse")
    val pulseScale by pulse.animateFloat(0.88f, 1.12f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse),
        label = "persistent-pill-icon-pulse")

    Row(Modifier.fillMaxSize().padding(horizontal = (heightDp * 0.30f).dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (sweSettings.left.isNotEmpty() || sweSettings.right.isNotEmpty()) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                sweSettings.left.forEach { widget -> SwePillWidget(widget, heightDp, battery, speed, clock, context) }
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
                sweSettings.right.asReversed().forEach { widget -> SwePillWidget(widget, heightDp, battery, speed, clock, context) }
            }
        } else {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                PillWidget(leftWidget, bitmap, materialIcon, disc, glyphColor, heightDp, pulseScale, speed, battery, clock, batteryStyle, Modifier, leftPosition)
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                PillWidget(rightWidget, bitmap, materialIcon, disc, glyphColor, heightDp, pulseScale, speed, battery, clock, batteryStyle, Modifier, rightPosition)
            }
        }
    }
}


@Composable
private fun RowScope.SwePillWidget(
    widget: SweWidget,
    heightDp: Int,
    battery: Int,
    speed: String,
    clock: String,
    context: Context,
) {
    val color = LocalContentColor.current
    when (widget) {
        is SweSpacer -> if (widget.flexible) Spacer(Modifier.weight(1f)) else Spacer(Modifier.width(widget.width.dp))
        is SweCustomText -> Text(widget.text, color = color, fontSize = widget.sizeSp.sp,
            fontWeight = if (widget.bold) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
        is SweSimpleWidget -> when (widget.type) {
            SweWidgetType.BATTERY -> Text("$battery%", color = color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            SweWidgetType.SOUND_MODE -> {
                val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                val label = when (audio.ringerMode) {
                    AudioManager.RINGER_MODE_SILENT -> "Silent"
                    AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
                    else -> "Sound"
                }
                Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            SweWidgetType.WIFI -> {
                val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                val capabilities = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
                if (capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
                    Text("Wi-Fi", color = color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
            SweWidgetType.MOBILE_NETWORK -> {
                val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                val capabilities = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
                if (capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) {
                    Text("Mobile", color = color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
            SweWidgetType.NETWORK_SPEED -> Text(speed, color = color, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            SweWidgetType.CLOCK -> Text(clock, color = color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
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

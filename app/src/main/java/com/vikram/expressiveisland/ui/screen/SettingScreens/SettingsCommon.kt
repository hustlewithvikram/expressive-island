package com.vikram.expressiveisland.ui.screen

import android.annotation.SuppressLint
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.vikram.expressiveisland.core.IslandPreviewBus
import com.vikram.expressiveisland.core.IslandPreviewCategory
import com.vikram.expressiveisland.permissions.Permissions
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import com.vikram.expressiveisland.R
import com.vikram.expressiveisland.data.AppearanceSettings
import com.vikram.expressiveisland.data.IslandLayout
import com.vikram.expressiveisland.overlay.island.IslandEvent
import com.vikram.expressiveisland.overlay.island.IslandPreview

/**
 * Pins the actual system island while a settings screen is visible. The preview is rendered by
 * DynamicIsland itself, so appearance, dimensions, animations and tile content stay faithful.
 */
/**
 * Reserves room for the expanded system overlay so it never covers the first controls on the
 * settings page. It collapses with the same state as the real island (including swipe-up collapse).
 */
@Composable
internal fun IslandPreviewSpacer(
    extraHeightDp: Int = 0,
    stableReservation: Boolean = false,
) {
    val expanded = IslandPreviewBus.expandedPreview.collectAsState().value
    val active = IslandPreviewBus.active.collectAsState().value
    val islandHeightDp = IslandPreviewBus.previewHeightDp.collectAsState().value
    // Reserve the expanded footprint whenever the live preview is active. The preview
    // island animates independently above this screen; following its expanded/collapsed state
    // here makes every animation tick relayout the settings page and causes visible vertical jitter.
    val islandReservation = if (active) (islandHeightDp * 1.1f).dp else 0.dp
    // Tile editors can opt into a fixed reservation when the preview intentionally changes
    // between compact and expanded geometries; this prevents every tab switch moving the form.
    val reservation = if (!active) 0.dp else if (stableReservation) {
        extraHeightDp.dp
    } else {
        maxOf(islandReservation, extraHeightDp.dp)
    }
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(reservation),
    )
}

@Composable
internal fun IslandLivePreviewEffect(
    category: IslandPreviewCategory,
    label: String,
    detail: String,
    expanded: Boolean = false,
    systemEventType: com.vikram.expressiveisland.core.SystemEventType? = null,
    enabled: Boolean = true,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewOwner = remember { Any() }

    DisposableEffect(lifecycleOwner, previewOwner, category, label, detail, expanded, systemEventType, enabled) {
        fun refresh() {
            IslandPreviewBus.setCategory(category)
            IslandPreviewBus.setContent(label, detail)
            IslandPreviewBus.setSystemEventType(systemEventType)
            IslandPreviewBus.setExpandedPreview(expanded)
            IslandPreviewBus.activate(
                owner = previewOwner,
                enabled = enabled && Permissions.isAccessibilityGranted(context),
            )
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> refresh()
                Lifecycle.Event.ON_STOP -> IslandPreviewBus.release(previewOwner)
                else -> Unit
            }
        }
        refresh()
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            IslandPreviewBus.release(previewOwner)
        }
    }
}

// Shared building blocks used by more than one settings sub-screen. Kept `internal` so each
// screen file (same package, split across the SettingScreens/ folder) can reach them.

/** A labelled slider flanked by step buttons; commits on release or on each step tap. */
@Composable
internal fun AdjustableSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    onValueChange: (Float) -> Unit,
    onCommit: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SliderRow(
            value = value,
            valueRange = valueRange,
            step = step,
            onValueChange = onValueChange,
            onCommit = onCommit,
        )
    }
}

/** The slider itself flanked by the -/+ step buttons, without any label. */
@Composable
private fun SliderRow(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    onValueChange: (Float) -> Unit,
    onCommit: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(
            onClick = {
                onValueChange((value - step).coerceIn(valueRange))
                onCommit()
            },
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.cd_decrease))
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onCommit,
            valueRange = valueRange,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp),
        )
        FilledTonalIconButton(
            onClick = {
                onValueChange((value + step).coerceIn(valueRange))
                onCommit()
            },
        ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_increase))
        }
    }
}

/**
 * A surface card laid out like [SettingsToggleCard] — title, short description, and a trailing
 * value in place of the switch — with the slider underneath.
 */
@Composable
internal fun SettingsSliderCard(
    shape: Shape,
    title: String,
    description: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    onValueChange: (Float) -> Unit,
    onCommit: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            SliderRow(
                value = value,
                valueRange = valueRange,
                step = step,
                onValueChange = onValueChange,
                onCommit = onCommit,
            )
        }
    }
}

/** A surface card wrapping a title/description and a trailing [Switch]. */
@Composable
internal fun SettingsToggleCard(
    shape: Shape,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val contentAlpha = if (enabled) 1f else 0.38f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
        }
    }
}

/**
 * Like [SettingsToggleCard] but the title/description area is clickable — tapping it runs [onClick]
 * (typically to open a detail screen), while the trailing [Switch] still toggles independently.
 * A chevron marks the row as navigable and a thin divider separates it from the switch, matching the
 * events / dynamic-tiles list rows.
 */
@Composable
internal fun SettingsToggleNavCard(
    shape: Shape,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    leading: @Composable (() -> Unit)? = null,
    showChevron: Boolean = true,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(14.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (showChevron) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                )
                Spacer(Modifier.width(12.dp))
            }

            Box(
                modifier = Modifier
                    .height(28.dp)
                    .width(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )

            Spacer(Modifier.width(12.dp))

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}

/** A miniature "screen" showing the real device cutout and the island as the overlay would place it. */
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
internal fun IslandPreviewPanel(
    background: Color,
    cutout: TopCutout?,
    widthPercent: Int,
    heightDp: Int,
    cornerTopLeftDp: Int,
    cornerTopRightDp: Int,
    cornerBottomLeftDp: Int,
    cornerBottomRightDp: Int,
    offsetXDp: Int,
    offsetYDp: Int,
    expanded: Boolean,
    event: IslandEvent,
    appearance: AppearanceSettings = AppearanceSettings(),
    collapsedHeightDp: Int = IslandLayout.DEFAULT_COLLAPSED.heightDp,
    showActions: Boolean = true,
    onIslandClick: (() -> Unit)? = null,
) {
    val cutoutOutline = Color.White.copy(alpha = 0.28f)
    // Grow the panel so the island (at its offset) always fits without clipping.
    val panelHeight = (offsetYDp + heightDp + 32).coerceIn(150, 340).dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .clip(RoundedCornerShape(24.dp))
            .background(background)
    ) {
        val density = LocalDensity.current
        val panelWidth = maxWidth
        // The panel represents the screen, so the island width is that percentage of it.
        val islandWidth = panelWidth * (widthPercent / 100f)

        // A punch-hole's bounding rect is often taller than the hole (its top edge sits near
        // the screen edge), so use the smaller dimension as the diameter to draw a true circle.
        val diameter = cutout?.let {
            with(density) { minOf(it.widthPx, it.heightPx).toDp() }
        } ?: 28.dp
        val centerFraction = cutout?.centerXFraction ?: 0.5f

        // Real cutout: black hole with a faint outline so it reads on either background.
        Box(
            modifier = Modifier
                .offset(x = panelWidth * centerFraction - diameter / 2f, y = 8.dp)
                .size(diameter)
                .clip(CircleShape)
                .background(Color.Black)
                .border(1.dp, cutoutOutline, CircleShape),
        )

        // The island, positioned exactly as the overlay would place it (top-centre + offset).
        Box(
            modifier = Modifier
                .offset(
                    x = panelWidth / 2f + offsetXDp.dp - islandWidth / 2f,
                    y = offsetYDp.dp,
                )
                .then(if (onIslandClick != null) Modifier.clickable(onClick = onIslandClick) else Modifier),
        ) {
            IslandPreview(
                event = event,
                width = islandWidth,
                heightDp = heightDp,
                cornerTopLeftDp = cornerTopLeftDp,
                cornerTopRightDp = cornerTopRightDp,
                cornerBottomLeftDp = cornerBottomLeftDp,
                cornerBottomRightDp = cornerBottomRightDp,
                expanded = expanded,
                appearance = appearance,
                showActions = showActions,
                collapsedHeightDp = collapsedHeightDp,
            )
        }
    }
}

internal data class TopCutout(
    val widthPx: Int,
    val heightPx: Int,
    val centerXFraction: Float,
)

/** Reads the device's top display cutout once, or null if there isn't one to represent. */
@Composable
internal fun rememberTopCutout(): TopCutout? {
    val view = LocalView.current
    return remember(view) {
        val displayCutout = view.rootWindowInsets?.displayCutout
        val rect = displayCutout?.boundingRectTop
        if (rect != null && rect.width() > 0 && rect.height() > 0) {
            val screenWidth = view.resources.displayMetrics.widthPixels.coerceAtLeast(1)
            TopCutout(
                widthPx = rect.width(),
                heightPx = rect.height(),
                centerXFraction = (rect.exactCenterX() / screenWidth).coerceIn(0f, 1f),
            )
        } else {
            null
        }
    }
}


/* 
 * A simple card section header which you can use to show the section type
 */
@Composable
fun CardSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(0.dp),
    fontSize: TextUnit = 12.sp,
    fontWeight: FontWeight = FontWeight.SemiBold,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Text(
        text = text,
        fontSize = fontSize,
        fontWeight = fontWeight,
        color = color,
        modifier = modifier.padding(padding)
    )
}
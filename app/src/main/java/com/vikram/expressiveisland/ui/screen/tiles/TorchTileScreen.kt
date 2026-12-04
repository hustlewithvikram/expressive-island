package com.vikram.expressiveisland.ui.screen.tiles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vikram.expressiveisland.core.SystemEventType
import com.vikram.expressiveisland.data.TorchTileSettings
import com.vikram.expressiveisland.ui.AppViewModel
import com.vikram.expressiveisland.ui.screen.AdjustableSlider
import com.vikram.expressiveisland.ui.screen.EventDetailScreen
import com.vikram.expressiveisland.ui.screen.SettingsToggleCard

@Composable
internal fun TorchTileScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
) {
    val settings by viewModel.torchTile.collectAsStateWithLifecycle()
    var selectedEvent by remember { mutableStateOf(SystemEventType.FLASHLIGHT_ENABLED) }
    var timeoutSeconds by remember(settings.timeoutSeconds) {
        mutableStateOf(settings.timeoutSeconds.toFloat())
    }

    // One scroll container owns the entire page, including the event appearance editor.
    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Torch behaviour",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
        SettingsToggleCard(
            shape = MaterialTheme.shapes.extraLarge,
            title = "AOD mode",
            description = "Keep the Torch tile permanently visible, even while the flashlight is off",
            checked = settings.alwaysOn,
            onCheckedChange = viewModel::setTorchAlwaysOn,
        )

        // A transient torch pill should time out when Always on is disabled. In persistent mode
        // the timeout is intentionally hidden; turn Always on off to enable automatic dismissal.
        if (!settings.alwaysOn) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AdjustableSlider(
                        label = "Hide after",
                        valueText = if (timeoutSeconds <= 0f) "Never" else "${timeoutSeconds.toInt()} s",
                        value = timeoutSeconds,
                        valueRange = 0f..TorchTileSettings.MAX_TIMEOUT_SECONDS.toFloat(),
                        step = 5f,
                        onValueChange = { timeoutSeconds = it },
                        onCommit = { viewModel.setTorchTimeoutSeconds(timeoutSeconds.toInt()) },
                    )
                    Text(
                        text = "How long the Torch pill stays visible when AOD mode is off. Set to Never to keep it visible until dismissed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "Flashlight event appearance",
            style = MaterialTheme.typography.titleMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = selectedEvent == SystemEventType.FLASHLIGHT_ENABLED,
                onClick = { selectedEvent = SystemEventType.FLASHLIGHT_ENABLED },
                label = { Text("Torch on") },
                leadingIcon = if (selectedEvent == SystemEventType.FLASHLIGHT_ENABLED) {
                    { androidx.compose.material3.Icon(Icons.Rounded.FlashOn, contentDescription = null) }
                } else null,
            )
            FilterChip(
                selected = selectedEvent == SystemEventType.FLASHLIGHT_DISABLED,
                onClick = { selectedEvent = SystemEventType.FLASHLIGHT_DISABLED },
                label = { Text("Torch off") },
                leadingIcon = if (selectedEvent == SystemEventType.FLASHLIGHT_DISABLED) {
                    { androidx.compose.material3.Icon(Icons.Rounded.FlashOn, contentDescription = null) }
                } else null,
            )
        }
        EventDetailScreen(
            type = selectedEvent,
            viewModel = viewModel,
            contentPadding = PaddingValues(0.dp),
            scrollable = false,
            showDuration = false,
        )
    }
}

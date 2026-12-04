package com.vikram.expressiveisland.ui.screen.tiles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import com.vikram.expressiveisland.core.SystemEventType
import com.vikram.expressiveisland.ui.AppViewModel
import com.vikram.expressiveisland.ui.screen.EventDetailScreen

/**
 * Torch tile settings also own the legacy flashlight system-event customisation.
 * Both ON and OFF event configurations remain editable; their existing DataStore
 * entries are reused rather than migrated or deleted.
 */
@Composable
internal fun TorchTileScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
) {
    var selectedEvent by remember { mutableStateOf(SystemEventType.FLASHLIGHT_ENABLED) }

    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
    ) {
        Text(
            text = "Flashlight event appearance",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
        )
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selectedEvent == SystemEventType.FLASHLIGHT_ENABLED,
                onClick = { selectedEvent = SystemEventType.FLASHLIGHT_ENABLED },
                label = { Text("Torch on") },
            )
            FilterChip(
                selected = selectedEvent == SystemEventType.FLASHLIGHT_DISABLED,
                onClick = { selectedEvent = SystemEventType.FLASHLIGHT_DISABLED },
                label = { Text("Torch off") },
            )
        }
        EventDetailScreen(
            type = selectedEvent,
            viewModel = viewModel,
            contentPadding = PaddingValues(0.dp),
        )
    }
}

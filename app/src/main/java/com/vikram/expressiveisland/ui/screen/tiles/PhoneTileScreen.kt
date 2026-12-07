package com.vikram.expressiveisland.ui.screen.tiles

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vikram.expressiveisland.R
import com.vikram.expressiveisland.core.DynamicTile
import com.vikram.expressiveisland.core.IslandPreviewCategory
import com.vikram.expressiveisland.data.CallState
import com.vikram.expressiveisland.data.MiniCallTapAction
import com.vikram.expressiveisland.ui.AppViewModel
import com.vikram.expressiveisland.ui.components.ExpressiveSegmentedRow
import com.vikram.expressiveisland.ui.screen.ColorPickerCard
import com.vikram.expressiveisland.ui.screen.IslandLivePreviewEffect
import com.vikram.expressiveisland.ui.screen.IslandPreviewSpacer
import com.vikram.expressiveisland.ui.screen.SettingsToggleCard

private enum class PhoneSettingsTab(val label: String) {
    INCOMING("Incoming"), OUTGOING("Outgoing"), ONGOING("Ongoing"),
}

private enum class PhonePresentationTab(val label: String) { MINI("Mini pill"), EXPANDED("Expanded") }

/**
 * Phone tile editor. Each tab selects a real call state in the live island preview, while its
 * controls stay grouped by the part of the call lifecycle they affect.
 */
@Composable
internal fun PhoneTileScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
) {
    val settings by viewModel.phoneTile.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(PhoneSettingsTab.INCOMING) }
    var selectedPresentation by remember { mutableStateOf(PhonePresentationTab.MINI) }
    var phoneStateGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val phoneStatePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> phoneStateGranted = granted }
    var contactsGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> contactsGranted = granted }

    val previewDetail = when (selectedTab) {
        PhoneSettingsTab.INCOMING -> "Incoming call"
        PhoneSettingsTab.OUTGOING -> "Outgoing call"
        PhoneSettingsTab.ONGOING -> "Ongoing call"
    }
    val stateEnabled = when (selectedTab) {
        PhoneSettingsTab.INCOMING -> settings.incomingEnabled
        PhoneSettingsTab.OUTGOING -> settings.outgoingEnabled
        PhoneSettingsTab.ONGOING -> settings.ongoingEnabled
    }
    val callState = when (selectedTab) {
        PhoneSettingsTab.INCOMING -> CallState.INCOMING
        PhoneSettingsTab.OUTGOING -> CallState.OUTGOING
        PhoneSettingsTab.ONGOING -> CallState.ONGOING
    }
    val defaultExpanded = when (callState) {
        CallState.INCOMING -> settings.incomingDefaultCallUiExpanded
        CallState.OUTGOING -> settings.outgoingDefaultCallUiExpanded
        CallState.ONGOING -> settings.ongoingDefaultCallUiExpanded
    }
    val miniShowPhoto = when (callState) {
        CallState.INCOMING -> settings.incomingMiniShowPhoto
        CallState.OUTGOING -> settings.outgoingMiniShowPhoto
        CallState.ONGOING -> settings.ongoingMiniShowPhoto
    }
    val miniShowActions = when (callState) {
        CallState.INCOMING -> settings.incomingMiniShowActions
        CallState.OUTGOING -> settings.outgoingMiniShowActions
        CallState.ONGOING -> settings.ongoingMiniShowActions
    }
    val miniShowDuration = when (callState) {
        CallState.INCOMING -> settings.incomingMiniShowDuration
        CallState.OUTGOING -> settings.outgoingMiniShowDuration
        CallState.ONGOING -> settings.ongoingMiniShowDuration
    }
    val expandedShowPhoto = when (callState) {
        CallState.INCOMING -> settings.incomingShowPhoto
        CallState.OUTGOING -> settings.outgoingShowPhoto
        CallState.ONGOING -> settings.ongoingShowPhoto
    }
    val expandedShowActions = when (callState) {
        CallState.INCOMING -> settings.incomingShowActions
        CallState.OUTGOING -> settings.outgoingShowActions
        CallState.ONGOING -> settings.ongoingShowActions
    }
    val expandedShowDuration = when (callState) {
        CallState.INCOMING -> settings.incomingShowDuration
        CallState.OUTGOING -> settings.outgoingShowDuration
        CallState.ONGOING -> settings.ongoingShowDuration
    }
    val previewExpanded = selectedPresentation == PhonePresentationTab.EXPANDED
    LaunchedEffect(selectedTab, defaultExpanded) {
        selectedPresentation = if (defaultExpanded) PhonePresentationTab.EXPANDED else PhonePresentationTab.MINI
    }

    IslandLivePreviewEffect(
        category = IslandPreviewCategory.PHONE_TILE,
        label = "Alex Morgan",
        detail = previewDetail,
        expanded = previewExpanded,
        enabled = stateEnabled,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // The call preview can be taller than the standard expanded island. Keep the first setting
        // below its full visual footprint so the preview never covers controls while scrolling.
        IslandPreviewSpacer(extraHeightDp = 300, stableReservation = true)

        ExpressiveSegmentedRow(
            options = PhoneSettingsTab.entries.map { it.label },
            selectedIndex = PhoneSettingsTab.entries.indexOf(selectedTab),
            onSelect = {
                selectedTab = PhoneSettingsTab.entries[it]
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
        )

        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            SettingsToggleCard(
                shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
                title = "Enable ${selectedTab.label.lowercase()} calls",
                description = "Show or hide this call type in the island.",
                checked = stateEnabled,
                onCheckedChange = { viewModel.setPhoneCallStateEnabled(when (selectedTab) {
                    PhoneSettingsTab.INCOMING -> CallState.INCOMING
                    PhoneSettingsTab.OUTGOING -> CallState.OUTGOING
                    PhoneSettingsTab.ONGOING -> CallState.ONGOING
                }, it) },
            )
            DefaultCallUiSetting(
                shape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp, topStart = 4.dp, topEnd = 4.dp),
                expanded = defaultExpanded,
                onExpandedChange = { expanded ->
                    viewModel.setPhoneDefaultCallUiExpanded(callState, expanded)
                    selectedPresentation = if (expanded) PhonePresentationTab.EXPANDED else PhonePresentationTab.MINI
                },
            )
        }

        ExpressiveSegmentedRow(
            options = PhonePresentationTab.entries.map { it.label },
            selectedIndex = PhonePresentationTab.entries.indexOf(selectedPresentation),
            onSelect = {
                selectedPresentation = PhonePresentationTab.entries[it]
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        )

        SectionLabel("Shared call behaviour")
        SettingsToggleCard(
            shape = RoundedCornerShape(24.dp),
            title = "Collapse on outside touch",
            description = "Applies to incoming, outgoing and ongoing calls. Tap outside an expanded call to return it to the mini pill.",
            checked = settings.collapseOnOutsideTouch,
            onCheckedChange = viewModel::setPhoneCollapseOnOutsideTouch,
        )

        if (selectedPresentation == PhonePresentationTab.MINI && stateEnabled) {
            SectionLabel("Mini pill appearance")
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                SettingsToggleCard(
                    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
                title = "Use real contact photo",
                description = "Off shows an illustrated avatar in the same round contact slot.",
                checked = miniShowPhoto,
                onCheckedChange = { enabled ->
                    viewModel.setPhoneMiniShowPhoto(callState, enabled)
                    if (enabled && !contactsGranted) contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                },
            )
                SettingsToggleCard(
                shape = RoundedCornerShape(4.dp),
                title = stringResource(R.string.phone_show_actions_title),
                description = "Show compact call actions when the dialer provides them.",
                checked = miniShowActions,
                onCheckedChange = { viewModel.setPhoneMiniShowActions(callState, it) },
            )
                if (selectedTab == PhoneSettingsTab.ONGOING) SettingsToggleCard(
                shape = RoundedCornerShape(4.dp),
                title = stringResource(R.string.phone_show_duration_title),
                description = "Show the live call duration in the mini pill.",
                checked = miniShowDuration,
                onCheckedChange = { viewModel.setPhoneMiniShowDuration(callState, it) },
            )
                MiniCallTapActionSetting(
                shape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp, topStart = 4.dp, topEnd = 4.dp),
                action = when (selectedTab) {
                    PhoneSettingsTab.INCOMING -> settings.incomingMiniTapAction
                    PhoneSettingsTab.OUTGOING -> settings.outgoingMiniTapAction
                    PhoneSettingsTab.ONGOING -> settings.ongoingMiniTapAction
                },
                onAction = { viewModel.setPhoneMiniCallTapAction(when (selectedTab) {
                    PhoneSettingsTab.INCOMING -> CallState.INCOMING
                    PhoneSettingsTab.OUTGOING -> CallState.OUTGOING
                    PhoneSettingsTab.ONGOING -> CallState.ONGOING
                }, it) },
                )
            }
        } else if (selectedPresentation == PhonePresentationTab.MINI) {
            Text("${selectedTab.label} calls are disabled.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp))
        }

        if (selectedPresentation == PhonePresentationTab.EXPANDED && stateEnabled && expandedShowPhoto && !contactsGranted) {
            Text(
                text = "The dialer's own caller image is used when available. Allow contact access to load saved contact photos when the dialer does not provide one.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Button(
                onClick = { contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS) },
                modifier = Modifier.padding(horizontal = 8.dp),
            ) {
                Text("Allow contact access")
            }
        }

        if (selectedPresentation == PhonePresentationTab.EXPANDED) when (selectedTab) {
            PhoneSettingsTab.INCOMING -> {
                SectionLabel("Incoming call")
                if (settings.incomingEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                SettingsToggleCard(
                    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
                    title = "Use real contact photo",
                    description = "Off shows an illustrated avatar in the same round contact slot.",
                    checked = expandedShowPhoto,
                    onCheckedChange = { enabled ->
                        viewModel.setPhoneShowPhoto(callState, enabled)
                        if (enabled && !contactsGranted) {
                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                    },
                )
                SettingsToggleCard(
                    shape = RoundedCornerShape(4.dp),
                    title = stringResource(R.string.phone_show_actions_title),
                    description = "Show Answer and Decline actions on the incoming call.",
                    checked = expandedShowActions,
                    onCheckedChange = { viewModel.setPhoneShowActions(callState, it) },
                )
                SettingsToggleCard(
                    shape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp, topStart = 4.dp, topEnd = 4.dp),
                    title = stringResource(R.string.phone_button_labels_title),
                    description = "Show or hide text labels on expanded call buttons.",
                    checked = settings.showButtonLabels,
                    onCheckedChange = viewModel::setPhoneShowButtonLabels,
                )

                }

                SectionLabel("Incoming button colours")
                ColorPickerCard(
                    label = stringResource(R.string.phone_incoming_answer_color_label),
                    selected = settings.incomingAnswerColor,
                    onSelect = { it?.let(viewModel::setPhoneIncomingAnswerColor) },
                )
                ColorPickerCard(
                    label = stringResource(R.string.phone_incoming_hangup_color_label),
                    selected = settings.incomingHangUpColor,
                    onSelect = { it?.let(viewModel::setPhoneIncomingHangUpColor) },
                )
                } else {
                    Text(
                        text = "Incoming call island and preview are disabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                    )
                }
            }

            PhoneSettingsTab.OUTGOING -> {
                SectionLabel("Outgoing call")
                if (settings.outgoingEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                SettingsToggleCard(
                    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
                    title = "Use real contact photo",
                    description = "Off shows an illustrated avatar in the same round contact slot.",
                    checked = expandedShowPhoto,
                    onCheckedChange = { viewModel.setPhoneShowPhoto(callState, it) },
                )
                SettingsToggleCard(
                    shape = RoundedCornerShape(4.dp),
                    title = stringResource(R.string.phone_show_actions_title),
                    description = "Show the dialer's cancel or end-call action when it is provided.",
                    checked = expandedShowActions,
                    onCheckedChange = { viewModel.setPhoneShowActions(callState, it) },
                )
                }

                SettingsToggleCard(
                    shape = RoundedCornerShape(24.dp),
                    title = "Show button labels",
                    description = "Show or hide text labels on the expanded call controls.",
                    checked = settings.showButtonLabels,
                    onCheckedChange = viewModel::setPhoneShowButtonLabels,
                )

                SectionLabel("Outgoing hang-up colour")
                ColorPickerCard(
                    label = stringResource(R.string.phone_hangup_color_label),
                    selected = settings.hangUpColor,
                    onSelect = { it?.let(viewModel::setPhoneHangUpColor) },
                )
                Text(
                    text = "The outgoing preview is simulated. Actual outgoing-call detection depends on whether your dialer publishes a call notification.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                )
                } else {
                    Text(
                        text = "Outgoing call island and preview are disabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                    )
                }
            }

            PhoneSettingsTab.ONGOING -> {
                SectionLabel("Ongoing call")
                if (settings.ongoingEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                SettingsToggleCard(
                    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
                    title = "Use real contact photo",
                    description = "Off shows an illustrated avatar in the same round contact slot.",
                    checked = expandedShowPhoto,
                    onCheckedChange = { viewModel.setPhoneShowPhoto(callState, it) },
                )
                SettingsToggleCard(
                    shape = RoundedCornerShape(4.dp),
                    title = stringResource(R.string.phone_show_duration_title),
                    description = stringResource(R.string.phone_show_duration_desc),
                    checked = expandedShowDuration,
                    onCheckedChange = { viewModel.setPhoneShowDuration(callState, it) },
                )
                SettingsToggleCard(
                    shape = RoundedCornerShape(4.dp),
                    title = stringResource(R.string.phone_show_actions_title),
                    description = "Show the in-call controls and Hang up action.",
                    checked = expandedShowActions,
                    onCheckedChange = { viewModel.setPhoneShowActions(callState, it) },
                )
                SettingsToggleCard(
                    shape = RoundedCornerShape(4.dp),
                    title = "Show button labels",
                    description = "Show or hide text labels on the expanded call controls.",
                    checked = settings.showButtonLabels,
                    onCheckedChange = viewModel::setPhoneShowButtonLabels,
                )

                SettingsToggleCard(
                    shape = RoundedCornerShape(4.dp),
                    title = "Contact photo background",
                    description = "Use the caller's photo behind the expanded call controls. This never affects the compact or mini pill.",
                    checked = settings.expandedPhotoBackground,
                    onCheckedChange = viewModel::setPhoneExpandedPhotoBackground,
                )
                SettingsToggleCard(
                    shape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp, topStart = 4.dp, topEnd = 4.dp),
                    title = "Blur background",
                    description = "Soften the contact photo to keep call controls and text readable.",
                    checked = settings.expandedPhotoBlur,
                    onCheckedChange = viewModel::setPhoneExpandedPhotoBlur,
                )
                if (settings.expandedPhotoBackground && settings.expandedPhotoBlur) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = "Blur intensity · ${settings.expandedPhotoBlurRadius.toInt()} dp",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Slider(
                            value = settings.expandedPhotoBlurRadius,
                            onValueChange = viewModel::setPhoneExpandedPhotoBlurRadius,
                            valueRange = 0f..40f,
                        )
                    }
                }
                }

                SectionLabel("In-call button colours")
                ColorPickerCard(
                    label = stringResource(R.string.phone_expanded_hangup_color_label),
                    selected = settings.expandedHangUpColor,
                    onSelect = { it?.let(viewModel::setPhoneExpandedHangUpColor) },
                )
                } else {
                    Text(
                        text = "Ongoing call island and preview are disabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                    )
                }
            }
        }

        SectionLabel("Call detection")
        Text(
            text = stringResource(R.string.phone_call_detection_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        if (!phoneStateGranted) {
            Button(
                onClick = { phoneStatePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE) },
                modifier = Modifier.padding(horizontal = 8.dp),
            ) {
                Text(stringResource(R.string.phone_enable_call_detection))
            }
        } else {
            Text(
                text = stringResource(R.string.phone_call_detection_enabled),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
        Text(
            text = stringResource(R.string.phone_tile_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun SectionLabel(label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 2.dp),
    )
}


private data class PhoneDialogOption(
    val title: String,
    val description: String,
    val value: String,
)

@Composable
private fun PhoneDialogSelectorCard(
    title: String,
    description: String,
    selectedLabel: String,
    options: List<PhoneDialogOption>,
    selectedValue: String,
    onSelected: (String) -> Unit,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
) {
    var showDialog by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .clickable { showDialog = true }
                .padding(start = 16.dp, end = 14.dp, top = 15.dp, bottom = 15.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Text(selectedLabel, modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp), style = MaterialTheme.typography.labelLarge)
                }
            }
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Choose $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(7.dp).size(20.dp),
                )
            }
        }
    }
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { option ->
                        val selected = option.value == selectedValue
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    onSelected(option.value)
                                    showDialog = false
                                },
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                        ) {
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(option.title, style = MaterialTheme.typography.bodyLarge, fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Medium)
                                    Text(option.description, style = MaterialTheme.typography.bodySmall, color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f) else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                androidx.compose.material3.RadioButton(
                                    selected = selected,
                                    onClick = {
                                        onSelected(option.value)
                                        showDialog = false
                                    },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) { Text("Done") }
            },
            shape = RoundedCornerShape(28.dp),
        )
    }
}

@Composable
private fun DefaultCallUiSetting(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
) {
    PhoneDialogSelectorCard(
        title = "Default call UI",
        description = "Choose how this call type first appears.",
        selectedLabel = if (expanded) "Expanded view" else "Mini pill",
        selectedValue = if (expanded) "expanded" else "mini",
        onSelected = { onExpandedChange(it == "expanded") },
        shape = shape,
        options = listOf(
            PhoneDialogOption("Mini pill", "Start compact around the camera cutout.", "mini"),
            PhoneDialogOption("Expanded view", "Show the full call controls immediately.", "expanded"),
        ),
    )
}

@Composable
private fun MiniCallTapActionSetting(
    action: MiniCallTapAction,
    onAction: (MiniCallTapAction) -> Unit,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
) {
    PhoneDialogSelectorCard(
        title = "When the mini pill is tapped",
        description = "Choose what happens when you tap the compact call pill.",
        selectedLabel = if (action == MiniCallTapAction.EXPAND_ISLAND) "Expand island" else "Open dialer",
        selectedValue = action.name,
        onSelected = {
            onAction(runCatching { MiniCallTapAction.valueOf(it) }.getOrDefault(MiniCallTapAction.EXPAND_ISLAND))
        },
        shape = shape,
        options = listOf(
            PhoneDialogOption("Expand island", "Open the expanded call controls.", MiniCallTapAction.EXPAND_ISLAND.name),
            PhoneDialogOption("Open dialer", "Switch to the dialer's full call screen.", MiniCallTapAction.OPEN_DIALER.name),
        ),
    )
}

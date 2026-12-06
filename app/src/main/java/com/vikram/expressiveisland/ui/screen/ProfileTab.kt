package com.vikram.expressiveisland.ui.screen

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.content.pm.PackageManager
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PhoneCallback
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.rounded.Terminal
import com.vikram.expressiveisland.system.ShizukuState
import com.vikram.expressiveisland.system.ShizukuStatus
import kotlinx.coroutines.launch
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.vikram.expressiveisland.R
import com.vikram.expressiveisland.notifications.TestCaller
import com.vikram.expressiveisland.notifications.TestNotifier
import com.vikram.expressiveisland.permissions.Permissions
import com.vikram.expressiveisland.ui.AppViewModel
import com.vikram.expressiveisland.ui.components.ExpressiveSegmentedRow
import com.vikram.expressiveisland.ui.pageTransition
import com.vikram.expressiveisland.ui.theme.AppTheme
import com.vikram.expressiveisland.ui.theme.ThemeColorPreset

/**
 * Screens reachable from the Profile tab.
 *
 * Testing remains as a route for compatibility with existing navigation.
 * The actual testing controls are now displayed directly on the Profile list.
 */
enum class ProfileRoute {
    List,
    Access,
    TestingTriggers,
    About,
    Changelog,
    PermissionDetails,
    AppUpdates,
    Backup,
    Appearance,
}

@Composable
fun ProfileTab(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    route: ProfileRoute,
    onOpenAccess: () -> Unit,
    onOpenTestingTriggers: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenChangelog: () -> Unit,
    onOpenPermissionDetails: () -> Unit,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAppearance: () -> Unit,
) {
    val routeStateHolder = rememberSaveableStateHolder()
    AnimatedContent(
        targetState = route,
        transitionSpec = {
            // Nested destinations move forward when their depth increases and reverse when
            // returning to their parent. Checking only for List made PermissionDetails -> Access
            // and Changelog -> About animate in the wrong direction.
            fun depth(value: ProfileRoute): Int = when (value) {
                ProfileRoute.List -> 0
                ProfileRoute.Access, ProfileRoute.TestingTriggers, ProfileRoute.About,
                ProfileRoute.AppUpdates, ProfileRoute.Backup, ProfileRoute.Appearance -> 1
                ProfileRoute.PermissionDetails, ProfileRoute.Changelog -> 2
            }
            val dir = if (depth(targetState) > depth(initialState)) 1 else -1
            pageTransition(
                viewModel.appearance.value.pageTransitionStyle,
                dir,
            )
        },
        label = "profileRoute",
    ) { current ->
        routeStateHolder.SaveableStateProvider(current) {
        when (current) {
            ProfileRoute.List -> {
                ProfileList(
                    viewModel = viewModel,
                    contentPadding = contentPadding,
                    onOpenAccess = onOpenAccess,
                    onOpenTestingTriggers = onOpenTestingTriggers,
                    onOpenAbout = onOpenAbout,
                    onOpenUpdates = onOpenUpdates,
                    onOpenChangelog = onOpenChangelog,
                    onOpenPermissionDetails = onOpenPermissionDetails,
                    onExportSettings = onExportSettings,
                    onImportSettings = onImportSettings,
                    onOpenBackup = onOpenBackup,
                    onOpenAppearance = onOpenAppearance,
                )
            }

            ProfileRoute.Access -> {
                AccessSubpage(contentPadding = contentPadding)
            }

            ProfileRoute.TestingTriggers -> {
                TestingTriggersSubpage(contentPadding)
            }

            ProfileRoute.About -> {
                AboutSubpage(contentPadding = contentPadding)
            }

            ProfileRoute.Changelog -> {
                ChangelogScreen(contentPadding)
            }

            ProfileRoute.AppUpdates -> {
                AppUpdatesScreen(contentPadding = contentPadding)
            }

            ProfileRoute.PermissionDetails -> {
                PermissionDetailsScreen(contentPadding)
            }

            ProfileRoute.Backup -> BackupSubpage(contentPadding, onExportSettings, onImportSettings)
            ProfileRoute.Appearance -> AppearanceSubpage(viewModel, contentPadding)
        }
        }
    }
}

@Composable
private fun ProfileList(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onOpenAccess: () -> Unit,
    onOpenTestingTriggers: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenChangelog: () -> Unit,
    onOpenPermissionDetails: () -> Unit,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAppearance: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(
                rememberScrollState(),
            )
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {

        // =====================================================================
        // HEADER
        // =====================================================================

        AppHeader()

        Spacer(
            modifier = Modifier.height(20.dp),
        )

        // Appearance and backup are dedicated destinations to keep the Profile overview focused.
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ProfileDestinationCard(
                icon = Icons.Rounded.ColorLens,
                title = "Appearance",
                description = "Choose your app theme and language",
                onClick = onOpenAppearance,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
            )
            ProfileDestinationCard(
                icon = Icons.Rounded.Layers,
                title = "Backup & restore",
                description = "Export your settings or restore them from a backup",
                onClick = onOpenBackup,
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp, topStart = 4.dp, topEnd = 4.dp),
            )
        }

        // =====================================================================
        // PROFILE SUBPAGES
        // =====================================================================

        SectionHeader(
            title = stringResource(R.string.profile_manage_section),
            description = stringResource(R.string.profile_manage_description),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp)),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ProfileDestinationCard(
                icon = Icons.Rounded.Shield,
                title = stringResource(R.string.profile_access_title),
                description = stringResource(R.string.profile_access_description),
                onClick = onOpenAccess,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
            )

            ProfileDestinationCard(
                icon = Icons.Rounded.Layers,
                title = stringResource(R.string.profile_testing_title),
                description = stringResource(R.string.profile_testing_description),
                onClick = onOpenTestingTriggers,
                shape = RoundedCornerShape(4.dp),
            )

            ProfileDestinationCard(
                icon = Icons.Rounded.Info,
                title = stringResource(R.string.profile_about_title),
                description = stringResource(R.string.profile_about_description),
                onClick = onOpenAbout,
                shape = RoundedCornerShape(4.dp),
            )

            ProfileDestinationCard(
                icon = Icons.Rounded.SystemUpdate,
                title = stringResource(R.string.profile_updater_title),
                description = stringResource(R.string.profile_updater_description),
                onClick = onOpenUpdates,
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp, topStart = 4.dp, topEnd = 4.dp),
            )
        }

        Spacer(
            modifier = Modifier.height(8.dp),
        )
    }
}

@Composable
private fun BackupSubpage(
    contentPadding: PaddingValues,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SectionHeader(
            title = "Backup & restore",
            description = "Create a portable copy of your setup, keep it somewhere safe, and restore it whenever you need it.",
        )

        // Primary actions stay together so users can immediately create or restore a file.
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Upload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Manual backup",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Export your current settings as a JSON file",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Button(
                    onClick = onExportSettings,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Create backup")
                }

                androidx.compose.material3.OutlinedButton(
                    onClick = onImportSettings,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Restore from backup file")
                }

                Text(
                    "Choose the destination when exporting, or browse your device for an existing Expressive Island backup when restoring.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "What's included",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "A backup contains the app's configurable preferences, so your setup can be moved to another installation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val included = listOf(
                    "Appearance, theme and layout preferences",
                    "Notification icons, events and behaviour",
                    "Dynamic tiles and their configurations",
                    "Assistant and other integration preferences",
                    "Status bar, permission dot and customisation settings",
                )
                included.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(item, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        "The JSON stores settings, not the app itself, Android permissions, notification history or external media files. Some permissions may need to be granted again after moving to another phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Restore safely",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    "Restoring applies the settings contained in the selected file. Settings that are not present in an older backup are left unchanged.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Create a fresh backup of your current setup before restoring, especially when switching devices or testing an older configuration.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Manage your backup files",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Backups are standard JSON files. Save copies in a folder you can find later, transfer them to another device, or keep multiple dated versions before making major changes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "For privacy, review a backup before sharing it. It may contain personal configuration choices and references to custom resources.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AppearanceSubpage(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
) {
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    val colorPreset by viewModel.themeColorPreset.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionHeader(
            title = "Appearance",
            description = "Personalise how Expressive Island looks and choose the language used throughout the app.",
        )
        ThemeCard(
            selected = theme,
            selectedPreset = colorPreset,
            onSelect = viewModel::setTheme,
            onPresetSelect = viewModel::setThemeColorPreset,
            shape = RoundedCornerShape(24.dp),
        )
        LanguageCard(shape = RoundedCornerShape(24.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageCard(shape: RoundedCornerShape) {
    var sheetVisible by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val appLocales = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    val storedTag = appLocales.substringBefore(',').ifBlank { "" }
    val currentTag = when (storedTag) {
        "en" -> "en-US"
        "hi" -> "hi-IN"
        else -> storedTag
    }

    // Older builds exposed Bengali and Tamil before the country/region picker was introduced.
    // Return those selections to the device locale instead of leaving a stale unsupported choice.
    LaunchedEffect(currentTag) {
        if (currentTag == "mr" || currentTag.startsWith("bn") || currentTag.startsWith("ta")) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
        }
    }

    val languages = listOf(
        LanguageOption("", stringResource(R.string.language_system_default), "system default device"),
        LanguageOption("en-US", "English (United States)", "english united states usa us en"),
        LanguageOption("en-GB", "English (United Kingdom)", "english united kingdom britain uk gb"),
        LanguageOption("hi-IN", "हिन्दी (भारत)", "hindi india bharat हिन्दी भारत"),
        LanguageOption("ja-JP", "日本語 (日本)", "japanese japan 日本語 日本"),
        LanguageOption("de-DE", "Deutsch (Deutschland)", "german germany deutsch deutschland"),
        LanguageOption("fr-FR", "Français (France)", "french france français"),
        LanguageOption("es-ES", "Español (España)", "spanish spain español españa"),
        LanguageOption("pt-BR", "Português (Brasil)", "portuguese brazil português brasil"),
        LanguageOption("ar-SA", "العربية (السعودية)", "arabic saudi arabia العربية السعودية"),
        LanguageOption("id-ID", "Bahasa Indonesia (Indonesia)", "indonesian indonesia bahasa"),
        LanguageOption("ko-KR", "한국어 (대한민국)", "korean south korea 한국어 대한민국"),
        LanguageOption("ru-RU", "Русский (Россия)", "russian russia русский россия"),
        LanguageOption("it-IT", "Italiano (Italia)", "italian italy italiano italia"),
        LanguageOption("tr-TR", "Türkçe (Türkiye)", "turkish turkey türkçe türkiye"),
    )
    val selectedLabel = languages.firstOrNull { it.tag == currentTag }?.label
        ?: if (currentTag.isBlank()) stringResource(R.string.language_system_default)
        else languages.firstOrNull { it.tag.substringBefore('-') == currentTag.substringBefore('-') }?.label
            ?: stringResource(R.string.language_system_default)

    val filteredLanguages = languages.filter {
        searchQuery.isBlank() ||
            it.label.contains(searchQuery, ignoreCase = true) ||
            it.searchTerms.contains(searchQuery, ignoreCase = true) ||
            it.tag.contains(searchQuery, ignoreCase = true)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = {
            searchQuery = ""
            sheetVisible = true
        },
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(46.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(23.dp),
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.language_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.language_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (sheetVisible) {
        ModalBottomSheet(
            onDismissRequest = { sheetVisible = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            ) {
                Text(
                    text = stringResource(R.string.language_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.language_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.language_search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.language_clear_search),
                                modifier = Modifier.clickable { searchQuery = "" },
                            )
                        }
                    } else null,
                    shape = RoundedCornerShape(18.dp),
                )
                Spacer(Modifier.height(12.dp))
                if (filteredLanguages.isEmpty()) {
                    Text(
                        text = stringResource(R.string.language_no_results),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    ) {
                        items(filteredLanguages, key = { it.tag }) { language ->
                            val selected = language.tag == currentTag
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        sheetVisible = false
                                        if (language.tag != currentTag) {
                                            AppCompatDelegate.setApplicationLocales(
                                                LocaleListCompat.forLanguageTags(language.tag),
                                            )
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 15.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = language.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                    if (selected) {
                                        Text(
                                            text = stringResource(R.string.language_selected),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = stringResource(R.string.language_selected),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

private data class LanguageOption(
    val tag: String,
    val label: String,
    val searchTerms: String,
)

@Composable
private fun ProfileDestinationCard(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    shape: RoundedCornerShape,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(46.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(23.dp),
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(3.dp))
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun AccessSubpage(
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val status = rememberPermissionStatus()
    var showPermissionDetails by rememberSaveable { mutableStateOf(false) }
    val wifiPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { }
    val requestWifiPermissions = {
        val permissions = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) add(Manifest.permission.ACCESS_FINE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        if (permissions.isNotEmpty()) wifiPermissionLauncher.launch(permissions.toTypedArray())
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AccessSection(
            status = status,
            context = context,
            onOpenPermissionDetails = { showPermissionDetails = true },
            onRequestWifiPermissions = requestWifiPermissions,
        )
        Spacer(Modifier.height(8.dp))
    }

    if (showPermissionDetails) {
        ModalBottomSheet(
            onDismissRequest = { showPermissionDetails = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            PermissionDetailsScreen(
                contentPadding = PaddingValues(bottom = 28.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 760.dp),
            )
        }
    }
}

@Composable
private fun TestingTriggersSubpage(contentPadding: PaddingValues) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TestingSection(context = context)
        Spacer(Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutSubpage(
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var showChangelog by rememberSaveable { mutableStateOf(false) }
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "—"
    }
    val openUrl = remember(context) {
        { url: String ->
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }
    val githubProjectUrl = stringResource(R.string.profile_github_project_url)
    val githubProfileUrl = stringResource(R.string.profile_github_url)
    val coffeeUrl = stringResource(R.string.profile_coffee_url)
    val linkedInUrl = stringResource(R.string.profile_linkedin_url)
    val releasesUrl = "https://github.com/hustlewithvikram/expressive-island/releases"
    val issuesUrl = "https://github.com/hustlewithvikram/expressive-island/issues"

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionHeader(
            title = stringResource(R.string.profile_about_title),
            description = stringResource(R.string.profile_about_description_extra),
        )

        // Version and release notes are the most useful app-level information, so keep them first.
        VersionCard(
            versionName = versionName,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showChangelog = true
            },
        )

        SectionHeader(title = "Project", description = "Explore the source, releases, and ways to help improve the app")
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            GitHubCard(onClick = { openUrl(githubProjectUrl) }, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
            AboutLinkCard(
            icon = Icons.Rounded.SystemUpdate,
            title = "All releases",
            subtitle = "Browse versions and download release builds",
            onClick = { openUrl(releasesUrl) },
            shape = RoundedCornerShape(4.dp),
        )
        AboutLinkCard(
            icon = Icons.Rounded.Info,
            title = "Report a bug or request a feature",
            subtitle = "Share feedback on the project's issue tracker",
            onClick = { openUrl(issuesUrl) },
            shape = RoundedCornerShape(4.dp),
        )
        AboutLinkCard(
            icon = Icons.Rounded.Coffee,
            title = "Support the project",
            subtitle = "Help support ongoing development",
            onClick = { openUrl(coffeeUrl) },
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp, topStart = 4.dp, topEnd = 4.dp),
        )
        }

        SectionHeader(title = "Developer", description = "The person behind Expressive Island")
        DevCard(
            onOpenGitHub = { openUrl(githubProfileUrl) },
            onOpenLinkedIn = { openUrl(linkedInUrl) },
        )
        Spacer(Modifier.height(8.dp))
    }

    if (showChangelog) {
        ModalBottomSheet(
            onDismissRequest = { showChangelog = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = {
                androidx.compose.material3.BottomSheetDefaults.DragHandle()
            },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 720.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "What's new",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Release history and improvements",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    androidx.compose.material3.IconButton(onClick = { showChangelog = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close changelog")
                    }
                }
                ChangelogScreen(PaddingValues(bottom = 28.dp))
            }
        }
    }
}

// =============================================================================
// SECTION HEADER
// =============================================================================

@Composable
private fun SectionHeader(
    title: String,
    description: String? = null,
) {
    Column(
        modifier = Modifier.padding(
            start = 8.dp,
            top = 10.dp,
            bottom = 4.dp,
        ),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )

        if (description != null) {
            Spacer(
                modifier = Modifier.height(2.dp),
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// =============================================================================
// GROUPED CARD SYSTEM
// =============================================================================

private enum class GroupPosition {
    Single,
    First,
    Middle,
    Last,
}

private fun groupedShape(
    position: GroupPosition,
    radius: Dp = 20.dp,
): RoundedCornerShape {
    val smallRadius = 5.dp

    return when (position) {
        GroupPosition.Single -> {
            RoundedCornerShape(radius)
        }

        GroupPosition.First -> {
            RoundedCornerShape(
                topStart = radius,
                topEnd = radius,
                bottomStart = smallRadius,
                bottomEnd = smallRadius,
            )
        }

        GroupPosition.Middle -> {
            RoundedCornerShape(
                topStart = smallRadius,
                topEnd = smallRadius,
                bottomStart = smallRadius,
                bottomEnd = smallRadius,
            )
        }

        GroupPosition.Last -> {
            RoundedCornerShape(
                topStart = smallRadius,
                topEnd = smallRadius,
                bottomStart = radius,
                bottomEnd = radius,
            )
        }
    }
}

@Composable
private fun GroupedCard(
    position: GroupPosition,
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = groupedShape(position),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        content = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 16.dp,
                        vertical = 14.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        },
    )
}

// =============================================================================
// PERMISSION STATE
// =============================================================================

private data class ProfilePermissionStatus(
    val notifications: Boolean,
    val accessibility: Boolean,
    val batteryIgnored: Boolean,
    val wifiSsidAccess: Boolean,
) {
    /*
     * Battery optimization is useful for reliability but isn't treated as
     * an essential permission.
     */
    val allEssentialGranted: Boolean
        get() = notifications && accessibility
}

@Composable
private fun rememberPermissionStatus(refreshKey: Int = 0): ProfilePermissionStatus {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    fun read(): ProfilePermissionStatus {
        return ProfilePermissionStatus(
            notifications =
                Permissions.isNotificationAccessGranted(
                    context,
                ),

            accessibility =
                Permissions.isAccessibilityGranted(
                    context,
                ),

            batteryIgnored =
                Permissions.isBatteryOptimizationIgnored(
                    context,
                ),
            wifiSsidAccess = Permissions.isWifiSsidAccessGranted(context),
        )
    }

    var status by remember {
        mutableStateOf(
            read(),
        )
    }

    LaunchedEffect(refreshKey) {
        status = read()
    }

    DisposableEffect(
        lifecycleOwner,
    ) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    status = read()
                    context.sendBroadcast(
                        Intent("com.vikram.expressiveisland.action.REFRESH_WIFI_DETAILS"),
                    )
                }
            }

        lifecycleOwner.lifecycle.addObserver(
            observer,
        )

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(
                observer,
            )
        }
    }

    return status
}

// =============================================================================
// ACCESS
// =============================================================================

@Composable
private fun AccessSection(
    status: ProfilePermissionStatus,
    context: Context,
    onOpenPermissionDetails: () -> Unit,
    onRequestWifiPermissions: () -> Unit,
) {
    SectionHeader(
        title = stringResource(R.string.profile_access_title),
        description = stringResource(R.string.profile_access_description_extra),
    )

    if (status.allEssentialGranted) {
        AllSetCard()

        Spacer(
            modifier = Modifier.height(8.dp),
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {

        PermissionGroupCard(
            position = GroupPosition.First,
            icon = Icons.Rounded.Notifications,
            title = stringResource(
                R.string.perm_notifications_title,
            ),
            description = stringResource(
                R.string.perm_notifications_desc,
            ),
            granted = status.notifications,
            onClick = {
                Permissions.openNotificationAccessSettings(
                    context,
                )
            },
        )

        PermissionGroupCard(
            position = GroupPosition.Middle,
            icon = Icons.Rounded.Shield,
            title = stringResource(
                R.string.perm_accessibility_title,
            ),
            description = stringResource(
                R.string.perm_accessibility_desc,
            ),
            granted = status.accessibility,
            onClick = {
                Permissions.openAccessibilitySettings(
                    context,
                )
            },
        )

        PermissionGroupCard(
            position = GroupPosition.Middle,
            icon = Icons.Rounded.BatterySaver,
            title = stringResource(
                R.string.perm_battery_title,
            ),
            description = stringResource(
                R.string.perm_battery_desc,
            ),
            granted = status.batteryIgnored,
            onClick = {
                Permissions.requestIgnoreBatteryOptimization(
                    context,
                )
            },
        )

        PermissionGroupCard(
            position = GroupPosition.Last,
            icon = Icons.Rounded.Wifi,
            title = "Wi-Fi network name",
            description = "Allow Wi-Fi access to read the connected network name and details. Enable Location services if Android requires it.",
            granted = status.wifiSsidAccess,
            onClick = onRequestWifiPermissions,
        )
    }

    Spacer(
        modifier = Modifier.height(8.dp),
    )

    PermissionDetailsCard(
        onClick = onOpenPermissionDetails,
    )
}

@Composable
private fun PermissionGroupCard(
    position: GroupPosition,
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = groupedShape(position),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 16.dp,
                    vertical = 14.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(
                modifier = Modifier.width(14.dp),
            )

            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                )

                if (description.isNotBlank()) {
                    Spacer(
                        modifier = Modifier.height(2.dp),
                    )

                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(
                modifier = Modifier.width(12.dp),
            )

            // Explicit action/status affordance restored.
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onClick),
                shape = CircleShape,
                color = if (granted) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
            ) {
                Text(
                    text = if (granted) {
                        "Enabled"
                    } else {
                        "Tap to enable"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (granted) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.padding(
                        horizontal = 11.dp,
                        vertical = 6.dp,
                    ),
                )
            }
        }
    }
}

// =============================================================================
// ALL SET
// =============================================================================

@Composable
private fun AllSetCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint =
                    MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(28.dp),
            )

            Spacer(
                modifier = Modifier.width(14.dp),
            )

            Column {
                Text(
                    text = stringResource(
                        R.string.all_set_title,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color =
                        MaterialTheme.colorScheme.onPrimaryContainer,
                )

                Text(
                    text = stringResource(
                        R.string.all_set_desc,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color =
                        MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

// =============================================================================
// TESTING
// =============================================================================

@Composable
private fun TestingSection(
    context: Context,
) {
    var pendingPost by remember {
        mutableStateOf<(() -> Unit)?>(null)
    }

    val postPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted ->

            val action = pendingPost

            /*
             * Clear the pending action before executing it.
             * This prevents an accidental second execution if Compose
             * recomposes while the action is running.
             */
            pendingPost = null

            if (granted) {
                action?.invoke()
            }
        }

    fun postWithPermission(
        send: () -> Unit,
    ) {
        if (TestNotifier.canPost(context)) {
            send()
        } else if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            pendingPost = send

            postPermissionLauncher.launch(
                Manifest.permission.POST_NOTIFICATIONS,
            )
        }
    }

    SectionHeader(
        title = stringResource(R.string.profile_testing_title),
        description = stringResource(R.string.profile_testing_description_extra),
    )

    Spacer(
        modifier = Modifier.height(2.dp),
    )

    // -------------------------------------------------------------------------
    // NOTIFICATIONS
    // -------------------------------------------------------------------------

    TestGroupHeader(
        title = stringResource(R.string.profile_testing_notifications),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {

        TestCard(
            position = GroupPosition.First,
            icon = Icons.Rounded.NotificationsActive,
            title = stringResource(
                R.string.action_send_test,
            ),
            description = stringResource(R.string.profile_testing_standard_notification),
            onClick = {
                postWithPermission {
                    TestNotifier.send(context)
                }
            },
        )

        TestCard(
            position = GroupPosition.Middle,
            icon = Icons.Rounded.NotificationsNone,
            title = stringResource(
                R.string.action_send_test_plain,
            ),
            description = stringResource(R.string.profile_testing_simple_notification),
            onClick = {
                postWithPermission {
                    TestNotifier.sendPlain(context)
                }
            },
        )

        TestCard(
            position = GroupPosition.Last,
            icon = Icons.Rounded.Downloading,
            title = stringResource(
                R.string.action_send_test_progress,
            ),
            description = stringResource(R.string.profile_testing_progress_notification),
            onClick = {
                postWithPermission {
                    TestNotifier.sendProgress(context)
                }
            },
        )
    }

    Spacer(
        modifier = Modifier.height(12.dp),
    )

    // -------------------------------------------------------------------------
    // CALLS
    // -------------------------------------------------------------------------

    TestGroupHeader(
        title = stringResource(R.string.profile_testing_calls),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {

        TestCard(
            position = GroupPosition.First,
            icon = Icons.Rounded.Call,
            title = stringResource(
                R.string.action_send_test_call,
            ),
            description = stringResource(R.string.profile_testing_connected_call),
            onClick = {
                TestCaller.toggle(
                    context,
                    TestCaller.Kind.CONNECTED,
                )
            },
        )

        TestCard(
            position = GroupPosition.Last,
            icon = Icons.AutoMirrored.Rounded.PhoneCallback,
            title = stringResource(
                R.string.action_send_test_incoming_call,
            ),
            description = stringResource(R.string.profile_testing_incoming_call),
            onClick = {
                TestCaller.toggle(
                    context,
                    TestCaller.Kind.INCOMING,
                )
            },
        )
    }

    Spacer(
        modifier = Modifier.height(12.dp),
    )

    // -------------------------------------------------------------------------
    // ISLAND / EDGE CASES
    // -------------------------------------------------------------------------

    TestGroupHeader(
        title = stringResource(R.string.profile_testing_island),
    )

    TestCard(
        position = GroupPosition.Single,
        icon = Icons.Rounded.Layers,
        title = stringResource(
            R.string.action_send_test_double,
        ),
        description = stringResource(R.string.profile_testing_duplicate_notifications),
        onClick = {
            postWithPermission {
                TestNotifier.sendPair(context)
            }
        },
    )
}

@Composable
private fun TestGroupHeader(
    title: String,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            start = 8.dp,
            bottom = 6.dp,
        ),
    )
}

@Composable
private fun TestCard(
    position: GroupPosition,
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = groupedShape(position),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 16.dp,
                    vertical = 13.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(
                modifier = Modifier.width(14.dp),
            )

            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                )

                Spacer(
                    modifier = Modifier.height(2.dp),
                )

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Icon(
                imageVector =
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

// =============================================================================
// APP HEADER
// =============================================================================

@Composable
private fun AppHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(
                    MaterialTheme.colorScheme.surfaceContainerHighest,
                ),
        ) {
            Image(
                painter = painterResource(
                    R.drawable.ic_app_logo,
                ),
                contentDescription = stringResource(
                    R.string.app_icon_description,
                ),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Text(
            text = stringResource(
                R.string.app_name,
            ),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(
                top = 16.dp,
            ),
        )

        Text(
            text = stringResource(
                R.string.app_tagline,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(
                top = 4.dp,
            ),
        )
    }
}

// =============================================================================
// THEME
// =============================================================================

@Composable
private fun ThemeCard(
    selected: AppTheme,
    selectedPreset: ThemeColorPreset,
    onSelect: (AppTheme) -> Unit,
    onPresetSelect: (ThemeColorPreset) -> Unit,
    shape: RoundedCornerShape,
) {
    val darkPreview = when (selected) {
        AppTheme.SYSTEM -> isSystemInDarkTheme()
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.profile_theme),
                style = MaterialTheme.typography.labelLarge,
            )
            ExpressiveSegmentedRow(
                options = AppTheme.entries.map { stringResource(it.labelRes) },
                selectedIndex = selected.ordinal,
                onSelect = { onSelect(AppTheme.entries[it]) },
                modifier = Modifier.fillMaxWidth(),
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Color palette",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Choose coordinated primary and secondary colors",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ThemeColorPreset.entries.forEach { preset ->
                    val isSelected = selectedPreset == preset
                    val primary = when {
                        preset == ThemeColorPreset.SYSTEM -> MaterialTheme.colorScheme.primary
                        darkPreview -> Color(preset.darkPrimary!!)
                        else -> Color(preset.lightPrimary!!)
                    }
                    val secondary = when {
                        preset == ThemeColorPreset.SYSTEM -> MaterialTheme.colorScheme.secondary
                        darkPreview -> Color(preset.darkSecondary!!)
                        else -> Color(preset.lightSecondary!!)
                    }
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(18.dp),
                            )
                            .clickable { onPresetSelect(preset) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Surface(
                                modifier = Modifier.size(22.dp),
                                shape = CircleShape,
                                color = primary,
                            ) {}
                            Surface(
                                modifier = Modifier.size(22.dp),
                                shape = CircleShape,
                                color = secondary,
                            ) {}
                        }
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

// =============================================================================
// VERSION
// =============================================================================

@Composable
private fun VersionCard(
    versionName: String,
    onClick: () -> Unit,
) {
    val number =
        versionName.substringBefore('-')

    val preRelease =
        versionName.contains('-')

    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {

            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(
                        R.string.profile_version,
                    ),
                    style =
                        MaterialTheme.typography.labelLarge,
                    color =
                        MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    verticalAlignment =
                        Alignment.CenterVertically,
                ) {
                    Text(
                        text = number,
                        style =
                            MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color =
                            MaterialTheme.colorScheme.primary,
                    )

                    if (preRelease) {
                        Spacer(
                            modifier = Modifier.width(12.dp),
                        )

                        Surface(
                            shape =
                                RoundedCornerShape(12.dp),
                            color =
                                MaterialTheme.colorScheme.primary,
                            contentColor =
                                MaterialTheme.colorScheme.onPrimary,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.version_beta,
                                ),
                                style =
                                    MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(
                                    horizontal = 10.dp,
                                    vertical = 4.dp,
                                ),
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(
                        R.string.profile_version_subtitle,
                    ),
                    style =
                        MaterialTheme.typography.bodySmall,
                    color =
                        MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Icon(
                imageVector =
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint =
                    MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// =============================================================================
// PERMISSION DETAILS
// =============================================================================

@Composable
private fun PermissionDetailsCard(
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                onClick = onClick,
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {

            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint =
                    MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp),
            )

            Spacer(
                modifier = Modifier.width(20.dp),
            )

            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(
                        R.string.profile_permissions_title,
                    ),
                    style =
                        MaterialTheme.typography.titleMedium,
                )

                Text(
                    text = stringResource(
                        R.string.profile_permissions_subtitle,
                    ),
                    style =
                        MaterialTheme.typography.bodySmall,
                    color =
                        MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Icon(
                imageVector =
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint =
                    MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// =============================================================================
// EXPORT / IMPORT
// =============================================================================

@Composable
private fun ExportSettingsCard(
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {

            Text(
                text = stringResource(
                    R.string.profile_export_title,
                ),
                style =
                    MaterialTheme.typography.titleMedium,
            )

            Text(
                text = stringResource(
                    R.string.profile_export_description,
                ),
                style =
                    MaterialTheme.typography.bodySmall,
                color =
                    MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.padding(
                    top = 8.dp,
                ),
                horizontalArrangement =
                    Arrangement.spacedBy(8.dp),
            ) {

                Button(
                    modifier = Modifier.weight(1f),
                    onClick = onExportSettings,
                ) {
                    Icon(
                        imageVector =
                            Icons.Rounded.Upload,
                        contentDescription = null,
                    )

                    Spacer(
                        modifier = Modifier.width(8.dp),
                    )

                    Text(
                        text = stringResource(
                            R.string.profile_export_export,
                        ),
                    )
                }

                Button(
                    modifier = Modifier.weight(1f),
                    onClick = onImportSettings,
                ) {
                    Icon(
                        imageVector =
                            Icons.Rounded.Download,
                        contentDescription = null,
                    )

                    Spacer(
                        modifier = Modifier.width(8.dp),
                    )

                    Text(
                        text = stringResource(
                            R.string.profile_export_import,
                        ),
                    )
                }
            }
        }
    }
}

// =============================================================================
// GITHUB
// =============================================================================

@Composable
private fun GitHubCard(
    onClick: () -> Unit,
    shape: RoundedCornerShape,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_github),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(
                modifier = Modifier.width(20.dp),
            )

            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(
                        R.string.profile_github_title,
                    ),
                    style =
                        MaterialTheme.typography.titleMedium,
                )

                Text(
                    text = stringResource(
                        R.string.profile_github_subtitle,
                    ),
                    style =
                        MaterialTheme.typography.bodySmall,
                    color =
                        MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Icon(
                imageVector =
                    Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint =
                    MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AboutLinkCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    shape: RoundedCornerShape,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// =============================================================================
// DEVELOPER
// =============================================================================

@Composable
private fun DevCard(
    onOpenGitHub: () -> Unit,
    onOpenLinkedIn: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {

            // -------------------------------------------------------------
            // Developer profile
            // -------------------------------------------------------------

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DevAvatar()

                Spacer(
                    modifier = Modifier.width(16.dp),
                )

                Column(
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(
                            R.string.dev_card_author,
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Spacer(
                        modifier = Modifier.height(3.dp),
                    )

                    Text(
                        text = "Developer of Expressive Island",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // -------------------------------------------------------------
            // Social / support actions
            // -------------------------------------------------------------

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {

                DeveloperAction(
                    modifier = Modifier.weight(1f),
                    icon = {
                        Icon(
                            painter = painterResource(
                                R.drawable.ic_github,
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                        )
                    },
                    label = stringResource(
                        R.string.dev_card_github,
                    ),
                    onClick = onOpenGitHub,
                )

                DeveloperAction(
                    modifier = Modifier.weight(1f),
                    icon = {
                        Icon(
                            painter = painterResource(
                                R.drawable.ic_linkedin,
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                        )
                    },
                    label = stringResource(
                        R.string.dev_card_linkedin,
                    ),
                    onClick = onOpenLinkedIn,
                )

            }
        }
    }
}

@Composable
private fun DeveloperAction(
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            icon()

            Spacer(
                modifier = Modifier.width(7.dp),
            )

            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

// =============================================================================
// DEVELOPER AVATAR
// =============================================================================

@Composable
private fun DevAvatar() {
    // Scalloped cookie silhouette inspired by Android's expressive shape family.
    val cookieShape = remember {
        GenericShape { size, _ ->
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = minOf(size.width, size.height) * 0.49f
            val points = 12
            val vertices = (0 until points).map { i ->
                val angle = -PI / 2.0 + (2.0 * PI * i / points)
                val r = radius * if (i % 2 == 0) 1f else 0.91f
                androidx.compose.ui.geometry.Offset(
                    cx + (cos(angle) * r).toFloat(),
                    cy + (sin(angle) * r).toFloat(),
                )
            }
            val firstMid = androidx.compose.ui.geometry.Offset(
                (vertices.last().x + vertices.first().x) / 2f,
                (vertices.last().y + vertices.first().y) / 2f,
            )
            moveTo(firstMid.x, firstMid.y)
            vertices.forEachIndexed { index, point ->
                val next = vertices[(index + 1) % points]
                quadraticTo(
                    point.x,
                    point.y,
                    (point.x + next.x) / 2f,
                    (point.y + next.y) / 2f,
                )
            }
            close()
        }
    }
    Image(
        painter = painterResource(R.drawable.dev_avatar),
        contentDescription = stringResource(R.string.dev_card_avatar),
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(112.dp).clip(cookieShape),
    )
}

/**
 * Blocks the app with the same grouped access controls shown on Profile > Access
 * until the two permissions required for the island are enabled.
 *
 * Battery optimisation and Wi-Fi SSID access are shown as helpful optional access;
 * neither prevents the user from entering the app.
 */
@Composable
fun RequiredPermissionsDialog() {
    val context = LocalContext.current
    var permissionRefreshKey by remember { mutableIntStateOf(0) }
    val status = rememberPermissionStatus(permissionRefreshKey)
    val shizukuStatus by ShizukuState.status.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) ShizukuState.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val scope = rememberCoroutineScope()
    var grantingWithShizuku by remember { mutableStateOf(false) }
    var shizukuMessage by remember { mutableStateOf<String?>(null) }
    val wifiPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { }

    if (status.allEssentialGranted) return

    val requestWifiPermissions = {
        val permissions = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.NEARBY_WIFI_DEVICES)
            }
        }
        if (permissions.isNotEmpty()) {
            wifiPermissionLauncher.launch(permissions.toTypedArray())
        }
    }

    AlertDialog(
        onDismissRequest = { },
        title = {
            Text(
                text = "Set up Expressive Island",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Allow the required system access below so the island can display notifications and appear over your screen. This guide stays open until both required permissions are enabled.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(2.dp))

                ShizukuGrantCard(
                    status = shizukuStatus,
                    granting = grantingWithShizuku,
                    message = shizukuMessage,
                    onAction = {
                        when (shizukuStatus) {
                            ShizukuStatus.READY -> {
                                if (!grantingWithShizuku) {
                                    scope.launch {
                                        grantingWithShizuku = true
                                        shizukuMessage = null
                                        val granted = Permissions.grantRequiredWithShizuku(context)
                                        permissionRefreshKey++
                                        grantingWithShizuku = false
                                        shizukuMessage = if (granted) {
                                            "Permission status refreshed. Any remaining access can be enabled manually below."
                                        } else {
                                            "Could not grant every required permission. Check Shizuku authorization and try again."
                                        }
                                    }
                                }
                            }
                            ShizukuStatus.PERMISSION_REQUIRED -> ShizukuState.requestPermission()
                            ShizukuStatus.NOT_INSTALLED,
                            ShizukuStatus.NOT_RUNNING -> Permissions.openShizuku(context)
                        }
                    },
                )

                PermissionGroupCard(
                    position = GroupPosition.First,
                    icon = Icons.Rounded.Notifications,
                    title = stringResource(R.string.perm_notifications_title),
                    description = "",
                    granted = status.notifications,
                    onClick = { Permissions.openNotificationAccessSettings(context) },
                )

                PermissionGroupCard(
                    position = GroupPosition.Last,
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.perm_accessibility_title),
                    description = "",
                    granted = status.accessibility,
                    onClick = { Permissions.openAccessibilitySettings(context) },
                )

                Text(
                    text = "Optional access",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                )

                PermissionGroupCard(
                    position = GroupPosition.First,
                    icon = Icons.Rounded.BatterySaver,
                    title = stringResource(R.string.perm_battery_title),
                    description = "",
                    granted = status.batteryIgnored,
                    onClick = { Permissions.requestIgnoreBatteryOptimization(context) },
                )

                PermissionGroupCard(
                    position = GroupPosition.Last,
                    icon = Icons.Rounded.Wifi,
                    title = "Wi-Fi network name",
                    description = "",
                    granted = status.wifiSsidAccess,
                    onClick = requestWifiPermissions,
                )
            }
        },
        confirmButton = { },
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
}

 
@Composable
private fun ShizukuGrantCard(
    status: ShizukuStatus,
    granting: Boolean,
    message: String?,
    onAction: () -> Unit,
) {
    val title = when (status) {
        ShizukuStatus.NOT_INSTALLED -> "Use Shizuku"
        ShizukuStatus.NOT_RUNNING -> "Start Shizuku"
        ShizukuStatus.PERMISSION_REQUIRED -> "Allow Shizuku access"
        ShizukuStatus.READY -> "Grant permissions with Shizuku"
    }
    val description = when (status) {
        ShizukuStatus.NOT_INSTALLED ->
            "Optional: use Shizuku to enable the required access with one action."
        ShizukuStatus.NOT_RUNNING ->
            "Start Shizuku using wireless debugging or root, then return here."
        ShizukuStatus.PERMISSION_REQUIRED ->
            "Allow Expressive Island in Shizuku before using automatic permission setup."
        ShizukuStatus.READY ->
            "Shizuku is connected. It can enable notification and accessibility access for this app."
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Terminal,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
            if (message != null) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            Button(
                onClick = onAction,
                enabled = !granting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (granting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    when {
                        granting -> "Granting…"
                        status == ShizukuStatus.READY -> "Grant required permissions"
                        status == ShizukuStatus.PERMISSION_REQUIRED -> "Authorize in Shizuku"
                        status == ShizukuStatus.NOT_RUNNING -> "Open Shizuku"
                        else -> "Get Shizuku"
                    },
                )
            }
        }
    }
}

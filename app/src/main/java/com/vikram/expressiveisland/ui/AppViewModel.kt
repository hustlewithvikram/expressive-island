package com.vikram.expressiveisland.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vikram.expressiveisland.core.DynamicTile
import com.vikram.expressiveisland.core.SystemEventType
import com.vikram.expressiveisland.data.ActionButtonAlignment
import com.vikram.expressiveisland.data.ActionButtonStyle
import com.vikram.expressiveisland.data.ActionButtonAnimation
import com.vikram.expressiveisland.data.AnimationBounce
import com.vikram.expressiveisland.data.AnimationSpeed
import com.vikram.expressiveisland.data.AnimationStyle
import com.vikram.expressiveisland.data.AppPreferences
import com.vikram.expressiveisland.data.AppearancePreferences
import com.vikram.expressiveisland.data.AppearanceSettings
import com.vikram.expressiveisland.data.ReplyInputStyle
import com.vikram.expressiveisland.data.SentAlignment
import com.vikram.expressiveisland.data.AssistantIntegrationPreferences
import com.vikram.expressiveisland.data.SatelliteRingPreferences
import com.vikram.expressiveisland.data.AssistantTilePreferences
import com.vikram.expressiveisland.data.AssistantActivationMode
import com.vikram.expressiveisland.data.AssistantTileSettings
import com.vikram.expressiveisland.data.BehaviourPreferences
import com.vikram.expressiveisland.data.BehaviourSettings
import com.vikram.expressiveisland.data.PillWidgetType
import com.vikram.expressiveisland.data.NetworkSpeedFormat
import com.vikram.expressiveisland.data.PillBatteryStyle
import com.vikram.expressiveisland.data.PillClockFormat
import com.vikram.expressiveisland.data.NotificationIconMode
import com.vikram.expressiveisland.data.NotificationIconShape
import com.vikram.expressiveisland.data.CenterShortcut
import com.vikram.expressiveisland.data.CameraHoleTapAction
import com.vikram.expressiveisland.data.HorizontalCutoutMode
import com.vikram.expressiveisland.data.CutoutColor
import com.vikram.expressiveisland.data.CutoutFill
import com.vikram.expressiveisland.data.DynamicRole
import com.vikram.expressiveisland.data.DynamicTilePreferences
import com.vikram.expressiveisland.data.DownloadTilePreferences
import com.vikram.expressiveisland.data.DownloadTileSettings
import com.vikram.expressiveisland.data.DownloadPillProgressStyle
import com.vikram.expressiveisland.data.DownloadProgressStyle
import com.vikram.expressiveisland.data.EmptyClickAction
import com.vikram.expressiveisland.data.EmptyPillInfoPreferences
import com.vikram.expressiveisland.data.EmptyPillInfoSettings
import com.vikram.expressiveisland.swe.SweWidget
import com.vikram.expressiveisland.swe.SweWidgets
import com.vikram.expressiveisland.data.EventPreferences
import com.vikram.expressiveisland.data.IconPreferences
import com.vikram.expressiveisland.data.IconSource
import com.vikram.expressiveisland.data.JsonSerializable
import com.vikram.expressiveisland.data.JsonSettings
import com.vikram.expressiveisland.data.IslandDimensions
import com.vikram.expressiveisland.data.IslandLayout
import com.vikram.expressiveisland.data.LayoutPreferences
import com.vikram.expressiveisland.data.MusicButtonStyle
import com.vikram.expressiveisland.data.MusicTilePreferences
import com.vikram.expressiveisland.data.MusicTileSettings
import com.vikram.expressiveisland.data.MusicProgressStyle
import com.vikram.expressiveisland.data.MusicVisualizerStyle
import com.vikram.expressiveisland.data.SeekButtonMode
import com.vikram.expressiveisland.data.PageTransitionStyle
import com.vikram.expressiveisland.data.PermissionDotColors
import com.vikram.expressiveisland.data.PermissionDotKinds
import com.vikram.expressiveisland.data.PermissionDotPosition
import com.vikram.expressiveisland.data.PermissionDotPreferences
import com.vikram.expressiveisland.data.PhoneTilePreferences
import com.vikram.expressiveisland.data.CallState
import com.vikram.expressiveisland.data.MiniCallTapAction
import com.vikram.expressiveisland.data.PhoneTileSettings
import com.vikram.expressiveisland.data.RecentColorPreferences
import com.vikram.expressiveisland.data.StatusBarPreferences
import com.vikram.expressiveisland.data.TimerTilePreferences
import com.vikram.expressiveisland.data.TimerTileSettings
import com.vikram.expressiveisland.data.TorchTilePreferences
import com.vikram.expressiveisland.data.TorchTileSettings
import com.vikram.expressiveisland.data.SwipeDismissDirection
import com.vikram.expressiveisland.data.SwipeDismissTarget
import com.vikram.expressiveisland.data.ThemePreferences
import com.vikram.expressiveisland.overlay.satellite.SatellitePosition
import com.vikram.expressiveisland.ui.theme.AppTheme
import com.vikram.expressiveisland.ui.theme.ThemeColorPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.File

/**
 * Holds UI-facing state for the icon customisation screen and mediates writes to
 * [IconPreferences]. Using an [AndroidViewModel] keeps the DataStore off the composition
 * and survives configuration changes.
 */
class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = IconPreferences(application)
    private val layoutPreferences = LayoutPreferences(application)
    private val themePreferences = ThemePreferences(application)
    private val behaviourPreferences = BehaviourPreferences(application)
    private val appearancePreferences = AppearancePreferences(application)
    private val eventPreferences = EventPreferences(application)
    private val dynamicTilePreferences = DynamicTilePreferences(application)
    private val musicTilePreferences = MusicTilePreferences(application)
    private val phoneTilePreferences = PhoneTilePreferences(application)
    private val timerTilePreferences = TimerTilePreferences(application)
    private val downloadTilePreferences = DownloadTilePreferences(application)
    private val torchTilePreferences = TorchTilePreferences(application)
    private val assistantTilePreferences = AssistantTilePreferences(application)
    private val appPreferences = AppPreferences(application)
    private val recentColorPreferences = RecentColorPreferences(application)
    private val statusBarPreferences = StatusBarPreferences(application)
    private val permissionDotPreferences = PermissionDotPreferences(application)
    private val satelliteRingPreferences = SatelliteRingPreferences(application)
    private val assistantIntegrationPreferences = AssistantIntegrationPreferences(application)
    private val emptyPillInfoPreferences = EmptyPillInfoPreferences(application)

    init {
        viewModelScope.launch {
            emptyPillInfoPreferences.migrateLegacySettings(behaviourPreferences.settings.first())
        }
    }


    val emptyPillInfo: StateFlow<EmptyPillInfoSettings> = emptyPillInfoPreferences.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EmptyPillInfoSettings(),
    )

    fun updateSweWidgets(left: Boolean, widgets: List<SweWidget>) = viewModelScope.launch {
        emptyPillInfoPreferences.update { current ->
            if (left) current.copy(left = widgets) else current.copy(right = widgets)
        }
    }

    fun addSweWidget(left: Boolean, type: com.vikram.expressiveisland.swe.SweWidgetType) = viewModelScope.launch {
        emptyPillInfoPreferences.update { current ->
            val updated = (if (left) current.left else current.right) + SweWidgets.create(type)
            if (left) current.copy(left = updated) else current.copy(right = updated)
        }
    }

    val customIcons: StateFlow<Map<SystemEventType, IconSource>> =
        preferences.customIcons.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap(),
        )

    val eventEnabled: StateFlow<Map<SystemEventType, Boolean>> =
        eventPreferences.enabled.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap(),
        )

    val eventDynamicColor: StateFlow<Boolean> =
        eventPreferences.dynamicColor.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    val eventDynamicColorRole: StateFlow<DynamicRole> =
        eventPreferences.dynamicColorRole.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DynamicRole.PRIMARY,
        )

    val eventDynamicColorOpacity: StateFlow<Float> =
        eventPreferences.dynamicColorOpacity.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 1f,
        )

    /** Per-event cutout-duration overrides; absent events follow the global normal duration. */
    val eventDurations: StateFlow<Map<SystemEventType, Int>> =
        eventPreferences.durations.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap(),
        )

    /** For events with a Lottie animation: whether it's used (absent = on) and whether it loops. */
    val eventAnimatedIcons: StateFlow<Map<SystemEventType, Boolean>> =
        eventPreferences.animatedIcons.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap(),
        )

    val eventAnimatedIconLoops: StateFlow<Map<SystemEventType, Boolean>> =
        eventPreferences.animatedIconLoops.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap(),
        )

    /** Per-event colour overrides; absent events follow their default accent (or the dynamic role). */
    val eventColors: StateFlow<Map<SystemEventType, CutoutColor>> =
        eventPreferences.colors.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap(),
        )

    val torchTile: StateFlow<TorchTileSettings> =
        torchTilePreferences.settings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TorchTileSettings(),
        )

    val tileEnabled: StateFlow<Map<DynamicTile, Boolean>> =
        combine(dynamicTilePreferences.enabled, phoneTilePreferences.settings) { enabled, phone ->
            enabled + (DynamicTile.PHONE to (
                phone.incomingEnabled || phone.outgoingEnabled || phone.ongoingEnabled
            ))
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap(),
        )

    /** Packages the user muted on the Apps screen; everything else is allowed on the cutout. */
    val disabledApps: StateFlow<Set<String>> =
        appPreferences.disabledPackages.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet(),
        )

    /** Packages allowed on the cutout but never allowed to auto-expand it. */
    val normalOnlyApps: StateFlow<Set<String>> =
        appPreferences.normalOnlyPackages.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet(),
        )

    val musicTile: StateFlow<MusicTileSettings> =
        musicTilePreferences.settings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MusicTileSettings(),
        )

    val phoneTile: StateFlow<PhoneTileSettings> =
        phoneTilePreferences.settings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PhoneTileSettings(),
        )

    val timerTile: StateFlow<TimerTileSettings> =
        timerTilePreferences.settings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TimerTileSettings(),
        )

    val downloadTile: StateFlow<DownloadTileSettings> =
        downloadTilePreferences.settings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DownloadTileSettings(),
        )

    val assistantTile: StateFlow<AssistantTileSettings> =
        assistantTilePreferences.settings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AssistantTileSettings(),
        )

    val layout: StateFlow<IslandLayout> =
        layoutPreferences.layout.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = IslandLayout.Companion.DEFAULT,
        )

    val theme: StateFlow<AppTheme> =
        themePreferences.theme.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppTheme.SYSTEM,
        )

    val themeColorPreset: StateFlow<ThemeColorPreset> =
        themePreferences.colorPreset.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemeColorPreset.SYSTEM,
        )

    val behaviour: StateFlow<BehaviourSettings> =
        behaviourPreferences.settings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BehaviourSettings(),
        )

    val appearance: StateFlow<AppearanceSettings> =
        appearancePreferences.settings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppearanceSettings(),
        )

    /**
     * Every settings store keyed by its section label, in the order they're written to and read
     * from the export document. This single list is the source of truth for both export and import —
     * adding a new store is one extra line here (and its own [JsonSerializable] implementation).
     */
    private val jsonSections: Map<String, JsonSerializable> = mapOf(
        JsonSettings.THEME to themePreferences,
        JsonSettings.LAYOUT to layoutPreferences,
        JsonSettings.ICONS to preferences,
        JsonSettings.BEHAVIOUR to behaviourPreferences,
        JsonSettings.APPEARANCE to appearancePreferences,
        JsonSettings.EVENTS to eventPreferences,
        JsonSettings.DYNAMIC_TILES to dynamicTilePreferences,
        JsonSettings.MUSIC_TILE to musicTilePreferences,
        JsonSettings.PHONE_TILE to phoneTilePreferences,
        JsonSettings.TIMER_TILE to timerTilePreferences,
        JsonSettings.DOWNLOAD_TILE to downloadTilePreferences,
        JsonSettings.TORCH_TILE to torchTilePreferences,
        JsonSettings.SATELLITE_RING to satelliteRingPreferences,
        JsonSettings.ASSISTANT_TILE to assistantTilePreferences,
        JsonSettings.ASSISTANT_INTEGRATION to assistantIntegrationPreferences,
        JsonSettings.APPS to appPreferences,
        JsonSettings.RECENT_COLORS to recentColorPreferences,
        JsonSettings.STATUS_BAR to statusBarPreferences,
        JsonSettings.PERMISSION_DOT to permissionDotPreferences,
        JsonSettings.EMPTY_PILL_INFO to emptyPillInfoPreferences,
    )

    /**
     * Applies the bundled configuration only on a genuinely fresh install. Existing installs
     * already have one or more DataStore files, so an app update never overwrites user choices.
     * This runs before the ViewModel is returned and before its WhileSubscribed flows are collected.
     */
    init {
        viewModelScope.launch(Dispatchers.IO) {
            val dataStoreDir = application.filesDir.resolve("datastore")
            val existingStoreFiles = listOf(
                "app_prefs", "layout_prefs", "icon_prefs", "behaviour_prefs",
                "appearance_prefs", "event_prefs", "dynamic_tile_prefs", "music_tile_prefs",
                "phone_tile_prefs", "timer_tile_prefs", "download_tile_prefs",
                "assistant_tile_prefs", "torch_tile_prefs", "satellite_ring", "per_app_prefs", "recent_colors",
                "status_bar_prefs", "permission_dot_prefs",
            )
            val hasExistingSettings = existingStoreFiles.any { name ->
                File(dataStoreDir, "$name.preferences_pb").exists()
            } || File(application.applicationInfo.dataDir, "shared_prefs/assistant_integration.xml").exists()
            if (!hasExistingSettings) {
                runCatching {
                    val defaults = application.assets.open("default_settings.json")
                        .bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val result = JsonSettings.import(defaults, jsonSections)
                    if (result != JsonSettings.ImportResult.SUCCESS) {
                        Log.w("AppViewModel", "Bundled default settings could not be applied: $result")
                    }
                }.onFailure { error ->
                    Log.w("AppViewModel", "Unable to apply bundled default settings", error)
                }
            }
        }
    }


    /** Exports every settings store as one JSON document; see [JsonSettings.export]. */
    suspend fun getSettingsAsJsonString(): String = JsonSettings.export(jsonSections)

    /**
     * Writes settings to the user-selected document URI created by the system save picker.
     * The caller supplies the destination, so the user can choose both the folder and filename.
     */
    fun exportSettingsToUri(uri: Uri, onReady: (success: Boolean, path: String?) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val json = getSettingsAsJsonString()
                    getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                        ?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        ?: throw IOException("Unable to open selected backup destination")
                    true
                } catch (e: Exception) {
                    Log.w("Error", "Export failed: ${e.message}")
                    false
                }
            }
            onReady(result, if (result) uri.lastPathSegment else null)
        }
    }

    /**
     * Reads the JSON file at [uri] (picked via the system file selector), validates that it's an
     * Expressive Cutout settings export, and applies it across the stores. Not suspend so it can be
     * called straight from the UI; the file read and apply run off the main thread.
     * @param onDone reports the [JsonSettings.ImportResult] so the caller can show feedback.
     */
    fun importSettingsFromUI(uri: Uri, onDone: (JsonSettings.ImportResult) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val json = getApplication<Application>().contentResolver
                        .openInputStream(uri)
                        ?.use { it.readBytes().toString(Charsets.UTF_8) }
                        ?: return@withContext JsonSettings.ImportResult.ERROR
                    JsonSettings.import(json, jsonSections)
                } catch (e: Exception) {
                    Log.w("Error", "starting import ${e.message}")
                    JsonSettings.ImportResult.ERROR
                }
            }
            onDone(result)
        }
    }

    fun setImageIcon(type: SystemEventType, uri: String) = viewModelScope.launch {
        preferences.setIcon(type, IconSource.Image(uri))
    }

    fun setMaterialIcon(type: SystemEventType, iconName: String) = viewModelScope.launch {
        preferences.setIcon(type, IconSource.Material(iconName))
    }

    fun resetIcon(type: SystemEventType) = viewModelScope.launch {
        preferences.clearIcon(type)
    }

    fun setEventEnabled(type: SystemEventType, enabled: Boolean) = viewModelScope.launch {
        eventPreferences.setEnabled(type, enabled)
    }

    fun setEventDynamicColor(enabled: Boolean) = viewModelScope.launch {
        eventPreferences.setDynamicColor(enabled)
    }

    fun setEventDynamicColorRole(role: DynamicRole) = viewModelScope.launch {
        eventPreferences.setDynamicColorRole(role)
    }

    fun setEventDynamicColorOpacity(opacity: Float) = viewModelScope.launch {
        eventPreferences.setDynamicColorOpacity(opacity)
    }

    fun setEventDuration(type: SystemEventType, seconds: Int) = viewModelScope.launch {
        eventPreferences.setDuration(type, seconds)
    }

    fun resetEventDuration(type: SystemEventType) = viewModelScope.launch {
        eventPreferences.clearDuration(type)
    }

    fun setEventColor(type: SystemEventType, color: CutoutColor) = viewModelScope.launch {
        eventPreferences.setColor(type, color)
    }

    fun resetEventColor(type: SystemEventType) = viewModelScope.launch {
        eventPreferences.clearColor(type)
    }

    fun setEventAnimatedIcon(type: SystemEventType, enabled: Boolean) = viewModelScope.launch {
        eventPreferences.setAnimatedIcon(type, enabled)
    }

    fun setEventAnimatedIconLoop(type: SystemEventType, loop: Boolean) = viewModelScope.launch {
        eventPreferences.setAnimatedIconLoop(type, loop)
    }

    fun setTorchAlwaysOn(enabled: Boolean) = viewModelScope.launch {
        torchTilePreferences.setAlwaysOn(enabled)
    }

    fun setTorchTimeoutSeconds(seconds: Int) = viewModelScope.launch {
        torchTilePreferences.setTimeoutSeconds(seconds)
    }

    fun setTileEnabled(tile: DynamicTile, enabled: Boolean) = viewModelScope.launch {
        if (tile == DynamicTile.PHONE) {
            phoneTilePreferences.setAllCallStatesEnabled(enabled)
            dynamicTilePreferences.setEnabled(tile, enabled)
        } else {
            dynamicTilePreferences.setEnabled(tile, enabled)
        }
    }

    fun setPhoneCallStateEnabled(state: CallState, enabled: Boolean) = viewModelScope.launch {
        val current = phoneTilePreferences.settings.first()
        val nextEnabled = when (state) {
            CallState.INCOMING -> enabled || current.outgoingEnabled || current.ongoingEnabled
            CallState.OUTGOING -> current.incomingEnabled || enabled || current.ongoingEnabled
            CallState.ONGOING -> current.incomingEnabled || current.outgoingEnabled || enabled
        }
        phoneTilePreferences.setCallStateEnabled(state, enabled)
        dynamicTilePreferences.setEnabled(DynamicTile.PHONE, nextEnabled)
    }

    fun setPhoneAllCallStatesEnabled(enabled: Boolean) = viewModelScope.launch {
        phoneTilePreferences.setAllCallStatesEnabled(enabled)
        dynamicTilePreferences.setEnabled(DynamicTile.PHONE, enabled)
    }

    fun setAppEnabled(packageName: String, enabled: Boolean) = viewModelScope.launch {
        appPreferences.setEnabled(packageName, enabled)
    }

    fun setDisabledApps(packages: Set<String>) = viewModelScope.launch {
        appPreferences.setDisabledPackages(packages)
    }

    fun setAppNormalOnly(packageName: String, normalOnly: Boolean) = viewModelScope.launch {
        appPreferences.setNormalOnly(packageName, normalOnly)
    }

    fun setMusicShowAlbumArt(enabled: Boolean) = viewModelScope.launch {
        musicTilePreferences.setShowAlbumArt(enabled)
    }

    fun setMusicRotateAlbumArt(enabled: Boolean) = viewModelScope.launch {
        musicTilePreferences.setRotateAlbumArt(enabled)
    }

    fun setMusicAlbumArtStroke(enabled: Boolean) = viewModelScope.launch {
        musicTilePreferences.setAlbumArtStroke(enabled)
    }

    fun setMusicAlbumArtStrokeColor(color: CutoutColor?) = viewModelScope.launch {
        musicTilePreferences.setAlbumArtStrokeColor(color)
    }

    fun setMusicExpandOnPlay(enabled: Boolean) = viewModelScope.launch {
        musicTilePreferences.setExpandOnPlay(enabled)
    }

    fun setMusicVisibleInPlayerApp(enabled: Boolean) = viewModelScope.launch {
        musicTilePreferences.setVisibleInPlayerApp(enabled)
    }

    fun setMusicShowControls(enabled: Boolean) = viewModelScope.launch {
        musicTilePreferences.setShowControls(enabled)
    }

    fun setPhoneMiniShowPhoto(enabled: Boolean) = viewModelScope.launch { phoneTilePreferences.setMiniShowPhoto(enabled) }
    fun setPhoneMiniShowActions(enabled: Boolean) = viewModelScope.launch { phoneTilePreferences.setMiniShowActions(enabled) }
    fun setPhoneMiniShowDuration(enabled: Boolean) = viewModelScope.launch { phoneTilePreferences.setMiniShowDuration(enabled) }

    fun setPhoneDefaultCallUiExpanded(state: CallState, expanded: Boolean) = viewModelScope.launch {
        phoneTilePreferences.setDefaultCallUiExpanded(state, expanded)
    }

    fun setPhoneShowPhoto(state: CallState, enabled: Boolean) = viewModelScope.launch {
        when (state) {
            CallState.INCOMING -> phoneTilePreferences.setIncomingShowPhoto(enabled)
            CallState.OUTGOING -> phoneTilePreferences.setOutgoingShowPhoto(enabled)
            CallState.ONGOING -> phoneTilePreferences.setOngoingShowPhoto(enabled)
        }
    }
    fun setPhoneShowActions(state: CallState, enabled: Boolean) = viewModelScope.launch {
        when (state) {
            CallState.INCOMING -> phoneTilePreferences.setIncomingShowActions(enabled)
            CallState.OUTGOING -> phoneTilePreferences.setOutgoingShowActions(enabled)
            CallState.ONGOING -> phoneTilePreferences.setOngoingShowActions(enabled)
        }
    }
    fun setPhoneShowDuration(state: CallState, enabled: Boolean) = viewModelScope.launch {
        when (state) {
            CallState.INCOMING -> phoneTilePreferences.setIncomingShowDuration(enabled)
            CallState.OUTGOING -> phoneTilePreferences.setOutgoingShowDuration(enabled)
            CallState.ONGOING -> phoneTilePreferences.setOngoingShowDuration(enabled)
        }
    }
    fun setPhoneMiniShowPhoto(state: CallState, enabled: Boolean) = viewModelScope.launch {
        when (state) {
            CallState.INCOMING -> phoneTilePreferences.setIncomingMiniShowPhoto(enabled)
            CallState.OUTGOING -> phoneTilePreferences.setOutgoingMiniShowPhoto(enabled)
            CallState.ONGOING -> phoneTilePreferences.setOngoingMiniShowPhoto(enabled)
        }
    }
    fun setPhoneMiniShowActions(state: CallState, enabled: Boolean) = viewModelScope.launch {
        when (state) {
            CallState.INCOMING -> phoneTilePreferences.setIncomingMiniShowActions(enabled)
            CallState.OUTGOING -> phoneTilePreferences.setOutgoingMiniShowActions(enabled)
            CallState.ONGOING -> phoneTilePreferences.setOngoingMiniShowActions(enabled)
        }
    }
    fun setPhoneMiniShowDuration(state: CallState, enabled: Boolean) = viewModelScope.launch {
        when (state) {
            CallState.INCOMING -> phoneTilePreferences.setIncomingMiniShowDuration(enabled)
            CallState.OUTGOING -> phoneTilePreferences.setOutgoingMiniShowDuration(enabled)
            CallState.ONGOING -> phoneTilePreferences.setOngoingMiniShowDuration(enabled)
        }
    }

    fun setPhoneShowPhoto(enabled: Boolean) = viewModelScope.launch {
        phoneTilePreferences.setShowPhoto(enabled)
    }

    fun setPhoneShowDuration(enabled: Boolean) = viewModelScope.launch {
        phoneTilePreferences.setShowDuration(enabled)
    }

    fun setPhoneShowActions(enabled: Boolean) = viewModelScope.launch {
        phoneTilePreferences.setShowActions(enabled)
    }

    fun setPhoneExpandedIncomingLayout(enabled: Boolean) = viewModelScope.launch {
        phoneTilePreferences.setExpandedIncomingLayout(enabled)
    }

    fun setPhoneShowButtonLabels(enabled: Boolean) = viewModelScope.launch {
        phoneTilePreferences.setShowButtonLabels(enabled)
    }

    fun setPhoneMiniCall(enabled: Boolean) = viewModelScope.launch {
        phoneTilePreferences.setMiniCall(enabled)
    }

    fun setPhoneMiniCall(state: CallState, enabled: Boolean) = viewModelScope.launch {
        phoneTilePreferences.setMiniCall(state, enabled)
    }

    fun setPhoneMiniCallTapAction(state: CallState, action: MiniCallTapAction) = viewModelScope.launch {
        phoneTilePreferences.setMiniCallTapAction(state, action)
    }

    fun setPhoneCollapseOnOutsideTouch(enabled: Boolean) = viewModelScope.launch {
        phoneTilePreferences.setCollapseOnOutsideTouch(enabled)
    }

    fun setPhoneExpandedPhotoBackground(enabled: Boolean) = viewModelScope.launch {
        phoneTilePreferences.setExpandedPhotoBackground(enabled)
    }

    fun setPhoneExpandedPhotoBlur(enabled: Boolean) = viewModelScope.launch {
        phoneTilePreferences.setExpandedPhotoBlur(enabled)
    }

    fun setPhoneExpandedPhotoBlurRadius(radius: Float) = viewModelScope.launch {
        phoneTilePreferences.setExpandedPhotoBlurRadius(radius)
    }

    fun setPhoneIncomingAnswerColor(color: CutoutColor) = viewModelScope.launch {
        phoneTilePreferences.setIncomingAnswerColor(color)
    }

    fun setPhoneIncomingHangUpColor(color: CutoutColor) = viewModelScope.launch {
        phoneTilePreferences.setIncomingHangUpColor(color)
    }

    fun setPhoneExpandedHangUpColor(color: CutoutColor) = viewModelScope.launch {
        phoneTilePreferences.setExpandedHangUpColor(color)
    }

    fun setPhoneIconContainerColor(color: CutoutColor?) = viewModelScope.launch {
        phoneTilePreferences.setIconContainerColor(color)
    }

    fun setPhoneHangUpColor(color: CutoutColor) = viewModelScope.launch {
        phoneTilePreferences.setHangUpColor(color)
    }

    fun setPhoneOtherButtonColor(color: CutoutColor) = viewModelScope.launch {
        phoneTilePreferences.setOtherButtonColor(color)
    }

    fun setTimerShowActions(enabled: Boolean) = viewModelScope.launch {
        timerTilePreferences.setShowActions(enabled)
    }

    fun setTimerIconContainerColor(color: CutoutColor?) = viewModelScope.launch {
        timerTilePreferences.setIconContainerColor(color)
    }

    fun setTimerResetColor(color: CutoutColor) = viewModelScope.launch {
        timerTilePreferences.setResetColor(color)
    }

    fun setTimerAddButtonColor(color: CutoutColor) = viewModelScope.launch {
        timerTilePreferences.setAddButtonColor(color)
    }

    fun setDownloadIcon(icon: IconSource?) = viewModelScope.launch { downloadTilePreferences.setIcon(icon) }
    fun setDownloadShowAppIcon(enabled: Boolean) = viewModelScope.launch { downloadTilePreferences.setShowAppIcon(enabled) }
    fun setDownloadShowText(enabled: Boolean) = viewModelScope.launch { downloadTilePreferences.setShowText(enabled) }
    fun setDownloadShowPercentage(enabled: Boolean) = viewModelScope.launch { downloadTilePreferences.setShowPercentage(enabled) }
    fun setDownloadShowProgress(enabled: Boolean) = viewModelScope.launch { downloadTilePreferences.setShowProgress(enabled) }
    fun setDownloadImmersiveProgress(enabled: Boolean) = viewModelScope.launch { downloadTilePreferences.setImmersiveProgress(enabled) }
    fun setDownloadProgressStyle(style: DownloadProgressStyle) = viewModelScope.launch { downloadTilePreferences.setProgressStyle(style) }
    fun setDownloadIconContainerColor(color: CutoutColor?) = viewModelScope.launch { downloadTilePreferences.setIconContainerColor(color) }
    fun setDownloadProgressColor(color: CutoutColor?) = viewModelScope.launch { downloadTilePreferences.setProgressColor(color) }
    fun setDownloadTrackColor(color: CutoutColor?) = viewModelScope.launch { downloadTilePreferences.setTrackColor(color) }
    fun setDownloadPillShowProgress(enabled: Boolean) = viewModelScope.launch { downloadTilePreferences.setPillShowProgress(enabled) }
    fun setDownloadPillImmersiveProgress(enabled: Boolean) = viewModelScope.launch { downloadTilePreferences.setPillImmersiveProgress(enabled) }
    fun setDownloadPillProgressColor(color: CutoutColor?) = viewModelScope.launch { downloadTilePreferences.setPillProgressColor(color) }
    fun setDownloadPillTrackColor(color: CutoutColor?) = viewModelScope.launch { downloadTilePreferences.setPillTrackColor(color) }
    fun setDownloadActionButtonColor(color: CutoutColor?) = viewModelScope.launch { downloadTilePreferences.setActionButtonColor(color) }
    fun setDownloadShowPauseResume(enabled: Boolean) = viewModelScope.launch { downloadTilePreferences.setShowPauseResume(enabled) }
    fun setDownloadShowCancel(enabled: Boolean) = viewModelScope.launch { downloadTilePreferences.setShowCancel(enabled) }
    fun setDownloadPillProgressStyle(style: DownloadPillProgressStyle) = viewModelScope.launch {
        downloadTilePreferences.setPillProgressStyle(style)
    }

    fun setAssistantActivationMode(mode: AssistantActivationMode) = viewModelScope.launch {
        assistantTilePreferences.setActivationMode(mode)
    }

    fun setAssistantDisplayAnswerInCutout(enabled: Boolean) = viewModelScope.launch {
        assistantTilePreferences.setDisplayAnswerInCutout(enabled)
    }

    fun setAssistantMaxCutoutHeightPercent(percent: Int) = viewModelScope.launch {
        assistantTilePreferences.setMaxCutoutHeightPercent(percent)
    }

    fun setAssistantIconContainerColor(color: CutoutColor?) = viewModelScope.launch {
        assistantTilePreferences.setIconContainerColor(color)
    }

    fun setAssistantExpandedBackgroundColor(color: CutoutColor?) = viewModelScope.launch {
        assistantTilePreferences.setExpandedBackgroundColor(color)
    }

    fun setAssistantSurfaceOpacityPercent(percent: Int) = viewModelScope.launch {
        assistantTilePreferences.setSurfaceOpacityPercent(percent)
    }

    fun setAssistantBackdropBlurEnabled(enabled: Boolean) = viewModelScope.launch {
        assistantTilePreferences.setBackdropBlurEnabled(enabled)
    }

    fun setAssistantBackdropBlurRadiusDp(radius: Int) = viewModelScope.launch {
        assistantTilePreferences.setBackdropBlurRadiusDp(radius)
    }

    fun setAssistantUseAnimatedIcon(enabled: Boolean) = viewModelScope.launch {
        assistantTilePreferences.setUseAnimatedIcon(enabled)
    }

    fun setAssistantTapToOpen(enabled: Boolean) = viewModelScope.launch {
        assistantTilePreferences.setTapToOpenAssistant(enabled)
    }

    fun setAssistantAutoExpandResponses(enabled: Boolean) = viewModelScope.launch {
        assistantTilePreferences.setAutoExpandAssistantResponses(enabled)
    }

    fun setAssistantAutoReadEvents(enabled: Boolean) = viewModelScope.launch {
        assistantTilePreferences.setAutoReadAssistantEvents(enabled)
    }

    fun setAssistantPillTimeoutSeconds(seconds: Int) = viewModelScope.launch {
        assistantTilePreferences.setPillTimeoutSeconds(seconds)
    }

    fun setAssistantExpandedTimeoutSeconds(seconds: Int) = viewModelScope.launch {
        assistantTilePreferences.setExpandedTimeoutSeconds(seconds)
    }

    fun setAssistantManualExpandedToPillTimeoutSeconds(seconds: Int) = viewModelScope.launch {
        assistantTilePreferences.setManualExpandedToPillTimeoutSeconds(seconds)
    }

    fun setAssistantManualAutoShrinkEnabled(enabled: Boolean) = viewModelScope.launch {
        assistantTilePreferences.setManualAutoShrinkEnabled(enabled)
    }

    fun setAssistantManualAutoHideEnabled(enabled: Boolean) = viewModelScope.launch {
        assistantTilePreferences.setManualAutoHideEnabled(enabled)
    }

    fun setAssistantManualPillToHiddenTimeoutSeconds(seconds: Int) = viewModelScope.launch {
        assistantTilePreferences.setManualPillToHiddenTimeoutSeconds(seconds)
    }

    fun setAssistantShowMicButton(enabled: Boolean) = viewModelScope.launch {
        assistantTilePreferences.setShowAssistantMicButton(enabled)
    }

    fun setAssistantShowPromptInput(enabled: Boolean) = viewModelScope.launch {
        assistantTilePreferences.setShowAssistantPromptInput(enabled)
    }

    fun setAssistantShowSendButton(enabled: Boolean) = viewModelScope.launch {
        assistantTilePreferences.setShowAssistantSendButton(enabled)
    }

    fun setMusicSkipColor(color: CutoutColor?) = viewModelScope.launch {
        musicTilePreferences.setSkipColor(color)
    }

    fun setMusicSkipIconColor(color: CutoutColor?) = viewModelScope.launch { musicTilePreferences.setSkipIconColor(color) }

    fun setMusicPlayPauseIconColor(color: CutoutColor?) = viewModelScope.launch { musicTilePreferences.setPlayPauseIconColor(color) }

    fun setMusicSeekIconColor(color: CutoutColor?) = viewModelScope.launch { musicTilePreferences.setSeekIconColor(color) }

    fun setMusicSkipOpacity(opacity: Float) = viewModelScope.launch {
        musicTilePreferences.setSkipOpacity(opacity)
    }

    fun setMusicSkipCornerPercent(percent: Int) = viewModelScope.launch {
        musicTilePreferences.setSkipCornerPercent(percent)
    }

    fun setMusicPlayPauseColor(color: CutoutColor?) = viewModelScope.launch {
        musicTilePreferences.setPlayPauseColor(color)
    }

    fun setMusicPlayPauseOpacity(opacity: Float) = viewModelScope.launch {
        musicTilePreferences.setPlayPauseOpacity(opacity)
    }

    fun setMusicPlayPauseCornerPercent(percent: Int) = viewModelScope.launch {
        musicTilePreferences.setPlayPauseCornerPercent(percent)
    }

    fun applyMusicSkipPreset(preset: MusicButtonStyle) = viewModelScope.launch {
        musicTilePreferences.applySkipPreset(preset)
    }

    fun applyMusicPlayPausePreset(preset: MusicButtonStyle) = viewModelScope.launch {
        musicTilePreferences.applyPlayPausePreset(preset)
    }

    fun setCollapsedDimensions(dimensions: IslandDimensions) = viewModelScope.launch {
        layoutPreferences.setCollapsed(dimensions)
    }

    fun setExpandedDimensions(dimensions: IslandDimensions) = viewModelScope.launch {
        layoutPreferences.setExpanded(dimensions)
    }

    fun resetLayout() = viewModelScope.launch { layoutPreferences.reset() }

    fun setTheme(theme: AppTheme) = viewModelScope.launch { themePreferences.setTheme(theme) }

    fun setThemeColorPreset(preset: ThemeColorPreset) = viewModelScope.launch {
        themePreferences.setColorPreset(preset)
    }

    fun setCutoutEnabled(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setCutoutEnabled(enabled)
    }

    fun setVibrateOnTap(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setVibrateOnTap(enabled)
    }

    fun setHapticsOnPop(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setHapticsOnPop(enabled)
    }

    fun setHideOnLockscreen(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setHideOnLockscreen(enabled)
    }

    fun setHideInLandscape(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setHideInLandscape(enabled)
    }

    fun setHorizontalCutoutMode(mode: HorizontalCutoutMode) = viewModelScope.launch {
        behaviourPreferences.setHorizontalCutoutMode(mode)
    }

    fun setAnimationStyle(style: AnimationStyle) = viewModelScope.launch {
        behaviourPreferences.setAnimationStyle(style)
    }

    fun setAnimationSpeed(speed: AnimationSpeed) = viewModelScope.launch {
        behaviourPreferences.setAnimationSpeed(speed)
    }

    fun setAnimationBounce(bounce: AnimationBounce) = viewModelScope.launch {
        behaviourPreferences.setAnimationBounce(bounce)
    }

    fun setActionButtonAnimation(animation: ActionButtonAnimation) = viewModelScope.launch {
        behaviourPreferences.setActionButtonAnimation(animation)
    }

    fun setAnimationDurationMs(ms: Int) = viewModelScope.launch {
        behaviourPreferences.setAnimationDurationMs(ms)
    }

    fun setNormalDurationSeconds(seconds: Int) = viewModelScope.launch {
        behaviourPreferences.setNormalDurationSeconds(seconds)
    }

    fun setExpandedAutoCollapse(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setAutoCollapse(enabled)
    }

    fun setExpandedCollapseSeconds(seconds: Int) = viewModelScope.launch {
        behaviourPreferences.setCollapseSeconds(seconds)
    }

    fun setExpandedDisappearOnShrink(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setDisappearOnShrink(enabled)
    }

    fun setNotificationsAutoExpand(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setNotificationsAutoExpand(enabled)
    }

    fun setNotificationIconMode(mode: NotificationIconMode) = viewModelScope.launch {
        behaviourPreferences.setNotificationIconMode(mode)
    }

    fun setNotificationIconShape(shape: NotificationIconShape) = viewModelScope.launch {
        behaviourPreferences.setNotificationIconShape(shape)
    }

    fun setNotificationIconStrokeEnabled(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setNotificationIconStrokeEnabled(enabled)
    }

    fun setNotificationIconStrokeColor(color: CutoutColor?) = viewModelScope.launch {
        behaviourPreferences.setNotificationIconStrokeColor(color)
    }

    fun setIgnoreSilentNotifications(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setIgnoreSilentNotifications(enabled)
    }

    fun setShowActionButtons(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setShowActionButtons(enabled)
    }

    fun setToastOnAction(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setToastOnAction(enabled)
    }

    fun setShrinkOnSwipeUp(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setShrinkOnSwipeUp(enabled)
    }

    fun setSwipeToDismiss(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setSwipeToDismiss(enabled)
    }

    fun setShowsWhenEmpty(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setShowsWhenEmpty(enabled)
    }

    fun setNetworkSpeedFormat(format: NetworkSpeedFormat) = viewModelScope.launch {
        behaviourPreferences.setNetworkSpeedFormat(format)
    }

    fun setPersistentPillPosition(left: Boolean, position: Float) = viewModelScope.launch { behaviourPreferences.setPersistentPillPosition(left, position) }
    fun setPersistentPillBatteryStyle(style: PillBatteryStyle) = viewModelScope.launch { behaviourPreferences.setPersistentPillBatteryStyle(style) }
    fun setPersistentPillClockFormat(format: PillClockFormat) = viewModelScope.launch { behaviourPreferences.setPersistentPillClockFormat(format) }

    fun setPersistentPillWidget(left: Boolean, type: PillWidgetType) = viewModelScope.launch {
        behaviourPreferences.setPersistentPillWidget(left, type)
    }

    fun setShowsWhenEmptyShowIcon(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setShowsWhenEmptyShowIcon(enabled)
    }

    fun setShowsWhenEmptyImageIcon(uri: String) = viewModelScope.launch {
        behaviourPreferences.setShowsWhenEmptyIcon(IconSource.Image(uri))
    }

    fun setShowsWhenEmptyMaterialIcon(iconName: String) = viewModelScope.launch {
        behaviourPreferences.setShowsWhenEmptyIcon(IconSource.Material(iconName))
    }

    fun resetShowsWhenEmptyIcon() = viewModelScope.launch {
        behaviourPreferences.clearShowsWhenEmptyIcon()
    }

    fun setShowsWhenEmptyIconColor(color: CutoutColor?) = viewModelScope.launch {
        behaviourPreferences.setShowsWhenEmptyIconColor(color)
    }

    fun setShowsWhenEmptyClickAction(action: EmptyClickAction) = viewModelScope.launch {
        behaviourPreferences.setShowsWhenEmptyClickAction(action)
    }

    fun setShowsWhenEmptyClickPackage(packageName: String?) = viewModelScope.launch {
        behaviourPreferences.setShowsWhenEmptyClickPackage(packageName)
    }

    fun setPersistentPillHoldAction(action: EmptyClickAction) = viewModelScope.launch { behaviourPreferences.setPersistentPillHoldAction(action) }
    fun setPersistentPillHoldPackage(packageName: String?) = viewModelScope.launch { behaviourPreferences.setPersistentPillHoldPackage(packageName) }
    fun setPersistentPillDoubleTapAction(action: EmptyClickAction) = viewModelScope.launch { behaviourPreferences.setPersistentPillDoubleTapAction(action) }
    fun setPersistentPillDoubleTapPackage(packageName: String?) = viewModelScope.launch { behaviourPreferences.setPersistentPillDoubleTapPackage(packageName) }

    fun setCenterShortcuts(shortcuts: List<CenterShortcut>) = viewModelScope.launch {
        behaviourPreferences.setCenterShortcuts(shortcuts)
    }

    fun setCenterShowLabels(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setCenterShowLabels(enabled)
    }

    fun setCenterFillContainers(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setCenterFillContainers(enabled)
    }

    fun setCenterThemedIcons(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setCenterThemedIcons(enabled)
    }

    fun setCameraHoleTapEnabled(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setCameraHoleTapEnabled(enabled)
    }

    fun setCameraHoleTapAction(action: CameraHoleTapAction) = viewModelScope.launch {
        behaviourPreferences.setCameraHoleAssistantEnabled(false)
        assistantTilePreferences.setTapToOpenAssistant(false)
        behaviourPreferences.setCameraHoleTapAction(action)
    }

    fun setCameraHoleTapHaptics(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setCameraHoleTapHaptics(enabled)
    }

    fun setCameraHoleAssistantEnabled(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setCameraHoleAssistantEnabled(enabled)
    }

    fun setSwipeDismissDirection(direction: SwipeDismissDirection) = viewModelScope.launch {
        behaviourPreferences.setSwipeDismissDirection(direction)
    }

    fun setSwipeDismissTarget(target: SwipeDismissTarget) = viewModelScope.launch {
        behaviourPreferences.setSwipeDismissTarget(target)
    }

    fun setShadowEnabled(enabled: Boolean) = viewModelScope.launch {
        appearancePreferences.setShadowEnabled(enabled)
    }

    fun setShadowColor(color: CutoutColor) = viewModelScope.launch {
        appearancePreferences.setShadowColor(color)
    }

    /**
     * Whether the user wants the system status bar's notification icons hidden. Saved even while
     * Shizuku is unreachable; `StatusBarIconController` applies it as soon as the bridge is back.
     */
    val hideNotificationIcons: StateFlow<Boolean> =
        statusBarPreferences.hideNotificationIcons.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    fun setHideNotificationIcons(hide: Boolean) = viewModelScope.launch {
        statusBarPreferences.setHideNotificationIcons(hide)
    }

    /**
     * Whether the user wants the system status bar's info icons (clock, battery, Wi-Fi, signal)
     * hidden. Saved even while Shizuku is unreachable; `StatusBarIconController` applies it as soon
     * as the bridge is back.
     */
    val hideSystemInfo: StateFlow<Boolean> =
        statusBarPreferences.hideSystemInfo.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    fun setHideSystemInfo(hide: Boolean) = viewModelScope.launch {
        statusBarPreferences.setHideSystemInfo(hide)
    }

    /**
     * Whether the user wants the system status bar's clock hidden. Saved even while Shizuku is
     * unreachable; `StatusBarIconController` applies it as soon as the bridge is back.
     */
    val hideClock: StateFlow<Boolean> =
        statusBarPreferences.hideClock.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    fun setHideClock(hide: Boolean) = viewModelScope.launch {
        statusBarPreferences.setHideClock(hide)
    }

    /**
     * Whether the user wants the system to silence its own alerts (sound, vibration, heads-up) for
     * new notifications, leaving the island as the only thing that reacts. Saved even while Shizuku
     * is unreachable; `StatusBarIconController` applies it as soon as the bridge is back.
     */
    val silenceSystemAlerts: StateFlow<Boolean> =
        statusBarPreferences.silenceAlerts.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    fun setSilenceSystemAlerts(silence: Boolean) = viewModelScope.launch {
        statusBarPreferences.setSilenceAlerts(silence)
    }

    /**
     * Whether the user wants the island to mark live microphone, camera and location use. Saved even
     * while Shizuku is unreachable; `PermissionUsageMonitor` starts reading as soon as the bridge is
     * back, and reports nothing until then.
     */
    val permissionDotEnabled: StateFlow<Boolean> =
        permissionDotPreferences.enabled.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    fun setPermissionDotEnabled(enabled: Boolean) = viewModelScope.launch {
        permissionDotPreferences.setEnabled(enabled)
    }

    /** Which end of the collapsed pill the permission dots sit on. */
    val permissionDotPosition: StateFlow<PermissionDotPosition> =
        permissionDotPreferences.position.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PermissionDotPosition.RIGHT,
        )

    fun setPermissionDotPosition(position: PermissionDotPosition) = viewModelScope.launch {
        permissionDotPreferences.setPosition(position)
    }

    /** Whether the dots stack vertically rather than running along the pill. */
    val permissionDotVertical: StateFlow<Boolean> =
        permissionDotPreferences.vertical.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    fun setPermissionDotVertical(vertical: Boolean) = viewModelScope.launch {
        permissionDotPreferences.setVertical(vertical)
    }

    /** Which resources get a dot; one switched off is neither polled for nor drawn. */
    val permissionDotKinds: StateFlow<PermissionDotKinds> =
        permissionDotPreferences.kinds.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PermissionDotKinds(),
        )

    fun setPermissionDotLocation(enabled: Boolean) = viewModelScope.launch {
        permissionDotPreferences.setLocation(enabled)
    }

    fun setPermissionDotCamera(enabled: Boolean) = viewModelScope.launch {
        permissionDotPreferences.setCamera(enabled)
    }

    fun setPermissionDotMicrophone(enabled: Boolean) = viewModelScope.launch {
        permissionDotPreferences.setMicrophone(enabled)
    }

    /** The colour each dot is drawn in, one per watched resource. */
    val permissionDotColors: StateFlow<PermissionDotColors> =
        permissionDotPreferences.colors.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PermissionDotColors(),
        )

    fun setPermissionDotLocationColor(color: CutoutColor) = viewModelScope.launch {
        permissionDotPreferences.setLocationColor(color)
    }

    fun setPermissionDotCameraColor(color: CutoutColor) = viewModelScope.launch {
        permissionDotPreferences.setCameraColor(color)
    }

    fun setPermissionDotMicrophoneColor(color: CutoutColor) = viewModelScope.launch {
        permissionDotPreferences.setMicrophoneColor(color)
    }

    fun setStrokeEnabled(enabled: Boolean) = viewModelScope.launch {
        appearancePreferences.setStrokeEnabled(enabled)
    }

    fun setStrokeWidth(widthDp: Int) = viewModelScope.launch {
        appearancePreferences.setStrokeWidth(widthDp)
    }

    fun setStrokeColor(color: CutoutColor) = viewModelScope.launch {
        appearancePreferences.setStrokeColor(color)
    }

    fun setTextColor(color: CutoutColor?) = viewModelScope.launch {
        appearancePreferences.setTextColor(color)
    }

    fun setBackgroundNormal(fill: CutoutFill) = viewModelScope.launch {
        appearancePreferences.setBackgroundNormal(fill)
    }

    fun setBackgroundExpanded(fill: CutoutFill) = viewModelScope.launch {
        appearancePreferences.setBackgroundExpanded(fill)
    }

    fun setSendButtonColor(color: CutoutColor?) = viewModelScope.launch {
        appearancePreferences.setSendButtonColor(color)
    }

    fun setCancelButtonColor(color: CutoutColor?) = viewModelScope.launch {
        appearancePreferences.setCancelButtonColor(color)
    }

    fun setActionButtonStyle(style: ActionButtonStyle) = viewModelScope.launch {
        appearancePreferences.setActionButtonStyle(style)
    }

    fun setActionButtonColor(color: CutoutColor?) = viewModelScope.launch {
        appearancePreferences.setActionButtonColor(color)
    }

    fun setActionButtonHeight(heightDp: Int) = viewModelScope.launch {
        appearancePreferences.setActionButtonHeight(heightDp)
    }

    fun setActionButtonAlignment(alignment: ActionButtonAlignment) = viewModelScope.launch {
        appearancePreferences.setActionButtonAlignment(alignment)
    }

    fun setReplyInputStyle(style: ReplyInputStyle) = viewModelScope.launch {
        appearancePreferences.setReplyInputStyle(style)
    }

    fun setCancelButtonOnLeft(onLeft: Boolean) = viewModelScope.launch {
        appearancePreferences.setCancelButtonOnLeft(onLeft)
    }

    fun setSentAlignment(alignment: SentAlignment) = viewModelScope.launch {
        appearancePreferences.setSentAlignment(alignment)
    }

    fun setMusicShowProgress(enabled: Boolean) = viewModelScope.launch {
        musicTilePreferences.setShowProgress(enabled)
    }

    fun setMusicProgressStyle(style: MusicProgressStyle) = viewModelScope.launch {
        musicTilePreferences.setProgressStyle(style)
    }

    fun setMusicCollapsedImmersiveProgress(enabled: Boolean) = viewModelScope.launch {
        musicTilePreferences.setCollapsedImmersiveProgress(enabled)
    }

    fun setMusicExpandedImmersiveProgress(enabled: Boolean) = viewModelScope.launch {
        musicTilePreferences.setExpandedImmersiveProgress(enabled)
    }

    fun setMusicProgressColor(color: CutoutColor?) = viewModelScope.launch {
        musicTilePreferences.setProgressColor(color)
    }

    fun setMusicProgressTrackColor(color: CutoutColor?) = viewModelScope.launch {
        musicTilePreferences.setProgressTrackColor(color)
    }

    fun setMusicShowVisualizer(enabled: Boolean) = viewModelScope.launch {
        musicTilePreferences.setShowVisualizer(enabled)
    }

    fun setMusicVisualizerStyle(style: MusicVisualizerStyle) = viewModelScope.launch {
        musicTilePreferences.setVisualizerStyle(style)
    }

    fun setMusicVisualizerColor(color: CutoutColor?) = viewModelScope.launch {
        musicTilePreferences.setVisualizerColor(color)
    }

    fun setMusicShowPlayPauseIcon(enabled: Boolean) = viewModelScope.launch { musicTilePreferences.setShowPlayPauseIcon(enabled) }
    fun setMusicShowPlayPauseText(enabled: Boolean) = viewModelScope.launch { musicTilePreferences.setShowPlayPauseText(enabled) }
    fun setMusicLeftSeekEnabled(enabled: Boolean) = viewModelScope.launch { musicTilePreferences.setLeftSeekEnabled(enabled) }
    fun setMusicRightSeekEnabled(enabled: Boolean) = viewModelScope.launch { musicTilePreferences.setRightSeekEnabled(enabled) }
    fun setMusicLeftSeekSeconds(seconds: Int) = viewModelScope.launch { musicTilePreferences.setLeftSeekSeconds(seconds) }
    fun setMusicRightSeekSeconds(seconds: Int) = viewModelScope.launch { musicTilePreferences.setRightSeekSeconds(seconds) }

    fun setMusicExpandedBackground(enabled: Boolean) = viewModelScope.launch {
        musicTilePreferences.setExpandedBackground(enabled)
    }

    fun setMusicExpandedBackgroundBlur(blurDp: Float) = viewModelScope.launch {
        musicTilePreferences.setExpandedBackgroundBlur(blurDp)
    }

    fun setDismissNotifications(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setDismissNotifications(enabled)
    }

    fun setDisplayWhileDnd(enabled: Boolean) = viewModelScope.launch {
        behaviourPreferences.setDisplayWhileDnd(enabled)
    }

    fun setAlertOnNotification(enabled: Boolean) =
        viewModelScope.launch {
            behaviourPreferences.setAlertOnNotification(enabled)
        }

    fun setShowSourceAppName(enabled: Boolean) = viewModelScope.launch {
        appearancePreferences.setShowSourceAppName(enabled)
    }

    fun setShowTimestamp(enabled: Boolean) = viewModelScope.launch {
        appearancePreferences.setShowTimestamp(enabled)
    }

    fun setShowFullNotificationText(enabled: Boolean) = viewModelScope.launch {
        appearancePreferences.setShowFullNotificationText(enabled)
    }

    fun setPreferDynamicIconColor(enabled: Boolean) = viewModelScope.launch {
        appearancePreferences.setPreferDynamicIconColor(enabled)
    }

    fun setSplitIslandEnabled(enabled: Boolean) =
        viewModelScope.launch {
            behaviourPreferences.setSplitIslandEnabled(enabled)
        }

    fun setSatellitePosition(position: SatellitePosition) =
        viewModelScope.launch {
            behaviourPreferences.setSatellitePosition(position)
        }

    fun setPageTransitionStyle(style: PageTransitionStyle) = viewModelScope.launch {
        appearancePreferences.setPageTransitionStyle(style)
    }
}

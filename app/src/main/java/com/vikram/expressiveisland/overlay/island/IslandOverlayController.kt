package com.vikram.expressiveisland.overlay.island

import android.accessibilityservice.AccessibilityService
import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Region
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import android.view.Gravity
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.vikram.expressiveisland.R
import com.vikram.expressiveisland.core.CenterShortcutExecutor
import com.vikram.expressiveisland.core.ChargingBus
import com.vikram.expressiveisland.core.CutoutSignal
import com.vikram.expressiveisland.core.AssistantInteractionMode
import com.vikram.expressiveisland.core.DynamicTile
import com.vikram.expressiveisland.core.ForegroundAppBus
import com.vikram.expressiveisland.core.IslandEventBus
import com.vikram.expressiveisland.core.IslandPreviewBus
import com.vikram.expressiveisland.core.IslandPreviewCategory
import com.vikram.expressiveisland.core.IslandPreviewContent
import com.vikram.expressiveisland.core.NowPlayingBus
import com.vikram.expressiveisland.core.OnCallBus
import com.vikram.expressiveisland.core.OnCall
import com.vikram.expressiveisland.core.RunningTimerBus
import com.vikram.expressiveisland.core.SystemEventType
import com.vikram.expressiveisland.core.TorchStateBus
import com.vikram.expressiveisland.data.AppPreferences
import com.vikram.expressiveisland.data.AppearancePreferences
import com.vikram.expressiveisland.data.AppearanceSettings
import com.vikram.expressiveisland.data.AssistantTilePreferences
import com.vikram.expressiveisland.data.AssistantIntegrationPreferences
import com.vikram.expressiveisland.data.AssistantGenerationClient
import com.vikram.expressiveisland.data.AssistantChatTurn
import com.vikram.expressiveisland.data.AssistantChatSession
import com.vikram.expressiveisland.data.AssistantTileSettings
import com.vikram.expressiveisland.data.BehaviourPreferences
import com.vikram.expressiveisland.data.BehaviourSettings
import com.vikram.expressiveisland.data.NotificationIconMode
import com.vikram.expressiveisland.data.NotificationIconShape
import com.vikram.expressiveisland.data.CenterShortcut
import com.vikram.expressiveisland.data.CutoutColor
import com.vikram.expressiveisland.data.DynamicRole
import com.vikram.expressiveisland.data.DynamicTilePreferences
import com.vikram.expressiveisland.data.DownloadTilePreferences
import com.vikram.expressiveisland.data.DownloadTileSettings
import com.vikram.expressiveisland.data.EmptyClickAction
import com.vikram.expressiveisland.data.EventPreferences
import com.vikram.expressiveisland.data.GlobalAction
import com.vikram.expressiveisland.data.HorizontalCutoutMode
import com.vikram.expressiveisland.data.IconPreferences
import com.vikram.expressiveisland.data.IconSource
import com.vikram.expressiveisland.data.PillWidgetType
import com.vikram.expressiveisland.data.NetworkSpeedFormat
import com.vikram.expressiveisland.data.IslandDimensions
import com.vikram.expressiveisland.data.IslandLayout
import com.vikram.expressiveisland.data.LayoutPreferences
import com.vikram.expressiveisland.data.MusicTilePreferences
import com.vikram.expressiveisland.data.MusicTileSettings
import com.vikram.expressiveisland.data.PhoneTilePreferences
import com.vikram.expressiveisland.data.PhoneTileSettings
import com.vikram.expressiveisland.data.TimerTilePreferences
import com.vikram.expressiveisland.data.TimerTileSettings
import com.vikram.expressiveisland.data.TorchTilePreferences
import com.vikram.expressiveisland.data.TorchTileSettings
import com.vikram.expressiveisland.data.asCallCutout
import com.vikram.expressiveisland.data.PermissionDotColors
import com.vikram.expressiveisland.data.PermissionDotPosition
import com.vikram.expressiveisland.data.PermissionDotPreferences
import com.vikram.expressiveisland.overlay.CENTER_SHORTCUTS_EXTRA_DP
import com.vikram.expressiveisland.overlay.DynamicIsland
import com.vikram.expressiveisland.overlay.IconResolver
import com.vikram.expressiveisland.overlay.MaterialIconCatalog
import com.vikram.expressiveisland.overlay.toImageBitmap
import com.vikram.expressiveisland.overlay.OverlayLifecycleOwner
import com.vikram.expressiveisland.overlay.satellite.SatellitePosition
import com.vikram.expressiveisland.overlay.contents.callCutoutWidthPercent
import com.vikram.expressiveisland.overlay.contents.callIncomingExtraDp
import com.vikram.expressiveisland.overlay.contents.callExpandedExtraDp
import com.vikram.expressiveisland.overlay.expandedActionsExtraDp
import com.vikram.expressiveisland.system.PermissionUsage
import com.vikram.expressiveisland.system.PermissionUsageMonitor
import com.vikram.expressiveisland.service.CutoutNotificationListenerService
import com.vikram.expressiveisland.ui.theme.ExpressiveIslandTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.lang.reflect.Proxy
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/** Secondary bubble side. Kept internal for now; the visual feature is enabled by default. */
const val SATELLITE_GAP_DP = 8
val DEFAULT_SATELLITE_POSITION = SatellitePosition.RIGHT

/** Inactive system states that only need a brief pill, never an expanded detail surface. */
private val PILL_ONLY_SYSTEM_EVENTS = setOf(
    SystemEventType.WIFI_DISCONNECTED,
    SystemEventType.USB_UNMOUNTED,
    SystemEventType.VPN_DISCONNECTED,
    SystemEventType.ADB_DISCONNECTED,
    SystemEventType.WIRELESS_DEBUGGING_DISCONNECTED,
    SystemEventType.BLUETOOTH_DISCONNECTED,
    SystemEventType.HOTSPOT_DISABLED,
    SystemEventType.AIRPLANE_MODE_DISABLED,
    SystemEventType.DND_DISABLED,
    SystemEventType.BATTERY_SAVER_DISABLED,
    SystemEventType.NFC_DISABLED,
    SystemEventType.LOCATION_DISABLED,
    SystemEventType.FLASHLIGHT_DISABLED,
    SystemEventType.DATA_SAVER_DISABLED,
    SystemEventType.AUTO_ROTATE_DISABLED,
)

/**
 * Owns the single overlay window and drives it from the [IslandEventBus]. Created and
 * destroyed by the accessibility service, whose context is required to add a
 * TYPE_ACCESSIBILITY_OVERLAY window without the SYSTEM_ALERT_WINDOW permission.
 *
 * The window is a fixed, full-width band (its height only changes when the layout config
 * changes). The island's size, position and corners are animated inside it by Compose, so
 * expand/collapse never resizes the window per frame — that was the source of the jank. The
 * window is made non-touchable while nothing is showing so it doesn't block the screen.
 *
 * So the fixed window doesn't swallow touches around the island (e.g. the notification-shade
 * pull), a touchable region tracking just the pill's rectangle is installed on the window (see
 * [installTouchableRegion]); everything outside it falls through to the app behind. Crucially this
 * only marks which pixels are touchable — it never resizes the window — so the animation stays
 * smooth. It relies on a semi-private API and degrades gracefully (window stays fully touchable)
 * where that isn't available.
 */
class IslandOverlayController(private val context: Context) {

    private enum class NotificationDisposition {
        RELEASE,
        SETTLE,
        DISCARD,
    }

    private data class ParkedSatelliteEvent(val event: IslandEvent, val deadlineMs: Long?)
    private data class DeferredOverlayEvent(
        val event: IslandEvent,
        val systemEventType: SystemEventType?,
    )

    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private val windowManager = requireNotNull(context.getSystemService<WindowManager>())
    private val keyguardManager = context.getSystemService<KeyguardManager>()
    private val lifecycleOwner = OverlayLifecycleOwner()
    private val resolver = IconResolver(context)
    private val iconPreferences = IconPreferences(context)
    private val layoutPreferences = LayoutPreferences(context)
    private val behaviourPreferences = BehaviourPreferences(context)
    private val appearancePreferences = AppearancePreferences(context)
    private val eventPreferences = EventPreferences(context)
    private val dynamicTilePreferences = DynamicTilePreferences(context)
    private val torchTilePreferences = TorchTilePreferences(context)
    private val downloadTilePreferences = DownloadTilePreferences(context)
    private val musicTilePreferences = MusicTilePreferences(context)
    private val phoneTilePreferences = PhoneTilePreferences(context)
    private val timerTilePreferences = TimerTilePreferences(context)
    private val assistantTilePreferences = AssistantTilePreferences(context)
    private val assistantIntegrationPreferences = AssistantIntegrationPreferences(context)
    private val assistantGenerationClient = AssistantGenerationClient(assistantIntegrationPreferences)
    private val assistantConversation = mutableListOf<AssistantChatTurn>()
    private val assistantSessionPrefs = context.getSharedPreferences("assistant_chat_sessions", Context.MODE_PRIVATE)
    private val assistantSessions = loadAssistantSessions().toMutableList()
    private var activeAssistantSessionId: String? = null
    private val appPreferences = AppPreferences(context)
    private val permissionDotPreferences = PermissionDotPreferences(context)
    private val density = context.resources.displayMetrics.density


    // Full display width, used by the island to size itself as a percentage of the screen. Read from
    // the *current* window metrics so it follows the device between portrait and landscape — recomputed
    // on rotation by [onOrientationChanged]. (maximumWindowMetrics would stay pinned to the natural
    // orientation, leaving the landscape pill and its touchable-region carve-out mis-sized.) The px value
    // is read live by the touchable region; the dp value is a flow so the pill re-sizes on rotation
    // without recreating the ComposeView.
    private var displayWidthPx: Int = computeDisplayWidthPx()
    private val displayWidthDp = MutableStateFlow((displayWidthPx / density).toInt())

    // The orientation the live window geometry was built for, so [onOrientationChanged] only reacts to
    // an actual portrait <-> landscape flip. Also the single source of truth for the current
    // orientation, ready for orientation-specific layout settings later.
    private var currentOrientation: Int = context.resources.configuration.orientation
    private val orientationState = MutableStateFlow(currentOrientation)

    private val displayHeightPx: Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.maximumWindowMetrics.bounds.height()
        } else {
            @Suppress("DEPRECATION")
            context.resources.displayMetrics.heightPixels
        }
    private val displayHeightDp: Int = (displayHeightPx / density).toInt()

    private val currentEvent = MutableStateFlow<IslandEvent?>(null)
    // Matches the assistant panel's measured Compose height so the overlay window and touch region
    // never extend to the configured maximum when the actual chat is shorter.
    private var assistantContentHeightEventId: Long? = null
    private var assistantContentHeightDp: Int = 0
    private var callContentHeightEventId: Long? = null
    private var callContentHeightDp: Int = 0

    // One visible satellite plus a queue for other active persistent tiles.
    private val satelliteEvent = MutableStateFlow<IslandEvent?>(null)
    private val previewSatelliteEvent = MutableStateFlow<IslandEvent?>(null)
    private var previewBubbleJob: Job? = null
    private var previewAnimationJob: Job? = null
    private val waitingSatelliteEvents = mutableListOf<ParkedSatelliteEvent>()
    // Interrupting notifications/system events wait here while a persistent tile is expanded.
    // They are shown after the user finishes interacting, rather than replacing the expanded tile.
    private val deferredExpandedEvents = mutableListOf<DeferredOverlayEvent>()
    private var satelliteDismissJob: Job? = null
    private var currentDeadlineMs: Long? = null
    private var satelliteDeadlineMs: Long? = null
    private var restoreSlotsOnCollapse = false

    private val layoutState = MutableStateFlow(IslandLayout.DEFAULT)
    private val forcedExpanded = MutableStateFlow<Boolean?>(null)
    private val cameraHoleQuickActions = MutableStateFlow(false)
    private val behaviourState = MutableStateFlow(BehaviourSettings())
    private val appearanceState = MutableStateFlow(AppearanceSettings())
    private var customIcons: Map<SystemEventType, IconSource> = emptyMap()
    private var eventEnabled: Map<SystemEventType, Boolean> = emptyMap()
    private var eventDurations: Map<SystemEventType, Int> = emptyMap()
    private var eventAnimatedIcons: Map<SystemEventType, Boolean> = emptyMap()
    private var eventAnimatedIconLoops: Map<SystemEventType, Boolean> = emptyMap()
    private var eventColors: Map<SystemEventType, CutoutColor> = emptyMap()

    // The system event currently on the pill, so its auto-dismiss uses that event's own duration
    // override (null while a notification or live tile is showing → the global normal duration).
    private var currentSystemEventType: SystemEventType? = null
    private var eventDynamicColor: Boolean = false
    private var eventDynamicColorRole: DynamicRole = DynamicRole.PRIMARY
    private var eventDynamicColorOpacity: Float = 1f
    private var tileEnabled: Map<DynamicTile, Boolean> = emptyMap()

    // Packages the user muted on the Apps screen: nothing they post reaches the cutout.
    private var disabledApps: Set<String> = emptySet()

    // Packages allowed on the cutout but never allowed to expand it on their own.
    private var normalOnlyApps: Set<String> = emptySet()
    private var musicSettings: MusicTileSettings = MusicTileSettings()
    private var phoneSettings: PhoneTileSettings = PhoneTileSettings()
    private var timerSettings: TimerTileSettings = TimerTileSettings()
    private var downloadSettings: DownloadTileSettings = DownloadTileSettings()
    private var assistantSettings: AssistantTileSettings = AssistantTileSettings()
    private var previewPinned = false
    // Preserve the real overlay slots while a settings preview temporarily owns the island.
    private var eventBeforePreview: IslandEvent? = null
    private var satelliteBeforePreview: IslandEvent? = null
    private var systemEventTypeBeforePreview: SystemEventType? = null
    private var deadlineBeforePreviewMs: Long? = null
    private var satelliteDeadlineBeforePreviewMs: Long? = null
    private var previewExpanded = false
    private var previewCategory = IslandPreviewCategory.APPEARANCE
    private var previewContent = IslandPreviewContent("Preview", "Settings preview")
    private var previewSystemEventType: SystemEventType? = null
    private var expanded = false

    // True while a media session is actively playing; keeps the music cutout pinned up (no
    // auto-dismiss) for as long as playback lasts.
    private var musicPlaying = false

    // The last resolved music event, so the pill can return after a notification/system event that
    // briefly took over the cutout while playback carried on.
    private var lastMusicEvent: IslandEvent? = null

    // The package of the app currently in the foreground, from the accessibility service. Drives the
    // "Visible in player app" option: when off, the music cutout hides while this matches the player.
    private var foregroundPackage: String? = null

    // True while the music cutout is being held hidden because the playing app is in the foreground
    // and "Visible in player app" is off, so it can be brought back when the user leaves that app.
    private var playerAppHidden = false

    // True while the phone cutout is being held hidden because the phone app is full screen in the
    // foreground, so it can be brought back when the user leaves the phone app.
    private var phoneAppHidden = false

    // True while a phone call is present; keeps the call cutout pinned up (no auto-dismiss) for the
    // whole call, and — like [lastMusicEvent] — lets the pill return after an interruption.
    private var callActive = false
    private var lastCallEvent: IslandEvent? = null

    // True while a countdown timer is running; keeps the timer cutout pinned up (no auto-dismiss) for
    // the whole countdown, and — like [lastCallEvent] — lets the pill return after an interruption.
    private var timerActive = false
    private var lastTimerEvent: IslandEvent? = null
    private var downloadActive = false
    private var lastDownloadEvent: IslandEvent? = null
    private var assistantActive = false
    private var lastAssistantEvent: IslandEvent? = null
    private var lastTorchEvent: IslandEvent? = null
    private var torchTileSettings = TorchTileSettings()
    private var torchTimeoutJob: Job? = null

    // Settings preview presentation is centralised in PreviewRenderer. Notification-related
    // settings use a real notification-shaped event so icon mode, stroke, app header, timestamp,
    // long text and action chips all pass through the same production composables as real posts.
    private fun previewEventOrNull(): IslandEvent? {
        if (previewCategory == IslandPreviewCategory.EMPTY_STATE) return null
        if (previewCategory == IslandPreviewCategory.EVENT_DETAIL && previewSystemEventType != null) {
            return resolver.resolve(
                CutoutSignal.System(previewSystemEventType!!),
                customIcons,
                musicSettings,
                phoneSettings,
                timerSettings,
                assistantSettings,
                eventDynamicColor,
                eventDynamicColorRole,
                eventDynamicColorOpacity,
                eventAnimatedIcons,
                eventAnimatedIconLoops,
                eventColors,
                appearanceState.value.preferDynamicIconColor,
                behaviourState.value.notificationIconMode,
                behaviourState.value.notificationIconShape,
            )
        }

        if (previewCategory in setOf(
                IslandPreviewCategory.NOTIFICATION_CONTENT,
                IslandPreviewCategory.ACTION_BUTTONS,
                IslandPreviewCategory.CAMERA_RING,
            )
        ) {
            val previewKey = "expressive-island-settings-preview-${previewCategory.name.lowercase()}"
            val signal = CutoutSignal.Notification(
                packageName = context.packageName,
                title = previewContent.label,
                text = previewContent.detail,
                postTimeMs = System.currentTimeMillis() - 42_000L,
                key = previewKey,
            )
            val resolved = resolver.resolve(
                signal,
                customIcons,
                musicSettings,
                phoneSettings,
                timerSettings,
                assistantSettings,
                eventDynamicColor,
                eventDynamicColorRole,
                eventDynamicColorOpacity,
                eventAnimatedIcons,
                eventAnimatedIconLoops,
                eventColors,
                appearanceState.value.preferDynamicIconColor,
                behaviourState.value.notificationIconMode,
                behaviourState.value.notificationIconShape,
            )
            val demoActions = if (previewCategory == IslandPreviewCategory.ACTION_BUTTONS) {
                PreviewRenderer.createEvent(
                    context,
                    IslandPreviewCategory.ACTION_BUTTONS,
                    previewContent,
                ).actions
            } else {
                emptyList()
            }
            return resolved.copy(
                id = -1L,
                notificationKey = previewKey,
                notificationIconStrokeEnabled = behaviourState.value.notificationIconStrokeEnabled,
                notificationIconStrokeColor = behaviourState.value.notificationIconStrokeColor,
                actions = demoActions,
                progressData = if (previewCategory == IslandPreviewCategory.CAMERA_RING) {
                    com.vikram.expressiveisland.service.ProgressData(
                        max = 100,
                        current = 64,
                        isIndeterminate = false,
                        title = "Downloading update",
                    )
                } else null,
            )
        }

        return PreviewRenderer.createEvent(
            context = context,
            category = previewCategory,
            content = previewContent,
            musicSettings = musicSettings,
            phoneSettings = phoneSettings,
            timerSettings = timerSettings,
            downloadSettings = downloadSettings,
        )
    }

    /** A secondary sample drives the real split-island bubble and camera activity ring. */
    private fun refreshPreviewSatellite() {
        previewBubbleJob?.cancel()
        previewBubbleJob = null
        val shouldShow = previewPinned &&
            behaviourState.value.splitIslandEnabled &&
            (previewCategory == IslandPreviewCategory.CAMERA_RING ||
                previewCategory == IslandPreviewCategory.BEHAVIOUR)
        if (!shouldShow) {
            previewSatelliteEvent.value = null
            return
        }

        previewSatelliteEvent.value = PreviewRenderer.createEvent(
            context = context,
            category = IslandPreviewCategory.DYNAMIC_TILES,
            content = IslandPreviewContent("Background task", "Running in background"),
        ).copy(id = -2L)

        // The split-island toggle is demonstrated as a short arrival preview. Camera Ring keeps
        // the sample bubble mounted while that tab is open so its ring settings remain visible.
        if (previewCategory == IslandPreviewCategory.BEHAVIOUR) {
            previewBubbleJob = scope.launch {
                delay(2_600L)
                if (previewPinned && previewCategory == IslandPreviewCategory.BEHAVIOUR &&
                    behaviourState.value.splitIslandEnabled
                ) {
                    previewSatelliteEvent.value = null
                }
            }
        }
    }

    /** Replay the real collapse/expand transition after a motion setting changes. */
    private fun replayAnimationPreview() {
        if (!previewPinned || previewCategory != IslandPreviewCategory.ANIMATION || !previewExpanded) return
        previewAnimationJob?.cancel()
        previewAnimationJob = scope.launch {
            forcedExpanded.value = false
            expanded = false
            syncWindowSize()
            delay(180L)
            if (previewPinned && previewCategory == IslandPreviewCategory.ANIMATION && previewExpanded) {
                currentEvent.value = previewEventOrNull()
                expanded = true
                forcedExpanded.value = true
                syncWindowSize()
            }
        }
    }

    /** Rebuilds the pinned sample whenever the tile settings backing it change. */
    private fun refreshPinnedPreview() {
        if (!previewPinned) return
        currentEvent.value = previewEventOrNull()
        syncWindowSize()
    }

    private var composeView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var dismissJob: Job? = null
    private var windowResizeJob: Job? = null

    // Tracks a downward swipe that starts on the visible overlay. On some OEM builds a
    // touchable TYPE_ACCESSIBILITY_OVERLAY can prevent SystemUI from receiving the top-edge
    // notification-shade gesture. In that case we invoke the accessibility global action instead.
    private var touchDownY = 0f
    private var touchDownTime = 0L
    private var shadeSwipeTriggered = false

    // The installed OnComputeInternalInsetsListener (a reflection Proxy), kept so it can be removed.
    private var insetsListener: Any? = null

    // True while the window has been torn down because "hide on lockscreen" or "hide in landscape" is active.
    // Guards signal handling and drives whether the window currently exists.
    private var overlayHidden = false
    private var savedEventBeforeHide: IslandEvent? = null

    // Re-evaluate lock visibility whenever the screen or lock state changes. All are protected
    // system broadcasts.
    private val lockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = applyLockVisibility()
    }

    private val collapseRequest = MutableStateFlow(0)
    private val notificationTextExpanded = MutableStateFlow(false)
    private val notificationTextExtraHeightDp = MutableStateFlow(0)

    private var permissionDotsEnabled = false
    private var permissionDotPosition = PermissionDotPosition.RIGHT
    private var permissionDotColors = PermissionDotColors()
    private var permissionDotVertical = false
    private var permissionUsage = PermissionUsage()

    fun start() {
        lifecycleOwner.onCreate()
        addOverlay()
        registerLockReceiver()
        observeIconPreferences()
        observeLayout()
        observeBehaviour()
        observeAppearance()
        observeEventPreferences()
        observeEventDurations()
        observeEventAnimatedIcons()
        observeEventColors()
        observeEventDynamicColor()
        observeEventDynamicColorRole()
        observeEventDynamicColorOpacity()
        observeTilePreferences()
        observeTorchState()
        observeTorchTileSettings()
        observeAppPreferences()
        observePermissionDotSettings()
        observeMusicSettings()
        observePhoneSettings()
        observeTimerSettings()
        observeDownloadSettings()
        observeAssistantSettings()
        observeNowPlaying()
        observeForegroundApp()
        observeOnCall()
        observeRunningTimer()
        observePreviewPin()
        observeSignals()
        observeVisibility()
    }

    fun stop() {
        satelliteDismissJob?.cancel()
        dismissJob?.cancel()
        windowResizeJob?.cancel()
        previewBubbleJob?.cancel()
        previewBubbleJob = null
        previewAnimationJob?.cancel()
        previewAnimationJob = null
        runCatching { context.unregisterReceiver(lockReceiver) }
        removeOverlay()
        lifecycleOwner.onDestroy()
        scope.cancel()
    }

    private fun observePermissionDotSettings() {
        scope.launch {
            permissionDotPreferences.enabled.collect {
                permissionDotsEnabled = it
                syncWindowSize()
            }
        }

        scope.launch {
            permissionDotPreferences.position.collect {
                permissionDotPosition = it
                syncWindowSize()
            }
        }

        scope.launch {
            permissionDotPreferences.colors.collect {
                permissionDotColors = it
            }
        }

        scope.launch {
            permissionDotPreferences.vertical.collect {
                permissionDotVertical = it
                syncWindowSize()
            }
        }

        scope.launch {
            PermissionUsageMonitor.usage
                .collect {
                    permissionUsage = it
                    syncWindowSize()
                }
        }
    }

    private fun registerLockReceiver() {
        ContextCompat.registerReceiver(
            context,
            lockReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            },
            ContextCompat.RECEIVER_EXPORTED,
        )
    }

    /**
     * Enforce "hide on lockscreen" and "hide in landscape" by fully adding or removing the overlay window.
     * Tearing the window down — rather than just hiding it — means nothing is composed or drawn while
     * locked or in landscape, and gesture areas stay completely unblocked.
     */
    private fun applyLockVisibility() {
        val shouldHideLock = behaviourState.value.hideOnLockscreen &&
                keyguardManager?.isKeyguardLocked == true
        val isLandscapeHidden =
            behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.HIDDEN ||
                    behaviourState.value.hideInLandscape
        val shouldHideLandscape = isLandscapeHidden &&
                currentOrientation == Configuration.ORIENTATION_LANDSCAPE
        val shouldHide = shouldHideLock || shouldHideLandscape

        when {
            shouldHide && !overlayHidden -> {
                overlayHidden = true
                dismissJob?.cancel()
                windowResizeJob?.cancel()
                if (currentEvent.value != null) {
                    savedEventBeforeHide = currentEvent.value
                }
                currentEvent.value = null
                removeOverlay()
            }

            !shouldHide && overlayHidden -> {
                overlayHidden = false
                addOverlay()
                // Foreground-app changes and music settings updates are intentionally ignored
                // while the overlay window is detached. Re-evaluate both app-specific hide
                // policies before restoring a live tile, otherwise a stale hidden flag can
                // leave the island empty until the next accessibility event.
                applyPlayerAppVisibility()
                applyPhoneAppVisibility()
                syncWindowSize()
                restoreActiveState()
            }
        }
    }

    private fun restoreActiveState() {
        // The preview can outlive a settings toggle. Never resurrect a live tile while the
        // master switch is off, and validate each cached tile against its current enable state.
        if (!behaviourState.value.cutoutEnabled) {
            currentEvent.value = null
            clearSatellite()
            syncWindowSize()
            return
        }
        when {
            previewPinned -> {
                dismissJob?.cancel()
                forcedExpanded.value = previewExpanded
                expanded = previewExpanded
                currentEvent.value = previewEventOrNull()
            }

            callActive && lastCallEvent != null && isPersistentTileActive(lastCallEvent!!) -> {
                dismissJob?.cancel()
                expanded = false
                currentEvent.value = lastCallEvent
            }

            musicPlaying && lastMusicEvent != null && isPersistentTileActive(lastMusicEvent!!) && !playerAppHidden -> {
                dismissJob?.cancel()
                currentEvent.value = lastMusicEvent
            }

            timerActive && lastTimerEvent != null && isPersistentTileActive(lastTimerEvent!!) -> {
                dismissJob?.cancel()
                currentEvent.value = lastTimerEvent
            }

            downloadActive && lastDownloadEvent != null && isPersistentTileActive(lastDownloadEvent!!) -> {
                dismissJob?.cancel()
                currentEvent.value = lastDownloadEvent
            }

            lastTorchEvent != null && isPersistentTileActive(lastTorchEvent!!) -> {
                dismissJob?.cancel()
                currentSystemEventType = null
                expanded = false
                currentEvent.value = lastTorchEvent
            }

            savedEventBeforeHide != null -> {
                val saved = savedEventBeforeHide
                savedEventBeforeHide = null
                if (saved != null &&
                    (!isPersistentTileEvent(saved) || isPersistentTileActive(saved))
                ) {
                    dismissJob?.cancel()
                    currentEvent.value = saved
                    scheduleDismiss()
                }
            }
        }
    }

    /**
     * Settings previews temporarily replace the visible event, but must never consume it.
     * Restore still-running live tiles first, then the previous notification/system event if its
     * original timeout has not elapsed. A preview-only event is never eligible for restoration.
     */
    private fun restorePreviewState() {
        val previousEvent = eventBeforePreview
        val previousSatellite = satelliteBeforePreview
        val previousDeadline = deadlineBeforePreviewMs
        val previousSatelliteDeadline = satelliteDeadlineBeforePreviewMs
        val previousSystemType = systemEventTypeBeforePreview

        currentDeadlineMs = null
        restoreActiveState()

        if (behaviourState.value.cutoutEnabled && currentEvent.value == null && previousEvent != null &&
            (!isPersistentTileEvent(previousEvent) || isPersistentTileActive(previousEvent)) &&
            (previousDeadline == null || previousDeadline > System.currentTimeMillis())
        ) {
            currentSystemEventType = previousSystemType
            expanded = false
            forcedExpanded.value = null
            currentEvent.value = previousEvent.copy(initiallyExpanded = false)
            scheduleDismiss(previousDeadline)
        }

        if (behaviourState.value.cutoutEnabled && satelliteEvent.value == null && previousSatellite != null &&
            (!isPersistentTileEvent(previousSatellite) || isPersistentTileActive(previousSatellite)) &&
            (previousSatelliteDeadline == null || previousSatelliteDeadline > System.currentTimeMillis())
        ) {
            satelliteEvent.value = previousSatellite.copy(initiallyExpanded = false)
            satelliteDeadlineMs = previousSatelliteDeadline
            if (previousSatelliteDeadline != null) {
                armSatelliteDeadline(satelliteEvent.value!!, previousSatelliteDeadline)
            }
        }

        eventBeforePreview = null
        satelliteBeforePreview = null
        systemEventTypeBeforePreview = null
        deadlineBeforePreviewMs = null
        satelliteDeadlineBeforePreviewMs = null
        syncWindowSize()
    }

    /** The current window width in px, following the device's live orientation. */
    private fun computeDisplayWidthPx(): Int {
        val (width, height) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            @Suppress("DEPRECATION")
            val metrics = context.resources.displayMetrics
            metrics.widthPixels to metrics.heightPixels
        }
        // In landscape mode, size relative to portrait width so the pill remains reasonably sized
        // and leaves ample space on either side of the top edge for the notification shade pull.
        return if (currentOrientation == Configuration.ORIENTATION_LANDSCAPE) {
            minOf(width, height)
        } else {
            width
        }
    }

    /**
     * React to a device rotation. The pill sizes itself as a percentage of the screen width, so on a
     * portrait <-> landscape flip both the pill and the window that hugs it ([syncWindowSize]) must be
     * recomputed for the new width — otherwise the landscape window is sized for portrait and the band
     * ends up covering the shade-pull area. Recompute the width, let the pill re-size via [displayWidthDp],
     * and re-hug the window; the window is updated in place, never torn down (re-adding it leaves the
     * overlay fully touchable).
     *
     * Gated on an actual portrait <-> landscape flip via [currentOrientation]; other configuration
     * changes (font scale, night mode, …) are ignored. This is the hook for orientation-specific layout
     * settings later — [currentOrientation] is the single place the live orientation is tracked.
     */
    fun onOrientationChanged(orientation: Int) {
        if (orientation == currentOrientation) return
        if (orientation == Configuration.ORIENTATION_LANDSCAPE) {
            satelliteEvent.value?.let { if (isPersistentTileEvent(it) && isPersistentTileActive(it)) enqueueWaitingSatellite(it, satelliteDeadlineMs) }
            clearSatellite()
        }
        currentOrientation = orientation
        orientationState.value = orientation
        displayWidthPx = computeDisplayWidthPx()
        displayWidthDp.value = (displayWidthPx / density).toInt()
        applyLockVisibility()
        if (overlayHidden) return
        if (orientation != Configuration.ORIENTATION_LANDSCAPE) {
            pruneSatellite()
            promoteNextWaitingToSatellite()
        }
        syncWindowSize()
    }

    private fun addOverlay() {
        val view = ComposeView(context).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        touchDownY = event.rawY
                        touchDownTime = SystemClock.uptimeMillis()
                        shadeSwipeTriggered = false
                        false
                    }

                    MotionEvent.ACTION_MOVE -> {
                        val dy = event.rawY - touchDownY
                        val elapsed = SystemClock.uptimeMillis() - touchDownTime
                        // Swipe-up collapse belongs to DynamicIsland/Compose so the shell
                        // can finish its morph before this controller shrinks the overlay window.
                        // This listener only handles the notification-shade pull gesture.
                        if (!shadeSwipeTriggered &&
                            dy >= SHADE_SWIPE_DISTANCE_DP * density &&
                            elapsed <= SHADE_SWIPE_MAX_TIME_MS
                        ) {
                            shadeSwipeTriggered = openNotificationShade()
                        }
                        shadeSwipeTriggered
                    }

                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        val handled = shadeSwipeTriggered
                        shadeSwipeTriggered = false
                        handled
                    }

                    MotionEvent.ACTION_OUTSIDE -> {
                        val callSurface = currentEvent.value?.call != null
                        if (expanded && !previewPinned && notificationTextExpanded.value) {
                            notificationTextExpanded.value = false
                            notificationTextExtraHeightDp.value = 0
                            syncWindowSize()
                            true
                        } else if (expanded && callSurface && phoneSettings.collapseOnOutsideTouch) {
                            // Request a Compose state transition. Never shrink the overlay here:
                            // onExpandedChanged keeps the larger window until the morph completes.
                            collapseRequest.value++
                            true
                        } else if (previewPinned) {
                            false
                        } else if (expanded && !callSurface) {
                            collapseRequest.value++
                            true
                        } else {
                            false
                        }
                    }

                    else -> shadeSwipeTriggered
                }
            }
            setContent {
                val event by currentEvent.collectAsStateWithLifecycle()
                val satellite by satelliteEvent.collectAsStateWithLifecycle()
                val previewSatellite by previewSatelliteEvent.collectAsStateWithLifecycle()
                val previewActive by IslandPreviewBus.active.collectAsStateWithLifecycle()
                val displayedSatellite = if (previewActive) previewSatellite else satellite
                val layout by layoutState.collectAsStateWithLifecycle()
                val forced by forcedExpanded.collectAsStateWithLifecycle()
                val behaviour by behaviourState.collectAsStateWithLifecycle()
                val appearance by appearanceState.collectAsStateWithLifecycle()
                val widthDp by displayWidthDp.collectAsStateWithLifecycle()
                val orientation by orientationState.collectAsStateWithLifecycle()
                val collapseRequestValue by collapseRequest.collectAsStateWithLifecycle()
                val notificationTextExpandedValue by notificationTextExpanded.collectAsStateWithLifecycle()
                val notificationTextExtraHeightValue by notificationTextExtraHeightDp.collectAsStateWithLifecycle()
                val cameraHoleQuickActionsValue by cameraHoleQuickActions.collectAsStateWithLifecycle()
                val isNoExpandLandscape = orientation == Configuration.ORIENTATION_LANDSCAPE &&
                        (behaviour.horizontalCutoutMode == HorizontalCutoutMode.NORMAL_ONLY ||
                                behaviour.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA)
                val effectiveForced = if (isNoExpandLandscape) false else forced
                val isStickToCamera = orientation == Configuration.ORIENTATION_LANDSCAPE &&
                        behaviour.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA
                val rot270 = isRotation270()

                ExpressiveIslandTheme {
                    DynamicIsland(
                        event = event,
                        systemEventType = currentSystemEventType,
                        collapsed = layout.collapsed,
                        expanded = layout.expanded,
                        displayWidthDp = widthDp,
                        forcedExpanded = effectiveForced,
                        isStickToCamera = isStickToCamera,
                        isRotation270 = rot270,
                        offsetYDp = layout.collapsed.offsetYDp,
                        animationStyle = behaviour.animationStyle,
                        animationSpeed = behaviour.animationSpeed,
                        animationBounce = behaviour.animationBounce,
                        animationDurationMs = behaviour.animationDurationMs,
                        autoCollapse = when {
                            cameraHoleQuickActionsValue && !behaviour.showsWhenEmpty -> true
                            event?.assistant?.interactivePanel == true -> assistantSettings.activationMode == com.vikram.expressiveisland.data.AssistantActivationMode.MANUAL && assistantSettings.manualAutoShrinkEnabled
                            event?.assistant != null -> true
                            else -> behaviour.expandedAutoCollapse
                        },
                        autoCollapseMs = when {
                            event?.assistant?.interactivePanel == true &&
                                assistantSettings.activationMode == com.vikram.expressiveisland.data.AssistantActivationMode.MANUAL ->
                                assistantSettings.manualExpandedToPillTimeoutSeconds * 1_000L
                            event?.assistant != null ->
                                assistantSettings.expandedTimeoutSeconds * 1_000L
                            else -> behaviour.expandedCollapseSeconds * 1_000L
                        },
                        appearance = appearance,
                        showActions = behaviour.showActionButtons,
                        shrinkOnSwipeUp = behaviour.shrinkOnSwipeUp,
                        swipeToDismiss = behaviour.swipeToDismiss,
                        swipeDismissDirection = behaviour.swipeDismissDirection,
                        swipeDismissTarget = behaviour.swipeDismissTarget,
                        showsWhenEmpty = behaviour.showsWhenEmpty && behaviour.cutoutEnabled,
                        assistantTapEnabled = false,
                        onAssistantTap = ::openAssistantPanel,
                        onAssistantPrompt = ::submitAssistantPrompt,
                        onNewAssistantChat = ::startNewAssistantChat,
                        onSelectAssistantChat = ::restoreAssistantSession,
                        cameraHoleTapEnabled = (behaviour.cameraHoleTapEnabled || !behaviour.showsWhenEmpty) &&
                                behaviour.cutoutEnabled &&
                                !behaviour.showsWhenEmpty &&
                                !previewPinned &&
                                !overlayHidden &&
                                event == null &&
                                satelliteEvent.value == null,
                        cameraHoleTapHaptics = behaviour.cameraHoleTapHaptics,
                        cameraHoleQuickActions = cameraHoleQuickActionsValue,
                        onCameraHoleQuickActionsDismiss = { cameraHoleQuickActions.value = false },
                        onCameraHoleTap = {
                            if (!behaviour.showsWhenEmpty) {
                                when (behaviour.showsWhenEmptyClickAction) {
                                    EmptyClickAction.NONE -> Unit
                                    EmptyClickAction.OPEN_APP -> onEmptyClick()
                                    EmptyClickAction.OPEN_CENTER -> cameraHoleQuickActions.value = true
                                    EmptyClickAction.CIRCLE_TO_SEARCH -> com.vikram.expressiveisland.overlay.CircleToSearchLauncher.trigger(context)
                                    EmptyClickAction.SCREENSHOT -> CenterShortcutExecutor.execute(
                                        CenterShortcut.Global(GlobalAction.SCREENSHOT), context,
                                    )
                                }
                            } else {
                                val action = when {
                                    behaviour.cameraHoleAssistantEnabled -> com.vikram.expressiveisland.data.CameraHoleTapAction.APP_ASSISTANT
                                    assistantSettings.tapToOpenAssistant -> com.vikram.expressiveisland.data.CameraHoleTapAction.QUICK_ACTIONS
                                    else -> behaviour.cameraHoleTapAction
                                }
                                when (action) {
                                    com.vikram.expressiveisland.data.CameraHoleTapAction.QUICK_ACTIONS -> cameraHoleQuickActions.value = true
                                    com.vikram.expressiveisland.data.CameraHoleTapAction.ASSISTANT -> CenterShortcutExecutor.execute(CenterShortcut.Assistant, context)
                                    com.vikram.expressiveisland.data.CameraHoleTapAction.APP_ASSISTANT -> openAssistantPanel()
                                    else -> CenterShortcutExecutor.executeCameraHoleAction(action, context)
                                }
                            }
                        },
                        emptyIcon = behaviour.showsWhenEmptyIcon.takeIf {
                            behaviour.persistentPillLeftWidget in setOf(PillWidgetType.ICON, PillWidgetType.ANIMATED_ICON) ||
                                behaviour.persistentPillRightWidget in setOf(PillWidgetType.ICON, PillWidgetType.ANIMATED_ICON)
                        },
                        emptyIconColor = behaviour.showsWhenEmptyIconColor,
                        persistentPillLeftWidget = behaviour.persistentPillLeftWidget,
                        persistentPillRightWidget = behaviour.persistentPillRightWidget,
                        persistentPillSpeedFormat = behaviour.networkSpeedFormat,
                        persistentPillLeftPosition = behaviour.persistentPillLeftPosition,
                        persistentPillRightPosition = behaviour.persistentPillRightPosition,
                        persistentPillBatteryStyle = behaviour.persistentPillBatteryStyle,
                        persistentPillClockFormat = behaviour.persistentPillClockFormat,
                        emptyOpensCenter = cameraHoleQuickActionsValue ||
                                behaviour.showsWhenEmptyClickAction == EmptyClickAction.OPEN_CENTER,
                        centerShortcuts = behaviour.centerShortcuts,
                        centerShowLabels = behaviour.centerShowLabels,
                        centerFillContainers = behaviour.centerFillContainers,
                        centerThemedIcons = behaviour.centerThemedIcons,

                        actionButtonAnimation = behaviour.actionButtonAnimation,
                        vibrateOnTap = behaviour.vibrateOnTap,

                        hapticsOnPop = behaviour.hapticsOnPop,

                        permissionDotsEnabled = permissionDotsEnabled,
                        permissionUsage = permissionUsage,
                        permissionDotPosition = permissionDotPosition,
                        permissionDotColors = permissionDotColors,
                        permissionDotsVertical = permissionDotVertical,

                        satellite = displayedSatellite,
                        satellitePosition = behaviour.satellitePosition,
                        onSatelliteClick = {
                            if (!previewActive) onSatellitePromote()
                        },

                        onEmptyClick = ::onEmptyClick,
                        onEmptyDoubleClick = ::onEmptyDoubleClick,
                        onEmptyLongClick = ::onEmptyLongClick,
                        onCenterShortcut = ::onCenterShortcut,
                        collapseRequest = collapseRequestValue,
                        notificationTextExpanded = notificationTextExpandedValue,
                        notificationTextExtraHeightDp = notificationTextExtraHeightValue,
                        onNotificationTextExpandedChange = { isExpanded, extraHeightDp ->
                            notificationTextExpanded.value = isExpanded
                            notificationTextExtraHeightDp.value = if (isExpanded) extraHeightDp.coerceAtLeast(0) else 0
                            syncWindowSize()
                        },
                        onExpandedChange = ::onExpandedChanged,
                        onAssistantContentHeightChanged = { eventId, heightDp ->
                            val isNewEvent = assistantContentHeightEventId != eventId
                            // The overlay's own resize can make Compose report a smaller, clipped
                            // viewport. Keep the largest real measurement for this event so the
                            // window cannot enter a shrink-feedback loop.
                            if (isNewEvent || heightDp > assistantContentHeightDp) {
                                assistantContentHeightEventId = eventId
                                assistantContentHeightDp = heightDp
                                if (expanded && currentEvent.value?.id == eventId) syncWindowSize()
                            }
                        },
                        onCallContentHeightChanged = { eventId, heightDp ->
                            if (heightDp > 0 &&
                                (callContentHeightEventId != eventId || callContentHeightDp != heightDp)
                            ) {
                                callContentHeightEventId = eventId
                                callContentHeightDp = heightDp
                                if (expanded && currentEvent.value?.id == eventId) syncWindowSize()
                            }
                        },
                        onActivate = ::onActivate,
                        onAction = ::onAction,
                        onReply = ::onReply,
                        onReplyActiveChange = ::onReplyActive,
                        onDismiss = ::onDismiss,
                    )
                }
            }
        }
        val params = buildLayoutParams()
        windowManager.addView(view, params)
        composeView = view
        layoutParams = params
        installTouchableRegion(view)
    }

    /**
     * Opens the real Android notification shade through the accessibility service. This is a
     * fallback for devices where a touchable accessibility overlay prevents SystemUI from owning
     * the initial top-edge drag.
     */
    private fun openNotificationShade(): Boolean {
        val service = context as? AccessibilityService ?: return false
        return runCatching {
            service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
        }.onFailure {
            Log.w(TAG, "Failed to open notification shade", it)
        }.getOrDefault(false)
    }

    private fun removeOverlay() {
        composeView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
            // ComposeView owns a composition (and its remembered objects) independently of the
            // WindowManager attachment. Dispose it explicitly whenever the overlay is detached.
            runCatching { view.disposeComposition() }
        }
        composeView = null
        layoutParams = null
        insetsListener = null
    }

    private fun observeIconPreferences() = scope.launch {
        iconPreferences.customIcons.collect {
            customIcons = it
            refreshPinnedPreview()
        }
    }

    private fun observeBehaviour() = scope.launch {
        var previousShowsWhenEmpty: Boolean? = null
        behaviourPreferences.settings.collect {
            if (previousShowsWhenEmpty == true && !it.showsWhenEmpty) {
                cameraHoleQuickActions.value = false
            }
            previousShowsWhenEmpty = it.showsWhenEmpty
            behaviourState.value = it
            if (!it.cutoutEnabled && !previewPinned) {
                // Master-off is authoritative for every event source, including already-cached
                // media/call events and events replayed after a preview releases its surface.
                dismissJob?.cancel()
                currentDeadlineMs = null
                forcedExpanded.value = null
                expanded = false
                currentEvent.value = null
                clearSatellite()
                waitingSatelliteEvents.clear()
                deferredExpandedEvents.clear()
                syncWindowSize()
            } else if (it.cutoutEnabled && !previewPinned && currentEvent.value == null) {
                restoreActiveState()
            }
            if (it.cutoutEnabled) syncTorchTile(TorchStateBus.state.value)
            refreshPinnedPreview()
            refreshPreviewSatellite()
            replayAnimationPreview()
            // Toggling "hide on lockscreen" (or first load while already locked) must take effect now.
            applyLockVisibility()
        }
    }

    private fun observeAppearance() = scope.launch {
        appearancePreferences.settings.collect {
            appearanceState.value = it
            refreshPinnedPreview()
            replayAnimationPreview()
            // The action-button height feeds the expanded window's extra room; keep them in step.
            syncWindowSize()
        }
    }

    private fun observeEventPreferences() = scope.launch {
        eventPreferences.enabled.collect { eventEnabled = it; refreshPinnedPreview() }
    }

    private fun observeEventDurations() = scope.launch {
        eventPreferences.durations.collect { eventDurations = it }
    }

    private fun observeEventAnimatedIcons() {
        scope.launch { eventPreferences.animatedIcons.collect { eventAnimatedIcons = it; refreshPinnedPreview() } }
        scope.launch { eventPreferences.animatedIconLoops.collect { eventAnimatedIconLoops = it; refreshPinnedPreview() } }
    }

    private fun observeEventColors() = scope.launch {
        eventPreferences.colors.collect { eventColors = it; refreshPinnedPreview() }
    }

    private fun observeEventDynamicColor() = scope.launch {
        eventPreferences.dynamicColor.collect { eventDynamicColor = it; refreshPinnedPreview() }
    }

    private fun observeEventDynamicColorRole() = scope.launch {
        eventPreferences.dynamicColorRole.collect { eventDynamicColorRole = it; refreshPinnedPreview() }
    }

    private fun observeEventDynamicColorOpacity() = scope.launch {
        eventPreferences.dynamicColorOpacity.collect { eventDynamicColorOpacity = it; refreshPinnedPreview() }
    }

    private fun observeTilePreferences() = scope.launch {
        dynamicTilePreferences.enabled.collect { enabled ->
            tileEnabled = enabled + (DynamicTile.PHONE to phoneSettings.anyCallStateEnabled)
            pruneSatellite()
            handleTileAvailabilityChanged()
            syncTorchTile(TorchStateBus.state.value)
        }
    }

    private fun observeTorchState() = scope.launch {
        TorchStateBus.state.collect { state -> syncTorchTile(state) }
    }

    private fun observeTorchTileSettings() = scope.launch {
        torchTilePreferences.settings.collect { settings ->
            torchTileSettings = settings
            syncTorchTile(TorchStateBus.state.value)
        }
    }

    private fun removeTorchTile() {
        torchTimeoutJob?.cancel()
        torchTimeoutJob = null
        lastTorchEvent = null
        waitingSatelliteEvents.removeAll { it.event.torchTile }
        if (satelliteEvent.value?.torchTile == true) clearSatellite(promoteWaiting = true)
        if (currentEvent.value?.torchTile == true && !previewPinned) {
            dismissJob?.cancel()
            currentDeadlineMs = null
            currentEvent.value = null
            currentSystemEventType = null
            expanded = false
            restoreActiveState()
            syncWindowSize()
        }
    }

    private fun armTorchTimeout(event: IslandEvent) {
        torchTimeoutJob?.cancel()
        val seconds = torchTileSettings.timeoutSeconds
        // Always on is the pinned mode. With it disabled, an active Torch pill is transient.
        if (torchTileSettings.alwaysOn || seconds <= 0) return
        if (currentEvent.value?.torchTile != true && satelliteEvent.value?.torchTile != true) return
        torchTimeoutJob = scope.launch {
            delay(seconds * 1_000L)
            if (lastTorchEvent?.id != event.id) return@launch
            removeTorchTile()
            restoreActiveState()
            syncWindowSize()
        }
    }

    /**
     * The Torch tile represents availability of the control, not whether the flash is currently
     * lit. It therefore remains active in the OFF state and is refreshed in-place as hardware
     * state/strength changes. Existing collapsed-pill rendering is intentionally untouched.
     */
    private fun syncTorchTile(state: com.vikram.expressiveisland.core.TorchState) {
        if (tileEnabled[DynamicTile.TORCH] == false ||
            !behaviourState.value.cutoutEnabled ||
            !state.isOn
        ) {
            removeTorchTile()
            return
        }
        torchTimeoutJob?.cancel()
        torchTimeoutJob = null

        val eventType = if (state.isOn) SystemEventType.FLASHLIGHT_ENABLED else SystemEventType.FLASHLIGHT_DISABLED
        val event = resolver.resolve(
            CutoutSignal.System(eventType),
            customIcons,
            musicSettings,
            phoneSettings,
            timerSettings,
            assistantSettings,
            eventDynamicColor,
            eventDynamicColorRole,
            eventDynamicColorOpacity,
            eventAnimatedIcons,
            eventAnimatedIconLoops,
            eventColors,
            appearanceState.value.preferDynamicIconColor,
            behaviourState.value.notificationIconMode,
            behaviourState.value.notificationIconShape,
            downloadSettings = downloadSettings,
        ).copy(
            id = lastTorchEvent?.id ?: SystemClock.uptimeMillis(),
            label = context.getString(R.string.tile_torch),
            detail = if (state.isOn) "Flashlight is on" else "Flashlight is off",
            initiallyExpanded = false,
            systemEventType = null,
            torchTile = true,
        )
        lastTorchEvent = event

        when {
            currentEvent.value?.torchTile == true -> {
                val updated = event.copy(id = currentEvent.value!!.id)
                currentEvent.value = updated
                armTorchTimeout(updated)
            }
            satelliteEvent.value?.torchTile == true -> {
                val updated = event.copy(id = satelliteEvent.value!!.id)
                satelliteEvent.value = updated
                armTorchTimeout(updated)
            }
            waitingSatelliteEvents.any { it.event.torchTile } -> {
                val index = waitingSatelliteEvents.indexOfFirst { it.event.torchTile }
                waitingSatelliteEvents[index] = waitingSatelliteEvents[index].copy(event = event.copy(id = waitingSatelliteEvents[index].event.id))
            }
            currentEvent.value == null && !previewPinned -> {
                dismissJob?.cancel()
                currentDeadlineMs = null
                currentSystemEventType = null
                expanded = false
                currentEvent.value = event
                armTorchTimeout(event)
                syncWindowSize()
            }
            satelliteEvent.value == null && currentEvent.value?.let { satelliteAllowed(it, event) } == true -> {
                parkInSatellite(event, null)
                armTorchTimeout(event)
                syncWindowSize()
            }
            else -> enqueueWaitingSatellite(event, null)
        }
    }

    private fun handleTileAvailabilityChanged() {
        // A tile can already be visible when its switch is turned off. Signal filtering alone
        // is insufficient because the cached event would otherwise survive a settings change.
        val current = currentEvent.value
        if (!previewPinned && current != null && isPersistentTileEvent(current) &&
            !isPersistentTileActive(current)
        ) {
            dismissJob?.cancel()
            currentDeadlineMs = null
            forcedExpanded.value = null
            expanded = false
            currentEvent.value = null
            syncWindowSize()
            if (behaviourState.value.cutoutEnabled) restoreActiveState()
        } else if (!previewPinned && behaviourState.value.cutoutEnabled && current == null) {
            restoreActiveState()
        }
    }

    private fun observeAppPreferences() {
        scope.launch { appPreferences.disabledPackages.collect { disabledApps = it } }
        scope.launch { appPreferences.normalOnlyPackages.collect { normalOnlyApps = it } }
    }

    private fun observeMusicSettings() = scope.launch {
        musicTilePreferences.settings.collect {
            musicSettings = it
            refreshPinnedPreview()
            // Toggling "Visible in player app" should take effect immediately, even mid-playback.
            applyPlayerAppVisibility()
        }
    }

    private fun observePhoneSettings() = scope.launch {
        phoneTilePreferences.settings.collect {
            phoneSettings = it
            tileEnabled = tileEnabled + (DynamicTile.PHONE to it.anyCallStateEnabled)
            refreshPinnedPreview()
            pruneSatellite()
            handleTileAvailabilityChanged()
        }
    }

    private fun observeTimerSettings() = scope.launch {
        timerTilePreferences.settings.collect {
            timerSettings = it
            refreshPinnedPreview()
        }
    }

    private fun observeDownloadSettings() = scope.launch {
        downloadTilePreferences.settings.collect { settings ->
            downloadSettings = settings
            refreshPinnedPreview()
            val current = currentEvent.value
            if (current?.download != null) {
                val customIcon = (settings.icon as? IconSource.Material)?.let { source ->
                    MaterialIconCatalog.iconFor(source.iconName)?.let(IslandIcon::Vector)
                }
                val appIcon = if (settings.showAppIcon) current.packageName?.let { packageName ->
                    runCatching {
                        IslandIcon.Raster(context.packageManager.getApplicationIcon(packageName).toImageBitmap())
                    }.getOrNull()
                } else null
                val updated = current.copy(
                    icon = appIcon ?: customIcon ?: IslandIcon.Vector(DynamicTile.DOWNLOAD.defaultIcon),
                    iconContainerColor = if (settings.showAppIcon) null else settings.iconContainerColor,
                    download = current.download.copy(
                        showText = settings.showText,
                        showPercentage = settings.showPercentage,
                        showAppIcon = settings.showAppIcon,
                        showProgress = settings.showProgress,
                        immersiveProgress = settings.immersiveProgress,
                        progressStyle = settings.progressStyle,
                        progressColor = settings.progressColor,
                        trackColor = settings.trackColor,
                        showPauseResume = settings.showPauseResume,
                        showCancel = settings.showCancel,
                        pillShowProgress = settings.pillShowProgress,
                        pillImmersiveProgress = settings.pillImmersiveProgress,
                        pillProgressStyle = settings.pillProgressStyle,
                        pillProgressColor = settings.pillProgressColor,
                        pillTrackColor = settings.pillTrackColor,
                        actionButtonColor = settings.actionButtonColor,
                    ),
                )
                currentEvent.value = updated
                lastDownloadEvent = updated
                syncWindowSize()
            }
        }
    }

    private fun observeAssistantSettings() = scope.launch {
        assistantTilePreferences.settings.collect { settings ->
            assistantSettings = settings
            val current = currentEvent.value
            if (current?.assistant != null) {
                val updated = current.copy(
                    iconContainerColor = settings.iconContainerColor,
                    assistant = current.assistant.copy(
                        displayAnswerInCutout = if (current.assistant.interactivePanel) true else settings.displayAnswerInCutout,
                        maxCutoutHeightPercent = settings.maxCutoutHeightPercent,
                        showMicButton = settings.showAssistantMicButton,
                        showPromptInput = settings.showAssistantPromptInput,
                        showSendButton = settings.showAssistantSendButton && settings.showAssistantPromptInput,
                        expandedBackgroundColor = settings.expandedBackgroundColor,
                    ),
                )
                currentEvent.value = updated
                if (lastAssistantEvent?.id == current.id) lastAssistantEvent = updated
                if (current.assistant.interactivePanel && !expanded) {
                    if (settings.activationMode == com.vikram.expressiveisland.data.AssistantActivationMode.MANUAL &&
                        settings.manualAutoHideEnabled
                    ) scheduleDismiss() else dismissJob?.cancel()
                }
                syncWindowSize()
            }
        }
    }

    /**
     * Follow live playback so the music cutout stays up for exactly as long as music plays. While
     * something is playing we hold the (already-shown) music pill open indefinitely; when it pauses
     * or the session ends we hand it back to the normal auto-dismiss timer so it fades out.
     */
    private fun observeNowPlaying() = scope.launch {
        NowPlayingBus.state.collect { now ->
            musicPlaying = now?.isPlaying == true
            pruneSatellite()
            // Once the session ends there's nothing to return to.
            if (now == null) lastMusicEvent = null
            // Playback starting/stopping (or switching apps) can change whether the player is the
            // foreground app, so re-evaluate the "Visible in player app" hide.
            applyPlayerAppVisibility()
            // Only steer the music pill; leave notifications/system events to their own timers.
            if (previewPinned || currentEvent.value?.media == null) return@collect
            if (musicPlaying) dismissJob?.cancel() else scheduleDismiss()
        }
    }

    /**
     * Track the foreground app so the music cutout can hide while the playing app is open (the
     * "Visible in player app" option). The package name arrives from the accessibility service's
     * window-state-changed events; no window content is read.
     */
    private fun observeForegroundApp() = scope.launch {
        ForegroundAppBus.packageName.collect { pkg ->
            foregroundPackage = pkg
            applyPlayerAppVisibility()
            applyPhoneAppVisibility()
        }
    }

    /** True when the app handling the live call is the one in the foreground. */
    private fun phoneAppInForeground(): Boolean {
        val phonePkg = OnCallBus.state.value?.packageName ?: return false
        if (phonePkg == context.packageName) return false
        return foregroundPackage != null && foregroundPackage == phonePkg
    }

    /**
     * The phone cutout should be held hidden right now: a call is active and the phone app is
     * full screen in the foreground.
     */
    private fun shouldHideForPhoneApp(): Boolean =
        callActive && phoneAppInForeground()

    /**
     * Clear the call cutout while the phone app is in the foreground full screen; when the user
     * leaves that app while a call is still running, bring the call cutout back.
     */
    private fun applyPhoneAppVisibility() {
        if (previewPinned || overlayHidden) return
        if (shouldHideForPhoneApp()) {
            if (phoneAppHidden) return
            phoneAppHidden = true
            if (currentEvent.value?.call != null) {
                dismissJob?.cancel()
                forcedExpanded.value = null
                expanded = false
                currentEvent.value = null
                syncWindowSize()
            }
        } else {
            if (!phoneAppHidden) return
            phoneAppHidden = false
            if (currentEvent.value == null) {
                callPillToReturnTo()?.let { pill ->
                    forcedExpanded.value = null
                    expanded = false
                    currentEvent.value = pill
                    syncWindowSize()
                }
            }
        }
    }

    /** True when the app currently playing music is the one in the foreground. */
    private fun musicPlayerInForeground(): Boolean {
        val player = NowPlayingBus.state.value?.packageName ?: return false
        return foregroundPackage != null && foregroundPackage == player
    }

    /**
     * The music cutout should be held hidden right now: "Visible in player app" is off, music is
     * playing, and the playing app is the one on screen.
     */
    private fun shouldHideForPlayerApp(): Boolean =
        !musicSettings.visibleInPlayerApp && musicPlaying && musicPlayerInForeground()

    /**
     * Enforce "Visible in player app": while the playing app is in the foreground and the option is
     * off, clear the music cutout (only the music pill — notifications and other events are left
     * alone); when the user leaves that app, bring the music pill back if playback is still live and
     * nothing else has taken the cutout. Idempotent via [playerAppHidden].
     */
    private fun applyPlayerAppVisibility() {
        if (previewPinned || overlayHidden) return
        if (shouldHideForPlayerApp()) {
            if (playerAppHidden) return
            playerAppHidden = true
            if (currentEvent.value?.media != null) {
                dismissJob?.cancel()
                forcedExpanded.value = null
                expanded = false
                currentEvent.value = null
                syncWindowSize()
            }
        } else {
            if (!playerAppHidden) return
            playerAppHidden = false
            if (currentEvent.value == null) {
                musicPillToReturnTo()?.let { pill ->
                    forcedExpanded.value = null
                    expanded = false
                    currentEvent.value = pill
                    syncWindowSize()
                }
            }
        }
    }

    /** The music cutout should stay pinned up (no auto-dismiss) while music is playing. */
    private fun isPinnedMusic(): Boolean = musicPlaying && currentEvent.value?.media != null

    /**
     * Follow the live call so the phone cutout stays up for exactly as long as the call lasts. The
     * call is "active" while the dialer's notification exists ([OnCallBus] non-null); when it ends we
     * hand the pill back to the normal auto-dismiss timer so it fades out. Mirrors [observeNowPlaying].
     */
    private fun observeOnCall() = scope.launch {
        OnCallBus.state.collect { call ->
            callActive = call != null
            pruneSatellite()
            if (call == null) {
                lastCallEvent = null
                phoneAppHidden = false
            }
            applyPhoneAppVisibility()
            // Only steer the call pill; leave notifications/system events to their own timers.
            if (previewPinned || currentEvent.value?.call == null) return@collect
            if (callActive) dismissJob?.cancel() else scheduleDismiss()
        }
    }

    /** The phone cutout should stay pinned up (no auto-dismiss) while a call is in progress. */
    private fun isPinnedCall(): Boolean = callActive && currentEvent.value?.call != null

    /**
     * Follow the live countdown so the timer cutout stays up for exactly as long as the timer runs.
     * The timer is "active" while the clock app's count-down notification exists ([RunningTimerBus]
     * non-null); when it is reset or finishes we hand the pill back to the normal auto-dismiss timer.
     * Mirrors [observeOnCall].
     */
    private fun observeRunningTimer() = scope.launch {
        RunningTimerBus.state.collect { timer ->
            timerActive = timer != null
            pruneSatellite()
            if (timer == null) lastTimerEvent = null
            // Only steer the timer pill; leave notifications/system events to their own timers.
            if (previewPinned || currentEvent.value?.timer == null) return@collect
            // The clock re-posts (updating this bus) whenever the timer's state changes, so refresh the
            // shown pill's buttons and label in place — that's how Pause / Add 1 min flip to Resume /
            // Reset when paused. Done here rather than by re-emitting the signal so the pill's expanded
            // state and dismiss timing are left untouched.
            if (timer != null) {
                currentEvent.value = currentEvent.value?.copy(
                    actions = resolver.timerActions(timer.actions),
                    label = timer.label?.takeIf { it.isNotBlank() }
                        ?: context.getString(DynamicTile.TIMER.labelRes),
                )
                lastTimerEvent = currentEvent.value
            }
            if (timerActive) dismissJob?.cancel() else scheduleDismiss()
        }
    }

    /** The timer cutout should stay pinned up (no auto-dismiss) while a countdown is running. */
    private fun isPinnedTimer(): Boolean = timerActive && currentEvent.value?.timer != null

    /** A download remains pinned while its progress notification is active. */
    private fun isPinnedDownload(): Boolean = downloadActive && currentEvent.value?.download != null

    /** Only the manually opened assistant panel is persistent; mirrored responses time out. */
    private fun isPinnedAssistant(): Boolean =
        assistantActive && currentEvent.value?.assistant?.interactivePanel == true

    /** Any live tile (music, a call, a running timer, or assistant) is currently pinned up. */
    private fun isPinnedLiveTile(): Boolean =
        isPinnedMusic() || isPinnedCall() || isPinnedTimer() || isPinnedDownload() || isPinnedAssistant() ||
            (currentEvent.value?.torchTile == true && torchTileSettings.alwaysOn)

    private fun observeLayout() = scope.launch {
        layoutPreferences.layout.collect { layout ->
            layoutState.value = layout
            if (satelliteEvent.value != null && satelliteSplitDp() == 0) {
                satelliteEvent.value?.let { event ->
                    if (isPersistentTileEvent(event) && isPersistentTileActive(event)) {
                        enqueueWaitingSatellite(event, satelliteDeadlineMs)
                    }
                }
                clearSatellite()
            } else {
                promoteNextWaitingToSatellite()
            }
            syncWindowSize()
        }
    }

    /**
     * Only intercept touches while the island is actually on screen — plus while the resting empty
     * cutout is showing, so tapping it still gives the "boop" scale feedback. The touchable region
     * ([pillTouchRect]) keeps that to the pill's own rectangle, so the shade pull beside it is
     * unaffected; the pill's own footprint does stop passing touches through.
     */
    private fun observeVisibility() = scope.launch {
        combine(currentEvent, behaviourState, cameraHoleQuickActions) { event, behaviour, quickActions ->
            Triple(event, behaviour, quickActions)
        }.collect { (event, behaviour, quickActions) ->
            setTouchable(
                event != null || satelliteEvent.value != null || quickActions ||
                        (behaviour.showsWhenEmpty && behaviour.cutoutEnabled) ||
                        (behaviour.cameraHoleTapEnabled &&
                                behaviour.cutoutEnabled &&
                                !behaviour.showsWhenEmpty &&
                                !previewPinned),
            )
        }
    }

    /**
     * Resize the window to hug the current island state (collapsed vs expanded) in *both* width and
     * height, so the empty band around the pill stops swallowing touches — most importantly the
     * notification-shade pull, which happens beside the pill. Hugging the width (not spanning the whole
     * screen) is what keeps the shade reachable in landscape: the wide areas either side of the pill are
     * then outside the window entirely and fall through, rather than relying on the touchable-region
     * carve-out — which the framework does not honour for this overlay in landscape.
     *
     * The pill itself is still animated inside Compose — this only changes the window at the two rest
     * states, never per frame, so the expand/collapse animation stays smooth.
     *
     * Width is held at the widest state (never varied on expand/collapse): the window is centred, so
     * resizing its width mid-animation would re-centre it a frame out of step with the pill and make the
     * pill appear to slide sideways. Height is safe to vary because the window is top-anchored (it grows
     * downward), and is grown immediately on expand but shrunk only after the collapse animation finishes,
     * so the window always has room for the pill and never clips it mid-animation.
     */
    private fun syncWindowSize() {
        val layout = layoutState.value
        requestWindowSize(
            windowWidthPx(layout),
            windowHeightPx(layout, expanded),
        )

        // Publish the island's actual rendered height (including expanded action rows), not the
        // overlay window's margins or a hard-coded estimate. The settings screen adds exactly 20%.
        val reserveExpandedPreview = previewPinned &&
            (expanded || previewCategory == IslandPreviewCategory.ANIMATION) &&
            currentEvent.value?.id == -1L
        val previewHeight = if (reserveExpandedPreview) {
            // Animation and transition controls update the live island continuously. Keep their
            // settings-page spacer pegged to the expanded footprint even while the preview itself
            // morphs, so the page never jumps vertically with each selected motion.
            val dimensions = effectiveDims(layout, expanded = true)
            (dimensions.heightDp + currentHeightBonusDp(expanded = true) +
                    if (currentEvent.value?.media != null) 20 else 0).coerceAtLeast(0)
        } else {
            0
        }
        IslandPreviewBus.setPreviewHeightDp(previewHeight)
    }

    private fun requestWindowSize(targetWidthPx: Int, targetHeightPx: Int) {
        val params = layoutParams ?: return
        windowResizeJob?.cancel()
        val currentWidth = params.width
        val currentHeight = params.height
        // MATCH_PARENT is -1; treat it as "already large enough" so the first sizing shrinks straight to fit.
        val grownWidth = if (currentWidth < 0) targetWidthPx else maxOf(targetWidthPx, currentWidth)
        val grownHeight = maxOf(targetHeightPx, currentHeight)
        resizeWindow(grownWidth, grownHeight)
        val shrinks =
            (currentWidth >= 0 && targetWidthPx < currentWidth) || targetHeightPx < currentHeight
        if (shrinks) {
            windowResizeJob = scope.launch {
                delay(WINDOW_SHRINK_DELAY_MS)
                resizeWindow(targetWidthPx, targetHeightPx)
            }
        }
    }

    private fun resizeWindow(targetWidthPx: Int, targetHeightPx: Int) {
        val view = composeView ?: return
        val params = layoutParams ?: return
        val targetGravity = computeWindowGravity()
        if (params.width != targetWidthPx || params.height != targetHeightPx || params.gravity != targetGravity) {
            params.width = targetWidthPx
            params.height = targetHeightPx
            params.gravity = targetGravity
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    private fun setTouchable(touchable: Boolean) {
        val view = composeView ?: return
        val params = layoutParams ?: return
        val flag = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        val newFlags = if (touchable) params.flags and flag.inv() else params.flags or flag
        if (newFlags != params.flags) {
            params.flags = newFlags
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    /**
     * Restrict the (fixed) window's touchable area to the pill's rectangle, so touches anywhere
     * else fall through to whatever is behind — the app, and the status bar / notification shade.
     * This is done with [ViewTreeObserver]'s hidden OnComputeInternalInsetsListener: it only marks
     * which pixels are touchable and is re-evaluated on the view's normal traversals, so the pill
     * can animate freely without the window ever being resized. Reflection + a Proxy are needed
     * because the listener type is not public; if any part is unavailable we simply skip it and the
     * window stays fully touchable (the pre-existing behaviour), never crashing.
     */
    private fun installTouchableRegion(view: View) {
        runCatching {
            val listenerClass =
                Class.forName("android.view.ViewTreeObserver\$OnComputeInternalInsetsListener")
            val infoClass = Class.forName("android.view.ViewTreeObserver\$InternalInsetsInfo")
            val setTouchableInsets =
                infoClass.getMethod("setTouchableInsets", Int::class.javaPrimitiveType)
            val touchableRegionField = infoClass.getField("touchableRegion")
            val touchableInsetsRegion = infoClass.getField("TOUCHABLE_INSETS_REGION").getInt(null)
            val addListener =
                ViewTreeObserver::class.java.getMethod(
                    "addOnComputeInternalInsetsListener",
                    listenerClass
                )

            val proxy = Proxy.newProxyInstance(
                listenerClass.classLoader,
                arrayOf(listenerClass)
            ) { self, method, args ->
                when (method.name) {
                    "onComputeInternalInsets" -> {
                        val info = args?.getOrNull(0)
                        if (info != null) {
                            setTouchableInsets.invoke(info, touchableInsetsRegion)
                            val region = touchableRegionField.get(info) as Region
                            region.setEmpty()
                            touchRects(view.width, view.height).forEach {
                                region.op(
                                    it,
                                    Region.Op.UNION
                                )
                            }
                        }
                        null
                    }

                    "equals" -> self === args?.getOrNull(0)
                    "hashCode" -> System.identityHashCode(self)
                    "toString" -> "IslandTouchableRegionListener"
                    else -> null
                }
            }
            addListener.invoke(view.viewTreeObserver, proxy)
            insetsListener = proxy
        }.onFailure {
            Log.w(
                TAG,
                "Touchable region unavailable; overlay stays fully touchable",
                it
            )
        }
    }

    /**
     * The pill's rectangle in the (full-width) window's own coordinates: centred, shifted by the
     * state's offset, tall enough to include the expanded action chips, and grown by a small margin
     * so the rounded edges, drop shadow and tap "boop" scale all stay comfortably tappable.
     */
    private fun touchRects(viewWidth: Int, viewHeight: Int): List<Rect> {
        val pill = pillTouchRect(viewWidth, viewHeight)
        val satellite = satelliteTouchRect(viewWidth, viewHeight)
        return if (satellite == null) listOf(pill) else listOf(pill, satellite)
    }

    private fun satelliteTouchRect(viewWidth: Int, viewHeight: Int): Rect? {
        if (satelliteEvent.value == null || expanded) return null
        if (currentOrientation == Configuration.ORIENTATION_LANDSCAPE) return null
        val collapsed = layoutState.value.collapsed
        val splitDp = satelliteSplitDp()
        val diameterPx = (collapsed.heightDp * density).toInt()
        val gapPx = (SATELLITE_GAP_DP * density).toInt()
        val pillWidthPx = (displayWidthPx * collapsed.widthPercent / 100f).toInt() -
                (splitDp * density).toInt()
        val margin = (TOUCH_MARGIN_DP * density).toInt()
        val centerX =
            viewWidth / 2 + (collapsed.offsetXDp * density).toInt() + satelliteShiftPx(splitDp)
        val step = pillWidthPx / 2 + gapPx + diameterPx / 2
        val satelliteCenterX = when (behaviourState.value.satellitePosition) {
            SatellitePosition.LEFT -> centerX - step
            SatellitePosition.RIGHT -> centerX + step
        }
        val topPx = (collapsed.offsetYDp * density).toInt()
        return Rect(
            (satelliteCenterX - diameterPx / 2 - margin).coerceAtLeast(0),
            (topPx - margin).coerceAtLeast(0),
            (satelliteCenterX + diameterPx / 2 + margin).coerceAtMost(viewWidth),
            (topPx + diameterPx + margin).coerceAtMost(if (viewHeight > 0) viewHeight else topPx + diameterPx + margin),
        )
    }

    private fun pillTouchRect(viewWidth: Int, viewHeight: Int): Rect {
        val isStickToCamera = orientationState.value == Configuration.ORIENTATION_LANDSCAPE &&
                behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA
        if (isStickToCamera) {
            return Rect(0, 0, viewWidth, viewHeight)
        }
        val dims = effectiveDims(layoutState.value, expanded)
        val bonusDp = currentHeightBonusDp(expanded)
        val splitPx = (satelliteSplitDp() * density).toInt()
        val pillWidthPx = displayWidthPx * dims.widthPercent / 100 - splitPx
        val margin = (TOUCH_MARGIN_DP * density).toInt()
        val centerX =
            viewWidth / 2 + (dims.offsetXDp * density).toInt() + satelliteShiftPx(satelliteSplitDp())
        val topPx = (dims.offsetYDp * density).toInt()
        val mediaExtraDp = if (expanded && currentEvent.value?.media != null) 20 else 0
        val bottomPx = ((dims.offsetYDp + dims.heightDp + bonusDp + mediaExtraDp) * density).toInt()
        return Rect(
            (centerX - pillWidthPx / 2 - margin).coerceAtLeast(0),
            (topPx - margin).coerceAtLeast(0),
            (centerX + pillWidthPx / 2 + margin).coerceAtMost(viewWidth),
            (bottomPx + margin).coerceAtMost(if (viewHeight > 0) viewHeight else bottomPx + margin),
        )
    }

    /** Tall enough for whichever state extends lowest — used for the initial, safe window size. */
    private fun windowHeightPx(layout: IslandLayout): Int {
        val isStickToCamera = orientationState.value == Configuration.ORIENTATION_LANDSCAPE &&
                behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA
        if (isStickToCamera) {
            val islandLengthDp = displayWidthDp.value * (layout.collapsed.widthPercent / 100f)
            return ((islandLengthDp + TOUCH_MARGIN_DP * 2) * density).toInt()
        }
        val collapsed = layout.collapsed
        val expanded = layout.expanded
        val lowestDp = maxOf(
            collapsed.offsetYDp + collapsed.heightDp,
            expanded.offsetYDp + expanded.heightDp,
        )
        return ((lowestDp + WINDOW_MARGIN_DP) * density).toInt()
    }

    /** Height needed to contain just one state's pill (plus room for action chips when expanded). */
    private fun windowHeightPx(layout: IslandLayout, expanded: Boolean): Int {
        val isStickToCamera = orientationState.value == Configuration.ORIENTATION_LANDSCAPE &&
                behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA
        val dims = effectiveDims(layout, expanded)
        if (isStickToCamera) {
            val islandLengthDp = displayWidthDp.value * (dims.widthPercent / 100f)
            return ((islandLengthDp + TOUCH_MARGIN_DP * 2) * density).toInt()
        }
        val bonus = currentHeightBonusDp(expanded)
        // MediaExpandedContent has a 20dp visual breathing margin beyond its configured
        // expanded dimensions. Reserve it in the host window too, otherwise the expanding
        // music surface is clipped by the overlay window during the final part of the morph.
        val mediaExtraDp = if (expanded && currentEvent.value?.media != null) 20 else 0
        return ((dims.offsetYDp + dims.heightDp + bonus + mediaExtraDp + WINDOW_MARGIN_DP) * density).toInt()
    }

    /** Wide enough for whichever state is widest — used for the initial, safe window size. */
    private fun windowWidthPx(layout: IslandLayout): Int =
        maxOf(windowWidthPx(layout, expanded = false), windowWidthPx(layout, expanded = true))

    /**
     * Width needed to contain just one state's pill, centred, with room for its horizontal offset and a
     * margin on each side (for the rounded edges, shadow and tap "boop" scale). Capped at the display
     * width so a very wide pill falls back to a full-width band. Keeping this to the pill (rather than the
     * whole screen) is what lets the notification shade be pulled from beside the pill in landscape.
     */
    private fun windowWidthPx(layout: IslandLayout, expanded: Boolean): Int {
        val isStickToCamera = orientationState.value == Configuration.ORIENTATION_LANDSCAPE &&
                behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA
        val dims = effectiveDims(layout, expanded)
        if (isStickToCamera) {
            val totalDp = dims.offsetYDp + dims.heightDp + TOUCH_MARGIN_DP * 2
            return (totalDp * density).toInt()
        }
        val islandWidthDp = displayWidthDp.value * (dims.widthPercent / 100f)
        return ((islandWidthDp + WINDOW_MARGIN_DP * 2) * density).toInt()
    }

    /**
     * The dimensions the island is actually drawn at right now: the expanded state when expanded, the
     * bigger call cutout when the shown event is a phone call (it has no expanded state), otherwise
     * the normal collapsed pill. Keeps the window height and touchable region in step with what
     * [DynamicIsland] renders.
     */
    private fun satelliteSplitDp(): Int {
        if (!behaviourState.value.splitIslandEnabled || satelliteEvent.value == null || expanded) return 0
        if (currentOrientation == Configuration.ORIENTATION_LANDSCAPE) return 0
        if (currentEvent.value?.call != null) return 0
        val collapsed = layoutState.value.collapsed
        val splitDp = collapsed.heightDp + SATELLITE_GAP_DP
        val remaining = displayWidthDp.value * (collapsed.widthPercent / 100f) - splitDp
        return if (remaining >= splitDp && remaining >= collapsed.heightDp * 2) splitDp else 0
    }

    private fun satelliteShiftPx(splitDp: Int): Int {
        val shift = (splitDp * density / 2f).roundToInt()

        return when (behaviourState.value.satellitePosition) {
            SatellitePosition.LEFT -> shift
            SatellitePosition.RIGHT -> -shift
        }
    }

    private fun satelliteAllowed(displaced: IslandEvent, incoming: IslandEvent): Boolean {
        if (!behaviourState.value.splitIslandEnabled) return false
        if (currentOrientation == Configuration.ORIENTATION_LANDSCAPE) return false
        // Calls keep their existing exclusive layout and action handling.
        if (displaced.call != null || incoming.call != null) return false
        if (isTwoRowCall()) return false
        if (displaced.notificationKey != null && displaced.notificationKey == incoming.notificationKey) return false
        if (isSameActivity(displaced, incoming)) return false
        return satelliteFitsWidth()
    }

    /**
     * Whether both events represent the same live tile.
     * Live tiles are singletons, so a new signal for the same tile should
     * replace the existing pill instead of being parked beside itself.
     */
    private fun isSameTile(a: IslandEvent, b: IslandEvent): Boolean =
        (a.media != null && b.media != null) ||
                (a.timer != null && b.timer != null) ||
                (a.download != null && b.download != null) ||
                (a.call != null && b.call != null) ||
                (a.assistant != null && b.assistant != null) ||
                (a.torchTile && b.torchTile)

    private fun satelliteFitsWidth(): Boolean {
        if (currentOrientation == Configuration.ORIENTATION_LANDSCAPE) return false
        val collapsed = layoutState.value.collapsed
        val splitDp = collapsed.heightDp + SATELLITE_GAP_DP
        val pillDp = displayWidthDp.value * (collapsed.widthPercent / 100f) - splitDp
        return pillDp >= splitDp && pillDp >= collapsed.heightDp * 2
    }

    private fun parkInSatellite(event: IslandEvent, deadlineMs: Long?) {
        val previous = satelliteEvent.value
        val previousDeadline = satelliteDeadlineMs
        satelliteDismissJob?.cancel()
        satelliteDismissJob = null
        if (previous != null && !isSameActivity(previous, event)) {
            if (isPersistentTileEvent(previous) && isPersistentTileActive(previous)) {
                enqueueWaitingSatellite(previous, previousDeadline)
            } else previous.notificationKey?.let(CutoutNotificationListenerService::release)
        }
        val index = waitingSatelliteEvents.indexOfFirst { isSameActivity(it.event, event) }
        val sameVisible = previous != null && isSameActivity(previous, event)
        val shown = if (sameVisible) event.copy(id = previous!!.id) else event
        if (index >= 0) waitingSatelliteEvents.removeAt(index)
        satelliteEvent.value = shown
        satelliteDeadlineMs = if (sameVisible) previousDeadline else deadlineMs
        armSatelliteDeadline(shown, satelliteDeadlineMs)
        if (shown.torchTile) armTorchTimeout(shown)
    }

    private fun armSatelliteDeadline(event: IslandEvent, deadlineMs: Long?) {
        satelliteDismissJob?.cancel()
        satelliteDismissJob = null
        if (deadlineMs == null) return
        satelliteDismissJob = scope.launch {
            val remaining = deadlineMs - System.currentTimeMillis()
            if (remaining > 0) delay(remaining)
            if (satelliteEvent.value?.id == event.id) clearSatellite(promoteWaiting = true)
        }
    }

    private fun isPersistentTileEvent(event: IslandEvent): Boolean =
        event.media != null || event.call != null || event.timer != null || event.download != null ||
                event.assistant?.interactivePanel == true || event.torchTile

    private fun isSameActivity(a: IslandEvent, b: IslandEvent): Boolean =
        a.id == b.id || isSameTile(a, b) ||
            (a.notificationKey != null && a.notificationKey == b.notificationKey)

    private fun isCallStateEnabled(call: OnCall?): Boolean = when {
        call == null -> phoneSettings.anyCallStateEnabled
        call.outgoing -> phoneSettings.outgoingEnabled
        call.ongoing -> phoneSettings.ongoingEnabled
        else -> phoneSettings.incomingEnabled
    }

    private fun isPersistentTileActive(event: IslandEvent): Boolean {
        // Central gate used by restoration, satellite promotion and interruption fallbacks.
        if (!behaviourState.value.cutoutEnabled) return false
        return when {
            event.media != null -> musicPlaying && tileEnabled[DynamicTile.MUSIC] != false && !shouldHideForPlayerApp()
            event.call != null -> callActive && tileEnabled[DynamicTile.PHONE] != false &&
                isCallStateEnabled(OnCallBus.state.value) &&
                OnCallBus.state.value?.packageName !in disabledApps && !shouldHideForPhoneApp()
            event.timer != null -> timerActive && tileEnabled[DynamicTile.TIMER] != false
            event.download != null -> downloadActive && tileEnabled[DynamicTile.DOWNLOAD] != false
            event.assistant?.interactivePanel == true -> assistantActive && tileEnabled[DynamicTile.ASSISTANT] != false
            event.torchTile -> tileEnabled[DynamicTile.TORCH] != false
            else -> false
        }
    }

    private fun enqueueWaitingSatellite(event: IslandEvent, deadlineMs: Long?) {
        if (!isPersistentTileEvent(event) || !isPersistentTileActive(event)) return
        if (deadlineMs != null && deadlineMs <= System.currentTimeMillis()) return
        val index = waitingSatelliteEvents.indexOfFirst { isSameActivity(it.event, event) }
        if (index >= 0) {
            val old = waitingSatelliteEvents[index]
            waitingSatelliteEvents[index] = old.copy(event = event.copy(id = old.event.id))
        } else waitingSatelliteEvents.add(ParkedSatelliteEvent(event, deadlineMs))
    }

    private fun promoteNextWaitingToSatellite() {
        if (satelliteEvent.value != null || expanded ||
            currentOrientation == Configuration.ORIENTATION_LANDSCAPE ||
            !behaviourState.value.splitIslandEnabled
        ) return
        while (waitingSatelliteEvents.isNotEmpty()) {
            val next = waitingSatelliteEvents.removeAt(0)
            if (next.deadlineMs != null && next.deadlineMs <= System.currentTimeMillis()) continue
            if (!isPersistentTileActive(next.event)) continue
            parkInSatellite(next.event.copy(initiallyExpanded = false), next.deadlineMs)
            syncWindowSize()
            return
        }
    }

    private fun demoteToSatellite(
        displaced: IslandEvent?,
        incoming: IslandEvent,
        deadlineMs: Long?,
    ) {
        // The same live tile must never occupy both the main pill and satellite.
        // A fresh event ID does not mean it is a different tile.
        if (displaced != null && isSameTile(displaced, incoming)) {
            return
        }

        if (displaced == null || !satelliteAllowed(displaced, incoming)) {
            satelliteEvent.value?.let { event ->
                if (isPersistentTileEvent(event) && isPersistentTileActive(event)) {
                    enqueueWaitingSatellite(event, satelliteDeadlineMs)
                }
            }
            clearSatellite()
            return
        }

        parkInSatellite(displaced, deadlineMs)
    }

    private fun clearSatellite(releaseNotification: Boolean = true, promoteWaiting: Boolean = false) {
        satelliteDismissJob?.cancel()
        satelliteDismissJob = null
        satelliteDeadlineMs = null
        val satellite = satelliteEvent.value
        if (satellite != null) {
            if (releaseNotification) satellite.notificationKey?.let(CutoutNotificationListenerService::release)
            satelliteEvent.value = null
            syncWindowSize()
        }
        if (promoteWaiting) promoteNextWaitingToSatellite()
    }

    private fun pruneSatellite() {
        waitingSatelliteEvents.removeAll { parked ->
            (parked.deadlineMs != null && parked.deadlineMs <= System.currentTimeMillis()) ||
                !isPersistentTileActive(parked.event)
        }
        val bubble = satelliteEvent.value
        if (bubble != null && isPersistentTileEvent(bubble) && !isPersistentTileActive(bubble)) {
            clearSatellite(promoteWaiting = true)
        } else if (bubble == null) promoteNextWaitingToSatellite()
    }

    private fun armPillDismiss(deadlineMs: Long?) {
        dismissJob?.cancel()
        currentDeadlineMs = deadlineMs
        if (deadlineMs == null) return

        // A cancelled coroutine can still race with a replacement event at its deadline.
        // Bind this timeout to the event that owns the deadline so it cannot dismiss a newer pill.
        val scheduledEventId = currentEvent.value?.id ?: return
        dismissJob = scope.launch {
            val remaining = deadlineMs - System.currentTimeMillis()
            if (remaining > 0) delay(remaining)
            if (currentEvent.value?.id != scheduledEventId || currentDeadlineMs != deadlineMs) {
                Log.d(TAG, "Ignoring stale pill timeout for event=$scheduledEventId")
                return@launch
            }
            dismissIsland()
        }
    }

    private fun promoteSatelliteCollapsed(): Boolean {
        restoreSlotsOnCollapse = false
        val bubble = satelliteEvent.value ?: return false
        val deadline = satelliteDeadlineMs
        if (deadline != null && deadline <= System.currentTimeMillis()) {
            clearSatellite()
            return false
        }
        clearSatellite(releaseNotification = false)
        forcedExpanded.value = null
        expanded = false
        currentSystemEventType = null
        currentEvent.value = bubble.copy(initiallyExpanded = false)
        currentDeadlineMs = deadline
        collapseRequest.value++
        armPillDismiss(deadline)
        promoteNextWaitingToSatellite()
        syncWindowSize()
        return true
    }

    private fun onSatellitePromote() {
        val bubble = satelliteEvent.value ?: return
        if (bubble.normalOnly) {
            bubble.contentIntent?.let(::sendPendingIntent)
            return
        }
        val bubbleDeadline = satelliteDeadlineMs
        val pill = currentEvent.value
        val pillDeadline = currentDeadlineMs
        satelliteDismissJob?.cancel()
        satelliteEvent.value = null
        satelliteDeadlineMs = null
        forcedExpanded.value = null
        currentSystemEventType = null
        expanded = true
        currentEvent.value = bubble.copy(initiallyExpanded = true)
        armPillDismiss(bubbleDeadline)
        if (pill != null && satelliteAllowed(pill, bubble)) {
            parkInSatellite(pill.copy(initiallyExpanded = false), pillDeadline)
            restoreSlotsOnCollapse = true
        } else promoteNextWaitingToSatellite()
        syncWindowSize()
    }

    private fun restoreSlots() {
        val opened = currentEvent.value ?: return
        val parked = satelliteEvent.value ?: return
        val openedDeadline = currentDeadlineMs
        val parkedDeadline = satelliteDeadlineMs
        satelliteDismissJob?.cancel()
        satelliteEvent.value = null
        satelliteDeadlineMs = null
        forcedExpanded.value = null
        expanded = false
        currentSystemEventType = null
        currentEvent.value = parked.copy(initiallyExpanded = false)
        armPillDismiss(parkedDeadline)
        parkInSatellite(opened.copy(initiallyExpanded = false), openedDeadline)
        collapseRequest.value++
        syncWindowSize()
    }

    private fun effectiveDims(layout: IslandLayout, expanded: Boolean): IslandDimensions {
        val event = currentEvent.value
        return when {
            expanded -> layout.expanded
            event?.call != null && isMiniCall(event) -> layout.collapsed
            event?.call != null -> {
                val incoming = OnCallBus.state.value?.ongoing == false
                if (isTwoRowCall()) {
                    // The two-row incoming layout starts from the expanded cutout (grown by the button
                    // row via currentHeightBonusDp).
                    layout.expanded
                } else {
                    // Match the pill's name-driven width so the trailing call button(s) stay tappable:
                    // one for a connected call's hang-up, two for a one-line incoming's decline + answer.
                    val trailingButtons = when {
                        !(event.call.miniShowActions && event.actions.isNotEmpty()) -> 0
                        incoming -> 2
                        else -> 1
                    }
                    layout.collapsed.asCallCutout(
                        callCutoutWidthPercent(
                            event.label,
                            trailingButtons,
                            incoming,
                            displayWidthDp.value,
                            density
                        ),
                    )
                }
            }

            else -> layout.collapsed
        }
    }

    /**
     * The extra height the currently-drawn state claims below its base dimensions: the expanded island's
     * action row when expanded, or the incoming two-row call layout's button row. Mirrors the height
     * bonus [DynamicIsland] applies, so the window and touchable region stay as tall as what it renders.
     */
    private fun currentHeightBonusDp(expanded: Boolean): Int {
        val event = currentEvent.value
        val callState = OnCallBus.state.value
        val isIncomingCall = event?.call != null && if (previewPinned && event.id == -1L) {
            previewContent.detail.contains("Incoming", ignoreCase = true)
        } else {
            callState?.ongoing == false && callState?.outgoing != true
        }
        // The torch has a dedicated expanded control surface with a switch and slider.
        // Reserve the same extra height in the actual overlay window and touch region as the
        // Compose island uses; otherwise the slider is clipped by the smaller host window.
        if (
            expanded && (
                event?.torchTile == true ||
                event?.systemEventType == SystemEventType.FLASHLIGHT_ENABLED ||
                event?.systemEventType == SystemEventType.FLASHLIGHT_DISABLED
            )
        ) {
            return 136
        }
        // Incoming calls use their own two-button layout and fixed incoming-height formula.
        // Only outgoing/connected calls use the measured controls layout height.
        if (
            expanded && event?.call != null && !isIncomingCall &&
            callContentHeightEventId == event.id && callContentHeightDp > 0
        ) {
            return (callContentHeightDp - layoutState.value.expanded.heightDp).coerceAtLeast(0)
        }
        if (expanded && event?.assistant != null && event.assistant.displayAnswerInCutout) {
            val maxCutoutDp = (displayHeightDp * event.assistant.maxCutoutHeightPercent / 100)
            // Start with the configured maximum so Compose can measure the full chat content;
            // once measured, the callback above contracts the window and touchable region to its
            // actual height instead of leaving a screen-sized invisible hit area behind.
            val measuredHeightDp = assistantContentHeightDp.takeIf {
                assistantContentHeightEventId == event.id && it > 0
            } ?: maxCutoutDp
            val targetHeightDp = measuredHeightDp.coerceIn(110, maxCutoutDp)
            return targetHeightDp - layoutState.value.expanded.heightDp
        }
        return when {
            // The empty pill's expanded "center" (no event) claims room for its shortcut row.
            expanded && event == null &&
                    (cameraHoleQuickActions.value ||
                            behaviourState.value.showsWhenEmptyClickAction == EmptyClickAction.OPEN_CENTER) ->
                CENTER_SHORTCUTS_EXTRA_DP

            expanded -> expandedActionsBonusDp()
            isTwoRowCall() -> callIncomingExtraDp()
            else -> 0
        }
    }

    /** Incoming calls no longer use a third, intermediate layout while collapsed. */
    private fun isTwoRowCall(): Boolean = false

    /** Every call collapses to the dedicated mini pill; expanded content is handled separately. */
    private fun isMiniCall(event: IslandEvent): Boolean = event.call != null

    /** The extra height the expanded island claims for its bottom control row, mirroring the composable. */
    private fun expandedActionsBonusDp(): Int {
        val event = currentEvent.value
        if (event?.call != null) {
            val incoming = if (previewPinned && event.id == -1L) {
                previewContent.detail.contains("Incoming", ignoreCase = true)
            } else {
                OnCallBus.state.value?.ongoing == false &&
                    OnCallBus.state.value?.outgoing != true
            }
            if (incoming) {
                // Incoming expanded content has one dedicated Answer / Decline row, not the
                // connected-call mute/speaker controls plus Hang up row.
                return if (event.call.showActions && event.actions.isNotEmpty()) callIncomingExtraDp() else 0
            }
            val hasHangUp = event.call.showActions &&
                event.actions.any { it.destructive || !it.answer }
            return callExpandedExtraDp(hasHangUp)
        }
        val hasActions =
            behaviourState.value.showActionButtons && event?.actions?.isNotEmpty() == true
        val hasMediaControls = event?.media?.showControls == true
        // Call events return through the dedicated expanded-call sizing branch above.
        val hasCallActions = false
        val hasTimerActions = event?.timer?.showActions == true && event.actions.isNotEmpty()
        val hasAssistantActions = behaviourState.value.showActionButtons && event?.assistant != null
        val actionHeight = if (hasActions || hasMediaControls || hasCallActions || hasTimerActions || hasAssistantActions) {
            expandedActionsExtraDp(appearanceState.value.actionButtonHeightDp)
        } else 0
        return actionHeight + if (expanded && notificationTextExpanded.value) notificationTextExtraHeightDp.value else 0
    }

    /** While pinned (settings open), keep a persistent preview matching the tab being edited. */
    private data class PreviewSnapshot(val pinned: Boolean, val expanded: Boolean, val category: IslandPreviewCategory, val content: IslandPreviewContent, val systemEventType: SystemEventType?)

    private fun observePreviewPin() = scope.launch {
        combine(IslandPreviewBus.active, IslandPreviewBus.expandedPreview, IslandPreviewBus.category, IslandPreviewBus.content, IslandPreviewBus.systemEventType) { pinned, expandedTab, category, content, systemEventType ->
            PreviewSnapshot(pinned, expandedTab, category, content, systemEventType)
        }.collect { snapshot ->
                val pinned = snapshot.pinned
                val expandedTab = snapshot.expanded
                if (previewCategory != snapshot.category) {
                    notificationTextExpanded.value = false
                    notificationTextExtraHeightDp.value = 0
                }
                if (!previewPinned && pinned) {
                    // Keep the real event slots intact while the preview owns the visible surface.
                    eventBeforePreview = currentEvent.value?.takeIf { it.id != -1L }
                    satelliteBeforePreview = satelliteEvent.value?.takeIf { it.id != -2L }
                    systemEventTypeBeforePreview = currentSystemEventType
                    deadlineBeforePreviewMs = currentDeadlineMs
                    satelliteDeadlineBeforePreviewMs = satelliteDeadlineMs
                }
                previewCategory = snapshot.category
                previewContent = snapshot.content
                previewSystemEventType = snapshot.systemEventType
                previewPinned = pinned
                previewExpanded = expandedTab
                refreshPreviewSatellite()
                if (!pinned) {
                    // While a settings preview owns the island, app-visibility updates are
                    // deferred. Reconcile them as soon as the preview releases the surface;
                    // otherwise changing any music option during preview can leave the real
                    // music tile cleared with no subsequent foreground event to restore it.
                    applyPlayerAppVisibility()
                    applyPhoneAppVisibility()
                }
                val isNoExpandLandscape =
                    currentOrientation == Configuration.ORIENTATION_LANDSCAPE &&
                            (behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.NORMAL_ONLY ||
                                    behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA)
                val targetExpanded = if (isNoExpandLandscape) false else expandedTab
                if (pinned) {
                    dismissJob?.cancel()
                    forcedExpanded.value = targetExpanded
                    expanded = targetExpanded
                    currentEvent.value = previewEventOrNull()
                } else {
                    previewAnimationJob?.cancel()
                    forcedExpanded.value = if (isNoExpandLandscape) false else null
                    expanded = false
                    currentEvent.value = null
                    previewSatelliteEvent.value = null
                    IslandPreviewBus.setPreviewHeightDp(0)
                    restorePreviewState()
                }
                syncWindowSize()
            }
    }

    private fun observeSignals() = scope.launch {
        // IslandEventBus intentionally replays recent signals so collectors can recover after
        // lifecycle changes. System events are transitions, though: replaying an old DEVICE_LOCKED
        // after the service reconnects can create a second stale lock pill. Snapshot the sequence
        // before collecting and ignore only system events that predate this collector.
        val startupSystemEventId = IslandEventBus.currentSystemEventId
        IslandEventBus.signals.collect { signal ->
            if (!behaviourState.value.cutoutEnabled) {
                Log.d(TAG, "Ignoring signal while the master cutout switch is disabled")
                return@collect
            }
            if (signal is CutoutSignal.System && signal.eventId <= startupSystemEventId) {
                Log.d(TAG, "Ignoring replayed system event ${signal.type} (id=${signal.eventId})")
                return@collect
            }
            if (signal is CutoutSignal.System) {
                Log.d(
                    "SystemEventDebug",
                    """
        ===== SYSTEM EVENT =====
        type = ${signal.type}
        signal = $signal
        ========================
        """.trimIndent()
                )
            }
            // Clear ended downloads even if their source app has since been muted or the tile disabled.
            if (signal is CutoutSignal.Download && !signal.active) {
                downloadActive = false
                lastDownloadEvent = null
                pruneSatellite()
                if (currentEvent.value?.download != null) dismissIsland()
                return@collect
            }

            // Skip system events the user disabled for the pill.
            if (signal is CutoutSignal.System && !signal.isTest &&
                signal.type in setOf(SystemEventType.FLASHLIGHT_ENABLED, SystemEventType.FLASHLIGHT_DISABLED) &&
                tileEnabled[DynamicTile.TORCH] == false
            ) return@collect
            // When the tile is enabled, its live ON state is rendered by syncTorchTile().
            // OFF is always a short, dismissible system event — AOD must never pin it.
            if (signal is CutoutSignal.System && !signal.isTest &&
                signal.type == SystemEventType.FLASHLIGHT_ENABLED &&
                tileEnabled[DynamicTile.TORCH] != false
            ) return@collect
            if (signal is CutoutSignal.System && !signal.isTest && eventEnabled[signal.type] == false) return@collect
            // Skip now-playing media when the music tile is turned off.
            if (signal is CutoutSignal.Music && tileEnabled[DynamicTile.MUSIC] == false) return@collect
            // Skip the current call when the phone tile is turned off.
            if (signal is CutoutSignal.Call &&
                (tileEnabled[DynamicTile.PHONE] == false || !isCallStateEnabled(OnCallBus.state.value))
            ) return@collect
            // Skip the running timer when the timer tile is turned off.
            if (signal is CutoutSignal.Timer && tileEnabled[DynamicTile.TIMER] == false) return@collect
            if (signal is CutoutSignal.Download && tileEnabled[DynamicTile.DOWNLOAD] == false) return@collect
            // Skip assistant responses when the assistant tile is turned off.
            if (signal is CutoutSignal.Assistant && tileEnabled[DynamicTile.ASSISTANT] == false) return@collect
            // Skip anything posted by an app the user muted on the Apps screen.
            if (signal.sourcePackage() in disabledApps) return@collect

            if (
                signal is CutoutSignal.Notification &&
                behaviourState.value.ignoreSilentNotifications &&
                signal.isSilent
            ) {
                return@collect
            }

            if (signal is CutoutSignal.Assistant && !signal.active) {
                assistantActive = false
                lastAssistantEvent = null
                if (currentEvent.value?.assistant != null) {
                    dismissIsland()
                }
                return@collect
            }

            val isNoExpandLandscape = currentOrientation == Configuration.ORIENTATION_LANDSCAPE &&
                    (behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.NORMAL_ONLY ||
                            behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA)

            val rawAutoExpand = when (signal) {
                is CutoutSignal.Notification ->
                    behaviourState.value.notificationsAutoExpand

                is CutoutSignal.Music ->
                    musicSettings.expandOnPlay

                is CutoutSignal.Assistant ->
                    assistantSettings.activationMode == com.vikram.expressiveisland.data.AssistantActivationMode.AUTO &&
                            assistantSettings.displayAnswerInCutout &&
                            (assistantSettings.autoExpandAssistantResponses ||
                                    signal.interactionMode == AssistantInteractionMode.VOICE)

                is CutoutSignal.System ->
                    false

                is CutoutSignal.Call ->
                    false

                is CutoutSignal.Timer ->
                    false

                is CutoutSignal.Download ->
                    false
            }
            // "Normal only": this app's pill has no expanded state at all. Suppressing auto-expand
            // here keeps the window from ever being sized for it; the flag carried on the event is
            // what stops a tap toggling it open (and opens the app instead) — see [IslandEvent.normalOnly].
            // Inactive / disconnected system states are pill-only: they are useful as a
            // brief transition, but have no extra details worth opening in the expanded island.
            // Reuse IslandEvent.normalOnly so DynamicIsland suppresses both its expanded surface
            // and tap-to-expand handling, exactly like Apps > Normal only.
            val isPillOnlySystemEvent =
                (signal as? CutoutSignal.System)?.let { !it.isTest && it.type in PILL_ONLY_SYSTEM_EVENTS } == true
            val normalOnly = signal.sourcePackage() in normalOnlyApps || isPillOnlySystemEvent
            val autoExpand = if (isNoExpandLandscape || normalOnly) false else rawAutoExpand

            val resolvedEvent = resolver.resolve(
                signal,
                customIcons,
                musicSettings,
                phoneSettings,
                timerSettings,
                assistantSettings,
                eventDynamicColor,
                eventDynamicColorRole,
                eventDynamicColorOpacity,
                eventAnimatedIcons,
                eventAnimatedIconLoops,
                eventColors,
                appearanceState.value.preferDynamicIconColor,
                behaviourState.value.notificationIconMode,
                behaviourState.value.notificationIconShape,
                downloadSettings = downloadSettings,
            ).copy(
                notificationIconStrokeEnabled = behaviourState.value.notificationIconStrokeEnabled,
                notificationIconStrokeColor = behaviourState.value.notificationIconStrokeColor,
                initiallyExpanded = autoExpand,
                normalOnly = normalOnly,
                systemEventType = (signal as? CutoutSignal.System)?.type,
            )

            if (overlayHidden) {
                if (behaviourState.value.cutoutEnabled) {
                    savedEventBeforeHide = resolvedEvent
                    when (signal) {
                        is CutoutSignal.Music -> {
                            musicPlaying = true
                            lastMusicEvent = resolvedEvent
                        }

                        is CutoutSignal.Call -> {
                            callActive = true
                            lastCallEvent = resolvedEvent
                        }

                        is CutoutSignal.Timer -> {
                            timerActive = true
                            lastTimerEvent = resolvedEvent
                        }
                        is CutoutSignal.Download -> {
                            downloadActive = true
                            lastDownloadEvent = resolvedEvent
                        }

                        else -> {}
                    }
                }
                return@collect
            }

            if (!behaviourState.value.cutoutEnabled) return@collect

            val incomingSystemTypeForCoalescing = (signal as? CutoutSignal.System)?.type
            if (incomingSystemTypeForCoalescing != null) {
                // Opposite states of one system-event family are replacements, not separate
                // interruptions. Remove an older state from every secondary slot before routing.
                waitingSatelliteEvents.removeAll { queued ->
                    queued.event.systemEventType?.let {
                        isSameSystemEventFamily(it, incomingSystemTypeForCoalescing)
                    } == true
                }
                deferredExpandedEvents.removeAll { queued ->
                    queued.systemEventType?.let {
                        isSameSystemEventFamily(it, incomingSystemTypeForCoalescing)
                    } == true
                }
                if (satelliteEvent.value?.systemEventType?.let {
                        isSameSystemEventFamily(it, incomingSystemTypeForCoalescing)
                    } == true
                ) {
                    clearSatellite()
                }
            }

            val existing = currentEvent.value
            // Live-tile refreshes often arrive with a new event ID. Keep the visible slot identity
            // and expansion state stable so playback/timer updates cannot collapse an expanded tile.
            if (existing != null && isSameTile(existing, resolvedEvent)) {
                updateLiveTileSnapshot(signal, resolvedEvent)
                currentEvent.value = resolvedEvent.copy(
                    id = existing.id,
                    initiallyExpanded = existing.initiallyExpanded,
                )
                if (isPinnedLiveTile() || expanded) dismissJob?.cancel() else scheduleDismiss()
                syncWindowSize()
                return@collect
            }

            // Refresh an already-visible satellite notification/tile in place. Progress updates
            // must not promote a download into the pill or reset its slot identity.
            val parkedSatellite = satelliteEvent.value
            if (parkedSatellite != null &&
                ((signal is CutoutSignal.Notification && signal.key != null &&
                    parkedSatellite.notificationKey == signal.key) ||
                    isSameTile(parkedSatellite, resolvedEvent))
            ) {
                val refreshed = resolvedEvent.copy(id = parkedSatellite.id, initiallyExpanded = false)
                satelliteEvent.value = refreshed
                if (signal is CutoutSignal.Notification && parkedSatellite.notificationKey == signal.key) {
                    // Ongoing progress updates keep the bubble alive while the source keeps reporting progress.
                    satelliteDeadlineMs = System.currentTimeMillis() +
                        behaviourState.value.normalDurationSeconds * 1_000L
                    armSatelliteDeadline(refreshed, satelliteDeadlineMs)
                }
                updateLiveTileSnapshot(signal, resolvedEvent)
                syncWindowSize()
                return@collect
            }

            val waitingIndex = waitingSatelliteEvents.indexOfFirst {
                isSameTile(it.event, resolvedEvent) ||
                    (signal is CutoutSignal.Notification && signal.key != null &&
                        it.event.notificationKey == signal.key)
            }
            if (waitingIndex >= 0) {
                updateLiveTileSnapshot(signal, resolvedEvent)
                val parked = waitingSatelliteEvents[waitingIndex]
                waitingSatelliteEvents[waitingIndex] = parked.copy(
                    event = resolvedEvent.copy(id = parked.event.id, initiallyExpanded = false)
                )
                return@collect
            }

            // A notification update for the main pill keeps its identity and slot.
            if (signal is CutoutSignal.Notification && signal.key != null &&
                existing != null && existing.notificationKey == signal.key
            ) {
                currentEvent.value = resolvedEvent.copy(id = existing.id)
                syncWindowSize()
                scheduleDismiss()
                return@collect
            }

            // Priority policy: calls remain exclusive; otherwise active persistent tiles own the
            // main pill. Transient notifications use the satellite when the split layout can host it.
            val incomingIsTransient = !isPersistentTileEvent(resolvedEvent)
            if (existing != null && isPersistentTileEvent(existing) && existing.call == null &&
                incomingIsTransient && satelliteAllowed(existing, resolvedEvent)
            ) {
                val deadline = if (signal is CutoutSignal.Notification) {
                    System.currentTimeMillis() + behaviourState.value.normalDurationSeconds * 1_000L
                } else null
                parkInSatellite(resolvedEvent.copy(initiallyExpanded = false), deadline)
                syncWindowSize()
                return@collect
            }

            // While a persistent tile is expanded, unrelated events must not replace it. Keep
            // additional live tiles in the satellite/queue and defer transient interruptions until
            // the user collapses the expanded content.
            if (expanded && existing != null && isPersistentTileEvent(existing)) {
                val incomingSystemType = (signal as? CutoutSignal.System)?.type
                if (isPersistentTileEvent(resolvedEvent) && resolvedEvent.call == null) {
                    updateLiveTileSnapshot(signal, resolvedEvent)
                    if (satelliteAllowed(existing, resolvedEvent)) {
                        if (satelliteEvent.value == null) {
                            parkInSatellite(resolvedEvent.copy(initiallyExpanded = false), null)
                        } else {
                            enqueueWaitingSatellite(resolvedEvent.copy(initiallyExpanded = false), null)
                        }
                    } else {
                        // If split layout cannot safely host another bubble, preserve the event
                        // and show it after collapse rather than violating the layout constraints.
                        enqueueDeferredExpandedEvent(resolvedEvent, incomingSystemType)
                    }
                } else if (!isPersistentTileEvent(resolvedEvent)) {
                    enqueueDeferredExpandedEvent(resolvedEvent, incomingSystemType)
                } else {
                    // Calls retain their established exclusive/urgent layout behavior.
                }
                return@collect
            }

            restoreSlotsOnCollapse = false

            val incomingSystemEventType =
                (signal as? CutoutSignal.System)?.type

            val existingSystemEventType =
                existing?.systemEventType ?: currentSystemEventType
            val sameSystemFamily =
                existing != null &&
                        existingSystemEventType != null &&
                        incomingSystemEventType != null &&
                        isSameSystemEventFamily(
                            existingSystemEventType,
                            incomingSystemEventType,
                        )

            if (sameSystemFamily) {
                // Preserve a live persistent satellite activity across related system-state updates.
                if (satelliteEvent.value?.let(::isPersistentTileEvent) != true) {
                    clearSatellite(promoteWaiting = true)
                }

                dismissJob?.cancel()
                currentDeadlineMs = null
            } else {
                demoteToSatellite(
                    existing,
                    resolvedEvent,
                    currentDeadlineMs,
                )
            }

            currentDeadlineMs = null
            if (
                currentSystemEventType == SystemEventType.CHARGING_STARTED &&
                incomingSystemEventType != SystemEventType.CHARGING_STARTED
            ) {
                ChargingBus.clearPreview()
            }
            currentSystemEventType = incomingSystemEventType

            forcedExpanded.value =
                if (isNoExpandLandscape) false else null

            expanded = autoExpand
            currentEvent.value = resolvedEvent

            forcedExpanded.value = if (isNoExpandLandscape) false else null
            expanded = autoExpand
            currentEvent.value = resolvedEvent
            syncWindowSize()
            // A music/call/assistant signal is only emitted while that tile is live, so pin it up rather than
            // starting the auto-dismiss timer — it stays for as long as playback / the call / assistant lasts.
            when (signal) {
                is CutoutSignal.Music -> {
                    musicPlaying = true
                    lastMusicEvent = resolvedEvent
                    dismissJob?.cancel()
                }

                is CutoutSignal.Call -> {
                    callActive = true
                    lastCallEvent = resolvedEvent
                    dismissJob?.cancel()
                }

                is CutoutSignal.Timer -> {
                    timerActive = true
                    lastTimerEvent = resolvedEvent
                    dismissJob?.cancel()
                }

                is CutoutSignal.Download -> {
                    downloadActive = true
                    lastDownloadEvent = resolvedEvent
                    dismissJob?.cancel()
                }

                is CutoutSignal.Assistant -> {
                    assistantActive = true
                    lastAssistantEvent = currentEvent.value
                    if (currentEvent.value?.assistant?.interactivePanel == true || expanded) {
                        dismissJob?.cancel()
                    } else {
                        scheduleDismiss()
                    }
                }

                else -> scheduleDismiss()
            }
            // Playback is now tracked (musicPlaying / lastMusicEvent), so if "Visible in player app"
            // is off and the playing app is on screen, hide the music cutout we just showed. It
            // returns via musicPillToReturnTo() once the user leaves that app.
            if (signal is CutoutSignal.Music && shouldHideForPlayerApp()) {
                playerAppHidden = true
                currentEvent.value = null
                removeOverlay()
            }
            if (signal is CutoutSignal.Call && shouldHideForPhoneApp()) {
                phoneAppHidden = true
                forcedExpanded.value = null
                expanded = false
                currentEvent.value = null
                syncWindowSize()
            }
        }
    }

    private fun updateLiveTileSnapshot(signal: CutoutSignal, event: IslandEvent) {
        when (signal) {
            is CutoutSignal.Music -> { musicPlaying = true; lastMusicEvent = event }
            is CutoutSignal.Call -> { callActive = true; lastCallEvent = event }
            is CutoutSignal.Timer -> { timerActive = true; lastTimerEvent = event }
            is CutoutSignal.Download -> { downloadActive = true; lastDownloadEvent = event }
            is CutoutSignal.Assistant -> { assistantActive = signal.active; lastAssistantEvent = event }
            else -> Unit
        }
    }

    private fun enqueueDeferredExpandedEvent(
        event: IslandEvent,
        systemEventType: SystemEventType?,
    ) {
        val index = deferredExpandedEvents.indexOfFirst { queued ->
            (event.notificationKey != null && queued.event.notificationKey == event.notificationKey) ||
                (systemEventType != null && queued.systemEventType != null &&
                    isSameSystemEventFamily(queued.systemEventType, systemEventType))
        }
        val deferred = DeferredOverlayEvent(event, systemEventType)
        if (index >= 0) deferredExpandedEvents[index] = deferred else deferredExpandedEvents.add(deferred)
    }

    /** Show a deferred interruption only after the expanded content has had time to collapse. */
    private fun showNextDeferredExpandedEvent(): Boolean {
        if (expanded || overlayHidden || deferredExpandedEvents.isEmpty()) return false
        val deferred = deferredExpandedEvents.removeAt(0)
        forcedExpanded.value = null
        expanded = false
        currentSystemEventType = deferred.systemEventType
        currentEvent.value = deferred.event.copy(initiallyExpanded = false)
        syncWindowSize()
        scheduleDismiss()
        return true
    }

    /** Pause auto-dismiss while expanded; on collapse either hide or return to the normal cutout. */
    private fun onExpandedChanged(isExpanded: Boolean) {
        if (!isExpanded && notificationTextExpanded.value) {
            notificationTextExpanded.value = false
            notificationTextExtraHeightDp.value = 0
        }
        val isNoExpandLandscape = currentOrientation == Configuration.ORIENTATION_LANDSCAPE &&
                (behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.NORMAL_ONLY ||
                        behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA)
        val targetExpanded = if (isNoExpandLandscape) false else isExpanded
        // The resting empty pill's "center" has no event to dismiss — just keep the window and
        // touchable region sized to whatever it's showing (collapsed pill vs. expanded grid).
        if (currentEvent.value == null) {
            expanded = targetExpanded
            // Sync the flashlight state when the center opens so a torch shortcut shows lit/unlit.
            if (targetExpanded) CenterShortcutExecutor.syncTorchState(context)
            syncWindowSize()
            return
        }
        val wasExpanded = expanded
        expanded = targetExpanded

        // Keep the conversational Assistant event alive when it is collapsed to the pill.
        // Its prompt/answer live on IslandEvent, not in the expanded composable's disposable state.
        if (!targetExpanded && currentEvent.value?.assistant?.interactivePanel == true) {
            if (assistantSettings.activationMode == com.vikram.expressiveisland.data.AssistantActivationMode.MANUAL &&
                assistantSettings.manualAutoHideEnabled
            ) {
                scheduleDismiss()
            } else {
                dismissJob?.cancel()
                currentDeadlineMs = null
            }
            syncWindowSize()
            return
        }

        if (!targetExpanded && restoreSlotsOnCollapse) {
            restoreSlotsOnCollapse = false
            if (behaviourState.value.expandedDisappearOnShrink) {
                dismissJob?.cancel()
                promoteSatelliteCollapsed()
            } else {
                restoreSlots()
            }
            // The slot restoration is immediate, but transient interruptions still wait until the
            // collapse animation has finished before taking over the main pill.
            windowResizeJob?.cancel()
            windowResizeJob = scope.launch {
                delay(WINDOW_SHRINK_DELAY_MS.milliseconds)
                showNextDeferredExpandedEvent()
            }
            return
        }

        when {
            targetExpanded -> {
                // Grow immediately.
                syncWindowSize()
                dismissJob?.cancel()
            }

            wasExpanded -> {
                // Do NOT immediately sync the collapsed dimensions.
                // Keep the expanded window alive until Compose finishes.
                windowResizeJob?.cancel()
                windowResizeJob = scope.launch {
                    delay(WINDOW_SHRINK_DELAY_MS.milliseconds)

                    if (!expanded && !overlayHidden) {
                        if (!showNextDeferredExpandedEvent()) syncWindowSize()
                    }

                    // Commit the settings-preview collapsed state only after the same animation
                    // window has elapsed. Publishing it earlier makes observePreviewPin resize
                    // the overlay while Compose is still drawing the expanded card.
                    if (!expanded && previewPinned && currentEvent.value?.id == -1L &&
                        currentEvent.value?.call != null
                    ) {
                        previewExpanded = false
                        forcedExpanded.value = false
                        IslandPreviewBus.setExpandedPreview(false)
                    }
                }

                when {
                    previewPinned -> Unit
                    isPinnedLiveTile() -> dismissJob?.cancel()

                    behaviourState.value.expandedDisappearOnShrink -> {
                        dismissJob?.cancel()
                        currentEvent.value = null
                    }

                    else -> scheduleDismiss()
                }
            }

            else -> {
                syncWindowSize()
                scheduleDismiss()
            }
        }
    }

    /**
     * Fire the current notification's tap action and dismiss the island, mirroring what tapping
     * the real notification does. A live tile is the exception: tapping it opens its app (the
     * dialer's in-call screen, the player) but leaves the pill up, since the call/playback is still
     * running and there'd otherwise be no way to bring the tile back. It stays until the call ends
     * or the user swipes it away.
     */
    /**
     * A tap on the resting (empty) pill. Its behaviour is the user's "On click" choice: [OPEN_APP]
     * launches the chosen app; [NONE] (and, for now, the reserved [OPEN_CENTER]) do nothing beyond
     * the press animation the pill already plays.
     */
    private fun onEmptyClick() {
        val behaviour = behaviourState.value
        runPersistentPillAction(behaviour.showsWhenEmptyClickAction, behaviour.showsWhenEmptyClickPackage)
    }

    private fun onEmptyDoubleClick() {
        val behaviour = behaviourState.value
        runPersistentPillAction(behaviour.persistentPillDoubleTapAction, behaviour.persistentPillDoubleTapPackage)
    }

    private fun onEmptyLongClick() {
        val behaviour = behaviourState.value
        runPersistentPillAction(behaviour.persistentPillHoldAction, behaviour.persistentPillHoldPackage)
    }

    private fun runPersistentPillAction(action: EmptyClickAction, packageName: String?) {
        if (action != EmptyClickAction.OPEN_CENTER) cameraHoleQuickActions.value = false
        when (action) {
            EmptyClickAction.NONE -> Unit
            EmptyClickAction.OPEN_APP -> {
                val launch = packageName?.let { context.packageManager.getLaunchIntentForPackage(it) }
                    ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) } ?: return
                runCatching { context.startActivity(launch) }
            }
            EmptyClickAction.OPEN_CENTER -> cameraHoleQuickActions.value = !cameraHoleQuickActions.value
            EmptyClickAction.CIRCLE_TO_SEARCH -> com.vikram.expressiveisland.overlay.CircleToSearchLauncher.trigger(context)
            EmptyClickAction.SCREENSHOT -> CenterShortcutExecutor.execute(
                CenterShortcut.Global(GlobalAction.SCREENSHOT),
                context,
            )
        }
    }

    /**
     * Run a shortcut tapped in the expanded center. The composable has already begun collapsing the
     * center as it calls this; for actions that capture or cover the screen (screenshot, power menu)
     * we give that collapse a beat to finish so the overlay isn't in the shot / behind the dialog.
     */
    private fun onCenterShortcut(shortcut: CenterShortcut) {
        cameraHoleQuickActions.value = false
        val settleFirst = shortcut is CenterShortcut.Global &&
                (shortcut.action == GlobalAction.SCREENSHOT || shortcut.action == GlobalAction.POWER_DIALOG)
        if (settleFirst) {
            scope.launch {
                delay(CENTER_ACTION_SETTLE_MS)
                CenterShortcutExecutor.execute(shortcut, context)
            }
        } else {
            CenterShortcutExecutor.execute(shortcut, context)
        }
    }

    /**
     * Opens the on-demand assistant only while the cutout has no active main or satellite event.
     * This is intentionally separate from the notification signal path so a tap never replaces a
     * notification, music session, call, timer, or another active tile.
     */
    private fun openAssistantPanel() {
        if (!behaviourState.value.cutoutEnabled ||
            previewPinned ||
            overlayHidden ||
            currentEvent.value != null ||
            satelliteEvent.value != null
        ) return

        val signal = CutoutSignal.Assistant(
            packageName = context.packageName,
            title = context.getString(R.string.tile_assistant),
            active = true,
        )
        val resolved = resolver.resolve(
            signal,
            customIcons,
            musicSettings,
            phoneSettings,
            timerSettings,
            assistantSettings,
            eventDynamicColor,
            eventDynamicColorRole,
            eventDynamicColorOpacity,
            eventAnimatedIcons,
            eventAnimatedIconLoops,
            eventColors,
            appearanceState.value.preferDynamicIconColor,
        )
        assistantConversation.clear()
        activeAssistantSessionId = UUID.randomUUID().toString()
        val panelEvent = resolved.copy(
            initiallyExpanded = true,
            assistant = resolved.assistant?.copy(
                displayAnswerInCutout = true,
                answerText = null,
                interactivePanel = true,
                conversation = emptyList(),
                sessions = assistantSessions.toList(),
                activeSessionId = activeAssistantSessionId,
            ),
        )
        dismissJob?.cancel()
        currentDeadlineMs = null
        currentSystemEventType = null
        forcedExpanded.value = null
        expanded = true
        currentEvent.value = panelEvent
        lastAssistantEvent = panelEvent
        assistantActive = true
        syncWindowSize()
    }

    private fun loadAssistantSessions(): List<AssistantChatSession> = runCatching {
        val raw = assistantSessionPrefs.getString("sessions", "[]") ?: "[]"
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull sessionLoop@ { index ->
            val item = array.optJSONObject(index) ?: return@sessionLoop null
            val turnsJson = item.optJSONArray("turns") ?: JSONArray()
            val turns = (0 until turnsJson.length()).mapNotNull turnLoop@ { turnIndex ->
                val turn = turnsJson.optJSONObject(turnIndex) ?: return@turnLoop null
                AssistantChatTurn(turn.optString("role"), turn.optString("content"))
            }
            AssistantChatSession(item.optString("id"), item.optString("title"), item.optLong("updatedAt"), turns)
        }
    }.getOrDefault(emptyList())

    private fun persistAssistantSessions() {
        val array = JSONArray()
        assistantSessions.sortedByDescending { it.updatedAt }.take(50).forEach { session ->
            array.put(JSONObject().put("id", session.id).put("title", session.title)
                .put("updatedAt", session.updatedAt).put("turns", JSONArray().apply {
                    session.turns.forEach { put(JSONObject().put("role", it.role).put("content", it.content)) }
                }))
        }
        assistantSessionPrefs.edit().putString("sessions", array.toString()).apply()
    }

    private fun saveActiveAssistantSession(latestPrompt: String? = null) {
        val id = activeAssistantSessionId ?: return
        if (assistantConversation.isEmpty()) return
        val title = assistantConversation.firstOrNull { it.role == "user" }?.content
            ?.take(64)?.ifBlank { "New chat" } ?: "New chat"
        val session = AssistantChatSession(id, title, System.currentTimeMillis(), assistantConversation.toList())
        assistantSessions.removeAll { it.id == id }
        assistantSessions.add(session)
        persistAssistantSessions()
    }

    private fun startNewAssistantChat() {
        val active = currentEvent.value ?: return
        if (active.assistant?.interactivePanel != true) return
        saveActiveAssistantSession()
        assistantConversation.clear()
        activeAssistantSessionId = UUID.randomUUID().toString()
        val updated = active.copy(assistant = active.assistant.copy(
            promptText = null, answerText = null, conversation = emptyList(),
            sessions = assistantSessions.toList(), activeSessionId = activeAssistantSessionId,
        ))
        currentEvent.value = updated
        lastAssistantEvent = updated
    }

    private fun restoreAssistantSession(sessionId: String) {
        val session = assistantSessions.firstOrNull { it.id == sessionId } ?: return
        val active = currentEvent.value ?: return
        if (active.assistant?.interactivePanel != true) return
        assistantConversation.clear()
        assistantConversation.addAll(session.turns)
        activeAssistantSessionId = session.id
        val lastPrompt = session.turns.lastOrNull { it.role == "user" }?.content
        val lastAnswer = session.turns.lastOrNull { it.role == "assistant" }?.content
        val updated = active.copy(assistant = active.assistant.copy(
            promptText = lastPrompt, answerText = lastAnswer,
            conversation = session.turns, sessions = assistantSessions.toList(), activeSessionId = activeAssistantSessionId,
        ))
        currentEvent.value = updated
        lastAssistantEvent = updated
    }

    private fun submitAssistantPrompt(prompt: String, onComplete: (String) -> Unit) {
        val active = currentEvent.value
        if (active?.assistant?.interactivePanel != true) {
            onComplete("Assistant panel is no longer active. Open it again and retry.")
            return
        }
        val requestSessionId = activeAssistantSessionId
        val history = assistantConversation.toList()
        assistantConversation += AssistantChatTurn("user", prompt)
        val assistantTurnIndex = assistantConversation.size
        assistantConversation += AssistantChatTurn("assistant", "Thinking…")
        val pendingConversation = assistantConversation.toList()
        val requestTurns = pendingConversation.toMutableList()
        currentEvent.value = active.copy(
            assistant = active.assistant.copy(
                promptText = prompt,
                answerText = "Thinking…",
                conversation = pendingConversation,
                sessions = assistantSessions.toList(),
            ),
        )
        lastAssistantEvent = currentEvent.value
        scope.launch {
            val result = runCatching {
                assistantGenerationClient.generate(prompt, history)
            }
            val answer = result.getOrElse { error ->
                when {
                    error.message?.contains("Unable to resolve host", ignoreCase = true) == true ->
                        "No internet connection. Check your network and try again."
                    error.message?.contains("timeout", ignoreCase = true) == true ->
                        "The request timed out. Try again or increase the request timeout."
                    else -> error.message ?: "Unable to generate a response. Check your provider settings."
                }
            }
            if (result.isSuccess && assistantGenerationClient.streamResponsesEnabled()) {
                val words = answer.split(Regex("\\s+")).filter { it.isNotBlank() }
                var visible = ""
                words.forEachIndexed { index, word ->
                    visible = if (visible.isEmpty()) word else "$visible $word"
                    if (activeAssistantSessionId == requestSessionId && assistantTurnIndex in assistantConversation.indices) {
                        assistantConversation[assistantTurnIndex] = AssistantChatTurn("assistant", visible)
                        val latest = currentEvent.value
                        if (latest?.assistant?.interactivePanel == true && latest.assistant.activeSessionId == requestSessionId) {
                            val updated = latest.copy(assistant = latest.assistant.copy(
                                answerText = visible,
                                conversation = assistantConversation.toList(),
                            ))
                            currentEvent.value = updated
                            lastAssistantEvent = updated
                        }
                    }
                    if (index < words.lastIndex) kotlinx.coroutines.delay(32L)
                }
            }
            val completedTurns = requestTurns.toMutableList().apply {
                val responseIndex = indexOfLast { it.role == "assistant" }
                if (responseIndex >= 0) this[responseIndex] = AssistantChatTurn("assistant", answer)
            }
            if (activeAssistantSessionId == requestSessionId) {
                if (assistantTurnIndex in assistantConversation.indices) {
                    assistantConversation[assistantTurnIndex] = AssistantChatTurn("assistant", answer)
                }
                saveActiveAssistantSession()
                val latest = currentEvent.value
                if (latest?.assistant?.interactivePanel == true && latest.assistant.activeSessionId == requestSessionId) {
                    val updated = latest.copy(
                        assistant = latest.assistant.copy(
                            answerText = answer,
                            conversation = assistantConversation.toList(),
                            sessions = assistantSessions.toList(),
                        ),
                    )
                    currentEvent.value = updated
                    lastAssistantEvent = updated
                }
            } else if (requestSessionId != null) {
                val title = completedTurns.firstOrNull { it.role == "user" }?.content?.take(64) ?: "New chat"
                assistantSessions.removeAll { it.id == requestSessionId }
                assistantSessions.add(AssistantChatSession(requestSessionId, title, System.currentTimeMillis(), completedTurns))
                persistAssistantSessions()
                val latest = currentEvent.value
                if (latest?.assistant?.interactivePanel == true) {
                    val refreshed = latest.copy(assistant = latest.assistant.copy(sessions = assistantSessions.toList()))
                    currentEvent.value = refreshed
                    lastAssistantEvent = refreshed
                }
            }
            onComplete(answer)
        }
    }

    private fun onActivate() {
        val intent = currentEvent.value?.contentIntent
        if (isPinnedLiveTile()) {
            dismissJob?.cancel()
            intent?.let(::sendPendingIntent)
            return
        }
        dismissIsland(NotificationDisposition.SETTLE)
        intent?.let(::sendPendingIntent)
    }

    /**
     * Swipe-to-dismiss: hide the island and, when it mirrors a real notification, clear that
     * notification from the system too (like swiping it away in the shade).
     */
    private fun onDismiss() {
        if (currentEvent.value?.assistant?.interactivePanel == true) {
            assistantActive = false
            lastAssistantEvent = null
        }
        dismissIsland(NotificationDisposition.DISCARD)
    }

    /** Fire one of the notification's action buttons, then dismiss the island. */
    private fun onAction(action: IslandAction) {
        // Settings previews are illustrative only; never dispatch or dismiss on their demo actions.
        if (previewPinned && currentEvent.value?.id == -1L) return
        // Timer actions act on the clock's own countdown notification. A destructive one (Reset / Stop)
        // ends the timer, so dismiss the pill right away for instant feedback — like a call's hang-up —
        // rather than letting it linger until the removed notification trips the auto-dismiss timer.
        // The others (Pause / Resume / Add 1 min) only change a running timer, so keep the pill up.
        if (currentEvent.value?.timer != null) {
            if (action.destructive) dismissIsland(NotificationDisposition.SETTLE)
            action.intent?.let(::sendPendingIntent)
            return
        }
        dismissIsland(NotificationDisposition.SETTLE)
        action.intent?.let(::sendPendingIntent)
    }

    /**
     * Send a typed reply through the action's intent by packing the text into the [RemoteInput]s
     * the action declared, then dismiss the island (the message is on its way).
     */
    private fun onReply(action: IslandAction, text: String) {
        val reply = action.reply ?: return
        val intent = action.intent ?: return
        dismissIsland(NotificationDisposition.SETTLE)
        val fillIn = Intent()
        val results = Bundle().apply { putCharSequence(reply.resultKey, text) }
        RemoteInput.addResultsToIntent(reply.remoteInputs.toTypedArray(), fillIn, results)
        sendPendingIntent(intent, fillIn)
    }

    /**
     * A reply field opened or closed. The overlay window is normally non-focusable so it never
     * steals input; while typing we clear that flag so the soft keyboard can reach the field, and
     * pause auto-dismiss so the island can't vanish mid-message.
     */
    private fun onReplyActive(active: Boolean) {
        if (active) dismissJob?.cancel()
        setFocusable(active)
    }

    private fun setFocusable(focusable: Boolean) {
        val view = composeView ?: return
        val params = layoutParams ?: return
        val flag = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        val newFlags = if (focusable) params.flags and flag.inv() else params.flags or flag
        if (newFlags != params.flags) {
            params.flags = newFlags
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    /**
     * Cancel any pending auto-dismiss and hide the island immediately. If the event being hidden was
     * a notification/system event that had briefly taken over from live music, return to the music
     * pill — but only after a short beat, so it eases back in rather than snapping in the instant the
     * interruption clears (which read as laggy). Re-checks playback after the delay in case it ended.
     */
    private fun dismissIsland(disposition: NotificationDisposition = NotificationDisposition.RELEASE) {
        val event = currentEvent.value
        // A persistent Torch tile behaves like an AOD surface: a dismiss gesture collapses it,
        // but cannot remove it while its persistence mode is active.
        if (event?.torchTile == true && torchTileSettings.alwaysOn) {
            dismissJob?.cancel()
            restoreSlotsOnCollapse = false
            forcedExpanded.value = false
            expanded = false
            currentEvent.value = event.copy(initiallyExpanded = false)
            syncWindowSize()
            return
        }
        dismissJob?.cancel()
        restoreSlotsOnCollapse = false
        forcedExpanded.value = null
        expanded = false
        val notificationKey = event?.notificationKey
        if (notificationKey != null) {
            when (disposition) {
                NotificationDisposition.RELEASE -> CutoutNotificationListenerService.release(
                    notificationKey
                )

                NotificationDisposition.SETTLE -> CutoutNotificationListenerService.settle(
                    notificationKey
                )

                NotificationDisposition.DISCARD -> CutoutNotificationListenerService.dismiss(
                    notificationKey
                )
            }
        }
        if (promoteSatelliteCollapsed()) return
        val dismissedChargingEvent = event?.systemEventType == SystemEventType.CHARGING_STARTED
        val returnToLive = livePillToReturnTo() != null
        currentEvent.value = null
        if (dismissedChargingEvent && event != null) {
            clearChargingPreviewAfterCollapse(event.id)
        }
        syncWindowSize()
        if (returnToLive) {
            dismissJob = scope.launch {
                delay(MUSIC_RETURN_DELAY_MS)
                livePillToReturnTo()?.let { pill ->
                    forcedExpanded.value = null
                    expanded = false
                    currentEvent.value = pill
                    syncWindowSize()
                }
            }
        }
    }

    /**
     * The collapsed live-tile pill to fall back to when an interrupting event is hidden, or null to
     * clear the island. A live call takes precedence over music. Each returns its pill only when the
     * hidden event wasn't a live pill itself, that tile is still live, and the tile is enabled.
     */
    private fun livePillToReturnTo(): IslandEvent? {
        callPillToReturnTo()?.let { return it }
        musicPillToReturnTo()?.let { return it }
        timerPillToReturnTo()?.let { return it }
        downloadPillToReturnTo()?.let { return it }
        val torch = lastTorchEvent?.takeIf { isPersistentTileActive(it) && !showingLiveTile() }
        if (torch != null) waitingSatelliteEvents.removeAll { it.event.torchTile }
        return torch?.copy(initiallyExpanded = false)
    }

    /** True while the shown event is itself a live tile (so we never "return" on top of one). */
    private fun showingLiveTile(): Boolean =
        isLiveTileEvent(currentEvent.value) || isLiveTileEvent(satelliteEvent.value)

    private fun isLiveTileEvent(event: IslandEvent?): Boolean = event?.let {
        it.media != null || it.call != null || it.timer != null || it.download != null || it.assistant?.interactivePanel == true || it.torchTile
    } == true

    /**
     * The app a signal came from, or null for a device-level event (which belongs to no app and is
     * governed by the Events screen instead).
     */
    private fun CutoutSignal.sourcePackage(): String? = when (this) {
        is CutoutSignal.Notification -> packageName
        is CutoutSignal.Music -> packageName
        is CutoutSignal.Call -> packageName
        is CutoutSignal.Timer -> packageName
        is CutoutSignal.Download -> packageName
        is CutoutSignal.Assistant -> packageName
        is CutoutSignal.System -> null
    }

    private fun musicPillToReturnTo(): IslandEvent? {
        if (!behaviourState.value.cutoutEnabled) return null
        if (showingLiveTile()) return null
        if (!musicPlaying) return null
        if (tileEnabled[DynamicTile.MUSIC] == false) return null
        // Stay hidden while the playing app is in the foreground and "Visible in player app" is off.
        if (shouldHideForPlayerApp()) return null
        return lastMusicEvent?.copy(initiallyExpanded = false)
    }

    private fun callPillToReturnTo(): IslandEvent? {
        if (!behaviourState.value.cutoutEnabled) return null
        if (showingLiveTile()) return null
        if (!callActive) return null
        if (tileEnabled[DynamicTile.PHONE] == false) return null
        // The dialer stays on the call bus even when muted, so don't bring its pill back.
        if (OnCallBus.state.value?.packageName in disabledApps) return null
        if (shouldHideForPhoneApp()) return null
        return lastCallEvent?.copy(initiallyExpanded = false)
    }

    private fun timerPillToReturnTo(): IslandEvent? {
        if (!behaviourState.value.cutoutEnabled) return null
        if (showingLiveTile()) return null
        if (!timerActive) return null
        if (tileEnabled[DynamicTile.TIMER] == false) return null
        return lastTimerEvent?.copy(initiallyExpanded = false)
    }

    private fun downloadPillToReturnTo(): IslandEvent? {
        if (!behaviourState.value.cutoutEnabled) return null
        if (showingLiveTile()) return null
        if (!downloadActive || tileEnabled[DynamicTile.DOWNLOAD] == false) return null
        return lastDownloadEvent?.copy(initiallyExpanded = false)
    }

    /**
     * Fired from an accessibility overlay (not a foreground activity), so on Android 14+ we must
     * explicitly opt the pending intent into starting an activity from the background, or the
     * launch is silently dropped.
     */
    private fun sendPendingIntent(intent: PendingIntent, fillIn: Intent? = null) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                    )
                    .toBundle()
                intent.send(context, 0, fillIn, null, null, null, options)
            } else {
                intent.send(context, 0, fillIn)
            }
        }.onFailure { Log.w(TAG, "Failed to send pending intent", it) }
    }

    private fun scheduleDismiss(preserveDeadlineMs: Long? = null) {
        dismissJob?.cancel()
        currentDeadlineMs = null
        // A settings preview is intentionally persistent; transient event timeout paths must
        // never collapse or clear it while the settings owner still holds the preview lease.
        if (previewPinned) return
        // Keep active media/calls/timers pinned. A manually opened Assistant panel is the
        // exception when its explicit auto-hide option is enabled.
        val autoHideManualAssistant =
            currentEvent.value?.assistant?.interactivePanel == true &&
                assistantSettings.activationMode == com.vikram.expressiveisland.data.AssistantActivationMode.MANUAL &&
                assistantSettings.manualAutoHideEnabled
        if (isPinnedLiveTile() && !autoHideManualAssistant) return

        // Capture both the event identity and its deadline. Unlock, notification and other transient
        // signals can arrive in the same frame; a timeout from the previous signal must never clear
        // or replace the event that won that race.
        val scheduledEventId = currentEvent.value?.id ?: return
        // A system event with its own duration override wins; everything else uses the global normal.
        val isTorchSystemEvent = currentSystemEventType == SystemEventType.FLASHLIGHT_ENABLED ||
            currentSystemEventType == SystemEventType.FLASHLIGHT_DISABLED
        if (currentSystemEventType == SystemEventType.FLASHLIGHT_DISABLED) {
            // The OFF transition is never a live tile; always dismiss it after three seconds.
        } else if (currentSystemEventType == SystemEventType.FLASHLIGHT_ENABLED &&
            !torchTileSettings.alwaysOn && torchTileSettings.timeoutSeconds <= 0
        ) {
            return
        }
        val seconds = when {
            currentSystemEventType == SystemEventType.FLASHLIGHT_DISABLED -> 3
            currentSystemEventType == SystemEventType.FLASHLIGHT_ENABLED && !torchTileSettings.alwaysOn ->
                torchTileSettings.timeoutSeconds
            currentEvent.value?.assistant?.interactivePanel == true &&
                assistantSettings.activationMode == com.vikram.expressiveisland.data.AssistantActivationMode.MANUAL ->
                assistantSettings.manualPillToHiddenTimeoutSeconds
            currentEvent.value?.assistant != null -> assistantSettings.pillTimeoutSeconds
            currentSystemEventType != null -> eventDurations[currentSystemEventType]
                ?: behaviourState.value.normalDurationSeconds
            else -> behaviourState.value.normalDurationSeconds
        }
        val deadlineMs = preserveDeadlineMs ?: (System.currentTimeMillis() + seconds * 1_000L)
        currentDeadlineMs = deadlineMs
        dismissJob = scope.launch {
            delay((deadlineMs - System.currentTimeMillis()).coerceAtLeast(0L))
            if (currentEvent.value?.id != scheduledEventId || currentDeadlineMs != deadlineMs) {
                Log.d(TAG, "Ignoring stale dismiss timeout for event=$scheduledEventId")
                return@launch
            }
            if (promoteSatelliteCollapsed()) return@launch
            val dismissedChargingEvent = currentSystemEventType == SystemEventType.CHARGING_STARTED
            if (currentEvent.value?.assistant?.interactivePanel == true &&
                assistantSettings.activationMode == com.vikram.expressiveisland.data.AssistantActivationMode.MANUAL &&
                assistantSettings.manualAutoHideEnabled
            ) {
                assistantActive = false
                lastAssistantEvent = null
            }
            if (currentEvent.value?.torchTile == true && torchTileSettings.timeoutSeconds > 0) {
                lastTorchEvent = null
                waitingSatelliteEvents.removeAll { it.event.torchTile }
            }
            val livePill = livePillToReturnTo()
            when {
                // Return to the pinned preview if settings is still open.
                previewPinned -> {
                    expanded = previewExpanded
                    forcedExpanded.value = previewExpanded
                    currentEvent.value = previewEventOrNull()
                }
                // A live tile outlived an interrupting event — fall back to its pill, collapsed.
                livePill != null -> {
                    expanded = false
                    forcedExpanded.value = null
                    currentEvent.value = livePill
                }

                else -> {
                    expanded = false
                    forcedExpanded.value = null
                    currentEvent.value = null
                }
            }
            currentDeadlineMs = null
            currentSystemEventType = null
            if (dismissedChargingEvent) {
                clearChargingPreviewAfterCollapse(scheduledEventId)
            }
            syncWindowSize()
        }
    }

    /**
     * Keep the demo state available while Compose animates the expanded island back to its pill.
     * Clearing it sooner makes the still-mounted expanded content fall back to the generic card.
     */
    private fun clearChargingPreviewAfterCollapse(dismissedEventId: Long) {
        scope.launch {
            delay(WINDOW_SHRINK_DELAY_MS)
            val activeEvent = currentEvent.value
            if (
                activeEvent?.id != dismissedEventId &&
                activeEvent?.systemEventType != SystemEventType.CHARGING_STARTED
            ) {
                ChargingBus.clearPreview()
            }
        }
    }

    private fun computeWindowGravity(): Int {
        if (currentOrientation != Configuration.ORIENTATION_LANDSCAPE) {
            return Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }
        return when (behaviourState.value.horizontalCutoutMode) {
            HorizontalCutoutMode.STICK_TO_CAMERA -> getLandscapeCameraGravity()
            else -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }
    }

    private fun isRotation270(): Boolean {
        @Suppress("DEPRECATION")
        val display = windowManager.defaultDisplay
        return display?.rotation == Surface.ROTATION_270
    }

    private fun getLandscapeCameraGravity(): Int {
        @Suppress("DEPRECATION")
        val display = windowManager.defaultDisplay
        return when (display?.rotation) {
            Surface.ROTATION_90 -> Gravity.LEFT or Gravity.CENTER_VERTICAL
            Surface.ROTATION_270 -> Gravity.RIGHT or Gravity.CENTER_VERTICAL
            else -> Gravity.LEFT or Gravity.CENTER_VERTICAL
        }
    }

    private fun getLandscapeCameraRotation(): Float {
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        }
        return when (display?.rotation) {
            Surface.ROTATION_90 -> 90f
            Surface.ROTATION_270 -> -90f
            else -> 0f
        }
    }

    private fun buildLayoutParams(): WindowManager.LayoutParams {
        @Suppress("DEPRECATION")
        val overlayType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        // A fixed band centred at the top, sized to hug the pill (see syncWindowSize) rather than span the
        // whole screen — so the areas either side stay free for the notification-shade pull, in landscape
        // too. Starts non-touchable (nothing showing) and becomes touchable only while the island is
        // visible (so tap-to-expand works).
        return WindowManager.LayoutParams(
            windowWidthPx(IslandLayout.DEFAULT),
            windowHeightPx(IslandLayout.DEFAULT),
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT,

            ).apply {
            // Let the assistant composer remain visible while the IME resizes the overlay viewport.
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            gravity = computeWindowGravity()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        }
    }

    private fun isSameSystemEventFamily(
        currentType: SystemEventType?,
        incomingType: SystemEventType?,
    ): Boolean {
        if (currentType == null || incomingType == null) return false

        return when (currentType) {
            SystemEventType.CHARGING_STARTED,
            SystemEventType.CHARGING_STOPPED,
            SystemEventType.CHARGING_COMPLETE,
            SystemEventType.BATTERY_LOW,
                ->
                incomingType == SystemEventType.CHARGING_STARTED ||
                        incomingType == SystemEventType.CHARGING_STOPPED ||
                        incomingType == SystemEventType.CHARGING_COMPLETE ||
                        incomingType == SystemEventType.BATTERY_LOW

            SystemEventType.WIFI_CONNECTED,
            SystemEventType.WIFI_DISCONNECTED,
                ->
                incomingType == SystemEventType.WIFI_CONNECTED ||
                        incomingType == SystemEventType.WIFI_DISCONNECTED

            SystemEventType.USB_MOUNTED,
            SystemEventType.USB_UNMOUNTED,
                ->
                incomingType == SystemEventType.USB_MOUNTED ||
                        incomingType == SystemEventType.USB_UNMOUNTED

            SystemEventType.DEVICE_LOCKED,
            SystemEventType.DEVICE_UNLOCKED,
                ->
                incomingType == SystemEventType.DEVICE_LOCKED ||
                        incomingType == SystemEventType.DEVICE_UNLOCKED

            SystemEventType.VPN_CONNECTED,
            SystemEventType.VPN_DISCONNECTED,
                ->
                incomingType == SystemEventType.VPN_CONNECTED ||
                        incomingType == SystemEventType.VPN_DISCONNECTED

            SystemEventType.ADB_CONNECTED,
            SystemEventType.ADB_DISCONNECTED,
                ->
                incomingType == SystemEventType.ADB_CONNECTED ||
                        incomingType == SystemEventType.ADB_DISCONNECTED

            SystemEventType.WIRELESS_DEBUGGING_CONNECTED,
            SystemEventType.WIRELESS_DEBUGGING_DISCONNECTED,
                ->
                incomingType == SystemEventType.WIRELESS_DEBUGGING_CONNECTED ||
                        incomingType == SystemEventType.WIRELESS_DEBUGGING_DISCONNECTED

            SystemEventType.BLUETOOTH_CONNECTED,
            SystemEventType.BLUETOOTH_DISCONNECTED,
                ->
                incomingType == SystemEventType.BLUETOOTH_CONNECTED ||
                        incomingType == SystemEventType.BLUETOOTH_DISCONNECTED

            SystemEventType.HOTSPOT_ENABLED,
            SystemEventType.HOTSPOT_DISABLED,
                ->
                incomingType == SystemEventType.HOTSPOT_ENABLED ||
                        incomingType == SystemEventType.HOTSPOT_DISABLED

            SystemEventType.AIRPLANE_MODE_ENABLED,
            SystemEventType.AIRPLANE_MODE_DISABLED,
                ->
                incomingType == SystemEventType.AIRPLANE_MODE_ENABLED ||
                        incomingType == SystemEventType.AIRPLANE_MODE_DISABLED

            SystemEventType.DND_ENABLED,
            SystemEventType.DND_DISABLED,
                ->
                incomingType == SystemEventType.DND_ENABLED ||
                        incomingType == SystemEventType.DND_DISABLED

            SystemEventType.BATTERY_SAVER_ENABLED,
            SystemEventType.BATTERY_SAVER_DISABLED,
                ->
                incomingType == SystemEventType.BATTERY_SAVER_ENABLED ||
                        incomingType == SystemEventType.BATTERY_SAVER_DISABLED

            SystemEventType.NFC_ENABLED,
            SystemEventType.NFC_DISABLED,
                ->
                incomingType == SystemEventType.NFC_ENABLED ||
                        incomingType == SystemEventType.NFC_DISABLED

            SystemEventType.LOCATION_ENABLED,
            SystemEventType.LOCATION_DISABLED,
                ->
                incomingType == SystemEventType.LOCATION_ENABLED ||
                        incomingType == SystemEventType.LOCATION_DISABLED

            SystemEventType.FLASHLIGHT_ENABLED,
            SystemEventType.FLASHLIGHT_DISABLED,
                ->
                incomingType == SystemEventType.FLASHLIGHT_ENABLED ||
                        incomingType == SystemEventType.FLASHLIGHT_DISABLED

            SystemEventType.DATA_SAVER_ENABLED,
            SystemEventType.DATA_SAVER_DISABLED,
                -> incomingType == SystemEventType.DATA_SAVER_ENABLED || incomingType == SystemEventType.DATA_SAVER_DISABLED

            SystemEventType.AUTO_ROTATE_ENABLED,
            SystemEventType.AUTO_ROTATE_DISABLED,
                -> incomingType == SystemEventType.AUTO_ROTATE_ENABLED || incomingType == SystemEventType.AUTO_ROTATE_DISABLED

            SystemEventType.THERMAL_WARNING,
            SystemEventType.THERMAL_NORMAL,
                -> incomingType == SystemEventType.THERMAL_WARNING || incomingType == SystemEventType.THERMAL_NORMAL

            SystemEventType.RINGER_NORMAL,
            SystemEventType.RINGER_VIBRATE,
            SystemEventType.RINGER_SILENT,
                ->
                incomingType == SystemEventType.RINGER_NORMAL ||
                        incomingType == SystemEventType.RINGER_VIBRATE ||
                        incomingType == SystemEventType.RINGER_SILENT
        }
    }

    private fun shouldAutoExpandSystemEvent(
        type: SystemEventType?,
    ): Boolean {
        return when (type) {
            SystemEventType.CHARGING_STARTED,
            SystemEventType.CHARGING_STOPPED,
            SystemEventType.CHARGING_COMPLETE,
            SystemEventType.BATTERY_LOW,

            SystemEventType.WIFI_CONNECTED,
            SystemEventType.WIFI_DISCONNECTED,

            SystemEventType.BLUETOOTH_CONNECTED,
            SystemEventType.BLUETOOTH_DISCONNECTED,

            SystemEventType.USB_MOUNTED,
            SystemEventType.USB_UNMOUNTED,

            SystemEventType.VPN_CONNECTED,
            SystemEventType.VPN_DISCONNECTED,

            SystemEventType.HOTSPOT_ENABLED,
            SystemEventType.HOTSPOT_DISABLED,

            SystemEventType.ADB_CONNECTED,
            SystemEventType.ADB_DISCONNECTED,

            SystemEventType.WIRELESS_DEBUGGING_CONNECTED,
            SystemEventType.WIRELESS_DEBUGGING_DISCONNECTED,

            SystemEventType.RINGER_NORMAL,
            SystemEventType.RINGER_VIBRATE,
            SystemEventType.RINGER_SILENT,

            SystemEventType.DEVICE_LOCKED,
            SystemEventType.DEVICE_UNLOCKED,

            SystemEventType.DATA_SAVER_ENABLED,
            SystemEventType.DATA_SAVER_DISABLED,
            SystemEventType.AUTO_ROTATE_ENABLED,
            SystemEventType.AUTO_ROTATE_DISABLED,
            SystemEventType.THERMAL_WARNING,
            SystemEventType.THERMAL_NORMAL,
                -> false

            else -> true
        }
    }

    private companion object {
        const val TAG = "IslandOverlay"
        const val WINDOW_MARGIN_DP = 24

        // Slack around the pill's touchable rectangle so its rounded edges, shadow and tap "boop"
        // scale stay tappable — kept small so the shade-pull area beside the pill stays free.
        const val TOUCH_MARGIN_DP = 12

        // A normal top-edge shade pull is much larger than this; this threshold prevents ordinary
        // pill taps from being interpreted as a shade gesture.
        const val PREVIEW_COLLAPSE_SWIPE_DISTANCE_DP = 40f
        const val SHADE_SWIPE_DISTANCE_DP = 48f
        const val SHADE_SWIPE_MAX_TIME_MS = 900L

        // Hold the (larger) expanded window size until the pill has finished its ~220ms collapse
        // animation, then shrink — so the collapse never clips and the freed area becomes tappable.
        const val WINDOW_SHRINK_DELAY_MS = 300L

        // Beat between a dismissed interruption fading out and the music pill easing back in, so the
        // hand-off doesn't feel like an instant, janky swap.
        const val MUSIC_RETURN_DELAY_MS = 350L

        // Let the center's collapse begin before a screen-capturing / screen-covering shortcut fires,
        // so the overlay isn't caught in the screenshot or left behind the power dialog.
        const val CENTER_ACTION_SETTLE_MS = 260L
    }
}

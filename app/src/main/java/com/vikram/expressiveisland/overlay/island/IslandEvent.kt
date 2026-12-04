package com.vikram.expressiveisland.overlay.island

import android.app.PendingIntent
import android.app.RemoteInput
import androidx.annotation.RawRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import com.vikram.expressiveisland.data.MiniCallTapAction
import com.vikram.expressiveisland.data.CutoutColor
import com.vikram.expressiveisland.data.DynamicRole
import com.vikram.expressiveisland.data.DownloadProgressStyle
import com.vikram.expressiveisland.data.DownloadPillProgressStyle
import com.vikram.expressiveisland.data.MusicButtonStyle
import com.vikram.expressiveisland.data.NotificationIconShape
import com.vikram.expressiveisland.data.AssistantChatTurn
import com.vikram.expressiveisland.data.AssistantChatSession
import com.vikram.expressiveisland.core.SystemEventType
import com.vikram.expressiveisland.core.AssistantInteractionMode
import com.vikram.expressiveisland.service.ProgressData

/**
 * A fully resolved, ready-to-render icon. Reducing every possible source (a Material
 * vector default, a user-picked image, or another app's launcher icon) to just two
 * cases keeps the [com.vikram.expressiveisland.overlay.DynamicIsland] composable trivial and free of Android plumbing.
 */
@Immutable
sealed interface IslandIcon {
    data class Vector(val image: ImageVector) : IslandIcon

    /**
     * A bitmap icon. Normally full-colour art that fills the badge (a launcher icon, a
     * notification's large icon). When [tint] is true it is instead a monochrome glyph — a
     * notification's small icon — so it is drawn glyph-sized and recoloured with the badge's ink,
     * like an [IslandIcon.Vector], rather than filling the disc with its own (often white) pixels.
     */
    data class Raster(val bitmap: ImageBitmap, val tint: Boolean = false) : IslandIcon

    /**
     * A Lottie animation from `res/raw`, played when the collapsed pill appears. Used for events that
     * read better as a motion beat than a static glyph (e.g. a padlock springing open for
     * [com.vikram.expressiveisland.core.SystemEventType.DEVICE_UNLOCKED]). [iterations] is how many
     * times to play ([com.airbnb.lottie.compose.LottieConstants.IterateForever] to loop). When
     * [clipStartFrame] / [clipEndFrame] are both set, only that frame range plays; otherwise the whole
     * composition does. [scale] multiplies the icon size (for artwork that sits small within its own
     * canvas — values > 1 render past the badge and are clipped to its circle), and [tint] recolours
     * every layer with the badge's glyph colour when true (so it follows the theme/accent like the
     * static icons), or leaves the animation's own colours when false.
     */
    data class Lottie(
        @param:RawRes val resId: Int,
        val iterations: Int = 1,
        val clipStartFrame: Int? = null,
        val clipEndFrame: Int? = null,
        val scale: Float = 1f,
        val tint: Boolean = false,
        val speed: Float = 1f,
    ) : IslandIcon
}

/**
 * Everything the island needs to show a single moment on screen. [label] is the primary
 * line (shown when expanded); [detail] is an optional secondary line (e.g. a notification
 * title). The collapsed island shows only the icon.
 */
@Immutable
data class IslandEvent(
    val id: Long,
    val icon: IslandIcon,
    val label: String,
    val detail: String? = null,
    val accent: Color,
    /**
     * When true the icon badge ignores [accent] and is drawn with a Material You role colour and
     * its matching "on" ink instead — the "Dynamic color for all events" option. System events only.
     */
    val useThemeColor: Boolean = false,
    /** Which Material You role tints the badge when [useThemeColor] is on. */
    val themeColorRole: DynamicRole = DynamicRole.PRIMARY,
    /** Opacity (0..1) of the role-coloured badge background when [useThemeColor] is on. */
    val themeColorOpacity: Float = 1f,
    /**
     * A user-chosen per-event colour that replaces the event's own [accent] on the badge (a faint
     * tinted disc behind a full-colour glyph, like the default look). Wins over [useThemeColor], so
     * recolouring one event overrides the global dynamic-colour role for it. Null keeps the default.
     */
    val colorOverride: CutoutColor? = null,
    /**
     * Overrides the icon container (the disc behind the glyph) with a user-chosen colour, filled at
     * full opacity with contrasting ink. Set by the dynamic tiles from their settings; null keeps the
     * default look (a faint [accent]-tinted disc behind an [accent] glyph, or the [useThemeColor] role).
     */
    val iconContainerColor: CutoutColor? = null,
    val initiallyExpanded: Boolean = false,
    /**
     * The user set "Normal only" for the posting app on the Apps screen: this pill has no expanded
     * state, so a tap opens the app via [contentIntent] instead of toggling it open. Same treatment
     * the phone tile gets by its nature, but chosen per app rather than implied by the tile.
     */
    val normalOnly: Boolean = false,
    /**
     * The tap action to run when the expanded island is tapped (a notification's content
     * intent). Null for events that have nothing to open (system events).
     */
    val contentIntent: PendingIntent? = null,
    /**
     * The originating notification's key, when this event mirrors one. Lets a swipe-to-dismiss
     * clear the real notification from the system, not just hide the pill. Null for everything else.
     */
    val notificationKey: String? = null,
    /** Shape selected for this notification's app icon and badge. */
    val notificationIconShape: NotificationIconShape = NotificationIconShape.CIRCLE,
    val notificationIconStrokeEnabled: Boolean = false,
    val notificationIconStrokeColor: CutoutColor? = null,
    /** The posting app's display name, resolved once while the notification is received. */
    val notificationAppName: String? = null,
    /** The notification's system post time, used to render its relative timestamp. */
    val notificationPostTimeMs: Long? = null,
    /** Optional action buttons shown as chips in the expanded island. */
    val actions: List<IslandAction> = emptyList(),
    /**
     * When non-null this is the music tile: the island shows album art on the collapsed pill and
     * playback controls when expanded (each gated by [MediaTileOptions]), reading live state from
     * [com.vikram.expressiveisland.core.NowPlayingBus]. Null for every other event.
     */
    val media: MediaTileOptions? = null,
    /**
     * When non-null this is the phone tile: the island shows the caller's photo on the collapsed
     * pill and the caller / duration / call actions when expanded (each gated by [CallTileOptions]),
     * reading live state from [com.vikram.expressiveisland.core.OnCallBus]. Null otherwise.
     */
    val call: CallTileOptions? = null,
    /**
     * When non-null this is the timer tile: the island shows a timer icon and the remaining time on
     * the collapsed pill, and the same plus its action buttons (Reset / Add 1 min) when expanded
     * (each gated by [TimerTileOptions]), reading the live countdown from
     * [com.vikram.expressiveisland.core.RunningTimerBus]. Null for every other event.
     */
    val timer: TimerTileOptions? = null,
    /** Non-null for the persistent download tile. */
    val download: DownloadTileOptions? = null,
    /**
     * When non-null this is the assistant tile: the island displays voice assistant speech/response text
     * in the cutout, capped at [maxCutoutHeightPercent] of screen height. Null otherwise.
     */
    val assistant: AssistantTileOptions? = null,
    /**
     * Contains the progress of this notification if it is a progress one.
     * Is null otherwise
     */
    val progressData: ProgressData? = null,
    /** The package name of the app that posted this event, if any. */
    val packageName: String? = null,
    /** The primary branding color extracted from the posting app's default launcher icon, if any. */
    val appColor: Color? = null,
    /** Original system-event type retained while this event moves between overlay slots. */
    val systemEventType: SystemEventType? = null,
    /** True when this event is the always-available persistent Torch tile. */
    val torchTile: Boolean = false,
)

/** Display options for the persistent download tile. */
data class DownloadTileOptions(
    val showText: Boolean = true,
    val showPercentage: Boolean = true,
    val showAppIcon: Boolean = false,
    val showProgress: Boolean = true,
    val immersiveProgress: Boolean = false,
    val progressStyle: DownloadProgressStyle = DownloadProgressStyle.LINEAR,
    val progressColor: CutoutColor? = null,
    val trackColor: CutoutColor? = null,
    val showPauseResume: Boolean = true,
    val showCancel: Boolean = true,
    val pillShowProgress: Boolean = true,
    val pillImmersiveProgress: Boolean = false,
    val pillProgressColor: CutoutColor? = null,
    val pillTrackColor: CutoutColor? = null,
    val actionButtonColor: CutoutColor? = null,
    val pillProgressStyle: DownloadPillProgressStyle = DownloadPillProgressStyle.CIRCULAR,
)

/** Which parts of the assistant tile to render (display text, max height). */
data class AssistantTileOptions(
    val displayAnswerInCutout: Boolean,
    val maxCutoutHeightPercent: Int,
    val answerText: String?,
    /** True for the on-demand conversational panel, rather than a mirrored assistant response. */
    val interactivePanel: Boolean = false,
    val interactionMode: AssistantInteractionMode = AssistantInteractionMode.UNKNOWN,
    val showMicButton: Boolean = true,
    val showPromptInput: Boolean = true,
    val showSendButton: Boolean = true,
    /** Last submitted prompt, retained in the event so collapsing/recomposing does not erase the chat. */
    val promptText: String? = null,
    /** Complete ordered conversation, retained by the event across island collapse/recomposition. */
    val conversation: List<AssistantChatTurn> = emptyList(),
    /** Recent and archived assistant chat sessions available from the history action. */
    val sessions: List<AssistantChatSession> = emptyList(),
    val activeSessionId: String? = null,
    /** User-selected background for the expanded interactive assistant panel. */
    val expandedBackgroundColor: CutoutColor? = null,
)

/** Which parts of the timer tile to render (and how its buttons look), per the tile's settings. */
data class TimerTileOptions(
    val showActions: Boolean,
    /** Fill of the Reset button. */
    val resetColor: CutoutColor,
    /** Fill of the "Add 1 min" button. */
    val addButtonColor: CutoutColor,
    /** A deterministic countdown used only by the settings preview when no real timer is running. */
    val previewRemainingSeconds: Int? = null,
)

/** Which parts of the phone tile to render (and how the call buttons look), per its settings. */
data class CallTileOptions(
    val showPhoto: Boolean,
    val showDuration: Boolean,
    val showActions: Boolean,
    /** Compact pill presentation is configured independently from expanded call content. */
    val miniShowPhoto: Boolean = showPhoto,
    val miniShowActions: Boolean = showActions,
    val miniShowDuration: Boolean = showDuration,
    /** Whether a newly detected call starts in the expanded presentation. */
    val defaultExpanded: Boolean = false,
    val incomingDefaultExpanded: Boolean = defaultExpanded,
    val outgoingDefaultExpanded: Boolean = defaultExpanded,
    val ongoingDefaultExpanded: Boolean = defaultExpanded,
    val incomingShowPhoto: Boolean = showPhoto,
    val outgoingShowPhoto: Boolean = showPhoto,
    val ongoingShowPhoto: Boolean = showPhoto,
    val incomingShowActions: Boolean = showActions,
    val outgoingShowActions: Boolean = showActions,
    val ongoingShowActions: Boolean = showActions,
    val incomingShowDuration: Boolean = showDuration,
    val outgoingShowDuration: Boolean = showDuration,
    val ongoingShowDuration: Boolean = showDuration,
    val incomingMiniShowPhoto: Boolean = miniShowPhoto,
    val outgoingMiniShowPhoto: Boolean = miniShowPhoto,
    val ongoingMiniShowPhoto: Boolean = miniShowPhoto,
    val incomingMiniShowActions: Boolean = miniShowActions,
    val outgoingMiniShowActions: Boolean = miniShowActions,
    val ongoingMiniShowActions: Boolean = miniShowActions,
    val incomingMiniShowDuration: Boolean = miniShowDuration,
    val outgoingMiniShowDuration: Boolean = miniShowDuration,
    val ongoingMiniShowDuration: Boolean = miniShowDuration,
    /** Use the taller two-row layout for an incoming (ringing) call instead of the compact single row. */
    val incomingExpandedLayout: Boolean,
    /** Fill of the hang-up / end-call button. */
    val hangUpColor: CutoutColor,
    /** Fill shared by every other call button. */
    val otherButtonColor: CutoutColor,
    val showButtonLabels: Boolean = true,
    val incomingAnswerColor: CutoutColor = CutoutColor.Dynamic(DynamicRole.PRIMARY),
    val incomingHangUpColor: CutoutColor = CutoutColor.Solid(0xFFEF4444),
    val expandedHangUpColor: CutoutColor = CutoutColor.Solid(0xFFEF4444),
    /** Independent compact-pill mode for each call lifecycle state. */
    val incomingMiniCall: Boolean = false,
    val outgoingMiniCall: Boolean = false,
    val ongoingMiniCall: Boolean = false,
    /** Tap behaviour for each compact-pill state. */
    val incomingMiniTapAction: MiniCallTapAction = MiniCallTapAction.EXPAND_ISLAND,
    val outgoingMiniTapAction: MiniCallTapAction = MiniCallTapAction.EXPAND_ISLAND,
    val ongoingMiniTapAction: MiniCallTapAction = MiniCallTapAction.EXPAND_ISLAND,
    /** Legacy aggregate for older event producers. */
    val miniCall: Boolean = false,
    val expandedPhotoBackground: Boolean = false,
    val expandedPhotoBlur: Boolean = true,
    val expandedPhotoBlurRadius: Float = 18f,
    /** Preview-only call state; never affects real call routing. */
    val previewOutgoing: Boolean = false,
    val previewOngoing: Boolean = false,
    /** Preview-only contact portrait used to exercise the photo visibility setting. */
    val previewPhoto: ImageBitmap? = null,
)

/** Which parts of the music tile to render (and how the controls look), per the tile's settings. */
data class MediaTileOptions(
    val showAlbumArt: Boolean,
    /** Spin the album art while playback is live, freezing it when paused. */
    val rotateAlbumArt: Boolean,
    /** Ring the album art, set apart from it by a small gap. */
    val albumArtStroke: Boolean = false,
    /** Colour of that ring; null falls back to the tile's accent. */
    val albumArtStrokeColor: CutoutColor? = null,
    val showControls: Boolean,
    /** Show the playback progress bar under the controls. */
    val showProgress: Boolean = false,
    /** Look of the previous / next (skip) buttons. */
    val skipStyle: MusicButtonStyle = MusicButtonStyle.DEFAULT,
    /** Look of the central play / pause button. */
    val playPauseStyle: MusicButtonStyle = MusicButtonStyle.DEFAULT,
    /** Forces a representative visualizer in settings previews without faking a media session. */
    val previewPlaying: Boolean = false,
)

/**
 * A single tappable action shown in the expanded island. A plain action fires [intent] on tap;
 * when [reply] is non-null the chip opens an inline text field and the typed text is sent through
 * [intent] instead.
 */
@Immutable
data class IslandAction(
    val label: String,
    val intent: PendingIntent? = null,
    val reply: IslandReply? = null,
    /** True for a destructive call action (hang up / end call / decline), so the phone tile can tint it apart. */
    val destructive: Boolean = false,
    /** True for an incoming call's answer / accept action, so the phone tile can render it as the take-call button. */
    val answer: Boolean = false,
)

/** Everything needed to send an inline reply through a notification action's intent. */
@Immutable
data class IslandReply(
    val resultKey: String,
    val remoteInputs: List<RemoteInput>,
    val hint: String?,
)

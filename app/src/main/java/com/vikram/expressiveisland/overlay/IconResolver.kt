package com.vikram.expressiveisland.overlay

import android.content.Context
import android.graphics.drawable.AdaptiveIconDrawable
import android.net.Uri
import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.graphics.Color
import com.airbnb.lottie.compose.LottieConstants
import com.vikram.expressiveisland.R
import com.vikram.expressiveisland.core.CutoutSignal
import com.vikram.expressiveisland.core.DynamicTile
import com.vikram.expressiveisland.core.SystemEventType
import com.vikram.expressiveisland.data.AssistantTileSettings
import com.vikram.expressiveisland.data.DownloadTileSettings
import com.vikram.expressiveisland.data.CutoutColor
import com.vikram.expressiveisland.data.DynamicRole
import com.vikram.expressiveisland.data.IconSource
import com.vikram.expressiveisland.data.MusicTileSettings
import com.vikram.expressiveisland.data.NotificationIconMode
import com.vikram.expressiveisland.data.NotificationIconShape
import com.vikram.expressiveisland.data.PhoneTileSettings
import com.vikram.expressiveisland.data.TimerTileSettings
import com.vikram.expressiveisland.overlay.island.AssistantTileOptions
import com.vikram.expressiveisland.overlay.island.CallTileOptions
import com.vikram.expressiveisland.overlay.island.DownloadTileOptions
import com.vikram.expressiveisland.overlay.island.IslandAction
import com.vikram.expressiveisland.overlay.island.IslandEvent
import com.vikram.expressiveisland.overlay.island.IslandIcon
import com.vikram.expressiveisland.overlay.island.IslandReply
import com.vikram.expressiveisland.overlay.island.MediaTileOptions
import com.vikram.expressiveisland.overlay.island.TimerTileOptions
import java.util.concurrent.atomic.AtomicLong

/**
 * The Lottie animation to use for events that read better as motion than a static glyph, or null for
 * events that have none. A top-level extension (not a member of [SystemEventType]) so the enum stays a
 * pure domain type, while both the overlay and the settings preview can share this single mapping.
 */
fun SystemEventType.animatedIcon(): IslandIcon.Lottie? = when (this) {
    // Hold on the "closed" frame (frame 0) while the device is locked so the cutout shows the locked
    // state persistently until the screen is unlocked.
    SystemEventType.DEVICE_LOCKED -> IslandIcon.Lottie(
        R.raw.unlock,
        clipStartFrame = 0,
        clipEndFrame = 0,
        tint = true,
    )

    // Play briskly and hold on the "open" frame (25 of 80): motion starts at frame 5 and reaches the
    // open paddle state at frame 25. Starting at frame 5 with speed 2f snaps the paddle open the instant
    // the phone unlocks without dead latency. Tinted to follow the badge glyph colour.
    SystemEventType.DEVICE_UNLOCKED -> IslandIcon.Lottie(
        R.raw.unlock,
        clipStartFrame = 5,
        clipEndFrame = 25,
        speed = 2f,
        tint = true,
    )
    // A charging bolt that loops for as long as the cutout is shown. It sits small within its own
    // canvas, so scale it up, and tint it to the badge colour so it follows the theme/accent.
    SystemEventType.CHARGING_STARTED -> IslandIcon.Lottie(
        R.raw.charging,
        iterations = LottieConstants.IterateForever,
        scale = 4f,
        tint = true,
    )

    else -> null
}

/**
 * Whether this event's animation loops by default — mirrors its [animatedIcon]'s own iterations, so
 * the per-event "Loop" toggle starts from the built-in behaviour (charging loops, unlock plays once).
 */
fun SystemEventType.animationLoopsByDefault(): Boolean =
    animatedIcon()?.iterations == LottieConstants.IterateForever

/**
 * Turns a source-agnostic [CutoutSignal] into a renderable [com.vikram.expressiveisland.overlay.island.IslandEvent], applying the user's icon
 * overrides and rasterising whatever art the signal carried. This is the one place that loads
 * drawables, the package manager, and the content resolver, so all the "impure" resolution lives
 * here. A notification's source package makes its launcher and adaptive icon available without
 * broad package visibility.
 */
class IconResolver(private val context: Context) {

    private val idGenerator = AtomicLong(0L)

    fun resolve(
        signal: CutoutSignal,
        customIcons: Map<SystemEventType, IconSource>,
        musicSettings: MusicTileSettings,
        phoneSettings: PhoneTileSettings,
        timerSettings: TimerTileSettings,
        assistantSettings: AssistantTileSettings = AssistantTileSettings(),
        dynamicEventColor: Boolean = false,
        dynamicEventColorRole: DynamicRole = DynamicRole.PRIMARY,
        dynamicEventColorOpacity: Float = 1f,
        animatedIconEnabled: Map<SystemEventType, Boolean> = emptyMap(),
        animatedIconLoop: Map<SystemEventType, Boolean> = emptyMap(),
        eventColorOverrides: Map<SystemEventType, CutoutColor> = emptyMap(),
        preferDynamicIconColor: Boolean = false,
        notificationIconMode: NotificationIconMode = NotificationIconMode.AUTOMATIC,
        notificationIconShape: NotificationIconShape = NotificationIconShape.CIRCLE,
        downloadSettings: DownloadTileSettings = DownloadTileSettings(),
    ): IslandEvent = when (signal) {
        is CutoutSignal.Notification -> resolveNotification(
            signal,
            dynamicEventColor,
            dynamicEventColorRole,
            dynamicEventColorOpacity,
            preferDynamicIconColor,
            notificationIconMode,
            notificationIconShape,
        )

        is CutoutSignal.System -> resolveSystem(
            signal.type,
            customIcons,
            dynamicEventColor,
            dynamicEventColorRole,
            dynamicEventColorOpacity,
            animatedIconEnabled,
            animatedIconLoop,
            eventColorOverrides,
        )

        is CutoutSignal.Music -> resolveMusic(signal, musicSettings)
        is CutoutSignal.Call -> resolveCall(signal, phoneSettings)
        is CutoutSignal.Timer -> resolveTimer(signal, timerSettings)
        is CutoutSignal.Download -> resolveDownload(signal, downloadSettings)
        is CutoutSignal.Assistant -> resolveAssistant(signal, assistantSettings)
    }

    private fun resolveNotification(
        signal: CutoutSignal.Notification,
        dynamicEventColor: Boolean,
        dynamicEventColorRole: DynamicRole,
        dynamicEventColorOpacity: Float,
        preferDynamicIconColor: Boolean,
        notificationIconMode: NotificationIconMode,
        notificationIconShape: NotificationIconShape,
    ): IslandEvent {
        val icon = signal.notificationIcon(preferDynamicIconColor, notificationIconMode)
            ?: IslandIcon.Vector(Icons.Rounded.Notifications)

        val title = signal.title?.takeIf { it.isNotBlank() }
        val text = signal.text?.takeIf { it.isNotBlank() }
        return IslandEvent(
            id = idGenerator.incrementAndGet(),
            icon = icon,
            // Expanded shows the notification's title and text; the icon conveys the app. A
            // notification with no title promotes its text to the primary line rather than
            // leaving the island to name the app it came from.
            label = title ?: text ?: context.getString(R.string.island_notification),
            detail = if (title != null) text else null,
            accent = NOTIFICATION_ACCENT,
            // A notification badge is a monochrome glyph far more often than a system event's is
            // art, so it follows "Dynamic color for all events" too when that is on.
            useThemeColor = dynamicEventColor,
            themeColorRole = dynamicEventColorRole,
            themeColorOpacity = dynamicEventColorOpacity,
            contentIntent = signal.contentIntent,
            notificationKey = signal.key,
            notificationIconShape = notificationIconShape,
            notificationAppName = NotificationHeaderResolver.resolveAppName(
                context = context,
                packageName = signal.packageName,
            ),
            notificationPostTimeMs = NotificationHeaderResolver.resolvePostTimeMs(signal.postTimeMs),
            progressData = signal.progressData,
            actions = signal.actions.map { action ->
                IslandAction(
                    label = action.title,
                    intent = action.intent,
                    reply = action.reply?.let {
                        IslandReply(it.resultKey, it.remoteInputs, it.hint)
                    },
                )
            },
        )
    }

    /**
     * Resolves notification artwork according to Behaviour > Notifications. Explicit modes have
     * predictable fallbacks, so an unavailable launcher or monochrome asset never leaves a blank
     * badge. Automatic chooses the best available artwork and honours the existing dynamic-colour
     * preference when it is enabled.
     */
    private fun CutoutSignal.Notification.notificationIcon(
        preferDynamicColor: Boolean,
        mode: NotificationIconMode,
    ): IslandIcon? {
        val appDrawable = runCatching {
            context.packageManager.getApplicationIcon(packageName)
        }.getOrNull()
        val adaptiveMonochrome = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            (appDrawable as? AdaptiveIconDrawable)?.monochrome
        } else null
        val monochromeAppIcon = adaptiveMonochrome?.let { IslandIcon.Raster(it.toImageBitmap(), tint = true) }
        val notificationSmallIcon = smallIcon?.loadImageBitmapOrNull(context)?.let { IslandIcon.Raster(it, tint = true) }
        val notificationLargeIcon = largeIcon?.loadImageBitmapOrNull(context)?.let { IslandIcon.Raster(it) }
        val originalAppIcon = appDrawable?.let { IslandIcon.Raster(it.toImageBitmap()) }

        return when (mode) {
            NotificationIconMode.ORIGINAL -> originalAppIcon
                ?: notificationLargeIcon
                ?: monochromeAppIcon
                ?: notificationSmallIcon
            NotificationIconMode.MONOCHROME -> monochromeAppIcon
                ?: notificationSmallIcon
                ?: IslandIcon.Vector(Icons.Rounded.Notifications)
            NotificationIconMode.AUTOMATIC -> if (preferDynamicColor) {
                monochromeAppIcon ?: notificationSmallIcon ?: originalAppIcon ?: notificationLargeIcon
            } else {
                originalAppIcon ?: notificationLargeIcon ?: monochromeAppIcon ?: notificationSmallIcon
            }
        }
    }

    private fun resolveMusic(signal: CutoutSignal.Music, settings: MusicTileSettings): IslandEvent {
        // The collapsed pill normally shows album art; the note glyph stands in when the session
        // carries none (or the user turned art off). Deliberately not the player's launcher icon:
        // resolving that would mean asking the system which apps are installed.
        val title = signal.title?.takeIf { it.isNotBlank() }
        return IslandEvent(
            id = idGenerator.incrementAndGet(),
            icon = IslandIcon.Vector(DynamicTile.MUSIC.defaultIcon),
            // Track title on the primary line, artist on the secondary line — both from the media
            // session itself, so an unnamed track falls back to "Music" rather than a package id.
            label = title ?: context.getString(DynamicTile.MUSIC.labelRes),
            detail = signal.artist?.takeIf { it.isNotBlank() },
            accent = Color(DynamicTile.MUSIC.accent),
            contentIntent = signal.contentIntent,
            media = MediaTileOptions(
                showAlbumArt = settings.showAlbumArt,
                rotateAlbumArt = settings.rotateAlbumArt,
                albumArtStroke = settings.albumArtStroke,
                albumArtStrokeColor = settings.albumArtStrokeColor,
                showControls = settings.showControls,
                showProgress = settings.showProgress,
                skipStyle = settings.skipButton,
                playPauseStyle = settings.playPauseButton,
            ),
        )
    }

    private fun resolveCall(signal: CutoutSignal.Call, settings: PhoneTileSettings): IslandEvent {
        // The live contact photo comes from OnCallBus; this icon is only the no-photo fallback, so a
        // person avatar reads as "a contact" (the Google-dialer default look) better than a handset.
        return IslandEvent(
            id = idGenerator.incrementAndGet(),
            icon = IslandIcon.Vector(Icons.Rounded.Person),
            label = signal.callerLabel,
            accent = Color(DynamicTile.PHONE.accent),
            iconContainerColor = settings.iconContainerColor,
            contentIntent = signal.contentIntent,
            // Deliberately no notificationKey: a swipe should hide the pill, never cancel the
            // dialer's own call notification (which wouldn't end the call and would just re-post).
            actions = signal.actions.map { action ->
                IslandAction(
                    label = action.title,
                    intent = action.intent,
                    destructive = isHangUpLabel(action.title),
                    answer = isAnswerLabel(action.title),
                )
            },
            call = CallTileOptions(
                showPhoto = settings.showPhoto,
                showDuration = settings.showDuration,
                showActions = settings.showActions,
                miniShowPhoto = settings.miniShowPhoto,
                miniShowActions = settings.miniShowActions,
                miniShowDuration = settings.miniShowDuration,
                defaultExpanded = if (signal.ongoing) settings.ongoingDefaultCallUiExpanded else settings.incomingDefaultCallUiExpanded,
                incomingDefaultExpanded = settings.incomingDefaultCallUiExpanded,
                incomingShowPhoto = settings.incomingShowPhoto,
                incomingShowActions = settings.incomingShowActions,
                incomingShowDuration = settings.incomingShowDuration,
                incomingMiniShowPhoto = settings.incomingMiniShowPhoto,
                incomingMiniShowActions = settings.incomingMiniShowActions,
                incomingMiniShowDuration = settings.incomingMiniShowDuration,
                outgoingDefaultExpanded = settings.outgoingDefaultCallUiExpanded,
                outgoingShowPhoto = settings.outgoingShowPhoto,
                outgoingShowActions = settings.outgoingShowActions,
                outgoingShowDuration = settings.outgoingShowDuration,
                outgoingMiniShowPhoto = settings.outgoingMiniShowPhoto,
                outgoingMiniShowActions = settings.outgoingMiniShowActions,
                outgoingMiniShowDuration = settings.outgoingMiniShowDuration,
                ongoingDefaultExpanded = settings.ongoingDefaultCallUiExpanded,
                ongoingShowPhoto = settings.ongoingShowPhoto,
                ongoingShowActions = settings.ongoingShowActions,
                ongoingShowDuration = settings.ongoingShowDuration,
                ongoingMiniShowPhoto = settings.ongoingMiniShowPhoto,
                ongoingMiniShowActions = settings.ongoingMiniShowActions,
                ongoingMiniShowDuration = settings.ongoingMiniShowDuration,
                incomingExpandedLayout = true,
                hangUpColor = settings.hangUpColor,
                otherButtonColor = settings.otherButtonColor,
                showButtonLabels = settings.showButtonLabels,
                incomingAnswerColor = settings.incomingAnswerColor,
                incomingHangUpColor = settings.incomingHangUpColor,
                expandedHangUpColor = settings.expandedHangUpColor,
                miniCall = settings.miniCall,
                incomingMiniCall = settings.incomingMiniCall,
                outgoingMiniCall = settings.outgoingMiniCall,
                ongoingMiniCall = settings.ongoingMiniCall,
                incomingMiniTapAction = settings.incomingMiniTapAction,
                outgoingMiniTapAction = settings.outgoingMiniTapAction,
                ongoingMiniTapAction = settings.ongoingMiniTapAction,
                expandedPhotoBackground = settings.expandedPhotoBackground,
                expandedPhotoBlur = settings.expandedPhotoBlur,
                expandedPhotoBlurRadius = settings.expandedPhotoBlurRadius,
            ),
        )
    }

    /**
     * Map a timer notification's own buttons to island chips verbatim — real labels and intents — so
     * they always match what the notification shows (Google Clock renders "Pause" / "Add 1 min" while
     * running and "Resume" / "Reset" while paused). A reset / stop / delete button is tinted apart via
     * [isResetLabel]. Public so the overlay can re-map them live as the timer's buttons change.
     */
    fun timerActions(actions: List<CutoutSignal.Notification.Action>): List<IslandAction> =
        actions.take(3).map { action ->
            IslandAction(
                label = action.title,
                intent = action.intent,
                destructive = isResetLabel(action.title),
            )
        }

    private fun resolveTimer(signal: CutoutSignal.Timer, settings: TimerTileSettings): IslandEvent {
        return IslandEvent(
            id = idGenerator.incrementAndGet(),
            icon = IslandIcon.Vector(DynamicTile.TIMER.defaultIcon),
            label = signal.label?.takeIf { it.isNotBlank() }
                ?: context.getString(DynamicTile.TIMER.labelRes),
            accent = Color(DynamicTile.TIMER.accent),
            iconContainerColor = settings.iconContainerColor,
            contentIntent = signal.contentIntent,
            // Deliberately no notificationKey: a swipe should hide the pill, never cancel the clock's
            // own timer notification (which wouldn't stop the timer and would just re-post).
            actions = timerActions(signal.actions),
            timer = TimerTileOptions(
                showActions = settings.showActions,
                resetColor = settings.resetColor,
                addButtonColor = settings.addButtonColor,
            ),
        )
    }

    private fun downloadActions(
        actions: List<CutoutSignal.Notification.Action>,
        settings: DownloadTileSettings,
    ): List<IslandAction> {
        val pauseResume = if (settings.showPauseResume) actions.firstOrNull { action ->
            val label = action.title.lowercase()
            label.contains("pause") || label.contains("resume") || label.contains("continue")
        } else null
        val cancel = if (settings.showCancel) actions.firstOrNull { action ->
            val label = action.title.lowercase()
            label.contains("cancel") || label.contains("abort") || label == "stop" || label.startsWith("stop ")
        } else null
        return listOfNotNull(
            pauseResume?.let { IslandAction(label = it.title, intent = it.intent) },
            cancel?.let { IslandAction(label = it.title, intent = it.intent, destructive = true) },
        )
    }

    private fun resolveDownload(
        signal: CutoutSignal.Download,
        settings: DownloadTileSettings,
    ): IslandEvent {
        val title = signal.title?.takeIf { it.isNotBlank() }
        return IslandEvent(
            id = idGenerator.incrementAndGet(),
            icon = if (settings.showAppIcon) {
                runCatching { context.packageManager.getApplicationIcon(signal.packageName).toImageBitmap() }
                    .getOrNull()?.let(IslandIcon::Raster)
                    ?: settings.icon?.toIslandIconOrNull()
                    ?: IslandIcon.Vector(DynamicTile.DOWNLOAD.defaultIcon)
            } else settings.icon?.toIslandIconOrNull()
                ?: IslandIcon.Vector(DynamicTile.DOWNLOAD.defaultIcon),
            label = title ?: context.getString(DynamicTile.DOWNLOAD.labelRes),
            detail = signal.text?.takeIf { settings.showText && it.isNotBlank() },
            accent = Color(DynamicTile.DOWNLOAD.accent),
            iconContainerColor = if (settings.showAppIcon) null else settings.iconContainerColor,
            contentIntent = signal.contentIntent,
            progressData = signal.progressData,
            download = DownloadTileOptions(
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
                pillProgressColor = settings.pillProgressColor,
                pillTrackColor = settings.pillTrackColor,
                actionButtonColor = settings.actionButtonColor,
                pillProgressStyle = settings.pillProgressStyle,
            ),
            actions = downloadActions(signal.actions, settings),
            packageName = signal.packageName,
        )
    }

    private fun resolveAssistant(
        signal: CutoutSignal.Assistant,
        settings: AssistantTileSettings,
    ): IslandEvent {
        val defaultLabel = context.getString(DynamicTile.ASSISTANT.labelRes)
        val rawTitle = signal.title?.takeIf { it.isNotBlank() }
        val rawText = signal.text?.takeIf { it.isNotBlank() }

        val label = defaultLabel
        val answerText = when {
            rawText != null && !rawText.equals(defaultLabel, ignoreCase = true) -> rawText
            rawTitle != null && !rawTitle.equals(defaultLabel, ignoreCase = true) -> rawTitle
            else -> null
        }

        val icon: IslandIcon = if (settings.useAnimatedIcon) {
            IslandIcon.Lottie(
                resId = R.raw.assistant_sparkles,
                iterations = LottieConstants.IterateForever,
                scale = 1.6f,
                tint = true,
            )
        } else {
            IslandIcon.Vector(DynamicTile.ASSISTANT.defaultIcon)
        }

        return IslandEvent(
            id = idGenerator.incrementAndGet(),
            icon = icon,
            label = label,
            detail = answerText,
            accent = Color(DynamicTile.ASSISTANT.accent),
            iconContainerColor = settings.iconContainerColor,
            contentIntent = signal.contentIntent,
            initiallyExpanded = settings.displayAnswerInCutout,
            assistant = AssistantTileOptions(
                displayAnswerInCutout = settings.displayAnswerInCutout,
                maxCutoutHeightPercent = settings.maxCutoutHeightPercent,
                answerText = answerText,
                interactionMode = signal.interactionMode,
                showMicButton = settings.showAssistantMicButton,
                showPromptInput = settings.showAssistantPromptInput,
                showSendButton = settings.showAssistantSendButton && settings.showAssistantPromptInput,
                expandedBackgroundColor = settings.expandedBackgroundColor,
            ),
        )
    }

    /** Best-effort match for a timer's reset / stop / delete button by its label, to tint it apart. */
    private fun isResetLabel(label: String): Boolean {
        val normalised = label.lowercase()
        return RESET_KEYWORDS.any { normalised.contains(it) }
    }

    /**
     * Best-effort match for a call's hang-up / end-call / decline button by its label. A call
     * notification carries no machine-readable flag marking which action ends the call, so we key
     * off the label; failing to match simply leaves that button on the shared "other" colour.
     */
    private fun isHangUpLabel(label: String): Boolean {
        val normalised = label.lowercase()
        return HANG_UP_KEYWORDS.any { normalised.contains(it) }
    }

    /**
     * Best-effort match for an incoming call's answer / accept button by its label, mirroring
     * [isHangUpLabel]; failing to match simply leaves the tile without a dedicated take-call button.
     */
    private fun isAnswerLabel(label: String): Boolean {
        val normalised = label.lowercase()
        return ANSWER_KEYWORDS.any { normalised.contains(it) }
    }

    private fun resolveSystem(
        type: SystemEventType,
        customIcons: Map<SystemEventType, IconSource>,
        dynamicEventColor: Boolean,
        dynamicEventColorRole: DynamicRole,
        dynamicEventColorOpacity: Float,
        animatedIconEnabled: Map<SystemEventType, Boolean>,
        animatedIconLoop: Map<SystemEventType, Boolean>,
        eventColorOverrides: Map<SystemEventType, CutoutColor>,
    ): IslandEvent {
        // A user override always wins; otherwise events with an animation (charging / unlock) use it
        // when the "Animated icon" toggle is on — looping per the "Loop" toggle — and every other
        // event (or a disabled animation) falls back to the static default glyph.
        val animated = type.animatedIcon()?.takeIf { animatedIconEnabled[type] ?: true }?.copy(
            iterations = if (animatedIconLoop[type] ?: type.animationLoopsByDefault()) {
                LottieConstants.IterateForever
            } else {
                1
            },
        )
        val icon = customIcons[type]?.toIslandIconOrNull()
            ?: animated
            ?: IslandIcon.Vector(type.defaultIcon)
        return IslandEvent(
            id = idGenerator.incrementAndGet(),
            icon = icon,
            label = context.getString(type.labelRes),
            accent = Color(type.accent),
            useThemeColor = dynamicEventColor,
            themeColorRole = dynamicEventColorRole,
            themeColorOpacity = dynamicEventColorOpacity,
            colorOverride = eventColorOverrides[type],
            systemEventType = type,
        )
    }

    /** Resolves the chosen override into a renderable icon, or null to fall back to the default. */
    private fun IconSource.toIslandIconOrNull(): IslandIcon? = when (this) {
        is IconSource.Image ->
            Uri.parse(uri).loadImageBitmapOrNull(context)?.let(IslandIcon::Raster)

        is IconSource.Material ->
            MaterialIconCatalog.iconFor(iconName)?.let(IslandIcon::Vector)
    }

    private companion object {
        val NOTIFICATION_ACCENT = Color(0xFF38BDF8)

        // Lower-cased substrings that mark a call's end/decline action. English-led (most dialers'
        // notifications localise to the device language, but English covers the common case); the
        // phrases avoid false hits like "send" that a bare "end" would catch.
        val HANG_UP_KEYWORDS =
            listOf("hang up", "hangup", "hang-up", "end call", "decline", "reject", "cancel call", "cancel")

        // Lower-cased substrings marking an incoming call's answer/accept action, so the tile can
        // render it as the take-call button (mirrors HANG_UP_KEYWORDS; English covers the common case).
        val ANSWER_KEYWORDS = listOf("answer", "accept", "pick up", "pickup", "take call")

        // Lower-cased substrings marking a timer's reset/terminate action, so it can be tinted apart.
        // "stop" and "delete" cover the common clock apps; "pause" is deliberately excluded (it isn't
        // a reset, so it takes the shared "other" colour like Add 1 min).
        val RESET_KEYWORDS = listOf("reset", "stop", "delete", "cancel", "dismiss")
    }
}

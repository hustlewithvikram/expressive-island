package com.vikram.expressiveisland.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vikram.expressiveisland.data.BehaviourPreferences.Companion.HIDE_IN_LANDSCAPE
import com.vikram.expressiveisland.data.BehaviourPreferences.Companion.HORIZONTAL_CUTOUT_MODE
import com.vikram.expressiveisland.overlay.satellite.SatellitePosition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.behaviourDataStore: DataStore<Preferences> by preferencesDataStore(name = "behaviour_prefs")

/** How the cutout behaves when the device is in horizontal/landscape orientation. */
enum class HorizontalCutoutMode { HIDDEN, NORMAL_ONLY, STICK_TO_CAMERA, CENTER }

/** Persistent pill slot content. */
enum class PillWidgetType { NONE, ICON, ANIMATED_ICON, NETWORK_SPEED, BATTERY, CLOCK, DATE, WEEKDAY }
enum class NetworkSpeedFormat { AUTO, KBPS, MBPS }
enum class PillBatteryStyle { PERCENTAGE, ICON_WITH_PERCENTAGE, VERTICAL, HORIZONTAL_FILL, IPHONE_HORIZONTAL, IPHONE_VERTICAL }
enum class PillClockFormat { HOUR_12, HOUR_24 }

/** Preferred artwork for notification app icons shown in the island. */
enum class NotificationIconMode { ORIGINAL, MONOCHROME, AUTOMATIC }

/** Shape mask used for full-colour notification app artwork in the island. */
enum class NotificationIconShape { CIRCLE, SQUARE, ROUNDED_SQUARE, EXPRESSIVE, PILL, ARCH, SLANTED, SEMI_CIRCLE, COOKIE_4, COOKIE_6, COOKIE_7, CLOVER_4, CLOVER_8, SUNNY }

/** Which horizontal swipe directions dismiss the cutout, when swipe-to-dismiss is enabled. */
enum class SwipeDismissDirection { LEFT, RIGHT, BOTH }

/**
 * Which cutout state swipe-to-dismiss applies to. Ordered to match the settings selector
 * (Expanded / Both / Normal) so the ordinal doubles as the segment index.
 */
enum class SwipeDismissTarget { EXPANDED, BOTH, NORMAL }

/**
 * How the island's appear / expand / collapse motion is driven. [EXPRESSIVE] uses Material 3
 * MotionScheme-style spatial springs (its speed comes from [AnimationSpeed]); [EASE_IN_OUT] uses a
 * standard ease-in-out tween whose length is the animation-duration slider. Ordered to match the
 * settings selector so the ordinal doubles as the segment index.
 */
enum class AnimationStyle { EXPRESSIVE, EASE_IN_OUT, SPRING, BOUNCY, SMOOTH, SNAPPY, DECELERATE, ACCELERATE, OVERSHOOT }

/**
 * The spatial-spring speed used when [AnimationStyle.EXPRESSIVE] is active, mirroring MotionScheme's
 * slow / default / fast spatial specs. Ordered to match the settings selector.
 */
enum class AnimationSpeed { SLOW, DEFAULT, FAST }

/**
 * How much the expressive spatial springs overshoot (their damping): a big, obvious bounce, the
 * tuned normal, or the barely-there stock MotionScheme feel. Ordered to match the settings selector.
 */
enum class AnimationBounce { BIG, NORMAL, SMALL }

/**
 * How the action buttons (and reply buttons) react to a press. [SCALE] springs down and back like
 * a squish; [EXPAND] briefly widens the button by a few dp instead. Ordered to match the settings
 * selector so the ordinal doubles as the segment index.
 */
enum class ActionButtonAnimation { SCALE, EXPAND }

/**
 * What tapping the resting (event-less) empty pill does. [NONE] only plays the press animation;
 * [OPEN_APP] launches the app chosen in [BehaviourSettings.showsWhenEmptyClickPackage]; [OPEN_CENTER]
 * is reserved for a future feature. Ordered to match the settings selector.
 */
enum class EmptyClickAction { NONE, OPEN_APP, OPEN_CENTER, CIRCLE_TO_SEARCH, SCREENSHOT }

/**
 * How the island behaves once expanded. [expandedAutoCollapse] chooses between collapsing after
 * [expandedCollapseSeconds] or staying until tapped. When that shrink happens,
 * [expandedDisappearOnShrink] decides whether the island disappears entirely (true) or returns
 * to the normal cutout (false).
 */
data class BehaviourSettings(
    val cutoutEnabled: Boolean = DEFAULT_CUTOUT_ENABLED,
    val hideOnLockscreen: Boolean = DEFAULT_HIDE_ON_LOCKSCREEN,
    val hideInLandscape: Boolean = DEFAULT_HIDE_IN_LANDSCAPE,
    val horizontalCutoutMode: HorizontalCutoutMode = DEFAULT_HORIZONTAL_CUTOUT_MODE,
    val animationStyle: AnimationStyle = DEFAULT_ANIMATION_STYLE,
    val animationSpeed: AnimationSpeed = DEFAULT_ANIMATION_SPEED,
    val animationBounce: AnimationBounce = DEFAULT_ANIMATION_BOUNCE,
    val actionButtonAnimation: ActionButtonAnimation = DEFAULT_ACTION_BUTTON_ANIMATION,
    val animationDurationMs: Int = DEFAULT_ANIMATION_DURATION_MS,
    val normalDurationSeconds: Int = DEFAULT_NORMAL_SECONDS,
    val expandedAutoCollapse: Boolean = DEFAULT_AUTO_COLLAPSE,
    val expandedCollapseSeconds: Int = DEFAULT_COLLAPSE_SECONDS,
    val expandedDisappearOnShrink: Boolean = DEFAULT_DISAPPEAR_ON_SHRINK,
    val notificationsAutoExpand: Boolean = DEFAULT_NOTIFICATIONS_AUTO_EXPAND,
    val notificationIconMode: NotificationIconMode = DEFAULT_NOTIFICATION_ICON_MODE,
    val notificationIconShape: NotificationIconShape = DEFAULT_NOTIFICATION_ICON_SHAPE,
    val notificationIconStrokeEnabled: Boolean = false,
    val notificationIconStrokeColor: CutoutColor? = null,
    val ignoreSilentNotifications: Boolean = DEFAULT_IGNORE_SILENT_NOTIFICATIONS,
    val showActionButtons: Boolean = DEFAULT_SHOW_ACTION_BUTTONS,
    val toastOnAction: Boolean = DEFAULT_TOAST_ON_ACTION,
    val shrinkOnSwipeUp: Boolean = DEFAULT_SHRINK_ON_SWIPE_UP,
    val swipeToDismiss: Boolean = DEFAULT_SWIPE_TO_DISMISS,
    val swipeDismissDirection: SwipeDismissDirection = DEFAULT_SWIPE_DISMISS_DIRECTION,
    val swipeDismissTarget: SwipeDismissTarget = DEFAULT_SWIPE_DISMISS_TARGET,
    val showsWhenEmpty: Boolean = SHOWS_WHEN_EMPTY,
    val showsWhenEmptyShowIcon: Boolean = SHOWS_WHEN_EMPTY_SHOW_ICON,
    val persistentPillLeftWidget: PillWidgetType = PillWidgetType.NONE,
    val persistentPillRightWidget: PillWidgetType = PillWidgetType.NONE,
    val networkSpeedFormat: NetworkSpeedFormat = NetworkSpeedFormat.AUTO,
    val persistentPillLeftPosition: Float = 0.5f,
    val persistentPillRightPosition: Float = 0.5f,
    val persistentPillBatteryStyle: PillBatteryStyle = PillBatteryStyle.PERCENTAGE,
    val persistentPillClockFormat: PillClockFormat = PillClockFormat.HOUR_24,
    val showsWhenEmptyIcon: IconSource? = null,
    val showsWhenEmptyIconColor: CutoutColor? = null,
    val showsWhenEmptyClickAction: EmptyClickAction = DEFAULT_EMPTY_CLICK_ACTION,
    val showsWhenEmptyClickPackage: String? = null,
    val persistentPillHoldAction: EmptyClickAction = DEFAULT_EMPTY_CLICK_ACTION,
    val persistentPillHoldPackage: String? = null,
    val persistentPillDoubleTapAction: EmptyClickAction = DEFAULT_EMPTY_CLICK_ACTION,
    val persistentPillDoubleTapPackage: String? = null,
    val centerShortcuts: List<CenterShortcut> = CenterShortcut.DEFAULTS,
    val centerShowLabels: Boolean = CENTER_SHOW_LABELS,
    val centerFillContainers: Boolean = CENTER_FILL_CONTAINERS,
    val centerThemedIcons: Boolean = CENTER_THEMED_ICONS,
    /** Independent action for tapping the physical camera hole while no island is shown. */
    val cameraHoleTapEnabled: Boolean = DEFAULT_CAMERA_HOLE_TAP_ENABLED,
    val cameraHoleTapAction: CameraHoleTapAction = DEFAULT_CAMERA_HOLE_TAP_ACTION,
    val cameraHoleTapHaptics: Boolean = DEFAULT_CAMERA_HOLE_TAP_HAPTICS,
    val cameraHoleAssistantEnabled: Boolean = DEFAULT_CAMERA_HOLE_ASSISTANT_ENABLED,
    val vibrateOnTap: Boolean = DEFAULT_VIBRATE_ON_TAP,
    val hapticsOnPop: Boolean = DEFAULT_HAPTICS_ON_POP,
    val dismissNotifications: Boolean = DEFAULT_DISMISS_NOTIFICATIONS,
    val displayWhileDnd: Boolean = DEFAULT_DISPLAY_WHILE_DND,
    val alertOnNotification: Boolean = DEFAULT_ALERT_ON_NOTIFICATION,
    val splitIslandEnabled: Boolean = DEFAULT_SPLIT_ISLAND_ENABLED,
    val satellitePosition: SatellitePosition = DEFAULT_SATELLITE_POSITION,
) {
    companion object {
        const val DEFAULT_CUTOUT_ENABLED = true
        const val DEFAULT_HIDE_ON_LOCKSCREEN = false
        const val DEFAULT_HIDE_IN_LANDSCAPE = false
        const val DEFAULT_VIBRATE_ON_TAP = true
        const val DEFAULT_HAPTICS_ON_POP = false
        val DEFAULT_HORIZONTAL_CUTOUT_MODE = HorizontalCutoutMode.CENTER
        const val DEFAULT_ANIMATION_DURATION_MS = 220
        val DEFAULT_ANIMATION_STYLE = AnimationStyle.EXPRESSIVE
        val DEFAULT_ANIMATION_SPEED = AnimationSpeed.DEFAULT
        val DEFAULT_ANIMATION_BOUNCE = AnimationBounce.NORMAL
        val DEFAULT_ACTION_BUTTON_ANIMATION = ActionButtonAnimation.SCALE
        const val DEFAULT_NORMAL_SECONDS = 3
        const val DEFAULT_AUTO_COLLAPSE = true
        const val DEFAULT_COLLAPSE_SECONDS = 5
        const val DEFAULT_DISAPPEAR_ON_SHRINK = false
        const val DEFAULT_NOTIFICATIONS_AUTO_EXPAND = false
        val DEFAULT_NOTIFICATION_ICON_MODE = NotificationIconMode.AUTOMATIC
        val DEFAULT_NOTIFICATION_ICON_SHAPE = NotificationIconShape.CIRCLE
        const val DEFAULT_IGNORE_SILENT_NOTIFICATIONS = false
        const val DEFAULT_SHOW_ACTION_BUTTONS = true
        const val DEFAULT_TOAST_ON_ACTION = true
        const val DEFAULT_SHRINK_ON_SWIPE_UP = true
        const val DEFAULT_SWIPE_TO_DISMISS = true
        val DEFAULT_SWIPE_DISMISS_DIRECTION = SwipeDismissDirection.BOTH
        val DEFAULT_SWIPE_DISMISS_TARGET = SwipeDismissTarget.BOTH
        const val MIN_ANIMATION_DURATION_MS = 0
        const val MAX_ANIMATION_DURATION_MS = 1000
        const val MIN_NORMAL_SECONDS = 1
        const val MAX_NORMAL_SECONDS = 10
        const val MIN_COLLAPSE_SECONDS = 1
        const val MAX_COLLAPSE_SECONDS = 15
        const val SHOWS_WHEN_EMPTY = false
        const val SHOWS_WHEN_EMPTY_SHOW_ICON = false
        val DEFAULT_EMPTY_CLICK_ACTION = EmptyClickAction.NONE
        const val CENTER_SHOW_LABELS = true
        const val CENTER_FILL_CONTAINERS = false
        const val CENTER_THEMED_ICONS = false
        const val DEFAULT_CAMERA_HOLE_TAP_ENABLED = false
        val DEFAULT_CAMERA_HOLE_TAP_ACTION = CameraHoleTapAction.SCREENSHOT
        const val DEFAULT_CAMERA_HOLE_TAP_HAPTICS = true
        const val DEFAULT_CAMERA_HOLE_ASSISTANT_ENABLED = false
        const val DEFAULT_DISMISS_NOTIFICATIONS = false
        const val DEFAULT_DISPLAY_WHILE_DND = false
        const val DEFAULT_ALERT_ON_NOTIFICATION = false
        const val DEFAULT_SPLIT_ISLAND_ENABLED = true
        val DEFAULT_SATELLITE_POSITION = SatellitePosition.RIGHT
    }
}

/** Persists [BehaviourSettings], always emitting a clamped collapse delay. */
class BehaviourPreferences(private val context: Context) : JsonSerializable {

    val settings: Flow<BehaviourSettings> = context.behaviourDataStore.data.map { prefs ->
        val rawMode = prefs[HORIZONTAL_CUTOUT_MODE]
        val hideLandscape = prefs[HIDE_IN_LANDSCAPE] ?: BehaviourSettings.DEFAULT_HIDE_IN_LANDSCAPE
        val horizontalCutoutMode = if (rawMode != null) {
            runCatching { HorizontalCutoutMode.valueOf(rawMode) }.getOrDefault(BehaviourSettings.DEFAULT_HORIZONTAL_CUTOUT_MODE)
        } else if (hideLandscape) {
            HorizontalCutoutMode.HIDDEN
        } else {
            BehaviourSettings.DEFAULT_HORIZONTAL_CUTOUT_MODE
        }

        BehaviourSettings(
            cutoutEnabled = prefs[CUTOUT_ENABLED] ?: BehaviourSettings.DEFAULT_CUTOUT_ENABLED,
            hideOnLockscreen = prefs[HIDE_ON_LOCKSCREEN]
                ?: BehaviourSettings.DEFAULT_HIDE_ON_LOCKSCREEN,
            hideInLandscape = hideLandscape || (horizontalCutoutMode == HorizontalCutoutMode.HIDDEN),
            horizontalCutoutMode = horizontalCutoutMode,
            animationStyle = prefs[ANIMATION_STYLE]
                ?.let { runCatching { AnimationStyle.valueOf(it) }.getOrNull() }
                ?: BehaviourSettings.DEFAULT_ANIMATION_STYLE,
            animationSpeed = prefs[ANIMATION_SPEED]
                ?.let { runCatching { AnimationSpeed.valueOf(it) }.getOrNull() }
                ?: BehaviourSettings.DEFAULT_ANIMATION_SPEED,
            animationBounce = prefs[ANIMATION_BOUNCE]
                ?.let { runCatching { AnimationBounce.valueOf(it) }.getOrNull() }
                ?: BehaviourSettings.DEFAULT_ANIMATION_BOUNCE,
            actionButtonAnimation = prefs[ACTION_BUTTON_ANIMATION]
                ?.let { runCatching { ActionButtonAnimation.valueOf(it) }.getOrNull() }
                ?: BehaviourSettings.DEFAULT_ACTION_BUTTON_ANIMATION,
            animationDurationMs = (prefs[ANIMATION_DURATION_MS]
                ?: BehaviourSettings.DEFAULT_ANIMATION_DURATION_MS)
                .coerceIn(
                    BehaviourSettings.MIN_ANIMATION_DURATION_MS,
                    BehaviourSettings.MAX_ANIMATION_DURATION_MS
                ),
            normalDurationSeconds = (prefs[NORMAL_SECONDS]
                ?: BehaviourSettings.DEFAULT_NORMAL_SECONDS)
                .coerceIn(
                    BehaviourSettings.MIN_NORMAL_SECONDS,
                    BehaviourSettings.MAX_NORMAL_SECONDS
                ),
            expandedAutoCollapse = prefs[AUTO_COLLAPSE] ?: BehaviourSettings.DEFAULT_AUTO_COLLAPSE,
            expandedCollapseSeconds = (prefs[COLLAPSE_SECONDS]
                ?: BehaviourSettings.DEFAULT_COLLAPSE_SECONDS)
                .coerceIn(
                    BehaviourSettings.MIN_COLLAPSE_SECONDS,
                    BehaviourSettings.MAX_COLLAPSE_SECONDS
                ),
            expandedDisappearOnShrink = prefs[DISAPPEAR_ON_SHRINK]
                ?: BehaviourSettings.DEFAULT_DISAPPEAR_ON_SHRINK,
            notificationsAutoExpand = prefs[NOTIF_AUTO_EXPAND]
                ?: BehaviourSettings.DEFAULT_NOTIFICATIONS_AUTO_EXPAND,
            notificationIconMode = prefs[NOTIFICATION_ICON_MODE]
                ?.let { runCatching { NotificationIconMode.valueOf(it) }.getOrNull() }
                ?: BehaviourSettings.DEFAULT_NOTIFICATION_ICON_MODE,
            notificationIconShape = prefs[NOTIFICATION_ICON_SHAPE]
                ?.let { runCatching { NotificationIconShape.valueOf(it) }.getOrNull() }
                ?: BehaviourSettings.DEFAULT_NOTIFICATION_ICON_SHAPE,
            notificationIconStrokeEnabled = prefs[NOTIFICATION_ICON_STROKE_ENABLED] ?: false,
            notificationIconStrokeColor = CutoutColor.deserialize(prefs[NOTIFICATION_ICON_STROKE_COLOR]),
            ignoreSilentNotifications = prefs[IGNORE_SILENT_NOTIFICATIONS]
                ?: BehaviourSettings.DEFAULT_IGNORE_SILENT_NOTIFICATIONS,
            showActionButtons = prefs[SHOW_ACTION_BUTTONS]
                ?: BehaviourSettings.DEFAULT_SHOW_ACTION_BUTTONS,
            toastOnAction = prefs[TOAST_ON_ACTION] ?: BehaviourSettings.DEFAULT_TOAST_ON_ACTION,
            shrinkOnSwipeUp = prefs[SHRINK_ON_SWIPE_UP]
                ?: BehaviourSettings.DEFAULT_SHRINK_ON_SWIPE_UP,
            swipeToDismiss = prefs[SWIPE_TO_DISMISS] ?: BehaviourSettings.DEFAULT_SWIPE_TO_DISMISS,
            swipeDismissDirection = prefs[SWIPE_DISMISS_DIRECTION]
                ?.let { runCatching { SwipeDismissDirection.valueOf(it) }.getOrNull() }
                ?: BehaviourSettings.DEFAULT_SWIPE_DISMISS_DIRECTION,
            swipeDismissTarget = prefs[SWIPE_DISMISS_TARGET]
                ?.let { runCatching { SwipeDismissTarget.valueOf(it) }.getOrNull() }
                ?: BehaviourSettings.DEFAULT_SWIPE_DISMISS_TARGET,
            showsWhenEmpty = prefs[SHOWS_WHEN_EMPTY] ?: BehaviourSettings.SHOWS_WHEN_EMPTY,
            showsWhenEmptyShowIcon = prefs[SHOWS_WHEN_EMPTY_SHOW_ICON]
                ?: BehaviourSettings.SHOWS_WHEN_EMPTY_SHOW_ICON,
            persistentPillLeftWidget = prefs[PILL_LEFT_WIDGET]
                ?.let { runCatching { PillWidgetType.valueOf(it) }.getOrNull() }
                ?: if (prefs[SHOWS_WHEN_EMPTY_SHOW_ICON] == true) PillWidgetType.ICON else PillWidgetType.NONE,
            persistentPillRightWidget = prefs[PILL_RIGHT_WIDGET]
                ?.let { runCatching { PillWidgetType.valueOf(it) }.getOrNull() }
                ?: PillWidgetType.NONE,
            networkSpeedFormat = prefs[PILL_SPEED_FORMAT]?.let { runCatching { NetworkSpeedFormat.valueOf(it) }.getOrNull() } ?: NetworkSpeedFormat.AUTO,
            persistentPillLeftPosition = (prefs[PILL_LEFT_POSITION] ?: 0.5f).coerceIn(0f, 1f),
            persistentPillRightPosition = (prefs[PILL_RIGHT_POSITION] ?: 0.5f).coerceIn(0f, 1f),
            persistentPillBatteryStyle = prefs[PILL_BATTERY_STYLE]?.let { runCatching { PillBatteryStyle.valueOf(it) }.getOrNull() } ?: PillBatteryStyle.PERCENTAGE,
            persistentPillClockFormat = prefs[PILL_CLOCK_FORMAT]?.let { runCatching { PillClockFormat.valueOf(it) }.getOrNull() } ?: PillClockFormat.HOUR_24,
            showsWhenEmptyIcon = prefs[SHOWS_WHEN_EMPTY_ICON]?.let { IconSource.decode(it) },
            showsWhenEmptyIconColor = CutoutColor.deserialize(prefs[SHOWS_WHEN_EMPTY_ICON_COLOR]),
            showsWhenEmptyClickAction = prefs[SHOWS_WHEN_EMPTY_CLICK_ACTION]
                ?.let { runCatching { EmptyClickAction.valueOf(it) }.getOrNull() }
                ?: BehaviourSettings.DEFAULT_EMPTY_CLICK_ACTION,
            showsWhenEmptyClickPackage = prefs[SHOWS_WHEN_EMPTY_CLICK_PACKAGE],
            persistentPillHoldAction = prefs[PERSISTENT_PILL_HOLD_ACTION]?.let { runCatching { EmptyClickAction.valueOf(it) }.getOrNull() } ?: BehaviourSettings.DEFAULT_EMPTY_CLICK_ACTION,
            persistentPillHoldPackage = prefs[PERSISTENT_PILL_HOLD_PACKAGE],
            persistentPillDoubleTapAction = prefs[PERSISTENT_PILL_DOUBLE_TAP_ACTION]?.let { runCatching { EmptyClickAction.valueOf(it) }.getOrNull() } ?: BehaviourSettings.DEFAULT_EMPTY_CLICK_ACTION,
            persistentPillDoubleTapPackage = prefs[PERSISTENT_PILL_DOUBLE_TAP_PACKAGE],
            centerShortcuts = CenterShortcut.decodeList(prefs[CENTER_SHORTCUTS]),
            centerShowLabels = prefs[CENTER_SHOW_LABELS] ?: BehaviourSettings.CENTER_SHOW_LABELS,
            centerFillContainers = prefs[CENTER_FILL_CONTAINERS]
                ?: BehaviourSettings.CENTER_FILL_CONTAINERS,
            centerThemedIcons = prefs[CENTER_THEMED_ICONS] ?: BehaviourSettings.CENTER_THEMED_ICONS,
            cameraHoleTapEnabled = prefs[CAMERA_HOLE_TAP_ENABLED] ?: BehaviourSettings.DEFAULT_CAMERA_HOLE_TAP_ENABLED,
            cameraHoleTapAction = prefs[CAMERA_HOLE_TAP_ACTION]
                ?.let { runCatching { CameraHoleTapAction.valueOf(it) }.getOrNull() }
                ?: BehaviourSettings.DEFAULT_CAMERA_HOLE_TAP_ACTION,
            cameraHoleTapHaptics = prefs[CAMERA_HOLE_TAP_HAPTICS] ?: BehaviourSettings.DEFAULT_CAMERA_HOLE_TAP_HAPTICS,
            cameraHoleAssistantEnabled = prefs[CAMERA_HOLE_ASSISTANT_ENABLED] ?: BehaviourSettings.DEFAULT_CAMERA_HOLE_ASSISTANT_ENABLED,
            vibrateOnTap = prefs[VIBRATE_ON_TAP] ?: BehaviourSettings.DEFAULT_VIBRATE_ON_TAP,
            /** If enabled, haptic feedback fires when the cutout appears and disappears */
            hapticsOnPop = prefs[HAPTICS_ON_POP] ?: BehaviourSettings.DEFAULT_HAPTICS_ON_POP,
            /** If enabled, remove Android notification pop-ups */
            dismissNotifications = prefs[DISMISS_NOTIFICATIONS]
                ?: BehaviourSettings.DEFAULT_DISMISS_NOTIFICATIONS,
            /** If enabled, notification cutout appears even when Do not disturb is enabled */
            displayWhileDnd = prefs[DISPLAY_WHILE_DND]
                ?: BehaviourSettings.DEFAULT_DISPLAY_WHILE_DND,
            splitIslandEnabled = prefs[SPLIT_ISLAND_ENABLED]
                ?: BehaviourSettings.DEFAULT_SPLIT_ISLAND_ENABLED,
            satellitePosition = prefs[SATELLITE_POSITION]
                ?.let { runCatching { SatellitePosition.valueOf(it) }.getOrNull() }
                ?: BehaviourSettings.DEFAULT_SATELLITE_POSITION,
            alertOnNotification =
                prefs[ALERT_ON_NOTIFICATION]
                    ?: BehaviourSettings.DEFAULT_ALERT_ON_NOTIFICATION,
        )
    }

    /** Exports the current, fully-resolved [BehaviourSettings] (defaults and clamping applied) as a JSON string. */
    override suspend fun toJson(): String {
        val s = settings.first()
        return JSONObject().apply {
            put("cutoutEnabled", s.cutoutEnabled)
            put("hideOnLockscreen", s.hideOnLockscreen)
            put("hideInLandscape", s.hideInLandscape)
            put("horizontalCutoutMode", s.horizontalCutoutMode.name)
            put("animationStyle", s.animationStyle.name)
            put("animationSpeed", s.animationSpeed.name)
            put("animationBounce", s.animationBounce.name)
            put("actionButtonAnimation", s.actionButtonAnimation.name)
            put("animationDurationMs", s.animationDurationMs)
            put("normalDurationSeconds", s.normalDurationSeconds)
            put("expandedAutoCollapse", s.expandedAutoCollapse)
            put("expandedCollapseSeconds", s.expandedCollapseSeconds)
            put("expandedDisappearOnShrink", s.expandedDisappearOnShrink)
            put("notificationsAutoExpand", s.notificationsAutoExpand)
            put("notificationIconMode", s.notificationIconMode.name)
            put("notificationIconShape", s.notificationIconShape.name)
            put("notificationIconStrokeEnabled", s.notificationIconStrokeEnabled)
            put("notificationIconStrokeColor", s.notificationIconStrokeColor?.serialize() ?: JSONObject.NULL)
            put("ignoreSilentNotifications", s.ignoreSilentNotifications)
            put("showActionButtons", s.showActionButtons)
            put("toastOnAction", s.toastOnAction)
            put("shrinkOnSwipeUp", s.shrinkOnSwipeUp)
            put("swipeToDismiss", s.swipeToDismiss)
            put("swipeDismissDirection", s.swipeDismissDirection.name)
            put("swipeDismissTarget", s.swipeDismissTarget.name)
            put("showsWhenEmpty", s.showsWhenEmpty)
            put("showsWhenEmptyShowIcon", s.showsWhenEmptyShowIcon)
            put("persistentPillLeftWidget", s.persistentPillLeftWidget.name)
            put("persistentPillRightWidget", s.persistentPillRightWidget.name)
            put("networkSpeedFormat", s.networkSpeedFormat.name)
            put("persistentPillLeftPosition", s.persistentPillLeftPosition)
            put("persistentPillRightPosition", s.persistentPillRightPosition)
            put("persistentPillBatteryStyle", s.persistentPillBatteryStyle.name)
            put("persistentPillClockFormat", s.persistentPillClockFormat.name)
            put("showsWhenEmptyIcon", s.showsWhenEmptyIcon?.encode() ?: JSONObject.NULL)
            put(
                "showsWhenEmptyIconColor",
                s.showsWhenEmptyIconColor?.serialize() ?: JSONObject.NULL
            )
            put("showsWhenEmptyClickAction", s.showsWhenEmptyClickAction.name)
            put("showsWhenEmptyClickPackage", s.showsWhenEmptyClickPackage ?: JSONObject.NULL)
            put("persistentPillHoldAction", s.persistentPillHoldAction.name)
            put("persistentPillHoldPackage", s.persistentPillHoldPackage ?: JSONObject.NULL)
            put("persistentPillDoubleTapAction", s.persistentPillDoubleTapAction.name)
            put("persistentPillDoubleTapPackage", s.persistentPillDoubleTapPackage ?: JSONObject.NULL)
            put("centerShortcuts", CenterShortcut.encodeList(s.centerShortcuts))
            put("centerShowLabels", s.centerShowLabels)
            put("centerFillContainers", s.centerFillContainers)
            put("centerThemedIcons", s.centerThemedIcons)
            put("cameraHoleTapEnabled", s.cameraHoleTapEnabled)
            put("cameraHoleTapAction", s.cameraHoleTapAction.name)
            put("cameraHoleTapHaptics", s.cameraHoleTapHaptics)
            put("cameraHoleAssistantEnabled", s.cameraHoleAssistantEnabled)
            put("vibrateOnTap", s.vibrateOnTap)
            put("hapticsOnPop", s.hapticsOnPop)
            put("dismissNotifications", s.dismissNotifications)
            put("displayWhileDnd", s.displayWhileDnd)
            put("splitIslandEnabled", s.splitIslandEnabled)
            put("satellitePosition", s.satellitePosition.name)
            put("alertOnNotification", s.alertOnNotification)
        }.toString()
    }

    /**
     * Applies the [BehaviourSettings] object exported by [toJson]; absent fields are left as-is.
     * Enums are validated (an unknown name is skipped), ranges are clamped, and the nullable icon /
     * colour / package fields clear their key on a JSON null. The [HIDE_IN_LANDSCAPE] key is written
     * alongside [HORIZONTAL_CUTOUT_MODE] to keep the pair the read path derives from consistent.
     */
    override suspend fun fromJson(json: String) {
        val obj = JSONObject(json)
        context.behaviourDataStore.edit {
            if (obj.has("cutoutEnabled")) it[CUTOUT_ENABLED] = obj.getBoolean("cutoutEnabled")
            if (obj.has("hideOnLockscreen")) it[HIDE_ON_LOCKSCREEN] =
                obj.getBoolean("hideOnLockscreen")
            if (obj.has("hideInLandscape")) it[HIDE_IN_LANDSCAPE] =
                obj.getBoolean("hideInLandscape")
            parseEnum<HorizontalCutoutMode>(obj, "horizontalCutoutMode")?.let { mode ->
                it[HORIZONTAL_CUTOUT_MODE] = mode.name
                it[HIDE_IN_LANDSCAPE] =
                    (mode == HorizontalCutoutMode.HIDDEN) || (it[HIDE_IN_LANDSCAPE] ?: false)
            }
            parseEnum<AnimationStyle>(obj, "animationStyle")?.let { s ->
                it[ANIMATION_STYLE] = s.name
            }
            parseEnum<AnimationSpeed>(obj, "animationSpeed")?.let { s ->
                it[ANIMATION_SPEED] = s.name
            }
            parseEnum<AnimationBounce>(obj, "animationBounce")?.let { b ->
                it[ANIMATION_BOUNCE] = b.name
            }
            parseEnum<ActionButtonAnimation>(
                obj,
                "actionButtonAnimation"
            )?.let { a -> it[ACTION_BUTTON_ANIMATION] = a.name }
            if (obj.has("animationDurationMs")) it[ANIMATION_DURATION_MS] =
                obj.getInt("animationDurationMs")
                    .coerceIn(
                        BehaviourSettings.MIN_ANIMATION_DURATION_MS,
                        BehaviourSettings.MAX_ANIMATION_DURATION_MS
                    )
            if (obj.has("normalDurationSeconds")) it[NORMAL_SECONDS] =
                obj.getInt("normalDurationSeconds")
                    .coerceIn(
                        BehaviourSettings.MIN_NORMAL_SECONDS,
                        BehaviourSettings.MAX_NORMAL_SECONDS
                    )
            if (obj.has("expandedAutoCollapse")) it[AUTO_COLLAPSE] =
                obj.getBoolean("expandedAutoCollapse")
            if (obj.has("expandedCollapseSeconds")) it[COLLAPSE_SECONDS] =
                obj.getInt("expandedCollapseSeconds")
                    .coerceIn(
                        BehaviourSettings.MIN_COLLAPSE_SECONDS,
                        BehaviourSettings.MAX_COLLAPSE_SECONDS
                    )
            if (obj.has("expandedDisappearOnShrink")) it[DISAPPEAR_ON_SHRINK] =
                obj.getBoolean("expandedDisappearOnShrink")
            if (obj.has("notificationsAutoExpand")) it[NOTIF_AUTO_EXPAND] =
                obj.getBoolean("notificationsAutoExpand")
            parseEnum<NotificationIconMode>(obj, "notificationIconMode")?.let { mode ->
                it[NOTIFICATION_ICON_MODE] = mode.name
            }
            parseEnum<NotificationIconShape>(obj, "notificationIconShape")?.let { shape ->
                it[NOTIFICATION_ICON_SHAPE] = shape.name
            }
            if (obj.has("notificationIconStrokeEnabled")) it[NOTIFICATION_ICON_STROKE_ENABLED] = obj.getBoolean("notificationIconStrokeEnabled")
            if (obj.has("notificationIconStrokeColor")) {
                val raw = if (obj.isNull("notificationIconStrokeColor")) null else obj.optString("notificationIconStrokeColor")
                val color = CutoutColor.deserialize(raw)
                if (color == null) it.remove(NOTIFICATION_ICON_STROKE_COLOR) else it[NOTIFICATION_ICON_STROKE_COLOR] = color.serialize()
            }
            if (obj.has("ignoreSilentNotifications")) it[IGNORE_SILENT_NOTIFICATIONS] =
                obj.getBoolean("ignoreSilentNotifications")
            if (obj.has("showActionButtons")) it[SHOW_ACTION_BUTTONS] =
                obj.getBoolean("showActionButtons")
            if (obj.has("toastOnAction")) it[TOAST_ON_ACTION] = obj.getBoolean("toastOnAction")
            if (obj.has("shrinkOnSwipeUp")) it[SHRINK_ON_SWIPE_UP] =
                obj.getBoolean("shrinkOnSwipeUp")
            if (obj.has("swipeToDismiss")) it[SWIPE_TO_DISMISS] = obj.getBoolean("swipeToDismiss")
            parseEnum<SwipeDismissDirection>(
                obj,
                "swipeDismissDirection"
            )?.let { d -> it[SWIPE_DISMISS_DIRECTION] = d.name }
            parseEnum<SwipeDismissTarget>(
                obj,
                "swipeDismissTarget"
            )?.let { t -> it[SWIPE_DISMISS_TARGET] = t.name }
            if (obj.has("showsWhenEmpty")) it[SHOWS_WHEN_EMPTY] = obj.getBoolean("showsWhenEmpty")
            if (obj.has("showsWhenEmptyShowIcon")) it[SHOWS_WHEN_EMPTY_SHOW_ICON] =
                obj.getBoolean("showsWhenEmptyShowIcon")
            parseEnum<PillWidgetType>(obj, "persistentPillLeftWidget")?.let { widget -> it[PILL_LEFT_WIDGET] = widget.name }
            parseEnum<PillWidgetType>(obj, "persistentPillRightWidget")?.let { widget -> it[PILL_RIGHT_WIDGET] = widget.name }
            parseEnum<NetworkSpeedFormat>(obj, "networkSpeedFormat")?.let { format -> it[PILL_SPEED_FORMAT] = format.name }
            if (obj.has("persistentPillLeftPosition")) it[PILL_LEFT_POSITION] = obj.optDouble("persistentPillLeftPosition", 0.5).toFloat().coerceIn(0f, 1f)
            if (obj.has("persistentPillRightPosition")) it[PILL_RIGHT_POSITION] = obj.optDouble("persistentPillRightPosition", 0.5).toFloat().coerceIn(0f, 1f)
            parseEnum<PillBatteryStyle>(obj, "persistentPillBatteryStyle")?.let { style -> it[PILL_BATTERY_STYLE] = style.name }
            parseEnum<PillClockFormat>(obj, "persistentPillClockFormat")?.let { format -> it[PILL_CLOCK_FORMAT] = format.name }
            if (obj.has("showsWhenEmptyIcon")) {
                val raw =
                    if (obj.isNull("showsWhenEmptyIcon")) null else obj.optString("showsWhenEmptyIcon")
                val icon = raw?.let { s -> IconSource.decode(s) }
                if (icon == null) it.remove(SHOWS_WHEN_EMPTY_ICON) else it[SHOWS_WHEN_EMPTY_ICON] =
                    icon.encode()
            }
            if (obj.has("showsWhenEmptyIconColor")) {
                val raw =
                    if (obj.isNull("showsWhenEmptyIconColor")) null else obj.optString("showsWhenEmptyIconColor")
                val color = CutoutColor.deserialize(raw)
                if (color == null) it.remove(SHOWS_WHEN_EMPTY_ICON_COLOR) else it[SHOWS_WHEN_EMPTY_ICON_COLOR] =
                    color.serialize()
            }
            parseEnum<EmptyClickAction>(
                obj,
                "showsWhenEmptyClickAction"
            )?.let { a -> it[SHOWS_WHEN_EMPTY_CLICK_ACTION] = a.name }
            if (obj.has("showsWhenEmptyClickPackage")) {
                val pkg = if (obj.isNull("showsWhenEmptyClickPackage")) null
                else obj.optString("showsWhenEmptyClickPackage").takeIf { s -> s.isNotEmpty() }
                if (pkg == null) it.remove(SHOWS_WHEN_EMPTY_CLICK_PACKAGE) else it[SHOWS_WHEN_EMPTY_CLICK_PACKAGE] =
                    pkg
            }
            parseEnum<EmptyClickAction>(obj, "persistentPillHoldAction")?.let { action -> it[PERSISTENT_PILL_HOLD_ACTION] = action.name }
            if (obj.has("persistentPillHoldPackage")) {
                val pkg = if (obj.isNull("persistentPillHoldPackage")) null else obj.optString("persistentPillHoldPackage").takeIf { s -> s.isNotEmpty() }
                if (pkg == null) it.remove(PERSISTENT_PILL_HOLD_PACKAGE) else it[PERSISTENT_PILL_HOLD_PACKAGE] = pkg
            }
            parseEnum<EmptyClickAction>(obj, "persistentPillDoubleTapAction")?.let { action -> it[PERSISTENT_PILL_DOUBLE_TAP_ACTION] = action.name }
            if (obj.has("persistentPillDoubleTapPackage")) {
                val pkg = if (obj.isNull("persistentPillDoubleTapPackage")) null else obj.optString("persistentPillDoubleTapPackage").takeIf { s -> s.isNotEmpty() }
                if (pkg == null) it.remove(PERSISTENT_PILL_DOUBLE_TAP_PACKAGE) else it[PERSISTENT_PILL_DOUBLE_TAP_PACKAGE] = pkg
            }
            if (obj.has("centerShortcuts") && !obj.isNull("centerShortcuts")) {
                it[CENTER_SHORTCUTS] = obj.getString("centerShortcuts")
            }
            if (obj.has("centerShowLabels")) it[CENTER_SHOW_LABELS] =
                obj.getBoolean("centerShowLabels")
            if (obj.has("centerFillContainers")) it[CENTER_FILL_CONTAINERS] =
                obj.getBoolean("centerFillContainers")
            if (obj.has("centerThemedIcons")) it[CENTER_THEMED_ICONS] =
                obj.getBoolean("centerThemedIcons")
            if (obj.has("cameraHoleTapEnabled")) it[CAMERA_HOLE_TAP_ENABLED] = obj.getBoolean("cameraHoleTapEnabled")
            parseEnum<CameraHoleTapAction>(obj, "cameraHoleTapAction")
                ?.let { action -> it[CAMERA_HOLE_TAP_ACTION] = action.name }
            if (obj.has("cameraHoleTapHaptics")) it[CAMERA_HOLE_TAP_HAPTICS] = obj.getBoolean("cameraHoleTapHaptics")
            if (obj.has("cameraHoleAssistantEnabled")) it[CAMERA_HOLE_ASSISTANT_ENABLED] = obj.getBoolean("cameraHoleAssistantEnabled")
            if (obj.has("vibrateOnTap")) it[VIBRATE_ON_TAP] = obj.getBoolean("vibrateOnTap")
            if (obj.has("hapticsOnPop")) it[HAPTICS_ON_POP] = obj.getBoolean("hapticsOnPop")
            if (obj.has("dismissNotifications")) it[DISMISS_NOTIFICATIONS] =
                obj.getBoolean("dismissNotifications")
            if (obj.has("displayWhileDnd")) it[DISPLAY_WHILE_DND] =
                obj.getBoolean("displayWhileDnd")

            if (obj.has("splitIslandEnabled")) {
                it[SPLIT_ISLAND_ENABLED] = obj.getBoolean("splitIslandEnabled")
            }

            parseEnum<SatellitePosition>(obj, "satellitePosition")?.let { position ->
                it[SATELLITE_POSITION] = position.name
            }

            if (obj.has("alertOnNotification")) {
                it[ALERT_ON_NOTIFICATION] =
                    obj.getBoolean("alertOnNotification")
            }
        }
    }

    /** Reads [field] as the name of enum [T]; returns null if absent, JSON-null, or an unknown name. */
    private inline fun <reified T : Enum<T>> parseEnum(obj: JSONObject, field: String): T? {
        if (!obj.has(field) || obj.isNull(field)) return null
        return runCatching { enumValueOf<T>(obj.optString(field)) }.getOrNull()
    }

    suspend fun setCutoutEnabled(enabled: Boolean) = context.behaviourDataStore.edit {
        it[CUTOUT_ENABLED] = enabled
    }

    suspend fun setHideOnLockscreen(enabled: Boolean) = context.behaviourDataStore.edit {
        it[HIDE_ON_LOCKSCREEN] = enabled
    }

    suspend fun setHideInLandscape(enabled: Boolean) = context.behaviourDataStore.edit {
        it[HIDE_IN_LANDSCAPE] = enabled
        if (enabled) {
            it[HORIZONTAL_CUTOUT_MODE] = HorizontalCutoutMode.HIDDEN.name
        }
    }

    suspend fun setHorizontalCutoutMode(mode: HorizontalCutoutMode) =
        context.behaviourDataStore.edit {
            it[HORIZONTAL_CUTOUT_MODE] = mode.name
            it[HIDE_IN_LANDSCAPE] = (mode == HorizontalCutoutMode.HIDDEN)
        }

    suspend fun setAnimationStyle(style: AnimationStyle) = context.behaviourDataStore.edit {
        it[ANIMATION_STYLE] = style.name
    }

    suspend fun setAnimationSpeed(speed: AnimationSpeed) = context.behaviourDataStore.edit {
        it[ANIMATION_SPEED] = speed.name
    }

    suspend fun setAnimationBounce(bounce: AnimationBounce) = context.behaviourDataStore.edit {
        it[ANIMATION_BOUNCE] = bounce.name
    }

    suspend fun setActionButtonAnimation(animation: ActionButtonAnimation) =
        context.behaviourDataStore.edit {
            it[ACTION_BUTTON_ANIMATION] = animation.name
        }

    suspend fun setAnimationDurationMs(ms: Int) = context.behaviourDataStore.edit {
        it[ANIMATION_DURATION_MS] = ms.coerceIn(
            BehaviourSettings.MIN_ANIMATION_DURATION_MS,
            BehaviourSettings.MAX_ANIMATION_DURATION_MS,
        )
    }

    /** If enabled, dismiss notifications automatically */
    suspend fun setDismissNotifications(enabled: Boolean) = context.behaviourDataStore.edit {
        it[DISMISS_NOTIFICATIONS] = enabled
    }

    suspend fun setNormalDurationSeconds(seconds: Int) = context.behaviourDataStore.edit {
        it[NORMAL_SECONDS] = seconds.coerceIn(
            BehaviourSettings.MIN_NORMAL_SECONDS,
            BehaviourSettings.MAX_NORMAL_SECONDS,
        )
    }

    suspend fun setAutoCollapse(enabled: Boolean) = context.behaviourDataStore.edit {
        it[AUTO_COLLAPSE] = enabled
    }

    suspend fun setCollapseSeconds(seconds: Int) = context.behaviourDataStore.edit {
        it[COLLAPSE_SECONDS] = seconds.coerceIn(
            BehaviourSettings.MIN_COLLAPSE_SECONDS,
            BehaviourSettings.MAX_COLLAPSE_SECONDS,
        )
    }

    suspend fun setDisappearOnShrink(enabled: Boolean) = context.behaviourDataStore.edit {
        it[DISAPPEAR_ON_SHRINK] = enabled
    }

    suspend fun setNotificationsAutoExpand(enabled: Boolean) = context.behaviourDataStore.edit {
        it[NOTIF_AUTO_EXPAND] = enabled
    }

    suspend fun setNotificationIconMode(mode: NotificationIconMode) = context.behaviourDataStore.edit {
        it[NOTIFICATION_ICON_MODE] = mode.name
    }

    suspend fun setNotificationIconShape(shape: NotificationIconShape) = context.behaviourDataStore.edit {
        it[NOTIFICATION_ICON_SHAPE] = shape.name
    }

    suspend fun setNotificationIconStrokeEnabled(enabled: Boolean) = context.behaviourDataStore.edit {
        it[NOTIFICATION_ICON_STROKE_ENABLED] = enabled
    }

    suspend fun setNotificationIconStrokeColor(color: CutoutColor?) = context.behaviourDataStore.edit {
        if (color == null) it.remove(NOTIFICATION_ICON_STROKE_COLOR) else it[NOTIFICATION_ICON_STROKE_COLOR] = color.serialize()
    }

    suspend fun setIgnoreSilentNotifications(enabled: Boolean) = context.behaviourDataStore.edit {
        it[IGNORE_SILENT_NOTIFICATIONS] = enabled
    }

    suspend fun setShowActionButtons(enabled: Boolean) = context.behaviourDataStore.edit {
        it[SHOW_ACTION_BUTTONS] = enabled
    }

    suspend fun setToastOnAction(enabled: Boolean) = context.behaviourDataStore.edit {
        it[TOAST_ON_ACTION] = enabled
    }

    suspend fun setShrinkOnSwipeUp(enabled: Boolean) = context.behaviourDataStore.edit {
        it[SHRINK_ON_SWIPE_UP] = enabled
    }

    suspend fun setSwipeToDismiss(enabled: Boolean) = context.behaviourDataStore.edit {
        it[SWIPE_TO_DISMISS] = enabled
    }

    suspend fun setSwipeDismissDirection(direction: SwipeDismissDirection) =
        context.behaviourDataStore.edit {
            it[SWIPE_DISMISS_DIRECTION] = direction.name
        }

    suspend fun setSwipeDismissTarget(target: SwipeDismissTarget) =
        context.behaviourDataStore.edit {
            it[SWIPE_DISMISS_TARGET] = target.name
        }

    suspend fun setShowsWhenEmpty(enabled: Boolean) = context.behaviourDataStore.edit {
        it[SHOWS_WHEN_EMPTY] = enabled
    }

    suspend fun setShowsWhenEmptyShowIcon(enabled: Boolean) = context.behaviourDataStore.edit {
        it[SHOWS_WHEN_EMPTY_SHOW_ICON] = enabled
    }

    suspend fun setNetworkSpeedFormat(format: NetworkSpeedFormat) = context.behaviourDataStore.edit { it[PILL_SPEED_FORMAT] = format.name }
    suspend fun setPersistentPillPosition(left: Boolean, position: Float) = context.behaviourDataStore.edit { if (left) it[PILL_LEFT_POSITION] = position.coerceIn(0f, 1f) else it[PILL_RIGHT_POSITION] = position.coerceIn(0f, 1f) }
    suspend fun setPersistentPillBatteryStyle(style: PillBatteryStyle) = context.behaviourDataStore.edit { it[PILL_BATTERY_STYLE] = style.name }
    suspend fun setPersistentPillClockFormat(format: PillClockFormat) = context.behaviourDataStore.edit { it[PILL_CLOCK_FORMAT] = format.name }

    suspend fun setPersistentPillWidget(left: Boolean, type: PillWidgetType) = context.behaviourDataStore.edit {
        if (left) it[PILL_LEFT_WIDGET] = type.name else it[PILL_RIGHT_WIDGET] = type.name
        if (left) it[SHOWS_WHEN_EMPTY_SHOW_ICON] = type == PillWidgetType.ICON || type == PillWidgetType.ANIMATED_ICON
    }

    suspend fun setShowsWhenEmptyIcon(icon: IconSource) = context.behaviourDataStore.edit {
        it[SHOWS_WHEN_EMPTY_ICON] = icon.encode()
    }

    /** Drop the chosen icon so the empty pill shows no glyph. */
    suspend fun clearShowsWhenEmptyIcon() = context.behaviourDataStore.edit {
        it.remove(SHOWS_WHEN_EMPTY_ICON)
    }

    suspend fun setShowsWhenEmptyIconColor(color: CutoutColor?) = context.behaviourDataStore.edit {
        if (color == null) it.remove(SHOWS_WHEN_EMPTY_ICON_COLOR)
        else it[SHOWS_WHEN_EMPTY_ICON_COLOR] = color.serialize()
    }

    suspend fun setShowsWhenEmptyClickAction(action: EmptyClickAction) =
        context.behaviourDataStore.edit {
            it[SHOWS_WHEN_EMPTY_CLICK_ACTION] = action.name
        }

    suspend fun setShowsWhenEmptyClickPackage(packageName: String?) =
        context.behaviourDataStore.edit {
            if (packageName == null) it.remove(SHOWS_WHEN_EMPTY_CLICK_PACKAGE)
            else it[SHOWS_WHEN_EMPTY_CLICK_PACKAGE] = packageName
        }

    suspend fun setPersistentPillHoldAction(action: EmptyClickAction) = context.behaviourDataStore.edit { it[PERSISTENT_PILL_HOLD_ACTION] = action.name }
    suspend fun setPersistentPillHoldPackage(packageName: String?) = context.behaviourDataStore.edit {
        if (packageName == null) it.remove(PERSISTENT_PILL_HOLD_PACKAGE) else it[PERSISTENT_PILL_HOLD_PACKAGE] = packageName
    }
    suspend fun setPersistentPillDoubleTapAction(action: EmptyClickAction) = context.behaviourDataStore.edit { it[PERSISTENT_PILL_DOUBLE_TAP_ACTION] = action.name }
    suspend fun setPersistentPillDoubleTapPackage(packageName: String?) = context.behaviourDataStore.edit {
        if (packageName == null) it.remove(PERSISTENT_PILL_DOUBLE_TAP_PACKAGE) else it[PERSISTENT_PILL_DOUBLE_TAP_PACKAGE] = packageName
    }

    /** Persist the ordered set of shortcuts shown in the expanded "center". */
    suspend fun setCenterShortcuts(shortcuts: List<CenterShortcut>) =
        context.behaviourDataStore.edit {
            it[CENTER_SHORTCUTS] = CenterShortcut.encodeList(shortcuts)
        }

    /** Whether each center shortcut shows its name beneath it. */
    suspend fun setCenterShowLabels(enabled: Boolean) = context.behaviourDataStore.edit {
        it[CENTER_SHOW_LABELS] = enabled
    }

    /** Whether each center shortcut's coloured container fills its slot (pill) or stays a disc. */
    suspend fun setCenterFillContainers(enabled: Boolean) = context.behaviourDataStore.edit {
        it[CENTER_FILL_CONTAINERS] = enabled
    }

    /** Whether app shortcuts in the center use their themed (monochrome) icon. */
    suspend fun setCenterThemedIcons(enabled: Boolean) = context.behaviourDataStore.edit {
        it[CENTER_THEMED_ICONS] = enabled
    }

    suspend fun setCameraHoleTapEnabled(enabled: Boolean) = context.behaviourDataStore.edit {
        it[CAMERA_HOLE_TAP_ENABLED] = enabled
    }

    suspend fun setCameraHoleTapAction(action: CameraHoleTapAction) = context.behaviourDataStore.edit {
        it[CAMERA_HOLE_TAP_ACTION] = action.name
    }

    suspend fun setCameraHoleTapHaptics(enabled: Boolean) = context.behaviourDataStore.edit {
        it[CAMERA_HOLE_TAP_HAPTICS] = enabled
    }

    suspend fun setCameraHoleAssistantEnabled(enabled: Boolean) = context.behaviourDataStore.edit {
        it[CAMERA_HOLE_ASSISTANT_ENABLED] = enabled
    }

    /** Sets whether the cutout vibrates on tap */
    suspend fun setVibrateOnTap(enabled: Boolean) = context.behaviourDataStore.edit {
        it[VIBRATE_ON_TAP] = enabled
    }

    /** Sets whether haptic feedback fires when the cutout appears and disappears */
    suspend fun setHapticsOnPop(enabled: Boolean) = context.behaviourDataStore.edit {
        it[HAPTICS_ON_POP] = enabled
    }

    /** Set if notifications appear while Do not disturb is on */
    suspend fun setDisplayWhileDnd(enabled: Boolean) = context.behaviourDataStore.edit {
        it[DISPLAY_WHILE_DND] = enabled
    }

    suspend fun setAlertOnNotification(
        enabled: Boolean,
    ) {
        context.behaviourDataStore.edit {
            it[ALERT_ON_NOTIFICATION] = enabled
        }
    }

    suspend fun setSplitIslandEnabled(enabled: Boolean) =
        context.behaviourDataStore.edit {
            it[SPLIT_ISLAND_ENABLED] = enabled
        }

    suspend fun setSatellitePosition(position: SatellitePosition) =
        context.behaviourDataStore.edit {
            it[SATELLITE_POSITION] = position.name
        }

    private companion object {
        val CUTOUT_ENABLED = booleanPreferencesKey("cutout_enabled")
        val HIDE_ON_LOCKSCREEN = booleanPreferencesKey("hide_on_lockscreen")
        val HIDE_IN_LANDSCAPE = booleanPreferencesKey("hide_in_landscape")
        val HORIZONTAL_CUTOUT_MODE = stringPreferencesKey("horizontal_cutout_mode")
        val ANIMATION_STYLE = stringPreferencesKey("animation_style")
        val ANIMATION_SPEED = stringPreferencesKey("animation_speed")
        val ANIMATION_BOUNCE = stringPreferencesKey("animation_bounce")
        val ACTION_BUTTON_ANIMATION = stringPreferencesKey("action_button_animation")
        val ANIMATION_DURATION_MS = intPreferencesKey("animation_duration_ms")
        val NORMAL_SECONDS = intPreferencesKey("normal_duration_seconds")
        val AUTO_COLLAPSE = booleanPreferencesKey("expanded_auto_collapse")
        val COLLAPSE_SECONDS = intPreferencesKey("expanded_collapse_seconds")
        val DISAPPEAR_ON_SHRINK = booleanPreferencesKey("expanded_disappear_on_shrink")
        val NOTIF_AUTO_EXPAND = booleanPreferencesKey("notifications_auto_expand")
        val NOTIFICATION_ICON_MODE = stringPreferencesKey("notification_icon_mode")
        val NOTIFICATION_ICON_SHAPE = stringPreferencesKey("notification_icon_shape")
        val NOTIFICATION_ICON_STROKE_ENABLED = booleanPreferencesKey("notification_icon_stroke_enabled")
        val NOTIFICATION_ICON_STROKE_COLOR = stringPreferencesKey("notification_icon_stroke_color")
        val IGNORE_SILENT_NOTIFICATIONS = booleanPreferencesKey("ignore_silent_notifications")
        val SHOW_ACTION_BUTTONS = booleanPreferencesKey("show_action_buttons")
        val TOAST_ON_ACTION = booleanPreferencesKey("toast_on_action")
        val SHRINK_ON_SWIPE_UP = booleanPreferencesKey("shrink_on_swipe_up")
        val SWIPE_TO_DISMISS = booleanPreferencesKey("swipe_to_dismiss")
        val SWIPE_DISMISS_DIRECTION = stringPreferencesKey("swipe_dismiss_direction")
        val SWIPE_DISMISS_TARGET = stringPreferencesKey("swipe_dismiss_target")
        val SHOWS_WHEN_EMPTY = booleanPreferencesKey("shows_when_empty")
        val SHOWS_WHEN_EMPTY_SHOW_ICON = booleanPreferencesKey("shows_when_empty_show_icon")
        val PILL_LEFT_WIDGET = stringPreferencesKey("persistent_pill_left_widget")
        val PILL_RIGHT_WIDGET = stringPreferencesKey("persistent_pill_right_widget")
        val PILL_SPEED_FORMAT = stringPreferencesKey("persistent_pill_speed_format")
        val PILL_LEFT_POSITION = floatPreferencesKey("persistent_pill_left_position")
        val PILL_RIGHT_POSITION = floatPreferencesKey("persistent_pill_right_position")
        val PILL_BATTERY_STYLE = stringPreferencesKey("persistent_pill_battery_style")
        val PILL_CLOCK_FORMAT = stringPreferencesKey("persistent_pill_clock_format")
        val SHOWS_WHEN_EMPTY_ICON = stringPreferencesKey("shows_when_empty_icon")
        val SHOWS_WHEN_EMPTY_ICON_COLOR = stringPreferencesKey("shows_when_empty_icon_color")
        val SHOWS_WHEN_EMPTY_CLICK_ACTION = stringPreferencesKey("shows_when_empty_click_action")
        val SHOWS_WHEN_EMPTY_CLICK_PACKAGE = stringPreferencesKey("shows_when_empty_click_package")
        val PERSISTENT_PILL_HOLD_ACTION = stringPreferencesKey("persistent_pill_hold_action")
        val PERSISTENT_PILL_HOLD_PACKAGE = stringPreferencesKey("persistent_pill_hold_package")
        val PERSISTENT_PILL_DOUBLE_TAP_ACTION = stringPreferencesKey("persistent_pill_double_tap_action")
        val PERSISTENT_PILL_DOUBLE_TAP_PACKAGE = stringPreferencesKey("persistent_pill_double_tap_package")
        val CENTER_SHORTCUTS = stringPreferencesKey("center_shortcuts")
        val CENTER_SHOW_LABELS = booleanPreferencesKey("center_show_labels")
        val CENTER_FILL_CONTAINERS = booleanPreferencesKey("center_fill_containers")
        val CENTER_THEMED_ICONS = booleanPreferencesKey("center_themed_icons")
        val CAMERA_HOLE_TAP_ENABLED = booleanPreferencesKey("camera_hole_tap_enabled")
        val CAMERA_HOLE_TAP_ACTION = stringPreferencesKey("camera_hole_tap_action")
        val CAMERA_HOLE_TAP_HAPTICS = booleanPreferencesKey("camera_hole_tap_haptics")
        val CAMERA_HOLE_ASSISTANT_ENABLED = booleanPreferencesKey("camera_hole_assistant_enabled")
        val VIBRATE_ON_TAP = booleanPreferencesKey("vibrate_on_tap")
        val HAPTICS_ON_POP = booleanPreferencesKey("haptics_on_pop")
        val DISMISS_NOTIFICATIONS = booleanPreferencesKey("dismiss_notifications")
        val DISPLAY_WHILE_DND = booleanPreferencesKey("display_while_dnd")
        val SPLIT_ISLAND_ENABLED = booleanPreferencesKey("split_island_enabled")
        val SATELLITE_POSITION = stringPreferencesKey("satellite_position")
        val ALERT_ON_NOTIFICATION = booleanPreferencesKey("alert_on_notification")
    }
}

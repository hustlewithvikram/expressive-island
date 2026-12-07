package com.vikram.expressiveisland.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.phoneTileDataStore: DataStore<Preferences> by preferencesDataStore(name = "phone_tile_prefs")

/** The phone tile's own settings, edited on its dedicated settings screen. */
enum class CallState(val key: Preferences.Key<Boolean>) {
    INCOMING(booleanPreferencesKey("incoming_enabled")),
    OUTGOING(booleanPreferencesKey("outgoing_enabled")),
    ONGOING(booleanPreferencesKey("ongoing_enabled")),
}

/** What a tap on a compact call pill should do. */
enum class MiniCallTapAction {
    EXPAND_ISLAND,
    OPEN_DIALER,
}

data class PhoneTileSettings(
    /** Show the caller's contact photo on the collapsed pill and expanded card. */
    val showPhoto: Boolean = DEFAULT_SHOW_PHOTO,
    /** Show the ticking call duration on the expanded card. */
    val showDuration: Boolean = DEFAULT_SHOW_DURATION,
    /** Show the call's action buttons (Hang up, and any others the dialer exposes). */
    val showActions: Boolean = DEFAULT_SHOW_ACTIONS,
    /** Independent compact-pill options; legacy showPhoto/showActions remain expanded settings. */
    val miniShowPhoto: Boolean = DEFAULT_SHOW_PHOTO,
    val miniShowActions: Boolean = DEFAULT_SHOW_ACTIONS,
    val miniShowDuration: Boolean = DEFAULT_SHOW_DURATION,
    /** Initial presentation for every new call; users can still expand/collapse each call. */
    val defaultCallUiExpanded: Boolean = DEFAULT_CALL_UI_EXPANDED,
    val incomingDefaultCallUiExpanded: Boolean = DEFAULT_CALL_UI_EXPANDED,
    val outgoingDefaultCallUiExpanded: Boolean = DEFAULT_CALL_UI_EXPANDED,
    val ongoingDefaultCallUiExpanded: Boolean = DEFAULT_CALL_UI_EXPANDED,
    // Expanded content preferences are independent for each call lifecycle state.
    val incomingShowPhoto: Boolean = DEFAULT_SHOW_PHOTO,
    val outgoingShowPhoto: Boolean = DEFAULT_SHOW_PHOTO,
    val ongoingShowPhoto: Boolean = DEFAULT_SHOW_PHOTO,
    val incomingShowActions: Boolean = DEFAULT_SHOW_ACTIONS,
    val outgoingShowActions: Boolean = DEFAULT_SHOW_ACTIONS,
    val ongoingShowActions: Boolean = DEFAULT_SHOW_ACTIONS,
    val incomingShowDuration: Boolean = DEFAULT_SHOW_DURATION,
    val outgoingShowDuration: Boolean = DEFAULT_SHOW_DURATION,
    val ongoingShowDuration: Boolean = DEFAULT_SHOW_DURATION,
    // Mini-pill appearance is independently configurable per call state too.
    val incomingMiniShowPhoto: Boolean = DEFAULT_SHOW_PHOTO,
    val outgoingMiniShowPhoto: Boolean = DEFAULT_SHOW_PHOTO,
    val ongoingMiniShowPhoto: Boolean = DEFAULT_SHOW_PHOTO,
    val incomingMiniShowActions: Boolean = DEFAULT_SHOW_ACTIONS,
    val outgoingMiniShowActions: Boolean = DEFAULT_SHOW_ACTIONS,
    val ongoingMiniShowActions: Boolean = DEFAULT_SHOW_ACTIONS,
    val incomingMiniShowDuration: Boolean = DEFAULT_SHOW_DURATION,
    val outgoingMiniShowDuration: Boolean = DEFAULT_SHOW_DURATION,
    val ongoingMiniShowDuration: Boolean = DEFAULT_SHOW_DURATION,
    /** Show text labels beside the incoming call's wide Answer / Decline icons. */
    val showButtonLabels: Boolean = DEFAULT_SHOW_BUTTON_LABELS,
    /**
     * Use the taller two-row layout for an incoming (ringing) call — caller over a row of Take /
     * Hang up buttons — instead of the compact single row. Connected calls always use the single row.
     */
    val expandedIncomingLayout: Boolean = DEFAULT_EXPANDED_INCOMING,
    /** Independent mini-pill preferences for each phase of the call lifecycle. */
    val incomingMiniCall: Boolean = DEFAULT_MINI_CALL,
    val outgoingMiniCall: Boolean = DEFAULT_MINI_CALL,
    val ongoingMiniCall: Boolean = DEFAULT_MINI_CALL,
    val incomingMiniTapAction: MiniCallTapAction = DEFAULT_MINI_TAP_ACTION,
    val outgoingMiniTapAction: MiniCallTapAction = DEFAULT_MINI_TAP_ACTION,
    val ongoingMiniTapAction: MiniCallTapAction = DEFAULT_MINI_TAP_ACTION,
    /** Collapse an expanded call island when the user touches outside it. */
    val collapseOnOutsideTouch: Boolean = DEFAULT_COLLAPSE_ON_OUTSIDE_TOUCH,
    val incomingEnabled: Boolean = DEFAULT_INCOMING_ENABLED,
    val outgoingEnabled: Boolean = DEFAULT_OUTGOING_ENABLED,
    val ongoingEnabled: Boolean = DEFAULT_ONGOING_ENABLED,
    /** Use the caller's photo as a background only while the connected-call island is expanded. */
    val expandedPhotoBackground: Boolean = DEFAULT_EXPANDED_PHOTO_BACKGROUND,
    /** Blur the expanded caller-photo background. */
    val expandedPhotoBlur: Boolean = DEFAULT_EXPANDED_PHOTO_BLUR,
    /** Blur radius in dp, clamped by the settings UI. */
    val expandedPhotoBlurRadius: Float = DEFAULT_EXPANDED_PHOTO_BLUR_RADIUS,
    /** Colour of the icon container (fallback disc shown when there's no contact photo). Null = default. */
    val iconContainerColor: CutoutColor? = null,
    /** Fill of the hang-up / end-call button. */
    val hangUpColor: CutoutColor = DEFAULT_HANG_UP_COLOR,
    /** Fill shared by every other call button (answer, mute, speaker, …). */
    val otherButtonColor: CutoutColor = DEFAULT_OTHER_BUTTON_COLOR,
    /** Incoming Answer button fill. */
    val incomingAnswerColor: CutoutColor = DEFAULT_INCOMING_ANSWER_COLOR,
    /** Incoming Decline button fill. */
    val incomingHangUpColor: CutoutColor = DEFAULT_INCOMING_HANG_UP_COLOR,
    /** Connected-call expanded Hang up button fill. */
    val expandedHangUpColor: CutoutColor = DEFAULT_EXPANDED_HANG_UP_COLOR,
) {
    /** Legacy aggregate retained for older callers and backup compatibility. */
    val miniCall: Boolean
        get() = incomingMiniCall || outgoingMiniCall || ongoingMiniCall

    val anyCallStateEnabled: Boolean
        get() = incomingEnabled || outgoingEnabled || ongoingEnabled

    companion object {
        const val DEFAULT_SHOW_PHOTO = true
        const val DEFAULT_SHOW_DURATION = true
        const val DEFAULT_CALL_UI_EXPANDED = false
        const val DEFAULT_SHOW_ACTIONS = true
        const val DEFAULT_SHOW_BUTTON_LABELS = true
        const val DEFAULT_EXPANDED_INCOMING = true
        const val DEFAULT_MINI_CALL = false
        const val DEFAULT_COLLAPSE_ON_OUTSIDE_TOUCH = true
        val DEFAULT_MINI_TAP_ACTION = MiniCallTapAction.EXPAND_ISLAND
        const val DEFAULT_INCOMING_ENABLED = true
        const val DEFAULT_OUTGOING_ENABLED = true
        const val DEFAULT_ONGOING_ENABLED = true
        const val DEFAULT_EXPANDED_PHOTO_BACKGROUND = false
        const val DEFAULT_EXPANDED_PHOTO_BLUR = true
        const val DEFAULT_EXPANDED_PHOTO_BLUR_RADIUS = 18f

        /** Hang up is red by default (matches the preset red swatch). */
        val DEFAULT_HANG_UP_COLOR: CutoutColor = CutoutColor.Solid(0xFFEF4444)

        /** Every other button follows the Material You primary accent by default. */
        val DEFAULT_OTHER_BUTTON_COLOR: CutoutColor = CutoutColor.Dynamic(DynamicRole.PRIMARY)
        val DEFAULT_INCOMING_ANSWER_COLOR: CutoutColor = CutoutColor.Dynamic(DynamicRole.PRIMARY)
        val DEFAULT_INCOMING_HANG_UP_COLOR: CutoutColor = CutoutColor.Solid(0xFFEF4444)
        val DEFAULT_EXPANDED_HANG_UP_COLOR: CutoutColor = CutoutColor.Solid(0xFFEF4444)
    }
}

/** Persists the phone tile's display options (contact photo, duration, action buttons). */
class PhoneTilePreferences(private val context: Context) : JsonSerializable {

    val settings: Flow<PhoneTileSettings> = context.phoneTileDataStore.data.map { prefs ->
        PhoneTileSettings(
            showPhoto = prefs[SHOW_PHOTO] ?: PhoneTileSettings.DEFAULT_SHOW_PHOTO,
            showDuration = prefs[SHOW_DURATION] ?: PhoneTileSettings.DEFAULT_SHOW_DURATION,
            showActions = prefs[SHOW_ACTIONS] ?: PhoneTileSettings.DEFAULT_SHOW_ACTIONS,
            miniShowPhoto = prefs[MINI_SHOW_PHOTO] ?: prefs[SHOW_PHOTO] ?: PhoneTileSettings.DEFAULT_SHOW_PHOTO,
            miniShowActions = prefs[MINI_SHOW_ACTIONS] ?: prefs[SHOW_ACTIONS] ?: PhoneTileSettings.DEFAULT_SHOW_ACTIONS,
            miniShowDuration = prefs[MINI_SHOW_DURATION] ?: prefs[SHOW_DURATION] ?: PhoneTileSettings.DEFAULT_SHOW_DURATION,
            defaultCallUiExpanded = prefs[DEFAULT_CALL_UI_EXPANDED] ?: PhoneTileSettings.DEFAULT_CALL_UI_EXPANDED,
            incomingDefaultCallUiExpanded = prefs[INCOMING_DEFAULT_CALL_UI_EXPANDED] ?: prefs[DEFAULT_CALL_UI_EXPANDED] ?: PhoneTileSettings.DEFAULT_CALL_UI_EXPANDED,
            incomingShowPhoto = prefs[INCOMING_SHOW_PHOTO] ?: prefs[SHOW_PHOTO] ?: PhoneTileSettings.DEFAULT_SHOW_PHOTO,
            incomingShowActions = prefs[INCOMING_SHOW_ACTIONS] ?: prefs[SHOW_ACTIONS] ?: PhoneTileSettings.DEFAULT_SHOW_ACTIONS,
            incomingShowDuration = prefs[INCOMING_SHOW_DURATION] ?: prefs[SHOW_DURATION] ?: PhoneTileSettings.DEFAULT_SHOW_DURATION,
            incomingMiniShowPhoto = prefs[INCOMING_MINI_SHOW_PHOTO] ?: prefs[MINI_SHOW_PHOTO] ?: PhoneTileSettings.DEFAULT_SHOW_PHOTO,
            incomingMiniShowActions = prefs[INCOMING_MINI_SHOW_ACTIONS] ?: prefs[MINI_SHOW_ACTIONS] ?: PhoneTileSettings.DEFAULT_SHOW_ACTIONS,
            incomingMiniShowDuration = prefs[INCOMING_MINI_SHOW_DURATION] ?: prefs[MINI_SHOW_DURATION] ?: PhoneTileSettings.DEFAULT_SHOW_DURATION,
            outgoingDefaultCallUiExpanded = prefs[OUTGOING_DEFAULT_CALL_UI_EXPANDED] ?: prefs[DEFAULT_CALL_UI_EXPANDED] ?: PhoneTileSettings.DEFAULT_CALL_UI_EXPANDED,
            outgoingShowPhoto = prefs[OUTGOING_SHOW_PHOTO] ?: prefs[SHOW_PHOTO] ?: PhoneTileSettings.DEFAULT_SHOW_PHOTO,
            outgoingShowActions = prefs[OUTGOING_SHOW_ACTIONS] ?: prefs[SHOW_ACTIONS] ?: PhoneTileSettings.DEFAULT_SHOW_ACTIONS,
            outgoingShowDuration = prefs[OUTGOING_SHOW_DURATION] ?: prefs[SHOW_DURATION] ?: PhoneTileSettings.DEFAULT_SHOW_DURATION,
            outgoingMiniShowPhoto = prefs[OUTGOING_MINI_SHOW_PHOTO] ?: prefs[MINI_SHOW_PHOTO] ?: PhoneTileSettings.DEFAULT_SHOW_PHOTO,
            outgoingMiniShowActions = prefs[OUTGOING_MINI_SHOW_ACTIONS] ?: prefs[MINI_SHOW_ACTIONS] ?: PhoneTileSettings.DEFAULT_SHOW_ACTIONS,
            outgoingMiniShowDuration = prefs[OUTGOING_MINI_SHOW_DURATION] ?: prefs[MINI_SHOW_DURATION] ?: PhoneTileSettings.DEFAULT_SHOW_DURATION,
            ongoingDefaultCallUiExpanded = prefs[ONGOING_DEFAULT_CALL_UI_EXPANDED] ?: prefs[DEFAULT_CALL_UI_EXPANDED] ?: PhoneTileSettings.DEFAULT_CALL_UI_EXPANDED,
            ongoingShowPhoto = prefs[ONGOING_SHOW_PHOTO] ?: prefs[SHOW_PHOTO] ?: PhoneTileSettings.DEFAULT_SHOW_PHOTO,
            ongoingShowActions = prefs[ONGOING_SHOW_ACTIONS] ?: prefs[SHOW_ACTIONS] ?: PhoneTileSettings.DEFAULT_SHOW_ACTIONS,
            ongoingShowDuration = prefs[ONGOING_SHOW_DURATION] ?: prefs[SHOW_DURATION] ?: PhoneTileSettings.DEFAULT_SHOW_DURATION,
            ongoingMiniShowPhoto = prefs[ONGOING_MINI_SHOW_PHOTO] ?: prefs[MINI_SHOW_PHOTO] ?: PhoneTileSettings.DEFAULT_SHOW_PHOTO,
            ongoingMiniShowActions = prefs[ONGOING_MINI_SHOW_ACTIONS] ?: prefs[MINI_SHOW_ACTIONS] ?: PhoneTileSettings.DEFAULT_SHOW_ACTIONS,
            ongoingMiniShowDuration = prefs[ONGOING_MINI_SHOW_DURATION] ?: prefs[MINI_SHOW_DURATION] ?: PhoneTileSettings.DEFAULT_SHOW_DURATION,
            showButtonLabels = prefs[SHOW_BUTTON_LABELS] ?: PhoneTileSettings.DEFAULT_SHOW_BUTTON_LABELS,
            expandedIncomingLayout = prefs[EXPANDED_INCOMING] ?: PhoneTileSettings.DEFAULT_EXPANDED_INCOMING,
            incomingMiniCall = prefs[INCOMING_MINI_CALL]
                ?: prefs[MINI_CALL] ?: PhoneTileSettings.DEFAULT_MINI_CALL,
            outgoingMiniCall = prefs[OUTGOING_MINI_CALL]
                ?: prefs[MINI_CALL] ?: PhoneTileSettings.DEFAULT_MINI_CALL,
            ongoingMiniCall = prefs[ONGOING_MINI_CALL]
                ?: prefs[MINI_CALL] ?: PhoneTileSettings.DEFAULT_MINI_CALL,
            incomingMiniTapAction = prefs[INCOMING_MINI_TAP_ACTION]?.let {
                runCatching { MiniCallTapAction.valueOf(it) }.getOrNull()
            } ?: PhoneTileSettings.DEFAULT_MINI_TAP_ACTION,
            outgoingMiniTapAction = prefs[OUTGOING_MINI_TAP_ACTION]?.let {
                runCatching { MiniCallTapAction.valueOf(it) }.getOrNull()
            } ?: PhoneTileSettings.DEFAULT_MINI_TAP_ACTION,
            ongoingMiniTapAction = prefs[ONGOING_MINI_TAP_ACTION]?.let {
                runCatching { MiniCallTapAction.valueOf(it) }.getOrNull()
            } ?: PhoneTileSettings.DEFAULT_MINI_TAP_ACTION,
            collapseOnOutsideTouch = prefs[COLLAPSE_ON_OUTSIDE_TOUCH]
                ?: PhoneTileSettings.DEFAULT_COLLAPSE_ON_OUTSIDE_TOUCH,
            incomingEnabled = prefs[INCOMING_ENABLED] ?: PhoneTileSettings.DEFAULT_INCOMING_ENABLED,
            outgoingEnabled = prefs[OUTGOING_ENABLED] ?: PhoneTileSettings.DEFAULT_OUTGOING_ENABLED,
            ongoingEnabled = prefs[ONGOING_ENABLED] ?: PhoneTileSettings.DEFAULT_ONGOING_ENABLED,
            expandedPhotoBackground = prefs[EXPANDED_PHOTO_BACKGROUND] ?: PhoneTileSettings.DEFAULT_EXPANDED_PHOTO_BACKGROUND,
            expandedPhotoBlur = prefs[EXPANDED_PHOTO_BLUR] ?: PhoneTileSettings.DEFAULT_EXPANDED_PHOTO_BLUR,
            expandedPhotoBlurRadius = prefs[EXPANDED_PHOTO_BLUR_RADIUS]?.toFloatOrNull()
                ?.coerceIn(0f, 40f) ?: PhoneTileSettings.DEFAULT_EXPANDED_PHOTO_BLUR_RADIUS,
            iconContainerColor = CutoutColor.deserialize(prefs[ICON_CONTAINER_COLOR]),
            hangUpColor = CutoutColor.deserialize(prefs[HANG_UP_COLOR])
                ?: PhoneTileSettings.DEFAULT_HANG_UP_COLOR,
            otherButtonColor = CutoutColor.deserialize(prefs[OTHER_BUTTON_COLOR])
                ?: PhoneTileSettings.DEFAULT_OTHER_BUTTON_COLOR,
            incomingAnswerColor = CutoutColor.deserialize(prefs[INCOMING_ANSWER_COLOR])
                ?: PhoneTileSettings.DEFAULT_INCOMING_ANSWER_COLOR,
            incomingHangUpColor = CutoutColor.deserialize(prefs[INCOMING_HANG_UP_COLOR])
                ?: PhoneTileSettings.DEFAULT_INCOMING_HANG_UP_COLOR,
            expandedHangUpColor = CutoutColor.deserialize(prefs[EXPANDED_HANG_UP_COLOR])
                ?: PhoneTileSettings.DEFAULT_EXPANDED_HANG_UP_COLOR,
        )
    }

    /** Exports the current [PhoneTileSettings] as a JSON string. */
    override suspend fun toJson(): String {
        val s = settings.first()
        return JSONObject().apply {
            put("showPhoto", s.showPhoto)
            put("showDuration", s.showDuration)
            put("showActions", s.showActions)
            put("miniShowPhoto", s.miniShowPhoto)
            put("miniShowActions", s.miniShowActions)
            put("miniShowDuration", s.miniShowDuration)
            put("defaultCallUiExpanded", s.defaultCallUiExpanded)
            put("incomingDefaultCallUiExpanded", s.incomingDefaultCallUiExpanded)
            put("outgoingDefaultCallUiExpanded", s.outgoingDefaultCallUiExpanded)
            put("ongoingDefaultCallUiExpanded", s.ongoingDefaultCallUiExpanded)
            put("incomingShowPhoto", s.incomingShowPhoto)
            put("incomingShowActions", s.incomingShowActions)
            put("incomingShowDuration", s.incomingShowDuration)
            put("incomingMiniShowPhoto", s.incomingMiniShowPhoto)
            put("incomingMiniShowActions", s.incomingMiniShowActions)
            put("incomingMiniShowDuration", s.incomingMiniShowDuration)
            put("outgoingShowPhoto", s.outgoingShowPhoto)
            put("outgoingShowActions", s.outgoingShowActions)
            put("outgoingShowDuration", s.outgoingShowDuration)
            put("outgoingMiniShowPhoto", s.outgoingMiniShowPhoto)
            put("outgoingMiniShowActions", s.outgoingMiniShowActions)
            put("outgoingMiniShowDuration", s.outgoingMiniShowDuration)
            put("ongoingShowPhoto", s.ongoingShowPhoto)
            put("ongoingShowActions", s.ongoingShowActions)
            put("ongoingShowDuration", s.ongoingShowDuration)
            put("ongoingMiniShowPhoto", s.ongoingMiniShowPhoto)
            put("ongoingMiniShowActions", s.ongoingMiniShowActions)
            put("ongoingMiniShowDuration", s.ongoingMiniShowDuration)
            put("showButtonLabels", s.showButtonLabels)
            put("expandedIncomingLayout", s.expandedIncomingLayout)
            put("miniCall", s.miniCall)
            put("incomingMiniCall", s.incomingMiniCall)
            put("outgoingMiniCall", s.outgoingMiniCall)
            put("ongoingMiniCall", s.ongoingMiniCall)
            put("incomingMiniTapAction", s.incomingMiniTapAction.name)
            put("outgoingMiniTapAction", s.outgoingMiniTapAction.name)
            put("ongoingMiniTapAction", s.ongoingMiniTapAction.name)
            put("collapseOnOutsideTouch", s.collapseOnOutsideTouch)
            put("incomingEnabled", s.incomingEnabled)
            put("outgoingEnabled", s.outgoingEnabled)
            put("ongoingEnabled", s.ongoingEnabled)
            put("expandedPhotoBackground", s.expandedPhotoBackground)
            put("expandedPhotoBlur", s.expandedPhotoBlur)
            put("expandedPhotoBlurRadius", s.expandedPhotoBlurRadius.toDouble())
            put("iconContainerColor", s.iconContainerColor?.serialize() ?: JSONObject.NULL)
            put("hangUpColor", s.hangUpColor.serialize())
            put("otherButtonColor", s.otherButtonColor.serialize())
            put("incomingAnswerColor", s.incomingAnswerColor.serialize())
            put("incomingHangUpColor", s.incomingHangUpColor.serialize())
            put("expandedHangUpColor", s.expandedHangUpColor.serialize())
        }.toString()
    }

    /** Applies the [PhoneTileSettings] object exported by [toJson]; absent fields are left as-is. */
    override suspend fun fromJson(json: String) {
        val obj = JSONObject(json)
        context.phoneTileDataStore.edit {
            if (obj.has("showPhoto")) it[SHOW_PHOTO] = obj.getBoolean("showPhoto")
            if (obj.has("showDuration")) it[SHOW_DURATION] = obj.getBoolean("showDuration")
            if (obj.has("showActions")) it[SHOW_ACTIONS] = obj.getBoolean("showActions")
            if (obj.has("miniShowPhoto")) it[MINI_SHOW_PHOTO] = obj.getBoolean("miniShowPhoto")
            else if (obj.has("showPhoto")) it[MINI_SHOW_PHOTO] = obj.getBoolean("showPhoto")
            if (obj.has("miniShowActions")) it[MINI_SHOW_ACTIONS] = obj.getBoolean("miniShowActions")
            else if (obj.has("showActions")) it[MINI_SHOW_ACTIONS] = obj.getBoolean("showActions")
            if (obj.has("miniShowDuration")) it[MINI_SHOW_DURATION] = obj.getBoolean("miniShowDuration")
            else if (obj.has("showDuration")) it[MINI_SHOW_DURATION] = obj.getBoolean("showDuration")
            if (obj.has("defaultCallUiExpanded")) it[DEFAULT_CALL_UI_EXPANDED] = obj.getBoolean("defaultCallUiExpanded")
            if (obj.has("incomingDefaultCallUiExpanded")) it[INCOMING_DEFAULT_CALL_UI_EXPANDED] = obj.getBoolean("incomingDefaultCallUiExpanded")
            else if (obj.has("defaultCallUiExpanded")) it[INCOMING_DEFAULT_CALL_UI_EXPANDED] = obj.getBoolean("defaultCallUiExpanded")
            if (obj.has("outgoingDefaultCallUiExpanded")) it[OUTGOING_DEFAULT_CALL_UI_EXPANDED] = obj.getBoolean("outgoingDefaultCallUiExpanded")
            else if (obj.has("defaultCallUiExpanded")) it[OUTGOING_DEFAULT_CALL_UI_EXPANDED] = obj.getBoolean("defaultCallUiExpanded")
            if (obj.has("ongoingDefaultCallUiExpanded")) it[ONGOING_DEFAULT_CALL_UI_EXPANDED] = obj.getBoolean("ongoingDefaultCallUiExpanded")
            else if (obj.has("defaultCallUiExpanded")) it[ONGOING_DEFAULT_CALL_UI_EXPANDED] = obj.getBoolean("defaultCallUiExpanded")
            if (obj.has("incomingShowPhoto")) it[INCOMING_SHOW_PHOTO] = obj.getBoolean("incomingShowPhoto")
            if (obj.has("incomingShowActions")) it[INCOMING_SHOW_ACTIONS] = obj.getBoolean("incomingShowActions")
            if (obj.has("incomingShowDuration")) it[INCOMING_SHOW_DURATION] = obj.getBoolean("incomingShowDuration")
            if (obj.has("incomingMiniShowPhoto")) it[INCOMING_MINI_SHOW_PHOTO] = obj.getBoolean("incomingMiniShowPhoto")
            if (obj.has("incomingMiniShowActions")) it[INCOMING_MINI_SHOW_ACTIONS] = obj.getBoolean("incomingMiniShowActions")
            if (obj.has("incomingMiniShowDuration")) it[INCOMING_MINI_SHOW_DURATION] = obj.getBoolean("incomingMiniShowDuration")
            if (obj.has("outgoingShowPhoto")) it[OUTGOING_SHOW_PHOTO] = obj.getBoolean("outgoingShowPhoto")
            if (obj.has("outgoingShowActions")) it[OUTGOING_SHOW_ACTIONS] = obj.getBoolean("outgoingShowActions")
            if (obj.has("outgoingShowDuration")) it[OUTGOING_SHOW_DURATION] = obj.getBoolean("outgoingShowDuration")
            if (obj.has("outgoingMiniShowPhoto")) it[OUTGOING_MINI_SHOW_PHOTO] = obj.getBoolean("outgoingMiniShowPhoto")
            if (obj.has("outgoingMiniShowActions")) it[OUTGOING_MINI_SHOW_ACTIONS] = obj.getBoolean("outgoingMiniShowActions")
            if (obj.has("outgoingMiniShowDuration")) it[OUTGOING_MINI_SHOW_DURATION] = obj.getBoolean("outgoingMiniShowDuration")
            if (obj.has("ongoingShowPhoto")) it[ONGOING_SHOW_PHOTO] = obj.getBoolean("ongoingShowPhoto")
            if (obj.has("ongoingShowActions")) it[ONGOING_SHOW_ACTIONS] = obj.getBoolean("ongoingShowActions")
            if (obj.has("ongoingShowDuration")) it[ONGOING_SHOW_DURATION] = obj.getBoolean("ongoingShowDuration")
            if (obj.has("ongoingMiniShowPhoto")) it[ONGOING_MINI_SHOW_PHOTO] = obj.getBoolean("ongoingMiniShowPhoto")
            if (obj.has("ongoingMiniShowActions")) it[ONGOING_MINI_SHOW_ACTIONS] = obj.getBoolean("ongoingMiniShowActions")
            if (obj.has("ongoingMiniShowDuration")) it[ONGOING_MINI_SHOW_DURATION] = obj.getBoolean("ongoingMiniShowDuration")
            if (obj.has("showButtonLabels")) it[SHOW_BUTTON_LABELS] = obj.getBoolean("showButtonLabels")
            if (obj.has("expandedIncomingLayout")) it[EXPANDED_INCOMING] = obj.getBoolean("expandedIncomingLayout")
            // Older backups had one shared miniCall flag. Preserve it for all states unless
            // the backup already contains the newer per-state values.
            if (obj.has("miniCall")) it[MINI_CALL] = obj.getBoolean("miniCall")
            if (obj.has("incomingMiniCall")) it[INCOMING_MINI_CALL] = obj.getBoolean("incomingMiniCall")
            else if (obj.has("miniCall")) it[INCOMING_MINI_CALL] = obj.getBoolean("miniCall")
            if (obj.has("outgoingMiniCall")) it[OUTGOING_MINI_CALL] = obj.getBoolean("outgoingMiniCall")
            else if (obj.has("miniCall")) it[OUTGOING_MINI_CALL] = obj.getBoolean("miniCall")
            if (obj.has("ongoingMiniCall")) it[ONGOING_MINI_CALL] = obj.getBoolean("ongoingMiniCall")
            else if (obj.has("miniCall")) it[ONGOING_MINI_CALL] = obj.getBoolean("miniCall")
            if (obj.has("incomingMiniTapAction")) {
                runCatching { MiniCallTapAction.valueOf(obj.getString("incomingMiniTapAction")) }
                    .getOrNull()?.let { value -> it[INCOMING_MINI_TAP_ACTION] = value.name }
            }
            if (obj.has("outgoingMiniTapAction")) {
                runCatching { MiniCallTapAction.valueOf(obj.getString("outgoingMiniTapAction")) }
                    .getOrNull()?.let { value -> it[OUTGOING_MINI_TAP_ACTION] = value.name }
            }
            if (obj.has("ongoingMiniTapAction")) {
                runCatching { MiniCallTapAction.valueOf(obj.getString("ongoingMiniTapAction")) }
                    .getOrNull()?.let { value -> it[ONGOING_MINI_TAP_ACTION] = value.name }
            }
            if (obj.has("incomingEnabled")) it[INCOMING_ENABLED] = obj.getBoolean("incomingEnabled")
            if (obj.has("outgoingEnabled")) it[OUTGOING_ENABLED] = obj.getBoolean("outgoingEnabled")
            if (obj.has("ongoingEnabled")) it[ONGOING_ENABLED] = obj.getBoolean("ongoingEnabled")
            if (obj.has("collapseOnOutsideTouch")) it[COLLAPSE_ON_OUTSIDE_TOUCH] = obj.getBoolean("collapseOnOutsideTouch")
            if (obj.has("expandedPhotoBackground")) it[EXPANDED_PHOTO_BACKGROUND] = obj.getBoolean("expandedPhotoBackground")
            if (obj.has("expandedPhotoBlur")) it[EXPANDED_PHOTO_BLUR] = obj.getBoolean("expandedPhotoBlur")
            if (obj.has("expandedPhotoBlurRadius")) it[EXPANDED_PHOTO_BLUR_RADIUS] = obj.getDouble("expandedPhotoBlurRadius").toString()
            if (obj.has("iconContainerColor")) {
                val raw = if (obj.isNull("iconContainerColor")) null else obj.optString("iconContainerColor")
                val color = CutoutColor.deserialize(raw)
                if (color == null) it.remove(ICON_CONTAINER_COLOR) else it[ICON_CONTAINER_COLOR] = color.serialize()
            }
            if (obj.has("hangUpColor") && !obj.isNull("hangUpColor")) {
                CutoutColor.deserialize(obj.optString("hangUpColor"))?.let { c -> it[HANG_UP_COLOR] = c.serialize() }
            }
            if (obj.has("otherButtonColor") && !obj.isNull("otherButtonColor")) {
                CutoutColor.deserialize(obj.optString("otherButtonColor"))?.let { c -> it[OTHER_BUTTON_COLOR] = c.serialize() }
            }
            if (obj.has("incomingAnswerColor") && !obj.isNull("incomingAnswerColor")) {
                CutoutColor.deserialize(obj.optString("incomingAnswerColor"))?.let { c -> it[INCOMING_ANSWER_COLOR] = c.serialize() }
            }
            if (obj.has("incomingHangUpColor") && !obj.isNull("incomingHangUpColor")) {
                CutoutColor.deserialize(obj.optString("incomingHangUpColor"))?.let { c -> it[INCOMING_HANG_UP_COLOR] = c.serialize() }
            }
            if (obj.has("expandedHangUpColor") && !obj.isNull("expandedHangUpColor")) {
                CutoutColor.deserialize(obj.optString("expandedHangUpColor"))?.let { c -> it[EXPANDED_HANG_UP_COLOR] = c.serialize() }
            }
        }
    }

    suspend fun setShowPhoto(enabled: Boolean) = context.phoneTileDataStore.edit {
        it[SHOW_PHOTO] = enabled
    }

    suspend fun setMiniShowPhoto(enabled: Boolean) = context.phoneTileDataStore.edit { it[MINI_SHOW_PHOTO] = enabled }
    suspend fun setMiniShowActions(enabled: Boolean) = context.phoneTileDataStore.edit { it[MINI_SHOW_ACTIONS] = enabled }
    suspend fun setMiniShowDuration(enabled: Boolean) = context.phoneTileDataStore.edit { it[MINI_SHOW_DURATION] = enabled }

    suspend fun setIncomingShowPhoto(value: Boolean) = context.phoneTileDataStore.edit { it[INCOMING_SHOW_PHOTO] = value }
    suspend fun setIncomingShowActions(value: Boolean) = context.phoneTileDataStore.edit { it[INCOMING_SHOW_ACTIONS] = value }
    suspend fun setIncomingShowDuration(value: Boolean) = context.phoneTileDataStore.edit { it[INCOMING_SHOW_DURATION] = value }
    suspend fun setIncomingMiniShowPhoto(value: Boolean) = context.phoneTileDataStore.edit { it[INCOMING_MINI_SHOW_PHOTO] = value }
    suspend fun setIncomingMiniShowActions(value: Boolean) = context.phoneTileDataStore.edit { it[INCOMING_MINI_SHOW_ACTIONS] = value }
    suspend fun setIncomingMiniShowDuration(value: Boolean) = context.phoneTileDataStore.edit { it[INCOMING_MINI_SHOW_DURATION] = value }
    suspend fun setOutgoingShowPhoto(value: Boolean) = context.phoneTileDataStore.edit { it[OUTGOING_SHOW_PHOTO] = value }
    suspend fun setOutgoingShowActions(value: Boolean) = context.phoneTileDataStore.edit { it[OUTGOING_SHOW_ACTIONS] = value }
    suspend fun setOutgoingShowDuration(value: Boolean) = context.phoneTileDataStore.edit { it[OUTGOING_SHOW_DURATION] = value }
    suspend fun setOutgoingMiniShowPhoto(value: Boolean) = context.phoneTileDataStore.edit { it[OUTGOING_MINI_SHOW_PHOTO] = value }
    suspend fun setOutgoingMiniShowActions(value: Boolean) = context.phoneTileDataStore.edit { it[OUTGOING_MINI_SHOW_ACTIONS] = value }
    suspend fun setOutgoingMiniShowDuration(value: Boolean) = context.phoneTileDataStore.edit { it[OUTGOING_MINI_SHOW_DURATION] = value }
    suspend fun setOngoingShowPhoto(value: Boolean) = context.phoneTileDataStore.edit { it[ONGOING_SHOW_PHOTO] = value }
    suspend fun setOngoingShowActions(value: Boolean) = context.phoneTileDataStore.edit { it[ONGOING_SHOW_ACTIONS] = value }
    suspend fun setOngoingShowDuration(value: Boolean) = context.phoneTileDataStore.edit { it[ONGOING_SHOW_DURATION] = value }
    suspend fun setOngoingMiniShowPhoto(value: Boolean) = context.phoneTileDataStore.edit { it[ONGOING_MINI_SHOW_PHOTO] = value }
    suspend fun setOngoingMiniShowActions(value: Boolean) = context.phoneTileDataStore.edit { it[ONGOING_MINI_SHOW_ACTIONS] = value }
    suspend fun setOngoingMiniShowDuration(value: Boolean) = context.phoneTileDataStore.edit { it[ONGOING_MINI_SHOW_DURATION] = value }

    suspend fun setDefaultCallUiExpanded(state: CallState, expanded: Boolean) = context.phoneTileDataStore.edit {
        it[when (state) {
            CallState.INCOMING -> INCOMING_DEFAULT_CALL_UI_EXPANDED
            CallState.OUTGOING -> OUTGOING_DEFAULT_CALL_UI_EXPANDED
            CallState.ONGOING -> ONGOING_DEFAULT_CALL_UI_EXPANDED
        }] = expanded
    }

    suspend fun setShowDuration(enabled: Boolean) = context.phoneTileDataStore.edit {
        it[SHOW_DURATION] = enabled
    }

    suspend fun setShowActions(enabled: Boolean) = context.phoneTileDataStore.edit {
        it[SHOW_ACTIONS] = enabled
    }

    suspend fun setExpandedIncomingLayout(enabled: Boolean) = context.phoneTileDataStore.edit {
        it[EXPANDED_INCOMING] = enabled
    }

    suspend fun setShowButtonLabels(enabled: Boolean) = context.phoneTileDataStore.edit {
        it[SHOW_BUTTON_LABELS] = enabled
    }

    /** Compatibility setter: applies one value to all three call phases. */
    suspend fun setMiniCall(enabled: Boolean) = context.phoneTileDataStore.edit {
        it[MINI_CALL] = enabled
        it[INCOMING_MINI_CALL] = enabled
        it[OUTGOING_MINI_CALL] = enabled
        it[ONGOING_MINI_CALL] = enabled
    }

    suspend fun setMiniCall(state: CallState, enabled: Boolean) = context.phoneTileDataStore.edit {
        it[when (state) {
            CallState.INCOMING -> INCOMING_MINI_CALL
            CallState.OUTGOING -> OUTGOING_MINI_CALL
            CallState.ONGOING -> ONGOING_MINI_CALL
        }] = enabled
    }

    suspend fun setMiniCallTapAction(state: CallState, action: MiniCallTapAction) =
        context.phoneTileDataStore.edit {
            it[when (state) {
                CallState.INCOMING -> INCOMING_MINI_TAP_ACTION
                CallState.OUTGOING -> OUTGOING_MINI_TAP_ACTION
                CallState.ONGOING -> ONGOING_MINI_TAP_ACTION
            }] = action.name
        }

    suspend fun setCollapseOnOutsideTouch(enabled: Boolean) = context.phoneTileDataStore.edit {
        it[COLLAPSE_ON_OUTSIDE_TOUCH] = enabled
    }

    suspend fun setCallStateEnabled(state: CallState, enabled: Boolean) = context.phoneTileDataStore.edit {
        it[state.key] = enabled
    }

    suspend fun setAllCallStatesEnabled(enabled: Boolean) = context.phoneTileDataStore.edit {
        it[INCOMING_ENABLED] = enabled
        it[OUTGOING_ENABLED] = enabled
        it[ONGOING_ENABLED] = enabled
    }

    suspend fun setExpandedPhotoBackground(enabled: Boolean) = context.phoneTileDataStore.edit {
        it[EXPANDED_PHOTO_BACKGROUND] = enabled
    }

    suspend fun setExpandedPhotoBlur(enabled: Boolean) = context.phoneTileDataStore.edit {
        it[EXPANDED_PHOTO_BLUR] = enabled
    }

    suspend fun setExpandedPhotoBlurRadius(radius: Float) = context.phoneTileDataStore.edit {
        it[EXPANDED_PHOTO_BLUR_RADIUS] = radius.coerceIn(0f, 40f).toString()
    }

    /** A null [color] clears the override, restoring the default accent-tinted icon container. */
    suspend fun setIconContainerColor(color: CutoutColor?) = context.phoneTileDataStore.edit {
        if (color == null) it.remove(ICON_CONTAINER_COLOR) else it[ICON_CONTAINER_COLOR] = color.serialize()
    }

    suspend fun setHangUpColor(color: CutoutColor) = context.phoneTileDataStore.edit {
        it[HANG_UP_COLOR] = color.serialize()
    }

    suspend fun setOtherButtonColor(color: CutoutColor) = context.phoneTileDataStore.edit {
        it[OTHER_BUTTON_COLOR] = color.serialize()
    }

    suspend fun setIncomingAnswerColor(color: CutoutColor) = context.phoneTileDataStore.edit {
        it[INCOMING_ANSWER_COLOR] = color.serialize()
    }

    suspend fun setIncomingHangUpColor(color: CutoutColor) = context.phoneTileDataStore.edit {
        it[INCOMING_HANG_UP_COLOR] = color.serialize()
    }

    suspend fun setExpandedHangUpColor(color: CutoutColor) = context.phoneTileDataStore.edit {
        it[EXPANDED_HANG_UP_COLOR] = color.serialize()
    }

    private companion object {
        val SHOW_PHOTO = booleanPreferencesKey("show_photo")
        val MINI_SHOW_PHOTO = booleanPreferencesKey("mini_show_photo")
        val MINI_SHOW_ACTIONS = booleanPreferencesKey("mini_show_actions")
        val MINI_SHOW_DURATION = booleanPreferencesKey("mini_show_duration")
        val DEFAULT_CALL_UI_EXPANDED = booleanPreferencesKey("default_call_ui_expanded")
        val INCOMING_DEFAULT_CALL_UI_EXPANDED = booleanPreferencesKey("incoming_default_call_ui_expanded")
        val OUTGOING_DEFAULT_CALL_UI_EXPANDED = booleanPreferencesKey("outgoing_default_call_ui_expanded")
        val ONGOING_DEFAULT_CALL_UI_EXPANDED = booleanPreferencesKey("ongoing_default_call_ui_expanded")
        val INCOMING_SHOW_PHOTO = booleanPreferencesKey("incoming_show_photo")
        val INCOMING_SHOW_ACTIONS = booleanPreferencesKey("incoming_show_actions")
        val INCOMING_SHOW_DURATION = booleanPreferencesKey("incoming_show_duration")
        val INCOMING_MINI_SHOW_PHOTO = booleanPreferencesKey("incoming_mini_show_photo")
        val INCOMING_MINI_SHOW_ACTIONS = booleanPreferencesKey("incoming_mini_show_actions")
        val INCOMING_MINI_SHOW_DURATION = booleanPreferencesKey("incoming_mini_show_duration")
        val OUTGOING_SHOW_PHOTO = booleanPreferencesKey("outgoing_show_photo")
        val OUTGOING_SHOW_ACTIONS = booleanPreferencesKey("outgoing_show_actions")
        val OUTGOING_SHOW_DURATION = booleanPreferencesKey("outgoing_show_duration")
        val OUTGOING_MINI_SHOW_PHOTO = booleanPreferencesKey("outgoing_mini_show_photo")
        val OUTGOING_MINI_SHOW_ACTIONS = booleanPreferencesKey("outgoing_mini_show_actions")
        val OUTGOING_MINI_SHOW_DURATION = booleanPreferencesKey("outgoing_mini_show_duration")
        val ONGOING_SHOW_PHOTO = booleanPreferencesKey("ongoing_show_photo")
        val ONGOING_SHOW_ACTIONS = booleanPreferencesKey("ongoing_show_actions")
        val ONGOING_SHOW_DURATION = booleanPreferencesKey("ongoing_show_duration")
        val ONGOING_MINI_SHOW_PHOTO = booleanPreferencesKey("ongoing_mini_show_photo")
        val ONGOING_MINI_SHOW_ACTIONS = booleanPreferencesKey("ongoing_mini_show_actions")
        val ONGOING_MINI_SHOW_DURATION = booleanPreferencesKey("ongoing_mini_show_duration")
        val SHOW_DURATION = booleanPreferencesKey("show_duration")
        val SHOW_ACTIONS = booleanPreferencesKey("show_actions")
        val SHOW_BUTTON_LABELS = booleanPreferencesKey("show_button_labels")
        val EXPANDED_INCOMING = booleanPreferencesKey("expanded_incoming_layout")
        val MINI_CALL = booleanPreferencesKey("mini_call")
        val INCOMING_MINI_CALL = booleanPreferencesKey("incoming_mini_call")
        val OUTGOING_MINI_CALL = booleanPreferencesKey("outgoing_mini_call")
        val ONGOING_MINI_CALL = booleanPreferencesKey("ongoing_mini_call")
        val INCOMING_MINI_TAP_ACTION = stringPreferencesKey("incoming_mini_tap_action")
        val OUTGOING_MINI_TAP_ACTION = stringPreferencesKey("outgoing_mini_tap_action")
        val ONGOING_MINI_TAP_ACTION = stringPreferencesKey("ongoing_mini_tap_action")
        val COLLAPSE_ON_OUTSIDE_TOUCH = booleanPreferencesKey("collapse_on_outside_touch")
        val INCOMING_ENABLED = booleanPreferencesKey("incoming_enabled")
        val OUTGOING_ENABLED = booleanPreferencesKey("outgoing_enabled")
        val ONGOING_ENABLED = booleanPreferencesKey("ongoing_enabled")
        val EXPANDED_PHOTO_BACKGROUND = booleanPreferencesKey("expanded_photo_background")
        val EXPANDED_PHOTO_BLUR = booleanPreferencesKey("expanded_photo_blur")
        val EXPANDED_PHOTO_BLUR_RADIUS = stringPreferencesKey("expanded_photo_blur_radius")
        val ICON_CONTAINER_COLOR = stringPreferencesKey("icon_container_color")
        val HANG_UP_COLOR = stringPreferencesKey("hang_up_color")
        val OTHER_BUTTON_COLOR = stringPreferencesKey("other_button_color")
        val INCOMING_ANSWER_COLOR = stringPreferencesKey("incoming_answer_color")
        val INCOMING_HANG_UP_COLOR = stringPreferencesKey("incoming_hang_up_color")
        val EXPANDED_HANG_UP_COLOR = stringPreferencesKey("expanded_hang_up_color")
    }
}

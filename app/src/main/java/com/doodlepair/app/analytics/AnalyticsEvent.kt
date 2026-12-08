package com.doodlepair.app.analytics

/**
 * Every event the app reports. Names follow Firebase rules (snake_case, at most 40 chars).
 * Events never carry the pair code, user ids or drawing content.
 */
sealed class AnalyticsEvent(val name: String, val params: Map<String, Any> = emptyMap()) {

    /** Which path the user picked on the first pairing screen. */
    data class PairingOptionSelected(val method: PairMethod) :
        AnalyticsEvent("pairing_option_selected", mapOf(PARAM_METHOD to method.value))

    data object PairCodeShared : AnalyticsEvent("pair_code_shared")

    data object PairCodeRegenerated : AnalyticsEvent("pair_code_regenerated")

    data class PairJoined(val method: PairMethod) :
        AnalyticsEvent("pair_joined", mapOf(PARAM_METHOD to method.value))

    data class PairJoinFailed(val method: PairMethod, val reason: JoinFailureReason) :
        AnalyticsEvent(
            "pair_join_failed",
            mapOf(PARAM_METHOD to method.value, PARAM_REASON to reason.value),
        )

    data object PairLeft : AnalyticsEvent("pair_left")

    data object FloatingPenStarted : AnalyticsEvent("floating_pen_started")

    data object FloatingPenStopped : AnalyticsEvent("floating_pen_stopped")

    /** One drawing session: from tapping the pen to tapping the check. */
    data class DrawingSessionEnded(val strokeCount: Int) :
        AnalyticsEvent("drawing_session_ended", mapOf(PARAM_STROKE_COUNT to strokeCount.toLong()))

    data object StrokeSendFailed : AnalyticsEvent("stroke_send_failed")

    data class ItemsErased(val count: Int) :
        AnalyticsEvent("items_erased", mapOf(PARAM_COUNT to count.toLong()))

    data class UndoUsed(val succeeded: Boolean) :
        AnalyticsEvent("undo_used", mapOf(PARAM_SUCCESS to succeeded.toString()))

    data class TextNoteAdded(val length: Int) :
        AnalyticsEvent("text_note_added", mapOf(PARAM_LENGTH to length.toLong()))

    data class PenWidthSelected(val widthIndex: Int) :
        AnalyticsEvent("pen_width_selected", mapOf(PARAM_WIDTH_INDEX to widthIndex.toLong()))

    data class PenColorSelected(val colorIndex: Int) :
        AnalyticsEvent("pen_color_selected", mapOf(PARAM_COLOR_INDEX to colorIndex.toLong()))

    data class CanvasCleared(val succeeded: Boolean) :
        AnalyticsEvent("canvas_cleared", mapOf(PARAM_SUCCESS to succeeded.toString()))

    private companion object {
        const val PARAM_METHOD = "method"
        const val PARAM_REASON = "reason"
        const val PARAM_STROKE_COUNT = "stroke_count"
        const val PARAM_COLOR_INDEX = "color_index"
        const val PARAM_SUCCESS = "success"
        const val PARAM_COUNT = "count"
        const val PARAM_LENGTH = "length"
        const val PARAM_WIDTH_INDEX = "width_index"
    }
}

enum class PairMethod(val value: String) {
    Create("create"),
    Join("join"),
}

enum class JoinFailureReason(val value: String) {
    PairFull("pair_full"),
    Error("error"),
}

/** User properties describe setup state, so funnels can be split by it. */
enum class AnalyticsUserProperty(val propertyName: String) {
    OverlayAllowed("overlay_allowed"),
    WallpaperActive("wallpaper_active"),
}

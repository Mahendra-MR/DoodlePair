package com.doodlepair.app.data.model

/** The ways to open and finish drawing that the user can switch on or off in Settings. */
enum class ShortcutOption(val key: String, val enabledByDefault: Boolean) {
    // Opening
    DoubleTapHome("double_tap_home", enabledByDefault = true),
    NotificationButton("notification_button", enabledByDefault = true),
    FloatingPen("floating_pen", enabledByDefault = false),

    // Finishing
    BackToFinish("back_to_finish", enabledByDefault = true),
    TwoFingerTapToFinish("two_finger_tap_to_finish", enabledByDefault = false),
}

/** Which shortcuts are on; missing entries fall back to each option's default. */
data class ShortcutSettings(private val enabled: Map<ShortcutOption, Boolean> = emptyMap()) {

    fun isEnabled(option: ShortcutOption): Boolean = enabled[option] ?: option.enabledByDefault
}

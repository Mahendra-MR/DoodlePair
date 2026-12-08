package com.doodlepair.app.data.model

/** How long drawings stay on the wallpaper before fading away. */
enum class FadeOption(val key: String, val lifetimeMillis: Long?) {
    Never("never", lifetimeMillis = null),
    OneDay("one_day", lifetimeMillis = 24 * HOUR_MILLIS),
    OneWeek("one_week", lifetimeMillis = 7 * 24 * HOUR_MILLIS),
    ;

    companion object {
        val default = Never

        fun fromKey(key: String?): FadeOption = entries.firstOrNull { it.key == key } ?: default
    }
}

/** The ground the drawings sit on. All are dark, so every pen colour stays visible. */
enum class WallpaperBackground(val key: String) {
    DotGrid("dot_grid"),
    GraphPaper("graph_paper"),
    Plain("plain"),
    ;

    companion object {
        val default = DotGrid

        fun fromKey(key: String?): WallpaperBackground = entries.firstOrNull { it.key == key } ?: default
    }
}

private const val HOUR_MILLIS = 60 * 60 * 1000L

/** Fully visible for most of an item's life, then fades out over the last quarter. */
object Fade {

    private const val FADE_PORTION = 0.25f

    /** Opacity from 0 (gone) to 1; items with no timestamp yet (just sent) are fully visible. */
    fun alpha(createdAt: Long?, now: Long, lifetimeMillis: Long?): Float {
        if (createdAt == null || lifetimeMillis == null) return 1f
        val age = (now - createdAt).coerceAtLeast(0)
        val fadeStart = lifetimeMillis * (1 - FADE_PORTION)
        return when {
            age >= lifetimeMillis -> 0f
            age <= fadeStart -> 1f
            else -> 1f - (age - fadeStart) / (lifetimeMillis - fadeStart)
        }
    }
}

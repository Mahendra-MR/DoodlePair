package com.doodlepair.app.analytics

/** Reports usage. ViewModels and services depend on this, not on Firebase directly. */
interface AnalyticsTracker {

    fun log(event: AnalyticsEvent)

    fun setUserProperty(property: AnalyticsUserProperty, value: Boolean)
}

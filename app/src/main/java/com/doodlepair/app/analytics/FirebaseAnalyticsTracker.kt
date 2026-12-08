package com.doodlepair.app.analytics

import androidx.core.os.bundleOf
import com.google.firebase.analytics.FirebaseAnalytics

class FirebaseAnalyticsTracker(private val firebaseAnalytics: FirebaseAnalytics) : AnalyticsTracker {

    override fun log(event: AnalyticsEvent) {
        firebaseAnalytics.logEvent(event.name, bundleOf(*event.params.toList().toTypedArray()))
    }

    override fun setUserProperty(property: AnalyticsUserProperty, value: Boolean) {
        firebaseAnalytics.setUserProperty(property.propertyName, value.toString())
    }
}

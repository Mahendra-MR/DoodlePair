package com.doodlepair.app.testing

import com.doodlepair.app.analytics.AnalyticsEvent
import com.doodlepair.app.analytics.AnalyticsTracker
import com.doodlepair.app.analytics.AnalyticsUserProperty

class FakeAnalyticsTracker : AnalyticsTracker {

    val events = mutableListOf<AnalyticsEvent>()
    val userProperties = mutableMapOf<AnalyticsUserProperty, Boolean>()

    override fun log(event: AnalyticsEvent) {
        events += event
    }

    override fun setUserProperty(property: AnalyticsUserProperty, value: Boolean) {
        userProperties[property] = value
    }
}

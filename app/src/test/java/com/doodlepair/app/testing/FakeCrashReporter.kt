package com.doodlepair.app.testing

import com.doodlepair.app.crash.CrashReporter

class FakeCrashReporter : CrashReporter {

    val breadcrumbs = mutableListOf<String>()
    val nonFatals = mutableListOf<Pair<Throwable, String>>()

    override fun log(message: String) {
        breadcrumbs += message
    }

    override fun recordNonFatal(throwable: Throwable, message: String) {
        nonFatals += throwable to message
    }
}

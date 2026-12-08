package com.doodlepair.app.crash

/** Reports problems the app recovered from. Crashes themselves are reported automatically. */
interface CrashReporter {

    /** Adds a breadcrumb that appears with the next crash or error report. */
    fun log(message: String)

    /** Records a caught error so it shows up in the crash dashboard. */
    fun recordNonFatal(throwable: Throwable, message: String)
}

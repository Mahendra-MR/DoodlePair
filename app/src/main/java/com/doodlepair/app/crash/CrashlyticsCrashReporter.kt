package com.doodlepair.app.crash

import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics

class CrashlyticsCrashReporter(private val crashlytics: FirebaseCrashlytics) : CrashReporter {

    override fun log(message: String) {
        Log.i(TAG, message)
        crashlytics.log(message)
    }

    override fun recordNonFatal(throwable: Throwable, message: String) {
        Log.w(TAG, message, throwable)
        crashlytics.log(message)
        crashlytics.recordException(throwable)
    }

    private companion object {
        const val TAG = "DoodlePair"
    }
}

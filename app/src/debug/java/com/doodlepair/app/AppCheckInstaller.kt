package com.doodlepair.app

import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug builds aren't from the Play Store, so Play Integrity can't vouch for them. The debug
 * provider prints a token to Logcat; add it under App Check → Manage debug tokens in Firebase.
 */
object AppCheckInstaller {
    fun install() {
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    }
}

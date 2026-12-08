package com.doodlepair.app.di

import android.content.Context
import com.doodlepair.app.analytics.AnalyticsTracker
import com.doodlepair.app.analytics.FirebaseAnalyticsTracker
import com.doodlepair.app.crash.CrashReporter
import com.doodlepair.app.crash.CrashlyticsCrashReporter
import com.doodlepair.app.data.export.DrawingExporter
import com.doodlepair.app.data.export.GalleryDrawingExporter
import com.doodlepair.app.data.local.UserPreferencesRepository
import com.doodlepair.app.data.local.userPreferencesDataStore
import com.doodlepair.app.data.remote.FirebaseAuthDataSource
import com.doodlepair.app.data.remote.FirebaseCanvasDataSource
import com.doodlepair.app.data.remote.FirebasePairDataSource
import com.doodlepair.app.data.repository.CanvasRepository
import com.doodlepair.app.data.repository.DefaultCanvasRepository
import com.doodlepair.app.data.repository.DefaultPairingRepository
import com.doodlepair.app.data.repository.PairingRepository
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.database.FirebaseDatabase

/** Creates the app's shared dependencies once, for ViewModels and services to use. */
class AppContainer(context: Context) {

    private val database = FirebaseDatabase.getInstance()
    private val authDataSource = FirebaseAuthDataSource(FirebaseAuth.getInstance())

    val crashReporter: CrashReporter = CrashlyticsCrashReporter(FirebaseCrashlytics.getInstance())

    val analytics: AnalyticsTracker = FirebaseAnalyticsTracker(FirebaseAnalytics.getInstance(context))

    val userPreferencesRepository = UserPreferencesRepository(context.userPreferencesDataStore)

    val pairingRepository: PairingRepository = DefaultPairingRepository(
        authDataSource = authDataSource,
        pairDataSource = FirebasePairDataSource(database),
        userPreferencesRepository = userPreferencesRepository,
        crashReporter = crashReporter,
    )

    val drawingExporter: DrawingExporter = GalleryDrawingExporter(context)

    val canvasRepository: CanvasRepository = DefaultCanvasRepository(
        authDataSource = authDataSource,
        canvasDataSource = FirebaseCanvasDataSource(database),
        pairingRepository = pairingRepository,
        crashReporter = crashReporter,
    )
}

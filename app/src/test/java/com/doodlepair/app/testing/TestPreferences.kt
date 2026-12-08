package com.doodlepair.app.testing

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.doodlepair.app.data.local.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import org.junit.rules.TemporaryFolder
import java.io.File

/** A real DataStore in a temporary folder, so preference logic is tested as it runs in the app. */
fun createTestPreferences(folder: TemporaryFolder, scope: CoroutineScope): UserPreferencesRepository =
    UserPreferencesRepository(
        PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(folder.root, "test_user_preferences.preferences_pb") },
        ),
    )

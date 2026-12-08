package com.doodlepair.app.ui.settings

import com.doodlepair.app.data.local.UserPreferencesRepository
import com.doodlepair.app.data.model.FadeOption
import com.doodlepair.app.data.model.ShortcutOption
import com.doodlepair.app.data.model.WallpaperBackground
import com.doodlepair.app.testing.FakePairingRepository
import com.doodlepair.app.testing.MainDispatcherRule
import com.doodlepair.app.testing.createTestPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val tmpFolder: TemporaryFolder = TemporaryFolder.builder().assureDeletion().build()

    private val pairingRepository = FakePairingRepository(initialCode = "K7QH2M")
    private lateinit var preferences: UserPreferencesRepository

    private fun TestScope.createViewModel(): SettingsViewModel {
        preferences = createTestPreferences(tmpFolder, backgroundScope)
        val viewModel = SettingsViewModel(pairingRepository, preferences)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `starts with no name and the default shortcuts`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("", state.displayName)
        ShortcutOption.entries.forEach { assertEquals(it.enabledByDefault, state.shortcuts.isEnabled(it)) }
    }

    @Test
    fun `saving a name shares it through the pairing repository`() = runTest {
        val viewModel = createViewModel()

        viewModel.onDisplayNameSaved("Mahendra")
        advanceUntilIdle()

        assertEquals("Mahendra", pairingRepository.displayName.value)
        assertEquals("Mahendra", viewModel.uiState.value.displayName)
    }

    @Test
    fun `each shortcut switch is saved`() = runTest {
        val viewModel = createViewModel()

        viewModel.onShortcutChange(ShortcutOption.FloatingPen, true)
        viewModel.onShortcutChange(ShortcutOption.BackToFinish, false)
        advanceUntilIdle()

        val saved = preferences.shortcutSettings.first()
        assertTrue(saved.isEnabled(ShortcutOption.FloatingPen))
        assertFalse(saved.isEnabled(ShortcutOption.BackToFinish))
        assertTrue(viewModel.uiState.value.shortcuts.isEnabled(ShortcutOption.FloatingPen))
    }

    @Test
    fun `wallpaper background and fading are saved`() = runTest {
        val viewModel = createViewModel()

        viewModel.onWallpaperBackgroundChange(WallpaperBackground.GraphPaper)
        viewModel.onFadeOptionChange(FadeOption.OneDay)
        advanceUntilIdle()

        assertEquals(WallpaperBackground.GraphPaper, viewModel.uiState.value.wallpaperBackground)
        assertEquals(FadeOption.OneDay, viewModel.uiState.value.fadeOption)
    }
}

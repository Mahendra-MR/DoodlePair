package com.doodlepair.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.doodlepair.app.data.local.UserPreferencesRepository
import com.doodlepair.app.data.model.FadeOption
import com.doodlepair.app.data.model.ShortcutOption
import com.doodlepair.app.data.model.ShortcutSettings
import com.doodlepair.app.data.model.WallpaperBackground
import com.doodlepair.app.data.repository.PairingRepository
import com.doodlepair.app.ui.STATE_STOP_TIMEOUT_MS
import com.doodlepair.app.ui.appContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    /** "" when no name is set. */
    val displayName: String = "",
    val shortcuts: ShortcutSettings = ShortcutSettings(),
    val wallpaperBackground: WallpaperBackground = WallpaperBackground.default,
    val fadeOption: FadeOption = FadeOption.default,
)

class SettingsViewModel(
    private val pairingRepository: PairingRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        pairingRepository.displayName,
        userPreferencesRepository.shortcutSettings,
        userPreferencesRepository.wallpaperBackground,
        userPreferencesRepository.fadeOption,
        ::SettingsUiState,
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STATE_STOP_TIMEOUT_MS),
        initialValue = SettingsUiState(),
    )

    fun onDisplayNameSaved(name: String) {
        viewModelScope.launch { pairingRepository.setDisplayName(name) }
    }

    fun onWallpaperBackgroundChange(background: WallpaperBackground) {
        viewModelScope.launch { userPreferencesRepository.saveWallpaperBackground(background) }
    }

    fun onFadeOptionChange(option: FadeOption) {
        viewModelScope.launch { userPreferencesRepository.saveFadeOption(option) }
    }

    fun onShortcutChange(option: ShortcutOption, enabled: Boolean) {
        viewModelScope.launch { userPreferencesRepository.saveShortcut(option, enabled) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                SettingsViewModel(container.pairingRepository, container.userPreferencesRepository)
            }
        }
    }
}

package nitis.kuvi.agent

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.StateFlow
import nitis.kuvi.agent.data.Accent
import nitis.kuvi.agent.data.AppLanguage
import nitis.kuvi.agent.data.AppSettings
import nitis.kuvi.agent.data.SettingsRepository
import nitis.kuvi.agent.data.SharedPreferencesSettingsRepository
import nitis.kuvi.agent.data.ThemeMode

class KuviViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository: SettingsRepository =
        SharedPreferencesSettingsRepository(application)

    val settings: StateFlow<AppSettings> = settingsRepository.settings

    fun setAccent(accent: Accent) = settingsRepository.update { it.copy(accent = accent) }

    fun setThemeMode(mode: ThemeMode) = settingsRepository.update { it.copy(themeMode = mode) }

    fun setVisualEffects(enabled: Boolean) =
        settingsRepository.update { it.copy(visualEffects = enabled) }

    fun setLanguage(language: AppLanguage) =
        settingsRepository.update { it.copy(language = language) }

    fun setReduceMotion(enabled: Boolean) =
        settingsRepository.update { it.copy(reduceMotion = enabled) }
}

package nitis.kuvi.agent.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface SettingsRepository {
    val settings: StateFlow<AppSettings>

    fun update(transform: (AppSettings) -> AppSettings)
}

class SharedPreferencesSettingsRepository(context: Context) : SettingsRepository {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    override val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    override fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        if (next == _settings.value) return
        _settings.value = next
        write(next)
    }

    private fun read(): AppSettings = AppSettings(
        accent = enumOrDefault(prefs.getString(KEY_ACCENT, null), Accent.Orange),
        themeMode = enumOrDefault(prefs.getString(KEY_MODE, null), ThemeMode.System),
        visualEffects = prefs.getBoolean(KEY_VISUAL_EFFECTS, true),
        language = enumOrDefault(prefs.getString(KEY_LANGUAGE, null), AppLanguage.System),
        reduceMotion = prefs.getBoolean(KEY_REDUCE_MOTION, false),
    )

    private fun write(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_ACCENT, settings.accent.name)
            .putString(KEY_MODE, settings.themeMode.name)
            .putBoolean(KEY_VISUAL_EFFECTS, settings.visualEffects)
            .putString(KEY_LANGUAGE, settings.language.name)
            .putBoolean(KEY_REDUCE_MOTION, settings.reduceMotion)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(value: String?, default: T): T =
        value?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default

    companion object {
        const val PREFS_NAME = "kuvi_settings"

        private const val KEY_ACCENT = "accent"
        private const val KEY_MODE = "theme_mode"
        private const val KEY_VISUAL_EFFECTS = "visual_effects"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_REDUCE_MOTION = "reduce_motion"

        /**
         * Reads the chosen app language without constructing the repository. Used by the
         * activity's attachBaseContext before the ViewModel exists.
         */
        fun readLanguage(context: Context): AppLanguage {
            val raw = context
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LANGUAGE, null)
            return raw?.let { value ->
                runCatching { enumValueOf<AppLanguage>(value) }.getOrNull()
            } ?: AppLanguage.System
        }
    }
}

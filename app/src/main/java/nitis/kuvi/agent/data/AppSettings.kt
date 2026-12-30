package nitis.kuvi.agent.data


data class AppSettings(
    val accent: Accent = Accent.Orange,
    val themeMode: ThemeMode = ThemeMode.System,
    val visualEffects: Boolean = true,
    val language: AppLanguage = AppLanguage.System,
    val reduceMotion: Boolean = false,
)

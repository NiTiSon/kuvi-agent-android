package nitis.kuvi.agent.data

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object AppLocale {
    fun wrap(base: Context): Context {
        val language = SharedPreferencesSettingsRepository.readLanguage(base)
        val systemLocale = base.resources.configuration.locales[0] ?: Locale.getDefault()
        val locale = when (language) {
            AppLanguage.System -> systemLocale
            AppLanguage.English -> Locale.ENGLISH
            AppLanguage.Russian -> Locale.forLanguageTag("ru")
            AppLanguage.Ukrainian -> Locale.forLanguageTag("uk")
        }
        Locale.setDefault(locale)
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(locale)
        return base.createConfigurationContext(configuration)
    }
}

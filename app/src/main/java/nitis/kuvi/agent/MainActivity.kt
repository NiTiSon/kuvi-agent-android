package nitis.kuvi.agent

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import nitis.kuvi.agent.data.AppLanguage
import nitis.kuvi.agent.data.SharedPreferencesSettingsRepository
import nitis.kuvi.agent.ui.KuviApp
import java.util.*

class MainActivity : AppCompatActivity() {
    private val viewModel: KuviViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        val language = SharedPreferencesSettingsRepository.readLanguage(newBase)
        val systemLocale = newBase.resources.configuration.locales[0] ?: Locale.getDefault()
        val locale = when (language) {
            AppLanguage.System -> systemLocale
            AppLanguage.English -> Locale.ENGLISH
            AppLanguage.Russian -> Locale.forLanguageTag("ru")
            AppLanguage.Ukrainian -> Locale.forLanguageTag("uk")
        }
        Locale.setDefault(locale)
        val configuration = Configuration(newBase.resources.configuration)
        configuration.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(configuration))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KuviApp(viewModel = viewModel)
        }
    }
}

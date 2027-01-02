package nitis.kuvi.agent

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import nitis.kuvi.agent.data.AppLocale
import nitis.kuvi.agent.ui.KuviApp

class MainActivity : AppCompatActivity() {
    private val viewModel: KuviViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KuviApp(viewModel = viewModel)
        }
    }
}

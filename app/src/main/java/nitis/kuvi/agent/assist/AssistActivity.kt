package nitis.kuvi.agent.assist

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nitis.kuvi.agent.KuviViewModel
import nitis.kuvi.agent.MainActivity
import nitis.kuvi.agent.data.AppLocale
import nitis.kuvi.agent.ui.assistant.AssistantOverlay

class AssistActivity : AppCompatActivity() {
    private val viewModel: KuviViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            AssistantOverlay(
                settings = settings,
                onDismiss = { finish() },
                onExpand = {
                    startActivity(
                        Intent(this, MainActivity::class.java)
                            .addFlags(
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
                            ),
                    )
                    finish()
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        AssistantSessionTracker.setActivityVisible(true)
    }

    override fun onPause() {
        AssistantSessionTracker.setActivityVisible(false)
        super.onPause()
    }
}

package nitis.kuvi.agent.assist

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.service.voice.VoiceInteractionSession
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import nitis.kuvi.agent.MainActivity
import nitis.kuvi.agent.data.SharedPreferencesSettingsRepository
import nitis.kuvi.agent.ui.assistant.AssistantOverlay
import androidx.core.graphics.drawable.toDrawable

class KuviVoiceInteractionSession(private val sessionContext: Context) : VoiceInteractionSession(sessionContext) {
    private var composeOwner: SessionComposeOwner? = null
    private var composeView: ComposeView? = null

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        window?.window?.apply {
            setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0f)
            setWindowAnimations(0)
            setLayout(MATCH_PARENT, MATCH_PARENT)
        }
        if (composeView == null) {
            val owner = SessionComposeOwner().also { it.create() }
            val view = ComposeView(sessionContext)
            owner.attachTo(view)
            composeOwner = owner
            composeView = view
            val repository = SharedPreferencesSettingsRepository(sessionContext.applicationContext)
            view.setContent {
                val settings by repository.settings.collectAsState()
                AssistantOverlay(
                    settings = settings,
                    onDismiss = { hide() },
                    onExpand = {
                        runCatching {
                            startVoiceActivity(
                                Intent(sessionContext.applicationContext, MainActivity::class.java)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                            )
                        }
                        hide()
                    },
                )
            }
            setContentView(view)
        }
        AssistantSessionTracker.setSessionVisible(true)
        composeOwner?.resume()
    }

    override fun onHide() {
        AssistantSessionTracker.setSessionVisible(false)
        composeOwner?.stop()
        super.onHide()
    }

    override fun onBackPressed() {
        hide()
    }

    override fun onDestroy() {
        AssistantSessionTracker.setSessionVisible(false)
        composeOwner?.destroy()
        composeOwner = null
        composeView = null
        super.onDestroy()
    }
}

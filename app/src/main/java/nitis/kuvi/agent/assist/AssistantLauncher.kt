package nitis.kuvi.agent.assist

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper

object AssistantLauncher {
    private val mainHandler = Handler(Looper.getMainLooper())

    fun trigger(context: Context) {
        val appContext = context.applicationContext
        if (Looper.myLooper() == Looper.getMainLooper()) {
            triggerOnMain(appContext)
        } else {
            mainHandler.post { triggerOnMain(appContext) }
        }
    }

    private fun triggerOnMain(context: Context) {
        if (AssistantSessionTracker.isVisible) return

        if (VoiceInteractionCoordinator.showSession()) {
            return
        }

        val canStartOverlay = AssistantAccess.canDrawOverlays(context) ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
        if (canStartOverlay) {
            try {
                context.startActivity(
                    Intent(context, AssistActivity::class.java)
                        .setAction(Intent.ACTION_ASSIST)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                )
            } catch (_: Exception) {
                // Background activity launches can still be blocked by the system.
            }
        }
    }
}

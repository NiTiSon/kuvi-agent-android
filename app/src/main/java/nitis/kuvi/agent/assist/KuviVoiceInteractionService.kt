package nitis.kuvi.agent.assist

import android.service.voice.VoiceInteractionService

class KuviVoiceInteractionService : VoiceInteractionService() {
    override fun onCreate() {
        super.onCreate()
        VoiceInteractionCoordinator.attach(this)
    }

    override fun onDestroy() {
        VoiceInteractionCoordinator.detach(this)
        super.onDestroy()
    }
}

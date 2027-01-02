package nitis.kuvi.agent.assist

import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import android.service.voice.VoiceInteractionService
import java.lang.ref.WeakReference

internal object VoiceInteractionCoordinator {
    private var serviceRef: WeakReference<KuviVoiceInteractionService>? = null

    fun attach(service: KuviVoiceInteractionService) {
        serviceRef = WeakReference(service)
    }

    fun detach(service: KuviVoiceInteractionService) {
        if (serviceRef?.get() === service) {
            serviceRef = null
        }
    }

    fun showSession(): Boolean {
        val service = serviceRef?.get() ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val component = ComponentName(service, KuviVoiceInteractionService::class.java)
            if (!VoiceInteractionService.isActiveService(service, component)) {
                return false
            }
        }
        return try {
            service.showSession(Bundle(), 0)
            true
        } catch (_: Exception) {
            false
        }
    }
}

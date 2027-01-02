package nitis.kuvi.agent.assist

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.voice.VoiceInteractionService

object AssistantAccess {
    fun isDefaultAssistant(context: Context): Boolean {
        val component = ComponentName(context, KuviVoiceInteractionService::class.java)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VoiceInteractionService.isActiveService(context, component)
        } else {
            val active = Settings.Secure.getString(
                context.contentResolver,
                "voice_interaction_service",
            )
            ComponentName.unflattenFromString(active.orEmpty()) == component
        }
    }

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun overlayPermissionIntent(context: Context): Intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
    )
}

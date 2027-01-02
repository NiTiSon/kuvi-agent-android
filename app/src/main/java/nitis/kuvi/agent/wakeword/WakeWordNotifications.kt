package nitis.kuvi.agent.wakeword

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import nitis.kuvi.agent.R

/**
 * Android requires a foreground-service notification while the microphone is used in the
 * background. It lives on a NONE-importance channel, so nothing is ever shown to the user.
 */
object WakeWordNotifications {
    const val ONGOING_NOTIFICATION_ID = 4101

    private const val ONGOING_CHANNEL_ID = "kuvi_wake_word_service_silent"

    fun buildOngoing(context: Context): Notification =
        NotificationCompat.Builder(context, ONGOING_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_wake_word)
            .setContentTitle(context.getString(R.string.wake_word_notification_title))
            .setContentText(context.getString(R.string.wake_word_notification_listening))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
}

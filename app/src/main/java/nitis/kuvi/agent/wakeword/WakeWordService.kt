package nitis.kuvi.agent.wakeword

import android.Manifest
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import nitis.kuvi.agent.assist.AssistantLauncher
import nitis.kuvi.agent.assist.AssistantSessionTracker

class WakeWordService : Service() {
    @Volatile
    private var running = false
    @Volatile
    private var worker: Thread? = null

    @Volatile
    private var audioRecord: AudioRecord? = null

    override fun onCreate() {
        super.onCreate()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (running) {
            return START_STICKY
        }

        WakeWordRuntime.setStatus(WakeWordStatus.Starting)
        val notification = WakeWordNotifications.buildOngoing(this)
        try {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                0
            }
            ServiceCompat.startForeground(this, WakeWordNotifications.ONGOING_NOTIFICATION_ID, notification, type)
        } catch (error: Exception) {
            Log.e(TAG, "Unable to enter the foreground", error)
            WakeWordRuntime.setStatus(WakeWordStatus.Error)
            stopSelf()
            return START_NOT_STICKY
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            fail()
            return START_NOT_STICKY
        }

        running = true
        worker = Thread({ detectionLoop() }, "kuvi-wake-word").apply {
            start()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        worker?.interrupt()
        runCatching { audioRecord?.stop() }
        if (WakeWordRuntime.status.value != WakeWordStatus.Error) {
            WakeWordRuntime.setStatus(WakeWordStatus.Stopped)
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun detectionLoop() {
        var record: AudioRecord? = null
        var model: WakeWordModel? = null
        var wakeLock: PowerManager.WakeLock? = null

        try {
            model = WakeWordModel(applicationContext)
            if (!running) return

            val powerManager = getSystemService(PowerManager::class.java)
            wakeLock = powerManager
                ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Kuvi:WakeWord")
                ?.apply {
                    setReferenceCounted(false)
                    acquire()
                }

            record = openAudioRecord()
            audioRecord = record
            record.startRecording()
            check(record.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                "AudioRecord did not start"
            }

            if (!running) return

            WakeWordRuntime.setStatus(WakeWordStatus.Listening)

            val shorts = ShortArray(WakeWordModel.CHUNK_SIZE)
            val floats = FloatArray(WakeWordModel.CHUNK_SIZE)
            var pausedForAssistant = false
            var cooldownUntil = 0L

            while (running) {
                if (AssistantSessionTracker.isVisible) {
                    if (!pausedForAssistant) {
                        runCatching { record.stop() }
                        pausedForAssistant = true
                    }
                    Thread.sleep(PAUSE_POLL_MS)
                    continue
                }

                if (pausedForAssistant) {
                    record.startRecording()
                    check(record.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        "AudioRecord did not resume"
                    }
                    model.reset()
                    pausedForAssistant = false
                    cooldownUntil = SystemClock.elapsedRealtime() + DEBOUNCE_MS
                }

                var offset = 0
                while (running && offset < WakeWordModel.CHUNK_SIZE) {
                    val read = record.read(shorts, offset, WakeWordModel.CHUNK_SIZE - offset)
                    if (read < 0) {
                        error("AudioRecord read failed with code $read")
                    }
                    if (read == 0) {
                        Thread.sleep(READ_RETRY_MS)
                        continue
                    }
                    offset += read
                }
                if (!running) break
                if (AssistantSessionTracker.isVisible) continue

                for (index in shorts.indices) {
                    floats[index] = shorts[index] / 32768f
                }

                val score = model.feed(floats)
                val now = SystemClock.elapsedRealtime()
                if (score >= THRESHOLD && now >= cooldownUntil) {
                    cooldownUntil = now + DEBOUNCE_MS
                    Log.i(TAG, "Wake word detected (score=$score)")
                    AssistantLauncher.trigger(applicationContext)
                }
            }
        } catch (error: Throwable) {
            if (running) {
                Log.e(TAG, "Wake-word detection stopped unexpectedly", error)
                WakeWordRuntime.setStatus(WakeWordStatus.Error)
                stopSelf()
            }
        } finally {
            running = false
            runCatching { record?.stop() }
            runCatching { record?.release() }
            audioRecord = null
            runCatching { model?.close() }
            if (wakeLock?.isHeld == true) {
                runCatching { wakeLock.release() }
            }
            if (WakeWordRuntime.status.value != WakeWordStatus.Error) {
                WakeWordRuntime.setStatus(WakeWordStatus.Stopped)
            }
            worker = null
        }
    }

    private fun openAudioRecord(): AudioRecord {
        val minBufferSize = AudioRecord.getMinBufferSize(
            WakeWordModel.SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        check(minBufferSize > 0) { "AudioRecord buffer size is unavailable: $minBufferSize" }

        val audioFormat = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(WakeWordModel.SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
            .build()
        val bufferSize = maxOf(minBufferSize, WakeWordModel.CHUNK_SIZE * 2 * 4)
        val record = AudioRecord.Builder()
            .setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
            .setAudioFormat(audioFormat)
            .setBufferSizeInBytes(bufferSize)
            .build()
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            error("AudioRecord could not be initialized")
        }
        return record
    }

    private fun fail() {
        WakeWordRuntime.setStatus(WakeWordStatus.Error)
        stopSelf()
    }

    companion object {
        const val ACTION_STOP = "nitis.kuvi.agent.action.STOP_WAKE_WORD"

        private const val TAG = "KuviWakeWord"
        private const val THRESHOLD = 0.5f
        private const val DEBOUNCE_MS = 2_000L
        private const val PAUSE_POLL_MS = 100L
        private const val READ_RETRY_MS = 5L

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, WakeWordService::class.java),
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, WakeWordService::class.java))
        }
    }
}

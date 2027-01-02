package nitis.kuvi.agent.assist

import java.util.concurrent.atomic.AtomicBoolean

internal object AssistantSessionTracker {
    private val sessionVisible = AtomicBoolean(false)
    private val activityVisible = AtomicBoolean(false)

    val isVisible: Boolean
        get() = sessionVisible.get() || activityVisible.get()

    fun setSessionVisible(visible: Boolean) {
        sessionVisible.set(visible)
    }

    fun setActivityVisible(visible: Boolean) {
        activityVisible.set(visible)
    }
}

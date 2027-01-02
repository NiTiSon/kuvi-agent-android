package nitis.kuvi.agent.wakeword

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class WakeWordStatus {
    Stopped,
    Starting,
    Listening,
    Error,
}

object WakeWordRuntime {
    private val _status = MutableStateFlow(WakeWordStatus.Stopped)
    val status: StateFlow<WakeWordStatus> = _status.asStateFlow()

    fun setStatus(status: WakeWordStatus) {
        _status.value = status
    }
}

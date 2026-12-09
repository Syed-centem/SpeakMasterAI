package com.speakmaster.ai.data.scheduler

import com.speakmaster.ai.data.audio.AudioEngine
import com.speakmaster.ai.domain.model.CallSchedule
import com.speakmaster.ai.domain.model.IncomingCallPayload
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.Clock

actual class CallScheduler(
    private val audioEngine: AudioEngine
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _activeIncomingCall = MutableStateFlow<IncomingCallPayload?>(null)
    actual val activeIncomingCall: StateFlow<IncomingCallPayload?> = _activeIncomingCall.asStateFlow()

    private val _pendingPopup = MutableStateFlow<IncomingCallPayload?>(null)
    val pendingPopup: StateFlow<IncomingCallPayload?> = _pendingPopup.asStateFlow()

    private var currentSchedules: List<CallSchedule> = emptyList()
    private val lastFiredMinuteBySchedule = mutableMapOf<Long, Long>()

    init {
        startExactDaemonLoop()
    }

    private fun startExactDaemonLoop() {
        scope.launch {
            while (isActive) {
                val nowMs = Clock.System.now().toEpochMilliseconds()
                val currentMinuteEpoch = nowMs / 60_000L

                currentSchedules.filter { it.enabled }.forEach { schedule ->
                    val nextTrigger = NextCallCalculator.nextTriggerEpochMillis(
                        schedule = schedule,
                        now = kotlinx.datetime.Instant.fromEpochMilliseconds(nowMs - 5_000L)
                    )
                    if (nextTrigger != null && kotlin.math.abs(nextTrigger - nowMs) <= 1_500L) {
                        val lastMin = lastFiredMinuteBySchedule[schedule.id]
                        if (lastMin != currentMinuteEpoch) {
                            lastFiredMinuteBySchedule[schedule.id] = currentMinuteEpoch
                            fireIncomingPopup(schedule)
                        }
                    }
                }
                delay(1_000L)
            }
        }
    }

    actual fun scheduleAll(schedules: List<CallSchedule>) {
        currentSchedules = schedules
    }

    actual fun cancelSchedule(scheduleId: Long) {
        currentSchedules = currentSchedules.filterNot { it.id == scheduleId }
    }

    actual fun triggerTestCall(schedule: CallSchedule) {
        fireIncomingPopup(schedule)
    }

    private fun fireIncomingPopup(schedule: CallSchedule) {
        val payload = IncomingCallPayload(
            scheduleId = schedule.id,
            title = schedule.title,
            personaMode = schedule.personaMode,
            durationMinutes = schedule.durationMinutes,
            autoAnswer = schedule.autoAnswer,
            triggeredAtMs = Clock.System.now().toEpochMilliseconds()
        )
        _pendingPopup.value = payload
        audioEngine.startRingtone()
    }

    fun acceptPopup(payload: IncomingCallPayload) {
        audioEngine.stopRingtone()
        _pendingPopup.value = null
        _activeIncomingCall.value = payload
    }

    fun declinePopup() {
        audioEngine.stopRingtone()
        _pendingPopup.value = null
        _activeIncomingCall.value = null
    }

    actual fun dismissIncomingCall() {
        audioEngine.stopRingtone()
        _pendingPopup.value = null
        _activeIncomingCall.value = null
    }

    actual fun consumeIncomingCall(): IncomingCallPayload? {
        val current = _activeIncomingCall.value
        _activeIncomingCall.value = null
        return current
    }

    actual fun canScheduleExactAlarms(): Boolean = true

    actual fun openExactAlarmSettingsIfNeeded() {
        registerStartupTaskIfWindows()
    }

    private fun registerStartupTaskIfWindows() {
        val os = System.getProperty("os.name").orEmpty()
        if (!os.contains("Windows", ignoreCase = true)) return
        val exePath = ProcessHandle.current().info().command().orElse(null) ?: return
        if (!exePath.endsWith(".exe", ignoreCase = true)) return
        runCatching {
            ProcessBuilder(
                "schtasks.exe",
                "/Create",
                "/TN",
                "SpeakMasterAI_BackgroundTray",
                "/TR",
                "\"$exePath\" --minimized",
                "/SC",
                "ONLOGON",
                "/F"
            ).start()
        }
    }
}

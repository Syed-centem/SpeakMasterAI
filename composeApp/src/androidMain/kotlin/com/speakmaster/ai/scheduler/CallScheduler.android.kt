package com.speakmaster.ai.data.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.speakmaster.ai.MainActivity
import com.speakmaster.ai.domain.model.CallSchedule
import com.speakmaster.ai.domain.model.IncomingCallPayload
import com.speakmaster.ai.scheduler.CallAlarmReceiver
import com.speakmaster.ai.scheduler.ScheduledCallForegroundService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.Clock

actual class CallScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private val _activeIncomingCall = MutableStateFlow<IncomingCallPayload?>(null)
    actual val activeIncomingCall: StateFlow<IncomingCallPayload?> = _activeIncomingCall.asStateFlow()

    actual fun scheduleAll(schedules: List<CallSchedule>) {
        schedules.forEach { schedule ->
            if (schedule.enabled) {
                scheduleSingle(schedule)
            } else {
                cancelSchedule(schedule.id)
            }
        }
    }

    private fun scheduleSingle(schedule: CallSchedule) {
        val triggerAtMs = NextCallCalculator.nextTriggerEpochMillis(schedule) ?: return
        val intent = Intent(context, CallAlarmReceiver::class.java).apply {
            putExtra(EXTRA_SCHEDULE_ID, schedule.id)
            putExtra(EXTRA_TITLE, schedule.title)
            putExtra(EXTRA_PERSONA, schedule.personaMode.name)
            putExtra(EXTRA_DURATION_MIN, schedule.durationMinutes)
            putExtra(EXTRA_AUTO_ANSWER, schedule.autoAnswer)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            schedule.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            schedule.id.toInt() + 10_000,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        runCatching {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAtMs, showIntent),
                pi
            )
        }
    }

    actual fun cancelSchedule(scheduleId: Long) {
        val intent = Intent(context, CallAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            scheduleId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    actual fun triggerTestCall(schedule: CallSchedule) {
        val serviceIntent = Intent(context, ScheduledCallForegroundService::class.java).apply {
            action = ScheduledCallForegroundService.ACTION_START_CALL
            putExtra(EXTRA_SCHEDULE_ID, schedule.id)
            putExtra(EXTRA_TITLE, schedule.title)
            putExtra(EXTRA_PERSONA, schedule.personaMode.name)
            putExtra(EXTRA_DURATION_MIN, schedule.durationMinutes)
            putExtra(EXTRA_AUTO_ANSWER, schedule.autoAnswer)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    fun dispatchAcceptedIncomingCall(payload: IncomingCallPayload) {
        _activeIncomingCall.value = payload
    }

    actual fun dismissIncomingCall() {
        _activeIncomingCall.value = null
    }

    actual fun consumeIncomingCall(): IncomingCallPayload? {
        val current = _activeIncomingCall.value
        _activeIncomingCall.value = null
        return current
    }

    actual fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    actual fun openExactAlarmSettingsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    companion object {
        const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_PERSONA = "extra_persona"
        const val EXTRA_DURATION_MIN = "extra_duration_min"
        const val EXTRA_AUTO_ANSWER = "extra_auto_answer"
    }
}

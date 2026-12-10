package com.speakmaster.ai.data.scheduler

import com.speakmaster.ai.domain.model.CallSchedule
import com.speakmaster.ai.domain.model.IncomingCallPayload
import kotlinx.coroutines.flow.StateFlow
import kotlinx.datetime.*

expect class CallScheduler {
    val activeIncomingCall: StateFlow<IncomingCallPayload?>

    fun scheduleAll(schedules: List<CallSchedule>)
    fun cancelSchedule(scheduleId: Long)
    fun triggerTestCall(schedule: CallSchedule)
    fun dismissIncomingCall()
    fun consumeIncomingCall(): IncomingCallPayload?
    fun canScheduleExactAlarms(): Boolean
    fun openExactAlarmSettingsIfNeeded()
}

object NextCallCalculator {
    /**
     * Bit 0 = Monday, ..., Bit 6 = Sunday.
     */
    fun isDayEnabled(daysMask: Int, dayOfWeek: DayOfWeek): Boolean {
        val bit = dayOfWeek.isoDayNumber - 1
        return (daysMask and (1 shl bit)) != 0
    }

    fun nextTriggerEpochMillis(
        schedule: CallSchedule,
        nowMs: Long = Clock.System.now().toEpochMilliseconds(),
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): Long? {
        if (!schedule.enabled || schedule.daysMask == 0) return null
        val localNow = Instant.fromEpochMilliseconds(nowMs).toLocalDateTime(timeZone)
        val today = localNow.date

        for (dayOffset in 0..7) {
            val candidateDate = today.plus(dayOffset, DateTimeUnit.DAY)
            if (!isDayEnabled(schedule.daysMask, candidateDate.dayOfWeek)) continue
            val candidateLocal = LocalDateTime(
                year = candidateDate.year,
                monthNumber = candidateDate.monthNumber,
                dayOfMonth = candidateDate.dayOfMonth,
                hour = schedule.hour.coerceIn(0, 23),
                minute = schedule.minute.coerceIn(0, 59),
                second = 0,
                nanosecond = 0
            )
            val candidateMs = candidateLocal.toInstant(timeZone).toEpochMilliseconds()
            if (candidateMs > nowMs) {
                return candidateMs
            }
        }
        return null
    }

    fun formatTime12h(hour: Int, minute: Int): String {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val amPm = if (h < 12) "AM" else "PM"
        val displayHour = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        val minStr = m.toString().padStart(2, '0')
        return "$displayHour:$minStr $amPm"
    }

    fun formatCountdown(targetEpochMs: Long, nowMs: Long = Clock.System.now().toEpochMilliseconds()): String {
        val diffSec = ((targetEpochMs - nowMs) / 1000L).coerceAtLeast(0L)
        val hours = diffSec / 3600L
        val mins = (diffSec % 3600L) / 60L
        val secs = diffSec % 60L
        return when {
            hours >= 24L -> "${hours / 24}d ${hours % 24}h"
            hours > 0L -> "${hours}h ${mins}m"
            mins > 0L -> "${mins}m ${secs}s"
            else -> "${secs}s"
        }
    }

    fun findNextUpcoming(
        schedules: List<CallSchedule>,
        nowMs: Long = Clock.System.now().toEpochMilliseconds()
    ): Pair<CallSchedule, Long>? {
        return schedules
            .asSequence()
            .filter { it.enabled }
            .mapNotNull { s -> nextTriggerEpochMillis(s, nowMs)?.let { s to it } }
            .minByOrNull { it.second }
    }
}

package com.speakmaster.ai.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.speakmaster.ai.data.scheduler.CallScheduler
import com.speakmaster.ai.domain.repository.SpeakMasterRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class CallAlarmReceiver : BroadcastReceiver(), KoinComponent {

    private val repository: SpeakMasterRepository by inject()
    private val callScheduler: CallScheduler by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "SpeakMasterAI::ScheduledCallWakeLock"
        )
        wakeLock.acquire(15_000L)

        val scheduleId = intent.getLongExtra(CallScheduler.EXTRA_SCHEDULE_ID, -1L)
        val title = intent.getStringExtra(CallScheduler.EXTRA_TITLE) ?: "Scheduled AI Coaching"
        val persona = intent.getStringExtra(CallScheduler.EXTRA_PERSONA) ?: "ENGLISH_PROFESSOR"
        val duration = intent.getIntExtra(CallScheduler.EXTRA_DURATION_MIN, 15)
        val autoAnswer = intent.getBooleanExtra(CallScheduler.EXTRA_AUTO_ANSWER, true)

        val serviceIntent = Intent(context, ScheduledCallForegroundService::class.java).apply {
            action = ScheduledCallForegroundService.ACTION_START_CALL
            putExtra(CallScheduler.EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(CallScheduler.EXTRA_TITLE, title)
            putExtra(CallScheduler.EXTRA_PERSONA, persona)
            putExtra(CallScheduler.EXTRA_DURATION_MIN, duration)
            putExtra(CallScheduler.EXTRA_AUTO_ANSWER, autoAnswer)
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        // Reschedule future occurrences asynchronously
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (scheduleId > 0L) {
                    repository.markScheduleTriggered(scheduleId, Clock.System.now().toEpochMilliseconds())
                }
                val enabled = repository.getEnabledSchedules()
                callScheduler.scheduleAll(enabled)
            } finally {
                if (wakeLock.isHeld) wakeLock.release()
                pendingResult.finish()
            }
        }
    }
}

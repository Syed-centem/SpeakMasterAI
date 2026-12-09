package com.speakmaster.ai.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.speakmaster.ai.data.scheduler.CallScheduler
import com.speakmaster.ai.domain.repository.SpeakMasterRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class BootCompletedReceiver : BroadcastReceiver(), KoinComponent {

    private val repository: SpeakMasterRepository by inject()
    private val callScheduler: CallScheduler by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                repository.ensureSeeded()
                val enabled = repository.getEnabledSchedules()
                callScheduler.scheduleAll(enabled)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

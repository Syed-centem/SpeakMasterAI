package com.speakmaster.ai.scheduler

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.speakmaster.ai.IncomingCallActivity
import com.speakmaster.ai.data.audio.AudioEngine
import com.speakmaster.ai.data.scheduler.CallScheduler
import com.speakmaster.ai.domain.model.PersonaMode
import org.koin.android.ext.android.inject

class ScheduledCallForegroundService : Service() {

    private val audioEngine: AudioEngine by inject()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_CALL) {
            audioEngine.stopRingtone()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val scheduleId = intent?.getLongExtra(CallScheduler.EXTRA_SCHEDULE_ID, -1L) ?: -1L
        val title = intent?.getStringExtra(CallScheduler.EXTRA_TITLE) ?: "Scheduled AI Coaching"
        val personaName = intent?.getStringExtra(CallScheduler.EXTRA_PERSONA) ?: PersonaMode.ENGLISH_PROFESSOR.name
        val persona = runCatching { PersonaMode.valueOf(personaName) }.getOrDefault(PersonaMode.ENGLISH_PROFESSOR)
        val duration = intent?.getIntExtra(CallScheduler.EXTRA_DURATION_MIN, 15) ?: 15
        val autoAnswer = intent?.getBooleanExtra(CallScheduler.EXTRA_AUTO_ANSWER, true) ?: true

        ensureChannel()

        val fullScreenIntent = Intent(this, IncomingCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(CallScheduler.EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(CallScheduler.EXTRA_TITLE, title)
            putExtra(CallScheduler.EXTRA_PERSONA, persona.name)
            putExtra(CallScheduler.EXTRA_DURATION_MIN, duration)
            putExtra(CallScheduler.EXTRA_AUTO_ANSWER, autoAnswer)
        }
        val fullScreenPi = PendingIntent.getActivity(
            this,
            9901,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val declineIntent = Intent(this, ScheduledCallForegroundService::class.java).apply {
            action = ACTION_STOP_CALL
        }
        val declinePi = PendingIntent.getService(
            this,
            9902,
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle("${persona.coachName} is calling...")
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPi, true)
            .addAction(android.R.drawable.ic_menu_call, "Answer", fullScreenPi)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Decline", declinePi)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasMic) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            }
            startForeground(NOTIFICATION_ID, notification, fgType)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        audioEngine.startRingtone()
        runCatching { startActivity(fullScreenIntent) }

        return START_NOT_STICKY
    }

    private fun ensureChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Scheduled AI Calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Full-screen incoming calls for scheduled English & Mock Interview routines"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        audioEngine.stopRingtone()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "speakmaster_scheduled_calls"
        const val NOTIFICATION_ID = 4401
        const val ACTION_START_CALL = "com.speakmaster.ai.START_SCHEDULED_CALL"
        const val ACTION_STOP_CALL = "com.speakmaster.ai.STOP_SCHEDULED_CALL"
    }
}

package com.speakmaster.ai

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speakmaster.ai.data.scheduler.CallScheduler
import com.speakmaster.ai.domain.model.IncomingCallPayload
import com.speakmaster.ai.domain.model.PersonaMode
import com.speakmaster.ai.presentation.theme.MidnightAuroraTheme
import com.speakmaster.ai.scheduler.ScheduledCallForegroundService
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock
import org.koin.android.ext.android.inject

class IncomingCallActivity : ComponentActivity() {

    private val callScheduler: CallScheduler by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            km.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }

        val scheduleId = intent.getLongExtra(CallScheduler.EXTRA_SCHEDULE_ID, -1L)
        val title = intent.getStringExtra(CallScheduler.EXTRA_TITLE) ?: "Daily Coaching Session"
        val personaName = intent.getStringExtra(CallScheduler.EXTRA_PERSONA) ?: PersonaMode.ENGLISH_PROFESSOR.name
        val persona = runCatching { PersonaMode.valueOf(personaName) }.getOrDefault(PersonaMode.ENGLISH_PROFESSOR)
        val duration = intent.getIntExtra(CallScheduler.EXTRA_DURATION_MIN, 15)
        val autoAnswer = intent.getBooleanExtra(CallScheduler.EXTRA_AUTO_ANSWER, true)

        val payload = IncomingCallPayload(
            scheduleId = scheduleId,
            title = title,
            personaMode = persona,
            durationMinutes = duration,
            autoAnswer = autoAnswer,
            triggeredAtMs = Clock.System.now().toEpochMilliseconds()
        )

        setContent {
            MidnightAuroraTheme {
                IncomingCallLockScreen(
                    payload = payload,
                    onAnswer = { answerCall(payload) },
                    onDecline = { declineCall() }
                )
            }
        }
    }

    private fun answerCall(payload: IncomingCallPayload) {
        stopService(Intent(this, ScheduledCallForegroundService::class.java))
        callScheduler.dispatchAcceptedIncomingCall(payload)
        val mainIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(EXTRA_OPEN_ACTIVE_CALL, true)
        }
        startActivity(mainIntent)
        finish()
    }

    private fun declineCall() {
        stopService(Intent(this, ScheduledCallForegroundService::class.java))
        callScheduler.dismissIncomingCall()
        finish()
    }

    companion object {
        const val EXTRA_OPEN_ACTIVE_CALL = "extra_open_active_call"
    }
}

@Composable
private fun IncomingCallLockScreen(
    payload: IncomingCallPayload,
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    var secondsLeft by remember { mutableStateOf(if (payload.autoAnswer) 3 else -1) }

    LaunchedEffect(payload.autoAnswer) {
        if (payload.autoAnswer) {
            while (secondsLeft > 0) {
                delay(1_000L)
                secondsLeft--
            }
            onAnswer()
        }
    }

    val pulseTransition = rememberInfiniteTransition()
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF080B12), Color(0xFF0F172A), Color(0xFF140F28))
                )
            )
            .padding(28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(36.dp))
                Surface(
                    color = Color(0xFF111726),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.dp, Color(0xFF00F0FF).copy(alpha = 0.4f), RoundedCornerShape(50))
                ) {
                    Text(
                        text = "INCOMING SCHEDULED SESSION • ${payload.durationMinutes} MIN",
                        color = Color(0xFF00F0FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = payload.personaMode.coachName,
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = payload.personaMode.coachTitle,
                    color = Color(0xFF94A3B8),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = payload.title,
                    color = Color(0xFF8B5CF6),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }

            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .scale(pulse)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFF00F0FF).copy(alpha = 0.35f), Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF00F0FF), Color(0xFF8B5CF6)))
                        )
                        .border(2.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (payload.personaMode == PersonaMode.ENGLISH_PROFESSOR) "EV" else "AM",
                        color = Color(0xFF080B12),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (secondsLeft >= 0) {
                    Text(
                        text = "Auto-Answering Hands-Free in ${secondsLeft}s...",
                        color = Color(0xFF10B981),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(18.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FilledIconButton(
                            onClick = onDecline,
                            modifier = Modifier.size(68.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFFF43F5E))
                        ) {
                            Icon(Icons.Rounded.CallEnd, contentDescription = "Decline", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Decline", color = Color(0xFF94A3B8), fontSize = 13.sp)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FilledIconButton(
                            onClick = onAnswer,
                            modifier = Modifier.size(68.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFF10B981))
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = "Answer", tint = Color(0xFF080B12), modifier = Modifier.size(30.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Answer Now", color = Color(0xFF10B981), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

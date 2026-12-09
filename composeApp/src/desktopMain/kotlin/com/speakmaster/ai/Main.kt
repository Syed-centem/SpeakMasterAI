package com.speakmaster.ai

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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.*
import com.speakmaster.ai.data.scheduler.CallScheduler
import com.speakmaster.ai.di.commonModule
import com.speakmaster.ai.di.platformModule
import com.speakmaster.ai.domain.model.IncomingCallPayload
import com.speakmaster.ai.domain.model.PersonaMode
import com.speakmaster.ai.presentation.SpeakMasterApp
import com.speakmaster.ai.presentation.state.CallViewModel
import com.speakmaster.ai.presentation.state.ProgressScheduleViewModel
import com.speakmaster.ai.presentation.theme.MidnightAuroraTheme
import kotlinx.coroutines.delay
import org.koin.core.context.startKoin
import org.koin.java.KoinJavaComponent.getKoin

private object AuroraTrayPainter : Painter() {
    override val intrinsicSize: Size = Size(64f, 64f)
    override fun DrawScope.onDraw() {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF00F0FF), Color(0xFF8B5CF6), Color(0xFF080B12))
            )
        )
    }
}

fun main(args: Array<String>) {
    startKoin {
        modules(commonModule(), platformModule())
    }

    val startMinimized = args.any { it.equals("--minimized", ignoreCase = true) }

    application {
        val koin = getKoin()
        val callScheduler = remember { koin.get<CallScheduler>() }
        val callViewModel = remember { koin.get<CallViewModel>() }
        // Ensure ProgressScheduleViewModel initializes scheduler loop immediately on boot
        val _scheduleVm = remember { koin.get<ProgressScheduleViewModel>() }

        var isMainWindowVisible by remember { mutableStateOf(!startMinimized) }
        val pendingPopup by callScheduler.pendingPopup.collectAsState()

        val trayState = rememberTrayState()
        Tray(
            state = trayState,
            icon = AuroraTrayPainter,
            tooltip = "SpeakMaster AI — Scheduled Call Daemon Active",
            onAction = { isMainWindowVisible = true },
            menu = {
                Item("Open SpeakMaster Studio", onClick = { isMainWindowVisible = true })
                Item("Talk to English Professor", onClick = {
                    isMainWindowVisible = true
                    callViewModel.startCoachCall(PersonaMode.ENGLISH_PROFESSOR)
                })
                Item("Start Java / SDE Mock Interview", onClick = {
                    isMainWindowVisible = true
                    callViewModel.startCoachCall(PersonaMode.TECH_INTERVIEWER)
                })
                Separator()
                Item("Exit SpeakMaster AI", onClick = { exitApplication() })
            }
        )

        if (isMainWindowVisible) {
            Window(
                onCloseRequest = { isMainWindowVisible = false },
                title = "SpeakMaster AI — Midnight Aurora Studio",
                icon = AuroraTrayPainter,
                state = rememberWindowState(width = 1280.dp, height = 840.dp)
            ) {
                SpeakMasterApp(isDesktop = true)
            }
        }

        pendingPopup?.let { payload ->
            Window(
                onCloseRequest = { callScheduler.declinePopup() },
                title = "Incoming Scheduled AI Call",
                icon = AuroraTrayPainter,
                alwaysOnTop = true,
                undecorated = true,
                resizable = false,
                state = rememberWindowState(
                    position = WindowPosition(Alignment.BottomEnd),
                    size = DpSize(400.dp, 320.dp)
                )
            ) {
                MidnightAuroraTheme {
                    DesktopIncomingCallPopup(
                        payload = payload,
                        onAnswer = {
                            isMainWindowVisible = true
                            callScheduler.acceptPopup(payload)
                        },
                        onDecline = {
                            callScheduler.declinePopup()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DesktopIncomingCallPopup(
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

    val pulse by rememberInfiniteTransition().animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse)
    )

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .border(1.5.dp, Color(0xFF00F0FF).copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0B101D)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF0E1526), Color(0xFF141029)))
                )
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SCHEDULED AI CALL • ${payload.durationMinutes}M",
                    color = Color(0xFF00F0FF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                if (secondsLeft >= 0) {
                    Text(
                        text = "Auto-connect ${secondsLeft}s",
                        color = Color(0xFF10B981),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .scale(pulse)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFF00F0FF), Color(0xFF8B5CF6)))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (payload.personaMode == PersonaMode.ENGLISH_PROFESSOR) "EV" else "AM",
                        color = Color(0xFF080B12),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(payload.personaMode.coachName, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(payload.title, color = Color(0xFF94A3B8), fontSize = 13.sp)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onDecline,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF43F5E))
                ) {
                    Icon(Icons.Rounded.CallEnd, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Decline")
                }
                Button(
                    onClick = onAnswer,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color(0xFF080B12))
                ) {
                    Icon(Icons.Rounded.Call, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Answer", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

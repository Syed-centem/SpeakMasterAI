package com.speakmaster.ai.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speakmaster.ai.domain.model.PersonaMode
import com.speakmaster.ai.domain.model.SessionSubMode
import com.speakmaster.ai.domain.model.Speaker
import com.speakmaster.ai.presentation.components.*
import com.speakmaster.ai.presentation.state.ApiSetupViewModel
import com.speakmaster.ai.presentation.state.AppNavigationState
import com.speakmaster.ai.presentation.state.CallViewModel
import com.speakmaster.ai.presentation.theme.AuroraColors

@Composable
fun CallScreen(
    callVm: CallViewModel,
    apiVm: ApiSetupViewModel,
    nav: AppNavigationState,
    isWide: Boolean
) {
    val st by callVm.state.collectAsState()
    val apiState by apiVm.uiState.collectAsState()
    var typedInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(st.messages.size) {
        if (st.messages.isNotEmpty()) {
            listState.animateScrollToItem(st.messages.size - 1)
        }
    }

    val quickChips = remember(st.persona) {
        listOf(
            "Correct My Last Sentence",
            "Pronounce That Word",
            "Give Model Answer",
            "Ask Next Java Question"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isWide) 24.dp else 14.dp, vertical = 14.dp)
    ) {
        // Top Call Bar
        AuroraGlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = st.persona.coachName,
                            color = AuroraColors.TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        MetricChip(
                            label = if (st.isCallActive) formatElapsed(st.sessionElapsedSec) else "STANDBY",
                            color = if (st.isCallActive) AuroraColors.EmeraldMastery else AuroraColors.TextMuted
                        )
                    }
                    Text(
                        text = "${st.subMode.label} • ${st.pipelineLabel}",
                        color = AuroraColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!st.isCallActive) {
                        Button(
                            onClick = {
                                if (apiState.config.geminiApiKey.isBlank()) nav.openApiSetup()
                                else callVm.startCoachCall(PersonaMode.ENGLISH_PROFESSOR, SessionSubMode.FREE_CONVERSATION)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraColors.ElectricCyan, contentColor = AuroraColors.ObsidianBg)
                        ) {
                            Icon(Icons.Rounded.Call, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("English Call", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                if (apiState.config.geminiApiKey.isBlank()) nav.openApiSetup()
                                else callVm.startCoachCall(PersonaMode.TECH_INTERVIEWER, SessionSubMode.MOCK_INTERVIEW)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraColors.RoyalViolet)
                        ) {
                            Text("Mock Interview", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        IconButton(onClick = { callVm.toggleMute() }) {
                            Icon(
                                imageVector = if (st.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDescription = "Toggle Mute",
                                tint = if (st.isMuted) AuroraColors.CoralFix else AuroraColors.ElectricCyan
                            )
                        }
                        Button(
                            onClick = { callVm.endCall() },
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraColors.CoralFix),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.CallEnd, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("End", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            st.statusBanner?.let { banner ->
                Spacer(Modifier.height(6.dp))
                Text(banner, color = AuroraColors.AmberFiller, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        // Main Dual-Pane (Desktop) or Stacked (Mobile) Studio Area
        if (isWide) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left Pane: Neural Orb + Speed + Active Question/Prompt + Coaching Card
                LazyColumn(
                    modifier = Modifier.weight(0.45f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OrbControlCard(
                            audioLevel = st.audioLevel,
                            isAiSpeaking = st.isAiSpeaking,
                            isUserSpeaking = st.isUserSpeaking,
                            isActive = st.isCallActive,
                            isAnalyzing = st.isAnalyzing,
                            speed = st.playbackSpeed,
                            onSpeedChange = { callVm.setPlaybackSpeed(it) }
                        )
                    }
                    st.activeInterviewQuestion?.let { q ->
                        item {
                            AuroraGlassCard(borderColor = AuroraColors.RoyalViolet.copy(alpha = 0.4f)) {
                                MetricChip("${q.track.title} • ${q.difficulty}", AuroraColors.RoyalViolet)
                                Spacer(Modifier.height(6.dp))
                                Text(q.question, color = AuroraColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    st.latestTeacherEval?.let { eval ->
                        item {
                            LiveDiffCard(
                                eval = eval,
                                onPlaySlow = { callVm.speakSlow(it) },
                                onPlayNormal = { callVm.speakNormal(it) }
                            )
                        }
                    }
                    st.latestInterviewEval?.let { eval ->
                        item {
                            InterviewEvaluationCard(
                                eval = eval,
                                onSpeakModelAnswer = { callVm.speakNormal(it) },
                                onTryAgain = { callVm.sendText("I'd like to try answering that question again cleanly.") }
                            )
                        }
                    }
                }

                // Right Pane: Live Conversation Feed
                AuroraGlassCard(
                    modifier = Modifier.weight(0.55f).fillMaxHeight(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(
                        "Live Conversation & Instant Coaching",
                        color = AuroraColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(st.messages, key = { it.id }) { msg ->
                            ChatBubble(msg.speaker, msg.text, msg.pronunciationScore)
                        }
                        if (st.liveInputTranscript.isNotBlank()) {
                            item { ChatBubble(Speaker.USER, st.liveInputTranscript + " ...", null) }
                        }
                        if (st.liveOutputTranscript.isNotBlank()) {
                            item { ChatBubble(Speaker.AI_TEACHER, st.liveOutputTranscript + " ...", null) }
                        }
                    }
                }
            }
        } else {
            // Mobile Vertical Flow
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OrbControlCard(
                        audioLevel = st.audioLevel,
                        isAiSpeaking = st.isAiSpeaking,
                        isUserSpeaking = st.isUserSpeaking,
                        isActive = st.isCallActive,
                        isAnalyzing = st.isAnalyzing,
                        speed = st.playbackSpeed,
                        onSpeedChange = { callVm.setPlaybackSpeed(it) }
                    )
                }
                st.latestTeacherEval?.let { eval ->
                    item {
                        LiveDiffCard(
                            eval = eval,
                            onPlaySlow = { callVm.speakSlow(it) },
                            onPlayNormal = { callVm.speakNormal(it) }
                        )
                    }
                }
                st.latestInterviewEval?.let { eval ->
                    item {
                        InterviewEvaluationCard(
                            eval = eval,
                            onSpeakModelAnswer = { callVm.speakNormal(it) },
                            onTryAgain = { callVm.sendText("I'd like to try answering that question again cleanly.") }
                        )
                    }
                }
                items(st.messages, key = { it.id }) { msg ->
                    ChatBubble(msg.speaker, msg.text, msg.pronunciationScore)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Instant Action Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickChips.forEach { chip ->
                AssistChip(
                    onClick = { callVm.triggerQuickChip(chip) },
                    label = { Text(chip, fontSize = 12.sp, color = AuroraColors.TextPrimary) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = AuroraColors.GlassCardElevated),
                    border = AssistChipDefaults.assistChipBorder(enabled = true, borderColor = AuroraColors.ElectricCyan.copy(alpha = 0.35f))
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Text input bar for quiet environments or follow-ups
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = typedInput,
                onValueChange = { typedInput = it },
                placeholder = { Text("Or type a sentence / technical answer...", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            )
            IconButton(
                onClick = {
                    if (typedInput.isNotBlank()) {
                        callVm.sendText(typedInput)
                        typedInput = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AuroraColors.ElectricCyan)
            ) {
                Icon(Icons.Rounded.Send, contentDescription = "Send", tint = AuroraColors.ObsidianBg)
            }
        }
    }
}

@Composable
private fun OrbControlCard(
    audioLevel: Float,
    isAiSpeaking: Boolean,
    isUserSpeaking: Boolean,
    isActive: Boolean,
    isAnalyzing: Boolean,
    speed: Float,
    onSpeedChange: (Float) -> Unit
) {
    AuroraGlassCard(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            NeuralWaveformOrb(
                audioLevel = audioLevel,
                isAiSpeaking = isAiSpeaking,
                isUserSpeaking = isUserSpeaking,
                isActive = isActive,
                modifier = Modifier.size(185.dp)
            )
        }
        if (isAnalyzing) {
            Text(
                "Analyzing pronunciation, grammar & structure...",
                color = AuroraColors.ElectricCyan,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Voice Speed", color = AuroraColors.TextSecondary, fontSize = 12.sp)
            Text(
                text = "${((speed * 100).toInt() / 100.0)}x",
                color = AuroraColors.ElectricCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = speed,
            onValueChange = onSpeedChange,
            valueRange = 0.75f..1.25f,
            steps = 3,
            colors = SliderDefaults.colors(
                thumbColor = AuroraColors.ElectricCyan,
                activeTrackColor = AuroraColors.ElectricCyan
            )
        )
    }
}

@Composable
private fun ChatBubble(speaker: Speaker, text: String, pronunciationScore: Int?) {
    val isUser = speaker == Speaker.USER
    val bg = when (speaker) {
        Speaker.USER -> AuroraColors.RoyalViolet.copy(alpha = 0.20f)
        Speaker.SYSTEM -> AuroraColors.AmberFiller.copy(alpha = 0.14f)
        else -> AuroraColors.GlassCardElevated
    }
    val border = when (speaker) {
        Speaker.USER -> AuroraColors.RoyalViolet.copy(alpha = 0.45f)
        Speaker.SYSTEM -> AuroraColors.AmberFiller.copy(alpha = 0.4f)
        else -> AuroraColors.ElectricCyan.copy(alpha = 0.28f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = when (speaker) {
                    Speaker.USER -> "You"
                    Speaker.AI_TEACHER -> "Prof. Evelyn Vance"
                    Speaker.AI_INTERVIEWER -> "Alex Mercer (Interviewer)"
                    Speaker.SYSTEM -> "Coach Cue"
                },
                color = if (isUser) AuroraColors.RoyalViolet else AuroraColors.ElectricCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            if (pronunciationScore != null) {
                Text(
                    text = "Clarity $pronunciationScore%",
                    color = AuroraColors.EmeraldMastery,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(text, color = AuroraColors.TextPrimary, fontSize = 13.sp, lineHeight = 19.sp)
    }
}

private fun formatElapsed(sec: Int): String {
    val m = sec / 60
    val s = sec % 60
    return "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
}

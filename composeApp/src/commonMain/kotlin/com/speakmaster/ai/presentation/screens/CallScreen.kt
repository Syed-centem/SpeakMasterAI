package com.speakmaster.ai.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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
import com.speakmaster.ai.presentation.theme.AuroraMotion
import kotlinx.coroutines.launch

@Composable
fun CallScreen(
    callVm: CallViewModel,
    apiVm: ApiSetupViewModel,
    nav: AppNavigationState,
    isWide: Boolean,
    bottomNavReserve: Dp
) {
    val st by callVm.state.collectAsState()
    val apiState by apiVm.uiState.collectAsState()
    var typedInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
        }
    }
    val canJumpToLatest by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 2 && lastVisible < total - 2
        }
    }

    val orbSize by animateDpAsState(
        targetValue = if (isScrolled && !isWide) 72.dp else 180.dp,
        animationSpec = AuroraMotion.expandSpring()
    )

    LaunchedEffect(st.messages.size) {
        if (st.messages.isNotEmpty() && !canJumpToLatest) {
            listState.animateScrollToItem(st.messages.size - 1)
        }
    }

    val quickChips = remember {
        listOf(
            "Correct My Last Sentence",
            "Pronounce That Word",
            "Give 10/10 Model Answer",
            "Next Java Question"
        )
    }

    val chipActionMapper: (String) -> String = { label ->
        when (label) {
            "Give 10/10 Model Answer" -> "Give Model Answer"
            "Next Java Question" -> "Ask Next Java Question"
            else -> label
        }
    }

    if (isWide) {
        // Desktop Master-Detail Split Layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            CallTopHeader(
                st = st,
                hasKey = apiState.config.geminiApiKey.isNotBlank(),
                onOpenSetup = { nav.openApiSetup() },
                onStartEnglish = { callVm.startCoachCall(PersonaMode.ENGLISH_PROFESSOR, SessionSubMode.FREE_CONVERSATION) },
                onStartInterview = { callVm.startCoachCall(PersonaMode.TECH_INTERVIEWER, SessionSubMode.MOCK_INTERVIEW) },
                onToggleMute = { callVm.toggleMute() },
                onEndCall = { callVm.endCall() }
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.weight(0.42f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AuroraGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                NeuralWaveformOrb(
                                    audioLevel = st.audioLevel,
                                    isAiSpeaking = st.isAiSpeaking,
                                    isUserSpeaking = st.isUserSpeaking,
                                    isActive = st.isCallActive,
                                    modifier = Modifier.size(180.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LiveAudioSpectrumBars(
                                audioLevel = st.audioLevel,
                                isActive = st.isCallActive,
                                isAiSpeaking = st.isAiSpeaking
                            )
                            SpeedSliderRow(st.playbackSpeed) { callVm.setPlaybackSpeed(it) }
                        }
                    }
                    st.activeInterviewQuestion?.let { q ->
                        item {
                            AuroraGlassCard(borderColor = AuroraColors.RoyalViolet.copy(alpha = 0.45f)) {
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

                AuroraGlassCard(
                    modifier = Modifier.weight(0.58f).fillMaxHeight(),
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
                            ChatTurnItem(msg, callVm)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    BottomCallControls(
                        quickChips = quickChips,
                        onChipClick = { callVm.triggerQuickChip(chipActionMapper(it)) },
                        speed = st.playbackSpeed,
                        onSpeedChange = { callVm.setPlaybackSpeed(it) },
                        typedInput = typedInput,
                        onInputChange = { typedInput = it },
                        onSend = {
                            if (typedInput.isNotBlank()) {
                                callVm.sendText(typedInput)
                                typedInput = ""
                            }
                        }
                    )
                }
            }
        }
    } else {
        // Mobile-First Viewport: Pinned Collapsible Orb Header + Middle Transcript LazyColumn + Pinned Bottom Controls
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(bottom = bottomNavReserve)
                .imePadding()
        ) {
            Spacer(Modifier.height(8.dp))
            CallTopHeader(
                st = st,
                hasKey = apiState.config.geminiApiKey.isNotBlank(),
                onOpenSetup = { nav.openApiSetup() },
                onStartEnglish = { callVm.startCoachCall(PersonaMode.ENGLISH_PROFESSOR, SessionSubMode.FREE_CONVERSATION) },
                onStartInterview = { callVm.startCoachCall(PersonaMode.TECH_INTERVIEWER, SessionSubMode.MOCK_INTERVIEW) },
                onToggleMute = { callVm.toggleMute() },
                onEndCall = { callVm.endCall() }
            )

            Spacer(Modifier.height(8.dp))

            // Pinned Collapsible Neural Audio Orb Header (180.dp -> 72.dp on scroll)
            AuroraGlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (isScrolled) Arrangement.Start else Arrangement.Center
                ) {
                    NeuralWaveformOrb(
                        audioLevel = st.audioLevel,
                        isAiSpeaking = st.isAiSpeaking,
                        isUserSpeaking = st.isUserSpeaking,
                        isActive = st.isCallActive,
                        compact = isScrolled,
                        modifier = Modifier.size(orbSize)
                    )
                    if (isScrolled) {
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    st.isUserSpeaking -> "Listening carefully (1.5s pause threshold)..."
                                    st.isAiSpeaking -> "${st.persona.coachName} is speaking..."
                                    st.isAnalyzing -> "Analyzing fluency & pronunciation..."
                                    st.isCallActive -> "Voice channel open"
                                    else -> "Tap English or Interview above to begin"
                                },
                                color = AuroraColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Speed ${((st.playbackSpeed * 100).toInt() / 100.0)}x • ${st.thinkingLevel.label}",
                                color = AuroraColors.ElectricCyan,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                if (!isScrolled) {
                    Spacer(Modifier.height(4.dp))
                    LiveAudioSpectrumBars(
                        audioLevel = st.audioLevel,
                        isActive = st.isCallActive,
                        isAiSpeaking = st.isAiSpeaking
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Dedicated Middle Auto-Scrolling Transcript Feed + Floating "Jump to Latest" Pill
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    st.activeInterviewQuestion?.let { q ->
                        item(key = "active_q_${q.id}") {
                            AuroraGlassCard(borderColor = AuroraColors.RoyalViolet.copy(alpha = 0.45f)) {
                                MetricChip("${q.track.title} • ${q.difficulty}", AuroraColors.RoyalViolet)
                                Spacer(Modifier.height(6.dp))
                                Text(q.question, color = AuroraColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    if (st.messages.isEmpty()) {
                        item(key = "empty_hint") {
                            AuroraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Your live conversation, real-time grammar Diff Cards, phonetic breakdowns, and 4-part SDE evaluations appear here turn by turn.",
                                    color = AuroraColors.TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    items(st.messages, key = { it.id }) { msg ->
                        ChatTurnItem(msg, callVm)
                    }

                    if (st.liveInputTranscript.isNotBlank()) {
                        item(key = "draft_in") {
                            ChatBubble(Speaker.USER, st.liveInputTranscript + " ...", null)
                        }
                    }
                    if (st.liveOutputTranscript.isNotBlank()) {
                        item(key = "draft_out") {
                            ChatBubble(Speaker.AI_TEACHER, st.liveOutputTranscript + " ...", null)
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = canJumpToLatest,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                ) {
                    SmallFloatingActionButton(
                        onClick = {
                            coroutineScope.launch {
                                if (st.messages.isNotEmpty()) {
                                    listState.animateScrollToItem(st.messages.size - 1)
                                }
                            }
                        },
                        containerColor = AuroraColors.ElectricCyan,
                        contentColor = AuroraColors.ObsidianBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Jump to Latest", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            BottomCallControls(
                quickChips = quickChips,
                onChipClick = { callVm.triggerQuickChip(chipActionMapper(it)) },
                speed = st.playbackSpeed,
                onSpeedChange = { callVm.setPlaybackSpeed(it) },
                typedInput = typedInput,
                onInputChange = { typedInput = it },
                onSend = {
                    if (typedInput.isNotBlank()) {
                        callVm.sendText(typedInput)
                        typedInput = ""
                    }
                }
            )
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun CallTopHeader(
    st: com.speakmaster.ai.data.ai.VoiceOrchestrator.State,
    hasKey: Boolean,
    onOpenSetup: () -> Unit,
    onStartEnglish: () -> Unit,
    onStartInterview: () -> Unit,
    onToggleMute: () -> Unit,
    onEndCall: () -> Unit
) {
    AuroraGlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(st.persona.coachName, color = AuroraColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    MetricChip(
                        label = if (st.isCallActive) formatElapsed(st.sessionElapsedSec) else "STANDBY",
                        color = if (st.isCallActive) AuroraColors.EmeraldMastery else AuroraColors.TextMuted
                    )
                }
                Text("${st.subMode.label} • ${st.pipelineLabel}", color = AuroraColors.TextSecondary, fontSize = 11.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!st.isCallActive) {
                    Button(
                        onClick = { if (!hasKey) onOpenSetup() else onStartEnglish() },
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraColors.ElectricCyan, contentColor = AuroraColors.ObsidianBg),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("English", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = { if (!hasKey) onOpenSetup() else onStartInterview() },
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraColors.RoyalViolet),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Interview", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                } else {
                    IconButton(onClick = onToggleMute, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = if (st.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = "Toggle Mute",
                            tint = if (st.isMuted) AuroraColors.CoralFix else AuroraColors.ElectricCyan
                        )
                    }
                    Button(
                        onClick = onEndCall,
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraColors.CoralFix),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.CallEnd, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("End", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        st.statusBanner?.let { banner ->
            Spacer(Modifier.height(6.dp))
            Text(banner, color = AuroraColors.AmberFiller, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ChatTurnItem(msg: com.speakmaster.ai.domain.model.ConversationMessage, callVm: CallViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ChatBubble(msg.speaker, msg.text, msg.pronunciationScore)
        msg.teacherEval?.let { eval ->
            LiveDiffCard(
                eval = eval,
                onPlaySlow = { callVm.speakSlow(it) },
                onPlayNormal = { callVm.speakNormal(it) },
                initiallyExpanded = true
            )
        }
        msg.interviewEval?.let { eval ->
            InterviewEvaluationCard(
                eval = eval,
                onSpeakModelAnswer = { callVm.speakNormal(it) },
                onTryAgain = { callVm.sendText("I'd like to try answering that question again cleanly.") },
                initiallyExpanded = true
            )
        }
    }
}

@Composable
private fun BottomCallControls(
    quickChips: List<String>,
    onChipClick: (String) -> Unit,
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    typedInput: String,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0.75f, 1.0f, 1.25f).forEach { s ->
                val active = kotlin.math.abs(speed - s) < 0.05f
                FilterChip(
                    selected = active,
                    onClick = { onSpeedChange(s) },
                    label = { Text("${s}x", fontSize = 11.sp, maxLines = 1, softWrap = false) }
                )
            }
            Spacer(Modifier.weight(1f))
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickChips) { chip ->
                AssistChip(
                    onClick = { onChipClick(chip) },
                    label = { Text(chip, fontSize = 12.sp, color = AuroraColors.TextPrimary, maxLines = 1, softWrap = false) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = AuroraColors.GlassCardElevated),
                    border = AssistChipDefaults.assistChipBorder(
                        enabled = true,
                        borderColor = AuroraColors.ElectricCyan.copy(alpha = 0.35f)
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = typedInput,
                onValueChange = onInputChange,
                placeholder = { Text("Type a sentence or technical answer...", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp)
            )
            IconButton(
                onClick = onSend,
                modifier = Modifier
                    .size(48.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(AuroraColors.ElectricCyan)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = AuroraColors.ObsidianBg)
            }
        }
    }
}

@Composable
private fun SpeedSliderRow(speed: Float, onSpeedChange: (Float) -> Unit) {
    Spacer(Modifier.height(6.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Voice Speed", color = AuroraColors.TextSecondary, fontSize = 12.sp)
        Text("${((speed * 100).toInt() / 100.0)}x", color = AuroraColors.ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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

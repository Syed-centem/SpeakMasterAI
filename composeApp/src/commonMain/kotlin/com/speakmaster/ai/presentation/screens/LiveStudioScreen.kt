package com.speakmaster.ai.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speakmaster.ai.domain.model.PersonaMode
import com.speakmaster.ai.domain.model.SessionSubMode
import com.speakmaster.ai.presentation.components.AnimatedFluencyRing
import com.speakmaster.ai.presentation.components.AuroraGlassCard
import com.speakmaster.ai.presentation.components.LivePulseDot
import com.speakmaster.ai.presentation.components.MetricChip
import com.speakmaster.ai.presentation.state.ApiSetupViewModel
import com.speakmaster.ai.presentation.state.AppNavigationState
import com.speakmaster.ai.presentation.state.AppTab
import com.speakmaster.ai.presentation.state.CallViewModel
import com.speakmaster.ai.presentation.state.StudioViewModel
import com.speakmaster.ai.presentation.theme.AuroraColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveStudioScreen(
    studioVm: StudioViewModel,
    callVm: CallViewModel,
    apiVm: ApiSetupViewModel,
    nav: AppNavigationState,
    isWide: Boolean,
    bottomNavReserve: Dp
) {
    val ui by studioVm.uiState.collectAsState()
    val apiState by apiVm.uiState.collectAsState()
    val hasGeminiKey = apiState.config.geminiApiKey.isNotBlank()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AuroraColors.ObsidianBg.copy(alpha = 0.85f),
                    scrolledContainerColor = AuroraColors.GlassCard.copy(alpha = 0.94f)
                ),
                title = {
                    Column {
                        Text(
                            text = "Welcome back, ${ui.profile.userName}",
                            color = AuroraColors.TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${ui.profile.englishLevel} • ${ui.profile.streakDays}-day streak • ${ui.profile.totalSessions} sessions",
                            color = AuroraColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                },
                actions = {
                    OutlinedButton(
                        onClick = { nav.openApiSetup() },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.padding(end = 12.dp).defaultMinSize(minHeight = 40.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (hasGeminiKey) AuroraColors.EmeraldMastery.copy(alpha = 0.6f) else AuroraColors.AmberFiller
                        )
                    ) {
                        Icon(
                            imageVector = if (hasGeminiKey) Icons.Rounded.VerifiedUser else Icons.Rounded.Key,
                            contentDescription = null,
                            tint = if (hasGeminiKey) AuroraColors.EmeraldMastery else AuroraColors.AmberFiller,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (hasGeminiKey) "AI Ready" else "API Keys",
                            color = AuroraColors.TextPrimary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + bottomNavReserve + 96.dp,
                start = if (isWide) 28.dp else 16.dp,
                end = if (isWide) 28.dp else 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                // Daily Readiness Bento Summary Card
                AuroraGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = AuroraColors.ElectricCyan.copy(alpha = 0.30f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedFluencyRing(
                            score = ui.profile.fluencyScore,
                            label = "Fluency",
                            accentColor = AuroraColors.ElectricCyan,
                            size = 76.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f).padding(start = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                LivePulseDot(AuroraColors.EmeraldMastery)
                                Text(
                                    "Daily Fluency Readiness",
                                    color = AuroraColors.TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricChip("Clarity ${ui.profile.pronunciationScore.toInt()}%", AuroraColors.EmeraldMastery)
                                MetricChip("Grammar ${ui.profile.grammarAccuracy.toInt()}%", AuroraColors.RoyalViolet)
                            }
                            Text(
                                "${ui.profile.streakDays}-day streak • Goal ${ui.profile.dailyGoalMinutes}m/day",
                                color = AuroraColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            item {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        PersonaQuickStartCard(
                            initials = "EV",
                            title = "Start English Conversation",
                            subtitle = "Prof. Evelyn Vance • Real-time grammar diff, phonetic syllables & daily fluency coaching",
                            badge = "GEMINI 4 LIVE • LOW LATENCY",
                            gradient = listOf(Color(0xFF063247), AuroraColors.GlassCard),
                            accent = AuroraColors.ElectricCyan,
                            onClick = {
                                if (!hasGeminiKey) nav.openApiSetup()
                                else callVm.startCoachCall(PersonaMode.ENGLISH_PROFESSOR, SessionSubMode.FREE_CONVERSATION)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PersonaQuickStartCard(
                            initials = "AM",
                            title = "Start Java/SDE Mock Interview",
                            subtitle = "Alex Mercer • Java Full Stack, Spring Boot, SQL, DSA & spoken 10/10 model answers",
                            badge = "DEEP THINKING • SDE MENTOR",
                            gradient = listOf(Color(0xFF211442), AuroraColors.GlassCard),
                            accent = AuroraColors.RoyalViolet,
                            onClick = {
                                if (!hasGeminiKey) nav.openApiSetup()
                                else callVm.startCoachCall(PersonaMode.TECH_INTERVIEWER, SessionSubMode.MOCK_INTERVIEW)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PersonaQuickStartCard(
                            initials = "EV",
                            title = "Start English Conversation",
                            subtitle = "Prof. Evelyn Vance • Real-time grammar diff, phonetic syllables & daily fluency coaching",
                            badge = "GEMINI 4 LIVE • LOW LATENCY",
                            gradient = listOf(Color(0xFF063247), AuroraColors.GlassCard),
                            accent = AuroraColors.ElectricCyan,
                            onClick = {
                                if (!hasGeminiKey) nav.openApiSetup()
                                else callVm.startCoachCall(PersonaMode.ENGLISH_PROFESSOR, SessionSubMode.FREE_CONVERSATION)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        PersonaQuickStartCard(
                            initials = "AM",
                            title = "Start Java/SDE Mock Interview",
                            subtitle = "Alex Mercer • Java Full Stack, Spring Boot, SQL, DSA & spoken 10/10 model answers",
                            badge = "DEEP THINKING • SDE MENTOR",
                            gradient = listOf(Color(0xFF211442), AuroraColors.GlassCard),
                            accent = AuroraColors.RoyalViolet,
                            onClick = {
                                if (!hasGeminiKey) nav.openApiSetup()
                                else callVm.startCoachCall(PersonaMode.TECH_INTERVIEWER, SessionSubMode.MOCK_INTERVIEW)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                AuroraGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = AuroraColors.RoyalViolet.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AuroraColors.RoyalViolet.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Alarm, null, tint = AuroraColors.ElectricCyan)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Next Scheduled Call", color = AuroraColors.TextSecondary, fontSize = 12.sp)
                                Text(
                                    text = ui.nextSchedule?.title ?: "No active routine",
                                    color = AuroraColors.TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (ui.nextSchedule != null) {
                                    Text(
                                        text = "${ui.nextTimeLabel} • ${ui.nextSchedule!!.durationMinutes} min • ${ui.nextSchedule!!.personaMode.displayName}",
                                        color = AuroraColors.TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            MetricChip(ui.countdownText, AuroraColors.ElectricCyan)
                            TextButton(onClick = { nav.navigateTo(AppTab.PROGRESS_SCHEDULE) }) {
                                Text("Manage", color = AuroraColors.RoyalViolet, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            ui.todayPhrase?.let { todayPhrase ->
                item {
                    AuroraGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MetricChip("TODAY'S PHRASE", AuroraColors.EmeraldMastery)
                            MetricChip(todayPhrase.category.title, AuroraColors.ElectricCyan)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "\"${todayPhrase.phrase}\"",
                            color = AuroraColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(todayPhrase.meaning, color = AuroraColors.TextSecondary, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "\"${todayPhrase.exampleSentence}\"",
                            color = AuroraColors.ElectricCyan,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { callVm.speakSlow(todayPhrase.exampleSentence) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.defaultMinSize(minHeight = 46.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("0.75x Slow", fontSize = 12.sp, maxLines = 1, softWrap = false)
                            }
                            Button(
                                onClick = {
                                    if (!hasGeminiKey) nav.openApiSetup()
                                    else callVm.startCoachCall(PersonaMode.ENGLISH_PROFESSOR, SessionSubMode.PHRASE_DRILL)
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.defaultMinSize(minHeight = 46.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AuroraColors.ElectricCyan,
                                    contentColor = AuroraColors.ObsidianBg
                                )
                            ) {
                                Text("Practice Live", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            ui.todayKnowledge?.let { knowledge ->
                item {
                    AuroraGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = AuroraColors.ElectricCyan.copy(alpha = 0.25f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MetricChip("TOPIC OF THE DAY • ${knowledge.category.uppercase()}", AuroraColors.ElectricCyan)
                            TextButton(
                                onClick = {
                                    val nextCat = listOf("Psychology", "Technology", "World Culture", "Science", "Leadership", "Current Innovations").random()
                                    studioVm.generateFreshTopicOfTheDay(nextCat)
                                },
                                enabled = !ui.isGeneratingKnowledge && hasGeminiKey
                            ) {
                                Text(
                                    if (ui.isGeneratingKnowledge) "Generating..." else "New AI Topic",
                                    fontSize = 12.sp,
                                    color = AuroraColors.ElectricCyan
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(knowledge.title, color = AuroraColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(knowledge.storyText, color = AuroraColors.TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                        if (knowledge.vocabItems.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text("Key Vocabulary:", color = AuroraColors.EmeraldMastery, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            knowledge.vocabItems.take(3).forEach { v ->
                                Text(
                                    "• ${v.word} (${v.phonetic}): ${v.definition}",
                                    color = AuroraColors.TextPrimary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (!hasGeminiKey) nav.openApiSetup()
                                else callVm.startCoachCall(
                                    persona = PersonaMode.ENGLISH_PROFESSOR,
                                    subMode = SessionSubMode.DAILY_KNOWLEDGE,
                                    knowledge = knowledge
                                )
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 46.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraColors.RoyalViolet)
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Discuss This Topic With Teacher", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonaQuickStartCard(
    initials: String,
    title: String,
    subtitle: String,
    badge: String,
    gradient: List<Color>,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderBrush = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.18f), accent.copy(alpha = 0.48f), accent.copy(alpha = 0.15f))
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(gradient))
            .border(1.dp, borderBrush, RoundedCornerShape(26.dp))
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricChip(badge, accent)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(accent.copy(alpha = 0.20f))
                    .border(1.dp, accent.copy(alpha = 0.55f), androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(initials, color = accent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(title, color = AuroraColors.TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = AuroraColors.TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = AuroraColors.ObsidianBg),
            shape = RoundedCornerShape(50)
        ) {
            Icon(Icons.Rounded.Call, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Start Live Voice Call", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

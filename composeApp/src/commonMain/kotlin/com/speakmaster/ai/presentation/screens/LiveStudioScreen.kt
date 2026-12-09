package com.speakmaster.ai.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speakmaster.ai.domain.model.PersonaMode
import com.speakmaster.ai.domain.model.SessionSubMode
import com.speakmaster.ai.presentation.components.AuroraGlassCard
import com.speakmaster.ai.presentation.components.MetricChip
import com.speakmaster.ai.presentation.state.ApiSetupViewModel
import com.speakmaster.ai.presentation.state.AppNavigationState
import com.speakmaster.ai.presentation.state.AppTab
import com.speakmaster.ai.presentation.state.CallViewModel
import com.speakmaster.ai.presentation.state.StudioViewModel
import com.speakmaster.ai.presentation.theme.AuroraColors

@Composable
fun LiveStudioScreen(
    studioVm: StudioViewModel,
    callVm: CallViewModel,
    apiVm: ApiSetupViewModel,
    nav: AppNavigationState,
    isWide: Boolean
) {
    val ui by studioVm.uiState.collectAsState()
    val apiState by apiVm.uiState.collectAsState()
    val hasGeminiKey = apiState.config.geminiApiKey.isNotBlank()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isWide) 28.dp else 16.dp),
        contentPadding = PaddingValues(vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Welcome back, ${ui.profile.userName}",
                        color = AuroraColors.TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${ui.profile.englishLevel} • ${ui.profile.streakDays}-day streak • ${ui.profile.totalSessions} sessions",
                        color = AuroraColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                OutlinedButton(
                    onClick = { nav.openApiSetup() },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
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
        }

        // Quick Start Dual Persona Heroes
        item {
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PersonaQuickStartCard(
                        title = "Talk to English Professor",
                        subtitle = "Prof. Evelyn Vance • Real-time grammar diff, phonetic syllables & daily fluency coaching",
                        badge = "SUB-500MS VOICE",
                        gradient = listOf(Color(0xFF063247), Color(0xFF111726)),
                        accent = AuroraColors.ElectricCyan,
                        onClick = {
                            if (!hasGeminiKey) nav.openApiSetup()
                            else callVm.startCoachCall(PersonaMode.ENGLISH_PROFESSOR, SessionSubMode.FREE_CONVERSATION)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    PersonaQuickStartCard(
                        title = "Start Mock Interview",
                        subtitle = "Alex Mercer • Java Full Stack, Spring Boot, SQL, DSA & 10/10 spoken model answers",
                        badge = "SDE & JAVA MENTOR",
                        gradient = listOf(Color(0xFF211442), Color(0xFF111726)),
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
                        title = "Talk to English Professor",
                        subtitle = "Prof. Evelyn Vance • Real-time grammar diff, phonetic syllables & daily fluency coaching",
                        badge = "SUB-500MS VOICE",
                        gradient = listOf(Color(0xFF063247), Color(0xFF111726)),
                        accent = AuroraColors.ElectricCyan,
                        onClick = {
                            if (!hasGeminiKey) nav.openApiSetup()
                            else callVm.startCoachCall(PersonaMode.ENGLISH_PROFESSOR, SessionSubMode.FREE_CONVERSATION)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    PersonaQuickStartCard(
                        title = "Start Mock Interview",
                        subtitle = "Alex Mercer • Java Full Stack, Spring Boot, SQL, DSA & 10/10 spoken model answers",
                        badge = "SDE & JAVA MENTOR",
                        gradient = listOf(Color(0xFF211442), Color(0xFF111726)),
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

        // Next Scheduled Call Countdown Card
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
                            Text(
                                text = "Next Scheduled Call",
                                color = AuroraColors.TextSecondary,
                                fontSize = 12.sp
                            )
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

        // Today's Phrase & Daily Knowledge Bite
        item {
            val todayPhrase = ui.todayPhrase
            if (todayPhrase != null) {
                AuroraGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MetricChip("TODAY'S HIGH-FREQUENCY PHRASE", AuroraColors.EmeraldMastery)
                        Text(todayPhrase.category.title, color = AuroraColors.TextSecondary, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "\"${todayPhrase.phrase}\"",
                        color = AuroraColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(todayPhrase.meaning, color = AuroraColors.TextSecondary, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Example: \"${todayPhrase.exampleSentence}\"",
                        color = AuroraColors.ElectricCyan,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { callVm.speakSlow(todayPhrase.exampleSentence) }) {
                            Icon(Icons.Rounded.VolumeUp, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("0.75x Slow", fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                if (!hasGeminiKey) nav.openApiSetup()
                                else callVm.startCoachCall(PersonaMode.ENGLISH_PROFESSOR, SessionSubMode.PHRASE_DRILL)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AuroraColors.ElectricCyan,
                                contentColor = AuroraColors.ObsidianBg
                            )
                        ) {
                            Text("Practice in Live Call", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            val knowledge = ui.todayKnowledge
            if (knowledge != null) {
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
                    Text(
                        text = knowledge.title,
                        color = AuroraColors.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = knowledge.storyText,
                        color = AuroraColors.TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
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

@Composable
private fun PersonaQuickStartCard(
    title: String,
    subtitle: String,
    badge: String,
    gradient: List<Color>,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(gradient))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            .padding(18.dp)
    ) {
        MetricChip(badge, accent)
        Spacer(Modifier.height(12.dp))
        Text(title, color = AuroraColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = AuroraColors.TextSecondary, fontSize = 13.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = AuroraColors.ObsidianBg),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.Call, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Start Voice Call", fontWeight = FontWeight.Bold)
        }
    }
}

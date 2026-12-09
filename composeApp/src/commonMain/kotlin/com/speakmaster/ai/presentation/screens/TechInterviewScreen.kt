package com.speakmaster.ai.presentation.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speakmaster.ai.domain.model.InterviewTrack
import com.speakmaster.ai.domain.model.PersonaMode
import com.speakmaster.ai.domain.model.SessionSubMode
import com.speakmaster.ai.presentation.components.AuroraGlassCard
import com.speakmaster.ai.presentation.components.MetricChip
import com.speakmaster.ai.presentation.state.CallViewModel
import com.speakmaster.ai.presentation.state.InterviewViewModel
import com.speakmaster.ai.presentation.theme.AuroraColors

@Composable
fun TechInterviewScreen(
    interviewVm: InterviewViewModel,
    callVm: CallViewModel,
    isWide: Boolean
) {
    val ui by interviewVm.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isWide) 28.dp else 16.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    "Java Full Stack & SDE Prep",
                    color = AuroraColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Adaptive Q&A & Spoken 10/10 Model Answers",
                    color = AuroraColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            Button(
                onClick = {
                    callVm.startCoachCall(
                        persona = PersonaMode.TECH_INTERVIEWER,
                        subMode = SessionSubMode.MOCK_INTERVIEW,
                        interviewQuestion = ui.questions.firstOrNull()
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AuroraColors.RoyalViolet),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Mic, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Mock Call", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }

        Spacer(Modifier.height(12.dp))

        // Filter Mode (All / Saved Vault / Weak Areas)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InterviewViewModel.FilterMode.entries.forEach { mode ->
                FilterChip(
                    selected = ui.filterMode == mode,
                    onClick = { interviewVm.selectFilterMode(mode) },
                    label = { Text(mode.label, fontSize = 12.sp) }
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Track Chips
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = ui.selectedTrack == null,
                onClick = { interviewVm.selectTrack(null) },
                label = { Text("All Tracks", fontSize = 12.sp) }
            )
            InterviewTrack.entries.forEach { track ->
                FilterChip(
                    selected = ui.selectedTrack == track,
                    onClick = { interviewVm.selectTrack(track) },
                    label = { Text(track.title, fontSize = 12.sp) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(ui.questions, key = { it.id }) { q ->
                val expanded = ui.expandedQuestionId == q.id
                AuroraGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (q.isSavedToVault) AuroraColors.ElectricCyan.copy(alpha = 0.5f) else AuroraColors.BorderSubtle
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            MetricChip(q.track.title, AuroraColors.RoyalViolet)
                            MetricChip(q.difficulty, AuroraColors.ElectricCyan)
                            if (q.userBestScore > 0) {
                                MetricChip("Best ${q.userBestScore}%", AuroraColors.EmeraldMastery)
                            }
                        }
                        IconButton(onClick = { interviewVm.toggleVault(q) }) {
                            Icon(
                                imageVector = if (q.isSavedToVault) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Save to Vault",
                                tint = if (q.isSavedToVault) AuroraColors.ElectricCyan else AuroraColors.TextMuted
                            )
                        }
                    }

                    Text(
                        text = q.topic,
                        color = AuroraColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = q.question,
                        color = AuroraColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 21.sp
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                callVm.startCoachCall(
                                    persona = PersonaMode.TECH_INTERVIEWER,
                                    subMode = SessionSubMode.MOCK_INTERVIEW,
                                    interviewQuestion = q
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraColors.ElectricCyan, contentColor = AuroraColors.ObsidianBg),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Answer Live", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { interviewVm.toggleExpanded(q.id) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(if (expanded) "Hide Model Answer" else "View 10/10 Answer", fontSize = 12.sp)
                        }
                    }

                    if (expanded) {
                        Spacer(Modifier.height(12.dp))
                        Text("Key Points Interviewers Look For:", color = AuroraColors.EmeraldMastery, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        q.keyPoints.forEach { kp ->
                            Text("• $kp", color = AuroraColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("10/10 Spoken Model Answer:", color = AuroraColors.ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(q.modelAnswer, color = AuroraColors.TextPrimary, fontSize = 13.sp, lineHeight = 19.sp)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { interviewVm.speakModelAnswer(q.modelAnswer) }) {
                            Icon(Icons.Rounded.VolumeUp, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Hear Model Answer Aloud", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

package com.speakmaster.ai.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speakmaster.ai.domain.model.PersonaMode
import com.speakmaster.ai.domain.model.PhraseCategory
import com.speakmaster.ai.domain.model.SessionSubMode
import com.speakmaster.ai.presentation.components.AuroraGlassCard
import com.speakmaster.ai.presentation.components.MetricChip
import com.speakmaster.ai.presentation.state.AcademyViewModel
import com.speakmaster.ai.presentation.state.CallViewModel
import com.speakmaster.ai.presentation.theme.AuroraColors

private enum class AcademySection(val title: String) {
    PHRASES("500+ Phrases"),
    PRONUNCIATION("Pronunciation Lab"),
    ROLEPLAY("Shadowing & Roleplay"),
    ROADMAP("Fluency Roadmap")
}

@Composable
fun EnglishAcademyScreen(
    academyVm: AcademyViewModel,
    callVm: CallViewModel,
    isWide: Boolean
) {
    val ui by academyVm.uiState.collectAsState()
    var activeSection by remember { mutableStateOf(AcademySection.PHRASES) }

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
            Column {
                Text(
                    "English Fluency Academy",
                    color = AuroraColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${ui.totalPhrasesCount} Phrases Loaded • ${ui.masteredCount} Mastered",
                    color = AuroraColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AcademySection.entries.forEach { sec ->
                FilterChip(
                    selected = activeSection == sec,
                    onClick = { activeSection = sec },
                    label = { Text(sec.title, fontSize = 12.sp) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        when (activeSection) {
            AcademySection.PHRASES -> {
                OutlinedTextField(
                    value = ui.searchQuery,
                    onValueChange = { academyVm.updateSearch(it) },
                    placeholder = { Text("Search phrases, connectors, or idioms...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = ui.selectedCategory == null,
                        onClick = { academyVm.selectCategory(null) },
                        label = { Text("All Categories", fontSize = 12.sp) }
                    )
                    PhraseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = ui.selectedCategory == cat,
                            onClick = { academyVm.selectCategory(cat) },
                            label = { Text(cat.title, fontSize = 12.sp) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(ui.phrases, key = { it.id }) { item ->
                        AuroraGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MetricChip(item.category.title, AuroraColors.ElectricCyan)
                                IconButton(onClick = { academyVm.toggleMastered(item) }) {
                                    Icon(
                                        imageVector = if (item.mastered) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = "Mastered",
                                        tint = if (item.mastered) AuroraColors.EmeraldMastery else AuroraColors.TextMuted
                                    )
                                }
                            }
                            Text(item.phrase, color = AuroraColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(item.meaning, color = AuroraColors.TextSecondary, fontSize = 13.sp)
                            Spacer(Modifier.height(4.dp))
                            Text("\"${item.exampleSentence}\"", color = AuroraColors.EmeraldMastery, fontSize = 12.sp)
                            Text("Nuance: ${item.nuanceNote}", color = AuroraColors.TextMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { academyVm.speakPhraseSlow(item.exampleSentence) }) {
                                    Text("0.75x Slow", fontSize = 11.sp)
                                }
                                OutlinedButton(onClick = { academyVm.speakPhraseNormal(item.exampleSentence) }) {
                                    Text("1.0x Normal", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            AcademySection.PRONUNCIATION -> {
                ui.pronunciationResultText?.let { feedback ->
                    AuroraGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = AuroraColors.EmeraldMastery.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(feedback, color = AuroraColors.TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            ui.pronunciationScoreResult?.let { score ->
                                MetricChip("$score%", AuroraColors.EmeraldMastery)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(ui.pronunciationWords) { pb ->
                        AuroraGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pb.word, color = AuroraColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    Text(pb.syllables, color = AuroraColors.ElectricCyan, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = { academyVm.startSpeakAndScore(pb.word) },
                                    enabled = !ui.isTestingPronunciation,
                                    colors = ButtonDefaults.buttonColors(containerColor = AuroraColors.RoyalViolet)
                                ) {
                                    Icon(Icons.Rounded.Mic, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (ui.isTestingPronunciation && ui.activeTestWord == pb.word) "Listening..." else "Speak & Score",
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(pb.stressTip, color = AuroraColors.TextSecondary, fontSize = 13.sp)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { academyVm.speakPhraseSlow(pb.word) }) {
                                    Text("Hear Slow (0.75x)", fontSize = 12.sp)
                                }
                                OutlinedButton(onClick = { academyVm.speakPhraseNormal(pb.word) }) {
                                    Text("Hear Normal (1.0x)", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            AcademySection.ROLEPLAY -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AuroraGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = AuroraColors.ElectricCyan.copy(alpha = 0.4f)
                        ) {
                            MetricChip("SHADOWING MODE", AuroraColors.ElectricCyan)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Match Professor Evelyn's exact rhythm, natural pauses, and word stress.",
                                color = AuroraColors.TextSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(Modifier.height(8.dp))
                            ui.shadowingSentences.take(2).forEach { s ->
                                Text("• \"$s\"", color = AuroraColors.TextPrimary, fontSize = 12.sp, modifier = Modifier.padding(vertical = 2.dp))
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { callVm.startCoachCall(PersonaMode.ENGLISH_PROFESSOR, SessionSubMode.SHADOWING) },
                                colors = ButtonDefaults.buttonColors(containerColor = AuroraColors.ElectricCyan, contentColor = AuroraColors.ObsidianBg)
                            ) {
                                Text("Launch Shadowing Coach", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    items(ui.roleplays) { rp ->
                        AuroraGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(rp.title, color = AuroraColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text("Setting: ${rp.setting}", color = AuroraColors.TextSecondary, fontSize = 13.sp)
                            Text("Partner: ${rp.aiRole}", color = AuroraColors.ElectricCyan, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                            Text("Your Goal: ${rp.userGoal}", color = AuroraColors.EmeraldMastery, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    callVm.startCoachCall(
                                        persona = PersonaMode.ENGLISH_PROFESSOR,
                                        subMode = SessionSubMode.ROLEPLAY,
                                        roleplay = rp
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AuroraColors.RoyalViolet)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Start Live Roleplay")
                            }
                        }
                    }
                }
            }

            AcademySection.ROADMAP -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(ui.roadmap) { stage ->
                        AuroraGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MetricChip("STAGE ${stage.stageNumber} • ${stage.level}", AuroraColors.RoyalViolet)
                                MetricChip("Target ${stage.targetScore}%", AuroraColors.EmeraldMastery)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(stage.title, color = AuroraColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(stage.description, color = AuroraColors.TextSecondary, fontSize = 13.sp)
                            Spacer(Modifier.height(8.dp))
                            stage.focusSkills.forEach { skill ->
                                Text("✓ $skill", color = AuroraColors.ElectricCyan, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

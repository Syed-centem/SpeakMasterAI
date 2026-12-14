package com.speakmaster.ai.presentation.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun EnglishAcademyScreen(
    academyVm: AcademyViewModel,
    callVm: CallViewModel,
    isWide: Boolean,
    bottomNavReserve: Dp
) {
    val ui by academyVm.uiState.collectAsState()
    var activeSection by remember { mutableStateOf(AcademySection.PHRASES) }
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
                            "English Fluency Academy",
                            color = AuroraColors.TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${ui.totalPhrasesCount} Phrases Loaded • ${ui.masteredCount} Mastered",
                            color = AuroraColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + bottomNavReserve + 96.dp,
                start = if (isWide) 28.dp else 16.dp,
                end = if (isWide) 28.dp else 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            stickyHeader(key = "academy_sticky_controls") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AuroraColors.ObsidianBg.copy(alpha = 0.94f))
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(AcademySection.entries) { sec ->
                            FilterChip(
                                selected = activeSection == sec,
                                onClick = { activeSection = sec },
                                label = { Text(sec.title, fontSize = 12.sp, maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    // Mastery Progress Meter
                    val pct = if (ui.totalPhrasesCount > 0) (ui.masteredCount.toFloat() / ui.totalPhrasesCount).coerceIn(0f, 1f) else 0f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(AuroraColors.BorderSubtle)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(pct.coerceAtLeast(0.03f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        listOf(AuroraColors.ElectricCyan, AuroraColors.EmeraldMastery)
                                    )
                                )
                        )
                    }

                    if (activeSection == AcademySection.PHRASES) {
                        OutlinedTextField(
                            value = ui.searchQuery,
                            onValueChange = { academyVm.updateSearch(it) },
                            placeholder = { Text("Search 569 phrases, connectors, idioms...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp)
                        )
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = ui.selectedCategory == null,
                                    onClick = { academyVm.selectCategory(null) },
                                    label = { Text("All Categories", fontSize = 12.sp, maxLines = 1, softWrap = false) }
                                )
                            }
                            items(PhraseCategory.entries) { cat ->
                                FilterChip(
                                    selected = ui.selectedCategory == cat,
                                    onClick = { academyVm.selectCategory(cat) },
                                    label = { Text(cat.title, fontSize = 12.sp, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }
                }
            }

            when (activeSection) {
                AcademySection.PHRASES -> {
                    items(ui.phrases, key = { "phrase_${it.id}" }) { item ->
                        AuroraGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MetricChip(item.category.title, AuroraColors.ElectricCyan)
                                IconButton(
                                    onClick = { academyVm.toggleMastered(item) },
                                    modifier = Modifier.size(48.dp)
                                ) {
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
                                OutlinedButton(
                                    onClick = { academyVm.speakPhraseSlow(item.exampleSentence) },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text("0.75x Slow", fontSize = 11.sp, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = { academyVm.speakPhraseNormal(item.exampleSentence) },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text("1.0x Normal", fontSize = 11.sp, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }

                AcademySection.PRONUNCIATION -> {
                    ui.pronunciationResultText?.let { feedback ->
                        item(key = "pron_result") {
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
                        }
                    }

                    items(ui.pronunciationWords, key = { "pron_${it.word}" }) { pb ->
                        AuroraGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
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
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(pb.stressTip, color = AuroraColors.TextSecondary, fontSize = 13.sp)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { academyVm.speakPhraseSlow(pb.word) }) {
                                    Text("Hear Slow (0.75x)", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(onClick = { academyVm.speakPhraseNormal(pb.word) }) {
                                    Text("Hear Normal (1.0x)", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }

                AcademySection.ROLEPLAY -> {
                    item(key = "shadowing_hero") {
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

                    items(ui.roleplays, key = { "rp_${it.id}" }) { rp ->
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

                AcademySection.ROADMAP -> {
                    items(ui.roadmap, key = { "stage_${it.stageNumber}" }) { stage ->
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

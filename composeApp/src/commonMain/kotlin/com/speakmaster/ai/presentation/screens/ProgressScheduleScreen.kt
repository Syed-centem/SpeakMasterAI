package com.speakmaster.ai.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speakmaster.ai.data.scheduler.NextCallCalculator
import com.speakmaster.ai.domain.model.CallSchedule
import com.speakmaster.ai.domain.model.PersonaMode
import com.speakmaster.ai.presentation.components.AuroraGlassCard
import com.speakmaster.ai.presentation.components.MetricChip
import com.speakmaster.ai.presentation.state.ProgressScheduleViewModel
import com.speakmaster.ai.presentation.theme.AuroraColors

@Composable
fun ProgressScheduleScreen(
    vm: ProgressScheduleViewModel,
    isWide: Boolean,
    isDesktop: Boolean
) {
    val ui by vm.uiState.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<CallSchedule?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isWide) 28.dp else 16.dp),
        contentPadding = PaddingValues(vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Progress Analytics & Exact-Time Call Scheduler",
                color = AuroraColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Analytics Overview Card
        item {
            AuroraGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Fluency & Accuracy Metrics", color = AuroraColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                ProgressBarRow("Overall Fluency Score", ui.profile.fluencyScore, AuroraColors.ElectricCyan)
                Spacer(Modifier.height(8.dp))
                ProgressBarRow("Pronunciation Clarity", ui.profile.pronunciationScore, AuroraColors.EmeraldMastery)
                Spacer(Modifier.height(8.dp))
                ProgressBarRow("Grammar Accuracy", ui.profile.grammarAccuracy, AuroraColors.RoyalViolet)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricChip("Sessions: ${ui.profile.totalSessions}", AuroraColors.ElectricCyan)
                    MetricChip("Streak: ${ui.profile.streakDays}d", AuroraColors.EmeraldMastery)
                    MetricChip("Fillers Tracked: ${ui.totalFillersAllTime}", AuroraColors.AmberFiller)
                }
            }
        }

        // Exact Alarm / Startup Hook Banner
        if (!ui.canExactAlarm || isDesktop) {
            item {
                AuroraGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = AuroraColors.AmberFiller.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isDesktop) "Windows System Tray & Startup Persistence" else "Exact Alarm Permission Required",
                                color = AuroraColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isDesktop) {
                                    "Closing the window keeps SpeakMaster AI running in your Windows System Tray for exact-time calls. Optionally register logon auto-start."
                                } else {
                                    "Grant Exact Alarm permission so scheduled AI calls ring at the exact second even in Doze mode."
                                },
                                color = AuroraColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Button(onClick = { vm.requestExactAlarmPermission() }) {
                            Text(if (isDesktop) "Enable Auto-Start" else "Grant Permission", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Scheduler Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text("Automatic Scheduled Calls", color = AuroraColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("App rings & launches AI Coach automatically at your exact routine time", color = AuroraColors.TextSecondary, fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        editingSchedule = null
                        showCreateDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AuroraColors.ElectricCyan, contentColor = AuroraColors.ObsidianBg),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.AddAlarm, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Routine", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                }
            }
        }

        items(ui.schedules, key = { it.id }) { sched ->
            AuroraGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (sched.enabled) AuroraColors.ElectricCyan.copy(alpha = 0.35f) else AuroraColors.BorderSubtle
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            NextCallCalculator.formatTime12h(sched.hour, sched.minute),
                            color = AuroraColors.ElectricCyan,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(sched.title, color = AuroraColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${sched.personaMode.displayName} • ${sched.durationMinutes} min • " +
                                if (sched.autoAnswer) "Auto-Answer Hands-Free" else "Ring & Swipe",
                            color = AuroraColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = sched.enabled,
                        onCheckedChange = { vm.toggleScheduleEnabled(sched) }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { vm.triggerTestCall(sched) }) {
                        Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Test Ring Now", fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = {
                        editingSchedule = sched
                        showCreateDialog = true
                    }) {
                        Text("Edit", fontSize = 11.sp)
                    }
                    TextButton(onClick = { vm.deleteSchedule(sched.id) }) {
                        Text("Delete", color = AuroraColors.CoralFix, fontSize = 11.sp)
                    }
                }
            }
        }

        // Mistake Review Notebook
        item {
            Text("Mistake Review Notebook", color = AuroraColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        if (ui.mistakes.isEmpty()) {
            item {
                AuroraGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No logged mistakes yet. Start a Live Voice Call—every grammar fix and filler-word coaching note will appear here automatically for review.",
                        color = AuroraColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            items(ui.mistakes.take(25), key = { it.id }) { m ->
                AuroraGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MetricChip(m.category, AuroraColors.CoralFix)
                        Checkbox(checked = m.reviewed, onCheckedChange = { vm.toggleMistakeReviewed(m) })
                    }
                    Text("You said: \"${m.userUtterance}\"", color = AuroraColors.CoralFix, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("Natural: \"${m.correctedSentence}\"", color = AuroraColors.EmeraldMastery, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    if (m.grammarRule.isNotBlank()) {
                        Text(m.grammarRule, color = AuroraColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        ScheduleEditorDialog(
            initial = editingSchedule,
            onDismiss = { showCreateDialog = false },
            onSave = { saved ->
                vm.saveSchedule(saved)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun ProgressBarRow(label: String, value: Float, color: Color) {
    val pct = (value / 100f).coerceIn(0f, 1f)
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = AuroraColors.TextSecondary, fontSize = 13.sp)
            Text("${value.toInt()}%", color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(AuroraColors.BorderSubtle)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

@Composable
private fun ScheduleEditorDialog(
    initial: CallSchedule?,
    onDismiss: () -> Unit,
    onSave: (CallSchedule) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "Evening English Fluency Call") }
    var hourText by remember { mutableStateOf((initial?.hour ?: 20).toString()) }
    var minuteText by remember { mutableStateOf((initial?.minute ?: 0).toString().padStart(2, '0')) }
    var duration by remember { mutableStateOf(initial?.durationMinutes ?: 15) }
    var persona by remember { mutableStateOf(initial?.personaMode ?: PersonaMode.ENGLISH_PROFESSOR) }
    var autoAnswer by remember { mutableStateOf(initial?.autoAnswer ?: true) }
    var daysMask by remember { mutableStateOf(initial?.daysMask ?: 127) }

    val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AuroraColors.GlassCard,
        title = { Text(if (initial == null) "New Scheduled Call" else "Edit Scheduled Call", color = AuroraColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Routine Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { hourText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Hour (0–23)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { minuteText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Min (0–59)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Days of Week", color = AuroraColors.TextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    dayLabels.forEachIndexed { idx, lbl ->
                        val active = (daysMask and (1 shl idx)) != 0
                        FilterChip(
                            selected = active,
                            onClick = { daysMask = daysMask xor (1 shl idx) },
                            label = { Text(lbl, fontSize = 11.sp) }
                        )
                    }
                }

                Text("Duration: $duration min", color = AuroraColors.TextSecondary, fontSize = 12.sp)
                Slider(
                    value = duration.toFloat(),
                    onValueChange = { duration = it.toInt().coerceIn(5, 45) },
                    valueRange = 5f..45f
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = persona == PersonaMode.ENGLISH_PROFESSOR,
                        onClick = { persona = PersonaMode.ENGLISH_PROFESSOR },
                        label = { Text("English Coach", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = persona == PersonaMode.TECH_INTERVIEWER,
                        onClick = { persona = PersonaMode.TECH_INTERVIEWER },
                        label = { Text("Java/SDE Interviewer", fontSize = 12.sp) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-Answer Hands-Free", color = AuroraColors.TextPrimary, fontSize = 13.sp)
                    Switch(checked = autoAnswer, onCheckedChange = { autoAnswer = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val h = (hourText.toIntOrNull() ?: 8).coerceIn(0, 23)
                val m = (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59)
                onSave(
                    CallSchedule(
                        id = initial?.id ?: 0L,
                        title = title.ifBlank { "Scheduled Coaching" },
                        hour = h,
                        minute = m,
                        daysMask = if (daysMask == 0) 127 else daysMask,
                        durationMinutes = duration,
                        personaMode = persona,
                        autoAnswer = autoAnswer,
                        enabled = true
                    )
                )
            }) {
                Text("Save Routine")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

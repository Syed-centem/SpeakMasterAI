package com.speakmaster.ai.presentation.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speakmaster.ai.presentation.components.AuroraGlassCard
import com.speakmaster.ai.presentation.components.MetricChip
import com.speakmaster.ai.presentation.state.ApiSetupViewModel
import com.speakmaster.ai.presentation.theme.AuroraColors

@Composable
fun ApiSetupScreen(
    vm: ApiSetupViewModel,
    onClose: () -> Unit
) {
    val ui by vm.uiState.collectAsState()

    var geminiKey by remember(ui.config.geminiApiKey) { mutableStateOf(ui.config.geminiApiKey) }
    var deepgramKey by remember(ui.config.deepgramApiKey) { mutableStateOf(ui.config.deepgramApiKey) }
    var elevenKey by remember(ui.config.elevenLabsApiKey) { mutableStateOf(ui.config.elevenLabsApiKey) }
    var elevenVoice by remember(ui.config.elevenLabsVoiceId) { mutableStateOf(ui.config.elevenLabsVoiceId) }
    var geminiVoice by remember(ui.config.geminiVoiceName) { mutableStateOf(ui.config.geminiVoiceName) }
    var preferAura by remember(ui.config.preferDeepgramAuraTts) { mutableStateOf(ui.config.preferDeepgramAuraTts) }

    var userName by remember(ui.profile.userName) { mutableStateOf(ui.profile.userName) }
    var englishLevel by remember(ui.profile.englishLevel) { mutableStateOf(ui.profile.englishLevel) }
    var targetRole by remember(ui.profile.targetRole) { mutableStateOf(ui.profile.targetRole) }
    var revealKeys by remember { mutableStateOf(false) }

    val voices = listOf("Aoede", "Puck", "Charon", "Kore", "Fenrir")
    val levels = listOf("Beginner", "Intermediate", "Upper-Intermediate", "Advanced")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("API Setup & Voice Connection Test", color = AuroraColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Keys are encrypted locally (EncryptedSharedPreferences / AES-256-GCM)", color = AuroraColors.TextSecondary, fontSize = 12.sp)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = AuroraColors.TextPrimary)
                }
            }
        }

        item {
            AuroraGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Learner Profile", color = AuroraColors.ElectricCyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it },
                    label = { Text("Your Name (AI Teacher greets you by name)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = targetRole,
                    onValueChange = { targetRole = it },
                    label = { Text("Target Interview Role") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text("English Level", color = AuroraColors.TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    levels.forEach { lvl ->
                        FilterChip(
                            selected = englishLevel == lvl,
                            onClick = { englishLevel = lvl },
                            label = { Text(lvl, fontSize = 11.sp, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }
        }

        item {
            AuroraGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("BYOK Voice Pipeline Keys", color = AuroraColors.RoyalViolet, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { revealKeys = !revealKeys }) {
                        Text(if (revealKeys) "Hide Keys" else "Reveal Keys", fontSize = 12.sp)
                    }
                }
                val vis = if (revealKeys) VisualTransformation.None else PasswordVisualTransformation()

                OutlinedTextField(
                    value = geminiKey,
                    onValueChange = { geminiKey = it },
                    label = { Text("Gemini API Key (Required for Live 2.5 Flash & Analysis)") },
                    visualTransformation = vis,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = deepgramKey,
                    onValueChange = { deepgramKey = it },
                    label = { Text("Deepgram API Key (Optional: Nova-3 Phoneme/Confidence + Aura TTS)") },
                    visualTransformation = vis,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = elevenKey,
                    onValueChange = { elevenKey = it },
                    label = { Text("ElevenLabs API Key (Optional: Ultra-Natural Human TTS)") },
                    visualTransformation = vis,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = elevenVoice,
                    onValueChange = { elevenVoice = it },
                    label = { Text("ElevenLabs Voice ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))
                Text("Gemini Live Prebuilt Voice", color = AuroraColors.TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    voices.forEach { v ->
                        FilterChip(
                            selected = geminiVoice == v,
                            onClick = { geminiVoice = v },
                            label = { Text(v, fontSize = 11.sp, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Prefer Deepgram Aura over ElevenLabs for Fallback TTS", color = AuroraColors.TextSecondary, fontSize = 12.sp)
                    Switch(checked = preferAura, onCheckedChange = { preferAura = it })
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            vm.saveKeysAndProfile(
                                ui.config.copy(
                                    geminiApiKey = geminiKey,
                                    deepgramApiKey = deepgramKey,
                                    elevenLabsApiKey = elevenKey,
                                    elevenLabsVoiceId = elevenVoice,
                                    geminiVoiceName = geminiVoice,
                                    preferDeepgramAuraTts = preferAura
                                ),
                                userName = userName,
                                englishLevel = englishLevel,
                                targetRole = targetRole
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraColors.ElectricCyan, contentColor = AuroraColors.ObsidianBg),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Encrypted", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            vm.testConnections(
                                ui.config.copy(
                                    geminiApiKey = geminiKey,
                                    deepgramApiKey = deepgramKey,
                                    elevenLabsApiKey = elevenKey,
                                    elevenLabsVoiceId = elevenVoice,
                                    geminiVoiceName = geminiVoice,
                                    preferDeepgramAuraTts = preferAura
                                )
                            )
                        },
                        enabled = !ui.isTesting,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (ui.isTesting) "Testing Pipelines..." else "Test Live Connections")
                    }
                }

                ui.savedBanner?.let { banner ->
                    Spacer(Modifier.height(8.dp))
                    Text(banner, color = AuroraColors.EmeraldMastery, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                ui.testResult?.let { res ->
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MetricChip(
                            if (res.geminiLiveOk) "Live WS OK" else "Live WS Fail",
                            if (res.geminiLiveOk) AuroraColors.EmeraldMastery else AuroraColors.AmberFiller
                        )
                        MetricChip(
                            if (res.geminiRestOk) "Gemini 2.5 OK" else "Gemini Fail",
                            if (res.geminiRestOk) AuroraColors.EmeraldMastery else AuroraColors.CoralFix
                        )
                        if (deepgramKey.isNotBlank()) {
                            MetricChip(
                                if (res.deepgramOk) "Deepgram OK" else "Deepgram Fail",
                                if (res.deepgramOk) AuroraColors.EmeraldMastery else AuroraColors.CoralFix
                            )
                        }
                        if (elevenKey.isNotBlank()) {
                            MetricChip(
                                if (res.elevenLabsOk) "ElevenLabs OK" else "ElevenLabs Fail",
                                if (res.elevenLabsOk) AuroraColors.EmeraldMastery else AuroraColors.CoralFix
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(res.message, color = AuroraColors.TextSecondary, fontSize = 12.sp)
                }
            }
        }
    }
}

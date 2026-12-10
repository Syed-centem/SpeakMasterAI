package com.speakmaster.ai.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speakmaster.ai.data.scheduler.CallScheduler
import com.speakmaster.ai.presentation.screens.*
import com.speakmaster.ai.presentation.state.*
import com.speakmaster.ai.presentation.theme.AuroraColors
import com.speakmaster.ai.presentation.theme.MidnightAuroraTheme
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeakMasterApp(isDesktop: Boolean = false) {
    val nav: AppNavigationState = koinInject()
    val studioVm: StudioViewModel = koinInject()
    val callVm: CallViewModel = koinInject()
    val academyVm: AcademyViewModel = koinInject()
    val interviewVm: InterviewViewModel = koinInject()
    val progressVm: ProgressScheduleViewModel = koinInject()
    val apiVm: ApiSetupViewModel = koinInject()
    val callScheduler: CallScheduler = koinInject()

    val selectedTab by nav.selectedTab.collectAsState()
    val showApiSetup by nav.showApiSetup.collectAsState()
    val incomingPayload by callScheduler.activeIncomingCall.collectAsState()
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(incomingPayload) {
        if (incomingPayload != null) {
            val payload = callScheduler.consumeIncomingCall()
            if (payload != null) {
                callVm.handleIncomingPayload(payload)
            }
        }
    }

    MidnightAuroraTheme {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(AuroraColors.ObsidianBg)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(AuroraColors.ElectricCyan.copy(alpha = 0.11f), Color.Transparent),
                            center = Offset(size.width * 0.15f, size.height * 0.08f),
                            radius = size.minDimension * 0.85f
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.08f),
                        radius = size.minDimension * 0.85f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(AuroraColors.RoyalViolet.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.22f),
                            radius = size.minDimension * 0.9f
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.22f),
                        radius = size.minDimension * 0.9f
                    )
                }
        ) {
            val isWide = maxWidth >= 600.dp

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    NavigationRail(
                        containerColor = AuroraColors.GlassCard.copy(alpha = 0.94f),
                        contentColor = AuroraColors.TextPrimary,
                        header = {
                            Column(
                                modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("SM", color = AuroraColors.ElectricCyan, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                Text("AI", color = AuroraColors.RoyalViolet, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    ) {
                        AppTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    nav.navigateTo(tab)
                                },
                                icon = { Icon(tabIcon(tab), contentDescription = tab.label) },
                                label = { Text(tab.label, fontSize = 11.sp) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = AuroraColors.ElectricCyan,
                                    selectedTextColor = AuroraColors.ElectricCyan,
                                    indicatorColor = AuroraColors.ElectricCyan.copy(alpha = 0.16f),
                                    unselectedIconColor = AuroraColors.TextSecondary,
                                    unselectedTextColor = AuroraColors.TextSecondary
                                )
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = { nav.openApiSetup() },
                            modifier = Modifier.padding(bottom = 16.dp).size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "API Setup", tint = AuroraColors.TextSecondary)
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        AnimatedTabBody(
                            selectedTab = selectedTab,
                            isWide = true,
                            isDesktop = isDesktop,
                            bottomNavReserve = 0.dp,
                            studioVm = studioVm,
                            callVm = callVm,
                            academyVm = academyVm,
                            interviewVm = interviewVm,
                            progressVm = progressVm,
                            apiVm = apiVm,
                            nav = nav
                        )
                    }
                }
            } else {
                // Mobile-First Layout: Edge-to-Edge Content + Floating Glass 5-Tab Bottom Bar
                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedTabBody(
                        selectedTab = selectedTab,
                        isWide = false,
                        isDesktop = isDesktop,
                        bottomNavReserve = 84.dp,
                        studioVm = studioVm,
                        callVm = callVm,
                        academyVm = academyVm,
                        interviewVm = interviewVm,
                        progressVm = progressVm,
                        apiVm = apiVm,
                        nav = nav
                    )

                    FloatingGlassBottomNavBar(
                        selectedTab = selectedTab,
                        onSelectTab = { tab ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            nav.navigateTo(tab)
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            if (showApiSetup) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { nav.closeApiSetup() },
                    sheetState = sheetState,
                    containerColor = Color(0xFF0B101D),
                    scrimColor = Color.Black.copy(alpha = 0.78f)
                ) {
                    Surface(
                        color = Color(0xFF0B101D),
                        modifier = Modifier.fillMaxHeight(0.92f)
                    ) {
                        ApiSetupScreen(
                            vm = apiVm,
                            onClose = { nav.closeApiSetup() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedTabBody(
    selectedTab: AppTab,
    isWide: Boolean,
    isDesktop: Boolean,
    bottomNavReserve: Dp,
    studioVm: StudioViewModel,
    callVm: CallViewModel,
    academyVm: AcademyViewModel,
    interviewVm: InterviewViewModel,
    progressVm: ProgressScheduleViewModel,
    apiVm: ApiSetupViewModel,
    nav: AppNavigationState
) {
    AnimatedContent(
        targetState = selectedTab,
        transitionSpec = {
            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
        },
        label = "tab_transition"
    ) { tab ->
        when (tab) {
            AppTab.LIVE_STUDIO -> LiveStudioScreen(studioVm, callVm, apiVm, nav, isWide, bottomNavReserve)
            AppTab.CALL_SCREEN -> CallScreen(callVm, apiVm, nav, isWide, bottomNavReserve)
            AppTab.ENGLISH_ACADEMY -> EnglishAcademyScreen(academyVm, callVm, isWide, bottomNavReserve)
            AppTab.TECH_INTERVIEW -> TechInterviewScreen(interviewVm, callVm, isWide, bottomNavReserve)
            AppTab.PROGRESS_SCHEDULE -> ProgressScheduleScreen(progressVm, nav, isWide, isDesktop, bottomNavReserve)
        }
    }
}

@Composable
private fun FloatingGlassBottomNavBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val navBorder = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = 0.18f),
            AuroraColors.ElectricCyan.copy(alpha = 0.28f),
            AuroraColors.RoyalViolet.copy(alpha = 0.18f)
        )
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(Color(0xFF0C1220).copy(alpha = 0.94f))
            .border(1.dp, navBorder, RoundedCornerShape(30.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            Column(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 52.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        if (selected) {
                            Brush.verticalGradient(
                                listOf(
                                    AuroraColors.ElectricCyan.copy(alpha = 0.20f),
                                    AuroraColors.RoyalViolet.copy(alpha = 0.10f)
                                )
                            )
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = tabIcon(tab),
                    contentDescription = tab.label,
                    tint = if (selected) AuroraColors.ElectricCyan else AuroraColors.TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = tab.label,
                    color = if (selected) AuroraColors.ElectricCyan else AuroraColors.TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

private fun tabIcon(tab: AppTab): ImageVector = when (tab) {
    AppTab.LIVE_STUDIO -> Icons.Rounded.Home
    AppTab.CALL_SCREEN -> Icons.Rounded.GraphicEq
    AppTab.ENGLISH_ACADEMY -> Icons.Rounded.School
    AppTab.TECH_INTERVIEW -> Icons.Rounded.Code
    AppTab.PROGRESS_SCHEDULE -> Icons.Rounded.Alarm
}

package com.speakmaster.ai.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speakmaster.ai.data.scheduler.CallScheduler
import com.speakmaster.ai.presentation.screens.*
import com.speakmaster.ai.presentation.state.*
import com.speakmaster.ai.presentation.theme.AuroraColors
import com.speakmaster.ai.presentation.theme.MidnightAuroraTheme
import org.koin.compose.koinInject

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
                .background(
                    Brush.verticalGradient(
                        listOf(AuroraColors.ObsidianBg, AuroraColors.ObsidianBg)
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val isWide = maxWidth >= 820.dp

            if (showApiSetup) {
                ApiSetupScreen(
                    vm = apiVm,
                    onClose = { nav.closeApiSetup() }
                )
            } else if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = AuroraColors.GlassCard,
                        contentColor = AuroraColors.TextPrimary,
                        header = {
                            Column(
                                modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "SM",
                                    color = AuroraColors.ElectricCyan,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text("AI", color = AuroraColors.RoyalViolet, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    ) {
                        AppTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = { nav.navigateTo(tab) },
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
                            modifier = Modifier.padding(bottom = 16.dp)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "API Setup", tint = AuroraColors.TextSecondary)
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        TabContent(
                            selectedTab = selectedTab,
                            isWide = true,
                            isDesktop = isDesktop,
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
                Scaffold(
                    containerColor = AuroraColors.ObsidianBg,
                    bottomBar = {
                        NavigationBar(
                            containerColor = AuroraColors.GlassCard,
                            contentColor = AuroraColors.TextPrimary
                        ) {
                            AppTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = selectedTab == tab,
                                    onClick = { nav.navigateTo(tab) },
                                    icon = { Icon(tabIcon(tab), contentDescription = tab.label) },
                                    label = { Text(tab.label, fontSize = 10.sp) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AuroraColors.ElectricCyan,
                                        selectedTextColor = AuroraColors.ElectricCyan,
                                        indicatorColor = AuroraColors.ElectricCyan.copy(alpha = 0.16f),
                                        unselectedIconColor = AuroraColors.TextSecondary,
                                        unselectedTextColor = AuroraColors.TextSecondary
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        TabContent(
                            selectedTab = selectedTab,
                            isWide = false,
                            isDesktop = isDesktop,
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
            }
        }
    }
}

@Composable
private fun TabContent(
    selectedTab: AppTab,
    isWide: Boolean,
    isDesktop: Boolean,
    studioVm: StudioViewModel,
    callVm: CallViewModel,
    academyVm: AcademyViewModel,
    interviewVm: InterviewViewModel,
    progressVm: ProgressScheduleViewModel,
    apiVm: ApiSetupViewModel,
    nav: AppNavigationState
) {
    when (selectedTab) {
        AppTab.LIVE_STUDIO -> LiveStudioScreen(studioVm, callVm, apiVm, nav, isWide)
        AppTab.CALL_SCREEN -> CallScreen(callVm, apiVm, nav, isWide)
        AppTab.ENGLISH_ACADEMY -> EnglishAcademyScreen(academyVm, callVm, isWide)
        AppTab.TECH_INTERVIEW -> TechInterviewScreen(interviewVm, callVm, isWide)
        AppTab.PROGRESS_SCHEDULE -> ProgressScheduleScreen(progressVm, isWide, isDesktop)
    }
}

private fun tabIcon(tab: AppTab): ImageVector = when (tab) {
    AppTab.LIVE_STUDIO -> Icons.Rounded.Home
    AppTab.CALL_SCREEN -> Icons.Rounded.GraphicEq
    AppTab.ENGLISH_ACADEMY -> Icons.Rounded.School
    AppTab.TECH_INTERVIEW -> Icons.Rounded.Code
    AppTab.PROGRESS_SCHEDULE -> Icons.Rounded.Alarm
}

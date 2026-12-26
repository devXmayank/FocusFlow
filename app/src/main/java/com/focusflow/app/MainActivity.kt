package com.focusflow.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focusflow.app.data.FocusRepository
import com.focusflow.app.ui.components.AmbientBackground
import com.focusflow.app.ui.components.NoriMascot
import com.focusflow.app.ui.screens.BlockerScreen
import com.focusflow.app.ui.screens.FocusScreen
import com.focusflow.app.ui.screens.GroupsAndSettingsScreen
import com.focusflow.app.ui.screens.InsightsScreen
import com.focusflow.app.ui.screens.ScheduleScreen
import com.focusflow.app.ui.screens.YouTubeStudyScreen
import com.focusflow.app.ui.theme.FocusFlowTheme
import com.focusflow.app.ui.theme.LocalFocusPalette

enum class NavTab(val label: String, val icon: ImageVector) {
    FOCUS("Focus", Icons.Rounded.Timer),
    BLOCKER("Blocker", Icons.Rounded.Shield),
    YOUTUBE("Study YT", Icons.Rounded.OndemandVideo),
    SCHEDULE("Schedule", Icons.Rounded.CalendarMonth),
    INSIGHTS("Insights", Icons.Rounded.BarChart),
    SETTINGS("More", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FocusRepository.init(this)
        enableEdgeToEdge()

        setContent {
            val state by FocusRepository.state.collectAsState()
            FocusFlowTheme(state.themeId) {
                val notifLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) {}
                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                FocusFlowRoot(state)
            }
        }
    }
}

@Composable
private fun FocusFlowRoot(state: com.focusflow.app.data.AppDataState) {
    val palette = LocalFocusPalette.current
    val config = LocalConfiguration.current
    val isTablet = config.screenWidthDp >= 600

    var currentTab by rememberSaveable { mutableStateOf(NavTab.FOCUS) }
    var zenMode by rememberSaveable { mutableStateOf(false) }

    AmbientBackground(animate = state.activeTimer.isRunning || zenMode) {
        if (zenMode) {
            Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                FocusScreen(
                    state = state,
                    onOpenPermissions = {
                        zenMode = false
                        currentTab = NavTab.SETTINGS
                    },
                    onOpenYouTubeStudy = {
                        zenMode = false
                        currentTab = NavTab.YOUTUBE
                    },
                    zenMode = true,
                    onToggleZenMode = { zenMode = false }
                )
            }
        } else if (isTablet) {
            Row(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = palette.surface.copy(alpha = 0.72f),
                    header = {
                        Column(
                            modifier = Modifier.padding(top = 12.dp, bottom = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            NoriMascot(size = 42.dp, moodStrict = FocusRepository.isStrictLocked(state))
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "FocusFlow",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.accent
                            )
                        }
                    }
                ) {
                    Spacer(Modifier.height(6.dp))
                    NavTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(22.dp)) },
                            label = { Text(tab.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = palette.accent,
                                selectedTextColor = palette.accent,
                                indicatorColor = palette.accent.copy(alpha = 0.16f),
                                unselectedIconColor = palette.textSecondary,
                                unselectedTextColor = palette.textSecondary
                            )
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    TabContent(
                        tab = currentTab,
                        state = state,
                        onOpenPermissions = { currentTab = NavTab.SETTINGS },
                        onOpenYouTubeStudy = { currentTab = NavTab.YOUTUBE },
                        onEnterZen = { zenMode = true }
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                Box(modifier = Modifier.weight(1f)) {
                    TabContent(
                        tab = currentTab,
                        state = state,
                        onOpenPermissions = { currentTab = NavTab.SETTINGS },
                        onOpenYouTubeStudy = { currentTab = NavTab.YOUTUBE },
                        onEnterZen = { zenMode = true }
                    )
                }
                NavigationBar(
                    containerColor = palette.surface.copy(alpha = 0.92f),
                    contentColor = Color.Transparent
                ) {
                    NavTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = palette.accent,
                                selectedTextColor = palette.accent,
                                indicatorColor = palette.accent.copy(alpha = 0.16f),
                                unselectedIconColor = palette.textSecondary,
                                unselectedTextColor = palette.textSecondary
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabContent(
    tab: NavTab,
    state: com.focusflow.app.data.AppDataState,
    onOpenPermissions: () -> Unit,
    onOpenYouTubeStudy: () -> Unit,
    onEnterZen: () -> Unit
) {
    when (tab) {
        NavTab.FOCUS -> FocusScreen(
            state = state,
            onOpenPermissions = onOpenPermissions,
            onOpenYouTubeStudy = onOpenYouTubeStudy,
            zenMode = false,
            onToggleZenMode = onEnterZen
        )
        NavTab.BLOCKER -> BlockerScreen(state = state)
        NavTab.YOUTUBE -> YouTubeStudyScreen(state = state)
        NavTab.SCHEDULE -> ScheduleScreen(state = state)
        NavTab.INSIGHTS -> InsightsScreen(state = state)
        NavTab.SETTINGS -> GroupsAndSettingsScreen(state = state)
    }
}

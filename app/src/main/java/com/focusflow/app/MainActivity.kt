package com.focusflow.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.rounded.EmojiEvents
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focusflow.app.data.FocusRepository
import com.focusflow.app.ui.components.AmbientBackground
import com.focusflow.app.ui.components.CypherMascot
import com.focusflow.app.ui.screens.BlockerScreen
import com.focusflow.app.ui.screens.FocusScreen
import com.focusflow.app.ui.screens.GroupsAndSettingsScreen
import com.focusflow.app.ui.screens.InsightsScreen
import com.focusflow.app.ui.screens.LeaderboardScreen
import com.focusflow.app.ui.screens.ScheduleScreen
import com.focusflow.app.ui.screens.TutorialScreen
import com.focusflow.app.ui.screens.YouTubeStudyScreen
import com.focusflow.app.ui.theme.FocusFlowTheme
import com.focusflow.app.ui.theme.LocalFocusPalette
import com.focusflow.app.util.stringsFor

enum class NavTab(val icon: ImageVector) {
    FOCUS(Icons.Rounded.Timer),
    BLOCKER(Icons.Rounded.Shield),
    YOUTUBE(Icons.Rounded.OndemandVideo),
    SCHEDULE(Icons.Rounded.CalendarMonth),
    LEADERBOARD(Icons.Rounded.EmojiEvents),
    INSIGHTS(Icons.Rounded.BarChart),
    SETTINGS(Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FocusRepository.init(this)
        enableEdgeToEdge()

        setContent {
            val state by FocusRepository.state.collectAsState()
            val isDark = state.themeId.isDark
            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                )
            }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FocusFlowRoot(state: com.focusflow.app.data.AppDataState) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val s = stringsFor(state.language)
    val config = LocalConfiguration.current
    val isTablet = config.screenWidthDp >= 600

    var showTutorial by rememberSaveable { mutableStateOf(!state.tutorialCompleted) }
    var currentTab by rememberSaveable { mutableStateOf(NavTab.FOCUS) }
    var zenMode by rememberSaveable { mutableStateOf(false) }

    val visibleTabs = remember(state.hideOwnerStatsTab) {
        if (state.hideOwnerStatsTab) NavTab.entries.filterNot { it == NavTab.INSIGHTS }
        else NavTab.entries
    }

    fun labelFor(tab: NavTab): String = when (tab) {
        NavTab.FOCUS -> s.navFocus
        NavTab.BLOCKER -> s.navBlocker
        NavTab.YOUTUBE -> s.navYouTube
        NavTab.SCHEDULE -> s.navSchedule
        NavTab.LEADERBOARD -> s.navLeaderboard
        NavTab.INSIGHTS -> s.navInsights
        NavTab.SETTINGS -> s.navSettings
    }

    AmbientBackground(animate = state.activeTimer.isRunning || zenMode || showTutorial) {
        if (showTutorial) {
            Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                TutorialScreen(state = state, onFinish = { showTutorial = false })
            }
        } else if (zenMode) {
            Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                FocusScreen(
                    state = state,
                    onOpenPermissions = { zenMode = false; currentTab = NavTab.SETTINGS },
                    onOpenYouTubeStudy = { zenMode = false; currentTab = NavTab.YOUTUBE },
                    zenMode = true,
                    onToggleZenMode = { zenMode = false }
                )
            }
        } else if (isTablet) {
            Row(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = palette.surface.copy(alpha = 0.85f),
                    header = {
                        Column(
                            modifier = Modifier
                                .padding(top = 12.dp, bottom = 10.dp)
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = {
                                        currentTab = NavTab.INSIGHTS
                                        Toast.makeText(context, "Owner Stats opened", Toast.LENGTH_SHORT).show()
                                    }
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CypherMascot(size = 42.dp, moodStrict = FocusRepository.isStrictLocked(state))
                            Spacer(Modifier.height(4.dp))
                            Text("FocusFlow", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.accent)
                        }
                    }
                ) {
                    visibleTabs.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = labelFor(tab), modifier = Modifier.size(21.dp)) },
                            label = { Text(labelFor(tab), fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1) },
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
                        onEnterZen = { zenMode = true },
                        onReplayTutorial = { showTutorial = true }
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
                        onEnterZen = { zenMode = true },
                        onReplayTutorial = { showTutorial = true }
                    )
                }
                val phoneTabs = listOf(NavTab.FOCUS, NavTab.BLOCKER, NavTab.YOUTUBE, NavTab.LEADERBOARD, NavTab.SETTINGS)
                NavigationBar(containerColor = palette.surface.copy(alpha = 0.94f), contentColor = Color.Transparent) {
                    phoneTabs.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = labelFor(tab)) },
                            label = { Text(labelFor(tab), maxLines = 1) },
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
    onEnterZen: () -> Unit,
    onReplayTutorial: () -> Unit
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
        NavTab.LEADERBOARD -> LeaderboardScreen(state = state)
        NavTab.INSIGHTS -> InsightsScreen(state = state)
        NavTab.SETTINGS -> GroupsAndSettingsScreen(state = state, onReplayTutorial = onReplayTutorial)
    }
}

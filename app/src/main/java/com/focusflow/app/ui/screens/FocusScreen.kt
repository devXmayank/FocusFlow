package com.focusflow.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focusflow.app.data.AppDataState
import com.focusflow.app.data.FocusRepository
import com.focusflow.app.data.PomodoroPhase
import com.focusflow.app.data.SoundTrackId
import com.focusflow.app.data.StudyTag
import com.focusflow.app.data.TimerMode
import com.focusflow.app.service.FocusAudioEngine
import com.focusflow.app.service.FocusTimerService
import com.focusflow.app.ui.components.CircularProgressTimer
import com.focusflow.app.ui.components.GlassCard
import com.focusflow.app.ui.components.NoriMascot
import com.focusflow.app.ui.components.StatusPill
import com.focusflow.app.ui.theme.LocalFocusPalette
import com.focusflow.app.util.PermissionHelper
import com.focusflow.app.util.UsageStatsHelper
import java.util.UUID

@Composable
fun FocusScreen(
    state: AppDataState,
    onOpenPermissions: () -> Unit,
    onOpenYouTubeStudy: () -> Unit,
    zenMode: Boolean,
    onToggleZenMode: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val timer = state.activeTimer
    val strictLocked = FocusRepository.isStrictLocked(state)
    val todayMin = FocusRepository.focusMinutesForDate(state.sessions, FocusRepository.todayKey())
    val streak = FocusRepository.calculateStreak(state.sessions, state.streakMinMinutes)
    val activeSchedule = FocusRepository.activeScheduleNow(state)
    val accessibilityOk = remember(state.activeTimer.isRunning) { PermissionHelper.isAccessibilityEnabled(context) }

    var selectedDurationMin by remember { mutableIntStateOf((timer.plannedDurationSeconds / 60).coerceIn(5, 180)) }
    var showAddTagDialog by remember { mutableStateOf(false) }

    val startAction = {
        val chosenMode = timer.mode
        val durationSec = when (chosenMode) {
            TimerMode.FOCUS -> selectedDurationMin * 60
            TimerMode.POMODORO -> state.pomodoro.focusMinutes * 60
            TimerMode.STOPWATCH -> 0
        }
        val now = System.currentTimeMillis()
        FocusRepository.update { st ->
            st.copy(
                activeTimer = st.activeTimer.copy(
                    isRunning = true,
                    isPaused = false,
                    phase = PomodoroPhase.FOCUS,
                    currentRound = 1,
                    totalRounds = st.pomodoro.roundsBeforeLongBreak,
                    plannedDurationSeconds = durationSec,
                    remainingSeconds = durationSec,
                    elapsedSeconds = 0,
                    sessionStartedAtMillis = now,
                    endsAtMillis = if (chosenMode != TimerMode.STOPWATCH) now + durationSec * 1000L else 0L
                )
            )
        }
        FocusTimerService.start(context)
    }

    if (zenMode) {
        ZenFocusOverlay(
            state = state,
            onExitZen = onToggleZenMode,
            onStart = startAction,
            strictLocked = strictLocked
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        val isWide = maxWidth >= 820.dp

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Left Pane: Hero Timer & Session Controls
                Column(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TopSummaryBar(
                        userName = state.userName,
                        todayMin = todayMin,
                        goalMin = state.dailyGoalMinutes,
                        streak = streak,
                        blockedToday = state.blockedCountToday,
                        activeScheduleTitle = activeSchedule?.title,
                        onZenClick = onToggleZenMode
                    )
                    if (!accessibilityOk && !state.onboardingDismissed) {
                        PermissionBanner(onSetupClick = onOpenPermissions)
                    }
                    TimerHeroCard(
                        state = state,
                        selectedDurationMin = selectedDurationMin,
                        onDurationChange = { selectedDurationMin = it },
                        strictLocked = strictLocked,
                        onStart = startAction,
                        onPause = { FocusTimerService.pause(context) },
                        onResume = { FocusTimerService.resume(context) },
                        onStop = { FocusTimerService.stop(context) },
                        onAddTag = { showAddTagDialog = true }
                    )
                }

                // Right Pane: Session Shield + Sound Mixer + Nori Companion
                Column(
                    modifier = Modifier
                        .weight(0.85f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CompanionCard(
                        streak = streak,
                        todayMin = todayMin,
                        goalMin = state.dailyGoalMinutes,
                        isRunning = timer.isRunning,
                        strictMode = timer.strictMode,
                        blockedCount = state.blockedCountToday
                    )
                    ShieldControlsCard(
                        state = state,
                        strictLocked = strictLocked,
                        onOpenYouTubeStudy = onOpenYouTubeStudy
                    )
                    FocusAudioQuickCard(state = state)
                }
            }
        } else {
            // Single column for portrait tablet / phones
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TopSummaryBar(
                    userName = state.userName,
                    todayMin = todayMin,
                    goalMin = state.dailyGoalMinutes,
                    streak = streak,
                    blockedToday = state.blockedCountToday,
                    activeScheduleTitle = activeSchedule?.title,
                    onZenClick = onToggleZenMode
                )
                if (!accessibilityOk && !state.onboardingDismissed) {
                    PermissionBanner(onSetupClick = onOpenPermissions)
                }
                TimerHeroCard(
                    state = state,
                    selectedDurationMin = selectedDurationMin,
                    onDurationChange = { selectedDurationMin = it },
                    strictLocked = strictLocked,
                    onStart = startAction,
                    onPause = { FocusTimerService.pause(context) },
                    onResume = { FocusTimerService.resume(context) },
                    onStop = { FocusTimerService.stop(context) },
                    onAddTag = { showAddTagDialog = true }
                )
                ShieldControlsCard(
                    state = state,
                    strictLocked = strictLocked,
                    onOpenYouTubeStudy = onOpenYouTubeStudy
                )
                FocusAudioQuickCard(state = state)
                CompanionCard(
                    streak = streak,
                    todayMin = todayMin,
                    goalMin = state.dailyGoalMinutes,
                    isRunning = timer.isRunning,
                    strictMode = timer.strictMode,
                    blockedCount = state.blockedCountToday
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showAddTagDialog) {
        AddSubjectTagDialog(
            onDismiss = { showAddTagDialog = false },
            onAdd = { name, colorHex ->
                val newTag = StudyTag(UUID.randomUUID().toString().take(8), name, colorHex)
                FocusRepository.update { st ->
                    st.copy(
                        tags = st.tags + newTag,
                        activeTimer = st.activeTimer.copy(tagId = newTag.id, tagName = newTag.name)
                    )
                }
                showAddTagDialog = false
            }
        )
    }
}

@Composable
private fun TopSummaryBar(
    userName: String,
    todayMin: Int,
    goalMin: Int,
    streak: Int,
    blockedToday: Int,
    activeScheduleTitle: String?,
    onZenClick: () -> Unit
) {
    val palette = LocalFocusPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Focus Session",
                style = MaterialTheme.typography.headlineLarge,
                color = palette.textPrimary
            )
            Text(
                text = "Hey $userName · ${UsageStatsHelper.formatDuration(todayMin)} / ${UsageStatsHelper.formatDuration(goalMin)} today · $blockedToday blocked",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            if (!activeScheduleTitle.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                StatusPill(text = "Schedule active: $activeScheduleTitle", color = palette.accentSecondary)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.warning.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = palette.warning,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "$streak d",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.warning,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            IconButton(onClick = onZenClick) {
                Icon(Icons.Rounded.Fullscreen, contentDescription = "Fullscreen Zen Mode", tint = palette.textPrimary)
            }
        }
    }
}

@Composable
private fun PermissionBanner(onSetupClick: () -> Unit) {
    val palette = LocalFocusPalette.current
    GlassCard(
        borderColor = palette.warning.copy(alpha = 0.5f),
        contentPadding = 14.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = palette.warning)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Enable Tablet Blocking Permissions",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    "Turn on Accessibility & Usage Access so FocusFlow blocks apps, Shorts, Reels & sites automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = onSetupClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.warning, contentColor = Color(0xFF1A1200))
            ) {
                Text("Setup", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TimerHeroCard(
    state: AppDataState,
    selectedDurationMin: Int,
    onDurationChange: (Int) -> Unit,
    strictLocked: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onAddTag: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val timer = state.activeTimer

    val displayTime = when {
        timer.isRunning && timer.mode == TimerMode.STOPWATCH -> FocusTimerService.formatSeconds(timer.elapsedSeconds)
        timer.isRunning -> FocusTimerService.formatSeconds(timer.remainingSeconds)
        timer.mode == TimerMode.STOPWATCH -> "00:00"
        timer.mode == TimerMode.POMODORO -> FocusTimerService.formatSeconds(state.pomodoro.focusMinutes * 60)
        else -> FocusTimerService.formatSeconds(selectedDurationMin * 60)
    }

    val progress = when {
        !timer.isRunning -> 1f
        timer.mode == TimerMode.STOPWATCH -> ((timer.elapsedSeconds % 3600) / 3600f).coerceIn(0.02f, 1f)
        timer.plannedDurationSeconds > 0 -> (timer.remainingSeconds.toFloat() / timer.plannedDurationSeconds).coerceIn(0f, 1f)
        else -> 0f
    }

    val phaseBadge = when {
        timer.isRunning && timer.mode == TimerMode.POMODORO -> when (timer.phase) {
            PomodoroPhase.FOCUS -> "Round ${timer.currentRound}/${timer.totalRounds} · Focus"
            PomodoroPhase.SHORT_BREAK -> "Short Break"
            PomodoroPhase.LONG_BREAK -> "Long Break"
        }
        timer.isRunning && timer.strictMode -> "Strict Mode Locked"
        timer.isRunning -> timer.tagName
        else -> null
    }

    GlassCard(contentPadding = 22.dp) {
        // Mode tabs (Focus, Pomodoro, Stopwatch)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                TimerMode.FOCUS to "Focus Timer",
                TimerMode.POMODORO to "Pomodoro",
                TimerMode.STOPWATCH to "Stopwatch"
            ).forEach { (mode, label) ->
                val selected = timer.mode == mode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !timer.isRunning) {
                            FocusRepository.update { st ->
                                val newPlanned = when (mode) {
                                    TimerMode.FOCUS -> selectedDurationMin * 60
                                    TimerMode.POMODORO -> st.pomodoro.focusMinutes * 60
                                    TimerMode.STOPWATCH -> 0
                                }
                                st.copy(
                                    activeTimer = st.activeTimer.copy(
                                        mode = mode,
                                        plannedDurationSeconds = newPlanned,
                                        remainingSeconds = newPlanned
                                    )
                                )
                            }
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) palette.accent.copy(alpha = 0.2f) else palette.surfaceElevated.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, if (selected) palette.accent else palette.surfaceBorder)
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) palette.accent else palette.textSecondary
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressTimer(
                progress = progress,
                timeText = displayTime,
                subtitle = if (timer.isRunning) {
                    if (timer.isPaused) "Paused · ${timer.tagName}" else "Studying ${timer.tagName}"
                } else {
                    when (timer.mode) {
                        TimerMode.POMODORO -> "${state.pomodoro.focusMinutes}m focus · ${state.pomodoro.shortBreakMinutes}m break × ${state.pomodoro.roundsBeforeLongBreak}"
                        TimerMode.STOPWATCH -> "Count up for open-ended study"
                        TimerMode.FOCUS -> "Ready · ${timer.tagName}"
                    }
                },
                badge = phaseBadge,
                diameter = 278.dp,
                accentColor = if (timer.phase != PomodoroPhase.FOCUS) palette.accentSecondary else palette.accent
            )
        }

        // Duration presets when Focus mode idle
        if (!timer.isRunning && timer.mode == TimerMode.FOCUS) {
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15, 25, 45, 60, 90, 120).forEach { min ->
                    FilterChip(
                        selected = selectedDurationMin == min,
                        onClick = {
                            onDurationChange(min)
                            FocusRepository.update { st ->
                                st.copy(
                                    activeTimer = st.activeTimer.copy(
                                        plannedDurationSeconds = min * 60,
                                        remainingSeconds = min * 60
                                    )
                                )
                            }
                        },
                        label = { Text("${min}m") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accent.copy(alpha = 0.2f),
                            selectedLabelColor = palette.accent
                        )
                    )
                }
            }
            Slider(
                value = selectedDurationMin.toFloat(),
                onValueChange = {
                    val v = it.toInt()
                    onDurationChange(v)
                },
                valueRange = 5f..180f,
                colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
            )
        }

        Spacer(Modifier.height(12.dp))

        // Subject tags
        Text("Subject Tag", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            state.tags.forEach { tag ->
                val selected = timer.tagId == tag.id
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (!timer.isRunning) {
                            FocusRepository.update {
                                it.copy(activeTimer = it.activeTimer.copy(tagId = tag.id, tagName = tag.name))
                            }
                        }
                    },
                    label = { Text(tag.name) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(tag.colorHex))
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(tag.colorHex).copy(alpha = 0.22f),
                        selectedLabelColor = palette.textPrimary
                    )
                )
            }
            IconButton(onClick = onAddTag) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Subject Tag", tint = palette.accent)
            }
        }

        Spacer(Modifier.height(16.dp))

        // Main Action Buttons
        if (!timer.isRunning) {
            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = if (palette.isDark) Color(0xFF041311) else Color.White
                )
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (timer.strictMode) "Start Strict Focus Session" else "Start Focus Session",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        } else if (strictLocked) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.accentSecondary.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, palette.accentSecondary.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.accentSecondary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Strict Mode locked — early exit disabled until timer ends",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.accentSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = if (timer.isPaused) onResume else onPause,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = if (palette.isDark) Color(0xFF041311) else Color.White
                    )
                ) {
                    Icon(if (timer.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (timer.isPaused) "Resume" else "Pause", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onStop,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null, tint = palette.danger)
                    Spacer(Modifier.width(6.dp))
                    Text("End Session", color = palette.danger, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ShieldControlsCard(
    state: AppDataState,
    strictLocked: Boolean,
    onOpenYouTubeStudy: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val timer = state.activeTimer
    val blockedAppsCount = state.appRules.count { it.blockedInSession }

    GlassCard(contentPadding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = palette.accent)
            Text("Session Shield", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        }
        Spacer(Modifier.height(10.dp))

        ToggleSettingLine(
            title = "Strict Mode (No Early Exit)",
            subtitle = "Locks timer, limits & prevents quitting until done",
            checked = timer.strictMode,
            enabled = !strictLocked,
            onCheckedChange = { v ->
                FocusRepository.update { it.copy(activeTimer = it.activeTimer.copy(strictMode = v)) }
            }
        )
        ToggleSettingLine(
            title = "YouTube Study Mode",
            subtitle = "Allow only study channels & block Shorts/home feed",
            checked = timer.youtubeStudyMode || state.youtubeStudyModeAlwaysOn,
            enabled = !strictLocked,
            onCheckedChange = { v ->
                FocusRepository.update { it.copy(activeTimer = it.activeTimer.copy(youtubeStudyMode = v)) }
            }
        )
        ToggleSettingLine(
            title = "Website Blocking",
            subtitle = "Enforce ${state.websiteSettings.mode.name.lowercase()} & adult content filter",
            checked = timer.websiteBlockingActive,
            enabled = !strictLocked,
            onCheckedChange = { v ->
                FocusRepository.update { it.copy(activeTimer = it.activeTimer.copy(websiteBlockingActive = v)) }
            }
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "$blockedAppsCount app${if (blockedAppsCount == 1) "" else "s"} queued to block",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            TextButton(onClick = onOpenYouTubeStudy) {
                Text("Open Study Player →", color = palette.accentSecondary)
            }
        }
    }
}

@Composable
private fun FocusAudioQuickCard(state: AppDataState) {
    val palette = LocalFocusPalette.current
    GlassCard(contentPadding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = palette.accentSecondary)
            Text("Focus Sounds (Offline DSP)", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "100% unlocked & synthesized locally — no ads or streaming",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SoundTrackId.entries.forEach { track ->
                val selected = state.soundTrackId == track
                FilterChip(
                    selected = selected,
                    onClick = {
                        FocusRepository.update { it.copy(soundTrackId = track) }
                        if (track == SoundTrackId.NONE) {
                            FocusAudioEngine.stop()
                        } else {
                            FocusAudioEngine.play(track, state.soundVolume)
                        }
                    },
                    label = { Text(track.displayName) },
                    leadingIcon = if (selected) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentSecondary.copy(alpha = 0.22f),
                        selectedLabelColor = palette.accentSecondary
                    )
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Slider(
                value = state.soundVolume,
                onValueChange = { v ->
                    FocusRepository.update { it.copy(soundVolume = v) }
                    FocusAudioEngine.setVolume(v)
                },
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(thumbColor = palette.accentSecondary, activeTrackColor = palette.accentSecondary)
            )
            Text(
                "${(state.soundVolume * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun CompanionCard(
    streak: Int,
    todayMin: Int,
    goalMin: Int,
    isRunning: Boolean,
    strictMode: Boolean,
    blockedCount: Int
) {
    val palette = LocalFocusPalette.current
    val message = when {
        isRunning && strictMode -> "Nori is guarding your tablet! No loopholes, pure focus."
        isRunning -> "Deep work in progress. Keep your eyes off the notifications."
        blockedCount > 0 -> "Nice! We already stopped $blockedCount distraction${if (blockedCount == 1) "" else "s"} today."
        todayMin >= goalMin -> "Daily goal crushed! You're on a $streak-day streak."
        streak > 0 -> "Focus just a bit today to keep your $streak-day streak burning!"
        else -> "Pick a subject, toggle Strict Mode, and let's start your streak!"
    }
    GlassCard(contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NoriMascot(size = 60.dp, moodStrict = isRunning && strictMode)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Nori · Study Companion", style = MaterialTheme.typography.titleMedium, color = palette.accent)
                Spacer(Modifier.height(2.dp))
                Text(message, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            }
        }
    }
}

@Composable
private fun ToggleSettingLine(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalFocusPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = palette.accent, checkedTrackColor = palette.accent.copy(alpha = 0.35f))
        )
    }
}

@Composable
private fun ZenFocusOverlay(
    state: AppDataState,
    strictLocked: Boolean,
    onStart: () -> Unit,
    onExitZen: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val timer = state.activeTimer
    val displayTime = when {
        timer.isRunning && timer.mode == TimerMode.STOPWATCH -> FocusTimerService.formatSeconds(timer.elapsedSeconds)
        timer.isRunning -> FocusTimerService.formatSeconds(timer.remainingSeconds)
        else -> FocusTimerService.formatSeconds(timer.plannedDurationSeconds)
    }
    val progress = when {
        !timer.isRunning -> 1f
        timer.mode == TimerMode.STOPWATCH -> ((timer.elapsedSeconds % 3600) / 3600f).coerceIn(0.02f, 1f)
        timer.plannedDurationSeconds > 0 -> (timer.remainingSeconds.toFloat() / timer.plannedDurationSeconds).coerceIn(0f, 1f)
        else -> 0f
    }

    Box(modifier = Modifier.fillMaxSize().padding(28.dp)) {
        IconButton(
            onClick = onExitZen,
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            Icon(Icons.Rounded.FullscreenExit, contentDescription = "Exit Zen Mode", tint = palette.textPrimary)
        }
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            NoriMascot(size = 70.dp, moodStrict = timer.strictMode)
            CircularProgressTimer(
                progress = progress,
                timeText = displayTime,
                subtitle = timer.tagName,
                badge = if (strictLocked) "Strict Mode Locked" else state.themeId.displayName,
                diameter = 340.dp
            )
            if (!timer.isRunning) {
                Button(
                    onClick = onStart,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF041311))
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Begin Session", fontWeight = FontWeight.Bold)
                }
            }
            Text(
                text = "Sound: ${state.soundTrackId.displayName}",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun AddSubjectTagDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Long) -> Unit
) {
    val palette = LocalFocusPalette.current
    var name by remember { mutableStateOf("") }
    val colors = listOf(0xFF38BDF8, 0xFF34D399, 0xFFA78BFA, 0xFFFBBF24, 0xFFFB7185, 0xFF2DD4BF)
    var selectedColor by remember { mutableStateOf(colors.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Subject Tag") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Subject or goal name") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    colors.forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .clickable { selectedColor = c },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedColor == c) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onAdd(name.trim(), selectedColor) },
                enabled = name.isNotBlank()
            ) {
                Text("Add", color = palette.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

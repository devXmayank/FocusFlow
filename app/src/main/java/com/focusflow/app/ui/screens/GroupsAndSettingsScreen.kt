package com.focusflow.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusflow.app.data.AppDataState
import com.focusflow.app.data.FocusGroup
import com.focusflow.app.data.FocusRepository
import com.focusflow.app.data.FocusThemeId
import com.focusflow.app.data.GroupMember
import com.focusflow.app.service.ScheduleAlarmHelper
import com.focusflow.app.ui.components.GlassCard
import com.focusflow.app.ui.components.PermissionStatusRow
import com.focusflow.app.ui.components.SectionHeader
import com.focusflow.app.ui.components.StatusPill
import com.focusflow.app.ui.theme.LocalFocusPalette
import com.focusflow.app.ui.theme.paletteFor
import com.focusflow.app.util.PermissionHelper
import com.focusflow.app.util.UsageStatsHelper
import java.util.UUID

@Composable
fun GroupsAndSettingsScreen(state: AppDataState) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var refreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hasUsage = remember(refreshTick) { PermissionHelper.hasUsageStats(context) }
    val hasAcc = remember(refreshTick) { PermissionHelper.isAccessibilityEnabled(context) }
    val hasOverlay = remember(refreshTick) { PermissionHelper.hasOverlayPermission(context) }
    val hasAdmin = remember(refreshTick) { PermissionHelper.isDeviceAdminActive(context) }
    val hasBattery = remember(refreshTick) { PermissionHelper.isIgnoringBatteryOptimizations(context) }
    val hasNotif = remember(refreshTick) { PermissionHelper.hasNotificationPermission(context) }

    var showCreateGroup by remember { mutableStateOf(false) }
    var showAddFriend by remember { mutableStateOf<FocusGroup?>(null) }
    var showBackupDialog by remember { mutableStateOf(false) }

    val permissionsCard: @Composable () -> Unit = {
        GlassCard(contentPadding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = palette.accent)
                Text("Tablet Permissions Hub", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "All processing stays strictly on your tablet. Zero cloud tracking or ads.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PermissionStatusRow(
                    title = "Accessibility Service",
                    description = "Required for app blocking, Reels/Shorts/Spotlight, YouTube Study Mode, websites & split-screen guard",
                    granted = hasAcc,
                    onAction = { PermissionHelper.openAccessibilitySettings(context) }
                )
                PermissionStatusRow(
                    title = "Usage Access",
                    description = "Required for screen-time analytics & daily per-app limits",
                    granted = hasUsage,
                    onAction = { PermissionHelper.openUsageAccessSettings(context) }
                )
                PermissionStatusRow(
                    title = "Display Over Other Apps",
                    description = "Ensures instant blocking shield overlay on top of distracting apps",
                    granted = hasOverlay,
                    onAction = { PermissionHelper.openOverlaySettings(context) }
                )
                PermissionStatusRow(
                    title = "Notifications",
                    description = "Live focus timer bar, Pomodoro breaks & streak reminders",
                    granted = hasNotif,
                    onAction = { PermissionHelper.openNotificationSettings(context) }
                )
                PermissionStatusRow(
                    title = "Ignore Battery Optimization",
                    description = "Keeps blocking reliable in background on Android tablets",
                    granted = hasBattery,
                    onAction = { PermissionHelper.openBatteryOptimizationSettings(context) }
                )
                PermissionStatusRow(
                    title = "Strict Uninstall Prevention",
                    description = "Optional Device Admin lock to stop uninstalling during Strict Mode",
                    granted = hasAdmin,
                    optionalLabel = "(Optional)",
                    onAction = {
                        if (hasAdmin && !FocusRepository.isStrictLocked(state)) {
                            PermissionHelper.disableDeviceAdmin(context)
                            refreshTick++
                        } else if (!hasAdmin) {
                            PermissionHelper.openDeviceAdminPrompt(context)
                        } else {
                            Toast.makeText(context, "Finish your Strict Mode session first", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }
    }

    val themesCard: @Composable () -> Unit = {
        GlassCard(contentPadding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = palette.accentSecondary)
                Text("Themes (All 7 Free & Unlocked)", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FocusThemeId.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { tid ->
                            val p = paletteFor(tid)
                            val selected = state.themeId == tid
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { FocusRepository.update { it.copy(themeId = tid) } },
                                shape = RoundedCornerShape(14.dp),
                                color = p.surfaceElevated,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) p.accent else p.surfaceBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(p.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tid.displayName, style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                                        Text(tid.description, style = MaterialTheme.typography.labelMedium, color = p.textSecondary, maxLines = 1)
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    val pomodoroAndGoalsCard: @Composable () -> Unit = {
        val pomo = state.pomodoro
        GlassCard(contentPadding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = palette.accent)
                Text("Pomodoro & Study Goals", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            Spacer(Modifier.height(10.dp))

            var nameInput by remember(state.userName) { mutableStateOf(state.userName) }
            OutlinedTextField(
                value = nameInput,
                onValueChange = {
                    nameInput = it
                    FocusRepository.update { st -> st.copy(userName = it.ifBlank { "Scholar" }) }
                },
                label = { Text("Your Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            SliderLabelRow("Focus Round", "${pomo.focusMinutes} min", pomo.focusMinutes.toFloat(), 10f..90f) { v ->
                FocusRepository.update { it.copy(pomodoro = it.pomodoro.copy(focusMinutes = v.toInt())) }
            }
            SliderLabelRow("Short Break", "${pomo.shortBreakMinutes} min", pomo.shortBreakMinutes.toFloat(), 2f..20f) { v ->
                FocusRepository.update { it.copy(pomodoro = it.pomodoro.copy(shortBreakMinutes = v.toInt())) }
            }
            SliderLabelRow("Long Break", "${pomo.longBreakMinutes} min", pomo.longBreakMinutes.toFloat(), 10f..45f) { v ->
                FocusRepository.update { it.copy(pomodoro = it.pomodoro.copy(longBreakMinutes = v.toInt())) }
            }
            SliderLabelRow("Daily Focus Goal", UsageStatsHelper.formatDuration(state.dailyGoalMinutes), state.dailyGoalMinutes.toFloat(), 30f..480f) { v ->
                FocusRepository.update { it.copy(dailyGoalMinutes = (v.toInt() / 15) * 15) }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Evening streak reminder (${state.streakReminderHour}:00)", style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                Switch(
                    checked = state.streakReminderEnabled,
                    onCheckedChange = { enabled ->
                        FocusRepository.update { it.copy(streakReminderEnabled = enabled) }
                        ScheduleAlarmHelper.scheduleStreakReminder(context)
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showBackupDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Backup / Restore Local Data (JSON)")
            }
        }
    }

    val groupsCard: @Composable () -> Unit = {
        val todayMin = FocusRepository.focusMinutesForDate(state.sessions, FocusRepository.todayKey())
        val streak = FocusRepository.calculateStreak(state.sessions, state.streakMinMinutes)

        GlassCard(contentPadding = 18.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Group, contentDescription = null, tint = palette.accent)
                    Text("Focus Groups & Leaderboard", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                }
                TextButton(onClick = { showCreateGroup = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Group")
                }
            }
            Text(
                "Track accountability locally with study friends — share your progress code anytime, zero accounts required.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                state.groups.forEach { group ->
                    val sorted = group.members.sortedByDescending { it.focusMinutesWeek }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceElevated.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, palette.surfaceBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(group.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text("Code: ${group.inviteCode} · ${group.goalLabel}", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            val shareText = "${state.userName} · FocusFlow · Today ${todayMin}m · Streak ${streak}d · Group ${group.inviteCode}"
                                            cm.setPrimaryClip(ClipData.newPlainText("FocusFlow Share", shareText))
                                            Toast.makeText(context, "Progress copied to share!", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Share")
                                    }
                                    OutlinedButton(
                                        onClick = { showAddFriend = group },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("+ Friend")
                                    }
                                }
                            }
                            sorted.forEachIndexed { idx, member ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (idx == 0) {
                                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = palette.warning, modifier = Modifier.size(18.dp))
                                        } else {
                                            Text("#${idx + 1}", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                                        }
                                        Text(
                                            if (member.isYou) "${member.name} (You)" else member.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = if (member.isYou) palette.accent else palette.textPrimary,
                                            fontWeight = if (member.isYou) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                    Text(
                                        "${UsageStatsHelper.formatDuration(member.focusMinutesToday)} today · ${member.streakDays}d",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        val isWide = maxWidth >= 820.dp
        if (isWide) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionHeader(
                    "Groups & Settings",
                    "100% Unlocked Personal Edition · Zero subscriptions, ads, or paywalls",
                    trailing = { StatusPill("All Pro Features Free", palette.accent) }
                )
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        permissionsCard()
                        pomodoroAndGoalsCard()
                    }
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        themesCard()
                        groupsCard()
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionHeader("Groups & Settings", "100% Unlocked Personal Edition")
                permissionsCard()
                themesCard()
                pomodoroAndGoalsCard()
                groupsCard()
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showCreateGroup) {
        var gName by remember { mutableStateOf("") }
        var gGoal by remember { mutableStateOf("Exam Prep Challenge") }
        AlertDialog(
            onDismissRequest = { showCreateGroup = false },
            title = { Text("Create Focus Group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = gName, onValueChange = { gName = it }, label = { Text("Group Name") }, singleLine = true)
                    OutlinedTextField(value = gGoal, onValueChange = { gGoal = it }, label = { Text("Goal") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (gName.isNotBlank()) {
                            val todayMin = FocusRepository.focusMinutesForDate(state.sessions, FocusRepository.todayKey())
                            val weekMin = FocusRepository.focusMinutesLastNDays(state.sessions, 7)
                            val streak = FocusRepository.calculateStreak(state.sessions, state.streakMinMinutes)
                            val newGroup = FocusGroup(
                                id = UUID.randomUUID().toString().take(8),
                                name = gName.trim(),
                                inviteCode = FocusRepository.generateInviteCode(),
                                goalLabel = gGoal.ifBlank { "Focus Together" },
                                members = listOf(GroupMember("you", state.userName, todayMin, weekMin, streak, isYou = true))
                            )
                            FocusRepository.update { it.copy(groups = it.groups + newGroup) }
                            showCreateGroup = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF041311))
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateGroup = false }) { Text("Cancel") } }
        )
    }

    showAddFriend?.let { grp ->
        var fName by remember { mutableStateOf("") }
        var fMins by remember { mutableStateOf("90") }
        var fStreak by remember { mutableStateOf("5") }
        AlertDialog(
            onDismissRequest = { showAddFriend = null },
            title = { Text("Add Study Friend to ${grp.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fName, onValueChange = { fName = it }, label = { Text("Friend Name") }, singleLine = true)
                    OutlinedTextField(value = fMins, onValueChange = { fMins = it.filter(Char::isDigit) }, label = { Text("Today's Focus (min)") }, singleLine = true)
                    OutlinedTextField(value = fStreak, onValueChange = { fStreak = it.filter(Char::isDigit) }, label = { Text("Streak Days") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (fName.isNotBlank()) {
                            val m = fMins.toIntOrNull() ?: 0
                            val s = fStreak.toIntOrNull() ?: 0
                            val friend = GroupMember(UUID.randomUUID().toString().take(6), fName.trim(), m, m * 5, s, false)
                            FocusRepository.update { st ->
                                st.copy(groups = st.groups.map { if (it.id == grp.id) it.copy(members = it.members + friend) else it })
                            }
                            showAddFriend = null
                        }
                    }
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddFriend = null }) { Text("Cancel") } }
        )
    }

    if (showBackupDialog) {
        var jsonText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("Local JSON Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("FocusFlow Backup", FocusRepository.exportJson()))
                            Toast.makeText(context, "Full backup JSON copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Copy Backup JSON") }
                    OutlinedTextField(
                        value = jsonText,
                        onValueChange = { jsonText = it },
                        label = { Text("Paste JSON to restore") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val ok = FocusRepository.importJson(jsonText)
                    Toast.makeText(context, if (ok) "Backup restored!" else "Invalid JSON backup", Toast.LENGTH_SHORT).show()
                    if (ok) showBackupDialog = false
                }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { showBackupDialog = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun SliderLabelRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val palette = LocalFocusPalette.current
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
            Text(valueText, style = MaterialTheme.typography.bodyMedium, color = palette.accent, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
        )
    }
}

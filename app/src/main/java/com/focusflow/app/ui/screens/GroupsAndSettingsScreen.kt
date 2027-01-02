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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusflow.app.data.AppDataState
import com.focusflow.app.data.AppLanguage
import com.focusflow.app.data.FocusRepository
import com.focusflow.app.data.FocusThemeId
import com.focusflow.app.service.ScheduleAlarmHelper
import com.focusflow.app.ui.components.GlassCard
import com.focusflow.app.ui.components.PermissionStatusRow
import com.focusflow.app.ui.components.SectionHeader
import com.focusflow.app.ui.components.StatusPill
import com.focusflow.app.ui.theme.LocalFocusPalette
import com.focusflow.app.ui.theme.paletteFor
import com.focusflow.app.util.PermissionHelper
import com.focusflow.app.util.UsageStatsHelper
import com.focusflow.app.util.stringsFor

@Composable
fun GroupsAndSettingsScreen(
    state: AppDataState,
    onReplayTutorial: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val s = stringsFor(state.language)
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

    var showBackupDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    val permissionsCard: @Composable () -> Unit = {
        GlassCard(contentPadding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = palette.accent)
                Text("Tablet Permissions Hub", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            Spacer(Modifier.height(4.dp))
            Text("All processing stays strictly on your tablet. Zero tracking or ads.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PermissionStatusRow("Accessibility Service", "Blocks apps, Reels/Shorts, floating YouTube popups & websites", hasAcc) {
                    PermissionHelper.openAccessibilitySettings(context)
                }
                PermissionStatusRow("Usage Access", "Daily app limits & private screen-time stats", hasUsage) {
                    PermissionHelper.openUsageAccessSettings(context)
                }
                PermissionStatusRow("Display Over Other Apps", "Instant Cypher blocking shield overlay", hasOverlay) {
                    PermissionHelper.openOverlaySettings(context)
                }
                PermissionStatusRow("Notifications", "Live focus timer & streak reminders", hasNotif) {
                    PermissionHelper.openNotificationSettings(context)
                }
                PermissionStatusRow("Ignore Battery Optimization", "Prevents Android from killing background blocking", hasBattery) {
                    PermissionHelper.openBatteryOptimizationSettings(context)
                }
                PermissionStatusRow("Strict Uninstall Prevention", "Prevents uninstalling during Strict Mode", hasAdmin, optionalLabel = "(Optional)") {
                    if (hasAdmin && !FocusRepository.isStrictLocked(state)) {
                        PermissionHelper.disableDeviceAdmin(context)
                        refreshTick++
                    } else if (!hasAdmin) {
                        PermissionHelper.openDeviceAdminPrompt(context)
                    } else {
                        Toast.makeText(context, "Finish your Strict Mode session first", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val trustGuideCard: @Composable () -> Unit = {
        GlassCard(contentPadding = 18.dp, borderColor = palette.accent.copy(alpha = 0.35f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = palette.accent)
                Text("Trust, Play Protect & Restricted Settings Guide", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "• Play Protect warning? FocusFlow is open-source and sideloaded, so Google Play Protect (especially in India) flags Accessibility apps. Tap 'More details → Install anyway', or briefly pause Play Protect scan while installing, then turn it right back ON.\n" +
                    "• Accessibility grayed out? Go to Settings → Apps → FocusFlow → ⋮ (top right) → Allow restricted settings.\n" +
                    "• 100% private: Zero analytics, zero ads, zero external servers.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onReplayTutorial, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.replayTutorial)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    FocusRepository.emergencyUnlockAll()
                    com.focusflow.app.service.FocusAudioEngine.stop()
                    runCatching { com.focusflow.app.service.FocusTimerService.stop(context) }
                    Toast.makeText(context, "Emergency backup reset done — all locks cleared!", Toast.LENGTH_LONG).show()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.55f))
            ) {
                Text("Emergency Reset: Clear All Locks", color = palette.danger, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    val languageAndPrivacyCard: @Composable () -> Unit = {
        GlassCard(contentPadding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = palette.accentSecondary)
                Text(s.languageTitle, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = state.language == lang,
                        onClick = { FocusRepository.update { it.copy(language = lang) } },
                        label = { Text(lang.nativeLabel) },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accentSecondary.copy(alpha = 0.22f),
                            selectedLabelColor = palette.accentSecondary
                        )
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.warning)
                Text("Owner-Only App Statistics", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                if (state.ownerStatsPinHash.isNotBlank()) "PIN Lock active — private stats require your 4-digit PIN."
                else "Set a 4-digit PIN so only you can view app usage stats & block history.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Hide Insights tab completely", style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                Switch(
                    checked = state.hideOwnerStatsTab,
                    onCheckedChange = { hidden ->
                        FocusRepository.update { it.copy(hideOwnerStatsTab = hidden) }
                        if (hidden) Toast.makeText(context, "Long-press Cypher's icon to reveal/open later", Toast.LENGTH_LONG).show()
                    }
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { showPinDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = if (palette.isDark) Color(0xFF041311) else Color.White
                    )
                ) {
                    Text(if (state.ownerStatsPinHash.isNotBlank()) "Change PIN" else "Set Owner PIN", fontWeight = FontWeight.Bold)
                }
                if (state.ownerStatsPinHash.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            FocusRepository.update { it.copy(ownerStatsPinHash = "") }
                            Toast.makeText(context, "Owner PIN removed", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Remove") }
                }
            }
        }
    }

    val themesCard: @Composable () -> Unit = {
        val darkThemes = FocusThemeId.entries.filter { it.isDark }
        val lightThemes = FocusThemeId.entries.filter { !it.isDark }
        GlassCard(contentPadding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = palette.accentSecondary)
                Text(s.themeTitle, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            Spacer(Modifier.height(10.dp))
            Text(s.darkModesLabel, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            Spacer(Modifier.height(6.dp))
            ThemeGrid(darkThemes, state.themeId) { FocusRepository.setTheme(it) }
            Spacer(Modifier.height(12.dp))
            Text(s.lightModesLabel, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            Spacer(Modifier.height(6.dp))
            ThemeGrid(lightThemes, state.themeId) { FocusRepository.setTheme(it) }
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
            OutlinedButton(onClick = { showBackupDialog = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text("Backup / Restore Local Data (JSON)")
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp)) {
        val isWide = maxWidth >= 820.dp
        if (isWide) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionHeader(s.settingsTitle, s.settingsSub, trailing = { StatusPill("v2.0 Open Source", palette.accent) })
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        permissionsCard()
                        trustGuideCard()
                    }
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        languageAndPrivacyCard()
                        themesCard()
                        pomodoroAndGoalsCard()
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionHeader(s.settingsTitle, s.settingsSub)
                languageAndPrivacyCard()
                themesCard()
                permissionsCard()
                trustGuideCard()
                pomodoroAndGoalsCard()
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showPinDialog) {
        var pinInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Set 4-Digit Owner PIN") },
            text = {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinInput = it },
                    label = { Text("4-digit PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = pinInput.length == 4,
                    onClick = {
                        FocusRepository.update { it.copy(ownerStatsPinHash = FocusRepository.hashPin(pinInput)) }
                        Toast.makeText(context, "Owner PIN saved!", Toast.LENGTH_SHORT).show()
                        showPinDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF041311))
                ) { Text("Save PIN") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } }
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
                            Toast.makeText(context, "Backup JSON copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Copy Backup JSON") }
                    OutlinedTextField(value = jsonText, onValueChange = { jsonText = it }, label = { Text("Paste JSON to restore") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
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
private fun ThemeGrid(themes: List<FocusThemeId>, current: FocusThemeId, onSelect: (FocusThemeId) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        themes.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { tid ->
                    val p = paletteFor(tid)
                    val selected = current == tid
                    Surface(
                        modifier = Modifier.weight(1f).clickable { onSelect(tid) },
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
                                modifier = Modifier.size(26.dp).clip(CircleShape).background(p.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tid.displayName, style = MaterialTheme.typography.titleMedium, color = p.textPrimary, maxLines = 1)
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

@Composable
private fun SliderLabelRow(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, onValueChange: (Float) -> Unit) {
    val palette = LocalFocusPalette.current
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
            Text(valueText, style = MaterialTheme.typography.bodyMedium, color = palette.accent, fontWeight = FontWeight.SemiBold)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range, colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent))
    }
}

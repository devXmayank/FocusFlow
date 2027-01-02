package com.focusflow.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusflow.app.data.AppDataState
import com.focusflow.app.data.FocusRepository
import com.focusflow.app.data.FocusThemeId
import com.focusflow.app.ui.components.CypherMascot
import com.focusflow.app.ui.components.DarkModeToggleButton
import com.focusflow.app.ui.components.GlassCard
import com.focusflow.app.ui.components.PermissionStatusRow
import com.focusflow.app.ui.components.SpeechBubble
import com.focusflow.app.ui.theme.LocalFocusPalette
import com.focusflow.app.ui.theme.paletteFor
import com.focusflow.app.util.PermissionHelper

@Composable
fun TutorialScreen(
    state: AppDataState,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 6

    var nameInput by remember { mutableStateOf(if (state.userName == "Scholar") "" else state.userName) }
    var selectedGoal by remember { mutableStateOf(state.examGoal) }
    var dailyGoal by remember { mutableIntStateOf(state.dailyGoalMinutes) }
    var ownerPin by remember { mutableStateOf("") }
    var showTrustInstructions by remember { mutableStateOf(true) }

    var permRefresh by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permRefresh++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hasAcc = remember(permRefresh) { PermissionHelper.isAccessibilityEnabled(context) }
    val hasUsage = remember(permRefresh) { PermissionHelper.hasUsageStats(context) }
    val hasOverlay = remember(permRefresh) { PermissionHelper.hasOverlayPermission(context) }
    val hasNotif = remember(permRefresh) { PermissionHelper.hasNotificationPermission(context) }

    val completeTutorial = {
        FocusRepository.update { st ->
            st.copy(
                userName = nameInput.trim().ifBlank { st.userName.ifBlank { "Scholar" } },
                examGoal = selectedGoal.ifBlank { "Focused Study" },
                dailyGoalMinutes = dailyGoal,
                ownerStatsPinHash = if (ownerPin.length == 4) FocusRepository.hashPin(ownerPin) else st.ownerStatsPinHash,
                tutorialCompleted = true,
                onboardingDismissed = true
            )
        }
        FocusRepository.syncYouIntoGroups()
        onFinish()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Duolingo-style top progress bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (step > 0) {
                IconButton(onClick = { step-- }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textSecondary)
                }
            } else {
                Spacer(Modifier.width(48.dp))
            }
            LinearProgressIndicator(
                progress = { ((step + 1).toFloat() / totalSteps).coerceIn(0f, 1f) },
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = palette.accent,
                trackColor = palette.surfaceBorder.copy(alpha = 0.55f)
            )
            DarkModeToggleButton(onToggle = { FocusRepository.toggleDarkLightMode() })
            TextButton(onClick = completeTutorial) {
                Text("Skip", color = palette.textSecondary)
            }
        }

        Spacer(Modifier.height(14.dp))

        // Animated step body
        Box(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 680.dp)
                .fillMaxWidth()
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally { dir * it / 4 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -dir * it / 4 } + fadeOut())
                },
                label = "tutorialStep"
            ) { s ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (s) {
                        0 -> {
                            CypherTalkRow(
                                bubble = "Hi! I'm Cypher, your focus shield. Let's set up your distraction-free tablet in 60 seconds — 100% free, zero ads, no paywalls."
                            )
                            GlassCard(contentPadding = 20.dp) {
                                Text("What you unlock for FREE", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                                Spacer(Modifier.height(12.dp))
                                FeatureRow(Icons.Rounded.Timer, "Focus Timer, Pomodoro & Stopwatch", "Strict Mode locks early exits so you actually finish sessions.", palette.accent)
                                FeatureRow(Icons.Rounded.Block, "Block Apps, Reels & Shorts", "Keep Instagram DMs & search while stopping infinite scroll.", palette.danger)
                                FeatureRow(Icons.Rounded.OndemandVideo, "YouTube Study Mode & Site Filter", "Allow only educational channels & block distracting sites.", palette.accentSecondary)
                                FeatureRow(Icons.Rounded.Shield, "100% Private & On-Device", "No servers, no accounts, no selling your data — ever.", palette.warning)
                            }
                        }

                        1 -> {
                            CypherTalkRow(
                                bubble = "Nice to meet you! What should I call you, and what are we conquering together?",
                                strictMood = false
                            )
                            GlassCard(contentPadding = 20.dp) {
                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { nameInput = it },
                                    label = { Text("Your Name") },
                                    placeholder = { Text("e.g. Mayank") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(16.dp))
                                Text("Primary Study Goal", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Spacer(Modifier.height(8.dp))
                                val goals = listOf("JEE / NEET", "Board Exams", "UPSC / GATE", "College", "Coding", "Focused Study")
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    goals.chunked(3).forEach { row ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            row.forEach { g ->
                                                val sel = selectedGoal == g
                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable { selectedGoal = g },
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = if (sel) palette.accent.copy(alpha = 0.2f) else palette.surfaceElevated,
                                                    border = BorderStroke(1.5.dp, if (sel) palette.accent else palette.surfaceBorder)
                                                ) {
                                                    Box(modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp), contentAlignment = Alignment.Center) {
                                                        Text(
                                                            g,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (sel) palette.accent else palette.textPrimary
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                                Text("Daily Focus Target", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Spacer(Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(30 to "30m", 60 to "1h", 120 to "2h", 180 to "3h", 240 to "4h").forEach { (mins, lbl) ->
                                        FilterChip(
                                            selected = dailyGoal == mins,
                                            onClick = { dailyGoal = mins },
                                            label = { Text(lbl) },
                                            modifier = Modifier.weight(1f),
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = palette.accent.copy(alpha = 0.2f),
                                                selectedLabelColor = palette.accent
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            CypherTalkRow(
                                bubble = "Pick your study aesthetic! Tap any theme to preview it instantly — switch between Dark & Light anytime."
                            )
                            val showcase = listOf(
                                FocusThemeId.DARK_CHARCOAL,
                                FocusThemeId.AMOLED_OBSIDIAN,
                                FocusThemeId.MIDNIGHT_AURORA,
                                FocusThemeId.LOFI_SUNSET,
                                FocusThemeId.FOREST_RAIN,
                                FocusThemeId.COSMIC_SPACE,
                                FocusThemeId.CLOUD_LIGHT,
                                FocusThemeId.PAPER_MINIMAL
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                showcase.chunked(2).forEach { pair ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        pair.forEach { tid ->
                                            val p = paletteFor(tid)
                                            val selected = state.themeId == tid
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { FocusRepository.setTheme(tid) },
                                                shape = RoundedCornerShape(16.dp),
                                                color = p.surface,
                                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) p.accent else p.surfaceBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(30.dp)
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
                                                        Text(if (tid.isDark) "Dark mode" else "Light mode", style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            CypherTalkRow(
                                bubble = "Before we flip any switches, here's why Android asks for blocking permissions — and why you can trust FocusFlow.",
                                strictMood = true
                            )
                            GlassCard(contentPadding = 20.dp, borderColor = palette.accent.copy(alpha = 0.4f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = palette.accent)
                                    Text("Transparency & Trust Promise", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                                }
                                Spacer(Modifier.height(10.dp))
                                BulletPoint("Open Source & Auditable", "Full source code is public on GitHub — zero hidden trackers or analytics SDKs.")
                                BulletPoint("Accessibility stays 100% local", "Used ONLY to detect blocked apps, Shorts/Reels tabs, browser URLs & split-screen. Screen text never leaves your tablet.")
                                BulletPoint("Usage Access stays 100% local", "Reads app foreground duration solely to calculate your daily limits and private insights.")
                                BulletPoint("No Accounts Required", "All sessions, streaks, schedules, and leaderboards live inside your tablet's local storage.")
                            }
                        }

                        4 -> {
                            CypherTalkRow(
                                bubble = "Tap each button below to turn on Cypher's shield. You can also skip any and finish later in Settings!",
                                strictMood = true
                            )
                            GlassCard(contentPadding = 16.dp) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    PermissionStatusRow("Accessibility Service", "Blocks apps, Shorts, Reels, websites & split-screen", hasAcc) {
                                        PermissionHelper.openAccessibilitySettings(context)
                                    }
                                    PermissionStatusRow("Usage Access", "Powers daily app limits & screen-time analytics", hasUsage) {
                                        PermissionHelper.openUsageAccessSettings(context)
                                    }
                                    PermissionStatusRow("Display Over Other Apps", "Shows Cypher's instant blocking shield", hasOverlay) {
                                        PermissionHelper.openOverlaySettings(context)
                                    }
                                    PermissionStatusRow("Notifications", "Live timer bar & streak reminders", hasNotif) {
                                        PermissionHelper.openNotificationSettings(context)
                                    }
                                }
                            }
                            GlassCard(
                                contentPadding = 14.dp,
                                borderColor = palette.warning.copy(alpha = 0.4f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showTrustInstructions = !showTrustInstructions },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Is Accessibility grayed out? ('Restricted setting')",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.warning,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        if (showTrustInstructions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = palette.warning
                                    )
                                }
                                if (showTrustInstructions) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Android 13–15 restricts Accessibility for sideloaded APKs by default. To unlock it safely:\n" +
                                            "1. Open tablet Settings → Apps → FocusFlow\n" +
                                            "2. Tap ⋮ (top right) → Allow restricted settings\n" +
                                            "3. Return here and switch on 'FocusFlow Study Blocker'",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }

                        5 -> {
                            CypherTalkRow(
                                bubble = "One last touch! Want to lock your App Usage Statistics behind a personal 4-digit PIN so only you can view them?"
                            )
                            GlassCard(contentPadding = 20.dp) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.accent)
                                    Text("Private Owner-Only Stats (Optional)", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "If someone else checks your tablet, your Insights & app usage stats stay hidden behind your PIN. Stored locally as a SHA-256 hash — leave blank to skip.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = ownerPin,
                                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) ownerPin = it },
                                    label = { Text("4-digit Owner PIN (optional)") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            GlassCard(
                                contentPadding = 16.dp,
                                borderColor = palette.accent.copy(alpha = 0.4f)
                            ) {
                                Text(
                                    "Ready to crush ${selectedGoal.ifBlank { "your goals" }}!",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.accent
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Daily goal: ${dailyGoal}m · You can replay this tutorial anytime from More → Replay Tutorial.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }

        // Bottom CTA button (Duolingo-style chunky rounded button)
        Button(
            onClick = {
                if (step < totalSteps - 1) step++ else completeTutorial()
            },
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.accent,
                contentColor = if (palette.isDark) Color(0xFF041311) else Color.White
            )
        ) {
            Text(
                text = when (step) {
                    0 -> "Let's Get Started"
                    totalSteps - 1 -> "Enter FocusFlow"
                    else -> "Continue"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CypherTalkRow(bubble: String, strictMood: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CypherMascot(size = 76.dp, moodStrict = strictMood, animate = true)
        SpeechBubble(text = bubble, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, subtitle: String, color: Color) {
    val palette = LocalFocusPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(color.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
    }
}

@Composable
private fun BulletPoint(title: String, body: String) {
    val palette = LocalFocusPalette.current
    Row(
        modifier = Modifier.padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp).padding(top = 2.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
    }
}

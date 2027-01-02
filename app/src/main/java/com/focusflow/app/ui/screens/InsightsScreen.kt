package com.focusflow.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.focusflow.app.data.AppCategory
import com.focusflow.app.data.AppDataState
import com.focusflow.app.data.FocusRepository
import com.focusflow.app.ui.components.CypherMascot
import com.focusflow.app.ui.components.GlassCard
import com.focusflow.app.ui.components.SectionHeader
import com.focusflow.app.ui.theme.LocalFocusPalette
import com.focusflow.app.util.AppUsageEntry
import com.focusflow.app.util.PermissionHelper
import com.focusflow.app.util.UsageStatsHelper
import com.focusflow.app.util.stringsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun InsightsScreen(state: AppDataState) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val s = stringsFor(state.language)

    val pinRequired = state.ownerStatsPinHash.isNotBlank()
    var unlocked by remember(state.ownerStatsPinHash) { mutableStateOf(!pinRequired) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    if (pinRequired && !unlocked) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                contentPadding = 28.dp,
                borderColor = palette.accent.copy(alpha = 0.45f)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CypherMascot(size = 70.dp, moodStrict = true)
                    Text(s.ownerStatsLockTitle, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary, textAlign = TextAlign.Center)
                    Text(s.ownerStatsLockedDesc, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, textAlign = TextAlign.Center)
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            if (it.length <= 4 && it.all(Char::isDigit)) {
                                pinInput = it
                                pinError = false
                            }
                        },
                        label = { Text(s.enterPinLabel) },
                        isError = pinError,
                        supportingText = if (pinError) { { Text(s.wrongPinMsg) } } else null,
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (FocusRepository.verifyOwnerPin(pinInput, state)) {
                                unlocked = true
                                pinInput = ""
                                pinError = false
                            } else {
                                pinError = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = if (palette.isDark) Color(0xFF041311) else Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(s.unlockBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    val hasUsage = remember { PermissionHelper.hasUsageStats(context) }
    var todayApps by remember { mutableStateOf<List<AppUsageEntry>>(emptyList()) }

    LaunchedEffect(hasUsage) {
        if (hasUsage) {
            withContext(Dispatchers.IO) {
                todayApps = UsageStatsHelper.getUsageEntriesForDays(context, 1)
            }
        }
    }

    val todayMin = FocusRepository.focusMinutesForDate(state.sessions, FocusRepository.todayKey())
    val weekMin = FocusRepository.focusMinutesLastNDays(state.sessions, 7)
    val streak = FocusRepository.calculateStreak(state.sessions, state.streakMinMinutes)
    val longest = FocusRepository.calculateLongestStreak(state.sessions, state.streakMinMinutes)
    val totalBlocked = state.blockedCountToday

    val categoryMap = state.appRules.associate { it.packageName to it.category }
    val productiveMin = todayApps.filter { (categoryMap[it.packageName] ?: AppCategory.NEUTRAL) == AppCategory.PRODUCTIVE }.sumOf { it.totalMinutes }
    val distractingMin = todayApps.filter { (categoryMap[it.packageName] ?: AppCategory.NEUTRAL) == AppCategory.DISTRACTING }.sumOf { it.totalMinutes }

    val statsRow: @Composable () -> Unit = {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile("Today", UsageStatsHelper.formatDuration(todayMin), palette.accent, Modifier.weight(1f))
            MetricTile("7-Day Focus", UsageStatsHelper.formatDuration(weekMin), palette.accentSecondary, Modifier.weight(1f))
            MetricTile("Streak", "$streak d (best $longest)", palette.warning, Modifier.weight(1f))
            MetricTile("Blocked", "$totalBlocked today", palette.danger, Modifier.weight(1f))
        }
    }

    val weeklyChartCard: @Composable () -> Unit = {
        val formatter = DateTimeFormatter.ISO_LOCAL_DATE
        val days = (6 downTo 0).map { offset ->
            val d = LocalDate.now().minusDays(offset.toLong())
            val key = d.format(formatter)
            val mins = FocusRepository.focusMinutesForDate(state.sessions, key)
            d.dayOfWeek.name.take(3) to mins
        }
        val maxVal = (days.maxOfOrNull { it.second } ?: 60).coerceAtLeast(30)

        GlassCard(contentPadding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.BarChart, contentDescription = null, tint = palette.accent)
                Text("7-Day Focus History", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth().height(150.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                days.forEach { (label, mins) ->
                    val frac = (mins.toFloat() / maxVal).coerceIn(0.05f, 1f)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text("${mins}m", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height((105f * frac).dp)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(if (mins > 0) palette.accent else palette.surfaceBorder.copy(alpha = 0.45f))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(label, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                    }
                }
            }
        }
    }

    val tagBreakdownCard: @Composable () -> Unit = {
        val grouped = state.sessions.groupBy { it.tagName }.mapValues { e -> e.value.sumOf { it.durationMinutes } }
            .entries.sortedByDescending { it.value }
        val total = grouped.sumOf { it.value }.coerceAtLeast(1)

        GlassCard(contentPadding = 18.dp) {
            Text("Subject Breakdown", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            Spacer(Modifier.height(10.dp))
            if (grouped.isEmpty()) {
                Text("Complete your first focus session to see tag distribution.", color = palette.textSecondary)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    grouped.forEach { (tag, mins) ->
                        val colorHex = state.tags.firstOrNull { it.name == tag }?.colorHex ?: 0xFF34D399
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(tag, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                                Text(
                                    "${UsageStatsHelper.formatDuration(mins)} (${mins * 100 / total}%)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (mins.toFloat() / total).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)),
                                color = Color(colorHex),
                                trackColor = palette.surfaceElevated
                            )
                        }
                    }
                }
            }
        }
    }

    val streakHeatmapCard: @Composable () -> Unit = {
        val formatter = DateTimeFormatter.ISO_LOCAL_DATE
        val last28 = (27 downTo 0).map { LocalDate.now().minusDays(it.toLong()).format(formatter) }
        GlassCard(contentPadding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = palette.warning)
                Text("28-Day Streak Heatmap", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                last28.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        week.forEach { dateKey ->
                            val mins = FocusRepository.focusMinutesForDate(state.sessions, dateKey)
                            val alpha = when {
                                mins >= 120 -> 0.95f
                                mins >= 60 -> 0.68f
                                mins >= 20 -> 0.42f
                                mins >= state.streakMinMinutes -> 0.24f
                                else -> 0.08f
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (mins > 0) palette.accent.copy(alpha = alpha) else palette.surfaceElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                if (mins > 0) Text("${mins}m", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }

    val screenTimeCard: @Composable () -> Unit = {
        GlassCard(contentPadding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = palette.accentSecondary)
                Text("Private Tablet Screen Time (Today)", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            Spacer(Modifier.height(8.dp))
            if (!hasUsage) {
                Text(
                    "Enable Usage Access in Settings → Permissions to see real Productive vs. Distracting app usage from your tablet.",
                    color = palette.warning,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else if (todayApps.isEmpty()) {
                Text("No app usage recorded yet today.", color = palette.textSecondary)
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = palette.accent.copy(alpha = 0.14f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Productive", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                            Text(UsageStatsHelper.formatDuration(productiveMin), style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                        }
                    }
                    Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = palette.danger.copy(alpha = 0.14f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Distracting", style = MaterialTheme.typography.labelMedium, color = palette.danger)
                            Text(UsageStatsHelper.formatDuration(distractingMin), style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    todayApps.take(10).forEach { entry ->
                        val cat = categoryMap[entry.packageName] ?: AppCategory.NEUTRAL
                        val c = when (cat) {
                            AppCategory.PRODUCTIVE -> palette.accent
                            AppCategory.DISTRACTING -> palette.danger
                            AppCategory.NEUTRAL -> palette.textSecondary
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(entry.label, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                            Text(UsageStatsHelper.formatDuration(entry.totalMinutes), style = MaterialTheme.typography.bodyMedium, color = c, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    val recentBlocksCard: @Composable () -> Unit = {
        GlassCard(contentPadding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = palette.danger)
                Text("Recent Blocked Distractions", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            Spacer(Modifier.height(8.dp))
            if (state.recentBlocks.isEmpty()) {
                Text("Nothing blocked yet — distractions stopped by Cypher appear here.", color = palette.textSecondary)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.recentBlocks.take(8).forEach { ev ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surfaceElevated.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, palette.surfaceBorder)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text(ev.source, style = MaterialTheme.typography.titleMedium, color = palette.danger)
                                Text(ev.reason, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }

    val headerTrailing: (@Composable () -> Unit)? = if (pinRequired) {
        {
            OutlinedButton(onClick = { unlocked = false }, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(s.lockNowBtn)
            }
        }
    } else null

    BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp)) {
        val isWide = maxWidth >= 820.dp
        if (isWide) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionHeader("Insights & Streaks", "Owner-only screen-time reports & midnight-accurate focus streaks", trailing = headerTrailing)
                statsRow()
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        weeklyChartCard()
                        streakHeatmapCard()
                        tagBreakdownCard()
                    }
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        screenTimeCard()
                        recentBlocksCard()
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionHeader("Insights & Streaks", "Owner-only stats & midnight-accurate streaks", trailing = headerTrailing)
                statsRow()
                weeklyChartCard()
                streakHeatmapCard()
                screenTimeCard()
                tagBreakdownCard()
                recentBlocksCard()
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, contentPadding = 14.dp, borderColor = color.copy(alpha = 0.35f)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = color)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = LocalFocusPalette.current.textPrimary, fontWeight = FontWeight.Bold)
    }
}

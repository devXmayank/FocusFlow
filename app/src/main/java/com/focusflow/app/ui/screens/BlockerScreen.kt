package com.focusflow.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focusflow.app.data.AppCategory
import com.focusflow.app.data.AppDataState
import com.focusflow.app.data.AppRule
import com.focusflow.app.data.FocusRepository
import com.focusflow.app.data.WebsiteMode
import com.focusflow.app.ui.components.GlassCard
import com.focusflow.app.ui.components.SectionHeader
import com.focusflow.app.ui.components.StatusPill
import com.focusflow.app.ui.theme.LocalFocusPalette
import com.focusflow.app.util.InstalledAppInfo
import com.focusflow.app.util.UsageStatsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun BlockerScreen(state: AppDataState) {
    val context = LocalContext.current
    val limitsLocked = FocusRepository.isLimitsLocked(state)
    val webLocked = FocusRepository.isWebsiteStrictLocked(state)

    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var todayUsage by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var searchQuery by remember { mutableStateOf("") }
    var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Blocked, 2=Limited
    var editingApp by remember { mutableStateOf<AppRule?>(null) }
    var showWebsiteLockDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val apps = UsageStatsHelper.getLaunchableApps(context)
            val usage = UsageStatsHelper.getTodayUsageMap(context)
            installedApps = apps
            todayUsage = usage

            // Seed default rules once for known apps present on the tablet
            val existing = FocusRepository.state.value.appRules.associateBy { it.packageName }
            if (existing.isEmpty() && apps.isNotEmpty()) {
                val seeded = apps.mapNotNull { info ->
                    val distracting = UsageStatsHelper.isLikelyDistracting(info.packageName)
                    val productive = UsageStatsHelper.isLikelyProductive(info.packageName)
                    if (distracting || productive) {
                        AppRule(
                            packageName = info.packageName,
                            label = info.label,
                            blockedInSession = distracting,
                            dailyLimitMinutes = 0,
                            category = if (distracting) AppCategory.DISTRACTING else AppCategory.PRODUCTIVE
                        )
                    } else null
                }
                if (seeded.isNotEmpty()) {
                    FocusRepository.update { it.copy(appRules = seeded) }
                }
            }
        }
    }

    val ruleMap = remember(state.appRules) { state.appRules.associateBy { it.packageName } }
    val filteredApps = remember(installedApps, ruleMap, searchQuery, filterTab) {
        installedApps
            .filter { searchQuery.isBlank() || it.label.contains(searchQuery, ignoreCase = true) }
            .filter {
                val rule = ruleMap[it.packageName]
                when (filterTab) {
                    1 -> rule?.blockedInSession == true
                    2 -> (rule?.dailyLimitMinutes ?: 0) > 0
                    else -> true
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
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Left Pane: Reels/Shorts Blocker + Tablet Guards + Website Study Mode
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(
                        title = "Distraction Blocker",
                        subtitle = "All blocking rules unlocked — runs 100% on your tablet"
                    )
                    ShortFormBlockerCard(state = state, limitsLocked = limitsLocked)
                    WebsiteBlockerCard(
                        state = state,
                        webLocked = webLocked,
                        onOpenLockDialog = { showWebsiteLockDialog = true }
                    )
                }

                // Right Pane: Installed Apps & Daily Budgets
                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    InstalledAppsBlockerCard(
                        apps = filteredApps,
                        ruleMap = ruleMap,
                        todayUsage = todayUsage,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        filterTab = filterTab,
                        onFilterChange = { filterTab = it },
                        limitsLocked = limitsLocked,
                        onEditLimit = { rule -> editingApp = rule }
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionHeader(
                    title = "Distraction Blocker",
                    subtitle = "All blocking rules unlocked — runs 100% on your tablet"
                )
                ShortFormBlockerCard(state = state, limitsLocked = limitsLocked)
                WebsiteBlockerCard(
                    state = state,
                    webLocked = webLocked,
                    onOpenLockDialog = { showWebsiteLockDialog = true }
                )
                InstalledAppsBlockerCard(
                    apps = filteredApps,
                    ruleMap = ruleMap,
                    todayUsage = todayUsage,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    filterTab = filterTab,
                    onFilterChange = { filterTab = it },
                    limitsLocked = limitsLocked,
                    onEditLimit = { rule -> editingApp = rule }
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    editingApp?.let { rule ->
        DailyLimitDialog(
            rule = rule,
            usedToday = todayUsage[rule.packageName] ?: 0,
            onDismiss = { editingApp = null },
            onSave = { minutes, category ->
                FocusRepository.update { st ->
                    val existing = st.appRules.toMutableList()
                    val idx = existing.indexOfFirst { it.packageName == rule.packageName }
                    val updated = rule.copy(dailyLimitMinutes = minutes, category = category)
                    if (idx >= 0) existing[idx] = updated else existing.add(updated)
                    st.copy(appRules = existing)
                }
                editingApp = null
            }
        )
    }

    if (showWebsiteLockDialog) {
        StrictWebsiteLockDialog(
            onDismiss = { showWebsiteLockDialog = false },
            onCommitHours = { hours ->
                val until = System.currentTimeMillis() + hours * 3_600_000L
                FocusRepository.update { st ->
                    st.copy(websiteSettings = st.websiteSettings.copy(strictLockUntilMillis = until, enabled = true))
                }
                showWebsiteLockDialog = false
            }
        )
    }
}

@Composable
private fun ShortFormBlockerCard(state: AppDataState, limitsLocked: Boolean) {
    val palette = LocalFocusPalette.current
    val sf = state.shortForm

    GlassCard(contentPadding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Block, contentDescription = null, tint = palette.danger)
            Text("Reels, Shorts & Tablet Guards", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Stops infinite-scroll feeds while keeping messages, search & normal apps usable.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
        Spacer(Modifier.height(10.dp))

        BlockerSwitchRow("YouTube Shorts", "Block Shorts tab & vertical feed", sf.blockYouTubeShorts, !limitsLocked) { v ->
            FocusRepository.update { it.copy(shortForm = it.shortForm.copy(blockYouTubeShorts = v)) }
        }
        BlockerSwitchRow("Instagram Reels", "Block Reels while keeping DMs", sf.blockInstagramReels, !limitsLocked) { v ->
            FocusRepository.update { it.copy(shortForm = it.shortForm.copy(blockInstagramReels = v)) }
        }
        BlockerSwitchRow("Facebook Reels", "Block Reels inside Facebook", sf.blockFacebookReels, !limitsLocked) { v ->
            FocusRepository.update { it.copy(shortForm = it.shortForm.copy(blockFacebookReels = v)) }
        }
        BlockerSwitchRow("Snapchat Spotlight", "Block Spotlight while keeping chats", sf.blockSnapchatSpotlight, !limitsLocked) { v ->
            FocusRepository.update { it.copy(shortForm = it.shortForm.copy(blockSnapchatSpotlight = v)) }
        }
        BlockerSwitchRow("Hide YouTube Home Feed", "Active when YouTube Study Mode is on", sf.blockYouTubeHomeFeed, !limitsLocked) { v ->
            FocusRepository.update { it.copy(shortForm = it.shortForm.copy(blockYouTubeHomeFeed = v)) }
        }
        BlockerSwitchRow("Block Split-Screen & Floating Windows", "Essential anti-bypass protection on tablets", sf.blockFloatingWindows, !limitsLocked) { v ->
            FocusRepository.update { it.copy(shortForm = it.shortForm.copy(blockFloatingWindows = v)) }
        }
        BlockerSwitchRow("Settings Tamper Guard", "Block App Info/Accessibility edits in Strict Mode", sf.blockSettingsDuringStrict, !limitsLocked) { v ->
            FocusRepository.update { it.copy(shortForm = it.shortForm.copy(blockSettingsDuringStrict = v)) }
        }
    }
}

@Composable
private fun WebsiteBlockerCard(
    state: AppDataState,
    webLocked: Boolean,
    onOpenLockDialog: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val ws = state.websiteSettings
    var newDomain by remember { mutableStateOf("") }

    GlassCard(contentPadding = 18.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Public, contentDescription = null, tint = palette.accentSecondary)
                Text("Website & Browser Study Mode", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            Switch(
                checked = ws.enabled,
                enabled = !webLocked,
                onCheckedChange = { v -> FocusRepository.update { it.copy(websiteSettings = it.websiteSettings.copy(enabled = v)) } },
                colors = SwitchDefaults.colors(checkedThumbColor = palette.accentSecondary)
            )
        }
        Text(
            "Works across Chrome, Brave, Edge, Firefox, Samsung Internet, Opera & DuckDuckGo.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = ws.mode == WebsiteMode.BLOCKLIST,
                enabled = !webLocked,
                onClick = { FocusRepository.update { it.copy(websiteSettings = it.websiteSettings.copy(mode = WebsiteMode.BLOCKLIST)) } },
                label = { Text("Blocklist Mode") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.danger.copy(alpha = 0.2f))
            )
            FilterChip(
                selected = ws.mode == WebsiteMode.ALLOWLIST,
                enabled = !webLocked,
                onClick = { FocusRepository.update { it.copy(websiteSettings = it.websiteSettings.copy(mode = WebsiteMode.ALLOWLIST)) } },
                label = { Text("Study Allowlist Only") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent.copy(alpha = 0.2f))
            )
        }

        BlockerSwitchRow("Block Adult Content", "Built-in local adult domain & keyword filter", ws.blockAdultContent, !webLocked) { v ->
            FocusRepository.update { it.copy(websiteSettings = it.websiteSettings.copy(blockAdultContent = v)) }
        }

        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = newDomain,
                onValueChange = { newDomain = it },
                placeholder = { Text(if (ws.mode == WebsiteMode.BLOCKLIST) "e.g. reddit.com" else "e.g. scholar.google.com") },
                singleLine = true,
                enabled = !webLocked,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val cleaned = newDomain.trim().lowercase()
                        .removePrefix("https://").removePrefix("http://").removePrefix("www.")
                        .substringBefore('/')
                    if (cleaned.isNotBlank()) {
                        FocusRepository.update { st ->
                            val cur = st.websiteSettings
                            if (cur.mode == WebsiteMode.BLOCKLIST) {
                                st.copy(websiteSettings = cur.copy(blocklist = (cur.blocklist + cleaned).distinct()))
                            } else {
                                st.copy(websiteSettings = cur.copy(allowlist = (cur.allowlist + cleaned).distinct()))
                            }
                        }
                        newDomain = ""
                    }
                },
                enabled = !webLocked && newDomain.isNotBlank(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add")
            }
        }

        Spacer(Modifier.height(10.dp))
        val items = if (ws.mode == WebsiteMode.BLOCKLIST) ws.blocklist else ws.allowlist
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEach { domain ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surfaceElevated.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, palette.surfaceBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(domain, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        if (!webLocked) {
                            IconButton(
                                onClick = {
                                    FocusRepository.update { st ->
                                        val cur = st.websiteSettings
                                        if (cur.mode == WebsiteMode.BLOCKLIST) {
                                            st.copy(websiteSettings = cur.copy(blocklist = cur.blocklist - domain))
                                        } else {
                                            st.copy(websiteSettings = cur.copy(allowlist = cur.allowlist - domain))
                                        }
                                    }
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        if (webLocked) {
            val hrsLeft = ((ws.strictLockUntilMillis - System.currentTimeMillis()) / 3_600_000L).coerceAtLeast(0)
            val minsLeft = (((ws.strictLockUntilMillis - System.currentTimeMillis()) % 3_600_000L) / 60_000L).coerceAtLeast(1)
            StatusPill(text = "Strict Website Lock active · ${hrsLeft}h ${minsLeft}m left", color = palette.warning)
        } else {
            OutlinedButton(
                onClick = onOpenLockDialog,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Commit Strict Website Lock")
            }
        }
    }
}

@Composable
private fun InstalledAppsBlockerCard(
    apps: List<InstalledAppInfo>,
    ruleMap: Map<String, AppRule>,
    todayUsage: Map<String, Int>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    filterTab: Int,
    onFilterChange: (Int) -> Unit,
    limitsLocked: Boolean,
    onEditLimit: (AppRule) -> Unit
) {
    val palette = LocalFocusPalette.current
    GlassCard(contentPadding = 18.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Apps, contentDescription = null, tint = palette.accent)
                Text("App Blocking & Daily Limits", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            if (limitsLocked) {
                StatusPill(text = "Locked", color = palette.warning)
            }
        }
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text("Search installed tablet apps...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All (${apps.size})", "Blocked", "Limited").forEachIndexed { idx, label ->
                FilterChip(
                    selected = filterTab == idx,
                    onClick = { onFilterChange(idx) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent.copy(alpha = 0.2f))
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (apps.isEmpty()) {
            Text(
                "No matching apps found on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.padding(vertical = 18.dp)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                apps.forEach { app ->
                    val rule = ruleMap[app.packageName] ?: AppRule(app.packageName, app.label)
                    val used = todayUsage[app.packageName] ?: 0
                    val limitReached = rule.dailyLimitMinutes > 0 && used >= rule.dailyLimitMinutes

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !limitsLocked) { onEditLimit(rule) },
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceElevated.copy(alpha = 0.72f),
                        border = BorderStroke(
                            1.dp,
                            when {
                                limitReached -> palette.danger.copy(alpha = 0.6f)
                                rule.blockedInSession -> palette.accent.copy(alpha = 0.4f)
                                else -> palette.surfaceBorder
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = when {
                                    limitReached -> palette.danger
                                    rule.blockedInSession -> palette.accent
                                    else -> palette.textSecondary.copy(alpha = 0.5f)
                                },
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                val detail = buildString {
                                    append("Used ${UsageStatsHelper.formatDuration(used)}")
                                    if (rule.dailyLimitMinutes > 0) append(" / Limit ${UsageStatsHelper.formatDuration(rule.dailyLimitMinutes)}")
                                    append(" · ${rule.category.name.lowercase().replaceFirstChar { it.uppercase() }}")
                                }
                                Text(
                                    detail,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (limitReached) palette.danger else palette.textSecondary
                                )
                            }
                            Switch(
                                checked = rule.blockedInSession,
                                enabled = !limitsLocked,
                                onCheckedChange = { checked ->
                                    FocusRepository.update { st ->
                                        val list = st.appRules.toMutableList()
                                        val idx = list.indexOfFirst { it.packageName == app.packageName }
                                        val updated = rule.copy(blockedInSession = checked)
                                        if (idx >= 0) list[idx] = updated else list.add(updated)
                                        st.copy(appRules = list)
                                    }
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = palette.accent)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockerSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalFocusPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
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
            colors = SwitchDefaults.colors(checkedThumbColor = palette.accent)
        )
    }
}

@Composable
private fun DailyLimitDialog(
    rule: AppRule,
    usedToday: Int,
    onDismiss: () -> Unit,
    onSave: (Int, AppCategory) -> Unit
) {
    val palette = LocalFocusPalette.current
    var limitMin by remember { mutableIntStateOf(rule.dailyLimitMinutes) }
    var category by remember { mutableStateOf(rule.category) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(rule.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Used today: ${UsageStatsHelper.formatDuration(usedToday)}", color = palette.textSecondary)
                Text(
                    if (limitMin == 0) "Daily limit: Off" else "Daily limit: ${UsageStatsHelper.formatDuration(limitMin)}",
                    fontWeight = FontWeight.SemiBold
                )
                Slider(
                    value = limitMin.toFloat(),
                    onValueChange = { limitMin = (it.toInt() / 5) * 5 },
                    valueRange = 0f..240f,
                    colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                )
                Text("Category for Screen Time Insights:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppCategory.entries.forEach { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(c.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(limitMin, category) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF041311))
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun StrictWebsiteLockDialog(
    onDismiss: () -> Unit,
    onCommitHours: (Int) -> Unit
) {
    val palette = LocalFocusPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Commit Strict Website Lock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Once committed, website blocking rules cannot be weakened or disabled until the lock timer finishes.")
                listOf(1 to "1 Hour", 6 to "6 Hours", 24 to "24 Hours", 72 to "3 Days", 168 to "7 Days").forEach { (h, label) ->
                    OutlinedButton(
                        onClick = { onCommitHours(h) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Lock for $label", color = palette.warning, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

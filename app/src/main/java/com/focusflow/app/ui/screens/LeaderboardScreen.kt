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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PersonAdd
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.focusflow.app.data.AppDataState
import com.focusflow.app.data.FocusGroup
import com.focusflow.app.data.FocusRepository
import com.focusflow.app.data.GroupMember
import com.focusflow.app.ui.components.CypherMascot
import com.focusflow.app.ui.components.GlassCard
import com.focusflow.app.ui.components.SectionHeader
import com.focusflow.app.ui.components.StatusPill
import com.focusflow.app.ui.theme.LocalFocusPalette
import com.focusflow.app.util.UsageStatsHelper
import java.util.UUID

@Composable
fun LeaderboardScreen(state: AppDataState) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current

    LaunchedEffect(state.sessions.size, state.userName) {
        FocusRepository.syncYouIntoGroups()
    }

    var selectedGroupId by remember(state.groups.size) { mutableStateOf(state.groups.firstOrNull()?.id ?: "") }
    var rankPeriod by remember { mutableIntStateOf(0) } // 0 = Today, 1 = 7 Days, 2 = Streak
    var showCreateGroup by remember { mutableStateOf(false) }
    var showAddFriendCode by remember { mutableStateOf(false) }

    val activeGroup = state.groups.firstOrNull { it.id == selectedGroupId } ?: state.groups.firstOrNull()
    val sortedMembers = remember(activeGroup, rankPeriod) {
        val list = activeGroup?.members ?: emptyList()
        when (rankPeriod) {
            0 -> list.sortedWith(compareByDescending<GroupMember> { it.focusMinutesToday }.thenByDescending { it.streakDays })
            1 -> list.sortedWith(compareByDescending<GroupMember> { it.focusMinutesWeek }.thenByDescending { it.streakDays })
            else -> list.sortedWith(compareByDescending<GroupMember> { it.streakDays }.thenByDescending { it.focusMinutesWeek })
        }
    }
    val myRank = sortedMembers.indexOfFirst { it.isYou }.let { if (it >= 0) it + 1 else 1 }
    val myScoreCode = FocusRepository.encodeMyScoreCode(state)

    val leaderboardCard: @Composable () -> Unit = {
        GlassCard(contentPadding = 20.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = palette.warning)
                    Text(activeGroup?.name ?: "Leaderboard", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                }
                StatusPill(text = "Rank #$myRank", color = palette.accent)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Today", "This Week", "Streak").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = rankPeriod == idx,
                        onClick = { rankPeriod = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accent.copy(alpha = 0.2f),
                            selectedLabelColor = palette.accent
                        )
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Podium for top 3 when at least 2 members
            if (sortedMembers.size >= 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    val order = if (sortedMembers.size >= 3) listOf(1, 0, 2) else listOf(1, 0)
                    order.forEach { idx ->
                        val member = sortedMembers[idx]
                        val medalColor = when (idx) {
                            0 -> Color(0xFFFBBF24) // gold
                            1 -> Color(0xFFCBD5E1) // silver
                            else -> Color(0xFFD97706) // bronze
                        }
                        val podiumHeight = when (idx) {
                            0 -> 112.dp
                            1 -> 88.dp
                            else -> 72.dp
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                if (member.isYou) "You" else member.name.substringBefore(" "),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (member.isYou) palette.accent else palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(podiumHeight),
                                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 8.dp, bottomEnd = 8.dp),
                                color = medalColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.5.dp, medalColor.copy(alpha = 0.65f))
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(6.dp)
                                ) {
                                    Text("#${idx + 1}", style = MaterialTheme.typography.titleLarge, color = medalColor, fontWeight = FontWeight.Bold)
                                    Text(
                                        metricLabel(member, rankPeriod),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // Full Ranked List
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sortedMembers.forEachIndexed { idx, member ->
                    val rankColor = when (idx) {
                        0 -> Color(0xFFFBBF24)
                        1 -> Color(0xFFCBD5E1)
                        2 -> Color(0xFFD97706)
                        else -> palette.textSecondary
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (member.isYou) palette.accent.copy(alpha = 0.14f) else palette.surfaceElevated.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, if (member.isYou) palette.accent.copy(alpha = 0.55f) else palette.surfaceBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(rankColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("#${idx + 1}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = rankColor)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (member.isYou) "${member.name} (You)" else member.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (member.isYou) palette.accent else palette.textPrimary
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(member.goalTag, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                                    Text("·", color = palette.textSecondary)
                                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = palette.warning, modifier = Modifier.size(14.dp))
                                    Text("${member.streakDays}d", style = MaterialTheme.typography.labelMedium, color = palette.warning)
                                }
                            }
                            Text(
                                metricLabel(member, rankPeriod),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (!member.isYou && activeGroup != null) {
                                IconButton(
                                    onClick = {
                                        FocusRepository.update { st ->
                                            st.copy(groups = st.groups.map { g ->
                                                if (g.id == activeGroup.id) g.copy(members = g.members.filterNot { it.id == member.id }) else g
                                            })
                                        }
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            if (sortedMembers.size == 1) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CypherMascot(size = 48.dp)
                    Text(
                        "Study with friends! Copy your score code below, send it on WhatsApp/Discord, and paste your friend's code to compete live with zero servers or accounts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    val shareAndSquadsCard: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            GlassCard(contentPadding = 18.dp, borderColor = palette.accentSecondary.copy(alpha = 0.4f)) {
                Text("Your Shareable Score Code", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "No cloud account needed — friends paste this code in their FocusFlow app to update your rank.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = myScoreCode,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("FocusFlow Score Code", myScoreCode))
                            Toast.makeText(context, "Score code copied!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = if (palette.isDark) Color(0xFF041311) else Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy Code", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showAddFriendCode = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Friend")
                    }
                }
            }

            GlassCard(contentPadding = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Group, contentDescription = null, tint = palette.accent)
                        Text("Study Boards", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    }
                    TextButton(onClick = { showCreateGroup = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("New")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.groups.forEach { g ->
                        val selected = g.id == activeGroup?.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedGroupId = g.id },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) palette.accent.copy(alpha = 0.16f) else palette.surfaceElevated.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, if (selected) palette.accent else palette.surfaceBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(g.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text("${g.members.size} member${if (g.members.size == 1) "" else "s"} · ${g.goalLabel}", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                                }
                                Text("Code: ${g.inviteCode}", style = MaterialTheme.typography.labelMedium, color = palette.accentSecondary)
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
                SectionHeader("Leaderboard", "Compete with study friends via instant score codes — 100% free & private")
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Column(modifier = Modifier.weight(1.1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                        leaderboardCard()
                    }
                    Column(modifier = Modifier.weight(0.9f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                        shareAndSquadsCard()
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionHeader("Leaderboard", "Compete with friends via instant score codes")
                leaderboardCard()
                shareAndSquadsCard()
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showCreateGroup) {
        var gName by remember { mutableStateOf("") }
        var gGoal by remember { mutableStateOf("Weekly Focus Challenge") }
        AlertDialog(
            onDismissRequest = { showCreateGroup = false },
            title = { Text("Create Study Board") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = gName, onValueChange = { gName = it }, label = { Text("Board Name") }, singleLine = true)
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
                                goalLabel = gGoal.ifBlank { "Focus Challenge" },
                                members = listOf(GroupMember("you", state.userName, todayMin, weekMin, streak, isYou = true, goalTag = state.examGoal))
                            )
                            FocusRepository.update { it.copy(groups = it.groups + newGroup) }
                            selectedGroupId = newGroup.id
                            showCreateGroup = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF041311))
                ) { Text("Create", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showCreateGroup = false }) { Text("Cancel") } }
        )
    }

    if (showAddFriendCode && activeGroup != null) {
        var codeInput by remember { mutableStateOf("") }
        var manualName by remember { mutableStateOf("") }
        var manualMins by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddFriendCode = false },
            title = { Text("Add or Update Friend") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Option A: Paste a friend's FF2-... score code", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                    OutlinedTextField(value = codeInput, onValueChange = { codeInput = it }, label = { Text("FF2-...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Option B: Or enter manually", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    OutlinedTextField(value = manualName, onValueChange = { manualName = it }, label = { Text("Friend Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = manualMins, onValueChange = { manualMins = it.filter(Char::isDigit) }, label = { Text("Focus Today (minutes)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val imported = if (codeInput.isNotBlank()) {
                            FocusRepository.parseScoreCode(codeInput)
                        } else if (manualName.isNotBlank()) {
                            val m = manualMins.toIntOrNull() ?: 0
                            GroupMember(
                                id = "friend_${manualName.trim().lowercase().replace(Regex("[^a-z0-9]"), "")}",
                                name = manualName.trim(),
                                focusMinutesToday = m,
                                focusMinutesWeek = m,
                                streakDays = if (m > 0) 1 else 0,
                                isYou = false,
                                goalTag = "Study",
                                updatedAtMillis = System.currentTimeMillis()
                            )
                        } else null

                        if (imported != null) {
                            FocusRepository.update { st ->
                                st.copy(groups = st.groups.map { g ->
                                    if (g.id != activeGroup.id) g else {
                                        val existingIdx = g.members.indexOfFirst { it.id == imported.id && !it.isYou }
                                        val nextList = g.members.toMutableList()
                                        if (existingIdx >= 0) nextList[existingIdx] = imported else nextList.add(imported)
                                        g.copy(members = nextList)
                                    }
                                })
                            }
                            Toast.makeText(context, "Added ${imported.name} to leaderboard!", Toast.LENGTH_SHORT).show()
                            showAddFriendCode = false
                        } else {
                            Toast.makeText(context, "Enter a valid FF2- code or name", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF041311))
                ) { Text("Add", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAddFriendCode = false }) { Text("Cancel") } }
        )
    }
}

private fun metricLabel(m: GroupMember, period: Int): String = when (period) {
    0 -> UsageStatsHelper.formatDuration(m.focusMinutesToday)
    1 -> UsageStatsHelper.formatDuration(m.focusMinutesWeek)
    else -> "${m.streakDays}d streak"
}

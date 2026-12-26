package com.focusflow.app.ui.screens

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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focusflow.app.data.AppDataState
import com.focusflow.app.data.FocusRepository
import com.focusflow.app.data.StudySchedule
import com.focusflow.app.ui.components.GlassCard
import com.focusflow.app.ui.components.SectionHeader
import com.focusflow.app.ui.components.StatusPill
import com.focusflow.app.ui.theme.LocalFocusPalette
import java.time.LocalDate
import java.util.UUID

@Composable
fun ScheduleScreen(state: AppDataState) {
    val palette = LocalFocusPalette.current
    var showCreateDialog by remember { mutableStateOf(false) }
    val activeNow = FocusRepository.activeScheduleNow(state)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        val isWide = maxWidth >= 820.dp
        val header: @Composable () -> Unit = {
            SectionHeader(
                title = "Study Schedule",
                subtitle = "Unlimited repeating focus windows — auto-blocks distractions when they begin",
                trailing = {
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = if (palette.isDark) Color(0xFF041311) else Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Block", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        val listCard: @Composable () -> Unit = {
            GlassCard(contentPadding = 18.dp) {
                if (activeNow != null) {
                    StatusPill(text = "Active right now: ${activeNow.title}", color = palette.accent)
                    Spacer(Modifier.height(10.dp))
                }
                if (state.schedules.isEmpty()) {
                    Text(
                        "No schedules yet. Tap 'New Block' to auto-lock distractions during study hours.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.schedules.forEach { sched ->
                            ScheduleItemCard(
                                sched = sched,
                                tagName = state.tags.firstOrNull { it.id == sched.tagId }?.name ?: "Study",
                                onToggle = { enabled ->
                                    FocusRepository.update { st ->
                                        st.copy(schedules = st.schedules.map { if (it.id == sched.id) it.copy(enabled = enabled) else it })
                                    }
                                },
                                onDelete = {
                                    FocusRepository.update { st ->
                                        st.copy(schedules = st.schedules.filterNot { it.id == sched.id })
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        val weeklyGridCard: @Composable () -> Unit = {
            WeeklyCalendarGrid(schedules = state.schedules)
        }

        if (isWide) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                header()
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) { listCard() }
                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) { weeklyGridCard() }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                header()
                listCard()
                weeklyGridCard()
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showCreateDialog) {
        CreateScheduleDialog(
            state = state,
            onDismiss = { showCreateDialog = false },
            onSave = { sched ->
                FocusRepository.update { it.copy(schedules = it.schedules + sched) }
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun ScheduleItemCard(
    sched: StudySchedule,
    tagName: String,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val timeRange = String.format("%02d:%02d – %02d:%02d", sched.startHour, sched.startMinute, sched.endHour, sched.endMinute)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surfaceElevated.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, if (sched.enabled) palette.accent.copy(alpha = 0.45f) else palette.surfaceBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = if (sched.enabled) palette.accent else palette.textSecondary)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(sched.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Text("$timeRange · $tagName", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
                Switch(
                    checked = sched.enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(checkedThumbColor = palette.accent)
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                (1..7).forEach { day ->
                    val active = day in sched.daysOfWeek
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (active) palette.accent.copy(alpha = 0.22f) else palette.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            FocusRepository.dayShortLabel(day),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) palette.accent else palette.textSecondary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (sched.strictMode) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Strict", tint = palette.accentSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun WeeklyCalendarGrid(schedules: List<StudySchedule>) {
    val palette = LocalFocusPalette.current
    val todayIso = LocalDate.now().dayOfWeek.value
    val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    GlassCard(contentPadding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = palette.accentSecondary)
            Text("Weekly Study Grid", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        }
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            dayNames.forEachIndexed { idx, name ->
                val iso = idx + 1
                val isToday = iso == todayIso
                val daySchedules = schedules.filter { it.enabled && iso in it.daysOfWeek }.sortedBy { it.startHour * 60 + it.startMinute }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isToday) palette.accent.copy(alpha = 0.22f) else palette.surfaceElevated.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, if (isToday) palette.accent else palette.surfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                            Text(
                                name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                color = if (isToday) palette.accent else palette.textSecondary
                            )
                        }
                    }
                    if (daySchedules.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surfaceElevated.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("—", color = palette.textSecondary.copy(alpha = 0.5f))
                        }
                    } else {
                        daySchedules.forEach { s ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.accentSecondary.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, palette.accentSecondary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(6.dp)) {
                                    Text(
                                        String.format("%02d:%02d", s.startHour, s.startMinute),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.accentSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        s.title.take(10),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateScheduleDialog(
    state: AppDataState,
    onDismiss: () -> Unit,
    onSave: (StudySchedule) -> Unit
) {
    val palette = LocalFocusPalette.current
    var title by remember { mutableStateOf("Deep Study Block") }
    var startHour by remember { mutableIntStateOf(16) }
    var endHour by remember { mutableIntStateOf(18) }
    var selectedDays by remember { mutableStateOf(setOf(1, 2, 3, 4, 5)) }
    var strict by remember { mutableStateOf(true) }
    var ytStudy by remember { mutableStateOf(true) }
    var tagId by remember { mutableStateOf(state.tags.firstOrNull()?.id ?: "physics") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Study Schedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Schedule Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Start: ${String.format("%02d:00", startHour)}")
                    TextButton(onClick = { startHour = (startHour + 23) % 24 }) { Text("−") }
                    TextButton(onClick = { startHour = (startHour + 1) % 24 }) { Text("+") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("End:   ${String.format("%02d:00", endHour)}")
                    TextButton(onClick = { endHour = (endHour + 23) % 24 }) { Text("−") }
                    TextButton(onClick = { endHour = (endHour + 1) % 24 }) { Text("+") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..7).forEach { day ->
                        val active = day in selectedDays
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(if (active) palette.accent else palette.surfaceElevated)
                                .clickable {
                                    selectedDays = if (active) selectedDays - day else selectedDays + day
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                FocusRepository.dayShortLabel(day),
                                color = if (active) Color(0xFF041311) else palette.textSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Strict Mode lock")
                    Switch(checked = strict, onCheckedChange = { strict = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("YouTube Study Mode")
                    Switch(checked = ytStudy, onCheckedChange = { ytStudy = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.tags.take(3).forEach { t ->
                        FilterChip(selected = tagId == t.id, onClick = { tagId = t.id }, label = { Text(t.name) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && selectedDays.isNotEmpty()) {
                        onSave(
                            StudySchedule(
                                id = UUID.randomUUID().toString().take(8),
                                title = title.trim(),
                                tagId = tagId,
                                startHour = startHour,
                                startMinute = 0,
                                endHour = endHour,
                                endMinute = 0,
                                daysOfWeek = selectedDays,
                                enabled = true,
                                strictMode = strict,
                                youtubeStudyMode = ytStudy,
                                blockWebsites = true
                            )
                        )
                    }
                },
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

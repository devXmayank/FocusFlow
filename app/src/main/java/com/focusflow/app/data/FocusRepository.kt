package com.focusflow.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

object FocusRepository {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    private lateinit var storageFile: File
    private val _state = MutableStateFlow(AppDataState())
    val state: StateFlow<AppDataState> = _state.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (::storageFile.isInitialized) return
        val appCtx = context.applicationContext
        storageFile = File(appCtx.filesDir, "focusflow_state.json")
        if (storageFile.exists()) {
            try {
                val raw = storageFile.readText()
                val loaded = json.decodeFromString<AppDataState>(raw)
                _state.value = resetDailyCountersIfNeeded(loaded)
            } catch (_: Exception) {
                _state.value = resetDailyCountersIfNeeded(AppDataState())
                persist()
            }
        } else {
            _state.value = resetDailyCountersIfNeeded(AppDataState())
            persist()
        }
    }

    fun todayKey(): String = LocalDate.now().format(dateFormatter)

    private fun resetDailyCountersIfNeeded(current: AppDataState): AppDataState {
        val today = todayKey()
        return if (current.lastResetDateKey != today) {
            current.copy(
                blockedCountToday = 0,
                lastResetDateKey = today
            )
        } else {
            current
        }
    }

    fun update(transform: (AppDataState) -> AppDataState) {
        _state.update { current ->
            val updated = resetDailyCountersIfNeeded(transform(current))
            updated
        }
        persist()
    }

    @Synchronized
    private fun persist() {
        if (!::storageFile.isInitialized) return
        try {
            val encoded = json.encodeToString(_state.value)
            val tmp = File(storageFile.parentFile, "focusflow_state.tmp")
            tmp.writeText(encoded)
            tmp.renameTo(storageFile)
        } catch (_: Exception) {
            // Avoid crashing background service on disk issue
        }
    }

    fun exportJson(): String = json.encodeToString(_state.value)

    fun importJson(raw: String): Boolean {
        return try {
            val decoded = json.decodeFromString<AppDataState>(raw)
            _state.value = resetDailyCountersIfNeeded(decoded)
            persist()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun recordCompletedSession(
        tagId: String,
        tagName: String,
        mode: TimerMode,
        startedAtMillis: Long,
        durationMinutes: Int,
        completedStrict: Boolean
    ) {
        if (durationMinutes <= 0) return
        val record = FocusSessionRecord(
            id = UUID.randomUUID().toString(),
            tagId = tagId,
            tagName = tagName,
            mode = mode,
            startedAtMillis = if (startedAtMillis > 0) startedAtMillis else System.currentTimeMillis(),
            durationMinutes = durationMinutes,
            completedStrict = completedStrict,
            dateKey = todayKey()
        )
        update { st ->
            val updatedSessions = (st.sessions + record).takeLast(1500)
            val todayMin = focusMinutesForDate(updatedSessions, todayKey())
            val weekMin = focusMinutesLastNDays(updatedSessions, 7)
            val streak = calculateStreak(updatedSessions, st.streakMinMinutes)
            val updatedGroups = st.groups.map { grp ->
                grp.copy(
                    members = grp.members.map { m ->
                        if (m.isYou) m.copy(
                            focusMinutesToday = todayMin,
                            focusMinutesWeek = weekMin,
                            streakDays = streak
                        ) else m
                    }
                )
            }
            st.copy(sessions = updatedSessions, groups = updatedGroups)
        }
    }

    fun recordBlockEvent(source: String, reason: String) {
        update { st ->
            val event = BlockEvent(System.currentTimeMillis(), source, reason)
            st.copy(
                blockedCountToday = st.blockedCountToday + 1,
                recentBlocks = (listOf(event) + st.recentBlocks).take(60)
            )
        }
    }

    fun activeScheduleNow(st: AppDataState = _state.value): StudySchedule? {
        val now = LocalTime.now()
        val nowMinutes = now.hour * 60 + now.minute
        val isoDay: Int = LocalDate.now().dayOfWeek.value // 1=Mon .. 7=Sun
        return st.schedules.firstOrNull { sched ->
            if (!sched.enabled || isoDay !in sched.daysOfWeek) return@firstOrNull false
            val startMin = sched.startHour * 60 + sched.startMinute
            val endMin = sched.endHour * 60 + sched.endMinute
            if (startMin <= endMin) {
                nowMinutes in startMin until endMin
            } else {
                // Overnight window
                nowMinutes >= startMin || nowMinutes < endMin
            }
        }
    }

    fun isStrictLocked(st: AppDataState = _state.value): Boolean {
        val now = System.currentTimeMillis()
        val timerStrict = st.activeTimer.isRunning && st.activeTimer.strictMode &&
            (st.activeTimer.endsAtMillis == 0L || now < st.activeTimer.endsAtMillis)
        val scheduleStrict = activeScheduleNow(st)?.strictMode == true
        return timerStrict || scheduleStrict
    }

    fun isLimitsLocked(st: AppDataState = _state.value): Boolean {
        val now = System.currentTimeMillis()
        return isStrictLocked(st) || now < st.strictLimitsUntilMillis
    }

    fun isWebsiteStrictLocked(st: AppDataState = _state.value): Boolean {
        return System.currentTimeMillis() < st.websiteSettings.strictLockUntilMillis
    }

    fun focusMinutesForDate(sessions: List<FocusSessionRecord>, dateKey: String): Int =
        sessions.filter { it.dateKey == dateKey }.sumOf { it.durationMinutes }

    fun focusMinutesLastNDays(sessions: List<FocusSessionRecord>, days: Int): Int {
        val today = LocalDate.now()
        val allowed = (0 until days).map { today.minusDays(it.toLong()).format(dateFormatter) }.toSet()
        return sessions.filter { it.dateKey in allowed }.sumOf { it.durationMinutes }
    }

    fun calculateStreak(sessions: List<FocusSessionRecord>, minMinutesPerDay: Int): Int {
        val threshold = minMinutesPerDay.coerceAtLeast(1)
        val byDate = sessions.groupBy { it.dateKey }.mapValues { it.value.sumOf { r -> r.durationMinutes } }
        var streak = 0
        var cursor = LocalDate.now()
        // If today doesn't yet meet goal, check if yesterday keeps the streak alive
        val todayKey = cursor.format(dateFormatter)
        if ((byDate[todayKey] ?: 0) < threshold) {
            cursor = cursor.minusDays(1)
        }
        while (true) {
            val key = cursor.format(dateFormatter)
            if ((byDate[key] ?: 0) >= threshold) {
                streak++
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }
        return streak
    }

    fun calculateLongestStreak(sessions: List<FocusSessionRecord>, minMinutesPerDay: Int): Int {
        val threshold = minMinutesPerDay.coerceAtLeast(1)
        val qualifyingDates = sessions
            .groupBy { it.dateKey }
            .filterValues { it.sumOf { r -> r.durationMinutes } >= threshold }
            .keys
            .mapNotNull { runCatching { LocalDate.parse(it, dateFormatter) }.getOrNull() }
            .sorted()
        if (qualifyingDates.isEmpty()) return 0
        var longest = 1
        var current = 1
        for (i in 1 until qualifyingDates.size) {
            if (qualifyingDates[i] == qualifyingDates[i - 1].plusDays(1)) {
                current++
                if (current > longest) longest = current
            } else {
                current = 1
            }
        }
        return longest
    }

    fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars.random() }.joinToString("")
    }

    fun dayShortLabel(isoDay: Int): String = when (DayOfWeek.of(isoDay)) {
        DayOfWeek.MONDAY -> "M"
        DayOfWeek.TUESDAY -> "T"
        DayOfWeek.WEDNESDAY -> "W"
        DayOfWeek.THURSDAY -> "T"
        DayOfWeek.FRIDAY -> "F"
        DayOfWeek.SATURDAY -> "S"
        DayOfWeek.SUNDAY -> "S"
    }
}

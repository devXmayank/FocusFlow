package com.focusflow.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.UUID

object FocusRepository {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private const val PIN_SALT = "focusflow_cypher_owner_salt_v2"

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
                // Clean up stale active timer if endsAtMillis already passed while app was closed
                val now = System.currentTimeMillis()
                val fixedTimer = if (loaded.activeTimer.mode == TimerMode.STOPWATCH && loaded.activeTimer.strictMode) {
                    loaded.activeTimer.copy(strictMode = false)
                } else if (loaded.activeTimer.isRunning &&
                    loaded.activeTimer.mode != TimerMode.STOPWATCH &&
                    loaded.activeTimer.endsAtMillis > 0L &&
                    now >= loaded.activeTimer.endsAtMillis
                ) {
                    loaded.activeTimer.copy(
                        isRunning = false,
                        isPaused = false,
                        remainingSeconds = loaded.activeTimer.plannedDurationSeconds,
                        elapsedSeconds = 0,
                        endsAtMillis = 0L
                    )
                } else {
                    loaded.activeTimer
                }
                _state.value = resetDailyCountersIfNeeded(loaded.copy(activeTimer = fixedTimer))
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
            resetDailyCountersIfNeeded(transform(current))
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
            // Avoid crashing background service on disk error
        }
    }

    fun setTheme(themeId: FocusThemeId) {
        update { st ->
            st.copy(
                themeId = themeId,
                lastDarkThemeId = if (themeId.isDark) themeId else st.lastDarkThemeId,
                lastLightThemeId = if (!themeId.isDark) themeId else st.lastLightThemeId
            )
        }
    }

    fun toggleDarkLightMode() {
        val st = _state.value
        val target = if (st.themeId.isDark) st.lastLightThemeId else st.lastDarkThemeId
        setTheme(target)
    }

    fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("$PIN_SALT:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyOwnerPin(pin: String, st: AppDataState = _state.value): Boolean {
        if (st.ownerStatsPinHash.isBlank()) return true
        return hashPin(pin.trim()) == st.ownerStatsPinHash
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

    /**
     * Generates a compact shareable leaderboard score code for friends to import.
     * Format: FF2|<base64(name|todayMin|weekMin|streak|goal)>
     */
    fun encodeMyScoreCode(st: AppDataState = _state.value): String {
        val todayMin = focusMinutesForDate(st.sessions, todayKey())
        val weekMin = focusMinutesLastNDays(st.sessions, 7)
        val streak = calculateStreak(st.sessions, st.streakMinMinutes)
        val cleanName = st.userName.replace("|", " ").trim().ifBlank { "Scholar" }
        val cleanGoal = st.examGoal.replace("|", " ").trim().ifBlank { "Study" }
        val payload = "$cleanName|$todayMin|$weekMin|$streak|$cleanGoal"
        val b64 = Base64.getUrlEncoder().withoutPadding().encodeToString(payload.toByteArray(Charsets.UTF_8))
        return "FF2-$b64"
    }

    fun parseScoreCode(code: String): GroupMember? {
        return try {
            val trimmed = code.trim()
            val b64 = if (trimmed.startsWith("FF2-")) trimmed.removePrefix("FF2-") else return null
            val decoded = String(Base64.getUrlDecoder().decode(b64), Charsets.UTF_8)
            val parts = decoded.split("|")
            if (parts.size < 4) return null
            val name = parts[0].trim().ifBlank { "Friend" }
            val today = parts[1].toIntOrNull()?.coerceAtLeast(0) ?: 0
            val week = parts[2].toIntOrNull()?.coerceAtLeast(today) ?: today
            val streak = parts[3].toIntOrNull()?.coerceAtLeast(0) ?: 0
            val goal = parts.getOrNull(4)?.trim()?.ifBlank { "Study" } ?: "Study"
            GroupMember(
                id = "friend_${name.lowercase().replace(Regex("[^a-z0-9]"), "")}",
                name = name,
                focusMinutesToday = today,
                focusMinutesWeek = week,
                streakDays = streak,
                isYou = false,
                goalTag = goal,
                updatedAtMillis = System.currentTimeMillis()
            )
        } catch (_: Exception) {
            null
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
        val zone = java.time.ZoneId.systemDefault()
        val nowMillis = System.currentTimeMillis()
        val computedStart = if (startedAtMillis > 0L && startedAtMillis < nowMillis) {
            startedAtMillis
        } else {
            nowMillis - durationMinutes * 60_000L
        }
        val computedEnd = (computedStart + durationMinutes * 60_000L).coerceAtLeast(computedStart + 60_000L)

        var cursor = java.time.Instant.ofEpochMilli(computedStart).atZone(zone).toLocalDateTime()
        val endDt = java.time.Instant.ofEpochMilli(computedEnd).atZone(zone).toLocalDateTime()
        var remainingMinutes = durationMinutes
        val newRecords = mutableListOf<FocusSessionRecord>()

        while (remainingMinutes > 0 && cursor.isBefore(endDt)) {
            val endOfDay = cursor.toLocalDate().plusDays(1).atStartOfDay()
            val sliceEnd = if (endDt.isBefore(endOfDay)) endDt else endOfDay
            val sliceSeconds = java.time.Duration.between(cursor, sliceEnd).seconds.coerceAtLeast(0L)
            var sliceMinutes = ((sliceSeconds + 30L) / 60L).toInt()
            if (sliceMinutes <= 0) sliceMinutes = 1
            if (sliceMinutes > remainingMinutes || sliceEnd == endDt) {
                sliceMinutes = remainingMinutes
            }

            newRecords.add(
                FocusSessionRecord(
                    id = UUID.randomUUID().toString(),
                    tagId = tagId,
                    tagName = tagName,
                    mode = mode,
                    startedAtMillis = cursor.atZone(zone).toInstant().toEpochMilli(),
                    durationMinutes = sliceMinutes,
                    completedStrict = completedStrict,
                    dateKey = cursor.toLocalDate().format(dateFormatter)
                )
            )
            remainingMinutes -= sliceMinutes
            cursor = sliceEnd
        }

        // Safety fallback if rounding left any remainder
        if (newRecords.isEmpty()) {
            newRecords.add(
                FocusSessionRecord(
                    id = UUID.randomUUID().toString(),
                    tagId = tagId,
                    tagName = tagName,
                    mode = mode,
                    startedAtMillis = computedStart,
                    durationMinutes = durationMinutes,
                    completedStrict = completedStrict,
                    dateKey = todayKey()
                )
            )
        }

        update { st ->
            val updatedSessions = (st.sessions + newRecords).takeLast(1500)
            syncGroupsWithSessions(st.copy(sessions = updatedSessions))
        }
    }

    fun syncYouIntoGroups() {
        update { st -> syncGroupsWithSessions(st) }
    }

    private fun syncGroupsWithSessions(st: AppDataState): AppDataState {
        val todayMin = focusMinutesForDate(st.sessions, todayKey())
        val weekMin = focusMinutesLastNDays(st.sessions, 7)
        val streak = calculateStreak(st.sessions, st.streakMinMinutes)
        val updatedGroups = st.groups.map { grp ->
            grp.copy(
                members = grp.members.map { m ->
                    if (m.isYou) m.copy(
                        name = st.userName,
                        focusMinutesToday = todayMin,
                        focusMinutesWeek = weekMin,
                        streakDays = streak,
                        goalTag = st.examGoal,
                        updatedAtMillis = System.currentTimeMillis()
                    ) else m
                }
            )
        }
        return st.copy(groups = updatedGroups)
    }

    fun recordBlockEvent(source: String, reason: String) {
        update { st ->
            val event = BlockEvent(System.currentTimeMillis(), source, reason)
            st.copy(
                blockedCountToday = st.blockedCountToday + 1,
                recentBlocks = (listOf(event) + st.recentBlocks).take(80)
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
                nowMinutes >= startMin || nowMinutes < endMin
            }
        }
    }

    private const val MAX_STRICT_SESSION_MS = 6L * 3_600_000L // Hard 6-hour failsafe cap

    fun isStrictLocked(st: AppDataState = _state.value): Boolean {
        val now = System.currentTimeMillis()
        val t = st.activeTimer
        // Stopwatch is open-ended and MUST NEVER lock Strict Mode permanently!
        val validTimedStrict = t.isRunning &&
            t.strictMode &&
            t.mode != TimerMode.STOPWATCH &&
            t.endsAtMillis > 0L &&
            now < t.endsAtMillis &&
            (t.endsAtMillis - now) <= MAX_STRICT_SESSION_MS
        val scheduleStrict = activeScheduleNow(st)?.strictMode == true
        return validTimedStrict || scheduleStrict
    }

    /**
     * Failsafe rescue: immediately clears ALL active locks, strict timers,
     * limit locks, website locks, and settings guards so a user can NEVER
     * be permanently locked out of their Android tablet.
     */
    fun emergencyUnlockAll() {
        update { st ->
            st.copy(
                activeTimer = st.activeTimer.copy(
                    isRunning = false,
                    isPaused = false,
                    strictMode = false,
                    phase = PomodoroPhase.FOCUS,
                    remainingSeconds = st.activeTimer.plannedDurationSeconds.coerceAtLeast(0),
                    elapsedSeconds = 0,
                    endsAtMillis = 0L
                ),
                strictLimitsUntilMillis = 0L,
                websiteSettings = st.websiteSettings.copy(strictLockUntilMillis = 0L),
                schedules = st.schedules.map { it.copy(strictMode = false) }
            )
        }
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

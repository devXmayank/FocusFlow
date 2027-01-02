package com.focusflow.app.data

import kotlinx.serialization.Serializable

@Serializable
enum class AppLanguage(val displayName: String, val nativeLabel: String) {
    ENGLISH("English", "English"),
    HINDI("Hindi", "हिन्दी"),
    HINGLISH("Hinglish", "Hinglish")
}

@Serializable
enum class TimerMode {
    FOCUS,
    POMODORO,
    STOPWATCH
}

@Serializable
enum class PomodoroPhase {
    FOCUS,
    SHORT_BREAK,
    LONG_BREAK
}

@Serializable
enum class AppCategory {
    DISTRACTING,
    PRODUCTIVE,
    NEUTRAL
}

@Serializable
enum class WebsiteMode {
    BLOCKLIST,
    ALLOWLIST
}

@Serializable
enum class FocusThemeId(
    val displayName: String,
    val description: String,
    val isDark: Boolean
) {
    MIDNIGHT_AURORA("Midnight Aurora", "Deep navy with emerald & cyan glow", true),
    DARK_CHARCOAL("Charcoal Dark", "Clean slate dark mode for everyday focus", true),
    AMOLED_OBSIDIAN("AMOLED Black", "Pure battery-saving black & emerald", true),
    FOREST_RAIN("Forest Rain", "Quiet pine canopy with soft sage light", true),
    LOFI_SUNSET("Lo-fi Sunset", "Warm dusk violet with amber lamp glow", true),
    COSMIC_SPACE("Cosmic Space", "Deep indigo nebula for late-night study", true),
    OCEAN_DEEP("Ocean Deep", "Abyssal teal with crisp aqua focus light", true),
    CLOUD_LIGHT("Cloud Light", "Crisp bright daylight study workspace", false),
    PAPER_MINIMAL("Paper Minimal", "Warm light study parchment & slate ink", false)
}

@Serializable
enum class SoundTrackId(
    val displayName: String,
    val subtitle: String
) {
    NONE("Silence", "Pure quiet focus"),
    RAIN("Gentle Rain", "Soft filtered rainfall"),
    LOFI_PAD("Lo-fi Ambience", "Warm drifting study chords"),
    WHITE_NOISE("White Noise", "Smooth distraction masker"),
    BROWN_NOISE("Deep Focus Noise", "Warm low-pass brownian hum"),
    SPACE_DRONE("Space Drift", "Cosmic harmonic drone"),
    BINAURAL_GAMMA("Binaural 40 Hz", "Gamma focus wave (headphones)"),
    BINAURAL_ALPHA("Binaural 10 Hz", "Alpha calm study (headphones)")
}

@Serializable
data class StudyTag(
    val id: String,
    val name: String,
    val colorHex: Long
)

@Serializable
data class FocusSessionRecord(
    val id: String,
    val tagId: String,
    val tagName: String,
    val mode: TimerMode,
    val startedAtMillis: Long,
    val durationMinutes: Int,
    val completedStrict: Boolean,
    val dateKey: String // yyyy-MM-dd
)

@Serializable
data class AppRule(
    val packageName: String,
    val label: String,
    val blockedInSession: Boolean = false,
    val dailyLimitMinutes: Int = 0, // 0 = no limit
    val category: AppCategory = AppCategory.NEUTRAL
)

@Serializable
data class ShortFormBlockSettings(
    val blockYouTubeShorts: Boolean = true,
    val blockInstagramReels: Boolean = true,
    val blockFacebookReels: Boolean = true,
    val blockSnapchatSpotlight: Boolean = true,
    val blockYouTubeHomeFeed: Boolean = false,
    val blockFloatingWindows: Boolean = true,
    val blockSettingsDuringStrict: Boolean = true
)

@Serializable
data class YouTubeChannel(
    val id: String,
    val name: String,
    val handleOrUrl: String,
    val subject: String = "Study"
)

@Serializable
data class WebsiteSettings(
    val enabled: Boolean = true,
    val mode: WebsiteMode = WebsiteMode.BLOCKLIST,
    val blockAdultContent: Boolean = true,
    val blocklist: List<String> = listOf(
        "instagram.com",
        "tiktok.com",
        "twitter.com",
        "x.com",
        "reddit.com",
        "facebook.com",
        "netflix.com",
        "twitch.tv",
        "pinterest.com"
    ),
    val allowlist: List<String> = listOf(
        "wikipedia.org",
        "khanacademy.org",
        "scholar.google.com",
        "github.com",
        "stackoverflow.com",
        "docs.google.com",
        "ncert.nic.in",
        "coursera.org"
    ),
    val strictLockUntilMillis: Long = 0L
)

@Serializable
data class StudySchedule(
    val id: String,
    val title: String,
    val tagId: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysOfWeek: Set<Int>, // 1 = Monday .. 7 = Sunday
    val enabled: Boolean = true,
    val strictMode: Boolean = true,
    val youtubeStudyMode: Boolean = true,
    val blockWebsites: Boolean = true
)

@Serializable
data class PomodoroSettings(
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val roundsBeforeLongBreak: Int = 4,
    val autoStartNext: Boolean = true
)

@Serializable
data class GroupMember(
    val id: String,
    val name: String,
    val focusMinutesToday: Int,
    val focusMinutesWeek: Int,
    val streakDays: Int,
    val isYou: Boolean = false,
    val goalTag: String = "Study",
    val updatedAtMillis: Long = 0L
)

@Serializable
data class FocusGroup(
    val id: String,
    val name: String,
    val inviteCode: String,
    val goalLabel: String,
    val members: List<GroupMember>
)

@Serializable
data class ActiveTimerState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val mode: TimerMode = TimerMode.FOCUS,
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val tagId: String = "physics",
    val tagName: String = "Physics",
    val strictMode: Boolean = true,
    val youtubeStudyMode: Boolean = false,
    val websiteBlockingActive: Boolean = true,
    val plannedDurationSeconds: Int = 45 * 60,
    val remainingSeconds: Int = 45 * 60,
    val elapsedSeconds: Int = 0,
    val currentRound: Int = 1,
    val totalRounds: Int = 4,
    val sessionStartedAtMillis: Long = 0L,
    val endsAtMillis: Long = 0L
)

@Serializable
data class BlockEvent(
    val timestampMillis: Long,
    val source: String,
    val reason: String
)

@Serializable
data class AppDataState(
    val userName: String = "Scholar",
    val examGoal: String = "Focused Study",
    val dailyGoalMinutes: Int = 120,
    val streakMinMinutes: Int = 1,
    val streakReminderHour: Int = 20,
    val streakReminderEnabled: Boolean = true,
    val themeId: FocusThemeId = FocusThemeId.DARK_CHARCOAL,
    val lastDarkThemeId: FocusThemeId = FocusThemeId.DARK_CHARCOAL,
    val lastLightThemeId: FocusThemeId = FocusThemeId.CLOUD_LIGHT,
    val soundTrackId: SoundTrackId = SoundTrackId.NONE,
    val soundVolume: Float = 0.45f,
    val pomodoro: PomodoroSettings = PomodoroSettings(),
    val activeTimer: ActiveTimerState = ActiveTimerState(),
    val tags: List<StudyTag> = defaultTags(),
    val appRules: List<AppRule> = emptyList(),
    val shortForm: ShortFormBlockSettings = ShortFormBlockSettings(),
    val youtubeStudyModeAlwaysOn: Boolean = false,
    val youtubeChannels: List<YouTubeChannel> = defaultYouTubeChannels(),
    val websiteSettings: WebsiteSettings = WebsiteSettings(),
    val schedules: List<StudySchedule> = defaultSchedules(),
    val sessions: List<FocusSessionRecord> = emptyList(),
    val groups: List<FocusGroup> = defaultGroups(),
    val recentBlocks: List<BlockEvent> = emptyList(),
    val strictLimitsUntilMillis: Long = 0L,
    val onboardingDismissed: Boolean = false,
    val tutorialCompleted: Boolean = false,
    val ownerStatsPinHash: String = "",
    val hideOwnerStatsTab: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val blockedCountToday: Int = 0,
    val lastResetDateKey: String = ""
)

fun defaultTags(): List<StudyTag> = listOf(
    StudyTag("physics", "Physics", 0xFF38BDF8),
    StudyTag("math", "Mathematics", 0xFF34D399),
    StudyTag("chemistry", "Chemistry", 0xFFA78BFA),
    StudyTag("biology", "Biology", 0xFF4ADE80),
    StudyTag("coding", "Coding", 0xFFFBBF24),
    StudyTag("reading", "Reading", 0xFFFB7185),
    StudyTag("revision", "Exam Prep", 0xFF60A5FA)
)

fun defaultYouTubeChannels(): List<YouTubeChannel> = listOf(
    YouTubeChannel("yt_khan", "Khan Academy", "https://m.youtube.com/@khanacademy", "Math & Science"),
    YouTubeChannel("yt_3b1b", "3Blue1Brown", "https://m.youtube.com/@3blue1brown", "Mathematics"),
    YouTubeChannel("yt_oct", "The Organic Chemistry Tutor", "https://m.youtube.com/@TheOrganicChemistryTutor", "STEM"),
    YouTubeChannel("yt_mit", "MIT OpenCourseWare", "https://m.youtube.com/@mitocw", "University"),
    YouTubeChannel("yt_pw", "Physics Wallah", "https://m.youtube.com/@PhysicsWallah", "JEE / NEET / Boards"),
    YouTubeChannel("yt_cc", "CrashCourse", "https://m.youtube.com/@crashcourse", "Revision")
)

fun defaultSchedules(): List<StudySchedule> = listOf(
    StudySchedule(
        id = "sched_morning",
        title = "Morning Deep Study",
        tagId = "math",
        startHour = 6,
        startMinute = 30,
        endHour = 8,
        endMinute = 30,
        daysOfWeek = setOf(1, 2, 3, 4, 5, 6),
        enabled = false,
        strictMode = true,
        youtubeStudyMode = true,
        blockWebsites = true
    ),
    StudySchedule(
        id = "sched_evening",
        title = "Evening Revision Block",
        tagId = "revision",
        startHour = 18,
        startMinute = 0,
        endHour = 20,
        endMinute = 0,
        daysOfWeek = setOf(1, 2, 3, 4, 5),
        enabled = false,
        strictMode = true,
        youtubeStudyMode = true,
        blockWebsites = true
    )
)

fun defaultGroups(): List<FocusGroup> = listOf(
    FocusGroup(
        id = "grp_solo",
        name = "FocusFlow Study Board",
        inviteCode = "CYPHER-26",
        goalLabel = "Daily & Weekly Focus Leaderboard",
        members = listOf(
            GroupMember("you", "You", 0, 0, 0, isYou = true, goalTag = "Focused Study")
        )
    )
)

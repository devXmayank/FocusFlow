package com.focusflow.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.focusflow.app.data.FocusRepository
import com.focusflow.app.data.PomodoroPhase
import com.focusflow.app.data.WebsiteMode
import com.focusflow.app.ui.BlockedActivity
import com.focusflow.app.util.UsageStatsHelper

/**
 * Core Android distraction-blocking engine (100% on-device, zero telemetry):
 * - Session & Schedule app blocking
 * - Daily app usage budget enforcement
 * - Reels / Shorts / Spotlight blocking (YouTube, Instagram, Facebook, Snapchat)
 * - YouTube Study Mode (hide home feed / Shorts)
 * - Website / Browser Study Mode + Adult content filter
 * - Split-screen / floating window bypass guard on Android tablets
 * - Optional Settings tamper guard during Strict Mode
 */
class FocusAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastBlockLaunchMillis = 0L
    private var lastUsageRefreshMillis = 0L
    private var cachedUsageMinutes: Map<String, Int> = emptyMap()

    companion object {
        private const val BLOCK_COOLDOWN_MS = 1400L
        private const val USAGE_CACHE_MS = 20_000L

        private const val PKG_YOUTUBE = "com.google.android.youtube"
        private const val PKG_INSTAGRAM = "com.instagram.android"
        private const val PKG_FACEBOOK = "com.facebook.katana"
        private const val PKG_FACEBOOK_LITE = "com.facebook.lite"
        private const val PKG_SNAPCHAT = "com.snapchat.android"
        private const val PKG_SETTINGS = "com.android.settings"

        private val BROWSER_URL_IDS = mapOf(
            "com.android.chrome" to "com.android.chrome:id/url_bar",
            "com.chrome.beta" to "com.chrome.beta:id/url_bar",
            "com.brave.browser" to "com.brave.browser:id/url_bar",
            "com.microsoft.emmx" to "com.microsoft.emmx:id/url_bar",
            "com.sec.android.app.sbrowser" to "com.sec.android.app.sbrowser:id/location_bar_edit_text",
            "org.mozilla.firefox" to "org.mozilla.firefox:id/mozac_browser_toolbar_url_view",
            "com.opera.browser" to "com.opera.browser:id/url_field",
            "com.duckduckgo.mobile.android" to "com.duckduckgo.mobile.android:id/omnibarTextInput"
        )

        private val ADULT_KEYWORDS = listOf(
            "pornhub", "xvideos", "xnxx", "xhamster", "redtube", "youporn",
            "onlyfans", "chaturbate", "stripchat", "brazzers", "rule34",
            "hentai", "nsfw", "xxx.", "adultvideo", "camsoda", "spankbang"
        )
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        FocusRepository.init(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg.startsWith("com.android.systemui")) return

        val st = FocusRepository.state.value
        val activeSchedule = FocusRepository.activeScheduleNow(st)
        val timerActiveFocus = st.activeTimer.isRunning &&
            !st.activeTimer.isPaused &&
            st.activeTimer.phase == PomodoroPhase.FOCUS
        val sessionOrScheduleBlocking = timerActiveFocus || activeSchedule != null
        val strictNow = FocusRepository.isStrictLocked(st)

        // 1. Optional Settings tamper guard during active Strict Mode
        if (strictNow && st.shortForm.blockSettingsDuringStrict && pkg == PKG_SETTINGS) {
            val root = rootInActiveWindow
            if (root != null && containsAnyText(root, listOf("FocusFlow", "Uninstall", "Force stop", "Accessibility"))) {
                performGlobalAction(GLOBAL_ACTION_BACK)
                triggerBlockScreen("Settings Guard", "Strict Mode is active. Settings changes are locked until your session ends.")
                return
            }
        }

        // 2. Refresh daily usage cache periodically
        val now = System.currentTimeMillis()
        if (now - lastUsageRefreshMillis > USAGE_CACHE_MS) {
            lastUsageRefreshMillis = now
            cachedUsageMinutes = UsageStatsHelper.getTodayUsageMap(this)
        }

        // 3. App blocking (Session / Schedule / Daily limit)
        val rule = st.appRules.firstOrNull { it.packageName == pkg }
        if (rule != null) {
            val usedToday = cachedUsageMinutes[pkg] ?: 0
            val overDailyLimit = rule.dailyLimitMinutes > 0 && usedToday >= rule.dailyLimitMinutes
            val blockedBySession = sessionOrScheduleBlocking && rule.blockedInSession
            if (blockedBySession || overDailyLimit) {
                val reason = if (overDailyLimit) {
                    "Daily limit reached (${usedToday}/${rule.dailyLimitMinutes}m) for ${rule.label}."
                } else {
                    "${rule.label} is blocked during your active study focus session."
                }
                triggerBlockScreen(rule.label, reason)
                return
            }
        }

        // 4. Split-screen / floating window guard (tablet anti-bypass)
        if (sessionOrScheduleBlocking && st.shortForm.blockFloatingWindows && rule?.blockedInSession == true) {
            if (isInMultiWindow(pkg)) {
                triggerBlockScreen("Split-Screen Guard", "Floating windows and split-screen for blocked apps are disabled during focus.")
                return
            }
        }

        // 5. Signature Short-Form Blocker (Reels, Shorts, Spotlight) & YouTube Study Mode
        val root = rootInActiveWindow
        if (root != null) {
            when (pkg) {
                PKG_YOUTUBE -> {
                    val studyModeOn = st.youtubeStudyModeAlwaysOn ||
                        (timerActiveFocus && st.activeTimer.youtubeStudyMode) ||
                        (activeSchedule?.youtubeStudyMode == true)
                    if (st.shortForm.blockYouTubeShorts || studyModeOn) {
                        if (isYouTubeShortsVisible(root)) {
                            performGlobalAction(GLOBAL_ACTION_BACK)
                            triggerBlockToastOrScreen("YouTube Shorts", "Shorts blocked so lectures don't turn into scrolling.")
                            return
                        }
                    }
                    if (studyModeOn && st.shortForm.blockYouTubeHomeFeed && isYouTubeHomeFeedActive(root)) {
                        performGlobalAction(GLOBAL_ACTION_HOME)
                        triggerBlockScreen(
                            "YouTube Study Mode",
                            "Home feed is blocked in Study Mode. Open FocusFlow's YouTube Study Player to watch allowlisted channels only!"
                        )
                        return
                    }
                }
                PKG_INSTAGRAM -> {
                    if (st.shortForm.blockInstagramReels && isInstagramReelsVisible(root)) {
                        performGlobalAction(GLOBAL_ACTION_BACK)
                        triggerBlockToastOrScreen("Instagram Reels", "Reels blocked — DMs and posts remain usable.")
                        return
                    }
                }
                PKG_FACEBOOK, PKG_FACEBOOK_LITE -> {
                    if (st.shortForm.blockFacebookReels && isFacebookReelsVisible(root)) {
                        performGlobalAction(GLOBAL_ACTION_BACK)
                        triggerBlockToastOrScreen("Facebook Reels", "Reels blocked to end doomscrolling.")
                        return
                    }
                }
                PKG_SNAPCHAT -> {
                    if (st.shortForm.blockSnapchatSpotlight && isSnapchatSpotlightVisible(root)) {
                        performGlobalAction(GLOBAL_ACTION_BACK)
                        triggerBlockToastOrScreen("Snapchat Spotlight", "Spotlight blocked — chats remain usable.")
                        return
                    }
                }
            }

            // 6. Browser Website & Study Mode Blocker
            val urlBarId = BROWSER_URL_IDS[pkg]
            val websiteCheckActive = st.websiteSettings.enabled ||
                (timerActiveFocus && st.activeTimer.websiteBlockingActive) ||
                (activeSchedule?.blockWebsites == true) ||
                FocusRepository.isWebsiteStrictLocked(st)
            if (urlBarId != null && websiteCheckActive) {
                val url = extractBrowserUrl(root, urlBarId)
                if (!url.isNullOrBlank()) {
                    val blockReason = checkWebsiteBlocked(url, st.websiteSettings, sessionOrScheduleBlocking)
                    if (blockReason != null) {
                        performGlobalAction(GLOBAL_ACTION_BACK)
                        triggerBlockScreen("Website Blocked", blockReason)
                    }
                }
            }
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    private fun isYouTubeShortsVisible(root: AccessibilityNodeInfo): Boolean {
        val shortsIds = listOf(
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/reel_recycler",
            "com.google.android.youtube:id/reel_watch_fragment_root",
            "com.google.android.youtube:id/shorts_player_view"
        )
        for (id in shortsIds) {
            if (root.findAccessibilityNodeInfosByViewId(id).isNotEmpty()) return true
        }
        return hasSelectedTabNamed(root, listOf("Shorts"))
    }

    private fun isYouTubeHomeFeedActive(root: AccessibilityNodeInfo): Boolean {
        return hasSelectedTabNamed(root, listOf("Home")) &&
            root.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/results").isEmpty()
    }

    private fun isInstagramReelsVisible(root: AccessibilityNodeInfo): Boolean {
        val reelIds = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/clips_video_container",
            "com.instagram.android:id/clips_item_overlay_component"
        )
        for (id in reelIds) {
            if (root.findAccessibilityNodeInfosByViewId(id).isNotEmpty()) return true
        }
        return hasSelectedTabNamed(root, listOf("Reels"))
    }

    private fun isFacebookReelsVisible(root: AccessibilityNodeInfo): Boolean {
        return containsExactDescription(root, listOf("Reels", "Watch Reels"))
    }

    private fun isSnapchatSpotlightVisible(root: AccessibilityNodeInfo): Boolean {
        return hasSelectedTabNamed(root, listOf("Spotlight")) ||
            containsExactDescription(root, listOf("Spotlight"))
    }

    private fun isInMultiWindow(pkg: String): Boolean {
        return runCatching {
            windows.any { win ->
                val root = win.root ?: return@any false
                root.packageName?.toString() == pkg && windows.count { it.type == 1 /* TYPE_APPLICATION */ } > 1
            }
        }.getOrDefault(false)
    }

    private fun extractBrowserUrl(root: AccessibilityNodeInfo, viewId: String): String? {
        val nodes = root.findAccessibilityNodeInfosByViewId(viewId)
        for (node in nodes) {
            val text = node.text?.toString()?.trim()
            if (!text.isNullOrBlank()) return text
        }
        return null
    }

    private fun checkWebsiteBlocked(
        rawUrl: String,
        settings: com.focusflow.app.data.WebsiteSettings,
        sessionActive: Boolean
    ): String? {
        val normalized = rawUrl.lowercase().removePrefix("https://").removePrefix("http://").removePrefix("www.")
        val host = normalized.substringBefore('/').substringBefore('?').substringBefore(':')
        if (host.isBlank() || !host.contains('.') || host.contains(' ')) return null

        if (settings.blockAdultContent) {
            if (ADULT_KEYWORDS.any { normalized.contains(it) }) {
                return "Adult content filter blocked $host."
            }
        }

        if (settings.mode == WebsiteMode.ALLOWLIST && sessionActive) {
            val allowed = settings.allowlist.any { pattern ->
                val p = pattern.lowercase().trim().removePrefix("https://").removePrefix("http://").removePrefix("www.")
                p.isNotBlank() && (host == p || host.endsWith(".$p"))
            }
            if (!allowed) {
                return "Browser Study Mode allows only study sites. '$host' is not on your allowlist."
            }
            return null
        }

        val hitBlock = settings.blocklist.firstOrNull { pattern ->
            val p = pattern.lowercase().trim().removePrefix("https://").removePrefix("http://").removePrefix("www.")
            p.isNotBlank() && (host == p || host.endsWith(".$p"))
        }
        return if (hitBlock != null) "'$hitBlock' is on your website blocklist." else null
    }

    private fun hasSelectedTabNamed(root: AccessibilityNodeInfo, names: List<String>): Boolean {
        for (name in names) {
            val nodes = root.findAccessibilityNodeInfosByText(name)
            for (n in nodes) {
                val desc = n.contentDescription?.toString() ?: ""
                val text = n.text?.toString() ?: ""
                if (n.isSelected && (desc.equals(name, ignoreCase = true) || text.equals(name, ignoreCase = true))) {
                    return true
                }
            }
        }
        return false
    }

    private fun containsExactDescription(node: AccessibilityNodeInfo, targets: List<String>, depth: Int = 0): Boolean {
        if (depth > 8) return false
        val desc = node.contentDescription?.toString()
        if (desc != null && node.isSelected && targets.any { desc.equals(it, ignoreCase = true) }) {
            return true
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (containsExactDescription(child, targets, depth + 1)) return true
        }
        return false
    }

    private fun containsAnyText(root: AccessibilityNodeInfo, terms: List<String>): Boolean {
        for (t in terms) {
            if (root.findAccessibilityNodeInfosByText(t).isNotEmpty()) return true
        }
        return false
    }

    private fun triggerBlockToastOrScreen(source: String, reason: String) {
        triggerBlockScreen(source, reason)
    }

    private fun triggerBlockScreen(source: String, reason: String) {
        val now = System.currentTimeMillis()
        if (now - lastBlockLaunchMillis < BLOCK_COOLDOWN_MS) return
        lastBlockLaunchMillis = now

        FocusRepository.recordBlockEvent(source, reason)
        mainHandler.post {
            val intent = Intent(this, BlockedActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
                putExtra(BlockedActivity.EXTRA_SOURCE, source)
                putExtra(BlockedActivity.EXTRA_REASON, reason)
            }
            runCatching { startActivity(intent) }
        }
    }
}

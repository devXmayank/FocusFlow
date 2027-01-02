package com.focusflow.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.focusflow.app.data.FocusRepository
import com.focusflow.app.data.PomodoroPhase
import com.focusflow.app.data.TimerMode
import com.focusflow.app.data.WebsiteMode
import com.focusflow.app.ui.BlockedActivity
import com.focusflow.app.util.UsageStatsHelper

/**
 * Core Android distraction-blocking engine (100% on-device, zero telemetry):
 * - Session & Schedule app blocking (auto-unlocks immediately when session ends)
 * - Daily app usage budget enforcement
 * - Reels / Shorts / Spotlight blocking (YouTube, Instagram, Facebook, Snapchat)
 * - YouTube Study Mode (strictly only when active in session, schedule, or always-on toggle)
 * - Floating / Picture-in-Picture (PiP) popup blocker for YouTube & blocked apps
 * - Website / Browser Study Mode + Adult content filter
 * - Split-screen / floating window bypass guard on Android tablets
 * - Optional Settings tamper guard during active Strict Mode
 */
class FocusAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastBlockLaunchMillis = 0L
    private var lastUsageRefreshMillis = 0L
    private var cachedUsageMinutes: Map<String, Int> = emptyMap()

    companion object {
        private const val BLOCK_COOLDOWN_MS = 1600L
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
        runCatching {
            processEvent(pkg)
        }
    }

    private fun processEvent(pkg: String) {
        val st = FocusRepository.state.value
        val now = System.currentTimeMillis()
        val activeSchedule = FocusRepository.activeScheduleNow(st)

        // Ensure expired timers NEVER keep blocking apps after session ends
        val timerNotExpired = st.activeTimer.mode == TimerMode.STOPWATCH ||
            st.activeTimer.endsAtMillis == 0L ||
            now < st.activeTimer.endsAtMillis
        val timerActiveFocus = st.activeTimer.isRunning &&
            !st.activeTimer.isPaused &&
            st.activeTimer.phase == PomodoroPhase.FOCUS &&
            timerNotExpired
        val sessionOrScheduleBlocking = timerActiveFocus || activeSchedule != null
        val strictNow = FocusRepository.isStrictLocked(st)

        // 0. Always check floating / Picture-in-Picture (PiP) popup windows across ALL interactive windows
        //    (Crucial because YouTube Shorts/Video PiP stays floating even when event.packageName is another app!)
        if (st.shortForm.blockFloatingWindows || sessionOrScheduleBlocking) {
            if (blockAnyFloatingOrPiPYoutubeAndBlockedApps(st, sessionOrScheduleBlocking)) {
                return
            }
        }

        if (pkg == packageName || pkg.startsWith("com.android.systemui")) return

        // 1. Optional Settings tamper guard during active Strict Mode
        if (strictNow && st.shortForm.blockSettingsDuringStrict && pkg == PKG_SETTINGS) {
            val root = safeRoot()
            if (root != null && containsAnyText(root, listOf("FocusFlow", "Uninstall", "Force stop", "Accessibility"))) {
                performGlobalAction(GLOBAL_ACTION_BACK)
                triggerBlockScreen("Settings Guard", "Strict Mode is active. Settings changes are locked until your session ends.")
                return
            }
        }

        // 2. Refresh daily usage cache periodically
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
                dismissPopUpAndBlock(rule.label, reason)
                return
            }
        }

        // 4. Split-screen / floating window guard (tablet anti-bypass)
        if (sessionOrScheduleBlocking && st.shortForm.blockFloatingWindows && rule?.blockedInSession == true) {
            if (isInMultiWindowOrFloating(pkg)) {
                dismissPopUpAndBlock("Split-Screen Guard", "Floating windows, PiP & split-screen for blocked apps are disabled during focus.")
                return
            }
        }

        // 5. Short-Form Blocker (Reels, Shorts, Spotlight) & YouTube Study Mode
        val root = safeRoot() ?: return
        when (pkg) {
            PKG_YOUTUBE -> {
                val studyModeOn = st.youtubeStudyModeAlwaysOn ||
                    (timerActiveFocus && st.activeTimer.youtubeStudyMode) ||
                    (activeSchedule?.youtubeStudyMode == true)
                // Only block Shorts player view IDs (avoids false positives on regular YT videos/tabs after session ends!)
                if (st.shortForm.blockYouTubeShorts || studyModeOn) {
                    if (isYouTubeShortsPlayerActive(root)) {
                        dismissPopUpAndBlock("YouTube Shorts", "Shorts & floating pop-up blocked so lectures don't turn into scrolling.")
                        return
                    }
                }
                // Home feed is ONLY blocked when Study Mode is explicitly active
                if (studyModeOn && st.shortForm.blockYouTubeHomeFeed && isYouTubeHomeFeedActive(root)) {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    triggerBlockScreen(
                        "YouTube Study Mode",
                        "YouTube Home feed is blocked while Study Mode is active. Use FocusFlow's Study YT tab for lectures!"
                    )
                    return
                }
            }
            PKG_INSTAGRAM -> {
                if (st.shortForm.blockInstagramReels && isInstagramReelsActive(root)) {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    triggerBlockScreen("Instagram Reels", "Reels blocked — DMs and regular posts stay usable.")
                    return
                }
            }
            PKG_FACEBOOK, PKG_FACEBOOK_LITE -> {
                if (st.shortForm.blockFacebookReels && isFacebookReelsActive(root)) {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    triggerBlockScreen("Facebook Reels", "Reels blocked to stop doomscrolling.")
                    return
                }
            }
            PKG_SNAPCHAT -> {
                if (st.shortForm.blockSnapchatSpotlight && isSnapchatSpotlightActive(root)) {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    triggerBlockScreen("Snapchat Spotlight", "Spotlight blocked — chats remain usable.")
                    return
                }
            }
        }

        // 6. Browser Website & Study Mode Blocker
        val urlBarId = BROWSER_URL_IDS[pkg]
        val websiteCheckActive = (st.websiteSettings.enabled && (sessionOrScheduleBlocking || FocusRepository.isWebsiteStrictLocked(st))) ||
            (timerActiveFocus && st.activeTimer.websiteBlockingActive) ||
            (activeSchedule?.blockWebsites == true)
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

    override fun onInterrupt() {
        // No-op
    }

    /**
     * Scans ALL interactive windows on screen (not only focused rootInActiveWindow)
     * to catch YouTube Picture-in-Picture / floating mini-players and floating Shorts overlays.
     */
    private fun blockAnyFloatingOrPiPYoutubeAndBlockedApps(
        st: com.focusflow.app.data.AppDataState,
        sessionOrScheduleBlocking: Boolean
    ): Boolean {
        val dm = resources.displayMetrics
        val screenW = dm.widthPixels
        val screenH = dm.heightPixels
        val allWindows = runCatching { windows }.getOrNull() ?: return false
        val rect = Rect()

        for (win in allWindows) {
            val wRoot = runCatching { win.root }.getOrNull() ?: continue
            val wPkg = runCatching { wRoot.packageName?.toString() }.getOrNull() ?: continue
            if (wPkg == packageName || wPkg.startsWith("com.android.systemui")) continue

            runCatching { win.getBoundsInScreen(rect) }
            val isFloatingBounds = rect.width() in 1 until (screenW * 0.88).toInt() &&
                rect.height() in 1 until (screenH * 0.88).toInt()
            val isPiP = isFloatingBounds || runCatching { win.isInPictureInPictureMode }.getOrDefault(false)

            // 1. Check Shorts player inside ANY visible YouTube window (even floating popup!)
            if (wPkg == PKG_YOUTUBE && (st.shortForm.blockYouTubeShorts || st.youtubeStudyModeAlwaysOn)) {
                if (isYouTubeShortsPlayerActive(wRoot)) {
                    dismissPopUpAndBlock("YouTube Shorts Pop-up", "Floating YouTube Shorts popup closed automatically.")
                    return true
                }
            }

            // 2. If a blocked app (including YouTube) is floating in PiP/mini-window during focus session or schedule
            if (sessionOrScheduleBlocking && st.shortForm.blockFloatingWindows && isPiP) {
                val rule = st.appRules.firstOrNull { it.packageName == wPkg }
                val ytBlockedInSession = wPkg == PKG_YOUTUBE && (rule?.blockedInSession == true || st.activeTimer.youtubeStudyMode)
                if (rule?.blockedInSession == true || ytBlockedInSession) {
                    val label = rule?.label ?: "YouTube"
                    // Attempt to tap PiP close button if present in the floating window
                    tryClickCloseButton(wRoot)
                    dismissPopUpAndBlock("$label Floating Pop-up", "$label PiP/floating window blocked during your focus session.")
                    return true
                }
            }
        }
        return false
    }

    private fun tryClickCloseButton(root: AccessibilityNodeInfo): Boolean {
        val closeLabels = listOf("Close", "Dismiss", "Close player", "Exit", "Pause")
        for (label in closeLabels) {
            val nodes = runCatching { root.findAccessibilityNodeInfosByText(label) }.getOrNull() ?: continue
            for (n in nodes) {
                val desc = runCatching { n.contentDescription?.toString() ?: "" }.getOrDefault("")
                if (desc.contains("close", ignoreCase = true) || desc.contains("dismiss", ignoreCase = true)) {
                    if (runCatching { n.performAction(AccessibilityNodeInfo.ACTION_CLICK) }.getOrDefault(false)) {
                        return true
                    }
                }
            }
        }
        return false
    }

    private fun dismissPopUpAndBlock(source: String, reason: String) {
        // Go Home + Back immediately collapses PiP / floating popups on Android tablets
        runCatching { performGlobalAction(GLOBAL_ACTION_BACK) }
        mainHandler.postDelayed({ runCatching { performGlobalAction(GLOBAL_ACTION_HOME) } }, 80L)
        triggerBlockScreen(source, reason)
    }

    private fun safeRoot(): AccessibilityNodeInfo? = runCatching { rootInActiveWindow }.getOrNull()

    private fun isYouTubeShortsPlayerActive(root: AccessibilityNodeInfo): Boolean {
        val shortsIds = listOf(
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/reel_recycler",
            "com.google.android.youtube:id/reel_watch_fragment_root",
            "com.google.android.youtube:id/shorts_player_view",
            "com.google.android.youtube:id/reel_player_underlay"
        )
        for (id in shortsIds) {
            val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull()
            if (!nodes.isNullOrEmpty()) return true
        }
        return false
    }

    private fun isYouTubeHomeFeedActive(root: AccessibilityNodeInfo): Boolean {
        val hasSearchResults = runCatching {
            root.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/results")
        }.getOrNull()?.isNotEmpty() == true
        val isWatchingVideo = runCatching {
            root.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/watch_player")
        }.getOrNull()?.isNotEmpty() == true
        if (hasSearchResults || isWatchingVideo) return false
        return hasSelectedTabNamed(root, listOf("Home"))
    }

    private fun isInstagramReelsActive(root: AccessibilityNodeInfo): Boolean {
        val reelIds = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/clips_video_container",
            "com.instagram.android:id/clips_item_overlay_component"
        )
        for (id in reelIds) {
            val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull()
            if (!nodes.isNullOrEmpty()) return true
        }
        return false
    }

    private fun isFacebookReelsActive(root: AccessibilityNodeInfo): Boolean =
        containsSelectedDescription(root, listOf("Reels", "Watch Reels"))

    private fun isSnapchatSpotlightActive(root: AccessibilityNodeInfo): Boolean =
        hasSelectedTabNamed(root, listOf("Spotlight")) ||
            containsSelectedDescription(root, listOf("Spotlight"))

    private fun isInMultiWindowOrFloating(pkg: String): Boolean {
        return runCatching {
            val dm = resources.displayMetrics
            val appWindows = windows.filter { it.type == 1 /* TYPE_APPLICATION */ }
            if (appWindows.size > 1 && appWindows.any { win -> win.root?.packageName?.toString() == pkg }) {
                return@runCatching true
            }
            val rect = Rect()
            appWindows.any { win ->
                if (win.root?.packageName?.toString() != pkg) return@any false
                win.getBoundsInScreen(rect)
                (rect.width() in 1 until (dm.widthPixels * 0.88).toInt() &&
                    rect.height() in 1 until (dm.heightPixels * 0.88).toInt()) ||
                    win.isInPictureInPictureMode
            }
        }.getOrDefault(false)
    }

    private fun extractBrowserUrl(root: AccessibilityNodeInfo, viewId: String): String? {
        val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(viewId) }.getOrNull() ?: return null
        for (node in nodes) {
            val text = runCatching { node.text?.toString()?.trim() }.getOrNull()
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

        if (settings.blockAdultContent && ADULT_KEYWORDS.any { normalized.contains(it) }) {
            return "Adult content filter blocked $host."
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
            val nodes = runCatching { root.findAccessibilityNodeInfosByText(name) }.getOrNull() ?: continue
            for (n in nodes) {
                val desc = runCatching { n.contentDescription?.toString() ?: "" }.getOrDefault("")
                val text = runCatching { n.text?.toString() ?: "" }.getOrDefault("")
                val selected = runCatching { n.isSelected }.getOrDefault(false)
                if (selected && (desc.equals(name, ignoreCase = true) || text.equals(name, ignoreCase = true))) {
                    return true
                }
            }
        }
        return false
    }

    private fun containsSelectedDescription(node: AccessibilityNodeInfo, targets: List<String>, depth: Int = 0): Boolean {
        if (depth > 7) return false
        val desc = runCatching { node.contentDescription?.toString() }.getOrNull()
        val selected = runCatching { node.isSelected }.getOrDefault(false)
        if (desc != null && selected && targets.any { desc.equals(it, ignoreCase = true) }) {
            return true
        }
        val count = runCatching { node.childCount }.getOrDefault(0)
        for (i in 0 until count) {
            val child = runCatching { node.getChild(i) }.getOrNull() ?: continue
            if (containsSelectedDescription(child, targets, depth + 1)) return true
        }
        return false
    }

    private fun containsAnyText(root: AccessibilityNodeInfo, terms: List<String>): Boolean {
        for (t in terms) {
            val found = runCatching { root.findAccessibilityNodeInfosByText(t) }.getOrNull()
            if (!found.isNullOrEmpty()) return true
        }
        return false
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

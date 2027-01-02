package com.focusflow.app.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.focusflow.app.data.AppDataState
import com.focusflow.app.data.FocusRepository
import com.focusflow.app.data.YouTubeChannel
import com.focusflow.app.ui.components.CypherMascot
import com.focusflow.app.ui.components.GlassCard
import com.focusflow.app.ui.components.SectionHeader
import com.focusflow.app.ui.components.StatusPill
import com.focusflow.app.ui.theme.LocalFocusPalette
import java.util.UUID

private val ENTERTAINMENT_BLOCK_TERMS = listOf(
    "prank", "roast", "vlog", "meme", "funny", "comedy", "standup", "stand-up",
    "official music video", "lyric video", "song", "dj remix", "movie trailer",
    "full movie", "web series", "netflix", "gaming", "minecraft", "bgmi", "pubg",
    "free fire", "valorant", "gta", "fortnite", "reaction video", "challenge",
    "gossip", "drama", "bigg boss", "ipl highlights", "cricket highlights",
    "football skills", "tiktok", "reels", "shorts", "try not to laugh",
    "asmr", "unboxing", "celebrity", "episode", "cartoon", "anime edit", "amv"
)

private val STUDY_ALLOW_TERMS = listOf(
    "lecture", "class", "chapter", "notes", "revision", "tutorial", "course",
    "physics", "chemistry", "math", "mathematics", "calculus", "algebra", "geometry",
    "biology", "history", "geography", "civics", "economics", "english", "grammar",
    "science", "engineering", "coding", "programming", "python", "java", "kotlin",
    "algorithm", "jee", "neet", "upsc", "gate", "cat", "cbse", "icse", "ncert",
    "exam", "prep", "explained", "derivation", "theorem", "solved", "pyq", "oneshot",
    "one shot", "mit", "stanford", "khan academy", "3blue1brown", "crashcourse"
)

private const val STUDY_SHIELD_JS = """
(function() {
  if (window.__focusFlowShieldInstalled) return;
  window.__focusFlowShieldInstalled = true;

  const style = document.createElement('style');
  style.id = 'focusflow-study-css';
  style.textContent = `
    /* Hide Shorts shelves & navigation tabs */
    ytm-pivot-bar-renderer,
    ytm-reel-shelf-renderer,
    ytm-shorts-lockup-view-model,
    ytm-rich-section-renderer,
    ytm-browse[page-subtype="home"],
    /* Hide Up Next / Recommended entertainment videos while watching */
    ytm-item-section-renderer[section-identifier="related-items"],
    ytm-watch-next-secondary-results-renderer,
    ytm-comment-section-renderer,
    ytm-endscreen-renderer,
    .related-chips-slot-wrapper,
    .single-column-watch-next-results-modern-panels,
    .ytp-endscreen-content,
    .ytp-ce-element,
    a[href*="/shorts"],
    a[href="/"],
    a[href="/feed/explore"],
    a[href="/feed/trending"],
    a[href="/feed/subscriptions"],
    ytm-topbar-menu-button-renderer,
    .mobile-topbar-header-endpoint {
      display: none !important;
      visibility: hidden !important;
      height: 0 !important;
      overflow: hidden !important;
      pointer-events: none !important;
    }
  `;
  (document.head || document.documentElement).appendChild(style);

  const blockedWords = [
    "prank","roast","vlog","meme","funny","comedy","standup","music video",
    "song","remix","movie trailer","full movie","web series","netflix",
    "minecraft","bgmi","pubg","free fire","valorant","gta","fortnite",
    "reaction","challenge","gossip","bigg boss","ipl highlights","tiktok",
    "try not to laugh","cartoon","anime edit","amv","drama","reels"
  ];

  function checkCurrentPage() {
    const href = location.href.toLowerCase();
    const path = location.pathname.toLowerCase();

    if (path.startsWith('/shorts') || path === '/feed/trending' || path === '/feed/explore' || path === '/gaming' || path === '/music') {
      if (window.FocusFlowBridge) window.FocusFlowBridge.onBlocked('Blocked Shorts/Trending feed!');
      return;
    }
    if (path === '/' || path === '') {
      if (window.FocusFlowBridge) window.FocusFlowBridge.onBlocked('Home feed blocked in Study Mode.');
      return;
    }

    // Strict check: block entertainment video titles on /watch
    if (path.startsWith('/watch')) {
      const titleEl = document.querySelector('h2.slim-video-information-title, .slim-video-metadata-header h2, h1.title');
      const title = (titleEl ? titleEl.innerText : document.title).toLowerCase();
      if (title && blockedWords.some(w => title.includes(w))) {
        const video = document.querySelector('video');
        if (video) { try { video.pause(); video.src = ''; } catch(e){} }
        if (window.FocusFlowBridge) window.FocusFlowBridge.onBlocked('Entertainment video blocked: ' + title.slice(0, 40));
      }
    }

    // Hide individual entertainment cards in channel/search lists
    document.querySelectorAll('ytm-video-with-context-renderer, ytm-compact-video-renderer, ytm-media-item').forEach(card => {
      const txt = (card.innerText || '').toLowerCase();
      if (blockedWords.some(w => txt.includes(w))) {
        card.style.display = 'none';
      }
    });
  }

  // Run continuously for YouTube SPA navigation
  document.addEventListener('yt-navigate-finish', checkCurrentPage);
  window.addEventListener('popstate', checkCurrentPage);
  setInterval(checkCurrentPage, 1000);
  const obs = new MutationObserver(() => checkCurrentPage());
  obs.observe(document.documentElement, { childList: true, subtree: true });
  checkCurrentPage();
})();
"""

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeStudyScreen(state: AppDataState) {
    val palette = LocalFocusPalette.current
    var selectedChannel by remember { mutableStateOf<YouTubeChannel?>(state.youtubeChannels.firstOrNull()) }
    var blockedHint by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var strictStudyFilter by remember { mutableStateOf(true) }
    var studyQuery by remember { mutableStateOf("") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrlToLoad by remember { mutableStateOf<String?>(selectedChannel?.let { normalizeYouTubeUrl(it.handleOrUrl) }) }

    val channelListContent: @Composable () -> Unit = {
        GlassCard(contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = palette.accent)
                    Text("Allowlisted Channels", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                }
                IconButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Channel", tint = palette.accent)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Strict study-only filter", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                Switch(
                    checked = strictStudyFilter,
                    onCheckedChange = { strictStudyFilter = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = palette.accent)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Block YT app home feed too", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                Switch(
                    checked = state.youtubeStudyModeAlwaysOn,
                    onCheckedChange = { v -> FocusRepository.update { it.copy(youtubeStudyModeAlwaysOn = v) } },
                    colors = SwitchDefaults.colors(checkedThumbColor = palette.accent)
                )
            }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.youtubeChannels.forEach { ch ->
                    val isSelected = selectedChannel?.id == ch.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedChannel = ch
                                currentUrlToLoad = normalizeYouTubeUrl(ch.handleOrUrl)
                                blockedHint = null
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) palette.accent.copy(alpha = 0.18f) else palette.surfaceElevated.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, if (isSelected) palette.accent else palette.surfaceBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.PlayCircle,
                                contentDescription = null,
                                tint = if (isSelected) palette.accent else palette.textSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ch.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(ch.subject, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                            }
                            IconButton(
                                onClick = {
                                    FocusRepository.update { st ->
                                        st.copy(youtubeChannels = st.youtubeChannels.filterNot { it.id == ch.id })
                                    }
                                    if (selectedChannel?.id == ch.id) {
                                        val next = state.youtubeChannels.firstOrNull { it.id != ch.id }
                                        selectedChannel = next
                                        currentUrlToLoad = next?.let { normalizeYouTubeUrl(it.handleOrUrl) }
                                    }
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    val playerContent: @Composable (Modifier) -> Unit = { mod ->
        GlassCard(modifier = mod, contentPadding = 12.dp) {
            // Study-Only Search Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        if (webViewRef?.canGoBack() == true) webViewRef?.goBack()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                IconButton(
                    onClick = { webViewRef?.reload() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reload", tint = palette.textPrimary)
                }
                OutlinedTextField(
                    value = studyQuery,
                    onValueChange = { studyQuery = it },
                    placeholder = { Text("Search study lectures only...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    trailingIcon = {
                        IconButton(onClick = {
                            val q = studyQuery.trim().lowercase()
                            if (q.isNotBlank()) {
                                if (strictStudyFilter && ENTERTAINMENT_BLOCK_TERMS.any { q.contains(it) }) {
                                    blockedHint = "Cypher blocked entertainment search: '$q'"
                                    FocusRepository.recordBlockEvent("YouTube Study Mode", "Blocked entertainment search: $q")
                                } else {
                                    val safeQuery = if (strictStudyFilter && STUDY_ALLOW_TERMS.none { q.contains(it) }) {
                                        "$q lecture"
                                    } else q
                                    blockedHint = null
                                    currentUrlToLoad = "https://m.youtube.com/results?search_query=${Uri.encode(safeQuery)}"
                                }
                            }
                        }) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search", tint = palette.accent)
                        }
                    }
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatusPill(
                    text = if (strictStudyFilter) "Cypher Shield: Recommendations & Entertainment Blocked" else "Shield: Shorts Blocked",
                    color = palette.accent
                )
                if (blockedHint != null) {
                    Text(blockedHint!!, style = MaterialTheme.typography.labelMedium, color = palette.danger, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(8.dp))

            val urlToShow = currentUrlToLoad
            if (urlToShow == null) {
                Box(modifier = Modifier.fillMaxSize().height(380.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CypherMascot(size = 64.dp, animate = true)
                        Text("Add a study channel or search a lecture above.", color = palette.textSecondary)
                    }
                }
            } else {
                val allowedHandles = remember(state.youtubeChannels) {
                    state.youtubeChannels.mapNotNull { ch ->
                        val lower = ch.handleOrUrl.lowercase()
                        when {
                            lower.contains("@") -> "@" + lower.substringAfter("@").substringBefore("/")
                            lower.contains("/channel/") -> "/channel/" + lower.substringAfter("/channel/").substringBefore("/")
                            else -> null
                        }
                    }
                }
                val fallbackChannelUrl = selectedChannel?.let { normalizeYouTubeUrl(it.handleOrUrl) }
                    ?: "https://m.youtube.com/@khanacademy"

                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(520.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewRef = this
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false

                            addJavascriptInterface(object {
                                @JavascriptInterface
                                fun onBlocked(reason: String) {
                                    post {
                                        blockedHint = reason
                                        FocusRepository.recordBlockEvent("YouTube Study Mode", reason)
                                        loadUrl(fallbackChannelUrl)
                                    }
                                }
                            }, "FocusFlowBridge")

                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val url = request?.url?.toString()?.lowercase() ?: return false
                                    if (url.contains("/shorts") || url.contains("/feed/trending") || url.contains("/feed/explore") || url.contains("/gaming")) {
                                        blockedHint = "Cypher blocked Shorts / Trending!"
                                        FocusRepository.recordBlockEvent("YouTube Study Mode", "Blocked $url")
                                        return true
                                    }
                                    if (url.contains("youtube.com")) {
                                        val isHome = url.endsWith("youtube.com/") || url.endsWith("youtube.com") || url.contains("/feed/subscriptions")
                                        if (isHome) {
                                            blockedHint = "Home feed blocked in Study Mode"
                                            return true
                                        }
                                        // Allow watch pages (JS shield filters titles & hides Up Next) + search + allowlisted channels
                                        val isAllowedChannel = allowedHandles.any { url.contains(it) }
                                        val isWatchOrSearch = url.contains("/watch") || url.contains("/playlist") || url.contains("/results?")
                                        if (strictStudyFilter && !isAllowedChannel && !isWatchOrSearch) {
                                            blockedHint = "Only allowlisted channels permitted"
                                            return true
                                        }
                                    }
                                    blockedHint = null
                                    return false
                                }

                                override fun onPageCommitVisible(view: WebView?, url: String?) {
                                    super.onPageCommitVisible(view, url)
                                    if (strictStudyFilter) view?.evaluateJavascript(STUDY_SHIELD_JS, null)
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    if (strictStudyFilter) view?.evaluateJavascript(STUDY_SHIELD_JS, null)
                                }
                            }
                            tag = urlToShow
                            loadUrl(urlToShow)
                        }
                    },
                    update = { webView ->
                        webViewRef = webView
                        if (webView.tag != urlToShow) {
                            webView.tag = urlToShow
                            webView.loadUrl(urlToShow)
                        }
                    }
                )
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
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "YouTube Study Mode",
                    subtitle = "Strict lecture-only player — hides Up Next, Home feed, Shorts, comments & entertainment"
                )
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.34f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        channelListContent()
                    }
                    playerContent(Modifier.weight(0.66f).fillMaxHeight())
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
                    title = "YouTube Study Mode",
                    subtitle = "Strict lecture-only player — entertainment blocked"
                )
                channelListContent()
                playerContent(Modifier.fillMaxWidth())
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showAddDialog) {
        AddChannelDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, handle, subject ->
                val ch = YouTubeChannel(
                    id = UUID.randomUUID().toString().take(8),
                    name = name,
                    handleOrUrl = normalizeYouTubeUrl(handle),
                    subject = subject.ifBlank { "Study" }
                )
                FocusRepository.update { it.copy(youtubeChannels = it.youtubeChannels + ch) }
                selectedChannel = ch
                currentUrlToLoad = ch.handleOrUrl
                showAddDialog = false
            }
        )
    }
}

private fun normalizeYouTubeUrl(input: String): String {
    val trimmed = input.trim()
    return when {
        trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
        trimmed.startsWith("@") -> "https://m.youtube.com/$trimmed"
        else -> "https://m.youtube.com/@$trimmed"
    }
}

@Composable
private fun AddChannelDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String) -> Unit
) {
    val palette = LocalFocusPalette.current
    var name by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Allowlist YouTube Channel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Channel Name") }, singleLine = true)
                OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("@handle or URL") }, singleLine = true)
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject (optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank() && handle.isNotBlank()) onAdd(name.trim(), handle.trim(), subject.trim()) },
                enabled = name.isNotBlank() && handle.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF041311))
            ) {
                Text("Add Channel", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

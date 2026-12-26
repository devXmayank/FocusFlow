package com.focusflow.app.ui.screens

import android.annotation.SuppressLint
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.School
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
import com.focusflow.app.ui.components.GlassCard
import com.focusflow.app.ui.components.NoriMascot
import com.focusflow.app.ui.components.SectionHeader
import com.focusflow.app.ui.components.StatusPill
import com.focusflow.app.ui.theme.LocalFocusPalette
import java.util.UUID

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeStudyScreen(state: AppDataState) {
    val palette = LocalFocusPalette.current
    var selectedChannel by remember { mutableStateOf<YouTubeChannel?>(state.youtubeChannels.firstOrNull()) }
    var blockedHint by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val channelListContent: @Composable () -> Unit = {
        GlassCard(contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = palette.accent)
                    Text("Study Channels", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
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
                Text("Always block YouTube home feed", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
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
                                modifier = Modifier.size(26.dp)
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
                                        selectedChannel = state.youtubeChannels.firstOrNull { it.id != ch.id }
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(text = "Shorts & Feed Blocked", color = palette.accent)
                    Text(
                        selectedChannel?.name ?: "Pick a study channel",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                }
                if (blockedHint != null) {
                    Text(blockedHint!!, style = MaterialTheme.typography.labelMedium, color = palette.danger)
                }
            }
            Spacer(Modifier.height(8.dp))

            val activeCh = selectedChannel
            if (activeCh == null) {
                Box(modifier = Modifier.fillMaxSize().height(340.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NoriMascot(size = 64.dp)
                        Text("Add a study channel to watch lectures distraction-free.", color = palette.textSecondary)
                    }
                }
            } else {
                val allowedHandles = remember(state.youtubeChannels) {
                    state.youtubeChannels.mapNotNull { ch ->
                        val lower = ch.handleOrUrl.lowercase()
                        if (lower.contains("@")) "@" + lower.substringAfter("@").substringBefore("/")
                        else if (lower.contains("/channel/")) "/channel/" + lower.substringAfter("/channel/").substringBefore("/")
                        else null
                    }
                }

                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(520.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val url = request?.url?.toString()?.lowercase() ?: return false
                                    // Always block Shorts
                                    if (url.contains("/shorts")) {
                                        blockedHint = "Blocked YouTube Shorts!"
                                        FocusRepository.recordBlockEvent("YouTube Study Mode", "Blocked Shorts inside Study Player")
                                        return true
                                    }
                                    // Allow watch pages & allowlisted channel pages
                                    if (url.contains("/watch") || url.contains("/playlist") || url.contains("googlevideo.com")) {
                                        blockedHint = null
                                        return false
                                    }
                                    if (url.contains("youtube.com")) {
                                        val isHome = url.endsWith("youtube.com/") || url.endsWith("youtube.com") || url.contains("/feed/")
                                        val isAllowedChannel = allowedHandles.any { url.contains(it) }
                                        if (isHome && !isAllowedChannel) {
                                            blockedHint = "Home feed blocked in Study Mode"
                                            return true
                                        }
                                    }
                                    return false
                                }
                            }
                            loadUrl(normalizeYouTubeUrl(activeCh.handleOrUrl))
                        }
                    },
                    update = { webView ->
                        val target = normalizeYouTubeUrl(activeCh.handleOrUrl)
                        if (webView.tag != target) {
                            webView.tag = target
                            webView.loadUrl(target)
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
                    subtitle = "Learn from allowlisted channels — Shorts, homepage & recommendations stay blocked"
                )
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.36f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        channelListContent()
                    }
                    playerContent(Modifier.weight(0.64f).fillMaxHeight())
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
                    subtitle = "Allowlisted study channels only — Shorts blocked"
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

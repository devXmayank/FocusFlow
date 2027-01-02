package com.focusflow.app.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.focusflow.app.MainActivity
import com.focusflow.app.data.FocusRepository
import com.focusflow.app.data.TimerMode
import com.focusflow.app.service.FocusAudioEngine
import com.focusflow.app.service.FocusTimerService
import com.focusflow.app.ui.components.AmbientBackground
import com.focusflow.app.ui.components.CypherMascot
import com.focusflow.app.ui.components.GlassCard
import com.focusflow.app.ui.components.StatusPill
import com.focusflow.app.ui.theme.FocusFlowTheme
import com.focusflow.app.ui.theme.LocalFocusPalette

class BlockedActivity : ComponentActivity() {

    companion object {
        const val EXTRA_SOURCE = "extra_source"
        const val EXTRA_REASON = "extra_reason"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FocusRepository.init(this)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goHome()
            }
        })

        val source = intent.getStringExtra(EXTRA_SOURCE) ?: "Distraction"
        val reason = intent.getStringExtra(EXTRA_REASON) ?: "This app is locked during your study focus session."

        setContent {
            val state by FocusRepository.state.collectAsState()
            var showRescueDialog by remember { mutableStateOf(false) }
            var confirmText by remember { mutableStateOf("") }

            FocusFlowTheme(state.themeId) {
                val palette = LocalFocusPalette.current
                val timer = state.activeTimer
                val strictNow = FocusRepository.isStrictLocked(state)

                AmbientBackground(animate = true) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        GlassCard(
                            modifier = Modifier.widthIn(max = 520.dp),
                            contentPadding = 30.dp,
                            borderColor = palette.danger.copy(alpha = 0.45f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StatusPill(
                                    text = if (strictNow) "Strict Mode Shield Active" else "Focus Shield Active",
                                    color = palette.danger
                                )
                                CypherMascot(size = 86.dp, moodStrict = true)
                                Text(
                                    text = "$source Blocked",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = palette.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = reason,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                if (timer.isRunning) {
                                    val timeStr = if (timer.mode == TimerMode.STOPWATCH) {
                                        FocusTimerService.formatSeconds(timer.elapsedSeconds)
                                    } else {
                                        FocusTimerService.formatSeconds(timer.remainingSeconds)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = timeStr,
                                        style = MaterialTheme.typography.displayLarge,
                                        color = palette.accent
                                    )
                                    Text(
                                        text = "Stay with ${timer.tagName} — your future self will thank you.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Button(
                                        onClick = {
                                            val openApp = Intent(this@BlockedActivity, MainActivity::class.java).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                            }
                                            startActivity(openApp)
                                            finish()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.accent,
                                            contentColor = if (palette.isDark) Color(0xFF041311) else Color.White
                                        )
                                    ) {
                                        Text("Return to Study", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { goHome() },
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("Go Home")
                                    }
                                }
                                Text(
                                    text = "Blocked today: ${state.blockedCountToday} distraction${if (state.blockedCountToday == 1) "" else "s"} stopped",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textSecondary
                                )
                                TextButton(onClick = { showRescueDialog = true }) {
                                    Text(
                                        "Stuck in a loop? Emergency Rescue",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textSecondary.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }

                    if (showRescueDialog) {
                        AlertDialog(
                            onDismissRequest = { showRescueDialog = false },
                            title = { Text("Emergency Rescue Unlock") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        "Type UNLOCK to immediately release all strict locks, stop timers, and restore full access to your tablet & Settings.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    OutlinedTextField(
                                        value = confirmText,
                                        onValueChange = { confirmText = it.uppercase() },
                                        label = { Text("Type UNLOCK") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            },
                            confirmButton = {
                                Button(
                                    enabled = confirmText.trim() == "UNLOCK",
                                    onClick = {
                                        FocusRepository.emergencyUnlockAll()
                                        FocusAudioEngine.stop()
                                        runCatching { FocusTimerService.stop(this@BlockedActivity) }
                                        Toast.makeText(this@BlockedActivity, "All locks cleared! Full tablet access restored.", Toast.LENGTH_LONG).show()
                                        showRescueDialog = false
                                        val openApp = Intent(this@BlockedActivity, MainActivity::class.java).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                        }
                                        startActivity(openApp)
                                        finish()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = Color.White)
                                ) {
                                    Text("Unlock Everything", fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showRescueDialog = false }) { Text("Cancel") }
                            }
                        )
                    }
                }
            }
        }
    }

    private fun goHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }
}

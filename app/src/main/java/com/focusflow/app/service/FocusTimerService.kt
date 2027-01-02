package com.focusflow.app.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.focusflow.app.FocusFlowApp
import com.focusflow.app.MainActivity
import com.focusflow.app.data.ActiveTimerState
import com.focusflow.app.data.FocusRepository
import com.focusflow.app.data.PomodoroPhase
import com.focusflow.app.data.TimerMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FocusTimerService : Service() {

    companion object {
        const val ACTION_START = "com.focusflow.app.START_TIMER"
        const val ACTION_PAUSE = "com.focusflow.app.PAUSE_TIMER"
        const val ACTION_RESUME = "com.focusflow.app.RESUME_TIMER"
        const val ACTION_STOP = "com.focusflow.app.STOP_TIMER"
        const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, FocusTimerService::class.java).apply { action = ACTION_START }
            context.startForegroundService(intent)
        }

        fun pause(context: Context) {
            val intent = Intent(context, FocusTimerService::class.java).apply { action = ACTION_PAUSE }
            context.startService(intent)
        }

        fun resume(context: Context) {
            val intent = Intent(context, FocusTimerService::class.java).apply { action = ACTION_RESUME }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, FocusTimerService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }

        fun formatSeconds(totalSeconds: Int): String {
            val clamped = totalSeconds.coerceAtLeast(0)
            val h = clamped / 3600
            val m = (clamped % 3600) / 60
            val s = clamped % 60
            return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
            else String.format("%02d:%02d", m, s)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        FocusRepository.init(this)
        when (intent?.action) {
            ACTION_START -> {
                startForeground(NOTIFICATION_ID, buildNotification(FocusRepository.state.value.activeTimer))
                val st = FocusRepository.state.value
                if (st.soundTrackId != com.focusflow.app.data.SoundTrackId.NONE) {
                    FocusAudioEngine.play(st.soundTrackId, st.soundVolume)
                }
                startTicker()
            }
            ACTION_PAUSE -> {
                if (FocusRepository.isStrictLocked()) return START_STICKY
                tickJob?.cancel()
                FocusRepository.update {
                    it.copy(activeTimer = it.activeTimer.copy(isPaused = true, endsAtMillis = 0L))
                }
                updateNotification(FocusRepository.state.value.activeTimer)
            }
            ACTION_RESUME -> {
                FocusRepository.update { st ->
                    val t = st.activeTimer
                    val newEnds = if (t.mode != TimerMode.STOPWATCH) {
                        System.currentTimeMillis() + t.remainingSeconds * 1000L
                    } else 0L
                    st.copy(activeTimer = t.copy(isPaused = false, endsAtMillis = newEnds))
                }
                startTicker()
            }
            ACTION_STOP -> {
                val st = FocusRepository.state.value
                if (FocusRepository.isStrictLocked(st)) return START_STICKY
                if (st.activeTimer.isRunning) {
                    finishAndLogIfNeeded(st.activeTimer)
                }
                shutdown()
            }
        }
        return START_STICKY
    }

    private fun startTicker() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val st = FocusRepository.state.value
                val timer = st.activeTimer
                if (!timer.isRunning) {
                    shutdown()
                    break
                }
                if (timer.isPaused) continue

                when (timer.mode) {
                    TimerMode.STOPWATCH -> {
                        val nextElapsed = timer.elapsedSeconds + 1
                        FocusRepository.update {
                            it.copy(activeTimer = it.activeTimer.copy(elapsedSeconds = nextElapsed))
                        }
                        if (nextElapsed % 5 == 0) {
                            updateNotification(FocusRepository.state.value.activeTimer)
                        }
                    }
                    TimerMode.FOCUS -> {
                        val now = System.currentTimeMillis()
                        val remaining = if (timer.endsAtMillis > 0L) {
                            ((timer.endsAtMillis - now + 500L) / 1000L).toInt().coerceAtLeast(0)
                        } else {
                            (timer.remainingSeconds - 1).coerceAtLeast(0)
                        }
                        if (remaining <= 0) {
                            val minutes = (timer.plannedDurationSeconds / 60).coerceAtLeast(1)
                            FocusRepository.recordCompletedSession(
                                tagId = timer.tagId,
                                tagName = timer.tagName,
                                mode = timer.mode,
                                startedAtMillis = timer.sessionStartedAtMillis,
                                durationMinutes = minutes,
                                completedStrict = timer.strictMode
                            )
                            sendCompletionAlert("Focus Session Complete!", "Logged ${minutes}m of ${timer.tagName}. Great work!")
                            vibrateGentle()
                            FocusRepository.update {
                                it.copy(
                                    activeTimer = it.activeTimer.copy(
                                        isRunning = false,
                                        isPaused = false,
                                        remainingSeconds = it.activeTimer.plannedDurationSeconds,
                                        elapsedSeconds = 0,
                                        endsAtMillis = 0L
                                    )
                                )
                            }
                            shutdown()
                            break
                        } else {
                            FocusRepository.update {
                                it.copy(
                                    activeTimer = it.activeTimer.copy(
                                        remainingSeconds = remaining,
                                        elapsedSeconds = (timer.plannedDurationSeconds - remaining).coerceAtLeast(0)
                                    )
                                )
                            }
                            updateNotification(FocusRepository.state.value.activeTimer)
                        }
                    }
                    TimerMode.POMODORO -> {
                        val now = System.currentTimeMillis()
                        val remaining = if (timer.endsAtMillis > 0L) {
                            ((timer.endsAtMillis - now + 500L) / 1000L).toInt().coerceAtLeast(0)
                        } else {
                            (timer.remainingSeconds - 1).coerceAtLeast(0)
                        }
                        if (remaining <= 0) {
                            handlePomodoroTransition(st.activeTimer)
                        } else {
                            FocusRepository.update {
                                it.copy(
                                    activeTimer = it.activeTimer.copy(
                                        remainingSeconds = remaining,
                                        elapsedSeconds = (timer.plannedDurationSeconds - remaining).coerceAtLeast(0)
                                    )
                                )
                            }
                            updateNotification(FocusRepository.state.value.activeTimer)
                        }
                    }
                }
            }
        }
    }

    private fun handlePomodoroTransition(timer: ActiveTimerState) {
        val st = FocusRepository.state.value
        val pomo = st.pomodoro
        vibrateGentle()

        if (timer.phase == PomodoroPhase.FOCUS) {
            FocusRepository.recordCompletedSession(
                tagId = timer.tagId,
                tagName = timer.tagName,
                mode = TimerMode.POMODORO,
                startedAtMillis = timer.sessionStartedAtMillis,
                durationMinutes = pomo.focusMinutes.coerceAtLeast(1),
                completedStrict = timer.strictMode
            )
            val isLong = timer.currentRound >= timer.totalRounds
            val nextPhase = if (isLong) PomodoroPhase.LONG_BREAK else PomodoroPhase.SHORT_BREAK
            val nextDuration = (if (isLong) pomo.longBreakMinutes else pomo.shortBreakMinutes) * 60
            sendCompletionAlert(
                if (isLong) "Pomodoro Set Complete!" else "Focus Round ${timer.currentRound} Done!",
                if (isLong) "Take a ${pomo.longBreakMinutes}m long break." else "Take a ${pomo.shortBreakMinutes}m short break."
            )
            FocusRepository.update {
                it.copy(
                    activeTimer = it.activeTimer.copy(
                        phase = nextPhase,
                        plannedDurationSeconds = nextDuration,
                        remainingSeconds = nextDuration,
                        elapsedSeconds = 0,
                        isPaused = !pomo.autoStartNext,
                        sessionStartedAtMillis = System.currentTimeMillis(),
                        endsAtMillis = if (pomo.autoStartNext) System.currentTimeMillis() + nextDuration * 1000L else 0L
                    )
                )
            }
        } else {
            val nextRound = if (timer.phase == PomodoroPhase.LONG_BREAK) 1 else timer.currentRound + 1
            val nextDuration = pomo.focusMinutes * 60
            sendCompletionAlert("Break Over — Back to Focus", "Starting round $nextRound for ${timer.tagName}.")
            FocusRepository.update {
                it.copy(
                    activeTimer = it.activeTimer.copy(
                        phase = PomodoroPhase.FOCUS,
                        currentRound = nextRound,
                        plannedDurationSeconds = nextDuration,
                        remainingSeconds = nextDuration,
                        elapsedSeconds = 0,
                        isPaused = !pomo.autoStartNext,
                        sessionStartedAtMillis = System.currentTimeMillis(),
                        endsAtMillis = if (pomo.autoStartNext) System.currentTimeMillis() + nextDuration * 1000L else 0L
                    )
                )
            }
        }
        updateNotification(FocusRepository.state.value.activeTimer)
    }

    private fun finishAndLogIfNeeded(timer: ActiveTimerState) {
        val focusedMinutes = if (timer.mode == TimerMode.STOPWATCH || timer.phase == PomodoroPhase.FOCUS) {
            timer.elapsedSeconds / 60
        } else 0
        if (focusedMinutes >= 1) {
            FocusRepository.recordCompletedSession(
                tagId = timer.tagId,
                tagName = timer.tagName,
                mode = timer.mode,
                startedAtMillis = timer.sessionStartedAtMillis,
                durationMinutes = focusedMinutes,
                completedStrict = false
            )
        }
        FocusRepository.update {
            it.copy(
                activeTimer = it.activeTimer.copy(
                    isRunning = false,
                    isPaused = false,
                    phase = PomodoroPhase.FOCUS,
                    remainingSeconds = it.activeTimer.plannedDurationSeconds,
                    elapsedSeconds = 0,
                    endsAtMillis = 0L
                )
            )
        }
    }

    private fun shutdown() {
        tickJob?.cancel()
        FocusAudioEngine.stop()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateNotification(timer: ActiveTimerState) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(timer))
    }

    private fun buildNotification(timer: ActiveTimerState): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val timeText = if (timer.mode == TimerMode.STOPWATCH) {
            formatSeconds(timer.elapsedSeconds)
        } else {
            formatSeconds(timer.remainingSeconds)
        }
        val modeLabel = when {
            timer.mode == TimerMode.POMODORO -> when (timer.phase) {
                PomodoroPhase.FOCUS -> "Pomodoro R${timer.currentRound}/${timer.totalRounds}"
                PomodoroPhase.SHORT_BREAK -> "Short Break"
                PomodoroPhase.LONG_BREAK -> "Long Break"
            }
            timer.mode == TimerMode.STOPWATCH -> "Stopwatch"
            else -> "Focus Session"
        }
        val strictBadge = if (timer.strictMode && timer.phase == PomodoroPhase.FOCUS) " · Strict Lock" else ""
        val pauseBadge = if (timer.isPaused) " (Paused)" else ""

        return NotificationCompat.Builder(this, FocusFlowApp.CHANNEL_TIMER)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("$timeText — ${timer.tagName}$pauseBadge")
            .setContentText("$modeLabel$strictBadge · Distractions blocked")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pi)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .build()
    }

    private fun sendCompletionAlert(title: String, body: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openIntent = Intent(this, MainActivity::class.java)
        val pi = PendingIntent.getActivity(this, 1, openIntent, PendingIntent.FLAG_IMMUTABLE)
        val notif = NotificationCompat.Builder(this, FocusFlowApp.CHANNEL_ALERTS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        nm.notify(2002, notif)
    }

    private fun vibrateGentle() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.vibrate(VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    override fun onDestroy() {
        tickJob?.cancel()
        super.onDestroy()
    }
}

package com.focusflow.app.service

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.admin.DeviceAdminReceiver
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.focusflow.app.FocusFlowApp
import com.focusflow.app.MainActivity
import com.focusflow.app.data.FocusRepository
import java.util.Calendar

class FocusDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return if (FocusRepository.isStrictLocked()) {
            "Strict Mode is currently active! Finish your study session before disabling uninstall protection."
        } else {
            "This disables Strict Mode uninstall protection for FocusFlow."
        }
    }
}

class ScheduleReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_STREAK_REMINDER = "com.focusflow.app.STREAK_REMINDER"
    }

    override fun onReceive(context: Context, intent: Intent) {
        FocusRepository.init(context)
        if (intent.action == ACTION_STREAK_REMINDER) {
            val st = FocusRepository.state.value
            if (st.streakReminderEnabled) {
                val todayMin = FocusRepository.focusMinutesForDate(st.sessions, FocusRepository.todayKey())
                val streak = FocusRepository.calculateStreak(st.sessions, st.streakMinMinutes)
                if (todayMin < st.streakMinMinutes && streak > 0) {
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    val pi = PendingIntent.getActivity(
                        context, 99, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
                    )
                    val notif = NotificationCompat.Builder(context, FocusFlowApp.CHANNEL_ALERTS)
                        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                        .setContentTitle("Keep your $streak-day study streak alive!")
                        .setContentText("Focus just ${st.streakMinMinutes} min before midnight so Cypher keeps your flame lit.")
                        .setAutoCancel(true)
                        .setContentIntent(pi)
                        .build()
                    nm.notify(3003, notif)
                }
            }
            ScheduleAlarmHelper.scheduleStreakReminder(context)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            FocusRepository.init(context)
            ScheduleAlarmHelper.scheduleStreakReminder(context)
        }
    }
}

object ScheduleAlarmHelper {
    fun scheduleStreakReminder(context: Context) {
        val st = FocusRepository.state.value
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ScheduleReceiver::class.java).apply {
            action = ScheduleReceiver.ACTION_STREAK_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context, 404, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, st.streakReminderHour.coerceIn(0, 23))
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        runCatching {
            am.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pi
            )
        }
    }
}

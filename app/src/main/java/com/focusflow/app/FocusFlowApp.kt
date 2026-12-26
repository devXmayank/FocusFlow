package com.focusflow.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.focusflow.app.data.FocusRepository
import com.focusflow.app.service.ScheduleAlarmHelper

class FocusFlowApp : Application() {

    companion object {
        const val CHANNEL_TIMER = "focus_timer_channel"
        const val CHANNEL_ALERTS = "focus_alerts_channel"
    }

    override fun onCreate() {
        super.onCreate()
        FocusRepository.init(this)
        createNotificationChannels()
        ScheduleAlarmHelper.scheduleStreakReminder(this)
    }

    private fun createNotificationChannels() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val timerChannel = NotificationChannel(
            CHANNEL_TIMER,
            "Active Focus Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows your running study session timer and Pomodoro round."
            setShowBadge(false)
        }

        val alertChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Focus Alerts & Streaks",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Session completion alerts, scheduled study reminders, and daily streak nudges."
        }

        nm.createNotificationChannel(timerChannel)
        nm.createNotificationChannel(alertChannel)
    }
}

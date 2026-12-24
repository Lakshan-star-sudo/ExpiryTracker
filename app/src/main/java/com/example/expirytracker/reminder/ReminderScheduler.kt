package com.example.expirytracker.reminder

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

private const val DAILY_REMINDER_WORK_NAME = "daily_expiry_reminder"
private val REMINDER_TIME: LocalTime = LocalTime.of(9, 0)

/** Creates the background reminder jobs. */
object ReminderScheduler {

    /**
     * Schedules the one daily reminder for around 9:00 AM local time.
     *
     * ExistingPeriodicWorkPolicy.KEEP means: if this unique job already exists,
     * keep it as it is. So reopening the app does not reset the schedule or add duplicates.
     */
    fun scheduleDaily(context: Context) {
        val now = LocalDateTime.now()
        var nextReminder = now.toLocalDate().atTime(REMINDER_TIME)

        // If 9:00 AM has already passed today, aim for 9:00 AM tomorrow.
        if (!nextReminder.isAfter(now)) {
            nextReminder = nextReminder.plusDays(1)
        }

        val initialDelayMillis = Duration.between(now, nextReminder).toMillis()

        val dailyWork = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DAILY_REMINDER_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            dailyWork
        )
    }

    /** Runs the same worker once right now, so we can test notifications without waiting for 9:00 AM. */
    fun runNow(context: Context) {
        val oneTimeWork = OneTimeWorkRequestBuilder<ReminderWorker>().build()
        WorkManager.getInstance(context).enqueue(oneTimeWork)
    }
}

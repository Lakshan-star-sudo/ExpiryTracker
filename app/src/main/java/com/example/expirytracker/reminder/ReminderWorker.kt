package com.example.expirytracker.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.expirytracker.MainActivity
import com.example.expirytracker.R
import com.example.expirytracker.data.AppDatabase
import com.example.expirytracker.data.ItemRepository
import com.example.expirytracker.ui.ExpiryStatus
import com.example.expirytracker.ui.expiryStatusFor

private const val CHANNEL_ID = "expiry_reminders"
private const val CHANNEL_NAME = "Expiry reminders"
private const val NOTIFICATION_ID = 1001

/**
 * WorkManager runs this class in the background when the daily reminder fires.
 *
 * CoroutineWorker lets us call suspend functions (like getAllOnce()) directly,
 * so the database read happens off the main thread without extra boilerplate.
 */
class ReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        // Read all items once through the same repository the UI uses.
        val database = AppDatabase.getInstance(applicationContext)
        val repository = ItemRepository(database.itemDao())
        val items = repository.getAllOnce()

        // Count only items that need attention, using the shared status rule.
        var expiredCount = 0
        var expiresTodayCount = 0
        var expiringSoonCount = 0
        for (item in items) {
            when (expiryStatusFor(item.expiryEpochDay)) {
                ExpiryStatus.EXPIRED -> expiredCount++
                ExpiryStatus.EXPIRES_TODAY -> expiresTodayCount++
                ExpiryStatus.EXPIRING_SOON -> expiringSoonCount++
                ExpiryStatus.SAFE -> Unit
            }
        }

        // Nothing needs attention, so stay quiet.
        if (expiredCount == 0 && expiresTodayCount == 0 && expiringSoonCount == 0) {
            return Result.success()
        }

        // No permission or notifications turned off: finish quietly instead of crashing.
        if (!canPostNotifications()) {
            return Result.success()
        }

        createNotificationChannel()
        showNotification(expiredCount, expiresTodayCount, expiringSoonCount)
        return Result.success()
    }

    /** Checks both the Android 13+ runtime permission and the system notification switch. */
    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        return NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()
    }

    /**
     * Android 8+ groups notifications into channels, and every notification must
     * belong to one. Users can change the sound or importance of this channel in Settings.
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            )
            applicationContext
                .getSystemService(NotificationManager::class.java)
                ?.createNotificationChannel(channel)
        }
    }

    /** Builds and posts one summary notification. Permission was checked before this call. */
    @SuppressLint("MissingPermission")
    private fun showNotification(
        expiredCount: Int,
        expiresTodayCount: Int,
        expiringSoonCount: Int
    ) {
        val summaryParts = buildList {
            if (expiredCount > 0) add("$expiredCount expired")
            if (expiresTodayCount > 0) add("$expiresTodayCount due today")
            if (expiringSoonCount > 0) add("$expiringSoonCount expiring soon")
        }
        val summaryText = summaryParts.joinToString(", ")

        // Tapping the notification opens MainActivity, just like tapping the app icon.
        val openAppIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        // FLAG_IMMUTABLE means no other app can change this intent; Android 12+ requires
        // every PendingIntent to say whether it is mutable or immutable.
        // FLAG_UPDATE_CURRENT keeps the saved intent up to date if it already exists.
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Expiry reminder")
            .setContentText(summaryText)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        // Fixed id: a new daily reminder replaces the previous one instead of piling up.
        NotificationManagerCompat.from(applicationContext)
            .notify(NOTIFICATION_ID, notification)
    }
}

package com.sherubhai3d.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Sheru reminder notifications — two a day (11:00 and 19:00 local time),
 * rotating through fun messages so testers (and later, players) remember
 * to come and play with Sheru.
 *
 * How it works: [SheruReminders.scheduleNext] queues a one-time WorkManager
 * job for the next reminder slot. When it runs, [SheruReminderWorker] shows
 * the notification (unless the app is already open) and queues the next
 * slot, so the reminders keep going even if the app is not opened for days.
 * Opening the app also re-queues the next slot, which keeps the times
 * correct if the phone's timezone changes.
 *
 * Everything is local: no server, no account, nothing leaves the device.
 * If the user does not allow notifications, nothing is shown.
 */
object SheruReminders {

    private const val WORK_NAME = "sheru_reminder_next"
    private const val CHANNEL_ID = "sheru_reminders"
    private const val NOTIFICATION_ID = 2001
    private const val PREFS = "sheru_reminders"
    private const val KEY_MESSAGE_INDEX = "message_index"
    private const val KEY_PERMISSION_ASKED = "permission_asked"

    /** Reminder times of day (24-hour clock, local time). */
    private val reminderHours = intArrayOf(11, 19)

    private val messages = listOf(
        "Come play with Sheru! 🦁" to
            "New fun sounds and surprises are waiting for you.",
        "It's playtime! 🦁" to
            "Come dance with Sheru.",
        "Sheru learned some new moves! 🦁" to
            "Come check them out.",
    )

    /** True while the app is on screen — no point reminding then. */
    @Volatile
    var appOpen: Boolean = false

    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED

    /** Ask once, with a friendly explanation first (see MainActivity). */
    fun shouldAskPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasPermission(context) &&
            !prefs(context).getBoolean(KEY_PERMISSION_ASKED, false)

    fun markPermissionAsked(context: Context) {
        prefs(context).edit().putBoolean(KEY_PERMISSION_ASKED, true).apply()
    }

    /** Queue the next 11:00 / 19:00 reminder, replacing any queued one. */
    fun scheduleNext(context: Context) {
        val delayMs = millisUntilNextSlot()
        val request = OneTimeWorkRequestBuilder<SheruReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    private fun millisUntilNextSlot(): Long {
        val now = Calendar.getInstance()
        for (hour in reminderHours) {
            val slot = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (slot.after(now)) return slot.timeInMillis - now.timeInMillis
        }
        // Both of today's slots have passed — first slot tomorrow.
        val tomorrow = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, reminderHours.first())
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return tomorrow.timeInMillis - now.timeInMillis
    }

    internal fun showNextReminder(context: Context) {
        if (appOpen || !hasPermission(context)) return
        val notifications =
            context.getSystemService(NotificationManager::class.java) ?: return
        if (!notifications.areNotificationsEnabled()) return

        notifications.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Sheru reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Fun reminders to come and play with Sheru"
            }
        )

        val index = prefs(context).getInt(KEY_MESSAGE_INDEX, 0)
        val (title, body) = messages[index % messages.size]
        prefs(context).edit().putInt(KEY_MESSAGE_INDEX, index + 1).apply()

        val openApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            openApp,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val reminder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_sheru_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .build()
        try {
            notifications.notify(NOTIFICATION_ID, reminder)
        } catch (_: SecurityException) {
            // Permission was revoked between the check and showing it.
        }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

class SheruReminderWorker(
    context: Context,
    parameters: WorkerParameters,
) : Worker(context, parameters) {

    override fun doWork(): Result {
        SheruReminders.showNextReminder(applicationContext)
        // Always queue the following slot, even if this one was skipped
        // (app open / notifications off), so reminders never stop.
        SheruReminders.scheduleNext(applicationContext)
        return Result.success()
    }
}

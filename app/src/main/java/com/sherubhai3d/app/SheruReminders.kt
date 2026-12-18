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
import androidx.work.workDataOf
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Sheru reminder notifications — four a day (08:30, 11:00, 15:00 and
 * 19:00 local time) so testers (and later, players) remember to come
 * and play with Sheru. Morning and afternoon have their own messages;
 * the 11:00 and 19:00 slots rotate through the fun messages below.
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
    internal const val KEY_SLOT_HOUR = "slot_hour"
    internal const val KEY_SLOT_MINUTE = "slot_minute"

    /** One reminder slot: local time plus its own message, or null
     *  message for the rotating ones. */
    private data class ReminderSlot(
        val hour: Int,
        val minute: Int,
        val fixedMessage: Pair<String, String>? = null,
    )

    private val reminderSlots = listOf(
        ReminderSlot(
            8, 30,
            "Good morning from Sheru Bhai! ☀️🦁" to
                "Start your day with a Boli match — billion trillion is waiting!"
        ),
        ReminderSlot(11, 0),
        ReminderSlot(
            15, 0,
            "Sheru is waiting for you! 🦁" to
                "Come spin the Daily Wheel and win locked voices!"
        ),
        ReminderSlot(19, 0),
    )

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

    /** Queue the next reminder slot, replacing any queued one. */
    fun scheduleNext(context: Context) {
        val (slot, delayMs) = nextSlot()
        val request = OneTimeWorkRequestBuilder<SheruReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    KEY_SLOT_HOUR to slot.hour,
                    KEY_SLOT_MINUTE to slot.minute,
                )
            )
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    /** The next slot from now, and how long until it fires. */
    private fun nextSlot(): Pair<ReminderSlot, Long> {
        val now = Calendar.getInstance()
        for (slot in reminderSlots) {
            val slotTime = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, slot.hour)
                set(Calendar.MINUTE, slot.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (slotTime.after(now)) {
                return slot to (slotTime.timeInMillis - now.timeInMillis)
            }
        }
        // All of today's slots have passed — first slot tomorrow.
        val first = reminderSlots.first()
        val tomorrow = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, first.hour)
            set(Calendar.MINUTE, first.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return first to (tomorrow.timeInMillis - now.timeInMillis)
    }

    internal fun showNextReminder(context: Context, slotHour: Int = -1, slotMinute: Int = -1) {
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

        val fixed = reminderSlots
            .firstOrNull { it.hour == slotHour && it.minute == slotMinute }
            ?.fixedMessage
        val (title, body) = if (fixed != null) {
            fixed
        } else {
            val index = prefs(context).getInt(KEY_MESSAGE_INDEX, 0)
            prefs(context).edit().putInt(KEY_MESSAGE_INDEX, index + 1).apply()
            messages[index % messages.size]
        }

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
        SheruReminders.showNextReminder(
            applicationContext,
            inputData.getInt(SheruReminders.KEY_SLOT_HOUR, -1),
            inputData.getInt(SheruReminders.KEY_SLOT_MINUTE, -1),
        )
        // Always queue the following slot, even if this one was skipped
        // (app open / notifications off), so reminders never stop.
        SheruReminders.scheduleNext(applicationContext)
        return Result.success()
    }
}

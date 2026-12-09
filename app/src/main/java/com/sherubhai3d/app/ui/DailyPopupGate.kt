package com.sherubhai3d.app.ui

import android.content.Context

/**
 * Holds back the Daily Spinner / Daily Mystery Box auto-popups for brand-new
 * users, so their first open is just Sheru — not two popups in the face.
 *
 * The popups unlock once EITHER a day has passed since first launch OR the
 * user has spent [MIN_TIME_SPENT_MS] total time in the app. The Daily Spin
 * button on Home still works any time; this gate only controls the popups
 * that appear by themselves.
 *
 * Existing users (app state from before this gate existed) are treated as
 * established, so their daily popups keep working exactly as before.
 */
object DailyPopupGate {
    private const val PREFS = "talking_leo"
    private const val KEY_FIRST_LAUNCH_MS = "sheru_first_launch_ms"
    private const val KEY_TOTAL_TIME_MS = "sheru_total_time_ms"
    private const val DAY_MS = 24L * 60 * 60 * 1000
    private const val MIN_TIME_SPENT_MS = 5L * 60 * 1000

    /** Call once when the app UI starts. Records first launch if needed. */
    fun recordLaunch(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.contains(KEY_FIRST_LAUNCH_MS)) return
        val established = prefs.contains("sheru_coins") ||
            prefs.getInt("sheru_xp", 0) > 0 ||
            !prefs.getString("sheru_daily", "").isNullOrEmpty() ||
            context.getSharedPreferences("sheru_daily_spinner", Context.MODE_PRIVATE)
                .contains("last_spin_date") ||
            context.getSharedPreferences("sheru_daily_mystery_box", Context.MODE_PRIVATE)
                .contains("last_box_date")
        // Established users: first launch long ago, popups unlocked.
        // Brand-new users: the gate starts now.
        val firstLaunch = if (established) 0L else System.currentTimeMillis()
        prefs.edit().putLong(KEY_FIRST_LAUNCH_MS, firstLaunch).apply()
    }

    fun addTimeSpent(context: Context, ms: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val total = prefs.getLong(KEY_TOTAL_TIME_MS, 0L) + ms
        prefs.edit().putLong(KEY_TOTAL_TIME_MS, total).apply()
    }

    fun popupsUnlocked(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val firstLaunch = prefs.getLong(KEY_FIRST_LAUNCH_MS, 0L)
        if (firstLaunch == 0L) return true
        if (System.currentTimeMillis() - firstLaunch >= DAY_MS) return true
        return prefs.getLong(KEY_TOTAL_TIME_MS, 0L) >= MIN_TIME_SPENT_MS
    }
}

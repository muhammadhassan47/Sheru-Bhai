package com.sherubhai3d.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * "Rate Us" prompt state.
 *
 * The Home Rate Us button is shown when a prompt is due: the first time
 * after this update, then again every other day if the user taps
 * "Later". Once the user taps "Rate now" (which opens the app's Google
 * Play page, where testers can rate / share their testing experience)
 * the button is never shown again. Google does not tell the app
 * whether a review was actually submitted, so tapping Rate now is
 * treated as done — the user is never nagged after that.
 *
 * A permanent Rate Us button also lives in Settings for anyone who
 * wants to rate later anyway.
 */
object RateUsRepository {
    private const val PREFS = "sheru_rate_us"
    private const val KEY_SUBMITTED = "review_submitted"
    private const val KEY_NEXT_PROMPT_AT = "next_prompt_at"
    private const val TWO_DAYS_MS = 2L * 24L * 60L * 60L * 1000L

    /** True when the Home Rate Us button should be showing. */
    fun isPromptDue(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_SUBMITTED, false)) return false
        return System.currentTimeMillis() >= prefs.getLong(KEY_NEXT_PROMPT_AT, 0L)
    }

    /** "Later": hide the button and show it again in two days. */
    fun snooze(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_NEXT_PROMPT_AT, System.currentTimeMillis() + TWO_DAYS_MS)
            .apply()
    }

    /** The user went to rate: never prompt again. */
    fun markSubmitted(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SUBMITTED, true)
            .apply()
    }

    /**
     * Opens this app's Google Play page (market:// first, web fallback),
     * where the user can rate the app and share their experience.
     * Returns false if no store/browser could be opened.
     */
    fun openPlayStorePage(context: Context): Boolean {
        val packageName = context.packageName.removeSuffix(".debug")
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$packageName")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(marketIntent)
            true
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(
                            "https://play.google.com/store/apps/details?id=$packageName"
                        )
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                true
            } catch (_: Exception) {
                false
            }
        } catch (_: Exception) {
            false
        }
    }
}

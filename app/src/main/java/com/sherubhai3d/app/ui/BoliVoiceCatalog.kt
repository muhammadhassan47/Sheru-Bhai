package com.sherubhai3d.app.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sherubhai3d.app.R

/**
 * One of Sheru's Boli voices. [resId] is null for locked voices that have
 * no recording yet — those are placeholders for voices the user will
 * upload later, and they can never be awarded until a recording exists.
 * [unlockedByDefault] is false for voices that start locked and must be
 * won (Boli mystery box, Daily Spinner, Daily Mystery Box); true for the
 * voices that are playable from the start.
 */
data class BoliVoiceItem(
    val id: String,
    val name: String,
    val description: String,
    val resId: Int?,
    val unlockedByDefault: Boolean = true,
)

/**
 * The full Boli voice catalogue: 8 recorded voices — 5 playable from the
 * start (1–5) and 3 locked ones (6–8) that can be won from Boli mystery
 * boxes, the Daily Spinner and the Daily Mystery Box — plus 2 locked
 * slots (9–10) for future uploads. A locked voice with a recording plays
 * as soon as it is won. To add a new voice, give it a resId and set
 * unlockedByDefault = false to keep it locked.
 */
object BoliVoiceCatalog {
    val all: List<BoliVoiceItem> = listOf(
        BoliVoiceItem(
            "sheru_boli_1",
            "Sheru Boli 1",
            "One of Sheru's recorded Boli lines.",
            R.raw.sheru_bhai_1,
        ),
        BoliVoiceItem(
            "sheru_boli_2",
            "Sheru Boli 2",
            "One of Sheru's recorded Boli lines.",
            R.raw.sheru_bhai_2,
        ),
        BoliVoiceItem(
            "sheru_boli_3",
            "Sheru Boli 3",
            "One of Sheru's recorded Boli lines.",
            R.raw.sheru_bhai_3,
        ),
        BoliVoiceItem(
            "sheru_boli_4",
            "Sheru Boli 4",
            "One of Sheru's recorded Boli lines.",
            R.raw.sheru_bhai_4,
        ),
        BoliVoiceItem(
            "sheru_boli_5",
            "Sheru Boli 5",
            "One of Sheru's recorded Boli lines.",
            R.raw.sheru_bhai_5,
        ),
        BoliVoiceItem(
            "sheru_boli_6",
            "Arban Kharban Chant",
            "One of Sheru's recorded Boli lines.",
            R.raw.sheru_bhai_6,
            unlockedByDefault = false,
        ),
        BoliVoiceItem(
            "sheru_boli_7",
            "Sheru Boli 7",
            "One of Sheru's recorded Boli lines.",
            R.raw.sheru_bhai,
            unlockedByDefault = false,
        ),
        BoliVoiceItem(
            "sheru_boli_8",
            "Sheru Boli 8",
            "One of Sheru's recorded Boli lines.",
            R.raw.sheru_bid,
            unlockedByDefault = false,
        ),
        BoliVoiceItem(
            "sheru_boli_9",
            "Boli Voice 9",
            "A new Sheru voice — win it from Boli, spins and mystery boxes!",
            null,
        ),
        BoliVoiceItem(
            "sheru_boli_10",
            "Boli Voice 10",
            "A new Sheru voice — win it from Boli, spins and mystery boxes!",
            null,
        ),
    )

    fun byId(id: String): BoliVoiceItem? = all.find { it.id == id }
}

/** Persists which Boli voices are unlocked and which (up to 3) Sheru uses in Boli. */
object BoliVoiceRepository {
    private const val PREFS = "sheru_boli_voices"
    private const val KEY_UNLOCKED = "unlocked_ids"
    private const val KEY_SELECTED = "selected_ids"
    const val MAX_SELECTED = 3

    private fun defaultUnlocked(): Set<String> =
        BoliVoiceCatalog.all.filter { it.resId != null && it.unlockedByDefault }.map { it.id }.toSet()

    fun unlockedIds(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_UNLOCKED)) {
            prefs.edit().putStringSet(KEY_UNLOCKED, defaultUnlocked()).apply()
            return defaultUnlocked()
        }
        return prefs.getStringSet(KEY_UNLOCKED, defaultUnlocked()) ?: defaultUnlocked()
    }

    fun isUnlocked(context: Context, id: String): Boolean = id in unlockedIds(context)

    /** Unlocks a voice. Returns true if it was newly unlocked. A voice with
     *  no recording yet can still be unlocked — it simply plays once its
     *  recording is added. */
    fun unlock(context: Context, id: String): Boolean {
        if (BoliVoiceCatalog.byId(id) == null) return false
        val unlocked = unlockedIds(context).toMutableSet()
        if (!unlocked.add(id)) return false
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_UNLOCKED, unlocked).apply()
        return true
    }

    /** Locked voices that can be won (includes the ones waiting for a recording). */
    fun unlockableLockedVoices(context: Context): List<BoliVoiceItem> {
        val unlocked = unlockedIds(context)
        return BoliVoiceCatalog.all.filter { it.id !in unlocked }
    }

    /** Unlocks one random winnable voice, or null when none is available. */
    fun unlockRandomVoice(context: Context): BoliVoiceItem? {
        val candidates = unlockableLockedVoices(context)
        if (candidates.isEmpty()) return null
        val voice = candidates.random()
        return if (unlock(context, voice.id)) voice else null
    }

    fun selectedIds(context: Context): List<String> {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_SELECTED, emptySet()) ?: emptySet()
        val unlocked = unlockedIds(context)
        return saved.filter { it in unlocked }.take(MAX_SELECTED)
    }

    fun setSelected(context: Context, ids: List<String>) {
        val unlocked = unlockedIds(context)
        val clean = ids.filter { it in unlocked }.take(MAX_SELECTED)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_SELECTED, clean.toSet()).apply()
    }

    /**
     * Raw voice clips Sheru uses in Boli: the user's picked (up to 3),
     * or all unlocked voices when nothing is picked.
     */
    fun selectedVoiceResIds(context: Context): List<Int> {
        val selected = selectedIds(context)
            .mapNotNull { BoliVoiceCatalog.byId(it)?.resId }
        if (selected.isNotEmpty()) return selected
        return BoliVoiceCatalog.all
            .filter { it.id in unlockedIds(context) }
            .mapNotNull { it.resId }
    }
}

/**
 * One voice row: a play button to listen first and a select tick (up to 3)
 * for unlocked voices that have a recording; a greyed-out lock for voices
 * that are not unlocked yet; and a "recording coming soon" note for voices
 * that are unlocked but have no recording yet.
 */
@Composable
fun BoliVoiceRow(
    voice: BoliVoiceItem,
    isUnlocked: Boolean,
    isSelected: Boolean,
    isPlaying: Boolean,
    onPreview: () -> Unit,
    onToggleSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasAudio = voice.resId != null
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isSelected) Color(0xFFFFD54F).copy(alpha = 0.22f)
                else Color.Black.copy(alpha = 0.45f)
            )
            .clickable(enabled = isUnlocked && hasAudio) { onToggleSelect() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isUnlocked && hasAudio) {
            IconButton(
                onClick = onPreview,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Stop preview" else "Listen",
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(22.dp)
                )
            }
        } else if (isUnlocked) {
            Text(
                text = "🎙️",
                fontSize = 20.sp,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "Locked",
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = voice.name,
                color = if (isUnlocked) Color.White else Color.White.copy(alpha = 0.6f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = when {
                    !isUnlocked -> "🔒 Locked — win it from Boli, spins and mystery boxes!"
                    !hasAudio -> "🎙️ Unlocked! The recording is coming soon."
                    else -> voice.description
                },
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 11.sp,
                maxLines = 2
            )
        }
        if (isUnlocked && hasAudio) {
            Icon(
                imageVector = if (isSelected) Icons.Filled.CheckCircle
                else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (isSelected) "Selected for Boli" else "Not selected",
                tint = if (isSelected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.6f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

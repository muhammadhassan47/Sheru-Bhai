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
 * One Boli voice. [character] is "Sheru", "Bear" or "Tiger": Sheru's
 * voices live in the Boli Voices list (pick up to 3 for matches), Bear
 * and Tiger voices live in More Voices and join that opponent's battle
 * rotation once unlocked. [resId] is null for locked voices that have
 * no recording yet. [unlockedByDefault] is false for voices that start
 * locked and must be won (Boli mystery box, Daily Spinner, Daily
 * Mystery Box); true for the voices playable from the start.
 */
data class BoliVoiceItem(
    val id: String,
    val name: String,
    val description: String,
    val resId: Int?,
    val unlockedByDefault: Boolean = true,
    val character: String = "Sheru",
)

/**
 * The full Boli voice catalogue:
 * - Sheru: 10 voices — 1–5 playable from the start, 6–10 locked.
 * - Bear: 6 voices — 1–3 playable from the start, 4–6 locked.
 * - Tiger: 5 voices — 1–3 playable from the start, 4–5 locked.
 * Locked voices are won from the Boli win mystery box, the Daily
 * Spinner and the Daily Mystery Box, and play as soon as they are won.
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
            "Sheru Boli 9",
            "One of Sheru's recorded Boli lines.",
            R.raw.sheru_bhai_9,
            unlockedByDefault = false,
        ),
        BoliVoiceItem(
            "sheru_boli_10",
            "Sheru Boli 10",
            "One of Sheru's recorded Boli lines.",
            R.raw.sheru_bhai_10,
            unlockedByDefault = false,
        ),
        // Bear voices (More Voices). 1–3 from the start, 4–6 locked.
        BoliVoiceItem(
            "bear_voice_1",
            "Bear Voice 1",
            "One of Bear Bhai's Boli lines.",
            R.raw.bear_boli_orion_1,
            character = "Bear",
        ),
        BoliVoiceItem(
            "bear_voice_2",
            "Bear Voice 2",
            "One of Bear Bhai's Boli lines.",
            R.raw.bear_boli_orion_2,
            character = "Bear",
        ),
        BoliVoiceItem(
            "bear_voice_3",
            "Bear Voice 3",
            "One of Bear Bhai's Boli lines.",
            R.raw.bear_boli_orion_3,
            character = "Bear",
        ),
        BoliVoiceItem(
            "bear_voice_4",
            "Bear Voice 4",
            "One of Bear Bhai's Boli lines.",
            R.raw.bear_leo_aaja,
            unlockedByDefault = false,
            character = "Bear",
        ),
        BoliVoiceItem(
            "bear_voice_5",
            "Bear Voice 5",
            "One of Bear Bhai's Boli lines.",
            R.raw.bear_leo_kya_re,
            unlockedByDefault = false,
            character = "Bear",
        ),
        BoliVoiceItem(
            "bear_voice_6",
            "Bear Voice 6",
            "One of Bear Bhai's Boli lines.",
            R.raw.bear_leo_oye,
            unlockedByDefault = false,
            character = "Bear",
        ),
        // Tiger voices (More Voices). 1–3 from the start, 4–5 locked.
        BoliVoiceItem(
            "tiger_voice_1",
            "Tiger Voice 1",
            "One of Tiger's Boli lines.",
            R.raw.tiger_voice_1,
            character = "Tiger",
        ),
        BoliVoiceItem(
            "tiger_voice_2",
            "Tiger Voice 2",
            "One of Tiger's Boli lines.",
            R.raw.tiger_voice_2,
            character = "Tiger",
        ),
        BoliVoiceItem(
            "tiger_voice_3",
            "Tiger Voice 3",
            "One of Tiger's Boli lines.",
            R.raw.tiger_voice_3,
            character = "Tiger",
        ),
        BoliVoiceItem(
            "tiger_voice_4",
            "Tiger Voice 4",
            "One of Tiger's Boli lines.",
            R.raw.tiger_castor_power,
            unlockedByDefault = false,
            character = "Tiger",
        ),
        BoliVoiceItem(
            "tiger_voice_5",
            "Tiger Voice 5",
            "One of Tiger's Boli lines.",
            R.raw.tiger_castor,
            unlockedByDefault = false,
            character = "Tiger",
        ),
    )

    fun forCharacter(character: String): List<BoliVoiceItem> =
        all.filter { it.character == character }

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
        val saved = prefs.getStringSet(KEY_UNLOCKED, emptySet()) ?: emptySet()
        // Default voices are always unlocked. Unioning them in also
        // migrates older installs whose saved set predates the Bear
        // and Tiger voices joining the catalogue.
        val unlocked = saved + defaultUnlocked()
        if (unlocked != saved) {
            prefs.edit().putStringSet(KEY_UNLOCKED, unlocked).apply()
        }
        return unlocked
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
        // Only Sheru's voices can be picked for his bids.
        return saved.filter { id ->
            id in unlocked && BoliVoiceCatalog.byId(id)?.character == "Sheru"
        }.take(MAX_SELECTED)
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
        return BoliVoiceCatalog.forCharacter("Sheru")
            .filter { it.id in unlockedIds(context) }
            .mapNotNull { it.resId }
    }

    /**
     * Raw voice clips an opponent (Bear / Tiger) uses in Boli: every
     * unlocked voice for that character. Locked voices join the
     * rotation as soon as they are won.
     */
    fun opponentVoiceResIds(context: Context, character: String): List<Int> =
        BoliVoiceCatalog.forCharacter(character)
            .filter { it.id in unlockedIds(context) }
            .mapNotNull { it.resId }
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
    showSelect: Boolean = true,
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
        if (showSelect && isUnlocked && hasAudio) {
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

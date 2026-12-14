package com.sherubhai3d.app.ui

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import java.time.LocalDate
import kotlin.random.Random

/** Once-per-day mystery box state (same date pattern as the Daily Spinner). */
object DailyMysteryBoxRepository {
    private const val PREFS = "sheru_daily_mystery_box"
    private const val KEY_LAST_BOX_DATE = "last_box_date"

    fun canOpenToday(context: Context): Boolean {
        val last = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LAST_BOX_DATE, "") ?: ""
        return last != LocalDate.now().toString()
    }

    fun markOpenedToday(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_BOX_DATE, LocalDate.now().toString())
            .apply()
    }
}

private sealed interface DailyBoxPrize {
    data class Coins(val amount: Int) : DailyBoxPrize
    data class Trophy(val item: TrophyItem) : DailyBoxPrize
    data class Voice(val voice: BoliVoiceItem) : DailyBoxPrize
    /** A locked car, house, or bidding item unlocked from the collection. */
    data class Unlock(val reward: MysteryUnlockReward) : DailyBoxPrize
}

/** Display values for an [DailyBoxPrize.Unlock] reward. */
private data class Quad(
    val emoji: String,
    val title: String,
    val subtitle: String,
    val imageUrl: String?,
)

/**
 * The Daily Mystery Box: pops up once a day with a gift from Sheru. Tap the
 * box to open it — inside can be coins, a trophy, a locked Boli voice
 * (when a new voice with a recording is waiting to be won), or a locked
 * car, house, or bidding item from the collection.
 */
@Composable
fun DailyMysteryBoxDialog(
    onDismiss: () -> Unit,
    onBonusCoins: (Int) -> Unit,
) {
    val context = LocalContext.current
    var opening by remember { mutableStateOf(false) }
    var revealed by remember { mutableStateOf(false) }
    var prize by remember { mutableStateOf<DailyBoxPrize?>(null) }

    fun openBox() {
        if (opening) return
        opening = true
        // Roll the prize: a winnable Boli voice first (30%), then a locked
        // car/house/bidding item from the collection (25%), else a trophy
        // (50% when any is unowned), else bonus coins.
        val voice = if (Random.nextInt(100) < 30) {
            BoliVoiceRepository.unlockRandomVoice(context)
        } else {
            null
        }
        val rolled: DailyBoxPrize = when {
            voice != null -> DailyBoxPrize.Voice(voice)
            else -> {
                val unlock = if (Random.nextInt(100) < 25) {
                    CollectionUnlockRepository.unlockRandomReward(context)
                } else {
                    null
                }
                if (unlock != null) {
                    DailyBoxPrize.Unlock(unlock)
                } else {
                    val unowned = AllTrophies.filter {
                        it.id !in TrophyRoomRepository.ownedIds(context)
                    }
                    if (unowned.isNotEmpty() && Random.nextInt(100) < 50) {
                        val trophy = TrophyRoomRepository.awardRandomUnowned(context)
                        if (trophy != null) DailyBoxPrize.Trophy(trophy)
                        else DailyBoxPrize.Coins(listOf(500, 1000, 2500).random())
                    } else {
                        DailyBoxPrize.Coins(listOf(500, 1000, 2500).random())
                    }
                }
            }
        }
        prize = rolled
        if (rolled is DailyBoxPrize.Coins) {
            onBonusCoins(rolled.amount)
        }
        DailyMysteryBoxRepository.markOpenedToday(context)
    }

    LaunchedEffect(opening) {
        if (opening) {
            kotlinx.coroutines.delay(750)
            revealed = true
        }
    }

    val boxScale by animateFloatAsState(
        targetValue = if (opening && !revealed) 1.12f else 1f,
        label = "dailyBoxScale"
    )

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF241A14))
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "🎁 Daily Mystery Box",
                color = Color(0xFFFFD54F),
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "A gift from Sheru — once a day!",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            if (!revealed) {
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .scale(boxScale)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFFFD54F))
                        .clickable { openBox() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (opening) "Opening…" else "🎁",
                        color = Color(0xFF4E342E),
                        fontSize = if (opening) 18.sp else 64.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Tap the box to open it!",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onDismiss) {
                    Text("Maybe later", color = Color.White.copy(alpha = 0.75f))
                }
            } else {
                val p = prize
                if (p is DailyBoxPrize.Coins) {
                    Text(text = "🪙", fontSize = 56.sp)
                    Text(
                        text = "+${p.amount} Coins!",
                        color = Color(0xFFFFD54F),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Added to your coins!",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                } else if (p is DailyBoxPrize.Trophy) {
                    Text(text = p.item.emoji, fontSize = 56.sp)
                    Text(
                        text = "🏆 ${p.item.title}!",
                        color = Color(0xFFFFD54F),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${p.item.rarity.label} • Added to Trophy Room!",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                } else if (p is DailyBoxPrize.Voice) {
                    Text(text = "🎙️", fontSize = 56.sp)
                    Text(
                        text = "Boli Voice Unlocked!",
                        color = Color(0xFFFFD54F),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (p.voice.character == "Sheru")
                            "${p.voice.name} — now in your Boli Voices list!"
                        else
                            "${p.voice.name} — now in your More Voices list!",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                } else if (p is DailyBoxPrize.Unlock) {
                    val (emoji, title, subtitle, imageUrl) = when (val r = p.reward) {
                        is MysteryUnlockReward.Car -> Quad(
                            "🏎️",
                            "🏎️ ${r.item.title}!",
                            "${r.item.priceTag} • Added to Sheru's Garage!",
                            r.item.imageUrl
                        )
                        is MysteryUnlockReward.House -> Quad(
                            "🏰",
                            "🏰 ${r.item.title}!",
                            "${r.item.priceTag} • Added to Sheru's Mansions!",
                            r.item.imageUrl
                        )
                        is MysteryUnlockReward.BiddingItem -> Quad(
                            "💎",
                            "💎 ${r.item.title}!",
                            "Now selectable in the Boli Arena!",
                            null
                        )
                    }
                    if (imageUrl != null) {
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = title,
                            modifier = Modifier
                                .size(140.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(text = emoji, fontSize = 56.sp)
                    }
                    Text(
                        text = title,
                        color = Color(0xFFFFD54F),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFD54F),
                        contentColor = Color(0xFF4E342E)
                    )
                ) {
                    Text("Collect!", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

package com.sherubhai3d.app.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.os.SystemClock
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random
import kotlinx.coroutines.launch

/** Possible rewards on a Daily Spinner slice. */
sealed interface SpinnerReward {
    data class BiddingItem(val item: BoliAuctionItem) : SpinnerReward
    data class House(val index: Int, val item: LuxuryGalleryItem) : SpinnerReward
    data class Car(val index: Int, val item: LuxuryGalleryItem) : SpinnerReward
    data class Trophy(val item: TrophyItem) : SpinnerReward
    data class Voice(val voice: BoliVoiceItem) : SpinnerReward
    data object TryAgain : SpinnerReward
}

data class SpinnerSlice(
    val shortLabel: String,
    val emoji: String,
    val wedgeColor: Color,
    val reward: SpinnerReward,
)

/** The picture a wheel slice can show (bidding items, houses and cars have one). */
private fun spinnerSliceImageRes(slice: SpinnerSlice): Int? = when (val reward = slice.reward) {
    is SpinnerReward.BiddingItem -> reward.item.imageRes
    is SpinnerReward.House -> reward.item.imageRes
    is SpinnerReward.Car -> reward.item.imageRes
    else -> null
}

data class SpinnerOutcome(
    val isTryAgain: Boolean,
    val badge: String,
    val title: String,
    val subtitle: String,
    val emoji: String = "🎁",
    @DrawableRes val imageRes: Int? = null,
    /** Cloudinary photo URL (gallery cars/houses); shown instead of [imageRes] when set. */
    val imageUrl: String? = null,
    val accent: Color = Color(0xFFFFD54F),
)

/**
 * Manages the once-per-day Daily Spinner state, wheel slice generation,
 * and applying unlocked rewards across Bidding Items, Mansions, Cars, and Trophy Room.
 */
object DailySpinnerRepository {
    private const val PREFS = "sheru_daily_spinner"
    private const val KEY_LAST_SPIN_DATE = "last_spin_date"

    fun canSpinToday(context: Context): Boolean {
        val last = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LAST_SPIN_DATE, "") ?: ""
        return last != LocalDate.now().toString()
    }

    fun markSpunToday(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_SPIN_DATE, LocalDate.now().toString())
            .apply()
    }

    private fun shortLabel(title: String): String {
        val clean = title.trim()
        return if (clean.length <= 12) clean else clean.take(11).trimEnd() + "…"
    }

    private fun biddingSlice(item: BoliAuctionItem, color: Color): SpinnerSlice {
        val label = when (item) {
            BoliAuctionItem.GOLD_STONE -> "Gold Stone"
            BoliAuctionItem.DIAMOND_CROWN -> "Crown"
            BoliAuctionItem.MARS_RUBY -> "Mars Ruby"
            BoliAuctionItem.EMERALD_SCEPTER -> "Scepter"
            BoliAuctionItem.GOLDEN_JET -> "24K Jet"
            BoliAuctionItem.DIAMOND_THRONE -> "Throne"
            BoliAuctionItem.GOLDEN_LION -> "Gold Lion"
        }
        return SpinnerSlice(label, "💎", color, SpinnerReward.BiddingItem(item))
    }

    private fun houseSlice(index: Int, item: LuxuryGalleryItem, color: Color): SpinnerSlice {
        val label = when (index) {
            0 -> "Sky Cinema"
            1 -> "Cliff Dome"
            2 -> "Neon Atrium"
            3 -> "Cyber House"
            else -> shortLabel(item.title)
        }
        return SpinnerSlice(label, "🏰", color, SpinnerReward.House(index, item))
    }

    private fun carSlice(index: Int, item: LuxuryGalleryItem, color: Color): SpinnerSlice {
        val label = when (index) {
            0 -> "Hypercar"
            1 -> "Flying Car"
            2 -> "Pool Cars"
            else -> shortLabel(item.title)
        }
        return SpinnerSlice(label, "🏎️", color, SpinnerReward.Car(index, item))
    }

    /** Generates the wheel: Bidding Items, Houses, Cars, Trophies, Try Again and TWO locked-voice slices whenever at least two locked voices remain. */
    fun generateWheelSlices(context: Context): List<SpinnerSlice> {
        val palette = listOf(
            Color(0xFFC62828), // Royal Crimson
            Color(0xFF1565C0), // Sapphire Blue
            Color(0xFF2E7D32), // Emerald Green
            Color(0xFF6A1B9A), // Royal Purple
            Color(0xFFE65100), // Burnt Amber
            Color(0xFF00838F), // Teal Diamond
            Color(0xFFAD1457), // Ruby Rose
            Color(0xFF4E342E), // Rich Bronze (for Try Again / Gold)
        )

        val lockedBidding = BoliAuctionItem.entries.filter {
            !CollectionUnlockRepository.isBiddingItemUnlocked(context, it)
        }
        val biddingPool = (lockedBidding.shuffled() + BoliAuctionItem.entries.shuffled()).distinct()
        val pickedBidding = biddingPool.take(2)

        val lockedHouseIdx = (1 until SheruHouseCollection.size).filter {
            !CollectionUnlockRepository.isHouseUnlocked(context, it)
        }
        val houseIndices = (lockedHouseIdx.shuffled() + SheruHouseCollection.indices.shuffled()).distinct()
        val pickedHouseIdx = houseIndices.take(2)

        val lockedCarIdx = (1 until SheruCarCollection.size).filter {
            !CollectionUnlockRepository.isCarUnlocked(context, it)
        }
        val carIndices = (lockedCarIdx.shuffled() + SheruCarCollection.indices.shuffled()).distinct()
        val pickedCarIdx = carIndices.first()

        val ownedTrophies = TrophyRoomRepository.ownedIds(context)
        val unownedTrophies = AllTrophies.filter { it.id !in ownedTrophies }
        val trophyPool = (unownedTrophies.shuffled() + AllTrophies.shuffled()).distinctBy { it.id }
        val pickedTrophies = trophyPool.take(2)

        // TWO different locked voices join EVERY wheel (while at least two
        // remain locked), so voices unlock more often and no daily wheel
        // is ever missing a voice slice. With one locked voice left the
        // wheel carries that one; with none, no voice slice is needed.
        val winnableVoices = BoliVoiceRepository.unlockableLockedVoices(context)
            .shuffled()
            .take(2)

        val rawItems = buildList {
            add(biddingSlice(pickedBidding[0], Color.Unspecified))
            add(houseSlice(pickedHouseIdx[0], SheruHouseCollection[pickedHouseIdx[0]], Color.Unspecified))
            add(carSlice(pickedCarIdx, SheruCarCollection[pickedCarIdx], Color.Unspecified))
            add(
                SpinnerSlice(
                    shortLabel(pickedTrophies[0].title),
                    pickedTrophies[0].emoji,
                    Color.Unspecified,
                    SpinnerReward.Trophy(pickedTrophies[0])
                )
            )
            add(
                SpinnerSlice(
                    "Try Again",
                    "🔄",
                    Color.Unspecified,
                    SpinnerReward.TryAgain
                )
            )
            add(biddingSlice(pickedBidding[1], Color.Unspecified))
            add(houseSlice(pickedHouseIdx[1], SheruHouseCollection[pickedHouseIdx[1]], Color.Unspecified))
            add(
                SpinnerSlice(
                    shortLabel(pickedTrophies[1].title),
                    pickedTrophies[1].emoji,
                    Color.Unspecified,
                    SpinnerReward.Trophy(pickedTrophies[1])
                )
            )
            for (voice in winnableVoices) {
                add(
                    SpinnerSlice(
                        shortLabel(voice.name),
                        "🎙️",
                        Color.Unspecified,
                        SpinnerReward.Voice(voice)
                    )
                )
            }
        }.shuffled()

        return rawItems.mapIndexed { idx, slice ->
            slice.copy(wedgeColor = palette[idx % palette.size])
        }
    }

    /** Applies the winning [slice] to persistent storage and returns a displayable outcome. */
    fun applyReward(
        context: Context,
        slice: SpinnerSlice,
        onBonusCoins: (Int) -> Unit,
    ): SpinnerOutcome {
        return when (val reward = slice.reward) {
            SpinnerReward.TryAgain -> SpinnerOutcome(
                isTryAgain = true,
                badge = "🔄 TRY AGAIN!",
                title = "Free Re-Spin!",
                subtitle = "Lucky! Spin the wheel again right now!",
                emoji = "🔄",
                accent = Color(0xFFFFD54F),
            )

            is SpinnerReward.BiddingItem -> {
                markSpunToday(context)
                val unlockedNow = CollectionUnlockRepository.unlockBiddingItem(context, reward.item)
                if (unlockedNow) {
                    SpinnerOutcome(
                        isTryAgain = false,
                        badge = "💎 BIDDING ITEM UNLOCKED!",
                        title = reward.item.title,
                        subtitle = "Now selectable in the Boli Arena!",
                        imageRes = reward.item.imageRes,
                        accent = reward.item.accent,
                    )
                } else {
                    onBonusCoins(500)
                    SpinnerOutcome(
                        isTryAgain = false,
                        badge = "🪙 +500 BONUS COINS!",
                        title = reward.item.title,
                        subtitle = "Already unlocked • +500 Coins added!",
                        imageRes = reward.item.imageRes,
                        accent = Color(0xFFFFD54F),
                    )
                }
            }

            is SpinnerReward.House -> {
                markSpunToday(context)
                val unlockedNow = CollectionUnlockRepository.unlockHouse(context, reward.index)
                if (unlockedNow) {
                    SpinnerOutcome(
                        isTryAgain = false,
                        badge = "🏰 MANSION UNLOCKED!",
                        title = reward.item.title,
                        subtitle = "${reward.item.priceTag} • Added to Sheru's Mansions!",
                        imageRes = reward.item.imageRes,
                        imageUrl = reward.item.imageUrl,
                        accent = Color(0xFF80DEEA),
                    )
                } else {
                    onBonusCoins(500)
                    SpinnerOutcome(
                        isTryAgain = false,
                        badge = "🪙 +500 BONUS COINS!",
                        title = reward.item.title,
                        subtitle = "Already unlocked • +500 Coins added!",
                        imageRes = reward.item.imageRes,
                        imageUrl = reward.item.imageUrl,
                        accent = Color(0xFFFFD54F),
                    )
                }
            }

            is SpinnerReward.Car -> {
                markSpunToday(context)
                val unlockedNow = CollectionUnlockRepository.unlockCar(context, reward.index)
                if (unlockedNow) {
                    SpinnerOutcome(
                        isTryAgain = false,
                        badge = "🏎️ CAR UNLOCKED!",
                        title = reward.item.title,
                        subtitle = "${reward.item.priceTag} • Added to Sheru's Garage!",
                        imageRes = reward.item.imageRes,
                        imageUrl = reward.item.imageUrl,
                        accent = Color(0xFFFFD54F),
                    )
                } else {
                    onBonusCoins(500)
                    SpinnerOutcome(
                        isTryAgain = false,
                        badge = "🪙 +500 BONUS COINS!",
                        title = reward.item.title,
                        subtitle = "Already unlocked • +500 Coins added!",
                        imageRes = reward.item.imageRes,
                        imageUrl = reward.item.imageUrl,
                        accent = Color(0xFFFFD54F),
                    )
                }
            }

            is SpinnerReward.Trophy -> {
                markSpunToday(context)
                val added = TrophyRoomRepository.addWon(context, reward.item.id)
                if (added != null) {
                    SpinnerOutcome(
                        isTryAgain = false,
                        badge = "🏆 TROPHY UNLOCKED!",
                        title = reward.item.title,
                        subtitle = "${reward.item.rarity.label} • Added to Trophy Room!",
                        emoji = reward.item.emoji,
                        accent = reward.item.rarity.color,
                    )
                } else {
                    onBonusCoins(300)
                    SpinnerOutcome(
                        isTryAgain = false,
                        badge = "🪙 +300 BONUS COINS!",
                        title = reward.item.title,
                        subtitle = "Already in Trophy Room • +300 Coins added!",
                        emoji = "🪙",
                        accent = Color(0xFFFFD54F),
                    )
                }
            }

            is SpinnerReward.Voice -> {
                markSpunToday(context)
                val unlockedNow = BoliVoiceRepository.unlock(context, reward.voice.id)
                if (unlockedNow) {
                    SpinnerOutcome(
                        isTryAgain = false,
                        badge = "🎙️ BOLI VOICE UNLOCKED!",
                        title = reward.voice.name,
                        subtitle = if (reward.voice.character == "Sheru")
                            "Now in your Boli Voices list!"
                        else
                            "Now in your More Voices list!",
                        emoji = "🎙️",
                        accent = Color(0xFFFFD54F),
                    )
                } else {
                    onBonusCoins(500)
                    SpinnerOutcome(
                        isTryAgain = false,
                        badge = "🪙 +500 BONUS COINS!",
                        title = reward.voice.name,
                        subtitle = "Already unlocked • +500 Coins added!",
                        emoji = "🪙",
                        accent = Color(0xFFFFD54F),
                    )
                }
            }
        }
    }
}

/**
 * Pop-up Daily Lucky Wheel dialog:
 * - Spins for 8 seconds with smooth deceleration and pointer tick audio
 * - Contains random Bidding Items, Mansions (Houses), Cars, Trophy Room items, and Try Again
 * - Can only be claimed once per day (Try Again grants an immediate re-spin)
 * - Includes a "Play Later" / close button so the user can dismiss and spin later
 */
@Composable
fun DailySpinnerDialog(
    onDismiss: () -> Unit,
    onBonusCoins: (Int) -> Unit,
    onRewardGranted: () -> Unit,
    onTickSound: () -> Unit,
    onWinSound: (isTryAgain: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    // Big wheel: up to 340dp in portrait (but never wider than the screen).
    val portraitWheelSize = minOf(336.dp, (configuration.screenWidthDp - 76).dp)
    val landscapeWheelSize = 280.dp
    val scope = rememberCoroutineScope()

    val slices = remember { DailySpinnerRepository.generateWheelSlices(context) }
    var canSpinToday by remember { mutableStateOf(DailySpinnerRepository.canSpinToday(context)) }
    var isSpinning by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf<SpinnerOutcome?>(null) }
    val wheelRotation = remember { Animatable(0f) }

    fun spinWheel() {
        if (isSpinning || !canSpinToday) return
        outcome = null
        isSpinning = true
        scope.launch {
            val count = slices.size
            val sweep = 360f / count
            val winIndex = Random.nextInt(count)
            val jitter = (Random.nextFloat() - 0.5f) * (sweep * 0.44f)
            // Top pointer sits at 270 deg (-90 deg). Slice i spans [i*sweep, (i+1)*sweep].
            val targetMod = (270f - (winIndex * sweep + sweep / 2f) + jitter).mod(360f)
            val currentMod = wheelRotation.value.mod(360f)
            val deltaMod = (targetMod - currentMod).mod(360f)
            val extraSpins = (9..12).random() * 360f
            val finalRotation = wheelRotation.value + extraSpins + deltaMod

            var lastSliceUnderPointer = ((270f - wheelRotation.value).mod(360f) / sweep).toInt()
            var lastTickMs = 0L

            wheelRotation.animateTo(
                targetValue = finalRotation,
                animationSpec = tween(
                    durationMillis = 8000,
                    easing = CubicBezierEasing(0.10f, 0.85f, 0.16f, 1.0f)
                )
            ) {
                val sliceIdx = ((270f - value).mod(360f) / sweep).toInt().coerceIn(0, count - 1)
                if (sliceIdx != lastSliceUnderPointer) {
                    lastSliceUnderPointer = sliceIdx
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastTickMs >= 85L) {
                        lastTickMs = now
                        onTickSound()
                    }
                }
            }

            val resolvedIdx = ((270f - wheelRotation.value).mod(360f) / sweep)
                .toInt()
                .coerceIn(0, count - 1)
            val wonSlice = slices[resolvedIdx]
            val result = DailySpinnerRepository.applyReward(context, wonSlice, onBonusCoins)
            outcome = result
            canSpinToday = DailySpinnerRepository.canSpinToday(context)
            isSpinning = false
            onWinSound(result.isTryAgain)
            if (!result.isTryAgain) {
                onRewardGranted()
            }
        }
    }

    Dialog(
        onDismissRequest = {
            if (!isSpinning) onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isSpinning,
            dismissOnClickOutside = !isSpinning
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(horizontal = 14.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = if (isLandscape) 720.dp else 440.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF261710), Color(0xFF140D0A))
                        )
                    )
                    .border(2.dp, Color(0xFFFFD54F), RoundedCornerShape(26.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header row with title + close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🎡 Daily Lucky Spinner",
                            color = Color(0xFFFFD54F),
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = when {
                                isSpinning -> "Good luck, beta! Spinning for 8s..."
                                outcome?.isTryAgain == true -> "Free re-spin! Spin again!"
                                canSpinToday -> "Win Mansions, Cars, Trophies & 2 Locked Voices!"
                                else -> "Today's spin is complete — come back tomorrow!"
                            },
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            maxLines = 2
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = { if (!isSpinning) onDismiss() },
                        enabled = !isSpinning,
                        modifier = Modifier
                            .size(34.dp)
                            .background(Color.White.copy(alpha = 0.12f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Play Later",
                            tint = if (isSpinning) Color.Gray else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                @Composable
                fun ResultAndButtons(modifier: Modifier = Modifier) {
                    Column(
                        modifier = modifier,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val currentOutcome = outcome
                        AnimatedVisibility(
                            visible = currentOutcome != null,
                            enter = fadeIn() + scaleIn(initialScale = 0.85f)
                        ) {
                            if (currentOutcome != null) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.Black.copy(alpha = 0.55f))
                                        .border(1.5.dp, currentOutcome.accent, RoundedCornerShape(18.dp))
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .background(currentOutcome.accent, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = currentOutcome.badge,
                                            color = Color(0xFF3E2723),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (currentOutcome.imageUrl != null) {
                                            AsyncImage(
                                                model = currentOutcome.imageUrl,
                                                contentDescription = currentOutcome.title,
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .clip(RoundedCornerShape(12.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else if (currentOutcome.imageRes != null) {
                                            Image(
                                                painter = painterResource(currentOutcome.imageRes),
                                                contentDescription = currentOutcome.title,
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .clip(RoundedCornerShape(12.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Text(
                                                text = currentOutcome.emoji,
                                                fontSize = 36.sp
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = currentOutcome.title,
                                                color = Color.White,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = currentOutcome.subtitle,
                                                color = currentOutcome.accent,
                                                fontSize = 12.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!canSpinToday && outcome == null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "✅ You already spun today!\nCome back tomorrow for another free spin.",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        if (canSpinToday) {
                            Button(
                                onClick = ::spinWheel,
                                enabled = !isSpinning,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                contentPadding = PaddingValues(vertical = 12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFFD54F),
                                    contentColor = Color(0xFF4E342E),
                                    disabledContainerColor = Color(0xFFFFD54F).copy(alpha = 0.55f),
                                    disabledContentColor = Color(0xFF4E342E)
                                )
                            ) {
                                Text(
                                    text = when {
                                        isSpinning -> "🎡 Spinning..."
                                        outcome?.isTryAgain == true -> "🔄 Spin Again!"
                                        else -> "🎡 Spin Now!"
                                    },
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }

                            OutlinedButton(
                                onClick = onDismiss,
                                enabled = !isSpinning,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color.White
                                )
                            ) {
                                Text(
                                    text = "Play Later",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        } else {
                            Button(
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                contentPadding = PaddingValues(vertical = 12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFFD54F),
                                    contentColor = Color(0xFF4E342E)
                                )
                            ) {
                                Text(
                                    text = if (outcome != null) "Awesome!" else "Close",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (isLandscape) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        SpinnerWheelCanvas(
                            slices = slices,
                            rotationDeg = wheelRotation.value,
                            wheelSize = landscapeWheelSize
                        )
                        ResultAndButtons(modifier = Modifier.weight(1f))
                    }
                } else {
                    SpinnerWheelCanvas(
                        slices = slices,
                        rotationDeg = wheelRotation.value,
                        wheelSize = portraitWheelSize
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    ResultAndButtons(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun SpinnerWheelCanvas(
    slices: List<SpinnerSlice>,
    rotationDeg: Float,
    wheelSize: Dp,
) {
    val context = LocalContext.current
    val blink = rememberInfiniteTransition(label = "wheel_bulbs")
    val bulbPhase by blink.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse),
        label = "bulb_phase"
    )

    val emojiPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
        }
    }

    // Wheel pictures: decode each slice's image once (bidding items, houses,
    // cars). Slices without a picture show their emoji instead. No words are
    // drawn on the wheel at all, so labels can never overlap.
    val sliceBitmaps = remember(slices) {
        slices.map { slice ->
            val res = spinnerSliceImageRes(slice)
            if (res == null) null else try {
                BitmapFactory.decodeResource(context.resources, res)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }
    val centerPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(78, 52, 46)
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
    }

    Box(
        modifier = Modifier.size(wheelSize + 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(wheelSize)) {
            val radius = size.minDimension / 2f
            val cx = size.width / 2f
            val cy = size.height / 2f
            val wheelRadius = radius * 0.90f
            val sweep = 360f / slices.size

            // Outer golden ring
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFF8E1), Color(0xFFFFD54F), Color(0xFFB8860B)),
                    center = Offset(cx, cy),
                    radius = radius
                ),
                radius = radius,
                center = Offset(cx, cy)
            )

            // Rotating pie wedges (picture or emoji only — no words, so
            // nothing can overlap).
            rotate(degrees = rotationDeg, pivot = Offset(cx, cy)) {
                slices.forEachIndexed { idx, slice ->
                    val startAngle = idx * sweep
                    drawArc(
                        color = slice.wedgeColor,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = Offset(cx - wheelRadius, cy - wheelRadius),
                        size = Size(wheelRadius * 2f, wheelRadius * 2f)
                    )
                    drawArc(
                        color = Color(0xFFFFE082).copy(alpha = 0.75f),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = Offset(cx - wheelRadius, cy - wheelRadius),
                        size = Size(wheelRadius * 2f, wheelRadius * 2f),
                        style = Stroke(width = 3f)
                    )

                    val midAngle = startAngle + sweep / 2f
                    rotate(degrees = midAngle, pivot = Offset(cx, cy)) {
                        val bitmap = sliceBitmaps[idx]
                        if (bitmap != null) {
                            // The slice's own picture, centred on the wedge.
                            val imgSize = wheelRadius * 0.52f
                            drawImage(
                                image = bitmap,
                                dstOffset = IntOffset(
                                    (cx + wheelRadius * 0.62f - imgSize / 2f).toInt(),
                                    (cy - imgSize / 2f).toInt()
                                ),
                                dstSize = IntSize(imgSize.toInt(), imgSize.toInt())
                            )
                        } else {
                            // No picture: a big emoji icon instead.
                            val nc = drawContext.canvas.nativeCanvas
                            emojiPaint.textSize = wheelRadius * 0.24f
                            nc.drawText(
                                slice.emoji,
                                cx + wheelRadius * 0.62f,
                                cy + emojiPaint.textSize * 0.35f,
                                emojiPaint
                            )
                        }
                    }
                }
            }

            // Carnival bulbs around the outer rim
            val bulbCount = 16
            val bulbOrbit = radius * 0.95f
            for (b in 0 until bulbCount) {
                val angleRad = (b * (360.0 / bulbCount)) * PI / 180.0
                val bx = cx + (cos(angleRad) * bulbOrbit).toFloat()
                val by = cy + (sin(angleRad) * bulbOrbit).toFloat()
                val isLit = if (b % 2 == 0) bulbPhase > 0.5f else bulbPhase <= 0.5f
                drawCircle(
                    color = if (isLit) Color(0xFFFFFDE7) else Color(0xFFFFB300),
                    radius = radius * 0.03f,
                    center = Offset(bx, by)
                )
            }

            // Center gold medallion (bigger, so SHERU reads clearly)
            val hubRadius = wheelRadius * 0.26f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFF8E1), Color(0xFFFFD54F), Color(0xFFB8860B)),
                    center = Offset(cx, cy),
                    radius = hubRadius
                ),
                radius = hubRadius,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFF4E342E),
                radius = hubRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 5f)
            )
            centerPaint.textSize = hubRadius * 0.55f
            drawContext.canvas.nativeCanvas.drawText(
                "SHERU",
                cx,
                cy + centerPaint.textSize * 0.36f,
                centerPaint
            )

            // Top pointer arrow at 12 o'clock pointing down into the wheel
            val pointerTopY = cy - radius - 4f
            val pointerTipY = cy - wheelRadius + 10f
            val pointerHalfW = radius * 0.11f
            val pointerPath = Path().apply {
                moveTo(cx - pointerHalfW, pointerTopY)
                lineTo(cx + pointerHalfW, pointerTopY)
                lineTo(cx, pointerTipY)
                close()
            }
            drawPath(pointerPath, Color(0xFFE53935))
            drawPath(pointerPath, Color(0xFFFFF8E1), style = Stroke(width = 4f))
        }
    }
}

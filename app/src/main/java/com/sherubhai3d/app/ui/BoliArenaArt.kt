package com.sherubhai3d.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sherubhai3d.app.R
import com.sherubhai3d.app.lion.drawCashBill
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Five selectable arenas for the Boli bidding battle. */
enum class BoliArena(
    val title: String,
    val subtitle: String,
    val accent: Color,
    @DrawableRes val backgroundRes: Int,
) {
    ROYAL("Royal Arena", "Golden Stadium", Color(0xFFFFD54F), R.drawable.arena_royal),
    MARS("Mars Arena", "Red Planet", Color(0xFFFF7043), R.drawable.arena_mars),
    JUPITER("Jupiter Arena", "Gas Giant", Color(0xFFFFB74D), R.drawable.arena_jupiter),
    FUTURISTIC("Futuristic", "Orbital Station", Color(0xFF4FC3F7), R.drawable.arena_futuristic),
    VAULT("Diamond Vault", "Billionaire Club", Color(0xFF4DD0E1), R.drawable.arena_diamond_vault),
}

/** Luxury items Sheru and his opponent bid on during the battle. */
enum class BoliAuctionItem(
    val title: String,
    val accent: Color,
    @DrawableRes val imageRes: Int,
    /** Trophy Room id for this item (see AllTrophies in TrophyRoomScreen). */
    val trophyId: String,
    val startsUnlocked: Boolean = false,
) {
    GOLD_STONE("24K Gold Stone", Color(0xFFFFD54F), R.drawable.boli_item_gold_stone, "gold_stone", startsUnlocked = true),
    DIAMOND_CROWN("Diamond Crown", Color(0xFF80DEEA), R.drawable.boli_item_diamond_crown, "diamond_crown", startsUnlocked = true),
    MARS_RUBY("Mars Ruby Meteor", Color(0xFFFF5252), R.drawable.boli_item_mars_ruby, "mars_ruby", startsUnlocked = true),
    EMERALD_SCEPTER("Emerald Scepter", Color(0xFF00E676), R.drawable.boli_item_emerald_scepter, "emerald_scepter"),
    GOLDEN_JET("24K Golden Jet", Color(0xFFFFCA28), R.drawable.boli_item_golden_jet, "golden_jet"),
    DIAMOND_THRONE("Diamond Throne", Color(0xFF40C4FF), R.drawable.boli_item_diamond_throne, "diamond_throne"),
    GOLDEN_LION("Golden Lion Statue", Color(0xFFFFAB00), R.drawable.boli_item_golden_lion, "golden_lion_statue"),
}

/** Full-screen backdrop for the selected [arena]. */
@Composable
fun BoliArenaBackground(arena: BoliArena) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(arena.backgroundRes),
            contentDescription = arena.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        // Subtle top/bottom vignette so HUD pills stay crisp over bright areas.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.22f),
                        0.25f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.32f)
                    )
                )
        )
    }
}

/**
 * Luxury prize sitting on an auction pedestal in the background stage
 * between Sheru and his opponent (rendered behind the 3D characters).
 */
@Composable
fun BackgroundAuctionPrize(
    item: BoliAuctionItem,
    modifier: Modifier = Modifier,
) {
    val pulse = rememberInfiniteTransition(label = "bg_prize")
    val bob by pulse.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
        label = "bob"
    )
    val shimmer by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Reverse),
        label = "shimmer"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(width = 128.dp, height = 136.dp),
            contentAlignment = Alignment.Center
        ) {
            // Soft spotlight halo behind the prize.
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height * 0.38f + bob.dp.toPx() * 0.5f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(item.accent.copy(alpha = shimmer * 0.42f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = size.minDimension * 0.46f
                    ),
                    radius = size.minDimension * 0.46f,
                    center = Offset(cx, cy)
                )
            }

            // Auction pedestal beneath the prize.
            Image(
                painter = painterResource(R.drawable.boli_pedestal),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(106.dp)
                    .offset(y = 12.dp),
                contentScale = ContentScale.Fit
            )

            // Floating bidding treasure resting above the pedestal ring.
            Image(
                painter = painterResource(item.imageRes),
                contentDescription = item.title,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(86.dp)
                    .offset(y = (6f + bob).dp),
                contentScale = ContentScale.Fit
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.title.uppercase(),
            color = item.accent.copy(alpha = 0.92f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .background(Color.Black.copy(alpha = 0.52f), RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

/** Glowing golden ring / stage floor under both fighters in the battle. */
@Composable
fun StageFloorRing(modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "stage_ring")
    val glow by pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow"
    )
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height * 0.62f
        val rx = size.width * 0.48f
        val ry = size.height * 0.30f
        // Soft golden glow under the ring.
        drawOval(
            brush = Brush.radialGradient(
                listOf(
                    Color(0xFFFFD54F).copy(alpha = 0.35f * glow),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = rx
            ),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f)
        )
        // Outer golden ring.
        drawOval(
            color = Color(0xFFFFD54F).copy(alpha = 0.85f),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = 5f)
        )
        // Inner ring.
        drawOval(
            color = Color(0xFFFFECB3).copy(alpha = 0.5f),
            topLeft = Offset(cx - rx * 0.82f, cy - ry * 0.82f),
            size = Size(rx * 1.64f, ry * 1.64f),
            style = Stroke(width = 3f)
        )
    }
}

/** Falling green dollar bills, gold coins, and confetti for Sheru's win. */
@Composable
fun BoliMoneyRainWin() {
    val bills = remember {
        List(24) {
            listOf(
                Random.nextFloat() * 0.92f + 0.04f,
                Random.nextFloat(),
                (-38..38).random().toFloat(),
                0.75f + Random.nextFloat() * 0.65f
            )
        }
    }
    val coins = remember {
        List(22) {
            Triple(
                Random.nextFloat() * 0.92f + 0.04f,
                Random.nextFloat(),
                0.85f + Random.nextFloat() * 0.65f
            )
        }
    }
    val infinite = rememberInfiniteTransition(label = "win_money_rain")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "fall"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val billWidth = w * 0.13f

        coins.forEach { (xFrac, phase, speed) ->
            val y = ((phase + progress * speed) % 1.15f - 0.1f) * h
            val x = xFrac * w + sin(progress * 2f * PI + phase * 6f).toFloat() * 14f
            drawCircle(Color(0xFFFFD54F), radius = 11f, center = Offset(x, y))
            drawCircle(Color(0xFFB8860B), radius = 11f, center = Offset(x, y), style = Stroke(width = 2.5f))
        }

        bills.forEach { b ->
            val xFrac = b[0]
            val phase = b[1]
            val baseRot = b[2]
            val speed = b[3]
            val y = ((phase + progress * speed) % 1.18f - 0.12f) * h
            val sway = sin(progress * 2f * PI + phase * 8f).toFloat() * 18f
            val x = xFrac * w + sway
            drawCashBill(Offset(x, y), billWidth, baseRot + sway)
        }
    }
}

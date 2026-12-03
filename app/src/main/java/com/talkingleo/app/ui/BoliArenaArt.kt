package com.talkingleo.app.ui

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
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talkingleo.app.R
import com.talkingleo.app.lion.drawCashBill
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Five selectable arenas for the Boli bidding battle. */
enum class BoliArena(
    val title: String,
    val subtitle: String,
    val accent: Color,
) {
    ROYAL("Royal Arena", "Golden Stadium", Color(0xFFFFD54F)),
    MARS("Mars Arena", "Red Planet", Color(0xFFFF7043)),
    JUPITER("Jupiter Arena", "Gas Giant", Color(0xFFFFB74D)),
    FUTURISTIC("Futuristic", "Orbital Station", Color(0xFF4FC3F7)),
    VAULT("Diamond Vault", "Billionaire Club", Color(0xFF4DD0E1)),
}

/** Luxury items Sheru and his opponent bid on during the battle. */
enum class BoliAuctionItem(
    val title: String,
    val accent: Color,
) {
    GOLD_STONE("24K Gold Stone", Color(0xFFFFD54F)),
    DIAMOND_CROWN("Diamond Crown", Color(0xFF80DEEA)),
    MARS_RUBY("Mars Ruby Meteor", Color(0xFFFF5252)),
    GOLD_TROPHY("Empire Gold Cup", Color(0xFFFFCA28)),
}

/** Full-screen backdrop for the selected [arena]. */
@Composable
fun BoliArenaBackground(arena: BoliArena) {
    val stars = remember {
        List(60) {
            Triple(
                Random.nextFloat(),
                Random.nextFloat() * 0.72f,
                1.4f + Random.nextFloat() * 2.2f
            )
        }
    }

    when (arena) {
        BoliArena.ROYAL -> {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(R.drawable.boli_arena),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                )
            }
        }

        BoliArena.FUTURISTIC -> {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(R.drawable.arena_futuristic),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.28f),
                                    Color.Black.copy(alpha = 0.16f),
                                    Color.Black.copy(alpha = 0.42f)
                                )
                            )
                        )
                )
            }
        }

        BoliArena.MARS, BoliArena.JUPITER -> {
            val imageRes = if (arena == BoliArena.MARS) {
                R.drawable.arena_mars
            } else {
                R.drawable.arena_jupiter
            }
            val glowColor = if (arena == BoliArena.MARS) {
                Color(0xFFFF7043)
            } else {
                Color(0xFFFFB74D)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                // Starfield behind the planet photo.
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    stars.forEach { (sx, sy, r) ->
                        drawCircle(Color.White.copy(alpha = 0.55f), r, Offset(sx * w, sy * h))
                    }
                }
                // Full Mars or Jupiter planet image centered cleanly in space.
                Image(
                    painter = painterResource(imageRes),
                    contentDescription = arena.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .offset(y = (-36).dp),
                    contentScale = ContentScale.FillWidth
                )
                // Soft atmospheric stage floor glow at the bottom so characters look grounded.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.18f),
                                0.55f to Color.Transparent,
                                0.78f to glowColor.copy(alpha = 0.14f),
                                1.0f to Color(0xFF0A0606).copy(alpha = 0.85f)
                            )
                        )
                )
            }
        }

        BoliArena.VAULT -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val horizon = h * 0.62f

                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF041A18), Color(0xFF093A35), Color(0xFF115E55)),
                        startY = 0f,
                        endY = horizon
                    ),
                    size = Size(w, horizon)
                )
                listOf(0.08f, 0.92f).forEach { xFrac ->
                    drawRect(
                        color = Color(0xFFFFD54F).copy(alpha = 0.22f),
                        topLeft = Offset(w * xFrac - w * 0.03f, 0f),
                        size = Size(w * 0.06f, horizon)
                    )
                }
                drawLine(Color(0xFF4DD0E1).copy(alpha = 0.16f), Offset(w * 0.15f, 0f), Offset(w * 0.5f, horizon), strokeWidth = 28f)
                drawLine(Color(0xFF4DD0E1).copy(alpha = 0.16f), Offset(w * 0.85f, 0f), Offset(w * 0.5f, horizon), strokeWidth = 28f)
                drawCircle(
                    color = Color(0xFFFFD54F).copy(alpha = 0.18f),
                    radius = w * 0.24f,
                    center = Offset(w * 0.5f, h * 0.25f),
                    style = Stroke(width = 6f)
                )

                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF0C413B), Color(0xFF05211E), Color(0xFF020F0E)),
                        startY = horizon,
                        endY = h
                    ),
                    topLeft = Offset(0f, horizon),
                    size = Size(w, h - horizon)
                )
                drawOval(
                    color = Color(0xFF4DD0E1).copy(alpha = 0.45f),
                    topLeft = Offset(w * 0.08f, horizon + h * 0.04f),
                    size = Size(w * 0.84f, h * 0.26f),
                    style = Stroke(width = 4f)
                )
            }
        }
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
        initialValue = -4f,
        targetValue = 4f,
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
            modifier = Modifier.size(116.dp),
            contentAlignment = Alignment.Center
        ) {
            // Soft stage glow + pedestal pillar behind the treasure.
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val treasureY = h * 0.36f + bob.dp.toPx() * 0.5f
                val r = size.minDimension * 0.25f

                // Radial spotlight halo behind the treasure.
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(item.accent.copy(alpha = shimmer * 0.48f), Color.Transparent),
                        center = Offset(cx, treasureY),
                        radius = w * 0.46f
                    ),
                    radius = w * 0.46f,
                    center = Offset(cx, treasureY)
                )

                // Gold/obsidian auction pedestal beneath the treasure.
                drawOval(
                    color = item.accent.copy(alpha = 0.45f),
                    topLeft = Offset(cx - w * 0.24f, h * 0.58f),
                    size = Size(w * 0.48f, h * 0.12f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF4E342E).copy(alpha = 0.85f), Color(0xFF1A0F0A).copy(alpha = 0.9f))
                    ),
                    topLeft = Offset(cx - w * 0.18f, h * 0.64f),
                    size = Size(w * 0.36f, h * 0.28f),
                    cornerRadius = CornerRadius(8f)
                )
                drawOval(
                    color = Color(0xFFFFD54F).copy(alpha = 0.7f),
                    topLeft = Offset(cx - w * 0.24f, h * 0.58f),
                    size = Size(w * 0.48f, h * 0.12f),
                    style = Stroke(width = 2.5f)
                )

                val c = Offset(cx, treasureY)
                when (item) {
                    BoliAuctionItem.GOLD_STONE -> {
                        val outer = Path().apply {
                            moveTo(c.x, c.y - r * 0.92f)
                            lineTo(c.x + r * 0.80f, c.y - r * 0.30f)
                            lineTo(c.x + r * 0.68f, c.y + r * 0.62f)
                            lineTo(c.x - r * 0.10f, c.y + r * 0.90f)
                            lineTo(c.x - r * 0.78f, c.y + r * 0.40f)
                            lineTo(c.x - r * 0.62f, c.y - r * 0.48f)
                            close()
                        }
                        drawPath(
                            outer,
                            Brush.linearGradient(
                                listOf(Color(0xFFFFF59D), Color(0xFFFFD54F), Color(0xFFB8860B)),
                                start = Offset(c.x - r, c.y - r),
                                end = Offset(c.x + r, c.y + r)
                            )
                        )
                        val facet = Path().apply {
                            moveTo(c.x, c.y - r * 0.92f)
                            lineTo(c.x + r * 0.36f, c.y - r * 0.05f)
                            lineTo(c.x - r * 0.28f, c.y + r * 0.15f)
                            lineTo(c.x - r * 0.62f, c.y - r * 0.48f)
                            close()
                        }
                        drawPath(facet, Color(0xFFFFFDE7).copy(alpha = 0.58f))
                        drawPath(outer, Color(0xFFFFF8E1).copy(alpha = 0.9f), style = Stroke(width = 2.5f))
                    }

                    BoliAuctionItem.DIAMOND_CROWN -> {
                        val crown = Path().apply {
                            moveTo(c.x - r * 0.82f, c.y + r * 0.62f)
                            lineTo(c.x - r * 0.90f, c.y - r * 0.40f)
                            lineTo(c.x - r * 0.38f, c.y + r * 0.06f)
                            lineTo(c.x, c.y - r * 0.84f)
                            lineTo(c.x + r * 0.38f, c.y + r * 0.06f)
                            lineTo(c.x + r * 0.90f, c.y - r * 0.40f)
                            lineTo(c.x + r * 0.82f, c.y + r * 0.62f)
                            close()
                        }
                        drawPath(crown, Color(0xFFFFD54F))
                        drawCircle(Color(0xFF80DEEA), r * 0.20f, Offset(c.x, c.y + r * 0.18f))
                        drawCircle(Color(0xFFFF5252), r * 0.14f, Offset(c.x - r * 0.46f, c.y + r * 0.30f))
                        drawCircle(Color(0xFFFF5252), r * 0.14f, Offset(c.x + r * 0.46f, c.y + r * 0.30f))
                    }

                    BoliAuctionItem.MARS_RUBY -> {
                        val gem = Path().apply {
                            moveTo(c.x - r * 0.50f, c.y - r * 0.72f)
                            lineTo(c.x + r * 0.50f, c.y - r * 0.72f)
                            lineTo(c.x + r * 0.90f, c.y - r * 0.14f)
                            lineTo(c.x, c.y + r * 0.92f)
                            lineTo(c.x - r * 0.90f, c.y - r * 0.14f)
                            close()
                        }
                        drawPath(
                            gem,
                            Brush.verticalGradient(listOf(Color(0xFFFF8A80), Color(0xFFD50000)))
                        )
                        drawPath(gem, Color(0xFFFFCDD2), style = Stroke(width = 2.5f))
                    }

                    BoliAuctionItem.GOLD_TROPHY -> {
                        drawRoundRect(
                            Color(0xFFFFD54F),
                            topLeft = Offset(c.x - r * 0.56f, c.y - r * 0.72f),
                            size = Size(r * 1.12f, r * 0.90f),
                            cornerRadius = CornerRadius(r * 0.28f)
                        )
                        drawRect(
                            Color(0xFFB8860B),
                            topLeft = Offset(c.x - r * 0.18f, c.y + r * 0.18f),
                            size = Size(r * 0.36f, r * 0.46f)
                        )
                        drawRoundRect(
                            Color(0xFFFFD54F),
                            topLeft = Offset(c.x - r * 0.50f, c.y + r * 0.58f),
                            size = Size(r, r * 0.26f),
                            cornerRadius = CornerRadius(r * 0.08f)
                        )
                    }
                }
                drawCircle(Color.White.copy(alpha = shimmer), 3f, Offset(c.x + r * 0.65f, c.y - r * 0.65f))
                drawCircle(Color.White.copy(alpha = shimmer * 0.8f), 2.5f, Offset(c.x - r * 0.7f, c.y - r * 0.3f))
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.title.uppercase(),
            color = item.accent.copy(alpha = 0.88f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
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

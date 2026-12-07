package com.sherubhai3d.app.lion

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ---- Sheru Bhai's palette: white lion, white-and-gold suit, black shades ----
private val ManeWhite = Color(0xFFFAF6EC)
private val ManeShade = Color(0xFFEFE6CE)
private val FurWhite = Color(0xFFFFFBF0)
private val MuzzleCream = Color(0xFFF3E5C0)
private val EarPink = Color(0xFFF8BBD0)
private val SuitWhite = Color(0xFFF7F7F7)
private val SuitShade = Color(0xFFE9E9E9)
private val WaistcoatCream = Color(0xFFFFF6D8)
private val Gold = Color(0xFFFFD54F)
private val GoldDark = Color(0xFFB8860B)
private val ShadesBlack = Color(0xFF111111)
private val NoseBrown = Color(0xFF6D4C41)
private val MouthDark = Color(0xFF5D4037)
private val TonguePink = Color(0xFFF48FB1)
private val TrouserWhite = Color(0xFFF8F8F8)

private fun DrawScope.drawCenteredText(text: String, center: Offset, sizePx: Float, color: Color) {
    val paint = Paint().apply {
        this.color = color.toArgb()
        textSize = sizePx
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        isAntiAlias = true
    }
    drawContext.canvas.nativeCanvas.drawText(text, center.x, center.y + sizePx * 0.35f, paint)
}

/**
 * Sheru Bhai's luxury gold mansion room: gold walls, marble floor, red
 * carpet, a window with the night city and his red supercar, a gold-framed
 * dollar portrait, a chandelier, and a table stacked with cash.
 */
fun DrawScope.drawLuxuryRoom() {
    val w = size.width
    val h = size.height

    // Gold walls
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF7A5A10), Color(0xFFD9B45B), Color(0xFFE9C767)),
            startY = 0f,
            endY = h * 0.62f
        )
    )
    // Gold dado rail where wall meets floor
    drawRect(Color(0xFFB8860B), topLeft = Offset(0f, h * 0.60f), size = Size(w, h * 0.012f))
    // Marble floor
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFD8C49A), Color(0xFFB89B5E)),
            startY = h * 0.61f,
            endY = h
        ),
        topLeft = Offset(0f, h * 0.61f),
        size = Size(w, h * 0.39f)
    )
    drawLine(Color(0xFF9C7E46), Offset(0f, h * 0.74f), Offset(w, h * 0.74f), strokeWidth = h * 0.004f)
    drawLine(Color(0xFF9C7E46), Offset(0f, h * 0.88f), Offset(w, h * 0.88f), strokeWidth = h * 0.004f)
    // Red carpet runner down the middle
    drawRect(Color(0xFFA61C1C), topLeft = Offset(w * 0.28f, h * 0.70f), size = Size(w * 0.44f, h * 0.30f))
    drawLine(Gold, Offset(w * 0.30f, h * 0.70f), Offset(w * 0.30f, h), strokeWidth = w * 0.008f)
    drawLine(Gold, Offset(w * 0.70f, h * 0.70f), Offset(w * 0.70f, h), strokeWidth = w * 0.008f)

    // Window (right): night city + red supercar
    drawRect(GoldDark, topLeft = Offset(w * 0.66f, h * 0.045f), size = Size(w * 0.28f, h * 0.30f))
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF0D1B3E), Color(0xFF3A1C71))),
        topLeft = Offset(w * 0.68f, h * 0.065f),
        size = Size(w * 0.24f, h * 0.26f)
    )
    drawCircle(Color(0xFFFFF8E1), radius = w * 0.02f, center = Offset(w * 0.86f, h * 0.11f))
    // City skyline
    val buildings = listOf(0.70f to 0.20f, 0.75f to 0.15f, 0.80f to 0.23f, 0.86f to 0.17f)
    buildings.forEach { (x, bh) ->
        drawRect(Color(0xFF14102E), topLeft = Offset(w * x, h * (0.325f - bh)), size = Size(w * 0.045f, h * bh))
    }
    listOf(Offset(w * 0.71f, h * 0.17f), Offset(w * 0.76f, h * 0.20f), Offset(w * 0.81f, h * 0.15f), Offset(w * 0.87f, h * 0.19f), Offset(w * 0.73f, h * 0.24f)).forEach {
        drawCircle(Color(0xFFFFEB3B), radius = w * 0.005f, center = it)
    }
    // Red supercar silhouette at the bottom of the window
    drawRoundRect(Color(0xFFD32F2F), topLeft = Offset(w * 0.71f, h * 0.285f), size = Size(w * 0.18f, h * 0.022f), cornerRadius = CornerRadius(w * 0.01f))
    drawRoundRect(Color(0xFFD32F2F), topLeft = Offset(w * 0.755f, h * 0.265f), size = Size(w * 0.09f, h * 0.022f), cornerRadius = CornerRadius(w * 0.01f))
    drawCircle(Color.Black, radius = w * 0.014f, center = Offset(w * 0.745f, h * 0.31f))
    drawCircle(Color.Black, radius = w * 0.014f, center = Offset(w * 0.855f, h * 0.31f))

    // Gold-framed dollar portrait (left)
    drawRect(GoldDark, topLeft = Offset(w * 0.05f, h * 0.06f), size = Size(w * 0.18f, h * 0.24f))
    drawRect(Color(0xFFFFF8E1), topLeft = Offset(w * 0.065f, h * 0.075f), size = Size(w * 0.15f, h * 0.21f))
    drawCenteredText("$", Offset(w * 0.14f, h * 0.19f), w * 0.13f, GoldDark)

    // Chandelier (top centre)
    drawLine(GoldDark, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h * 0.085f), strokeWidth = w * 0.006f)
    drawCircle(Color(0xFFFFF176).copy(alpha = 0.30f), radius = w * 0.045f, center = Offset(w * 0.5f, h * 0.105f))
    drawCircle(Gold, radius = w * 0.012f, center = Offset(w * 0.5f, h * 0.105f))
    listOf(Offset(w * 0.455f, h * 0.115f), Offset(w * 0.545f, h * 0.115f)).forEach {
        drawCircle(Color(0xFFFFF176).copy(alpha = 0.30f), radius = w * 0.03f, center = it)
        drawCircle(Gold, radius = w * 0.009f, center = it)
    }

    // Cash table (left bottom) with three stacks of money
    drawRect(Color(0xFF8D6E63), topLeft = Offset(w * 0.06f, h * 0.585f), size = Size(w * 0.20f, h * 0.015f))
    drawRect(Color(0xFF8D6E63), topLeft = Offset(w * 0.075f, h * 0.60f), size = Size(w * 0.012f, h * 0.09f))
    drawRect(Color(0xFF8D6E63), topLeft = Offset(w * 0.235f, h * 0.60f), size = Size(w * 0.012f, h * 0.09f))
    listOf(0.075f to 0.555f, 0.135f to 0.545f, 0.195f to 0.56f).forEach { (x, y) ->
        drawRoundRect(Color(0xFF2E7D32), topLeft = Offset(w * x, h * y), size = Size(w * 0.05f, h * 0.028f), cornerRadius = CornerRadius(w * 0.005f))
        drawRect(Color(0xFFA5D6A7), topLeft = Offset(w * (x + 0.02f), h * y), size = Size(w * 0.01f, h * 0.028f))
    }
}

/**
 * Draws Sheru Bhai: a standing anthropomorphic white lion in a white suit
 * with a gold chain and black sunglasses — exactly the viral meme look.
 *
 * [center] is the middle of the lion, [size] is his total height in px.
 * [mouthOpen] 0 = closed, 1 = wide open (talking / roaring).
 * [headTiltDeg], [pawWaveDeg], [tailSwishDeg] are small animation angles.
 * [bellyScale] > 1 makes his belly jiggle out (belly tickle).
 * [bounce] 0..1 makes the whole lion squash-bounce (happy tap).
 * [armsUp] 0..1 raises both arms (money rain pose).
 * [eating] 0..1 shows the burger near his mouth (set by the screen).
 */
fun DrawScope.drawSheruBhai(
    center: Offset,
    size: Float,
    mouthOpen: Float,
    headTiltDeg: Float,
    bellyScale: Float,
    pawWaveDeg: Float,
    tailSwishDeg: Float,
    bounce: Float,
    armsUp: Float = 0f,
    eating: Float = 0f
) {
    val s = size
    withTransform({
        translate(center.x, center.y)
        scale(1f + bounce * 0.03f, 1f - bounce * 0.02f, pivot = Offset(0f, 0.46f * s))
    }) {
        // Soft shadow on the carpet
        drawOval(
            color = Color.Black.copy(alpha = 0.18f),
            topLeft = Offset(-0.28f * s, 0.44f * s),
            size = Size(0.56f * s, 0.06f * s)
        )

        // Tail (behind the body), swishing
        withTransform({
            rotate(tailSwishDeg, pivot = Offset(0.16f * s, 0.10f * s))
        }) {
            val tailPath = Path().apply {
                moveTo(0.16f * s, 0.10f * s)
                quadraticBezierTo(0.34f * s, 0.12f * s, 0.36f * s, -0.08f * s)
            }
            drawPath(tailPath, color = FurWhite, style = Stroke(width = 0.04f * s, cap = StrokeCap.Round))
            drawCircle(ManeShade, radius = 0.045f * s, center = Offset(0.36f * s, -0.09f * s))
        }

        // Trousers
        drawRoundRect(TrouserWhite, topLeft = Offset(-0.13f * s, 0.20f * s), size = Size(0.10f * s, 0.22f * s), cornerRadius = CornerRadius(0.03f * s))
        drawRoundRect(TrouserWhite, topLeft = Offset(0.03f * s, 0.20f * s), size = Size(0.10f * s, 0.22f * s), cornerRadius = CornerRadius(0.03f * s))
        drawLine(Color(0xFFCCCCCC), Offset(-0.08f * s, 0.22f * s), Offset(-0.08f * s, 0.40f * s), strokeWidth = 0.004f * s)
        drawLine(Color(0xFFCCCCCC), Offset(0.08f * s, 0.22f * s), Offset(0.08f * s, 0.40f * s), strokeWidth = 0.004f * s)
        // White shoes with gold buckles
        drawOval(SuitWhite, topLeft = Offset(-0.15f * s, 0.40f * s), size = Size(0.14f * s, 0.07f * s))
        drawOval(SuitWhite, topLeft = Offset(0.01f * s, 0.40f * s), size = Size(0.14f * s, 0.07f * s))
        drawRoundRect(Gold, topLeft = Offset(-0.095f * s, 0.415f * s), size = Size(0.03f * s, 0.018f * s), cornerRadius = CornerRadius(0.008f * s))
        drawRoundRect(Gold, topLeft = Offset(0.065f * s, 0.415f * s), size = Size(0.03f * s, 0.018f * s), cornerRadius = CornerRadius(0.008f * s))

        // Jacket + waistcoat (jiggles when his belly is poked)
        withTransform({
            scale(bellyScale, bellyScale, pivot = Offset(0f, 0.05f * s))
        }) {
            drawRoundRect(SuitWhite, topLeft = Offset(-0.17f * s, -0.12f * s), size = Size(0.34f * s, 0.34f * s), cornerRadius = CornerRadius(0.05f * s))
            // Shading on his left side
            drawRoundRect(SuitShade.copy(alpha = 0.55f), topLeft = Offset(0.09f * s, -0.12f * s), size = Size(0.08f * s, 0.34f * s), cornerRadius = CornerRadius(0.04f * s))
            // Waistcoat panel
            drawRoundRect(WaistcoatCream, topLeft = Offset(-0.075f * s, -0.08f * s), size = Size(0.15f * s, 0.28f * s), cornerRadius = CornerRadius(0.03f * s))
            // Gold tie
            drawRoundRect(Gold, topLeft = Offset(-0.014f * s, -0.11f * s), size = Size(0.028f * s, 0.13f * s), cornerRadius = CornerRadius(0.01f * s))
            drawCircle(Gold, radius = 0.016f * s, center = Offset(0f, -0.105f * s))
            // Lapels
            val leftLapel = Path().apply {
                moveTo(-0.02f * s, -0.12f * s)
                lineTo(-0.10f * s, -0.10f * s)
                lineTo(-0.06f * s, 0.03f * s)
                lineTo(-0.01f * s, -0.04f * s)
                close()
            }
            drawPath(leftLapel, color = SuitShade)
            val rightLapel = Path().apply {
                moveTo(0.02f * s, -0.12f * s)
                lineTo(0.10f * s, -0.10f * s)
                lineTo(0.06f * s, 0.03f * s)
                lineTo(0.01f * s, -0.04f * s)
                close()
            }
            drawPath(rightLapel, color = SuitShade)
            // Gold buttons on the waistcoat
            drawCircle(GoldDark, radius = 0.012f * s, center = Offset(0f, -0.01f * s))
            drawCircle(GoldDark, radius = 0.012f * s, center = Offset(0f, 0.09f * s))
            // Gold chain across his chest
            for (i in 0..8) {
                val fx = -1f + i * 0.25f
                val cx = fx * 0.10f * s
                val cy = (-0.06f + 0.045f * (1f - fx * fx)) * s
                drawCircle(Gold, radius = 0.011f * s, center = Offset(cx, cy))
            }
            drawCircle(GoldDark, radius = 0.016f * s, center = Offset(0f, -0.012f * s))
        }

        // Arms (white sleeves, cream paws). Both rise for the money rain.
        val leftArmAngle = -8f - armsUp * 120f
        withTransform({ rotate(leftArmAngle, pivot = Offset(-0.17f * s, -0.10f * s)) }) {
            drawRoundRect(SuitWhite, topLeft = Offset(-0.21f * s, -0.10f * s), size = Size(0.08f * s, 0.24f * s), cornerRadius = CornerRadius(0.04f * s))
            drawCircle(FurWhite, radius = 0.038f * s, center = Offset(-0.17f * s, 0.16f * s))
        }
        val rightArmAngle = pawWaveDeg + 8f + armsUp * 120f
        withTransform({ rotate(rightArmAngle, pivot = Offset(0.17f * s, -0.10f * s)) }) {
            drawRoundRect(SuitWhite, topLeft = Offset(0.13f * s, -0.10f * s), size = Size(0.08f * s, 0.24f * s), cornerRadius = CornerRadius(0.04f * s))
            drawCircle(FurWhite, radius = 0.038f * s, center = Offset(0.17f * s, 0.16f * s))
        }

        // Head group (tilts when poked)
        withTransform({
            rotate(headTiltDeg, pivot = Offset(0f, -0.28f * s))
        }) {
            // White mane: big circle + scalloped edge
            drawCircle(ManeWhite, radius = 0.21f * s, center = Offset(0f, -0.28f * s))
            for (i in 0 until 10) {
                val angle = (i / 10f) * 2f * PI.toFloat()
                val px = cos(angle) * 0.185f * s
                val py = -0.28f * s + sin(angle) * 0.185f * s
                drawCircle(ManeShade, radius = 0.05f * s, center = Offset(px, py))
            }
            drawCircle(ManeWhite, radius = 0.17f * s, center = Offset(0f, -0.28f * s))
            // Ears
            drawCircle(ManeWhite, radius = 0.04f * s, center = Offset(-0.105f * s, -0.415f * s))
            drawCircle(ManeWhite, radius = 0.04f * s, center = Offset(0.105f * s, -0.415f * s))
            drawCircle(EarPink, radius = 0.02f * s, center = Offset(-0.105f * s, -0.415f * s))
            drawCircle(EarPink, radius = 0.02f * s, center = Offset(0.105f * s, -0.415f * s))
            // Face
            drawCircle(FurWhite, radius = 0.15f * s, center = Offset(0f, -0.28f * s))
            // Black sunglasses — his signature look
            drawRoundRect(ShadesBlack, topLeft = Offset(-0.105f * s, -0.315f * s), size = Size(0.085f * s, 0.055f * s), cornerRadius = CornerRadius(0.015f * s))
            drawRoundRect(ShadesBlack, topLeft = Offset(0.02f * s, -0.315f * s), size = Size(0.085f * s, 0.055f * s), cornerRadius = CornerRadius(0.015f * s))
            drawLine(ShadesBlack, Offset(-0.02f * s, -0.29f * s), Offset(0.02f * s, -0.29f * s), strokeWidth = 0.008f * s, cap = StrokeCap.Round)
            // Shine on the lenses
            drawLine(Color.White.copy(alpha = 0.55f), Offset(-0.095f * s, -0.275f * s), Offset(-0.06f * s, -0.305f * s), strokeWidth = 0.006f * s, cap = StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.55f), Offset(0.03f * s, -0.275f * s), Offset(0.065f * s, -0.305f * s), strokeWidth = 0.006f * s, cap = StrokeCap.Round)
            // Muzzle + nose
            drawCircle(MuzzleCream, radius = 0.032f * s, center = Offset(-0.032f * s, -0.205f * s))
            drawCircle(MuzzleCream, radius = 0.032f * s, center = Offset(0.032f * s, -0.205f * s))
            val nosePath = Path().apply {
                moveTo(-0.025f * s, -0.25f * s)
                lineTo(0.025f * s, -0.25f * s)
                lineTo(0f, -0.215f * s)
                close()
            }
            drawPath(nosePath, color = NoseBrown)
            // Mouth: closed smile, or open when talking / roaring / eating
            val open = maxOf(mouthOpen, eating * 0.7f)
            if (open < 0.15f) {
                val mouthPath = Path().apply {
                    moveTo(0f, -0.212f * s)
                    lineTo(0f, -0.192f * s)
                    quadraticBezierTo(-0.02f * s, -0.172f * s, -0.045f * s, -0.192f * s)
                    moveTo(0f, -0.192f * s)
                    quadraticBezierTo(0.02f * s, -0.172f * s, 0.045f * s, -0.192f * s)
                }
                drawPath(mouthPath, color = NoseBrown, style = Stroke(width = 0.008f * s, cap = StrokeCap.Round))
            } else {
                drawOval(
                    color = MouthDark,
                    topLeft = Offset(-0.04f * s, -0.195f * s),
                    size = Size(0.08f * s, (0.02f + open * 0.06f) * s)
                )
                if (open > 0.4f) {
                    drawOval(
                        color = TonguePink,
                        topLeft = Offset(-0.025f * s, -0.175f * s),
                        size = Size(0.05f * s, 0.03f * s)
                    )
                }
            }
            // Whiskers
            val whiskerColor = Color(0xFFB0A090).copy(alpha = 0.7f)
            listOf(-0.225f, -0.195f, -0.165f).forEachIndexed { i, y ->
                drawLine(whiskerColor, Offset(-0.06f * s, y * s), Offset(-0.14f * s, (y + (i - 1) * 0.012f) * s), strokeWidth = 0.004f * s, cap = StrokeCap.Round)
                drawLine(whiskerColor, Offset(0.06f * s, y * s), Offset(0.14f * s, (y + (i - 1) * 0.012f) * s), strokeWidth = 0.004f * s, cap = StrokeCap.Round)
            }
        }

        // Burger near his mouth while he eats
        if (eating > 0.01f) {
            drawBurger(Offset(0.13f * s, -0.16f * s), 0.16f * s, eating)
        }
    }
}

/** A falling cash bill for the money rain (green, with a gold $). */
fun DrawScope.drawCashBill(center: Offset, width: Float, rotationDeg: Float) {
    withTransform({
        translate(center.x, center.y)
        rotate(rotationDeg)
    }) {
        val h = width * 0.45f
        drawRoundRect(Color(0xFF2E7D32), topLeft = Offset(-width / 2f, -h / 2f), size = Size(width, h), cornerRadius = CornerRadius(h * 0.15f))
        drawRoundRect(Color(0xFF66BB6A), topLeft = Offset(-width * 0.32f, -h * 0.32f), size = Size(width * 0.64f, h * 0.64f), cornerRadius = CornerRadius(h * 0.12f))
        drawCenteredText("$", Offset(0f, 0f), h * 0.75f, Gold)
    }
}

/** A burger Sheru Bhai eats. [bites] 0..1 shrinks it as he munches. */
fun DrawScope.drawBurger(center: Offset, size: Float, bites: Float) {
    val s = size * (1f - bites * 0.25f)
    withTransform({ translate(center.x, center.y) }) {
        // Bottom bun
        drawRoundRect(Color(0xFFD9A05B), topLeft = Offset(-0.42f * s, 0.12f * s), size = Size(0.84f * s, 0.16f * s), cornerRadius = CornerRadius(0.06f * s))
        // Patty
        drawRoundRect(Color(0xFF6D4C41), topLeft = Offset(-0.45f * s, 0.02f * s), size = Size(0.90f * s, 0.12f * s), cornerRadius = CornerRadius(0.05f * s))
        // Cheese
        drawRoundRect(Color(0xFFFFD54F), topLeft = Offset(-0.40f * s, -0.06f * s), size = Size(0.80f * s, 0.08f * s), cornerRadius = CornerRadius(0.03f * s))
        // Lettuce
        drawCircle(Color(0xFF66BB6A), radius = 0.09f * s, center = Offset(-0.25f * s, -0.08f * s))
        drawCircle(Color(0xFF66BB6A), radius = 0.09f * s, center = Offset(0f, -0.06f * s))
        drawCircle(Color(0xFF66BB6A), radius = 0.09f * s, center = Offset(0.25f * s, -0.08f * s))
        // Top bun + sesame
        drawOval(Color(0xFFE8B06A), topLeft = Offset(-0.42f * s, -0.34f * s), size = Size(0.84f * s, 0.30f * s))
        listOf(Offset(-0.18f * s, -0.26f * s), Offset(0.05f * s, -0.30f * s), Offset(0.22f * s, -0.22f * s)).forEach {
            drawCircle(Color.White, radius = 0.025f * s, center = it)
        }
    }
}

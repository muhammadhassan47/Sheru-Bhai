package com.talkingleo.app.lion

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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ManeDark = Color(0xFFB85C1E)
private val ManeMid = Color(0xFFC96A24)
private val FurTan = Color(0xFFF2C078)
private val FurOrange = Color(0xFFE9A13B)
private val FurDark = Color(0xFFD18F2E)
private val BellyCream = Color(0xFFF7D08A)
private val MuzzleCream = Color(0xFFFBE3B6)
private val NoseBrown = Color(0xFF8D5A2B)
private val MouthDark = Color(0xFF7A2E2E)
private val TonguePink = Color(0xFFF48FB1)
private val EyeDark = Color(0xFF4E342E)

/** Cheerful little scene behind Leo: blue sky, sun, clouds, grass, a tree. */
fun DrawScope.drawScene() {
    val w = size.width
    val h = size.height
    // Sky
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFB3E5FC), Color(0xFFE1F5FE)),
            startY = 0f,
            endY = h * 0.72f
        )
    )
    // Sun with a soft halo
    drawCircle(Color(0xFFFFF176).copy(alpha = 0.35f), radius = w * 0.13f, center = Offset(w * 0.13f, h * 0.09f))
    drawCircle(Color(0xFFFFD54F), radius = w * 0.085f, center = Offset(w * 0.13f, h * 0.09f))
    // Clouds (three overlapping circles each)
    drawCloud(Offset(w * 0.62f, h * 0.07f), w * 0.055f)
    drawCloud(Offset(w * 0.38f, h * 0.16f), w * 0.045f)
    // Grass hill
    drawOval(
        color = Color(0xFF81C784),
        topLeft = Offset(-w * 0.2f, h * 0.74f),
        size = Size(w * 1.4f, h * 0.5f)
    )
    drawOval(
        color = Color(0xFF66BB6A),
        topLeft = Offset(-w * 0.2f, h * 0.80f),
        size = Size(w * 1.4f, h * 0.5f)
    )
    // Tree on the left
    drawRoundRect(
        color = Color(0xFF8D6E63),
        topLeft = Offset(w * 0.055f, h * 0.44f),
        size = Size(w * 0.03f, h * 0.20f),
        cornerRadius = CornerRadius(w * 0.015f)
    )
    drawCircle(Color(0xFF66BB6A), radius = w * 0.075f, center = Offset(w * 0.07f, h * 0.42f))
    drawCircle(Color(0xFF81C784), radius = w * 0.055f, center = Offset(w * 0.115f, h * 0.46f))
    drawCircle(Color(0xFF66BB6A), radius = w * 0.05f, center = Offset(w * 0.03f, h * 0.47f))
    // Flowers on the grass
    val flowerColors = listOf(Color(0xFFF48FB1), Color(0xFFFFF176), Color.White, Color(0xFFCE93D8))
    val flowerSpots = listOf(
        Offset(w * 0.82f, h * 0.84f), Offset(w * 0.90f, h * 0.90f),
        Offset(w * 0.24f, h * 0.88f), Offset(w * 0.70f, h * 0.94f),
        Offset(w * 0.12f, h * 0.93f)
    )
    flowerSpots.forEachIndexed { i, spot ->
        drawCircle(flowerColors[i % flowerColors.size], radius = w * 0.012f, center = spot)
    }
}

private fun DrawScope.drawCloud(center: Offset, r: Float) {
    val white = Color.White.copy(alpha = 0.9f)
    drawCircle(white, radius = r, center = center)
    drawCircle(white, radius = r * 0.75f, center = center + Offset(-r * 0.9f, r * 0.25f))
    drawCircle(white, radius = r * 0.7f, center = center + Offset(r * 0.9f, r * 0.3f))
}

/**
 * Draws Leo the lion, sitting and facing forward.
 *
 * [center] is the middle of the lion, [size] is his total height in px.
 * [mouthOpen] 0 = closed, 1 = wide open (talking / roaring).
 * [blink] true while his eyes are closed for a blink.
 * [headTiltDeg], [pawWaveDeg], [tailSwishDeg] are small animation angles.
 * [bellyScale] > 1 makes his belly jiggle out (belly tickle).
 * [bounce] 0..1 makes the whole lion squash-bounce (happy tap).
 */
fun DrawScope.drawLion(
    center: Offset,
    size: Float,
    mouthOpen: Float,
    blink: Boolean,
    headTiltDeg: Float,
    bellyScale: Float,
    pawWaveDeg: Float,
    tailSwishDeg: Float,
    bounce: Float
) {
    val s = size
    withTransform({
        translate(center.x, center.y)
        scale(1f + bounce * 0.04f, 1f - bounce * 0.03f, pivot = Offset(0f, 0.42f * s))
    }) {
        // Soft shadow under Leo
        drawOval(
            color = Color.Black.copy(alpha = 0.14f),
            topLeft = Offset(-0.32f * s, 0.40f * s),
            size = Size(0.64f * s, 0.07f * s)
        )

        // Tail (behind the body), swishing
        withTransform({
            rotate(tailSwishDeg, pivot = Offset(0.26f * s, 0.10f * s))
        }) {
            val tailPath = Path().apply {
                moveTo(0.26f * s, 0.12f * s)
                quadraticBezierTo(0.44f * s, 0.10f * s, 0.46f * s, -0.10f * s)
            }
            drawPath(tailPath, color = Color(0xFFA67C52), style = Stroke(width = 0.045f * s, cap = StrokeCap.Round))
            drawCircle(Color(0xFF6D4C41), radius = 0.05f * s, center = Offset(0.46f * s, -0.11f * s))
        }

        // Body
        drawOval(
            color = FurOrange,
            topLeft = Offset(-0.30f * s, -0.07f * s),
            size = Size(0.60f * s, 0.46f * s)
        )
        // Belly (jiggles when tickled)
        withTransform({
            scale(bellyScale, bellyScale, pivot = Offset(0f, 0.20f * s))
        }) {
            drawOval(
                color = BellyCream,
                topLeft = Offset(-0.18f * s, 0.06f * s),
                size = Size(0.36f * s, 0.28f * s)
            )
        }
        // Back paws
        drawOval(
            color = FurDark,
            topLeft = Offset(-0.28f * s, 0.315f * s),
            size = Size(0.17f * s, 0.09f * s)
        )
        drawOval(
            color = FurDark,
            topLeft = Offset(0.11f * s, 0.315f * s),
            size = Size(0.17f * s, 0.09f * s)
        )
        // Front legs
        drawRoundRect(
            color = FurOrange,
            topLeft = Offset(-0.155f * s, 0.20f * s),
            size = Size(0.09f * s, 0.17f * s),
            cornerRadius = CornerRadius(0.045f * s)
        )
        withTransform({
            rotate(pawWaveDeg, pivot = Offset(0.11f * s, 0.20f * s))
        }) {
            drawRoundRect(
                color = FurOrange,
                topLeft = Offset(0.065f * s, 0.20f * s),
                size = Size(0.09f * s, 0.17f * s),
                cornerRadius = CornerRadius(0.045f * s)
            )
            drawCircle(BellyCream, radius = 0.05f * s, center = Offset(0.11f * s, 0.375f * s))
        }
        drawCircle(BellyCream, radius = 0.05f * s, center = Offset(-0.11f * s, 0.375f * s))

        // Head group (tilts when his head is poked)
        withTransform({
            rotate(headTiltDeg, pivot = Offset(0f, -0.20f * s))
        }) {
            // Mane: big circle + scalloped edge
            drawCircle(ManeDark, radius = 0.30f * s, center = Offset(0f, -0.20f * s))
            for (i in 0 until 10) {
                val angle = (i / 10f) * 2f * PI.toFloat()
                val px = cos(angle) * 0.27f * s
                val py = -0.20f * s + sin(angle) * 0.27f * s
                drawCircle(ManeMid, radius = 0.068f * s, center = Offset(px, py))
            }
            drawCircle(ManeMid, radius = 0.245f * s, center = Offset(0f, -0.20f * s))
            // Ears
            drawCircle(ManeDark, radius = 0.055f * s, center = Offset(-0.145f * s, -0.375f * s))
            drawCircle(ManeDark, radius = 0.055f * s, center = Offset(0.145f * s, -0.375f * s))
            drawCircle(FurTan, radius = 0.028f * s, center = Offset(-0.145f * s, -0.375f * s))
            drawCircle(FurTan, radius = 0.028f * s, center = Offset(0.145f * s, -0.375f * s))
            // Face
            drawCircle(FurTan, radius = 0.205f * s, center = Offset(0f, -0.20f * s))
            // Eyes (or blink lines)
            if (blink) {
                drawLine(EyeDark, Offset(-0.105f * s, -0.235f * s), Offset(-0.045f * s, -0.235f * s), strokeWidth = 0.012f * s, cap = StrokeCap.Round)
                drawLine(EyeDark, Offset(0.045f * s, -0.235f * s), Offset(0.105f * s, -0.235f * s), strokeWidth = 0.012f * s, cap = StrokeCap.Round)
            } else {
                drawCircle(Color.White, radius = 0.034f * s, center = Offset(-0.075f * s, -0.235f * s))
                drawCircle(Color.White, radius = 0.034f * s, center = Offset(0.075f * s, -0.235f * s))
                drawCircle(EyeDark, radius = 0.017f * s, center = Offset(-0.075f * s, -0.232f * s))
                drawCircle(EyeDark, radius = 0.017f * s, center = Offset(0.075f * s, -0.232f * s))
                drawCircle(Color.White, radius = 0.006f * s, center = Offset(-0.081f * s, -0.240f * s))
                drawCircle(Color.White, radius = 0.006f * s, center = Offset(0.069f * s, -0.240f * s))
            }
            // Muzzle + nose
            drawCircle(MuzzleCream, radius = 0.048f * s, center = Offset(-0.042f * s, -0.115f * s))
            drawCircle(MuzzleCream, radius = 0.048f * s, center = Offset(0.042f * s, -0.115f * s))
            val nosePath = Path().apply {
                moveTo(-0.035f * s, -0.158f * s)
                lineTo(0.035f * s, -0.158f * s)
                lineTo(0f, -0.112f * s)
                close()
            }
            drawPath(nosePath, color = NoseBrown)
            // Mouth: closed "w" shape, or open oval when talking
            if (mouthOpen < 0.15f) {
                val mouthPath = Path().apply {
                    moveTo(0f, -0.112f * s)
                    lineTo(0f, -0.092f * s)
                    quadraticBezierTo(-0.02f * s, -0.072f * s, -0.045f * s, -0.092f * s)
                    moveTo(0f, -0.092f * s)
                    quadraticBezierTo(0.02f * s, -0.072f * s, 0.045f * s, -0.092f * s)
                }
                drawPath(mouthPath, color = NoseBrown, style = Stroke(width = 0.008f * s, cap = StrokeCap.Round))
            } else {
                drawOval(
                    color = MouthDark,
                    topLeft = Offset(-0.055f * s, -0.095f * s),
                    size = Size(0.11f * s, (0.03f + mouthOpen * 0.09f) * s)
                )
                if (mouthOpen > 0.4f) {
                    drawOval(
                        color = TonguePink,
                        topLeft = Offset(-0.035f * s, -0.075f * s),
                        size = Size(0.07f * s, 0.04f * s)
                    )
                }
            }
            // Whiskers
            val whiskerColor = Color(0xFFB0A090).copy(alpha = 0.7f)
            listOf(-0.135f, -0.105f, -0.075f).forEachIndexed { i, y ->
                drawLine(whiskerColor, Offset(-0.08f * s, y * s), Offset(-0.17f * s, (y + (i - 1) * 0.015f) * s), strokeWidth = 0.004f * s, cap = StrokeCap.Round)
                drawLine(whiskerColor, Offset(0.08f * s, y * s), Offset(0.17f * s, (y + (i - 1) * 0.015f) * s), strokeWidth = 0.004f * s, cap = StrokeCap.Round)
            }
        }
    }
}

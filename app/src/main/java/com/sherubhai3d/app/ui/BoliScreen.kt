package com.sherubhai3d.app.ui

import android.content.Context
import android.content.Intent
import android.content.res.AssetFileDescriptor
import android.graphics.Bitmap
import android.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import android.graphics.Shader
import android.media.MediaPlayer
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.RawRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sherubhai3d.app.R
import com.sherubhai3d.app.audio.SoundEffects
import com.sherubhai3d.app.audio.TtsManager
import com.sherubhai3d.app.lion.Sheru3DView
import coil.compose.AsyncImage
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** One bidding opponent. [assetFile] is the .glb in assets; until the real
 *  file arrives the battle uses sheru.glb as a stand-in. */
private data class BoliOpponent(
    val name: String,
    val assetFile: String,
    val tagline: String,
    val pitch: Float,
    val buttonColor: Color,
    val borderColor: Color,
)

private val BoliOpponents = listOf(
    BoliOpponent(
        name = "Tiger",
        assetFile = "tiger.glb",
        tagline = "The striped king!",
        pitch = 0.85f,
        buttonColor = Color(0xFFE65100),
        borderColor = Color(0xFFFFCC80),
    ),
    BoliOpponent(
        name = "Bear",
        assetFile = "bear.glb",
        tagline = "Big and strong!",
        pitch = 0.75f,
        buttonColor = Color(0xFF5D4037),
        borderColor = Color(0xFFD7CCC8),
    ),
)

/** One spoken bid in the battle. */
private data class BoliTurn(
    val speaker: String, // "sheru" or "opponent"
    val line: String,
    val pitch: Float,
    val bid: String,
)

/** Builds a fresh 3-round battle of escalating random Millions, Billions, and Trillions — Sheru wins the 3rd round. */
private fun generateBoliTurns(opponent: BoliOpponent): List<BoliTurn> {
    val t1 = "${(150..950).random()} Million"
    val s1 = "${(10..95).random()} Billion"
    val t2 = "${(120..920).random()} Billion"
    val s2 = "${(5..85).random()} Trillion"
    val t3 = "${(250..999).random()} Trillion"
    val s3 = "${(100..999).random()} Billion Trillion"
    return listOf(
        BoliTurn("opponent", "$t1 dollars! I am the king!", opponent.pitch, t1),
        BoliTurn("sheru", "Sheru bids $s1 dollars!", 1.5f, s1),
        BoliTurn("opponent", "$t2 dollars! Nobody beats me!", opponent.pitch, t2),
        BoliTurn("sheru", "Sheru bids $s2 dollars!", 1.5f, s2),
        BoliTurn("opponent", "$t3... okay, Sheru wins...", opponent.pitch, t3),
        BoliTurn("sheru", "$s3 dollars! Sheru Bhai wins!", 1.5f, s3),
    )
}

/** One big mystery-box prize on the win screen: unlocks a Car, House,
 *  Bidding Item, or falls back to a Trophy / Coins when all are unlocked. */
private data class MysteryPrize(
    val badgeText: String,
    val title: String,
    val subtitle: String,
    @androidx.annotation.DrawableRes val imageRes: Int? = null,
    /** Cloudinary photo URL (gallery cars/houses); shown instead of [imageRes] when set. */
    val imageUrl: String? = null,
    val emoji: String = "🎁",
    val accentColor: Color = Color(0xFFFFD54F),
)

/** One gold particle of the mystery-box explosion burst. */
private data class ExplosionParticle(
    val angleRad: Float,
    val distance: Float,
    val sizePx: Float,
    val color: Color,
)

/**
 * Builds a shareable victory card image (1080x1350): gold gradient, dark
 * panel, "SHERU BHAI WINS!", the won item, the final bid and a trophy.
 * Returns the PNG file in the app cache, or null when anything fails.
 */
private fun buildVictoryCardFile(context: Context, itemTitle: String, finalBid: String): File? {
    return try {
        val w = 1080
        val h = 1350
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        // Gold gradient background.
        val bgPaint = android.graphics.Paint().apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(0xFFFFF8E1.toInt(), 0xFFFFD54F.toInt(), 0xFFB8860B.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                android.graphics.Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
        // Dark rounded panel with a gold border.
        val panelPaint = android.graphics.Paint().apply {
            color = 0xFF1A1210.toInt()
            isAntiAlias = true
        }
        val panelRect = android.graphics.RectF(70f, 90f, (w - 70).toFloat(), (h - 90).toFloat())
        canvas.drawRoundRect(panelRect, 48f, 48f, panelPaint)
        val borderPaint = android.graphics.Paint().apply {
            color = 0xFFFFD54F.toInt()
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = 6f
            isAntiAlias = true
        }
        canvas.drawRoundRect(panelRect, 48f, 48f, borderPaint)

        fun textPaint(size: Float, color: Int, bold: Boolean = true): android.graphics.Paint {
            return android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                this.color = color
                textAlign = android.graphics.Paint.Align.CENTER
                typeface = if (bold) android.graphics.Typeface.DEFAULT_BOLD
                else android.graphics.Typeface.DEFAULT
            }
        }
        val cx = w / 2f
        canvas.drawText("🏆", cx, 330f, textPaint(150f, 0xFFFFD54F.toInt()))
        canvas.drawText("SHERU BHAI", cx, 470f, textPaint(92f, 0xFFFFD54F.toInt()))
        canvas.drawText("WINS!", cx, 570f, textPaint(110f, 0xFFFFFFFF.toInt()))
        // Item title (long titles split into two lines).
        val titlePaint = textPaint(64f, 0xFFFFD54F.toInt())
        val title = itemTitle
        if (title.length > 18) {
            val mid = title.indexOf(' ', title.length / 2).takeIf { it > 0 } ?: title.length / 2
            canvas.drawText(title.substring(0, mid).trim(), cx, 700f, titlePaint)
            canvas.drawText(title.substring(mid).trim(), cx, 780f, titlePaint)
        } else {
            canvas.drawText(title, cx, 730f, titlePaint)
        }
        canvas.drawText("for $finalBid dollars!", cx, 890f, textPaint(56f, 0xFFFFFFFF.toInt()))
        canvas.drawText("BILLION TRILLION", cx, 1000f, textPaint(64f, 0xFFFFD54F.toInt()))
        canvas.drawText("Can you beat him in Boli?", cx, 1120f, textPaint(44f, 0xFFFFFFFF.toInt(), bold = false))
        canvas.drawText("SheruBhai3D", cx, 1210f, textPaint(40f, 0xFFFFD54F.toInt(), bold = false))

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val out = File(dir, "sheru_victory.png")
        FileOutputStream(out).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        bitmap.recycle()
        out
    } catch (_: Exception) {
        null
    }
}

/** Returns the opponent's .glb when it is in assets, else sheru.glb as a stand-in. */
private fun resolveOpponentAsset(context: Context, file: String): String {
    return try {
        context.assets.open(file).close()
        file
    } catch (_: Exception) {
        "sheru.glb"
    }
}

/**
 * Visual overlay for one contestant panel: shows the bid callout pill
 * (top in portrait, above the name plate in landscape so it never covers
 * the fighter's face) and bottom name / bidding pill whenever [isBidding]
 * is true (no outer border).
 */
@Composable
private fun BidderVisualFrame(
    name: String,
    isBidding: Boolean,
    bidText: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    crown: Boolean = false,
    content: @Composable () -> Unit,
) {
    // Name plate under the fighter (a small crown on Sheru's plate).
    val displayName = (if (crown) "👑 " else "") + name
    Box(
        modifier = modifier
            .padding(horizontal = 3.dp, vertical = if (compact) 0.dp else 2.dp)
    ) {
        content()

        if (isBidding) {
            Row(
                modifier = Modifier
                    .align(if (compact) Alignment.BottomCenter else Alignment.TopCenter)
                    .padding(
                        top = if (compact) 0.dp else 12.dp,
                        bottom = if (compact) 30.dp else 0.dp
                    )
                    .background(accentColor, RoundedCornerShape(14.dp))
                    .padding(
                        horizontal = if (compact) 8.dp else 10.dp,
                        vertical = if (compact) 3.dp else 4.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = Color(0xFF4E342E),
                    modifier = Modifier.size(if (compact) 13.dp else 15.dp)
                )
                Text(
                    text = if (bidText.isNotBlank()) bidText.uppercase() else "BIDDING!",
                    color = Color(0xFF4E342E),
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (compact) 2.dp else 6.dp)
                .background(
                    if (isBidding) accentColor else Color.Black.copy(alpha = 0.58f),
                    RoundedCornerShape(14.dp)
                )
                .padding(
                    horizontal = if (compact) 10.dp else 12.dp,
                    vertical = if (compact) 3.dp else 5.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isBidding) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 6.dp else 8.dp)
                        .background(Color(0xFFD50000), CircleShape)
                )
            }
            Text(
                text = if (isBidding) "$displayName • BIDDING" else displayName,
                color = if (isBidding) Color(0xFF4E342E) else Color.White,
                fontSize = if (compact) 11.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

/**
 * The Boli (bidding) battle game.
 *
 * Flow: pick an arena (Royal, Mars, Jupiter, Futuristic, Diamond Vault),
 * luxury prize (24K Gold Stone default), and opponent (Tiger or Bear) ->
 * Sheru and the opponent trade shuffled recorded voices and random
 * Millions/Billions/Trillions bids while the crowd softly cheers ->
 * Sheru wins with a random victory dance, money rain, and crowd cheering.
 */
@Composable
fun BoliScreen(
    onBack: () -> Unit,
    onWin: (Int) -> Unit,
    voiceVolume: Float = 1.0f,
    sfxVolume: Float = 1.0f,
    // Set when the player taps Select on the More Characters screen:
    // the battle against that opponent starts straight away.
    initialOpponentName: String? = null,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val tts = remember { TtsManager(context) }
    val sfx = remember { SoundEffects() }
    var sheruVoicePlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    // Boli voice picker (pick screen): which voices (up to 3) Sheru uses in
    // the match, and the preview player for listening before the match.
    var showVoicePicker by remember { mutableStateOf(false) }
    var voiceSelectedIds by remember { mutableStateOf(BoliVoiceRepository.selectedIds(context)) }
    var voiceUnlockedIds by remember { mutableStateOf(BoliVoiceRepository.unlockedIds(context)) }
    var previewPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var previewPlayingId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(sfxVolume) {
        sfx.sfxVolume = sfxVolume
    }
    LaunchedEffect(voiceVolume) {
        tts.volume = voiceVolume
        val v = voiceVolume.coerceIn(0f, 1f)
        try { sheruVoicePlayer?.setVolume(v, v) } catch (_: Exception) { }
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
            sfx.release()
            try { sheruVoicePlayer?.release() } catch (_: Exception) { }
            sheruVoicePlayer = null
        }
    }

    // Plays a raw voice clip once and returns its length in ms.
    fun playVoiceClip(@RawRes resId: Int): Long {
        var afd: AssetFileDescriptor? = null
        return try {
            try { sheruVoicePlayer?.release() } catch (_: Exception) { }
            sheruVoicePlayer = null
            val player = MediaPlayer()
            afd = context.resources.openRawResourceFd(resId)
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            afd = null
            val v = voiceVolume.coerceIn(0f, 1f)
            player.setOnCompletionListener {
                try { player.release() } catch (_: Exception) { }
                if (sheruVoicePlayer === player) sheruVoicePlayer = null
            }
            player.setOnErrorListener { _, _, _ ->
                try { player.release() } catch (_: Exception) { }
                if (sheruVoicePlayer === player) sheruVoicePlayer = null
                true
            }
            player.prepare()
            player.setVolume(v, v)
            val dur = player.duration.toLong().coerceAtLeast(1000L)
            player.start()
            sheruVoicePlayer = player
            dur
        } catch (_: Exception) {
            0L
        } finally {
            try { afd?.close() } catch (_: Exception) { }
        }
    }

    // Stops every sound this screen is making (TTS + voice clip + crowd).
    fun stopAllAudio() {
        try { tts.stop() } catch (_: Exception) { }
        try { sfx.stopCrowdAmbience() } catch (_: Exception) { }
        try {
            sheruVoicePlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) { }
        sheruVoicePlayer = null
    }

    // Voice-picker preview: plays one Boli voice so the player can listen
    // before picking it. Tap again to stop.
    fun stopVoicePreview() {
        try {
            previewPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) { }
        previewPlayer = null
        previewPlayingId = null
    }

    fun previewBoliVoice(voice: BoliVoiceItem) {
        val resId = voice.resId ?: return
        if (previewPlayingId == voice.id) {
            stopVoicePreview()
            return
        }
        stopVoicePreview()
        var afd: AssetFileDescriptor? = null
        try {
            val player = MediaPlayer()
            afd = context.resources.openRawResourceFd(resId)
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            afd = null
            val v = voiceVolume.coerceIn(0f, 1f)
            player.setOnCompletionListener {
                if (previewPlayer === player) {
                    previewPlayer = null
                    previewPlayingId = null
                }
                try { player.release() } catch (_: Exception) { }
            }
            player.setOnErrorListener { _, _, _ ->
                if (previewPlayer === player) {
                    previewPlayer = null
                    previewPlayingId = null
                }
                try { player.release() } catch (_: Exception) { }
                true
            }
            player.prepare()
            player.setVolume(v, v)
            player.start()
            previewPlayer = player
            previewPlayingId = voice.id
        } catch (_: Exception) {
            previewPlayingId = null
        } finally {
            try { afd?.close() } catch (_: Exception) { }
        }
    }

    fun toggleVoiceSelection(voice: BoliVoiceItem) {
        if (voice.id !in voiceUnlockedIds) return
        val current = voiceSelectedIds.toMutableList()
        if (voice.id in current) {
            current.remove(voice.id)
        } else {
            if (current.size >= BoliVoiceRepository.MAX_SELECTED) return
            current.add(voice.id)
        }
        voiceSelectedIds = current
        BoliVoiceRepository.setSelected(context, current)
    }

    DisposableEffect(Unit) {
        onDispose { stopVoicePreview() }
    }

    fun exitBoli() {
        stopAllAudio()
        onBack()
    }

    BackHandler {
        exitBoli()
    }

    var phase by remember { mutableStateOf("pick") } // "pick", "battle", "win"
    var selectedArena by remember { mutableStateOf(BoliArena.ROYAL) }
    var selectedAuctionItem by remember { mutableStateOf(BoliAuctionItem.GOLD_STONE) }
    var lockedItemHint by remember { mutableStateOf("") }
    var unlockRefreshKey by remember { mutableIntStateOf(0) }
    var selectedOpponent by remember { mutableStateOf<BoliOpponent?>(null) }
    var opponentAsset by remember { mutableStateOf("sheru.glb") }
    var battleKey by remember { mutableIntStateOf(0) }
    var showVs by remember { mutableStateOf(false) }
    var currentBid by remember { mutableStateOf("") }
    var sheruTalking by remember { mutableStateOf(false) }
    var opponentTalking by remember { mutableStateOf(false) }
    var sheruTalkAnim by remember { mutableStateOf("Talking") }
    var opponentTalkAnim by remember { mutableStateOf("Talking") }
    var sheruActionName by remember { mutableStateOf("") }
    var sheruActionKey by remember { mutableIntStateOf(0) }
    var opponentActionName by remember { mutableStateOf("") }
    var opponentActionKey by remember { mutableIntStateOf(0) }
    var sheruLoaded by remember { mutableStateOf(false) }
    var opponentLoaded by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    // Final winning bid ("900 Billion Trillion") for the share text.
    var finalBid by remember { mutableStateOf("") }
    // Trophies newly won in this battle, shown on the win screen.
    var wonTrophies by remember { mutableStateOf<List<TrophyItem>>(emptyList()) }
    // Big Mystery Box on the win screen: tapped state + opening animation + unlocked reward.
    var mysteryBoxTapped by remember { mutableStateOf(false) }
    var mysteryPrize by remember { mutableStateOf<MysteryPrize?>(null) }
    var mysteryOpening by remember { mutableStateOf(false) }
    // Mystery Box overlay: shown centred on a blurred screen after a win,
    // until the player collects the prize (or taps outside once revealed).
    var mysteryOverlayDismissed by remember { mutableStateOf(false) }

    /** True while the centred Mystery Box overlay is covering the win screen. */
    val showMysteryOverlay = phase == "win" && !mysteryOverlayDismissed

    fun startBattle(opponent: BoliOpponent) {
        stopVoicePreview()
        selectedOpponent = opponent
        opponentAsset = resolveOpponentAsset(context, opponent.assetFile)
        lockedItemHint = ""
        isPaused = false
        sheruTalking = false
        opponentTalking = false
        sheruTalkAnim = "Talking"
        opponentTalkAnim = "Talking"
        sheruActionName = ""
        opponentActionName = ""
        currentBid = ""
        finalBid = ""
        wonTrophies = emptyList()
        mysteryBoxTapped = false
        mysteryPrize = null
        mysteryOpening = false
        mysteryOverlayDismissed = false
        phase = "battle"
        battleKey++
    }

    // More Characters -> Select: jump straight into the battle.
    LaunchedEffect(initialOpponentName) {
        val opponent = BoliOpponents.firstOrNull { it.name == initialOpponentName }
        if (opponent != null && battleKey == 0) startBattle(opponent)
    }

    /** Tapping the big mystery box starts its opening animation; the unlock is
     *  rolled a moment later (see the LaunchedEffect on mysteryBoxTapped). */
    fun openMysteryBox() {
        if (mysteryBoxTapped) return
        mysteryBoxTapped = true
        mysteryOpening = true
        try { sfx.playPop() } catch (_: Exception) { }
    }

    /** Unlocks either a House, Car, or Bidding Item when the box opens; falls
     *  back to a Rare/Legendary Trophy or +1000 coins if everything is owned. */
    fun rollMysteryPrize() {
        // 1 in 4: unlock a new Boli voice (only when one with a recording is waiting to be won).
        if (Random.nextInt(100) < 25) {
            val voice = BoliVoiceRepository.unlockRandomVoice(context)
            if (voice != null) {
                mysteryPrize = MysteryPrize(
                    badgeText = "🎙️ BOLI VOICE UNLOCKED!",
                    title = voice.name,
                    subtitle = if (voice.character == "Sheru")
                        "Now in your Boli Voices list — pick it before the next match!"
                    else
                        "Now in your More Voices list — ${voice.character} will use it in Boli battles!",
                    emoji = "🎙️",
                    accentColor = Color(0xFFFFD54F),
                )
                mysteryOpening = false
                try { sfx.playTaDa() } catch (_: Exception) { }
                return
            }
        }
        val reward = CollectionUnlockRepository.unlockRandomReward(context)
        mysteryPrize = when (reward) {
            is MysteryUnlockReward.Car -> MysteryPrize(
                badgeText = "🏎️ CAR UNLOCKED!",
                title = reward.item.title,
                subtitle = "${reward.item.priceTag} • Added to Sheru's Garage!",
                imageRes = reward.item.imageRes,
                imageUrl = reward.item.imageUrl,
                accentColor = Color(0xFFFFD54F),
            )
            is MysteryUnlockReward.House -> MysteryPrize(
                badgeText = "🏰 HOUSE UNLOCKED!",
                title = reward.item.title,
                subtitle = "${reward.item.priceTag} • Added to Sheru's Mansions!",
                imageRes = reward.item.imageRes,
                imageUrl = reward.item.imageUrl,
                accentColor = Color(0xFF80DEEA),
            )
            is MysteryUnlockReward.BiddingItem -> {
                unlockRefreshKey++
                MysteryPrize(
                    badgeText = "💎 BIDDING ITEM UNLOCKED!",
                    title = reward.item.title,
                    subtitle = "Now selectable in the Boli Arena!",
                    imageRes = reward.item.imageRes,
                    accentColor = reward.item.accent,
                )
            }
            null -> {
                val trophy = if (Random.nextInt(100) < 60) {
                    TrophyRoomRepository.awardRandomRareOrLegendary(context)
                        ?: TrophyRoomRepository.awardRandomUnowned(context)
                } else {
                    TrophyRoomRepository.awardRandomUnowned(context)
                }
                if (trophy != null) {
                    MysteryPrize(
                        badgeText = "🏆 TROPHY UNLOCKED!",
                        title = trophy.title,
                        subtitle = "${trophy.rarity.label} • Added to Trophy Room!",
                        emoji = trophy.emoji,
                        accentColor = trophy.rarity.color,
                    )
                } else {
                    onWin(1000)
                    MysteryPrize(
                        badgeText = "🪙 BONUS COINS!",
                        title = "+1000 Coins!",
                        subtitle = "All Houses, Cars, Bidding Items & Trophies unlocked!",
                        emoji = "🪙",
                        accentColor = Color(0xFFFFD54F),
                    )
                }
            }
        }
        mysteryOpening = false
        try { sfx.playTaDa() } catch (_: Exception) { }
    }

    // Once the big box is tapped, play its opening animation, then reveal the unlock.
    LaunchedEffect(mysteryBoxTapped) {
        if (mysteryBoxTapped && mysteryPrize == null) {
            delay(850)
            rollMysteryPrize()
        }
    }

    // Scripted battle with shuffled Sheru, Tiger & Bear voice clips, random
    // Millions/Billions/Trillions bids, soft crowd ambience, and win celebration.
    LaunchedEffect(battleKey) {
        if (battleKey == 0) return@LaunchedEffect
        val opponent = selectedOpponent ?: return@LaunchedEffect
        val turns = generateBoliTurns(opponent)
        // Sheru's battle voices: the user's picked (up to 3), or all unlocked
        // voices when nothing is picked.
        val shuffledSheruVoices = BoliVoiceRepository.selectedVoiceResIds(context).shuffled()
        val shuffledTigerVoices =
            BoliVoiceRepository.opponentVoiceResIds(context, "Tiger").shuffled()
        val shuffledBearVoices =
            BoliVoiceRepository.opponentVoiceResIds(context, "Bear").shuffled()

        suspend fun pauseAwareDelay(ms: Long): Boolean {
            var remaining = ms
            while (remaining > 0) {
                if (isPaused) {
                    stopAllAudio()
                    sheruTalking = false
                    opponentTalking = false
                    while (isPaused) delay(200)
                    sfx.startCrowdAmbience()
                    return false
                }
                val step = minOf(200L, remaining)
                delay(step)
                remaining -= step
            }
            return true
        }

        try {
            showVs = true
            sfx.startCrowdAmbience()
            if (!pauseAwareDelay(1500)) {
                while (isPaused) delay(200)
            }
            showVs = false
            val sheruTalkAnims = listOf("Talking", "Argue", "Talk").shuffled()
            val opponentTalkAnims = when (opponent.name) {
                "Tiger" -> listOf("Talking", "Standing_Arguing").shuffled()
                "Bear" -> listOf("Yelling", "Standing_Arguing").shuffled()
                else -> listOf("Talking", "Argue", "Talk").shuffled()
            }
            var sheruBidIdx = 0
            var opponentBidIdx = 0
            var i = 0
            while (i < turns.size) {
                while (isPaused) delay(200)
                val turn = turns[i]
                currentBid = turn.bid
                val completed = if (turn.speaker == "sheru") {
                    sheruTalkAnim = sheruTalkAnims[sheruBidIdx % sheruTalkAnims.size]
                    sheruTalking = true
                    opponentTalking = false
                    val voiceRes = shuffledSheruVoices[sheruBidIdx % shuffledSheruVoices.size]
                    val dur = playVoiceClip(voiceRes)
                    if (dur > 0L) {
                        pauseAwareDelay((dur + 450L).coerceAtLeast(1800L))
                    } else {
                        try { tts.speak(turn.line, turn.pitch) } catch (_: Exception) { }
                        val words = turn.line.trim().split("\\s+".toRegex()).size.coerceAtLeast(1)
                        pauseAwareDelay(1400L + words * 550L)
                    }
                } else {
                    opponentTalkAnim = opponentTalkAnims[opponentBidIdx % opponentTalkAnims.size]
                    opponentTalking = true
                    sheruTalking = false
                    // Bear uses his own recorded Boli voice clips (shuffled
                    // per battle, like Tiger) — no robot TTS voice for him.
                    val dur = when (opponent.name) {
                        "Tiger" -> {
                            if (shuffledTigerVoices.isEmpty()) 0L
                            else playVoiceClip(
                                shuffledTigerVoices[opponentBidIdx % shuffledTigerVoices.size]
                            )
                        }
                        "Bear" -> {
                            if (shuffledBearVoices.isEmpty()) 0L
                            else playVoiceClip(
                                shuffledBearVoices[opponentBidIdx % shuffledBearVoices.size]
                            )
                        }
                        else -> 0L
                    }
                    if (dur > 0L) {
                        pauseAwareDelay((dur + 450L).coerceAtLeast(1800L))
                    } else if (opponent.name == "Bear") {
                        // Bear has no spoken fallback — his recorded clips
                        // are his only voice. If a clip is missing, stay
                        // silent for a beat instead of the robot voice.
                        pauseAwareDelay(2500L)
                    } else {
                        try { tts.speak(turn.line, turn.pitch) } catch (_: Exception) { }
                        val words = turn.line.trim().split("\\s+".toRegex()).size.coerceAtLeast(1)
                        pauseAwareDelay(1400L + words * 550L)
                    }
                }
                sheruTalking = false
                opponentTalking = false
                if (!completed) continue
                if (!pauseAwareDelay(400)) continue
                if (turn.speaker == "sheru") sheruBidIdx++ else opponentBidIdx++
                i++
            }
            // Sheru wins: a random victory dance (Salsa / HipHop / Dance),
            // Sad_Idle for the opponent, money rain + cheering!
            sfx.stopCrowdAmbience()
            phase = "win"
            finalBid = turns.last().bid
            sheruActionName = listOf("Salsa", "HipHop", "Dance").random()
            sheruActionKey++
            opponentActionName = "Sad_Idle"
            opponentActionKey++
            playVoiceClip(shuffledSheruVoices.random())
            try {
                sfx.playWinCheer()
                sfx.playCashRain()
                sfx.playTaDa()
            } catch (_: Exception) { }
            // Trophy awards: the auction item just won + one weighted random
            // bonus trophy (legendary drops less often).
            val newTrophies = mutableListOf<TrophyItem>()
            TrophyRoomRepository.addWon(context, selectedAuctionItem.trophyId)
                ?.let { newTrophies += it }
            TrophyRoomRepository.awardRandomUnowned(context)
                ?.let { newTrophies += it }
            wonTrophies = newTrophies
            onWin(1000)
        } catch (_: Exception) {
            stopAllAudio()
            sheruTalking = false
            opponentTalking = false
            phase = "pick"
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Dynamic arena background (Royal, Mars, Jupiter, Futuristic, Diamond Vault).
        // Blurred while the Mystery Box overlay is up (API 31+; older phones
        // just get the dark scrim, which still looks premium).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (showMysteryOverlay && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        renderEffect = RenderEffect.createBlurEffect(
                            22f, 22f, Shader.TileMode.CLAMP).asComposeRenderEffect()

                    }
                }
        ) {
            BoliArenaBackground(selectedArena)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .graphicsLayer {
                    if (showMysteryOverlay && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        renderEffect = RenderEffect.createBlurEffect(
                            22f, 22f, Shader.TileMode.CLAMP).asComposeRenderEffect()

                    }
                }
        ) {
            // Top bar: back button, current arena switcher pill, and current bid (portrait).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 12.dp,
                        end = 12.dp,
                        top = if (isLandscape) 6.dp else 12.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { exitBoli() },
                    modifier = Modifier
                        .size(if (isLandscape) 40.dp else 46.dp)
                        .background(Color(0xFFFFD54F), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to home",
                        tint = Color(0xFF4E342E),
                        modifier = Modifier.size(if (isLandscape) 22.dp else 26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.58f))
                        .border(1.dp, selectedArena.accent.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        .clickable(enabled = phase == "pick") {
                            val all = BoliArena.entries
                            selectedArena = all[(selectedArena.ordinal + 1) % all.size]
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (phase == "pick") "${selectedArena.title} ↻" else selectedArena.title,
                        color = selectedArena.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (currentBid.isNotBlank() && phase != "pick" && !isLandscape) {
                    Box(
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Bid: $currentBid",
                            color = Color(0xFFFFD54F),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            // "Billion Trillion" bid ticker: current bid in large gold text
            // during the battle. In landscape it is a small centred chip
            // instead of a full-width bar, so it never crowds the stage.
            if (phase == "battle" && currentBid.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .then(
                            if (isLandscape) Modifier.align(Alignment.CenterHorizontally)
                            else Modifier.fillMaxWidth()
                        )
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.62f))
                        .border(
                            1.5.dp,
                            Color(0xFFFFD54F).copy(alpha = 0.8f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(
                            horizontal = if (isLandscape) 10.dp else 12.dp,
                            vertical = if (isLandscape) 4.dp else 6.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "👑 BILLION TRILLION",
                        color = Color(0xFFFFD54F),
                        fontSize = if (isLandscape) 10.sp else 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(if (isLandscape) 8.dp else 10.dp))
                    Text(
                        text = currentBid,
                        color = Color(0xFFFFD54F),
                        fontSize = if (isLandscape) 15.sp else 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            if (phase == "pick") {
                @Composable
                fun PickControlsColumn(modifier: Modifier = Modifier) {
                    Column(
                        modifier = modifier
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.Black.copy(alpha = 0.48f))
                            .border(
                                width = 1.dp,
                                color = selectedArena.accent.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(22.dp)
                            )
                            .padding(vertical = 12.dp)
                    ) {
                        // Boli voices picker: listen first, pick up to 3 — only
                        // those play when Sheru bids. Opens before the match.
                        Button(
                            onClick = {
                                voiceUnlockedIds = BoliVoiceRepository.unlockedIds(context)
                                showVoicePicker = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, Color(0xFFFFD54F)),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Black.copy(alpha = 0.55f),
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = if (voiceSelectedIds.isEmpty()) "🎙️ Boli Voices: All voices"
                                else "🎙️ Boli Voices: ${voiceSelectedIds.size}/3 picked",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        // Opponent buttons first (above Choose Arena & Bidding Item).
                        Text(
                            text = "Choose Your Opponent",
                            color = Color(0xFFFFD54F),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (row in BoliOpponents.chunked(2)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    for (opponent in row) {
                                        Button(
                                            onClick = { startBattle(opponent) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(1.5.dp, opponent.borderColor),
                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = opponent.buttonColor,
                                                contentColor = Color.White
                                            )
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = opponent.name,
                                                    fontSize = 17.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = opponent.tagline,
                                                    fontSize = 11.sp,
                                                    color = Color.White.copy(alpha = 0.88f),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // 5 Arenas selector (below opponent buttons).
                        Text(
                            text = "Choose Arena (5 Worlds)",
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(BoliArena.entries) { arena ->
                                val isSelected = arena == selectedArena
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (isSelected) arena.accent else Color.Black.copy(alpha = 0.62f)
                                        )
                                        .border(
                                            width = 1.5.dp,
                                            color = if (isSelected) Color.White else arena.accent.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { selectedArena = arena }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = arena.title,
                                        color = if (isSelected) Color(0xFF3E2723) else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = arena.subtitle,
                                        color = if (isSelected) Color(0xFF4E342E) else arena.accent,
                                        fontSize = 10.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Luxury auction items (3 starter + 4 high-rich unlockables).
                        Text(
                            text = "Bidding Item (${BoliAuctionItem.entries.size} Treasures)",
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(BoliAuctionItem.entries) { item ->
                                val isUnlocked = remember(item, unlockRefreshKey) {
                                    CollectionUnlockRepository.isBiddingItemUnlocked(context, item)
                                }
                                val isSelected = item == selectedAuctionItem
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            when {
                                                isSelected -> item.accent
                                                !isUnlocked -> Color.Black.copy(alpha = 0.45f)
                                                else -> Color.Black.copy(alpha = 0.62f)
                                            }
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = when {
                                                isSelected -> Color.White
                                                !isUnlocked -> item.accent.copy(alpha = 0.28f)
                                                else -> item.accent.copy(alpha = 0.55f)
                                            },
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            if (isUnlocked) {
                                                selectedAuctionItem = item
                                                lockedItemHint = ""
                                            } else {
                                                try { sfx.playPop() } catch (_: Exception) { }
                                                lockedItemHint =
                                                    "🔒 Win & open the Mystery Box to unlock ${item.title}!"
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Image(
                                        painter = painterResource(item.imageRes),
                                        contentDescription = item.title,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .alpha(if (isUnlocked) 1f else 0.45f),
                                        contentScale = ContentScale.Fit
                                    )
                                    Text(
                                        text = if (isUnlocked) item.title else "🔒 ${item.title}",
                                        color = when {
                                            isSelected -> Color(0xFF3E2723)
                                            !isUnlocked -> Color.White.copy(alpha = 0.65f)
                                            else -> Color.White
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (lockedItemHint.isNotBlank()) {
                            Text(
                                text = lockedItemHint,
                                color = Color(0xFFFFD54F),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1.0f)
                                .fillMaxHeight()
                        ) {
                            BackgroundAuctionPrize(
                                item = selectedAuctionItem,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 10.dp, bottom = 8.dp)
                            )
                            Sheru3DView(
                                modifier = Modifier.fillMaxSize(),
                                isTalking = false,
                                actionName = "",
                                actionKey = 0,
                                azimuthDeg = 0f,
                                onModelAvailable = { sheruLoaded = it },
                                cameraDistance = 1.75f,
                                cameraTargetY = -0.06
                            )
                            if (!sheruLoaded) {
                                Text(
                                    text = "Sheru Bhai is getting ready...",
                                    color = Color.White,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                        PickControlsColumn(
                            modifier = Modifier
                                .weight(1.15f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                        )
                    }
                } else {
                    // Sheru waiting in the chosen arena, with the selected prize on stage behind him.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        BackgroundAuctionPrize(
                            item = selectedAuctionItem,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 18.dp, bottom = 14.dp)
                        )
                        Sheru3DView(
                            modifier = Modifier.fillMaxSize(),
                            isTalking = false,
                            actionName = "",
                            actionKey = 0,
                            azimuthDeg = 0f,
                            onModelAvailable = { sheruLoaded = it },
                            cameraDistance = 2.15f,
                            cameraTargetY = -0.08
                        )
                        if (!sheruLoaded) {
                            Text(
                                text = "Sheru Bhai is getting ready...",
                                color = Color.White,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                    PickControlsColumn(modifier = Modifier.fillMaxWidth())
                }
            } else {
                // Safe framing: each fighter only gets half the screen
                // width, and their arms swing wider than the model's
                // resting bounding box. The camera sits well back so
                // hands/paws never leave the screen or overlap the
                // other fighter while they bid.
                val stageDistance = if (isLandscape) 2.25f else 2.85f
                val stageTargetY = if (isLandscape) -0.05 else -0.08

                @Composable
                fun BattleStage(modifier: Modifier = Modifier) {
                    Box(modifier = modifier) {
                        // Glowing golden stage floor under both fighters.
                        StageFloorRing(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(if (isLandscape) 90.dp else 120.dp)
                        )

                        // Subtle dark gradient at the top and bottom so HUD
                        // text stays readable over bright arena art. It sits
                        // behind the 3D models, so they stay bright.
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Black.copy(alpha = 0.30f),
                                        0.20f to Color.Transparent,
                                        0.78f to Color.Transparent,
                                        1.0f to Color.Black.copy(alpha = 0.38f)
                                    )
                                )
                        )

                        // Prize pedestal in the center background behind both 3D models.
                        BackgroundAuctionPrize(
                            item = selectedAuctionItem,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = if (isLandscape) 26.dp else 52.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = if (isLandscape) 0.dp else 4.dp)
                        ) {
                            BidderVisualFrame(
                                name = "SHERU BHAI",
                                isBidding = phase == "battle" && sheruTalking,
                                bidText = currentBid,
                                accentColor = Color(0xFFFFD54F),
                                compact = isLandscape,
                                crown = true,
                                modifier = Modifier.weight(1f)
                            ) {
                                Sheru3DView(
                                    modifier = Modifier.fillMaxSize(),
                                    isTalking = sheruTalking,
                                    actionName = sheruActionName,
                                    actionKey = sheruActionKey,
                                    azimuthDeg = 0f,
                                    onModelAvailable = { sheruLoaded = it },
                                    loopAction = phase == "win",
                                    talkAnimName = sheruTalkAnim,
                                    cameraDistance = stageDistance,
                                    cameraTargetY = stageTargetY
                                )
                            }
                            BidderVisualFrame(
                                name = (selectedOpponent?.name ?: "Opponent").uppercase(),
                                isBidding = phase == "battle" && opponentTalking,
                                bidText = currentBid,
                                accentColor = Color(0xFFFFB74D),
                                compact = isLandscape,
                                modifier = Modifier.weight(1f)
                            ) {
                                key(opponentAsset) {
                                    Sheru3DView(
                                        modifier = Modifier.fillMaxSize(),
                                        isTalking = opponentTalking,
                                        actionName = opponentActionName,
                                        actionKey = opponentActionKey,
                                        azimuthDeg = 0f,
                                        onModelAvailable = { opponentLoaded = it },
                                        assetName = opponentAsset,
                                        loopAction = phase == "win",
                                        talkAnimName = opponentTalkAnim,
                                        idleAnimName = when (selectedOpponent?.name) {
                                            "Tiger" -> "Happy_Idle"
                                            "Bear" -> "Natural_Idle"
                                            else -> "Idle"
                                        },
                                        cameraDistance = stageDistance,
                                        cameraTargetY = stageTargetY
                                    )
                                }
                            }
                        }

                        // Golden VS badge between the two fighters during the battle.
                        if (phase == "battle" && !showVs) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(58.dp)
                                    .background(Color(0xFFFFD54F), CircleShape)
                                    .border(3.dp, Color(0xFFB8860B), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "VS",
                                    color = Color(0xFF4E342E),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        // VS badge in the middle during the 1.5s intro.
                        if (showVs) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .background(Color(0xFFE53935), RoundedCornerShape(24.dp))
                                    .padding(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "VS",
                                    color = Color.White,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Win overlay: money fall animation (bills + gold coins) & banner (portrait).
                        if (phase == "win") {
                            BoliMoneyRainWin()
                            if (!isLandscape) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 12.dp)
                                        .background(Color(0xFFFFD54F), RoundedCornerShape(20.dp))
                                        .padding(horizontal = 20.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "SHERU WINS!",
                                        color = Color(0xFF4E342E),
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                @Composable
                fun PauseResumeButton(modifier: Modifier = Modifier, compact: Boolean = false) {
                    Button(
                        onClick = { isPaused = !isPaused },
                        modifier = modifier,
                        shape = CircleShape,
                        contentPadding = PaddingValues(
                            horizontal = if (compact) 16.dp else 24.dp,
                            vertical = if (compact) 8.dp else 12.dp
                        ),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPaused) Color(0xFF43A047) else Color(0xFFFFD54F),
                            contentColor = if (isPaused) Color.White else Color(0xFF4E342E)
                        )
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = if (isPaused) "Resume" else "Pause",
                            modifier = Modifier.size(if (compact) 18.dp else 22.dp)
                        )
                        Spacer(modifier = Modifier.width(if (compact) 4.dp else 6.dp))
                        Text(
                            text = if (isPaused) "Resume" else "Pause",
                            fontSize = if (compact) 12.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }


                @Composable
                fun ShareVictoryButton(modifier: Modifier = Modifier) {
                    val shareScope = rememberCoroutineScope()
                    Button(
                        onClick = {
                            val text =
                                "Sheru Bhai just won the ${selectedAuctionItem.title} " +
                                        "for $finalBid dollars! 🦁👑 Can you beat him in Boli?"
                            shareScope.launch(Dispatchers.IO) {
                                val cardFile = buildVictoryCardFile(
                                    context,
                                    selectedAuctionItem.title,
                                    finalBid
                                )
                                withContext(Dispatchers.Main) {
                                    val intent = if (cardFile != null) {
                                        try {
                                            val uri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                cardFile
                                            )
                                            Intent(Intent.ACTION_SEND).apply {
                                                type = "image/png"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(Intent.EXTRA_TEXT, text)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                        } catch (_: Exception) {
                                            Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, text)
                                            }
                                        }
                                    } else {
                                        Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, text)
                                        }
                                    }
                                    try {
                                        context.startActivity(
                                            Intent.createChooser(intent, "Share Sheru's victory")
                                        )
                                    } catch (_: Exception) {
                                    }
                                }
                            }
                        },
                        modifier = modifier,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF43A047),
                            contentColor = Color.White
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_share),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Share victory",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                fun resetForPlayAgain() {
                    stopAllAudio()
                    isPaused = false
                    sheruTalking = false
                    opponentTalking = false
                    sheruTalkAnim = "Talking"
                    opponentTalkAnim = "Talking"
                    phase = "pick"
                    selectedOpponent = null
                    currentBid = ""
                    sheruActionName = ""
                    opponentActionName = ""
                    finalBid = ""
                    wonTrophies = emptyList()
                    mysteryBoxTapped = false
                    mysteryPrize = null
                    mysteryOpening = false
                    mysteryOverlayDismissed = false
                }

                if (isLandscape) {
                    // Landscape battle + win: big characters on the left, details & controls on the right side.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BattleStage(
                            modifier = Modifier
                                .weight(2.0f)
                                .fillMaxHeight()
                        )

                        Column(
                            modifier = Modifier
                                .weight(0.6f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(end = 12.dp, top = 4.dp, bottom = 10.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.Black.copy(alpha = 0.52f))
                                .border(
                                    1.dp,
                                    selectedArena.accent.copy(alpha = 0.35f),
                                    RoundedCornerShape(20.dp)
                                )
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (phase == "win") {
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFFFFD54F), RoundedCornerShape(16.dp))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "SHERU WINS!",
                                        color = Color(0xFF4E342E),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = "+1000 coins! ${selectedAuctionItem.title} is Sheru's!",
                                    color = Color(0xFFFFD54F),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                if (wonTrophies.isNotEmpty()) {
                                    Text(
                                        text = "🏆 New: " + wonTrophies.joinToString(", ") { it.title },
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                ShareVictoryButton(modifier = Modifier.fillMaxWidth())
                            } else if (currentBid.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Bid: $currentBid",
                                        color = Color(0xFFFFD54F),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (phase == "win") {
                                Button(
                                    onClick = { resetForPlayAgain() },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFFD54F),
                                        contentColor = Color(0xFF4E342E)
                                    )
                                ) {
                                    Text("Play Again", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                Button(
                                    onClick = { exitBoli() },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.Black.copy(alpha = 0.65f),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text("Back to Home", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            } else {
                                PauseResumeButton(compact = true)
                            }
                        }
                    }
                } else {
                    // Portrait battle + win: prize & characters on top, controls below.
                    BattleStage(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    if (phase == "win") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "+1000 coins! ${selectedAuctionItem.title} is Sheru's!",
                                color = Color(0xFFFFD54F),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (wonTrophies.isNotEmpty()) {
                                Text(
                                    text = "🏆 New: " + wonTrophies.joinToString(", ") { it.title },
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        ShareVictoryButton(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { resetForPlayAgain() },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFFD54F),
                                    contentColor = Color(0xFF4E342E)
                                )
                            ) {
                                Text("Play Again", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Button(
                                onClick = { exitBoli() },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Black.copy(alpha = 0.65f),
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Back to Home", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            PauseResumeButton()
                        }
                    }
                }
            }
        }

        // Mystery Box overlay: the box sits dead-centre on a blurred +
        // dimmed screen. Tapping outside does nothing while the box is
        // opening (so the animation can't be skipped); once the prize is
        // revealed, tapping outside or "Collect Prize!" closes it.
        if (showMysteryOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    // Always consumes taps (so nothing behind the overlay can
                    // be hit by accident); only dismisses once the prize is
                    // revealed — never mid-animation.
                    .clickable {
                        if (mysteryPrize != null) mysteryOverlayDismissed = true
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MysteryBoxPanel(
                        modifier = Modifier.fillMaxWidth(),
                        mysteryBoxTapped = mysteryBoxTapped,
                        mysteryPrize = mysteryPrize,
                        mysteryOpening = mysteryOpening,
                        isLandscape = isLandscape,
                        onBoxClick = { openMysteryBox() },
                        onPrizeCollected = { mysteryOverlayDismissed = true }
                    )
                }
            }
        }

        // Boli voice picker: listen to each voice first, then pick up to 3.
        // Only the picked voices play when Sheru bids.
        if (showVoicePicker) {
            Dialog(onDismissRequest = { stopVoicePreview(); showVoicePicker = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF241A14))
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = "🎙️ Pick Boli Voices",
                        color = Color(0xFFFFD54F),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Listen first (▶), then pick up to 3 — only those play in Boli. " +
                            "Pick none to use all voices.",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(BoliVoiceCatalog.forCharacter("Sheru"), key = { it.id }) { voice ->
                            BoliVoiceRow(
                                voice = voice,
                                isUnlocked = voice.id in voiceUnlockedIds,
                                isSelected = voice.id in voiceSelectedIds,
                                isPlaying = previewPlayingId == voice.id,
                                onPreview = { previewBoliVoice(voice) },
                                onToggleSelect = { toggleVoiceSelection(voice) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { stopVoicePreview(); showVoicePicker = false },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFD54F),
                            contentColor = Color(0xFF4E342E)
                        )
                    ) {
                        Text(
                            text = "Done — ${voiceSelectedIds.size}/3 picked",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun MysteryBoxPanel(
    modifier: Modifier = Modifier,
    mysteryBoxTapped: Boolean,
    mysteryPrize: MysteryPrize?,
    mysteryOpening: Boolean,
    isLandscape: Boolean,
    onBoxClick: () -> Unit,
    onPrizeCollected: (() -> Unit)? = null,
) {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(120)
        entered = true
    }

    val idlePulse = rememberInfiniteTransition(label = "big_mystery_idle")
    val idleBreath by idlePulse.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            tween(900, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "idle_breath"
    )
    val idleTilt by idlePulse.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            tween(650, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "idle_tilt"
    )
    val openingShake by idlePulse.animateFloat(
        initialValue = -11f,
        targetValue = 11f,
        animationSpec = infiniteRepeatable(
            tween(90, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "opening_shake"
    )
    val glowAlpha by idlePulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            tween(700, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    val enterScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.4f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "big_box_enter"
    )
    val openBurstScale by animateFloatAsState(
        targetValue = when {
            mysteryOpening -> 1.24f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "big_box_open"
    )
    val prizeScale by animateFloatAsState(
        targetValue = if (mysteryPrize != null) 1f else 0.55f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "prize_pop"
    )
    val prizeAlpha by animateFloatAsState(
        targetValue = if (mysteryPrize != null) 1f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "prize_alpha"
    )

    // Explosion burst when the box opens: gold particles fly
    // outward with a bright flash, then the prize pops in.
    val explosionAnim = remember { Animatable(0f) }
    val explosionParticles = remember {
        val rnd = Random(20261205L)
        val golds = listOf(
            Color(0xFFFFD54F), Color(0xFFFFF8E1),
            Color(0xFFFFB300), Color(0xFFFFE082)
        )
        List(26) { i ->
            val angleDeg = (i * 360f / 26f) + rnd.nextFloat() * 12f
            ExplosionParticle(
                angleRad = angleDeg * PI.toFloat() / 180f,
                distance = 0.55f + rnd.nextFloat() * 0.45f,
                sizePx = 5f + rnd.nextFloat() * 9f,
                color = golds[i % golds.size]
            )
        }
    }
    LaunchedEffect(mysteryOpening) {
        if (mysteryOpening) {
            explosionAnim.snapTo(0f)
            explosionAnim.animateTo(
                1f,
                tween(850, easing = FastOutSlowInEasing)
            )
        } else {
            explosionAnim.snapTo(0f)
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val prize = mysteryPrize
        if (prize == null) {
            Text(
                text = if (mysteryOpening) {
                    "✨ OPENING MYSTERY BOX..."
                } else {
                    "🎁 MYSTERY BOX — TAP TO OPEN!"
                },
                color = Color(0xFFFFD54F),
                fontSize = if (isLandscape) 13.sp else 15.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )

            val boxSize = if (isLandscape) 118.dp else 148.dp
            val currentScale = enterScale * openBurstScale *
                (if (!mysteryBoxTapped) idleBreath else 1f)
            val currentRot = when {
                mysteryOpening -> openingShake
                !mysteryBoxTapped -> idleTilt
                else -> 0f
            }

            Box(
                modifier = Modifier
                    .size(boxSize + 150.dp)
                    .clickable(enabled = !mysteryBoxTapped) { onBoxClick() },
                contentAlignment = Alignment.Center
            ) {
                // Expanding golden aura behind the big mystery box.
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                Color(0xFFFFD54F).copy(
                                    alpha = if (mysteryOpening) 0.78f else glowAlpha * 0.45f
                                ),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension * 0.5f
                        ),
                        radius = size.minDimension * 0.5f
                    )
                }

                Box(
                    modifier = Modifier
                        .size(boxSize)
                        .scale(currentScale)
                        .rotate(currentRot)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFFFE082), Color(0xFFFFB300))
                            )
                        )
                        .border(
                            width = 3.5.dp,
                            color = Color(0xFFFFF8E1),
                            shape = RoundedCornerShape(24.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_gift),
                            contentDescription = "Mystery box",
                            tint = Color(0xFF4E342E),
                            modifier = Modifier.size(
                                if (isLandscape) 52.dp else 64.dp
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF4E342E), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (mysteryOpening) "UNLOCKING..." else "TAP TO OPEN",
                                color = Color(0xFFFFD54F),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Explosion overlay: gold particles burst outward
                // from the box with a bright flash when it opens.
                if (explosionAnim.value > 0f) {
                    val burst = explosionAnim.value
                    val eased = 1f - (1f - burst) * (1f - burst)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val maxDist = size.minDimension * 0.48f
                        drawCircle(
                            color = Color(0xFFFFF8E1).copy(
                                alpha = (1f - burst) * 0.9f
                            ),
                            radius = size.minDimension * 0.28f * (0.5f + burst),
                            center = Offset(cx, cy)
                        )
                        explosionParticles.forEach { pt ->
                            val d = pt.distance * maxDist * eased
                            drawCircle(
                                color = pt.color.copy(alpha = 1f - burst),
                                radius = pt.sizePx * (1f - burst * 0.5f),
                                center = Offset(
                                    cx + cos(pt.angleRad) * d,
                                    cy + sin(pt.angleRad) * d
                                )
                            )
                        }
                    }
                }
            }
        } else {
            // Animated unlocked reward card (House, Car, or Bidding Item).
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(prizeScale)
                    .alpha(prizeAlpha)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .border(2.dp, prize.accentColor, RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(prize.accentColor, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = prize.badgeText,
                        color = Color(0xFF3E2723),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (prize.imageUrl != null) {
                        AsyncImage(
                            model = prize.imageUrl,
                            contentDescription = prize.title,
                            modifier = Modifier
                                .size(if (isLandscape) 60.dp else 72.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.35f)),
                            contentScale = ContentScale.Crop
                        )
                    } else if (prize.imageRes != null) {
                        Image(
                            painter = painterResource(prize.imageRes),
                            contentDescription = prize.title,
                            modifier = Modifier
                                .size(if (isLandscape) 60.dp else 72.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.35f)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            text = prize.emoji,
                            fontSize = 44.sp
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = prize.title,
                            color = Color.White,
                            fontSize = if (isLandscape) 14.sp else 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = prize.subtitle,
                            color = prize.accentColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Collect button (only in the centred overlay): closes
                // the overlay and returns to the win screen.
                if (onPrizeCollected != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onPrizeCollected,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFD54F),
                            contentColor = Color(0xFF4E342E)
                        )
                    ) {
                        Text(
                            text = "🎉 Collect Prize!",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
package com.talkingleo.app.ui

import android.content.Context
import android.content.Intent
import android.content.res.AssetFileDescriptor
import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
import androidx.annotation.RawRes
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talkingleo.app.R
import com.talkingleo.app.audio.SoundEffects
import com.talkingleo.app.audio.TtsManager
import com.talkingleo.app.lion.Sheru3DView
import kotlinx.coroutines.delay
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

private val SheruBoliVoices = listOf(
    R.raw.sheru_bhai_1,
    R.raw.sheru_bhai_2,
    R.raw.sheru_bhai_3,
    R.raw.sheru_bhai_4,
)

private val TigerBoliVoices = listOf(
    R.raw.tiger_voice_1,
    R.raw.tiger_voice_2,
    R.raw.tiger_voice_3,
)

/** One spoken bid in the battle. */
private data class BoliTurn(
    val speaker: String, // "sheru" or "opponent"
    val line: String,
    val pitch: Float,
    val bid: String,
)

/** Builds a fresh round of escalating random Millions, Billions, and Trillions. */
private fun generateBoliTurns(opponent: BoliOpponent): List<BoliTurn> {
    val t1 = "${(150..950).random()} Million"
    val s1 = "${(10..95).random()} Billion"
    val t2 = "${(120..920).random()} Billion"
    val s2 = "${(5..85).random()} Trillion"
    val t3 = "${(110..890).random()} Trillion"
    val s3 = "${(15..99).random()} Million Billion"
    val t4 = "${(250..999).random()} Trillion"
    val s4 = "${(100..999).random()} Billion Trillion"
    return listOf(
        BoliTurn("opponent", "$t1 dollars! I am the king!", opponent.pitch, t1),
        BoliTurn("sheru", "Sheru bids $s1 dollars!", 1.5f, s1),
        BoliTurn("opponent", "$t2 dollars! Nobody beats me!", opponent.pitch, t2),
        BoliTurn("sheru", "Sheru bids $s2 dollars!", 1.5f, s2),
        BoliTurn("opponent", "$t3 dollars! Take that!", opponent.pitch, t3),
        BoliTurn("sheru", "Sheru bids $s3 dollars!", 1.5f, s3),
        BoliTurn("opponent", "$t4... okay, Sheru wins...", opponent.pitch, t4),
        BoliTurn("sheru", "$s4 dollars! Sheru Bhai wins!", 1.5f, s4),
    )
}

/** Power multiplier from the power meter: 0–33 = x1, 34–66 = x2, 67–100 = x5. */
private fun powerMultiplier(power: Float): Int = when {
    power >= 67f -> 5
    power >= 34f -> 2
    else -> 1
}

/** One mystery-box prize on the win screen. */
private data class MysteryPrize(
    val kind: String, // "coins", "voice", "trophy"
    val displayText: String,
    val coins: Int = 0,
)

/** Extra Sheru lines the mystery box can make him say (via TTS). */
private val MysteryVoiceLines = listOf(
    "Sheru Bhai is the richest lion in the whole world!",
    "Billion trillion dollars, baby! Nobody beats Sheru!",
    "I am the king of the arena! Bow down!",
    "Sheru Bhai wins again! What a surprise!",
    "My gold, my rules! Ha ha ha!",
)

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
 * Visual overlay for one contestant panel: shows the top bid callout pill and
 * bottom name / bidding pill whenever [isBidding] is true (no outer border).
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
                    .align(Alignment.TopCenter)
                    .padding(top = if (compact) 4.dp else 12.dp)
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
 * Sheru wins with Salsa, money rain, and crowd cheering.
 */
@Composable
fun BoliScreen(
    onBack: () -> Unit,
    onWin: (Int) -> Unit,
    voiceVolume: Float = 1.0f,
    sfxVolume: Float = 1.0f,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val tts = remember { TtsManager(context) }
    val sfx = remember { SoundEffects() }
    var sheruVoicePlayer by remember { mutableStateOf<MediaPlayer?>(null) }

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

    fun exitBoli() {
        stopAllAudio()
        onBack()
    }

    BackHandler {
        if (showTrophyRoom) showTrophyRoom = false else exitBoli()
    }

    var phase by remember { mutableStateOf("pick") } // "pick", "battle", "win"
    var selectedArena by remember { mutableStateOf(BoliArena.ROYAL) }
    var selectedAuctionItem by remember { mutableStateOf(BoliAuctionItem.GOLD_STONE) }
    var selectedOpponent by remember { mutableStateOf<BoliOpponent?>(null) }
    var opponentAsset by remember { mutableStateOf("sheru.glb") }
    var battleKey by remember { mutableIntStateOf(0) }
    var showVs by remember { mutableStateOf(false) }
    var currentBid by remember { mutableStateOf("") }
    var currentLine by remember { mutableStateOf("") }
    var currentSpeaker by remember { mutableStateOf("") }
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
    // Tap-to-power: meter 0–100, filled by tapping POWER, drains slowly.
    var powerMeter by remember { mutableFloatStateOf(0f) }
    // Multiplier locked in at the moment Sheru wins (x1 / x2 / x5).
    var winMultiplier by remember { mutableIntStateOf(1) }
    // Final winning bid ("900 Billion Trillion") for the share text.
    var finalBid by remember { mutableStateOf("") }
    // Trophies newly won in this battle, shown on the win screen.
    var wonTrophies by remember { mutableStateOf<List<TrophyItem>>(emptyList()) }
    // Mystery box on the win screen: which box was picked + what it held.
    var mysteryPicked by remember { mutableStateOf<Int?>(null) }
    var mysteryPrize by remember { mutableStateOf<MysteryPrize?>(null) }
    // Trophy Room overlay, opened from the pick screen.
    var showTrophyRoom by remember { mutableStateOf(false) }

    fun startBattle(opponent: BoliOpponent) {
        selectedOpponent = opponent
        opponentAsset = resolveOpponentAsset(context, opponent.assetFile)
        isPaused = false
        sheruTalking = false
        opponentTalking = false
        sheruTalkAnim = "Talking"
        opponentTalkAnim = "Talking"
        sheruActionName = ""
        opponentActionName = ""
        currentBid = ""
        currentLine = ""
        currentSpeaker = ""
        powerMeter = 0f
        winMultiplier = 1
        finalBid = ""
        wonTrophies = emptyList()
        mysteryPicked = null
        mysteryPrize = null
        phase = "battle"
        battleKey++
    }

    /** Opens one of the 3 mystery boxes on the win screen and applies the prize. */
    fun pickMysteryBox(index: Int) {
        if (mysteryPicked != null) return
        mysteryPicked = index
        val roll = Random.nextInt(100)
        when {
            roll < 50 -> {
                val coins = listOf(500, 1000, 2500).random()
                onWin(coins)
                mysteryPrize = MysteryPrize("coins", "🪙 +$coins coins!", coins)
            }
            roll < 75 -> {
                val line = MysteryVoiceLines.random()
                try { tts.speak(line, 1.5f) } catch (_: Exception) { }
                mysteryPrize = MysteryPrize("voice", "🎤 Sheru says: \"$line\"")
            }
            else -> {
                val trophy = TrophyRoomRepository.awardRandomRareOrLegendary(context)
                if (trophy != null) {
                    mysteryPrize = MysteryPrize(
                        "trophy",
                        "🏆 ${trophy.title} (${trophy.rarity.label}) — added to your Trophy Room!"
                    )
                } else {
                    onWin(1000)
                    mysteryPrize = MysteryPrize(
                        "coins",
                        "🪙 +1000 coins! (Trophy Room complete!)"
                    )
                }
            }
        }
    }

    // Scripted battle with shuffled Sheru & Tiger voice clips, random
    // Millions/Billions/Trillions bids, soft crowd ambience, and win celebration.
    LaunchedEffect(battleKey) {
        if (battleKey == 0) return@LaunchedEffect
        val opponent = selectedOpponent ?: return@LaunchedEffect
        val turns = generateBoliTurns(opponent)
        val shuffledSheruVoices = SheruBoliVoices.shuffled()
        val shuffledTigerVoices = TigerBoliVoices.shuffled()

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
            val sheruTalkAnims = listOf("Talking", "Argue", "Talk")
            val opponentTalkAnims = if (opponent.name == "Tiger") {
                listOf("Talking", "Standing_Arguing")
            } else {
                listOf("Talking", "Argue", "Talk")
            }
            var sheruBidIdx = 0
            var opponentBidIdx = 0
            var i = 0
            while (i < turns.size) {
                while (isPaused) delay(200)
                val turn = turns[i]
                currentBid = turn.bid
                currentLine = turn.line
                currentSpeaker = turn.speaker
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
                    val dur = if (opponent.name == "Tiger") {
                        val voiceRes = shuffledTigerVoices[opponentBidIdx % shuffledTigerVoices.size]
                        playVoiceClip(voiceRes)
                    } else {
                        0L
                    }
                    if (dur > 0L) {
                        pauseAwareDelay((dur + 450L).coerceAtLeast(1800L))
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
            // Sheru wins: Salsa dance, Sad_Idle for Tiger, money rain + cheering!
            sfx.stopCrowdAmbience()
            phase = "win"
            currentLine = "${turns.last().bid} dollars! Sheru Bhai wins!"
            currentSpeaker = "sheru"
            finalBid = turns.last().bid
            // Power multiplier from the meter at the moment of winning,
            // applied on top of the base 1000 coins.
            winMultiplier = powerMultiplier(powerMeter)
            val coinsWon = 1000 * winMultiplier
            sheruActionName = "Salsa"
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
            onWin(coinsWon)
        } catch (_: Exception) {
            stopAllAudio()
            sheruTalking = false
            opponentTalking = false
            phase = "pick"
        }
    }

    // Power meter slowly drains during the battle while the player is not tapping.
    LaunchedEffect(phase) {
        while (phase == "battle") {
            delay(100)
            if (!isPaused) {
                powerMeter = (powerMeter - 1f).coerceAtLeast(0f)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Dynamic arena background (Royal, Mars, Jupiter, Futuristic, Diamond Vault).
        BoliArenaBackground(selectedArena)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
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
            // during the battle.
            if (phase == "battle" && currentBid.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.62f))
                        .border(
                            1.5.dp,
                            Color(0xFFFFD54F).copy(alpha = 0.8f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "👑 BILLION TRILLION",
                        color = Color(0xFFFFD54F),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = currentBid,
                        color = Color(0xFFFFD54F),
                        fontSize = 20.sp,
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

                        // Luxury auction item selector (24K Gold Stone default).
                        Text(
                            text = "Bidding Item",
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
                                val isSelected = item == selectedAuctionItem
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (isSelected) item.accent else Color.Black.copy(alpha = 0.62f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) Color.White else item.accent.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { selectedAuctionItem = item }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        color = if (isSelected) Color(0xFF3E2723) else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Trophy Room: how many of the 20 trophies Sheru has won.
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { showTrophyRoom = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFD54F),
                                contentColor = Color(0xFF4E342E)
                            )
                        ) {
                            Text(
                                text = "🏆 Trophy Room (${TrophyRoomRepository.ownedCount(context)}/${AllTrophies.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1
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
                val stageDistance = if (isLandscape) 1.68f else 2.10f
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
                                .padding(horizontal = 6.dp, vertical = if (isLandscape) 0.dp else 4.dp)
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
                fun SpokenBidBanner(modifier: Modifier = Modifier) {
                    if (currentLine.isNotBlank()) {
                        val speakerLabel = if (currentSpeaker == "sheru") {
                            "SHERU"
                        } else {
                            (selectedOpponent?.name ?: "OPPONENT").uppercase()
                        }
                        val borderTint = if (currentSpeaker == "sheru") {
                            Color(0xFFFFD54F)
                        } else {
                            Color(0xFFFFB74D)
                        }
                        Row(
                            modifier = modifier
                                .background(Color.Black.copy(alpha = 0.68f), RoundedCornerShape(16.dp))
                                .border(1.5.dp, borderTint.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(borderTint, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = speakerLabel,
                                    color = Color(0xFF4E342E),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = currentLine,
                                color = Color.White,
                                fontSize = if (isLandscape) 13.sp else 14.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                @Composable
                fun PauseResumeButton(modifier: Modifier = Modifier) {
                    Button(
                        onClick = { isPaused = !isPaused },
                        modifier = modifier,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPaused) Color(0xFF43A047) else Color(0xFFFFD54F),
                            contentColor = if (isPaused) Color.White else Color(0xFF4E342E)
                        )
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = if (isPaused) "Resume" else "Pause",
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isPaused) "Resume" else "Pause",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                @Composable
                fun PowerUpPanel(modifier: Modifier = Modifier) {
                    val mult = powerMultiplier(powerMeter)
                    Column(
                        modifier = modifier,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "⚡ POWER",
                                color = Color(0xFFFFD54F),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .border(
                                        1.dp,
                                        Color(0xFFFFD54F).copy(alpha = 0.6f),
                                        RoundedCornerShape(7.dp)
                                    )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((powerMeter / 100f).coerceIn(0f, 1f))
                                        .fillMaxHeight()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color(0xFFFFD54F),
                                                    Color(0xFFFF8F00)
                                                )
                                            ),
                                            RoundedCornerShape(7.dp)
                                        )
                                )
                            }
                            Text(
                                text = "x$mult",
                                color = Color(0xFFFFD54F),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = {
                                powerMeter = (powerMeter + 8f).coerceAtMost(100f)
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFD54F),
                                contentColor = Color(0xFF4E342E)
                            )
                        ) {
                            Text(
                                text = "⚡ TAP TO POWER UP!",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                @Composable
                fun MysteryBoxPanel(modifier: Modifier = Modifier) {
                    Column(
                        modifier = modifier,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "🎁 MYSTERY BOX — pick one!",
                            color = Color(0xFFFFD54F),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (i in 0..2) {
                                val picked = mysteryPicked == i
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (mysteryPicked == null || picked) Color(0xFFFFD54F)
                                            else Color.Black.copy(alpha = 0.5f)
                                        )
                                        .border(
                                            2.dp,
                                            Color(0xFFB8860B),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable(enabled = mysteryPicked == null) {
                                            pickMysteryBox(i)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (picked) "🎉" else "🎁",
                                        fontSize = 30.sp
                                    )
                                }
                                if (i < 2) Spacer(modifier = Modifier.width(10.dp))
                            }
                        }
                        if (mysteryPrize != null) {
                            Text(
                                text = mysteryPrize!!.displayText,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                @Composable
                fun ShareVictoryButton(modifier: Modifier = Modifier) {
                    Button(
                        onClick = {
                            val text =
                                "Sheru Bhai just won the ${selectedAuctionItem.title} " +
                                    "for $finalBid dollars! 🦁👑 Can you beat him in Boli?"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            try {
                                context.startActivity(
                                    Intent.createChooser(intent, "Share Sheru's victory")
                                )
                            } catch (_: Exception) {
                            }
                        },
                        modifier = modifier,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF43A047),
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "📣 Share victory",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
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
                    currentLine = ""
                    currentSpeaker = ""
                    sheruActionName = ""
                    opponentActionName = ""
                    powerMeter = 0f
                    winMultiplier = 1
                    finalBid = ""
                    wonTrophies = emptyList()
                    mysteryPicked = null
                    mysteryPrize = null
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
                                .weight(1.65f)
                                .fillMaxHeight()
                        )

                        Column(
                            modifier = Modifier
                                .weight(0.95f)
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
                                .padding(12.dp),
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
                                if (winMultiplier > 1) {
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFFFFD54F), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "⚡ POWER x$winMultiplier!",
                                            color = Color(0xFF4E342E),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Text(
                                    text = "+${1000 * winMultiplier} coins! ${selectedAuctionItem.title} is Sheru's!",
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
                                MysteryBoxPanel(modifier = Modifier.fillMaxWidth())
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

                            if (phase == "battle") {
                                PowerUpPanel(modifier = Modifier.fillMaxWidth())
                            }

                            SpokenBidBanner(modifier = Modifier.fillMaxWidth())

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
                                PauseResumeButton()
                            }
                        }
                    }
                } else {
                    // Portrait battle + win: prize & characters on top, spoken line & controls below.
                    BattleStage(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    SpokenBidBanner(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    )

                    if (phase == "win") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (winMultiplier > 1) {
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFFFFD54F), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "⚡ POWER x$winMultiplier!",
                                        color = Color(0xFF4E342E),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                            }
                            Text(
                                text = "+${1000 * winMultiplier} coins! ${selectedAuctionItem.title} is Sheru's!",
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
                        MysteryBoxPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        )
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
                        PowerUpPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                        )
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

        // Trophy Room overlay, opened from the pick screen.
        if (showTrophyRoom) {
            TrophyRoomScreen(onBack = { showTrophyRoom = false })
        }
    }
}

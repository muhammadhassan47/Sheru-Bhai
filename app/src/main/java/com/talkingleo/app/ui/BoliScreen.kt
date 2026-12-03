package com.talkingleo.app.ui

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
import androidx.annotation.RawRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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

/** One bidding opponent. [assetFile] is the .glb in assets; until the real
 *  file arrives the battle uses sheru.glb as a stand-in. */
private data class BoliOpponent(
    val name: String,
    val assetFile: String,
    val tagline: String,
    val pitch: Float,
)

private val BoliOpponents = listOf(
    BoliOpponent("Tiger", "tiger.glb", "The striped king!", 0.85f),
    BoliOpponent("Bear", "bear.glb", "Big and strong!", 0.75f),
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
 * Visual overlay for one contestant panel: shows a glowing spotlight beam,
 * active border, animated bid callout, and highlighted name pill whenever
 * [isBidding] is true.
 */
@Composable
private fun BidderVisualFrame(
    name: String,
    isBidding: Boolean,
    bidText: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val pulse = rememberInfiniteTransition(label = "bidder_$name")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow"
    )

    Box(
        modifier = modifier
            .padding(horizontal = 3.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(18.dp))
            .then(
                if (isBidding) {
                    Modifier.border(2.5.dp, accentColor, RoundedCornerShape(18.dp))
                } else {
                    Modifier
                }
            )
    ) {
        if (isBidding) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                accentColor.copy(alpha = glowAlpha),
                                accentColor.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        content()

        if (isBidding) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .background(accentColor, RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = Color(0xFF4E342E),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (bidText.isNotBlank()) bidText.uppercase() else "BIDDING!",
                    color = Color(0xFF4E342E),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
                .background(
                    if (isBidding) accentColor else Color.Black.copy(alpha = 0.58f),
                    RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isBidding) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(Color(0xFFD50000), CircleShape)
                )
            }
            Text(
                text = if (isBidding) "$name • BIDDING" else name,
                color = if (isBidding) Color(0xFF4E342E) else Color.White,
                fontSize = 12.sp,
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

    BackHandler { exitBoli() }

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
        phase = "battle"
        battleKey++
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
        BoliArenaBackground(selectedArena)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar: back button, current arena switcher pill, and current bid.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { exitBoli() },
                    modifier = Modifier
                        .size(46.dp)
                        .background(Color(0xFFFFD54F), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to home",
                        tint = Color(0xFF4E342E),
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.58f))
                        .border(1.dp, selectedArena.accent.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        .clickable {
                            val all = BoliArena.entries
                            selectedArena = all[(selectedArena.ordinal + 1) % all.size]
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${selectedArena.title} ↻",
                        color = selectedArena.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (currentBid.isNotBlank() && phase != "pick") {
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

            if (phase == "pick") {
                @Composable
                fun PickControlsColumn(modifier: Modifier = Modifier) {
                    Column(modifier = modifier) {
                        // 5 Arenas selector.
                        Text(
                            text = "Choose Arena (5 Worlds)",
                            color = Color.White.copy(alpha = 0.9f),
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

                        Spacer(modifier = Modifier.height(8.dp))

                        // Luxury auction item selector (24K Gold Stone default).
                        Text(
                            text = "Bidding Item",
                            color = Color.White.copy(alpha = 0.9f),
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

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Choose your opponent!",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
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
                                            shape = RoundedCornerShape(18.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color.Black.copy(alpha = 0.72f),
                                                contentColor = Color.White
                                            )
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = opponent.name,
                                                    fontSize = 17.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = opponent.tagline,
                                                    fontSize = 12.sp,
                                                    color = Color.White.copy(alpha = 0.75f),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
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
                                .weight(0.9f)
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
                                onModelAvailable = { sheruLoaded = it }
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
                                .weight(1.2f)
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
                            onModelAvailable = { sheruLoaded = it }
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
                // Battle + win: prize sits in the background stage behind Sheru & opponent.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    // Prize pedestal in the center background behind both 3D models.
                    BackgroundAuctionPrize(
                        item = selectedAuctionItem,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 52.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        BidderVisualFrame(
                            name = "SHERU",
                            isBidding = phase == "battle" && sheruTalking,
                            bidText = currentBid,
                            accentColor = Color(0xFFFFD54F),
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
                                talkAnimName = sheruTalkAnim
                            )
                        }
                        BidderVisualFrame(
                            name = (selectedOpponent?.name ?: "Opponent").uppercase(),
                            isBidding = phase == "battle" && opponentTalking,
                            bidText = currentBid,
                            accentColor = Color(0xFFFFB74D),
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
                                    talkAnimName = opponentTalkAnim
                                )
                            }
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

                    // Win overlay: money fall animation (bills + gold coins) & banner.
                    if (phase == "win") {
                        BoliMoneyRainWin()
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

                // Spoken bid line highlighted with who is speaking.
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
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
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (phase == "win") {
                    Text(
                        text = "+1000 coins! ${selectedAuctionItem.title} is Sheru's!",
                        color = Color(0xFFFFD54F),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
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
                            },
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
                    // Bottom-center Pause / Play button during active bidding.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = { isPaused = !isPaused },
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
                }
            }
        }
    }
}

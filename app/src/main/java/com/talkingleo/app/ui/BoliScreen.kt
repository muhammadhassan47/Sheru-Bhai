package com.talkingleo.app.ui

import android.content.Context
import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
 *  file arrives the battle uses sheru.glb as a stand-in, so the screen
 *  already works and the real model drops straight in later. */
private data class BoliOpponent(
    val name: String,
    val assetFile: String,
    val tagline: String,
    val pitch: Float
)

private val BoliOpponents = listOf(
    BoliOpponent("Tiger", "tiger.glb", "The striped king!", 0.85f),
    BoliOpponent("Bear", "bear.glb", "Big and strong!", 0.75f)
)

/** One spoken bid in the battle. */
private data class BoliTurn(
    val speaker: String, // "sheru" or "opponent"
    val line: String,
    val pitch: Float,
    val bid: String
)

private fun boliTurns(opponent: BoliOpponent): List<BoliTurn> = listOf(
    BoliTurn("opponent", "One billion dollars! I am the king!", opponent.pitch, "1 Billion"),
    // Sheru's line is his own recorded voice (res/raw/sheru_bid.mp3), so
    // the banner shows the bid he is making.
    BoliTurn("sheru", "Sheru bids 10 Billion dollars!", 1.5f, "10 Billion"),
    BoliTurn("opponent", "Twenty billion! Nobody beats me!", opponent.pitch, "20 Billion"),
    BoliTurn("sheru", "Sheru bids 100 Billion dollars!", 1.5f, "100 Billion"),
    BoliTurn("opponent", "One trillion dollars! Take that!", opponent.pitch, "1 Trillion"),
    BoliTurn("sheru", "Sheru bids 100 Trillion dollars!", 1.5f, "100 Trillion"),
    BoliTurn("opponent", "Five hundred trillion... okay, you win...", opponent.pitch, "500 Trillion"),
    BoliTurn("sheru", "Billion trillion dollars! Sheru Bhai wins!", 1.5f, "Billion Trillion")
)

/** Returns the opponent's .glb when it is in assets, else sheru.glb as a
 *  stand-in so the battle works before the real model arrives. */
private fun resolveOpponentAsset(context: Context, file: String): String {
    return try {
        context.assets.open(file).close()
        file
    } catch (_: Exception) {
        "sheru.glb"
    }
}

/** Simple falling confetti for the win moment. */
@Composable
private fun BoliConfetti() {
    val pieces = remember {
        List(48) {
            Triple(
                Random.nextFloat(),
                Random.nextFloat(),
                listOf(
                    Color(0xFFFFD54F), Color(0xFFE53935), Color(0xFF43A047),
                    Color(0xFF1E88E5), Color(0xFF8E24AA), Color.White
                ).random()
            )
        }
    }
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(2600, easing = LinearEasing),
        label = "confetti"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        pieces.forEach { (xFrac, yFrac, color) ->
            val x = xFrac * size.width
            val y = ((yFrac + progress * 1.4f) % 1.2f - 0.1f) * size.height
            drawCircle(color = color, radius = 9f, center = androidx.compose.ui.geometry.Offset(x, y))
        }
    }
}

/**
 * The Boli (bidding) battle game.
 *
 * Flow: pick an opponent (Tiger or Bear) -> Sheru and the opponent
 * opponent stand side by side in the golden arena and trade spoken bids one
 * after another -> Sheru always outbids and wins, dances, and earns coins.
 * Sheru speaks with his own recorded voice (res/raw/sheru_bid.mp3); the
 * opponent answers with TTS. Each opponent's real .glb drops into assets
 * under its file name (tiger.glb, bear.glb, panda.glb, gazelle.glb).
 */
@Composable
fun BoliScreen(
    onBack: () -> Unit,
    onWin: (Int) -> Unit
) {
    val context = LocalContext.current
    val tts = remember { TtsManager(context) }
    val sfx = remember { SoundEffects() }
    // Sheru's own recorded bidding voice (res/raw/sheru_bid.mp3, ~6s).
    // A fresh MediaPlayer is made for every play and released when it
    // finishes, so there is no stale-player state to crash on.
    var sheruVoicePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
            sfx.release()
            try { sheruVoicePlayer?.release() } catch (_: Exception) { }
            sheruVoicePlayer = null
        }
    }

    // Plays Sheru's recorded voice clip once. Returns its length in ms
    // (the known clip is ~5.8s) so the battle driver can wait for it.
    fun playSheruVoice(): Long {
        return try {
            try { sheruVoicePlayer?.release() } catch (_: Exception) { }
            val player = MediaPlayer()
            val afd = context.resources.openRawResourceFd(R.raw.sheru_bid)
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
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
            val dur = player.duration.toLong().coerceAtLeast(1000L)
            player.start()
            sheruVoicePlayer = player
            dur
        } catch (_: Exception) {
            0L
        }
    }

    // Stops every sound this screen is making (TTS + Sheru's voice).
    fun stopAllAudio() {
        try { tts.stop() } catch (_: Exception) { }
        try {
            sheruVoicePlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) { }
        sheruVoicePlayer = null
    }

    // Leaves the arena and goes back to the main page (never exits the
    // app). Used by the in-app back button and the system back button.
    fun exitBoli() {
        stopAllAudio()
        onBack()
    }

    // The phone's back button (or swipe) goes back to the main page,
    // not out of the app.
    BackHandler { exitBoli() }

    var phase by remember { mutableStateOf("pick") } // "pick", "battle", "win"
    var selectedOpponent by remember { mutableStateOf<BoliOpponent?>(null) }
    var opponentAsset by remember { mutableStateOf("sheru.glb") }
    var battleKey by remember { mutableIntStateOf(0) }
    var showVs by remember { mutableStateOf(false) }
    var currentBid by remember { mutableStateOf("") }
    var currentLine by remember { mutableStateOf("") }
    var currentSpeaker by remember { mutableStateOf("") }
    var sheruTalking by remember { mutableStateOf(false) }
    var opponentTalking by remember { mutableStateOf(false) }
    var sheruActionName by remember { mutableStateOf("") }
    var sheruActionKey by remember { mutableIntStateOf(0) }
    var opponentActionName by remember { mutableStateOf("") }
    var opponentActionKey by remember { mutableIntStateOf(0) }
    var sheruLoaded by remember { mutableStateOf(false) }
    var opponentLoaded by remember { mutableStateOf(false) }
    // Pause/play for the battle: while paused the bid sequence freezes
    // and every sound stops; resuming replays the current turn.
    var isPaused by remember { mutableStateOf(false) }

    fun startBattle(opponent: BoliOpponent) {
        selectedOpponent = opponent
        opponentAsset = resolveOpponentAsset(context, opponent.assetFile)
        sheruActionName = ""
        opponentActionName = ""
        currentBid = ""
        currentLine = ""
        phase = "battle"
        battleKey++
    }

    // The scripted voice battle: Sheru and the opponent trade bids, then
    // Sheru wins. Runs once per battleKey. Sheru speaks with his recorded
    // voice clip; the opponent answers with TTS. Pause-aware: while
    // paused the sequence freezes and all sound stops; resuming replays
    // the turn that was interrupted, so no bid is ever half-heard.
    LaunchedEffect(battleKey) {
        if (battleKey == 0) return@LaunchedEffect
        val opponent = selectedOpponent ?: return@LaunchedEffect
        val turns = boliTurns(opponent)
        // Waits out [ms], but if the user pauses, stops all sound and
        // waits for resume. Returns false when paused, so the caller can
        // replay the turn that was cut short.
        suspend fun pauseAwareDelay(ms: Long): Boolean {
            var remaining = ms
            while (remaining > 0) {
                if (isPaused) {
                    stopAllAudio()
                    sheruTalking = false
                    opponentTalking = false
                    while (isPaused) delay(200)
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
            if (!pauseAwareDelay(1500)) {
                // Paused during the VS intro: just wait, then carry on.
                while (isPaused) delay(200)
            }
            showVs = false
            var i = 0
            while (i < turns.size) {
                while (isPaused) delay(200)
                val turn = turns[i]
                currentBid = turn.bid
                currentLine = turn.line
                currentSpeaker = turn.speaker
                val completed = if (turn.speaker == "sheru") {
                    sheruTalking = true
                    opponentTalking = false
                    // Sheru's own voice clip (~5.8s), then a short beat.
                    val dur = playSheruVoice()
                    pauseAwareDelay((dur + 500L).coerceAtLeast(2000L))
                } else {
                    opponentTalking = true
                    sheruTalking = false
                    try { tts.speak(turn.line, turn.pitch) } catch (_: Exception) { }
                    val words = turn.line.trim().split("\\s+".toRegex()).size.coerceAtLeast(1)
                    pauseAwareDelay(1400L + words * 550L)
                }
                sheruTalking = false
                opponentTalking = false
                if (!completed) continue // replay this turn from the top
                if (!pauseAwareDelay(500)) continue // paused in the gap: replay
                i++
            }
            // Sheru wins: dance, his voice clip, fanfare, coins.
            phase = "win"
            currentLine = "Billion trillion dollars! Sheru Bhai wins!"
            currentSpeaker = "sheru"
            sheruActionName = "Dance"
            sheruActionKey++
            playSheruVoice()
            try { sfx.playTaDa() } catch (_: Exception) { }
            onWin(1000)
        } catch (_: Exception) {
            // A failed battle must never crash the app: just show the
            // picker again so the user can try another round.
            stopAllAudio()
            sheruTalking = false
            opponentTalking = false
            phase = "pick"
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Arena background with a cheering crowd.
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top bar: back button on the left, current bid on the right.
            // The back button is a gold circle (easy to see and tap) and
            // sits below the status bar, not flush against the top edge.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { exitBoli() },
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color(0xFFFFD54F), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = "Back to home",
                        tint = Color(0xFF4E342E),
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (currentBid.isNotBlank() && phase != "pick") {
                    Box(
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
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
                // Sheru waiting in the arena, opponent picker below.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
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
                Text(
                    text = "Choose your opponent!",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                // Opponent cards, 2 x 2.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.Black.copy(alpha = 0.65f),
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
                Spacer(modifier = Modifier.height(14.dp))
            } else {
                // Battle + win: Sheru (left) vs opponent (right), side by side.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    // "BOLI BATTLE" as a big golden backdrop at the top of
                    // the arena — large, bold, and faint so the
                    // characters stay the stars of the show.
                    Text(
                        text = "BOLI BATTLE",
                        color = Color(0xFFFFD54F).copy(alpha = 0.25f),
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 16.dp)
                    )
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f)) {
                            Sheru3DView(
                                modifier = Modifier.fillMaxSize(),
                                isTalking = sheruTalking,
                                actionName = sheruActionName,
                                actionKey = sheruActionKey,
                                azimuthDeg = 0f,
                                onModelAvailable = { sheruLoaded = it }
                            )
                            Text(
                                text = "SHERU",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            // The view is only rebuilt when the opponent
                            // file itself changes — NOT on every battle, so
                            // the 3D engine is never torn down and rebuilt
                            // mid-game (that churn is what crashed the app).
                            key(opponentAsset) {
                                Sheru3DView(
                                    modifier = Modifier.fillMaxSize(),
                                    isTalking = opponentTalking,
                                    actionName = opponentActionName,
                                    actionKey = opponentActionKey,
                                    azimuthDeg = 0f,
                                    onModelAvailable = { opponentLoaded = it },
                                    assetName = opponentAsset
                                )
                            }
                            Text(
                                text = (selectedOpponent?.name ?: "Opponent").uppercase(),
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    // VS badge in the middle.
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
                    // Pause / play, big and in the centre of the arena:
                    // freezes the bid battle (and all sound) mid-round;
                    // resuming replays the turn that was cut. Hidden
                    // while the VS badge is showing.
                    if (phase == "battle" && !showVs) {
                        IconButton(
                            onClick = { isPaused = !isPaused },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(68.dp)
                                .background(
                                    if (isPaused) Color(0xFF43A047) else Color(0xFFFFD54F),
                                    CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = if (isPaused) "Play" else "Pause",
                                tint = if (isPaused) Color.White else Color(0xFF4E342E),
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    if (phase == "win") {
                        BoliConfetti()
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

                // The spoken line, so the user can follow the bids.
                if (currentLine.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = currentLine,
                            color = Color.White,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (phase == "win") {
                    Text(
                        text = "+1000 coins! Billion trillion dollars!",
                        color = Color(0xFFFFD54F),
                        fontSize = 16.sp,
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
                    Spacer(modifier = Modifier.height(14.dp))
                } else {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (currentSpeaker == "sheru") "Sheru is bidding..." else if (currentSpeaker == "opponent") "${selectedOpponent?.name ?: "Opponent"} is bidding..." else "Get ready...",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }
}

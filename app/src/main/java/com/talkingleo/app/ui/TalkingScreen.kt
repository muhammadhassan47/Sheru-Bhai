package com.talkingleo.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.talkingleo.app.R
import com.talkingleo.app.audio.SoundEffects
import com.talkingleo.app.audio.TtsManager
import com.talkingleo.app.audio.VoiceRecorder
import com.talkingleo.app.lion.Sheru3DView
import com.talkingleo.app.lion.drawCashBill
import com.talkingleo.app.lion.drawSheruBhai
import java.time.LocalDate
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Reaction { HEAD, BELLY, PAW, TAIL, GENERIC, NONE }

private val QuickPhrases = listOf(
    "Billion trillion dollars!",
    "Paisa hi paisa!",
    "Sheru Bhai is here!",
    "I am the boss!",
    "Chai peelo, tension mat lo!"
)

private val SheruJokes = listOf(
    "Why did the lion bring a ladder to the party? He heard the drinks were on the house — and Sheru Bhai likes to be on top!",
    "I told my wallet a joke. Now it is empty — just like after I buy a supercar!",
    "Why do I never get lost? Because wherever Sheru Bhai goes, that place becomes the destination!",
    "My gold chain is so heavy, even my shadow needs a rest!",
    "I asked the bank for a loan. The bank asked ME for a loan!",
    "Why did the chicken cross the road? To get away from my roar, beta!",
    "I do not chase money. Money chases me — it just cannot keep up!",
    "My barber asked what style I want. I said: billionaire."
)

/** One falling cash bill: x across the screen, phase down the screen. */
private data class Bill(val x: Float, val phase: Float, val rot: Float, val speed: Float)

private data class HomeAction(val label: String, val icon: ImageVector, val onClick: () -> Unit)

@Composable
fun TalkingScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("talking_leo", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var lionName by remember { mutableStateOf(prefs.getString("leo_name", "Sheru Bhai") ?: "Sheru Bhai") }
    var typedText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Tap Sheru Bhai, or press the mic and talk to him!") }
    var isTalking by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var roaring by remember { mutableStateOf(false) }
    var reaction by remember { mutableStateOf(Reaction.NONE) }
    var reactionKey by remember { mutableIntStateOf(0) }
    var coins by remember { mutableIntStateOf(prefs.getInt("sheru_coins", 100)) }
    var totalXp by remember { mutableIntStateOf(prefs.getInt("sheru_xp", 0)) }
    var sleeping by remember { mutableStateOf(false) }
    var raining by remember { mutableStateOf(false) }
    var rainTick by remember { mutableIntStateOf(0) }
    var eating by remember { mutableStateOf(false) }
    var bites by remember { mutableIntStateOf(0) }
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }
    var lastDaily by remember { mutableStateOf(prefs.getString("sheru_daily", "") ?: "") }
    var lastJoke by remember { mutableIntStateOf(-1) }
    // 3D lion: switches on automatically once a sheru.glb file is in
    // app/src/main/assets. Until then the 2D drawing is shown.
    val has3DModel = remember {
        try {
            context.assets.open("sheru.glb").close()
            true
        } catch (_: Exception) {
            false
        }
    }
    var model3DLoaded by remember { mutableStateOf(false) }
    var actionName by remember { mutableStateOf("") }
    var actionKey by remember { mutableIntStateOf(0) }
    // Camera orbit for the 3D lion: drag left/right to spin him around.
    var azimuthDeg by remember { mutableStateOf(0f) }
    var showRotateHint by remember { mutableStateOf(false) }
    var danceKey by remember { mutableIntStateOf(0) }

    val ttsManager = remember {
        TtsManager(context).also { it.onSpeakingChanged = { speaking -> isTalking = speaking } }
    }
    val voiceRecorder = remember {
        VoiceRecorder(context).also { it.onPlayingChanged = { playing -> isTalking = playing } }
    }
    val soundEffects = remember { SoundEffects() }

    DisposableEffect(Unit) {
        onDispose {
            ttsManager.shutdown()
            voiceRecorder.release()
            soundEffects.release()
        }
    }

    val level = totalXp / 100 + 1
    val xpProgress = (totalXp % 100) / 100f

    fun saveCoins() = prefs.edit().putInt("sheru_coins", coins).apply()
    fun saveXp() = prefs.edit().putInt("sheru_xp", totalXp).apply()

    fun addXp(amount: Int) {
        val oldLevel = totalXp / 100 + 1
        totalXp += amount
        saveXp()
        val newLevel = totalXp / 100 + 1
        if (newLevel > oldLevel) {
            soundEffects.playTaDa()
            status = "Level up! Sheru Bhai is now level $newLevel!"
        }
    }

    // A poke reaction lasts just under a second, then Sheru Bhai relaxes.
    LaunchedEffect(reactionKey) {
        if (reaction != Reaction.NONE) {
            delay(900)
            reaction = Reaction.NONE
        }
    }

    // Falling bills while it rains money.
    LaunchedEffect(raining) {
        while (raining) {
            delay(50)
            rainTick++
        }
    }

    // A snore every few seconds while he sleeps.
    LaunchedEffect(sleeping) {
        while (sleeping) {
            delay(3500)
            if (sleeping) soundEffects.playSnore()
        }
    }

    // Show the "drag to spin him" hint once the 3D lion appears.
    LaunchedEffect(model3DLoaded) {
        if (model3DLoaded) showRotateHint = true
    }

    // Dance: spin Sheru Bhai a full 360 degrees.
    LaunchedEffect(danceKey) {
        if (danceKey == 0) return@LaunchedEffect
        val start = azimuthDeg
        animate(start, start + 360f, animationSpec = tween(1600, easing = LinearEasing)) { value, _ ->
            azimuthDeg = value
        }
    }

    // Mouth opens and closes while Sheru Bhai talks.
    val mouthTransition = rememberInfiniteTransition(label = "mouth")
    val mouthAnim by mouthTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(130), repeatMode = RepeatMode.Reverse),
        label = "mouthAnim"
    )
    val mouthOpen = when {
        roaring -> 1f
        isTalking -> mouthAnim
        else -> 0f
    }

    // Little squash-and-stretch animations for each poke.
    val springSpec = spring<Float>(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow)
    val headTilt by animateFloatAsState(if (reaction == Reaction.HEAD) 10f else 0f, springSpec, label = "headTilt")
    val bellyScale by animateFloatAsState(if (reaction == Reaction.BELLY) 1.08f else 1f, springSpec, label = "bellyScale")
    val pawWave by animateFloatAsState(if (reaction == Reaction.PAW) -35f else 0f, springSpec, label = "pawWave")
    val tailSwish by animateFloatAsState(if (reaction == Reaction.TAIL) 25f else 0f, springSpec, label = "tailSwish")
    val bounce by animateFloatAsState(if (reaction == Reaction.GENERIC) 1f else 0f, springSpec, label = "bounce")

    // Gentle pulsing "Zzz" while he sleeps.
    val zzzTransition = rememberInfiniteTransition(label = "zzz")
    val zzzAlpha by zzzTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(900), repeatMode = RepeatMode.Reverse),
        label = "zzzAlpha"
    )

    val bills = remember {
        List(14) {
            Bill(
                x = Random.nextFloat() * 0.9f + 0.05f,
                phase = Random.nextFloat(),
                rot = (-30..30).random().toFloat(),
                speed = 0.02f + Random.nextFloat() * 0.02f
            )
        }
    }

    fun say(text: String, pitch: Float = 1.5f, rate: Float = 0.95f) {
        if (!ttsManager.isReady) {
            status = "Sheru Bhai's voice is still warming up — try again in a second."
            return
        }
        ttsManager.speak(text, pitch, rate)
    }

    fun onLionTapped(zone: Reaction) {
        reaction = zone
        reactionKey++
        when (zone) {
            Reaction.HEAD -> {
                status = "$lionName giggles!"
                soundEffects.playGiggle()
                say("Hee hee! Careful, beta, don't mess the hair!", pitch = 1.6f)
            }
            Reaction.BELLY -> {
                status = "$lionName laughs!"
                soundEffects.playGiggle()
                say("Ha ha ha! Sheru Bhai is laughing!", pitch = 1.6f)
            }
            Reaction.PAW -> {
                status = "$lionName gives you a high five!"
                soundEffects.playPop()
                actionName = "Wave"
                actionKey++
                say("High five, beta! Sheru Bhai likes you!", pitch = 1.5f)
            }
            Reaction.TAIL -> {
                status = "$lionName swishes his tail!"
                soundEffects.playPop()
                say("Oye! My tail is not a toy!", pitch = 1.5f)
            }
            Reaction.GENERIC -> {
                status = "$lionName is happy to see you!"
                soundEffects.playPop()
                actionName = "Wave"
                actionKey++
                say("Hehe! Sheru Bhai is here!", pitch = 1.6f)
            }
            Reaction.NONE -> Unit
        }
    }

    fun beginRecording() {
        ttsManager.stop()
        voiceRecorder.stopPlayback()
        if (voiceRecorder.startRecording()) {
            isRecording = true
            status = "Listening… tap the mic again to stop."
        } else {
            status = "Could not start the microphone. Try again."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            beginRecording()
        } else {
            status = "Sheru Bhai needs the microphone so he can repeat you. You can allow it in Settings."
        }
    }

    fun onMicClick() {
        if (isRecording) {
            isRecording = false
            if (voiceRecorder.stopRecording()) {
                status = "$lionName repeats you!"
                voiceRecorder.playBackFunny()
            } else {
                status = "Hmm, nothing was recorded. Try again."
            }
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            beginRecording()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun sayTypedText() {
        val text = typedText.trim()
        if (text.isEmpty()) return
        status = "$lionName says: \"$text\""
        say(text, pitch = 1.5f)
        typedText = ""
    }

    fun roar() {
        roaring = true
        status = "$lionName ROARS!"
        soundEffects.playRoar()
        actionName = "Roar"
        actionKey++
        addXp(10)
        scope.launch {
            delay(1200)
            roaring = false
        }
    }

    fun feed() {
        if (eating) return
        eating = true
        bites = 0
        status = "Sheru Bhai eats a burger! Yum!"
        say("Yum yum! Very tasty, beta!", pitch = 1.5f)
        addXp(10)
        scope.launch {
            repeat(3) {
                delay(500)
                bites++
                soundEffects.playMunch()
            }
            delay(400)
            eating = false
            bites = 0
        }
    }

    fun moneyRain() {
        if (raining) return
        raining = true
        rainTick = 0
        soundEffects.playCashRain()
        actionName = "Dance"
        actionKey++
        coins += 50
        saveCoins()
        addXp(15)
        status = "Billion trillion dollars! Paisa hi paisa!"
        say("Billion trillion dollars! Paisa hi paisa!", pitch = 1.3f)
        scope.launch {
            delay(2200)
            raining = false
        }
    }

    fun dance() {
        soundEffects.playTaDa()
        addXp(10)
        status = "Sheru Bhai dances! Billion trillion moves!"
        say("Watch my moves, beta! Sheru Bhai can dance!", pitch = 1.5f)
        danceKey++
    }

    fun tellJoke() {
        var idx = Random.nextInt(SheruJokes.size)
        if (SheruJokes.size > 1) {
            while (idx == lastJoke) idx = Random.nextInt(SheruJokes.size)
        }
        lastJoke = idx
        val joke = SheruJokes[idx]
        status = joke
        say(joke, pitch = 1.5f)
        addXp(5)
    }

    fun claimDaily() {
        val today = LocalDate.now().toString()
        if (lastDaily == today) {
            status = "Daily reward already claimed, beta! Come back tomorrow."
            soundEffects.playPop()
            return
        }
        lastDaily = today
        prefs.edit().putString("sheru_daily", today).apply()
        coins += 100
        saveCoins()
        soundEffects.playSuccess()
        addXp(10)
        status = "Daily reward! +100 coins, beta! Sheru Bhai loves you!"
    }

    fun toggleSleep() {
        sleeping = !sleeping
        if (sleeping) {
            ttsManager.stop()
            status = "Sheru Bhai is sleeping… tap him to wake him up."
            soundEffects.playSnore()
        } else {
            status = "Sheru Bhai woke up! Fresh and rich!"
            soundEffects.playPop()
        }
    }

    val actions = listOf(
        HomeAction("Food", Icons.Filled.Restaurant, ::feed),
        HomeAction("Money", Icons.Filled.AttachMoney, ::moneyRain),
        HomeAction("Roar", Icons.Filled.Campaign, ::roar),
        HomeAction("Dance", Icons.Filled.MusicNote, ::dance),
        HomeAction("Joke", Icons.Filled.EmojiEmotions, ::tellJoke),
        HomeAction(if (sleeping) "Wake" else "Sleep", Icons.Filled.Bedtime, ::toggleSleep)
    )

    // Full-screen mansion: the 3D lion (or the 2D drawing) fills the whole
    // screen, and every control floats on top of him.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    // Same geometry as the drawing in the Canvas below,
                    // but in pixels so taps land on the right body part
                    // on any screen shape.
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val lionSize = min(w, h) * 0.80f
                    val cx = w / 2f
                    val cy = h * 0.52f
                    fun d(px: Float, py: Float): Float {
                        val dx = offset.x - px
                        val dy = offset.y - py
                        return sqrt(dx * dx + dy * dy)
                    }
                    val inLion = offset.x in (cx - 0.32f * lionSize)..(cx + 0.42f * lionSize) &&
                        offset.y in (cy - 0.52f * lionSize)..(cy + 0.50f * lionSize)
                    if (!inLion) return@detectTapGestures
                    if (sleeping) {
                        toggleSleep()
                        return@detectTapGestures
                    }
                    if (model3DLoaded) {
                        // A 3D model has no per-part tap zones: any tap
                        // on him is a happy wave.
                        onLionTapped(Reaction.GENERIC)
                        return@detectTapGestures
                    }
                    val zone = when {
                        d(cx, cy - 0.28f * lionSize) < 0.24f * lionSize -> Reaction.HEAD
                        d(cx, cy + 0.05f * lionSize) < 0.20f * lionSize -> Reaction.BELLY
                        d(cx - 0.17f * lionSize, cy + 0.16f * lionSize) < 0.09f * lionSize ||
                            d(cx + 0.17f * lionSize, cy + 0.16f * lionSize) < 0.09f * lionSize -> Reaction.PAW
                        d(cx + 0.33f * lionSize, cy + 0.02f * lionSize) < 0.11f * lionSize -> Reaction.TAIL
                        else -> Reaction.GENERIC
                    }
                    onLionTapped(zone)
                }
            }
            .pointerInput(Unit) {
                // Drag left or right to spin Sheru Bhai around and see
                // him from every side.
                detectHorizontalDragGestures(
                    onDragStart = { showRotateHint = false },
                    onHorizontalDrag = { _, dragAmount ->
                        azimuthDeg = (azimuthDeg + dragAmount * 0.5f).mod(360f)
                    }
                )
            }
    ) {
        // The mansion itself, full screen behind the lion.
        Image(
            painter = painterResource(id = R.drawable.mansion_bg),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Sheru Bhai, big in the middle of the mansion.
        if (!model3DLoaded) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val lionSize = min(size.width, size.height) * 0.80f
                drawSheruBhai(
                    center = Offset(size.width / 2f, size.height * 0.52f),
                    size = lionSize,
                    mouthOpen = mouthOpen,
                    headTiltDeg = headTilt,
                    bellyScale = bellyScale,
                    pawWaveDeg = pawWave,
                    tailSwishDeg = tailSwish,
                    bounce = bounce,
                    armsUp = if (raining) 1f else 0f,
                    eating = if (eating) (bites / 3f) else 0f
                )
            }
        }
        // The 3D lion, when his .glb file is in the app — transparent,
        // so the mansion stays visible behind him.
        if (has3DModel) {
            Sheru3DView(
                modifier = Modifier.fillMaxSize(),
                isTalking = isTalking,
                actionName = actionName,
                actionKey = actionKey,
                azimuthDeg = azimuthDeg,
                onModelAvailable = { model3DLoaded = it }
            )
        }

        // Money rain + sleep dim, over the lion, under the controls.
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (raining) {
                bills.forEach { bill ->
                    val y = ((bill.phase + rainTick * bill.speed) % 1.2f) - 0.1f
                    drawCashBill(
                        Offset(bill.x * size.width, y * size.height),
                        size.width * 0.15f,
                        bill.rot
                    )
                }
            }
            if (sleeping) {
                drawRect(Color(0xFF0D1B3E).copy(alpha = 0.45f))
            }
        }

        // Dark scrim at the top so the level, name and coins read over
        // the bright mansion.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(170.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent)
                    )
                )
        )

        // Top bar + speech bubble + spin hint, floating on the mansion.
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(Color(0xFFFFD54F), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Lv $level",
                        color = Color(0xFF4E342E),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Talking $lionName",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    LinearProgressIndicator(
                        progress = { xpProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = Color(0xFFFFD54F),
                        trackColor = Color.White.copy(alpha = 0.4f)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(Color(0xFFFFD54F), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4E342E))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("$coins", fontWeight = FontWeight.Bold, color = Color.White)
                }
                if (model3DLoaded) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFFFD54F), RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("3D", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4E342E))
                    }
                }
                IconButton(onClick = {
                    renameText = lionName
                    showRename = true
                }) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = "Rename Sheru Bhai",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Speech bubble with what Sheru Bhai just said or did.
            if (status.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .background(Color.White.copy(alpha = 0.95f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = status,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (showRotateHint) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Drag left or right to spin Sheru around",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (sleeping) {
            Text(
                text = "Zzz",
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 120.dp, end = 16.dp)
                    .alpha(zzzAlpha),
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        // Dark scrim at the bottom so the buttons read over the floor.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f))
                    )
                )
        )

        // Controls floating on the mansion: action bar, mic, type-to-say,
        // and one-tap lines.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Action bar: Food, Money, Roar, Dance, Joke, Sleep.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(28.dp))
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                actions.forEach { action ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = action.onClick,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = action.label,
                                modifier = Modifier.size(26.dp),
                                tint = Color(0xFFFFD54F)
                            )
                        }
                        Text(
                            text = action.label,
                            fontSize = 10.sp,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Daily reward: +100 coins, once a day.
            OutlinedButton(
                onClick = ::claimDaily,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color(0xFFFFD54F),
                    containerColor = Color.Black.copy(alpha = 0.45f)
                )
            ) {
                Icon(
                    Icons.Filled.CardGiftcard,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (lastDaily == LocalDate.now().toString()) "Daily reward claimed" else "Claim daily reward +100",
                    fontSize = 12.sp,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Microphone (talk-back): tap, talk, tap again — he repeats you.
            Button(
                onClick = ::onMicClick,
                modifier = Modifier.size(76.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRecording) Color(0xFFE53935) else Color(0xFFFFD54F),
                    contentColor = Color(0xFF4E342E)
                )
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = if (isRecording) "Stop recording" else "Talk to Sheru Bhai",
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Type something for Sheru Bhai to read out loud.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = typedText,
                    onValueChange = { typedText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Type something for Sheru Bhai to say…") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { sayTypedText() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.92f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.92f),
                        focusedTextColor = Color(0xFF212121),
                        unfocusedTextColor = Color(0xFF212121)
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = ::sayTypedText) {
                    Icon(
                        Icons.Filled.Send,
                        contentDescription = "Sheru Bhai, say it!",
                        tint = Color(0xFFFFD54F)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // One-tap Sheru Bhai lines.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickPhrases.forEach { phrase ->
                    OutlinedButton(
                        onClick = {
                            status = "$lionName says: \"$phrase\""
                            say(phrase, pitch = 1.5f)
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White,
                            containerColor = Color.Black.copy(alpha = 0.45f)
                        )
                    ) {
                        Text(phrase)
                    }
                }
            }

            // Credit for the 3D model — its CC-BY licence requires it.
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "3D model: Ali Haider Kzm · CC-BY",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }

    // Rename dialog.
    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Name your lion") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    placeholder = { Text("Sheru Bhai") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = renameText.trim().ifEmpty { "Sheru Bhai" }
                    lionName = name
                    prefs.edit().putString("leo_name", name).apply()
                    status = "Meet $name!"
                    showRename = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

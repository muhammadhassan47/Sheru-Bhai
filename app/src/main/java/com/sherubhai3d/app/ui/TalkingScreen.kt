package com.sherubhai3d.app.ui

import android.content.Context
import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Villa
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sherubhai3d.app.R
import com.sherubhai3d.app.audio.SoundEffects
import com.sherubhai3d.app.audio.TtsManager
import com.sherubhai3d.app.lion.Sheru3DView
import com.sherubhai3d.app.lion.drawCashBill
import java.time.LocalDate
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Reaction { HEAD, BELLY, PAW, TAIL, GENERIC, NONE }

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

/** Bottom navigation tabs: Home is the lion, Cars and Houses are the
 * galleries, Dances is the emote page where Sheru performs dances,
 * Videos is Sheru's video hub (streaming comes later via Firebase). */
private val NavItems = listOf(
    HomeAction("Home", Icons.Filled.Home) {},
    HomeAction("Cars", Icons.Filled.DirectionsCar) {},
    HomeAction("Houses", Icons.Filled.Villa) {},
    HomeAction("Dances", Icons.Filled.MusicNote) {},
    HomeAction("Videos", Icons.Filled.PlayArrow) {}
)

/** Top-right billionaire fortune pill: shows Sheru's huge dollar text and
 * opens an editor/randomizer dialog when tapped. */
@Composable
private fun FortunePill(
    text: String,
    isLandscape: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .widthIn(max = if (isLandscape) 420.dp else 265.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black.copy(alpha = 0.56f))
            .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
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
        Text(
            text = text,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Icon(
            imageVector = Icons.Filled.Edit,
            contentDescription = "Edit fortune text",
            tint = Color(0xFFFFD54F),
            modifier = Modifier.size(13.dp)
        )
    }
}

/** Bottom navigation bar styled in Sheru's yellow theme. */
@Composable
private fun SheruBottomNav(
    currentTab: String,
    onNavClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFFFFD54F), RoundedCornerShape(28.dp))
            .border(1.5.dp, Color(0xFF4E342E).copy(alpha = 0.22f), RoundedCornerShape(28.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavItems.forEach { item ->
            val isSelected = item.label == currentTab
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .then(
                        if (isSelected) {
                            Modifier.background(Color(0xFF4E342E).copy(alpha = 0.14f))
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onNavClick(item.label) }
                    .padding(vertical = 4.dp)
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    modifier = Modifier.size(24.dp),
                    tint = if (isSelected) Color(0xFF4E342E) else Color(0xFF4E342E).copy(alpha = 0.62f)
                )
                Text(
                    text = item.label,
                    fontSize = 10.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (isSelected) Color(0xFF4E342E) else Color(0xFF4E342E).copy(alpha = 0.65f)
                )
            }
        }
    }
}

@Composable
fun TalkingScreen() {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val prefs = remember { context.getSharedPreferences("talking_leo", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var lionName by remember { mutableStateOf(prefs.getString("leo_name", "Sheru Bhai") ?: "Sheru Bhai") }
    var typedText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Tap Sheru Bhai to see his reactions!") }
    var isTalking by remember { mutableStateOf(false) }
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
    var voiceVolume by remember { mutableFloatStateOf(prefs.getFloat("sheru_voice_vol", 1.0f).coerceIn(0f, 1f)) }
    var sfxVolume by remember { mutableFloatStateOf(prefs.getFloat("sheru_sfx_vol", 1.0f).coerceIn(0f, 1f)) }
    var selectedMansionId by remember {
        mutableStateOf(prefs.getString("sheru_mansion_id", "classic") ?: "classic")
    }
    var fortuneText by remember {
        mutableStateOf(prefs.getString("sheru_fortune_text", DEFAULT_FORTUNE_TEXT) ?: DEFAULT_FORTUNE_TEXT)
    }
    var randomFortuneEnabled by remember {
        mutableStateOf(prefs.getBoolean("sheru_random_fortune", false))
    }
    var showFortuneDialog by remember { mutableStateOf(false) }
    var fortuneDraft by remember { mutableStateOf(fortuneText) }
    // Which screen is showing: Home (the lion), Cars, Houses, Dances, Settings.
    var currentTab by remember { mutableStateOf("Home") }
    // Hardware volume keys unmute the video — MainActivity needs to know
    // when the Videos tab is showing.
    LaunchedEffect(currentTab) {
        VideoVolumeBus.videosTabActive = currentTab == "Videos"
    }
    var lastNonSettingsTab by remember { mutableStateOf("Home") }
    var galleryBanner by remember { mutableStateOf("") }
    // 3D lion: shows once a sheru.glb file is in app/src/main/assets.
    // There is no 2D cartoon fallback anymore — the user does not want
    // to see the cartoon lion at all.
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
    var manualTalking by remember { mutableStateOf(false) }
    var homeTalkAnim by remember { mutableStateOf("Talking") }
    var nextTapIsDance by remember { mutableStateOf(false) }
    // Boli battle game.
    var showBoli by remember { mutableStateOf(false) }
    // Trophy Room overlay, opened from the Home screen.
    var showTrophyRoom by remember { mutableStateOf(false) }
    // Shop overlay, opened from the Home screen.
    var showShop by remember { mutableStateOf(false) }
    // Boli Voices list overlay, opened from the Home screen.
    var showBoliVoices by remember { mutableStateOf(false) }
    // More Voices (Bear & Tiger) list overlay, opened from Home.
    var showMoreVoices by remember { mutableStateOf(false) }
    // More Characters (Tiger & Bear tabs) overlay, opened from Home.
    var showMoreCharacters by remember { mutableStateOf(false) }
    // Opponent chosen with Select on More Characters: Boli starts
    // straight into that battle.
    var boliInitialOpponent by remember { mutableStateOf<String?>(null) }
    // Rate Us: button shows when due (first time, then every other day
    // after "Later") and never again once the user goes to rate.
    var rateUsDue by remember { mutableStateOf(RateUsRepository.isPromptDue(context)) }
    var showRateUsDialog by remember { mutableStateOf(false) }
    // Daily Mystery Box popup (once a day).
    var showDailyMysteryBox by remember { mutableStateOf(false) }
    // Daily Lucky Spinner popup + Home button state.
    var showDailySpinner by remember { mutableStateOf(false) }
    var autoSpinnerPrompted by remember { mutableStateOf(false) }
    var spinnerAvailableToday by remember {
        mutableStateOf(DailySpinnerRepository.canSpinToday(context))
    }
    var unlockRefreshKey by remember { mutableIntStateOf(0) }
    // New users: hold the daily auto-popups until they have spent some time
    // in the app or a day has passed since first launch (DailyPopupGate).
    remember { DailyPopupGate.recordLaunch(context) }
    // Camera orbit for the 3D lion: drag left/right to spin him around.
    var azimuthDeg by remember { mutableStateOf(0f) }
    var danceKey by remember { mutableIntStateOf(0) }

    val ttsManager = remember {
        TtsManager(context).also { it.onSpeakingChanged = { speaking -> isTalking = speaking } }
    }
    val soundEffects = remember { SoundEffects() }
    val sheruHomeVoices = remember {
        listOf(
            R.raw.sheru_bhai_1,
            R.raw.sheru_bhai_2,
            R.raw.sheru_bhai_3,
            R.raw.sheru_bhai_4,
            R.raw.sheru_bhai
        )
    }
    val sheruHomeTalkAnims = remember { listOf("Talking", "Talk", "Argue") }
    var lastSheruVoiceRes by remember { mutableIntStateOf(0) }
    var sheruVoicePlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    LaunchedEffect(voiceVolume) {
        ttsManager.volume = voiceVolume
        val v = voiceVolume.coerceIn(0f, 1f)
        try { sheruVoicePlayer?.setVolume(v, v) } catch (_: Exception) { }
    }
    LaunchedEffect(sfxVolume) {
        soundEffects.sfxVolume = sfxVolume
    }
    LaunchedEffect(randomFortuneEnabled) {
        if (!randomFortuneEnabled) return@LaunchedEffect
        while (randomFortuneEnabled) {
            delay(5000L)
            val next = RandomFortunePresets.filter { it != fortuneText }.ifEmpty { RandomFortunePresets }.random()
            fortuneText = next
            prefs.edit().putString("sheru_fortune_text", next).apply()
        }
    }
    // Track total time in the app so the daily popups unlock for new users
    // after they have spent some time here (see DailyPopupGate).
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            DailyPopupGate.addTimeSpent(context, 30_000L)
        }
    }
    LaunchedEffect(currentTab, showBoli, showTrophyRoom, showShop, showBoliVoices, showMoreVoices, showMoreCharacters) {
        if (currentTab == "Home" && !showBoli && !showTrophyRoom && !showShop && !showBoliVoices && !showMoreVoices && !showMoreCharacters && !autoSpinnerPrompted) {
            delay(650L)
            // New users do not get the daily popups straight away: hold them
            // until they have spent some time in the app or a day has passed
            // since first launch. Re-check while they stay on Home.
            while (!DailyPopupGate.popupsUnlocked(context)) {
                delay(30_000L)
            }
            autoSpinnerPrompted = true
            if (DailySpinnerRepository.canSpinToday(context)) {
                spinnerAvailableToday = true
                showDailySpinner = true
            } else if (DailyMysteryBoxRepository.canOpenToday(context)) {
                showDailyMysteryBox = true
            }
        }
    }

    fun updateVoiceVolume(v: Float) {
        val clamped = v.coerceIn(0f, 1f)
        voiceVolume = clamped
        prefs.edit().putFloat("sheru_voice_vol", clamped).apply()
    }

    fun updateSfxVolume(v: Float) {
        val clamped = v.coerceIn(0f, 1f)
        sfxVolume = clamped
        prefs.edit().putFloat("sheru_sfx_vol", clamped).apply()
    }

    fun selectMansion(id: String) {
        selectedMansionId = id
        prefs.edit().putString("sheru_mansion_id", id).apply()
    }

    fun updateFortuneText(text: String) {
        val clean = text.trim().ifEmpty { DEFAULT_FORTUNE_TEXT }
        fortuneText = clean
        prefs.edit().putString("sheru_fortune_text", clean).apply()
    }

    fun randomizeFortuneNow() {
        val next = RandomFortunePresets.filter { it != fortuneText }.ifEmpty { RandomFortunePresets }.random()
        updateFortuneText(next)
    }

    fun toggleRandomFortune(enabled: Boolean) {
        randomFortuneEnabled = enabled
        prefs.edit().putBoolean("sheru_random_fortune", enabled).apply()
    }

    fun stopSheruVoice() {
        try {
            sheruVoicePlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) { }
        sheruVoicePlayer = null
    }

    fun playSheruVoice() {
        var afd: android.content.res.AssetFileDescriptor? = null
        try {
            stopSheruVoice()
            val choices = sheruHomeVoices.filter { it != lastSheruVoiceRes }.ifEmpty { sheruHomeVoices }
            val resId = choices.random()
            lastSheruVoiceRes = resId
            homeTalkAnim = sheruHomeTalkAnims.random()
            val player = MediaPlayer()
            afd = context.resources.openRawResourceFd(resId)
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            afd = null
            val v = voiceVolume.coerceIn(0f, 1f)
            player.setOnCompletionListener {
                try { player.release() } catch (_: Exception) { }
                if (sheruVoicePlayer === player) {
                    sheruVoicePlayer = null
                    manualTalking = false
                }
            }
            player.setOnErrorListener { _, _, _ ->
                try { player.release() } catch (_: Exception) { }
                if (sheruVoicePlayer === player) {
                    sheruVoicePlayer = null
                    manualTalking = false
                }
                true
            }
            player.prepare()
            player.setVolume(v, v)
            player.start()
            sheruVoicePlayer = player
        } catch (_: Exception) {
            manualTalking = false
        } finally {
            try { afd?.close() } catch (_: Exception) { }
        }
    }

    // The user's own recorded Sheru voice (sheru_bhai_5.mp3): plays when
    // Sheru is tapped or when he waves. Pure audio — it does not touch
    // manualTalking, so the Wave action still shows instead of being
    // overridden by a talking animation.
    fun playSheruBhai5() {
        var afd: android.content.res.AssetFileDescriptor? = null
        try {
            stopSheruVoice()
            val resId = R.raw.sheru_bhai_5
            lastSheruVoiceRes = resId
            val player = MediaPlayer()
            afd = context.resources.openRawResourceFd(resId)
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            afd = null
            val v = voiceVolume.coerceIn(0f, 1f)
            player.setOnCompletionListener {
                try { player.release() } catch (_: Exception) { }
                if (sheruVoicePlayer === player) {
                    sheruVoicePlayer = null
                }
            }
            player.setOnErrorListener { _, _, _ ->
                try { player.release() } catch (_: Exception) { }
                if (sheruVoicePlayer === player) {
                    sheruVoicePlayer = null
                }
                true
            }
            player.prepare()
            player.setVolume(v, v)
            player.start()
            sheruVoicePlayer = player
        } catch (_: Exception) {
        } finally {
            try { afd?.close() } catch (_: Exception) { }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            ttsManager.shutdown()
            soundEffects.release()
            stopSheruVoice()
        }
    }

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
                playSheruBhai5()
            }
            Reaction.BELLY -> {
                status = "$lionName laughs!"
                soundEffects.playGiggle()
                playSheruBhai5()
            }
            Reaction.PAW -> {
                status = "$lionName gives you a high five!"
                soundEffects.playPop()
                actionName = "Wave"
                actionKey++
                playSheruBhai5()
            }
            Reaction.TAIL -> {
                status = "$lionName swishes his tail!"
                soundEffects.playPop()
                playSheruBhai5()
            }
            Reaction.GENERIC -> {
                actionName = "Wave"
                actionKey++
            }
            Reaction.NONE -> Unit
        }
    }

    fun triggerWave() {
        manualTalking = false
        stopSheruVoice()
        soundEffects.stopDanceSound()
        playSheruBhai5()
        actionName = "Wave"
        actionKey++
    }

    fun triggerDance() {
        manualTalking = false
        stopSheruVoice()
        soundEffects.playRandomDanceSound()
        actionName = "Dance"
        actionKey++
    }

    fun toggleTalkingAnim() {
        manualTalking = !manualTalking
        soundEffects.stopDanceSound()
        // Sheru speaks a random voice clip whenever Start Talking is tapped.
        if (manualTalking) playSheruVoice() else stopSheruVoice()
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

    // Bottom navigation & Settings navigation.
    fun onNavClick(label: String) {
        if (label != "Home") {
            manualTalking = false
            stopSheruVoice()
            soundEffects.stopDanceSound()
        }
        if (label != "Settings") {
            lastNonSettingsTab = label
            galleryBanner = ""
        }
        currentTab = label
    }

    BackHandler(enabled = currentTab != "Home" && !showBoli) {
        currentTab = if (currentTab == "Settings") lastNonSettingsTab else "Home"
    }

    // System back closes an open overlay (Shop, Boli Voices, More
    // Voices, Trophy Room) and returns to Home, instead of exiting.
    BackHandler(enabled = showShop || showBoliVoices || showMoreVoices || showMoreCharacters || showTrophyRoom) {
        when {
            showShop -> {
                showShop = false
                unlockRefreshKey++
            }
            showBoliVoices -> showBoliVoices = false
            showMoreVoices -> showMoreVoices = false
            showMoreCharacters -> showMoreCharacters = false
            showTrophyRoom -> showTrophyRoom = false
        }
    }

    val boliOpen by rememberUpdatedState(showBoli)

    // Full-screen mansion: the 3D lion fills the whole
    // screen, and every control floats on top of him.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (boliOpen) return@detectTapGestures
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val lionSize = min(w, h) * 0.78f
                    val cx = w / 2f
                    val cy = h * 0.45f
                    fun d(px: Float, py: Float): Float {
                        val dx = offset.x - px
                        val dy = offset.y - py
                        return sqrt(dx * dx + dy * dy)
                    }
                    val inLion = offset.x in (cx - 0.35f * lionSize)..(cx + 0.35f * lionSize) &&
                        offset.y in (cy - 0.50f * lionSize)..(cy + 0.50f * lionSize)
                    if (!inLion) return@detectTapGestures
                    if (sleeping) {
                        toggleSleep()
                        return@detectTapGestures
                    }
                    if (model3DLoaded) {
                        if (nextTapIsDance) {
                            triggerDance()
                        } else {
                            triggerWave()
                        }
                        nextTapIsDance = !nextTapIsDance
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
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmount ->
                        if (boliOpen) return@detectHorizontalDragGestures
                        azimuthDeg = (azimuthDeg + dragAmount * 0.5f).mod(360f)
                    }
                )
            }
    ) {
        // The chosen mansion itself, full screen behind the lion.
        val activeMansion = HomeMansionBackgrounds.find { it.id == selectedMansionId }
            ?: HomeMansionBackgrounds.first()
        Image(
            painter = painterResource(id = activeMansion.imageRes),
            contentDescription = activeMansion.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // The 3D lion, transparent so the mansion stays visible behind him.
        if (has3DModel) {
            Sheru3DView(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isLandscape) Modifier.padding(end = 180.dp) else Modifier
                    ),
                isTalking = isTalking || manualTalking,
                actionName = actionName,
                actionKey = actionKey,
                azimuthDeg = azimuthDeg,
                onModelAvailable = { model3DLoaded = it },
                talkAnimName = homeTalkAnim,
                cameraDistance = if (isLandscape) 2.25f else 2.35f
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

        // Dark scrim at the top so the top bar reads over the bright mansion.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(140.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent)
                    )
                )
        )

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
                .height(if (isLandscape) 120.dp else 260.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f))
                    )
                )
        )

        if (!showBoli) {
        if (isLandscape) {
            // Responsive landscape Home: action panel on the right, compact bottom nav centered.
            val ownedTrophyCount = remember(unlockRefreshKey) {
                TrophyRoomRepository.ownedCount(context)
            }
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(top = 48.dp, bottom = 64.dp, end = 14.dp)
                    .widthIn(max = 260.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Trophy Room and Shop share the top row in landscape:
                // the old floating pills sat on top of the Wave/Talk row
                // on the short landscape screen.
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { showTrophyRoom = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Black.copy(alpha = 0.56f),
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "🏆 Trophy Room ($ownedTrophyCount/${AllTrophies.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { showShop = true },
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFD54F),
                            contentColor = Color(0xFF4E342E)
                        ),
                        border = BorderStroke(1.dp, Color.White)
                    ) {
                        Text("🛍️ Shop", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = ::triggerWave,
                        shape = RoundedCornerShape(22.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.55f),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WavingHand,
                            contentDescription = "Wave",
                            modifier = Modifier.size(16.dp),
                            tint = Color(0xFFFFD54F)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Wave", fontSize = 12.sp, maxLines = 1)
                    }

                    Button(
                        onClick = ::toggleTalkingAnim,
                        shape = RoundedCornerShape(22.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (manualTalking) Color(0xFFE53935) else Color(0xFFFFD54F),
                            contentColor = if (manualTalking) Color.White else Color(0xFF4E342E)
                        )
                    ) {
                        Icon(
                            imageVector = if (manualTalking) Icons.Filled.Stop else Icons.Filled.RecordVoiceOver,
                            contentDescription = if (manualTalking) "Stop Talking" else "Start Talking",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (manualTalking) "Stop" else "Talk",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Button(
                    onClick = {
                        manualTalking = false
                        stopSheruVoice()
                        soundEffects.stopDanceSound()
                        boliInitialOpponent = null
                        showBoli = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFD54F),
                        contentColor = Color(0xFF4E342E)
                    )
                ) {
                    Text("Play Boli Game", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            SheruBottomNav(
                currentTab = currentTab,
                onNavClick = ::onNavClick,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        } else {
            // Portrait Home controls floating at the bottom.
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = ::triggerWave,
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.55f),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WavingHand,
                            contentDescription = "Wave",
                            modifier = Modifier.size(18.dp),
                            tint = Color(0xFFFFD54F)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Wave", fontSize = 13.sp, maxLines = 1)
                    }

                    Button(
                        onClick = ::toggleTalkingAnim,
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (manualTalking) Color(0xFFE53935) else Color(0xFFFFD54F),
                            contentColor = if (manualTalking) Color.White else Color(0xFF4E342E)
                        )
                    ) {
                        Icon(
                            imageVector = if (manualTalking) Icons.Filled.Stop else Icons.Filled.RecordVoiceOver,
                            contentDescription = if (manualTalking) "Stop Talking" else "Start Talking",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (manualTalking) "Stop Talking" else "Start Talking",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        manualTalking = false
                        stopSheruVoice()
                        soundEffects.stopDanceSound()
                        boliInitialOpponent = null
                        showBoli = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFD54F),
                        contentColor = Color(0xFF4E342E)
                    )
                ) {
                    Text("Play Boli Game", fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                Spacer(modifier = Modifier.height(10.dp))

                SheruBottomNav(currentTab, ::onNavClick)
            }
        }

        // Full-screen Dances stage (edge-to-edge behind the floating top bar & bottom nav).
        if (currentTab == "Dances") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) { detectTapGestures { } }
                    .pointerInput(Unit) { detectHorizontalDragGestures { _, _ -> } }
            ) {
                DancesScreen(
                    voiceVolume = voiceVolume,
                    sfxVolume = sfxVolume
                )
                SheruBottomNav(
                    currentTab = currentTab,
                    onNavClick = ::onNavClick,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }

        // Videos tab: Sheru's video hub (streaming via Firebase comes later).
        if (currentTab == "Videos") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF121212))
                    .pointerInput(Unit) { detectTapGestures { } }
                    .pointerInput(Unit) { detectHorizontalDragGestures { _, _ -> } }
            ) {
                VideosScreen()
                SheruBottomNav(
                    currentTab = currentTab,
                    onNavClick = ::onNavClick,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }

        // Cars, Houses, and Settings pages.
        if (currentTab == "Cars" || currentTab == "Houses" || currentTab == "Settings") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF121212))
                    .pointerInput(Unit) { detectTapGestures { } }
                    .pointerInput(Unit) { detectHorizontalDragGestures { _, _ -> } }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .displayCutoutPadding()
                        .padding(start = 12.dp, end = 12.dp, top = 56.dp, bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (currentTab) {
                                "Cars" -> "Sheru's Garage (${SheruCarCollection.size})"
                                "Houses" -> "Sheru's Mansions (${SheruHouseCollection.size})"
                                else -> "Settings & Privacy"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        if (galleryBanner.isNotBlank() && currentTab != "Settings") {
                            Text(
                                text = galleryBanner,
                                color = Color(0xFFFFD54F),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    if (currentTab == "Settings") {
                        Box(modifier = Modifier.weight(1f)) {
                            SettingsScreen(
                                selectedMansionId = selectedMansionId,
                                voiceVolume = voiceVolume,
                                sfxVolume = sfxVolume,
                                fortuneText = fortuneText,
                                randomFortuneEnabled = randomFortuneEnabled,
                                onSelectMansion = ::selectMansion,
                                onVoiceVolumeChange = ::updateVoiceVolume,
                                onSfxVolumeChange = ::updateSfxVolume,
                                onTestVoice = { playSheruVoice() },
                                onFortuneTextChange = ::updateFortuneText,
                                onRandomFortuneToggle = ::toggleRandomFortune,
                                onRandomizeFortuneNow = ::randomizeFortuneNow,
                                onRateUs = {
                                    if (RateUsRepository.openPlayStorePage(context)) {
                                        RateUsRepository.markSubmitted(context)
                                        rateUsDue = false
                                    }
                                }
                            )
                        }
                    } else {
                        val galleryItems = if (currentTab == "Cars") SheruCarCollection else SheruHouseCollection
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(if (isLandscape) 3 else 1),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            itemsIndexed(galleryItems) { index, item ->
                                // Only the first car / first house (Sheru Mansion) is open.
                                // The rest stay locked until a Boli win, Daily Spin, or Daily Mystery Box unlocks them.
                                val isUnlocked = remember(currentTab, index, unlockRefreshKey) {
                                    if (currentTab == "Cars") {
                                        CollectionUnlockRepository.isCarUnlocked(context, index)
                                    } else {
                                        CollectionUnlockRepository.isHouseUnlocked(context, index)
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFF1D1D22))
                                        .border(
                                            1.dp,
                                            Color(0xFFFFD54F).copy(alpha = 0.2f),
                                            RoundedCornerShape(16.dp)
                                        )
                                        .then(
                                            if (isUnlocked) {
                                                Modifier.clickable {
                                                    soundEffects.playCoin()
                                                    galleryBanner = "${item.title} • ${item.priceTag}"
                                                }
                                            } else Modifier
                                        )
                                        .padding(bottom = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(if (isLandscape) 1.0f else 0.62f)
                                            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                    ) {
                                        LuxuryGalleryArtwork(
                                            item = item,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .alpha(if (isUnlocked) 1f else 0.45f)
                                        )
                                        if (!isUnlocked) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.5f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(text = "🔒", fontSize = 34.sp)
                                                    Text(
                                                        text = "Win Boli or Spin to unlock",
                                                        color = Color(0xFFFFD54F),
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = item.title,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp)
                                    )
                                    Text(
                                        text = if (isUnlocked) item.subtitle else "🔒 Win Boli or Spin to unlock",
                                        color = Color.White.copy(alpha = 0.72f),
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    SheruBottomNav(currentTab, ::onNavClick)
                }
            }
        }

        // Persistent top bar: Settings icon (top-left) + Fortune pill (top-right).
        // Hidden on the Videos tab — no Settings button, no fortune pill there.
        if (currentTab != "Videos") {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentTab == "Settings") {
                    IconButton(
                        onClick = { currentTab = lastNonSettingsTab },
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color(0xFFFFD54F), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFF4E342E),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = { onNavClick("Settings") },
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color.Black.copy(alpha = 0.56f), CircleShape)
                            .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings",
                            tint = Color(0xFFFFD54F),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                if (currentTab != "Dances") {
                    Spacer(modifier = Modifier.width(10.dp))

                    FortunePill(
                        text = fortuneText,
                        isLandscape = isLandscape,
                        onClick = {
                            fortuneDraft = fortuneText
                            showFortuneDialog = true
                        }
                    )
                }
            }
        }

        // Daily Spin button on Home, under the top-left Settings icon.
        if (currentTab == "Home" && !showTrophyRoom && !showShop && !showBoliVoices && !showMoreVoices && !showMoreCharacters) {
            Button(
                onClick = {
                    spinnerAvailableToday = DailySpinnerRepository.canSpinToday(context)
                    showDailySpinner = true
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(top = 64.dp, start = 12.dp),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (spinnerAvailableToday) Color(0xFFFFD54F) else Color.Black.copy(alpha = 0.56f),
                    contentColor = if (spinnerAvailableToday) Color(0xFF4E342E) else Color.White
                ),
                border = BorderStroke(
                    1.dp,
                    if (spinnerAvailableToday) Color.White else Color(0xFFFFD54F).copy(alpha = 0.5f)
                )
            ) {
                Text(
                    text = if (spinnerAvailableToday) "🎡 Daily Spin" else "🎡 Spin (Done)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }

        // Boli Voices button on Home, right under the Daily Spin button.
        if (currentTab == "Home" && !showTrophyRoom && !showShop && !showBoliVoices && !showMoreVoices && !showMoreCharacters) {
            Button(
                onClick = { showBoliVoices = true },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(top = 108.dp, start = 12.dp),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFD54F),
                    contentColor = Color(0xFF4E342E)
                ),
                border = BorderStroke(1.dp, Color.White)
            ) {
                Text(
                    text = "🎙️ Boli Voices",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }

        // More Voices button on Home, right under the Boli Voices button.
        if (currentTab == "Home" && !showTrophyRoom && !showShop && !showBoliVoices && !showMoreVoices && !showMoreCharacters) {
            Button(
                onClick = { showMoreVoices = true },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(top = 152.dp, start = 12.dp),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFD54F),
                    contentColor = Color(0xFF4E342E)
                ),
                border = BorderStroke(1.dp, Color.White)
            ) {
                Text(
                    text = "🎙️ More Voices",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }

        // More Characters button on Home, under the More Voices button.
        if (currentTab == "Home" && !showTrophyRoom && !showShop && !showBoliVoices && !showMoreVoices && !showMoreCharacters) {
            Button(
                onClick = { showMoreCharacters = true },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(top = 196.dp, start = 12.dp),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFD54F),
                    contentColor = Color(0xFF4E342E)
                ),
                border = BorderStroke(1.dp, Color.White)
            ) {
                Text(
                    text = "🐾 More Characters",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }

        // Rate Us button: only while a prompt is due (see RateUs.kt).
        // Portrait it sits under Shop on the right; landscape under
        // More Characters on the left.
        if (currentTab == "Home" && rateUsDue && !showTrophyRoom && !showShop && !showBoliVoices && !showMoreVoices && !showMoreCharacters) {
            Button(
                onClick = { showRateUsDialog = true },
                modifier = Modifier
                    .align(if (isLandscape) Alignment.TopStart else Alignment.TopEnd)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(
                        top = if (isLandscape) 240.dp else 176.dp,
                        start = if (isLandscape) 12.dp else 0.dp,
                        end = if (isLandscape) 0.dp else 12.dp
                    ),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFD54F),
                    contentColor = Color(0xFF4E342E)
                ),
                border = BorderStroke(1.dp, Color.White)
            ) {
                Text(
                    text = "⭐ Rate Us",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }

        // Trophy Room button on Home, under the top-right fortune pill.
        // Portrait only — in landscape it shares the top row of the
        // right-side action panel instead, so it can't cover Wave/Talk.
        if (currentTab == "Home" && !showTrophyRoom && !showShop && !showBoliVoices && !showMoreVoices && !showMoreCharacters && !isLandscape) {
            val ownedTrophyCount = remember(unlockRefreshKey) {
                TrophyRoomRepository.ownedCount(context)
            }
            Button(
                onClick = { showTrophyRoom = true },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(top = 64.dp, end = 12.dp),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Black.copy(alpha = 0.56f),
                    contentColor = Color.White
                ),
                border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.5f))
            ) {
                Text(
                    text = "🏆 Trophy Room ($ownedTrophyCount/${AllTrophies.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // Shop button on Home, under the Trophy Room pill.
        // Portrait only — in landscape it lives in the right-side action
        // panel instead, so it can't cover the Talk button.
        if (currentTab == "Home" && !showTrophyRoom && !showShop && !showBoliVoices && !showMoreVoices && !showMoreCharacters && !isLandscape) {
            Button(
                onClick = { showShop = true },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(top = 120.dp, end = 12.dp),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFD54F),
                    contentColor = Color(0xFF4E342E)
                ),
                border = BorderStroke(1.dp, Color.White)
            ) {
                Text(
                    text = "🛍️ Shop",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
        }
    }

    // Boli battle arena: full-screen overlay on top of home.
    if (showBoli) {
        BoliScreen(
            onBack = {
                showBoli = false
                boliInitialOpponent = null
                unlockRefreshKey++
            },
            onWin = { amount ->
                coins += amount
                saveCoins()
                unlockRefreshKey++
            },
            voiceVolume = voiceVolume,
            sfxVolume = sfxVolume,
            initialOpponentName = boliInitialOpponent
        )
    }

    // Trophy Room: full-screen overlay on top of home.
    if (showTrophyRoom) {
        TrophyRoomScreen(onBack = { showTrophyRoom = false })
    }

    // Shop: full-screen overlay on top of home.
    if (showShop) {
        ShopScreen(
            sfxVolume = sfxVolume,
            onBack = {
                showShop = false
                unlockRefreshKey++
            }
        )
    }

    // Boli Voices: full-screen overlay on top of home.
    if (showBoliVoices) {
        BoliVoicesScreen(
            voiceVolume = voiceVolume,
            onBack = { showBoliVoices = false }
        )
    }

    // More Voices (Bear & Tiger): full-screen overlay on top of home.
    if (showMoreVoices) {
        MoreVoicesScreen(
            voiceVolume = voiceVolume,
            onBack = { showMoreVoices = false }
        )
    }

    // More Characters (Tiger & Bear tabs): full-screen overlay.
    if (showMoreCharacters) {
        MoreCharactersScreen(
            voiceVolume = voiceVolume,
            sfxVolume = sfxVolume,
            onBack = { showMoreCharacters = false },
            onSelectCharacter = { opponentName ->
                showMoreCharacters = false
                boliInitialOpponent = opponentName
                showBoli = true
            }
        )
    }

    // Rate Us dialog: Rate now opens the Play Store page and the
    // button never shows again; Later shows it again in two days.
    if (showRateUsDialog) {
        AlertDialog(
            onDismissRequest = {
                RateUsRepository.snooze(context)
                rateUsDue = false
                showRateUsDialog = false
            },
            title = { Text("⭐ Rate Sheru Bhai") },
            text = {
                Text(
                    "Enjoying Sheru Bhai? Please rate the app and share " +
                        "your testing experience on Google Play. It really " +
                        "helps Sheru grow! 🦁"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRateUsDialog = false
                    if (RateUsRepository.openPlayStorePage(context)) {
                        RateUsRepository.markSubmitted(context)
                        rateUsDue = false
                    }
                }) {
                    Text("Rate now")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    RateUsRepository.snooze(context)
                    rateUsDue = false
                    showRateUsDialog = false
                }) {
                    Text("Later")
                }
            }
        )
    }

    // Daily Mystery Box popup (once a day, after the spinner if both are due).
    if (showDailyMysteryBox) {
        DailyMysteryBoxDialog(
            onDismiss = {
                showDailyMysteryBox = false
                unlockRefreshKey++
            },
            onBonusCoins = { amount ->
                coins += amount
                saveCoins()
            }
        )
    }

    // Daily Lucky Spinner popup (auto-pops once on launch if available, or via Daily Spin button).
    if (showDailySpinner) {
        DailySpinnerDialog(
            onDismiss = {
                showDailySpinner = false
                spinnerAvailableToday = DailySpinnerRepository.canSpinToday(context)
                // New users: no mystery box straight after a manual spin
                // either, until the daily popups unlock (DailyPopupGate).
                if (DailyPopupGate.popupsUnlocked(context) &&
                    DailyMysteryBoxRepository.canOpenToday(context)
                ) {
                    showDailyMysteryBox = true
                }
            },
            onBonusCoins = { amount ->
                coins += amount
                saveCoins()
            },
            onRewardGranted = {
                spinnerAvailableToday = DailySpinnerRepository.canSpinToday(context)
                unlockRefreshKey++
            },
            onTickSound = { soundEffects.playSpinnerTick() },
            onWinSound = { isTryAgain ->
                if (isTryAgain) {
                    soundEffects.playPop()
                } else {
                    soundEffects.playTaDa()
                    soundEffects.playWinCheer()
                }
            }
        )
    }

    // Fortune editor / randomizer dialog (opened by tapping the top-right pill).
    if (showFortuneDialog) {
        AlertDialog(
            onDismissRequest = { showFortuneDialog = false },
            title = { Text("Top-Right Fortune Display") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = fortuneDraft,
                        onValueChange = { fortuneDraft = it },
                        singleLine = true,
                        label = { Text("Custom Fortune Text") },
                        placeholder = { Text(DEFAULT_FORTUNE_TEXT) }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Randomly change automatically", fontSize = 13.sp)
                        Switch(
                            checked = randomFortuneEnabled,
                            onCheckedChange = ::toggleRandomFortune,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF4E342E),
                                checkedTrackColor = Color(0xFFFFD54F)
                            )
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            randomizeFortuneNow()
                            fortuneDraft = fortuneText
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Randomize Now")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    updateFortuneText(fortuneDraft)
                    showFortuneDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFortuneDialog = false }) {
                    Text("Cancel")
                }
            }
        )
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

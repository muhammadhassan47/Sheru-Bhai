package com.sherubhai3d.app.ui

import android.content.res.AssetFileDescriptor
import android.media.MediaPlayer
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sherubhai3d.app.audio.SoundEffects
import com.sherubhai3d.app.lion.Sheru3DView
import kotlinx.coroutines.delay

/** One playable character on the More Characters screen. Animation names
 *  are the clips inside that character's .glb; more clips can be added
 *  to the model later and wired up here. */
private data class PlayableCharacter(
    val name: String,
    val emoji: String,
    val assetFile: String,
    val tagline: String,
    val idleAnim: String,
    val talkAnim: String,
    val argueAnim: String,
)

private val PlayableCharacters = listOf(
    PlayableCharacter(
        name = "Tiger",
        emoji = "🐯",
        assetFile = "tiger.glb",
        tagline = "The striped king!",
        idleAnim = "Happy_Idle",
        talkAnim = "Talking",
        argueAnim = "Standing_Arguing",
    ),
    PlayableCharacter(
        name = "Bear",
        emoji = "🐻",
        assetFile = "bear.glb",
        tagline = "Big and strong!",
        idleAnim = "Natural_Idle",
        talkAnim = "Standing_Arguing",
        argueAnim = "Yelling",
    ),
)

/**
 * More Characters: Tiger and Bear in a tab layout, interacted with the
 * same way as Sheru on Home — tap the character and he reacts with an
 * animation and one of his unlocked voices, drag to spin him around,
 * Talk / Argue / Dance buttons underneath (same gold button colours as
 * the Dances screen), and Select starts a Boli battle against him.
 * Switching tabs slides the new character in.
 */
@Composable
fun MoreCharactersScreen(
    voiceVolume: Float = 1.0f,
    sfxVolume: Float = 1.0f,
    onBack: () -> Unit,
    onSelectCharacter: (String) -> Unit,
) {
    val context = LocalContext.current
    val isLandscape =
        LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp }
    var selectedIndex by remember { mutableIntStateOf(0) }
    val character = PlayableCharacters[selectedIndex]

    var actionName by remember { mutableStateOf("") }
    var actionKey by remember { mutableIntStateOf(0) }
    var isTalking by remember { mutableStateOf(false) }
    var talkAnimName by remember { mutableStateOf(character.talkAnim) }
    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var modelLoaded by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Tap ${character.name} to play with him!") }
    var voicePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var lastVoiceRes by remember { mutableIntStateOf(0) }
    var danceKey by remember { mutableIntStateOf(0) }
    var danceScale by remember { mutableFloatStateOf(1f) }
    val soundEffects = remember { SoundEffects() }

    LaunchedEffect(sfxVolume) { soundEffects.sfxVolume = sfxVolume }

    fun stopVoice() {
        isTalking = false
        try {
            voicePlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        }
        voicePlayer = null
    }

    fun playRandomVoice(forCharacter: PlayableCharacter) {
        stopVoice()
        val voices = BoliVoiceRepository.opponentVoiceResIds(context, forCharacter.name)
        if (voices.isEmpty()) return
        val choices = voices.filter { it != lastVoiceRes }.ifEmpty { voices }
        val resId = choices.random()
        lastVoiceRes = resId
        var afd: AssetFileDescriptor? = null
        try {
            val player = MediaPlayer()
            afd = context.resources.openRawResourceFd(resId)
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            afd = null
            val v = voiceVolume.coerceIn(0f, 1f)
            player.setOnCompletionListener {
                if (voicePlayer === player) {
                    voicePlayer = null
                    isTalking = false
                }
                try { player.release() } catch (_: Exception) { }
            }
            player.setOnErrorListener { _, _, _ ->
                if (voicePlayer === player) {
                    voicePlayer = null
                    isTalking = false
                }
                try { player.release() } catch (_: Exception) { }
                true
            }
            player.prepare()
            player.setVolume(v, v)
            player.start()
            voicePlayer = player
            isTalking = true
        } catch (_: Exception) {
            isTalking = false
        } finally {
            try { afd?.close() } catch (_: Exception) { }
        }
    }

    fun playAction(anim: String, withVoice: Boolean) {
        soundEffects.stopDanceSound()
        talkAnimName = anim
        actionName = anim
        actionKey++
        if (withVoice) playRandomVoice(character) else stopVoice()
    }

    fun onCharacterTapped() {
        // Same idea as tapping Sheru: a random reaction animation with
        // one of his voices.
        if ((0..1).random() == 0) {
            playAction(character.talkAnim, withVoice = true)
            status = "${character.emoji} ${character.name} is talking!"
        } else {
            playAction(character.argueAnim, withVoice = true)
            status = "${character.emoji} ${character.name} is arguing!"
        }
    }

    fun selectTab(index: Int) {
        if (index == selectedIndex) return
        stopVoice()
        soundEffects.stopDanceSound()
        soundEffects.playPop()
        selectedIndex = index
        actionName = ""
        azimuthDeg = 0f
        modelLoaded = false
        val next = PlayableCharacters[index]
        talkAnimName = next.talkAnim
        status = "Tap ${next.name} to play with him!"
    }

    // Dance: no dance clip in these models yet, so he does a happy
    // full spin with a bounce to the dance music. When dance
    // animations are added to the .glb files, play them here.
    LaunchedEffect(danceKey) {
        if (danceKey == 0) return@LaunchedEffect
        val start = azimuthDeg
        val steps = 40
        for (i in 1..steps) {
            azimuthDeg = start + 360f * i / steps
            danceScale = 1f + 0.06f * kotlin.math.sin(i.toFloat() / steps * 4f * Math.PI.toFloat())
            delay(40)
        }
        danceScale = 1f
    }

    DisposableEffect(Unit) {
        onDispose {
            stopVoice()
            soundEffects.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF261710), Color(0xFF140D0A))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Header: back + title.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { stopVoice(); onBack() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = "🐾 More Characters",
                    color = Color(0xFFFFD54F),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "CHOOSE CHARACTER",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Tiger / Bear tabs.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                PlayableCharacters.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    val tabScale by animateFloatAsState(
                        targetValue = if (selected) 1f else 0.96f,
                        animationSpec = tween(220),
                        label = "tabScale"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .scale(tabScale)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) Color(0xFFFFD54F)
                                else Color.Transparent
                            )
                            .clickable { selectTab(index) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = item.emoji, fontSize = 20.sp)
                            Text(
                                text = item.name.uppercase(),
                                color = if (selected) Color(0xFF4E342E) else Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Character stage: slides sideways when the tab changes.
            AnimatedContent(
                targetState = selectedIndex,
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(320)) { width -> direction * width } + fadeIn(tween(320)))
                        .togetherWith(
                            slideOutHorizontally(tween(320)) { width -> -direction * width } + fadeOut(tween(220))
                        )
                },
                label = "characterSwitch",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { index ->
                val shown = PlayableCharacters[index]
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${shown.emoji} ${shown.name.uppercase()}",
                        color = Color(0xFFFFD54F),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Text(
                        text = shown.tagline,
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .pointerInput(shown.name) {
                                detectTapGestures { onCharacterTapped() }
                            }
                            .pointerInput(shown.name) {
                                detectHorizontalDragGestures { _, dragAmount ->
                                    azimuthDeg = (azimuthDeg + dragAmount * 0.5f).mod(360f)
                                }
                            }
                    ) {
                        key(shown.assetFile) {
                            Sheru3DView(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = danceScale
                                        scaleY = danceScale
                                    },
                                isTalking = isTalking,
                                actionName = actionName,
                                actionKey = actionKey,
                                azimuthDeg = azimuthDeg,
                                onModelAvailable = { modelLoaded = it },
                                assetName = shown.assetFile,
                                talkAnimName = talkAnimName,
                                idleAnimName = shown.idleAnim,
                                cameraDistance = if (isLandscape) 2.5f else 2.45f,
                                cameraTargetY = -0.06,
                            )
                        }
                        if (!modelLoaded) {
                            Text(
                                text = "Loading ${shown.name}…",
                                color = Color.White,
                                fontSize = 15.sp,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }
            }

            Text(
                text = status,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Talk / Argue / Dance / Select — same gold buttons as Dances.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CharacterButton(
                        text = "💬 Talk",
                        modifier = Modifier.weight(1f)
                    ) {
                        playAction(character.talkAnim, withVoice = true)
                        status = "${character.emoji} ${character.name} is talking!"
                    }
                    CharacterButton(
                        text = "😠 Argue",
                        modifier = Modifier.weight(1f)
                    ) {
                        playAction(character.argueAnim, withVoice = true)
                        status = "${character.emoji} ${character.name} is arguing!"
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CharacterButton(
                        text = "🎵 Dance",
                        modifier = Modifier.weight(1f)
                    ) {
                        stopVoice()
                        soundEffects.playRandomDanceSound()
                        danceKey++
                        status = "${character.emoji} ${character.name} is dancing!"
                    }
                    CharacterButton(
                        text = "⚔️ Select",
                        modifier = Modifier.weight(1f)
                    ) {
                        stopVoice()
                        soundEffects.stopDanceSound()
                        onSelectCharacter(character.name)
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Select starts a Boli battle against ${character.name}.",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CharacterButton(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFFFD54F),
            contentColor = Color(0xFF4E342E)
        ),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

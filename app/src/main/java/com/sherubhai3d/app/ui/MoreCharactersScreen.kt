package com.sherubhai3d.app.ui

import android.content.res.AssetFileDescriptor
import android.media.MediaPlayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sherubhai3d.app.R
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
    val backgroundRes: Int,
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
        backgroundRes = R.drawable.tiger_palace_bg,
    ),
    PlayableCharacter(
        name = "Bear",
        emoji = "🐻",
        assetFile = "bear.glb",
        tagline = "Big and strong!",
        idleAnim = "Natural_Idle",
        talkAnim = "Standing_Arguing",
        argueAnim = "Yelling",
        backgroundRes = R.drawable.bear_palace_bg,
    ),
)

/**
 * More Characters: Tiger and Bear in a tab layout, interacted with the
 * same way as Sheru on Home — tap the character and he reacts with an
 * animation and one of his unlocked voices, drag to spin him around,
 * Talk / Argue / Dance buttons underneath (same gold button colours as
 * the Dances screen), each character in front of his own full-screen
 * palace background. Both models stay loaded (the hidden one pauses
 * rendering), so switching tabs is instant with no reload lag.
 */
@Composable
fun MoreCharactersScreen(
    voiceVolume: Float = 1.0f,
    sfxVolume: Float = 1.0f,
    onBack: () -> Unit,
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
    var tigerLoaded by remember { mutableStateOf(false) }
    var bearLoaded by remember { mutableStateOf(false) }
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

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen palace backgrounds, cross-fading with the tab:
        // white marble palace for Tiger, dark wood palace for Bear.
        PlayableCharacters.forEachIndexed { index, item ->
            val bgAlpha by animateFloatAsState(
                targetValue = if (index == selectedIndex) 1f else 0f,
                animationSpec = tween(350),
                label = "bgAlpha"
            )
            Image(
                painter = painterResource(item.backgroundRes),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(bgAlpha),
                contentScale = ContentScale.Crop
            )
        }
        // Gentle dark edges so the header, tabs and buttons stay
        // readable over the bright palace photos.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.55f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            // Header: back + title.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { stopVoice(); onBack() },
                    modifier = Modifier
                        .size(38.dp)
                        .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = "More Characters",
                    color = Color(0xFFFFD54F),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Small Tiger / Bear tabs (text only, no icons).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                PlayableCharacters.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                if (selected) Color(0xFFFFD54F)
                                else Color.Transparent
                            )
                            .clickable { selectTab(index) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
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

            // Character stage. BOTH models stay loaded from the start
            // (the hidden one pauses rendering), so tapping Bear or
            // Tiger shows him instantly — no reload lag.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                PlayableCharacters.forEachIndexed { index, item ->
                    val active = index == selectedIndex
                    val modelAlpha by animateFloatAsState(
                        targetValue = if (active) 1f else 0f,
                        animationSpec = tween(300),
                        label = "modelAlpha"
                    )
                    val modelShift by animateFloatAsState(
                        targetValue = if (active) 0f else if (index > selectedIndex) 120f else -120f,
                        animationSpec = tween(300),
                        label = "modelShift"
                    )
                    Sheru3DView(
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(modelAlpha)
                            .graphicsLayer {
                                translationX = modelShift
                                scaleX = if (active) danceScale else 1f
                                scaleY = if (active) danceScale else 1f
                            },
                        isTalking = active && isTalking,
                        actionName = if (active) actionName else "",
                        actionKey = if (active) actionKey else 0,
                        azimuthDeg = if (active) azimuthDeg else 0f,
                        onModelAvailable = { loaded ->
                            if (item.name == "Tiger") tigerLoaded = loaded
                            else bearLoaded = loaded
                        },
                        assetName = item.assetFile,
                        talkAnimName = if (active) talkAnimName else item.talkAnim,
                        idleAnimName = item.idleAnim,
                        // Bigger framing than before: the character
                        // fills his palace screen.
                        cameraDistance = if (isLandscape) 2.05f else 1.95f,
                        cameraTargetY = -0.02,
                        renderingEnabled = active,
                    )
                }
                // Tap / drag layer above the models.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(selectedIndex) {
                            detectTapGestures { onCharacterTapped() }
                        }
                        .pointerInput(selectedIndex) {
                            detectHorizontalDragGestures { _, dragAmount ->
                                azimuthDeg = (azimuthDeg + dragAmount * 0.5f).mod(360f)
                            }
                        }
                )
                val selectedLoaded =
                    if (character.name == "Tiger") tigerLoaded else bearLoaded
                if (!selectedLoaded) {
                    Text(
                        text = "Loading ${character.name}…",
                        color = Color.White,
                        fontSize = 15.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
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

            // Talk / Argue / Dance — same gold buttons as Dances.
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
                CharacterButton(
                    text = "🎵 Dance",
                    modifier = Modifier.weight(1f)
                ) {
                    stopVoice()
                    soundEffects.playRandomDanceSound()
                    danceKey++
                    status = "${character.emoji} ${character.name} is dancing!"
                }
            }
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

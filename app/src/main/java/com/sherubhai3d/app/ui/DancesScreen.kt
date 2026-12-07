package com.sherubhai3d.app.ui

import android.content.res.AssetFileDescriptor
import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sherubhai3d.app.R
import com.sherubhai3d.app.audio.SoundEffects
import com.sherubhai3d.app.lion.Sheru3DView

/** One dance / emote Sheru can do. [anim] is the animation clip name in
 *  sheru.glb, and [usesVoice] plays one of Sheru's shuffled voice clips. */
private data class SheruDance(
    val name: String,
    val emoji: String,
    val tagline: String,
    val anim: String,
    val usesVoice: Boolean = false,
)

private val SheruDances = listOf(
    SheruDance("Salsa Dance", "\uD83D\uDD7A", "Sheru Bhai's signature move!", "Salsa"),
    SheruDance("Hip Hop", "\uD83C\uDFB5", "Sheru Bhai busts a move!", "HipHop"),
    SheruDance("Arguing", "\uD83D\uDDE3\uFE0F", "Sheru Bhai is making his point!", "Argue", usesVoice = true),
    SheruDance("Wave Hello", "\uD83D\uDC4B", "A royal wave for the fans.", "Wave"),
    SheruDance("Talk", "\uD83D\uDDE3\uFE0F", "Sheru Bhai has something to say!", "Talk", usesVoice = true),
    SheruDance("Talking", "\uD83D\uDDE3\uFE0F", "Sheru Bhai chats with style!", "Talking", usesVoice = true),
)

private val SheruDanceVoices = listOf(
    R.raw.sheru_bhai_1,
    R.raw.sheru_bhai_2,
    R.raw.sheru_bhai_3,
    R.raw.sheru_bhai_4,
)

/**
 * Full-screen Dances (emotes) stage set inside another interior room of
 * Sheru's palace, with larger 3D framing, drag-to-spin, and responsive
 * portrait/landscape layout.
 */
@Composable
fun DancesScreen(
    voiceVolume: Float = 1.0f,
    sfxVolume: Float = 1.0f,
) {
    val context = LocalContext.current
    var actionName by remember { mutableStateOf("") }
    var actionKey by remember { mutableIntStateOf(0) }
    var talkAnimName by remember { mutableStateOf("Talk") }
    var isVoicePlaying by remember { mutableStateOf(false) }
    var currentDance by remember { mutableStateOf("Tap a dance below!") }
    var modelLoaded by remember { mutableStateOf(false) }
    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var voicePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var lastVoiceRes by remember { mutableIntStateOf(0) }
    val soundEffects = remember { SoundEffects() }

    LaunchedEffect(sfxVolume) {
        soundEffects.sfxVolume = sfxVolume
    }
    LaunchedEffect(voiceVolume) {
        val v = voiceVolume.coerceIn(0f, 1f)
        try { voicePlayer?.setVolume(v, v) } catch (_: Exception) { }
    }

    fun stopVoice() {
        isVoicePlaying = false
        try {
            voicePlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        }
        voicePlayer = null
    }

    fun playRandomSheruVoice() {
        stopVoice()
        val choices = SheruDanceVoices.filter { it != lastVoiceRes }.ifEmpty { SheruDanceVoices }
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
                    isVoicePlaying = false
                }
                try { player.release() } catch (_: Exception) { }
            }
            player.setOnErrorListener { _, _, _ ->
                if (voicePlayer === player) {
                    voicePlayer = null
                    isVoicePlaying = false
                }
                try { player.release() } catch (_: Exception) { }
                true
            }
            player.prepare()
            player.setVolume(v, v)
            player.start()
            voicePlayer = player
            isVoicePlaying = true
        } catch (_: Exception) {
            isVoicePlaying = false
        } finally {
            try { afd?.close() } catch (_: Exception) { }
        }
    }

    // The user's own recorded Sheru voice (sheru_bhai_5.mp3): plays when
    // the Wave Hello dance is tapped.
    fun playSheruBhai5() {
        stopVoice()
        lastVoiceRes = R.raw.sheru_bhai_5
        var afd: AssetFileDescriptor? = null
        try {
            val player = MediaPlayer()
            afd = context.resources.openRawResourceFd(R.raw.sheru_bhai_5)
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            afd = null
            val v = voiceVolume.coerceIn(0f, 1f)
            player.setOnCompletionListener {
                if (voicePlayer === player) {
                    voicePlayer = null
                    isVoicePlaying = false
                }
                try { player.release() } catch (_: Exception) { }
            }
            player.setOnErrorListener { _, _, _ ->
                if (voicePlayer === player) {
                    voicePlayer = null
                    isVoicePlaying = false
                }
                try { player.release() } catch (_: Exception) { }
                true
            }
            player.prepare()
            player.setVolume(v, v)
            player.start()
            voicePlayer = player
            isVoicePlaying = true
        } catch (_: Exception) {
            isVoicePlaying = false
        } finally {
            try { afd?.close() } catch (_: Exception) { }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopVoice()
            soundEffects.release()
        }
    }

    fun triggerDanceItem(dance: SheruDance) {
        if (dance.usesVoice) {
            soundEffects.stopDanceSound()
            talkAnimName = dance.anim
            actionName = dance.anim
            actionKey++
            playRandomSheruVoice()
        } else {
            stopVoice()
            if (dance.anim == "Salsa" || dance.anim == "HipHop") {
                soundEffects.playRandomDanceSound()
            } else if (dance.anim == "Wave") {
                // Wave Hello plays the user's own recorded Sheru voice.
                playSheruBhai5()
            } else {
                soundEffects.stopDanceSound()
                soundEffects.playPop()
            }
            actionName = dance.anim
            actionKey++
        }
        currentDance = "${dance.emoji} ${dance.name}!"
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    azimuthDeg = (azimuthDeg + dragAmount * 0.5f).mod(360f)
                }
            }
    ) {
        // Another Sheru house interior background: full-screen Royal Ballroom.
        DanceInteriorBackground(modifier = Modifier.fillMaxSize())

        if (isLandscape) {
            // Responsive landscape: large Sheru stage on the left, dance grid on the right.
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(top = 56.dp, bottom = 78.dp, start = 8.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                ) {
                    Sheru3DView(
                        modifier = Modifier.fillMaxSize(),
                        isTalking = isVoicePlaying,
                        actionName = actionName,
                        actionKey = actionKey,
                        azimuthDeg = azimuthDeg,
                        onModelAvailable = { modelLoaded = it },
                        talkAnimName = talkAnimName,
                        cameraDistance = 1.85f,
                        cameraTargetY = -0.07,
                    )
                    if (!modelLoaded) {
                        Text(
                            text = "Loading Sheru Bhai…",
                            color = Color.White,
                            fontSize = 15.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    Text(
                        text = currentDance,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp)
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(SheruDances) { dance ->
                        DanceButton(dance = dance, onClick = { triggerDanceItem(dance) })
                    }
                }
            }
        } else {
            // Portrait full-screen: Sheru fills the ballroom, controls float above the bottom nav.
            Box(modifier = Modifier.fillMaxSize()) {
                Sheru3DView(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 130.dp),
                    isTalking = isVoicePlaying,
                    actionName = actionName,
                    actionKey = actionKey,
                    azimuthDeg = azimuthDeg,
                    onModelAvailable = { modelLoaded = it },
                    talkAnimName = talkAnimName,
                    cameraDistance = 1.85f,
                    cameraTargetY = -0.06,
                )
                if (!modelLoaded) {
                    Text(
                        text = "Loading Sheru Bhai…",
                        color = Color.White,
                        fontSize = 15.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // Bottom scrim so dance cards & nav read cleanly.
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(290.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 14.dp, end = 14.dp, bottom = 90.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = currentDance,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(SheruDances) { dance ->
                            DanceButton(dance = dance, onClick = { triggerDanceItem(dance) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DanceButton(
    dance: SheruDance,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFFFD54F),
            contentColor = Color(0xFF4E342E)
        ),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = dance.emoji, fontSize = 13.sp)
            Text(
                text = " ${dance.name}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

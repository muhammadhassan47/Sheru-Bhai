package com.sherubhai3d.app.ui

import android.content.res.AssetFileDescriptor
import android.media.MediaPlayer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Full-screen More Voices list (opened from the "🎙️ More Voices" button
 * on Home): Bear and Tiger Boli voices. Unlocked ones can be previewed
 * and play automatically in that opponent's Boli battles; locked ones
 * are greyed out and are won from Boli match wins, the Daily Spin and
 * mystery boxes.
 */
@Composable
fun MoreVoicesScreen(
    voiceVolume: Float = 1.0f,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val unlocked = remember { BoliVoiceRepository.unlockedIds(context) }
    var playingId by remember { mutableStateOf<String?>(null) }
    var previewPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopPreview() {
        try {
            previewPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        }
        previewPlayer = null
        playingId = null
    }

    fun previewVoice(voice: BoliVoiceItem) {
        val resId = voice.resId ?: return
        if (playingId == voice.id) {
            stopPreview()
            return
        }
        stopPreview()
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
                    playingId = null
                }
                try { player.release() } catch (_: Exception) { }
            }
            player.setOnErrorListener { _, _, _ ->
                if (previewPlayer === player) {
                    previewPlayer = null
                    playingId = null
                }
                try { player.release() } catch (_: Exception) { }
                true
            }
            player.prepare()
            player.setVolume(v, v)
            player.start()
            previewPlayer = player
            playingId = voice.id
        } catch (_: Exception) {
            playingId = null
        } finally {
            try { afd?.close() } catch (_: Exception) { }
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopPreview() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1210))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { stopPreview(); onBack() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = "🎙️ More Voices",
                    color = Color(0xFFFFD54F),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = "Bear and Tiger voices for Boli battles. Unlocked voices " +
                    "play automatically when they bid. Locked voices are won " +
                    "from Boli match wins, the Daily Spin and mystery boxes.",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(Color(0xFFFFD54F).copy(alpha = 0.7f))
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for ((character, heading) in listOf(
                    "Bear" to "🐻 Bear Voices",
                    "Tiger" to "🐯 Tiger Voices",
                )) {
                    item(key = "heading_$character") {
                        Text(
                            text = heading,
                            color = Color(0xFFFFD54F),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                    itemsIndexed(
                        BoliVoiceCatalog.forCharacter(character),
                        key = { _, voice -> voice.id }
                    ) { index, voice ->
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(
                                animationSpec = tween(300, delayMillis = index * 60)
                            ) + slideInVertically(
                                initialOffsetY = { it / 3 },
                                animationSpec = tween(300, delayMillis = index * 60)
                            )
                        ) {
                            BoliVoiceRow(
                                voice = voice,
                                isUnlocked = voice.id in unlocked,
                                isSelected = false,
                                isPlaying = playingId == voice.id,
                                onPreview = { previewVoice(voice) },
                                onToggleSelect = { previewVoice(voice) },
                                showSelect = false
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { stopPreview(); onBack() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFD54F),
                    contentColor = Color(0xFF4E342E)
                )
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    }
}

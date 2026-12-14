package com.sherubhai3d.app.ui

import android.content.res.AssetFileDescriptor
import android.media.MediaPlayer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Full-screen Boli Voices list (opened from the "🎙️ Boli Voices" button on
 * Home): every Sheru Boli voice, unlocked ones with a listen button and a
 * pick-up-to-3 tick, locked ones greyed out with how to unlock them.
 * New voices the user uploads later appear here locked until won.
 */
@Composable
fun BoliVoicesScreen(
    voiceVolume: Float = 1.0f,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(BoliVoiceRepository.selectedIds(context)) }
    var unlocked by remember { mutableStateOf(BoliVoiceRepository.unlockedIds(context)) }
    var playingId by remember { mutableStateOf<String?>(null) }
    var previewPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }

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

    fun toggleSelect(voice: BoliVoiceItem) {
        if (voice.id !in unlocked) return
        val current = selected.toMutableList()
        if (voice.id in current) {
            current.remove(voice.id)
            notice = null
        } else {
            if (current.size >= BoliVoiceRepository.MAX_SELECTED) {
                notice = "Pick up to 3 voices for Boli!"
                return
            }
            current.add(voice.id)
            notice = null
        }
        selected = current
        BoliVoiceRepository.setSelected(context, current)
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
                    text = "🎙️ Boli Voices",
                    color = Color(0xFFFFD54F),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${selected.size}/3 picked",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Listen first, then pick up to 3 — only those play when Sheru bids in Boli. " +
                    "Locked voices are won from Boli, the Daily Spin and mystery boxes.",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
            if (notice != null) {
                Text(
                    text = notice!!,
                    color = Color(0xFFFFD54F),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(vertical = 6.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            // Gold divider under the header.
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
                itemsIndexed(BoliVoiceCatalog.forCharacter("Sheru"), key = { _, voice -> voice.id }) { index, voice ->
                    // Little staggered entrance: each voice slides in after the one above it.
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
                            isSelected = voice.id in selected,
                            isPlaying = playingId == voice.id,
                            onPreview = { previewVoice(voice) },
                            onToggleSelect = { toggleSelect(voice) }
                        )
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

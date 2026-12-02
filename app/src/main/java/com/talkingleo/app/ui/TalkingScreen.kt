package com.talkingleo.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.talkingleo.app.audio.TtsManager
import com.talkingleo.app.audio.VoiceRecorder
import com.talkingleo.app.lion.drawLion
import com.talkingleo.app.lion.drawScene
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.sqrt

private enum class Reaction { NONE, HEAD, BELLY, PAW, TAIL, GENERIC }

private val QuickPhrases = listOf("Hello!", "Roar!", "I love you!", "Good morning!", "Ha ha ha!")

@Composable
fun TalkingScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Leo's name, saved on the phone.
    val prefs = remember { context.getSharedPreferences("talking_leo", Context.MODE_PRIVATE) }
    var lionName by remember { mutableStateOf(prefs.getString("leo_name", "Sheru Bhai") ?: "Sheru Bhai") }
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf(lionName) }

    var status by remember { mutableStateOf("Tap Leo's head, belly, paw or tail!") }
    var typedText by remember { mutableStateOf("") }
    var isRecording by remember { mutableStateOf(false) }
    var isTalkingTts by remember { mutableStateOf(false) }
    var isPlayingBack by remember { mutableStateOf(false) }
    var roaring by remember { mutableStateOf(false) }
    var blink by remember { mutableStateOf(false) }
    var reaction by remember { mutableStateOf(Reaction.NONE) }
    var reactionKey by remember { mutableIntStateOf(0) }

    val isTalking = isTalkingTts || isPlayingBack || roaring

    val ttsManager = remember {
        TtsManager(context.applicationContext).also { manager ->
            manager.onSpeakingChanged = { speaking -> isTalkingTts = speaking }
        }
    }
    val voiceRecorder = remember {
        VoiceRecorder(context.applicationContext).also { recorder ->
            recorder.onPlayingChanged = { playing -> isPlayingBack = playing }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            ttsManager.shutdown()
            voiceRecorder.release()
        }
    }

    // Leo blinks every few seconds.
    LaunchedEffect(Unit) {
        while (true) {
            delay((2200..4200).random().toLong())
            blink = true
            delay(150)
            blink = false
        }
    }

    // A poke reaction lasts just under a second, then Leo relaxes.
    LaunchedEffect(reactionKey) {
        if (reaction != Reaction.NONE) {
            delay(900)
            reaction = Reaction.NONE
        }
    }

    // Mouth opens and closes while Leo talks.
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

    fun say(text: String, pitch: Float = 1.5f, rate: Float = 0.95f) {
        if (!ttsManager.isReady) {
            status = "Leo's voice is still warming up — try again in a second."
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
                say("Hee hee! That tickles!", pitch = 1.6f)
            }
            Reaction.BELLY -> {
                status = "$lionName laughs!"
                say("Ha ha ha! My tummy!", pitch = 1.6f)
            }
            Reaction.PAW -> {
                status = "$lionName waves at you!"
                say("Hi! High five!", pitch = 1.5f)
            }
            Reaction.TAIL -> {
                status = "$lionName swishes his tail!"
                say("Hey! That is my tail!", pitch = 1.5f)
            }
            Reaction.GENERIC -> {
                status = "$lionName is happy to see you!"
                say("Hehe!", pitch = 1.6f)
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
            status = "Leo needs the microphone so he can repeat you. You can allow it in Settings."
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
        say("ROAAAR!", pitch = 0.7f, rate = 0.8f)
        scope.launch {
            delay(1200)
            roaring = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header with Leo's name (tap the pencil to rename him).
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Talking $lionName",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Your talking lion friend",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            IconButton(onClick = {
                renameText = lionName
                showRename = true
            }) {
                Icon(Icons.Filled.Edit, contentDescription = "Rename Leo")
            }
        }

        // Leo himself — tap his head, belly, paw or tail.
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        // Same geometry as the drawing in the Canvas below,
                        // but in pixels so taps land on the right body part
                        // on any screen shape.
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val lionSize = min(w, h) * 0.78f
                        val cx = w / 2f
                        val cy = h * 0.55f
                        fun d(px: Float, py: Float): Float {
                            val dx = offset.x - px
                            val dy = offset.y - py
                            return sqrt(dx * dx + dy * dy)
                        }
                        val zone = when {
                            d(cx, cy - 0.20f * lionSize) < 0.26f * lionSize -> Reaction.HEAD
                            d(cx, cy + 0.20f * lionSize) < 0.22f * lionSize -> Reaction.BELLY
                            d(cx - 0.11f * lionSize, cy + 0.375f * lionSize) < 0.09f * lionSize ||
                                d(cx + 0.11f * lionSize, cy + 0.375f * lionSize) < 0.09f * lionSize -> Reaction.PAW
                            d(cx + 0.40f * lionSize, cy - 0.05f * lionSize) < 0.11f * lionSize -> Reaction.TAIL
                            offset.x in (cx - 0.34f * lionSize)..(cx + 0.50f * lionSize) &&
                                offset.y in (cy - 0.52f * lionSize)..(cy + 0.44f * lionSize) -> Reaction.GENERIC
                            else -> null
                        }
                        if (zone != null) onLionTapped(zone)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawScene()
                val lionSize = min(size.width, size.height) * 0.78f
                drawLion(
                    center = Offset(size.width / 2f, size.height * 0.55f),
                    size = lionSize,
                    mouthOpen = mouthOpen,
                    blink = blink,
                    headTiltDeg = headTilt,
                    bellyScale = bellyScale,
                    pawWaveDeg = pawWave,
                    tailSwishDeg = tailSwish,
                    bounce = bounce
                )
            }
        }

        Text(
            text = status,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge
        )

        // Microphone (talk-back) + Roar.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = ::onMicClick,
                modifier = Modifier.size(76.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRecording) Color(0xFFE53935)
                    else MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = if (isRecording) "Stop recording" else "Talk to Leo",
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.width(24.dp))
            OutlinedButton(
                onClick = ::roar,
                modifier = Modifier.height(56.dp)
            ) {
                Icon(Icons.Filled.VolumeUp, contentDescription = "Roar")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Roar!")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Type something for Leo to read out loud.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = typedText,
                onValueChange = { typedText = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Type something for Leo to say…") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { sayTypedText() })
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = ::sayTypedText) {
                Icon(Icons.Filled.Send, contentDescription = "Leo, say it!")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // One-tap phrases.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickPhrases.forEach { phrase ->
                OutlinedButton(onClick = {
                    status = "$lionName says: \"$phrase\""
                    if (phrase == "Roar!") roar() else say(phrase, pitch = 1.5f)
                }) {
                    Text(phrase)
                }
            }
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

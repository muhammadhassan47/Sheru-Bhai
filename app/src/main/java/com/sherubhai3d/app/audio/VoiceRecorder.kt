package com.sherubhai3d.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import java.io.File

/**
 * Records the user's voice in high quality (44.1 kHz AAC) and plays it back
 * in a rich, natural Sheru Bhai voice (warm timbre + loudness boost, rather
 * than a thin 8 kHz phone-codec squeak).
 *
 * Recording is saved to a small temporary file in the app cache, so no
 * storage permission is needed. Only the RECORD_AUDIO permission is used.
 */
class VoiceRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var audioFile: File? = null

    /** Fires on the main thread when voice playback starts / stops. */
    var onPlayingChanged: ((Boolean) -> Unit)? = null

    private fun createRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
    }

    /** Start high-quality AAC recording. Returns false if the microphone could not start. */
    fun startRecording(): Boolean {
        return try {
            val file = File(context.cacheDir, "leo_voice.m4a")
            audioFile = file
            recorder = createRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(128000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            true
        } catch (_: Exception) {
            try { recorder?.release() } catch (_: Exception) { }
            recorder = null
            false
        }
    }

    /** Stop recording. Returns true if there is audio to play back. */
    fun stopRecording(): Boolean {
        return try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            audioFile?.let { it.exists() && it.length() > 0L } == true
        } catch (_: Exception) {
            try { recorder?.release() } catch (_: Exception) { }
            recorder = null
            false
        }
    }

    /**
     * Play the last recording back with a full, natural Sheru Bhai voice
     * (warm real-person pitch 0.92x + loudness boost). Calls [onDone] at the end.
     */
    fun playBackFunny(volume: Float = 1.0f, onDone: () -> Unit = {}) {
        val file = audioFile ?: return
        val clampedVol = volume.coerceIn(0f, 1f)
        try {
            releasePlayer()
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    releasePlayer()
                    onPlayingChanged?.invoke(false)
                    onDone()
                }
                setOnErrorListener { _, _, _ ->
                    releasePlayer()
                    onPlayingChanged?.invoke(false)
                    true
                }
                prepare()
                setVolume(clampedVol, clampedVol)
                playbackParams = PlaybackParams().setPitch(0.92f).setSpeed(1.0f)
                try {
                    loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                        setTargetGain(800) // +8 dB clarity & presence boost
                        enabled = true
                    }
                } catch (_: Exception) {
                }
                start()
            }
            player = mp
            onPlayingChanged?.invoke(true)
        } catch (_: Exception) {
            releasePlayer()
            onPlayingChanged?.invoke(false)
        }
    }

    private fun releasePlayer() {
        try { loudnessEnhancer?.release() } catch (_: Exception) { }
        loudnessEnhancer = null
        try { player?.stop() } catch (_: Exception) { }
        try { player?.release() } catch (_: Exception) { }
        player = null
    }

    fun stopPlayback() {
        releasePlayer()
        onPlayingChanged?.invoke(false)
    }

    fun release() {
        try { recorder?.release() } catch (_: Exception) { }
        recorder = null
        stopPlayback()
    }
}

package com.talkingleo.app.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import java.io.File

/**
 * Records the user's voice with the microphone and plays it back at a
 * higher pitch, so Sheru Bhai repeats what you say in a funny squeaky voice —
 * just like Talking Tom.
 *
 * Recording is saved to a small temporary file in the app cache, so no
 * storage permission is needed. Only the RECORD_AUDIO permission is used.
 */
class VoiceRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var audioFile: File? = null

    /** Fires on the main thread when funny playback starts / stops. */
    var onPlayingChanged: ((Boolean) -> Unit)? = null

    /** Start recording. Returns false if the microphone could not start. */
    fun startRecording(): Boolean {
        return try {
            val file = File(context.cacheDir, "leo_voice.3gp")
            audioFile = file
            recorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
                setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            true
        } catch (e: Exception) {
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
            audioFile?.exists() == true
        } catch (e: Exception) {
            try { recorder?.release() } catch (_: Exception) { }
            recorder = null
            false
        }
    }

    /** Play the last recording back at a high pitch. Calls [onDone] at the end. */
    fun playBackFunny(onDone: () -> Unit = {}) {
        val file = audioFile ?: return
        try {
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    onPlayingChanged?.invoke(false)
                    onDone()
                }
                prepare()
                playbackParams = PlaybackParams().setPitch(1.7f).setSpeed(1.0f)
                start()
            }
            onPlayingChanged?.invoke(true)
        } catch (e: Exception) {
            onPlayingChanged?.invoke(false)
        }
    }

    fun stopPlayback() {
        try { player?.stop() } catch (_: Exception) { }
        player?.release()
        player = null
        onPlayingChanged?.invoke(false)
    }

    fun release() {
        try { recorder?.release() } catch (_: Exception) { }
        recorder = null
        stopPlayback()
    }
}

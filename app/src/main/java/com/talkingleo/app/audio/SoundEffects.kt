package com.talkingleo.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import java.util.Random
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Real sound effects for Sheru Bhai, synthesized at runtime with AudioTrack —
 * no audio files needed, so nothing extra has to be downloaded or copied.
 *
 * Every sound is built as 16-bit PCM: tones for coins and chimes, filtered
 * noise for the cash rustle and the roar, and little melodies for success
 * and level-ups. Playback runs on a background thread; the UI never blocks.
 */
class SoundEffects {

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sampleRate = 22050

    fun playCoin() = play(buildCoin())
    fun playCashRain() = play(buildCashRain())
    fun playRoar() = play(buildRoar())
    fun playGiggle() = play(buildGiggle())
    fun playMunch() = play(buildMunch())
    fun playPop() = play(buildPop())
    fun playSuccess() = play(buildSuccess())
    fun playSnore() = play(buildSnore())
    fun playTaDa() = play(buildTaDa())

    fun release() {
        executor.shutdownNow()
    }

    // ---- playback ----

    private fun play(samples: ShortArray) {
        if (samples.isEmpty()) return
        executor.execute {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                val ms = samples.size * 1000L / sampleRate + 120L
                mainHandler.postDelayed(
                    { try { track.stop(); track.release() } catch (_: Exception) { } },
                    ms
                )
            } catch (_: Exception) {
                // Sound is a nice-to-have: never crash the app over it.
            }
        }
    }

    // ---- tiny synth helpers ----

    /** Renders [durationSec] seconds of audio; [fn] returns a -1..1 sample at time t. */
    private fun render(durationSec: Float, fn: (Float) -> Float): ShortArray {
        val count = (durationSec * sampleRate).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val v = fn(t).coerceIn(-1f, 1f)
            out[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun sine(freq: Float, t: Float): Float = sin(2f * PI.toFloat() * freq * t)

    /** Exponential decay, 1 at t=0, ~0 after a few [tau] seconds. */
    private fun decay(t: Float, tau: Float): Float = exp(-t / tau).toFloat()

    /** White noise in -1..1 from a fixed-seed random, so it sounds the same each time. */
    private fun noise(seed: Long): (Float) -> Float {
        val random = Random(seed)
        var last = 0f
        return {
            // Slight smoothing so the noise sounds soft, not harsh static.
            val white = random.nextFloat() * 2f - 1f
            last = last * 0.6f + white * 0.4f
            last
        }
    }

    // ---- the sounds ----

    /** Classic two-note "cha-ching": high ding, then a higher ding. */
    private fun buildCoin(): ShortArray = render(0.32f) { t ->
        when {
            t < 0.10f -> sine(1318f, t) * decay(t, 0.05f) * 0.7f
            else -> sine(1975f, t - 0.10f) * decay(t - 0.10f, 0.09f) * 0.7f
        }
    }

    /** Paper rustle + three coin dings, for the money rain. */
    private fun buildCashRain(): ShortArray {
        val rustle = noise(1234L)
        return render(0.9f) { t ->
            val rustleAmp = 0.30f * (0.5f + 0.5f * sin(2f * PI.toFloat() * 9f * t)) * decay(t, 0.5f)
            var v = rustle(t) * rustleAmp
            listOf(0.12f, 0.38f, 0.64f).forEachIndexed { i, start ->
                val dt = t - start
                if (dt in 0f..0.16f) {
                    val freq = if (i % 2 == 0) 1568f else 2093f
                    v += sine(freq, dt) * decay(dt, 0.06f) * 0.45f
                }
            }
            v
        }
    }

    /** A deep lion roar: low sweeping growl + breathy noise, 1.2 seconds. */
    private fun buildRoar(): ShortArray {
        val breath = noise(777L)
        return render(1.2f) { t ->
            val freq = 130f - 70f * (t / 1.2f)
            val growl = (sine(freq, t) + 0.5f * sine(freq * 2f, t)) * 0.55f
            val attack = (t / 0.06f).coerceIn(0f, 1f)
            val release = decay((t - 0.7f).coerceAtLeast(0f), 0.25f)
            (growl * attack * release * 0.85f) + breath(t) * 0.22f * attack * release
        }
    }

    /** Five quick giggle blips, climbing in pitch. */
    private fun buildGiggle(): ShortArray {
        val notes = listOf(700f, 900f, 1100f, 950f, 1300f)
        return render(0.55f) { t ->
            var v = 0f
            notes.forEachIndexed { i, freq ->
                val start = i * 0.11f
                val dt = t - start
                if (dt in 0f..0.09f) v += sine(freq, dt) * decay(dt, 0.04f) * 0.55f
            }
            v
        }
    }

    /** Three crunchy bites. */
    private fun buildMunch(): ShortArray {
        val crunch = noise(99L)
        return render(0.6f) { t ->
            var v = 0f
            listOf(0f, 0.2f, 0.4f).forEach { start ->
                val dt = t - start
                if (dt in 0f..0.10f) v += crunch(t) * decay(dt, 0.035f) * 0.9f
            }
            v
        }
    }

    /** A quick "pop!" for taps and buttons. */
    private fun buildPop(): ShortArray = render(0.10f) { t ->
        val freq = 300f + 7000f * t
        sine(freq, t) * decay(t, 0.03f) * 0.6f
    }

    /** Happy little arpeggio for buying something. */
    private fun buildSuccess(): ShortArray {
        val notes = listOf(523f, 659f, 784f, 1046f)
        return render(0.6f) { t ->
            var v = 0f
            notes.forEachIndexed { i, freq ->
                val start = i * 0.12f
                val dt = t - start
                if (dt in 0f..0.20f) v += sine(freq, dt) * decay(dt, 0.09f) * 0.5f
            }
            v
        }
    }

    /** One soft snore: low hum that swells and fades, with a breathy tail. */
    private fun buildSnore(): ShortArray {
        val breath = noise(55L)
        return render(0.9f) { t ->
            val swell = sin(PI.toFloat() * (t / 0.9f)).coerceIn(0f, 1f)
            val hum = sine(85f + 10f * sin(2f * PI.toFloat() * 4f * t), t) * 0.5f
            hum * swell * 0.8f + breath(t) * 0.12f * swell
        }
    }

    /** Big fanfare for levelling up: rising notes plus a shimmer. */
    private fun buildTaDa(): ShortArray {
        val notes = listOf(523f, 659f, 784f, 1046f, 1318f)
        return render(0.9f) { t ->
            var v = 0f
            notes.forEachIndexed { i, freq ->
                val start = i * 0.13f
                val dt = t - start
                if (dt in 0f..0.30f) {
                    v += sine(freq, dt) * decay(dt, 0.16f) * 0.45f
                    v += sine(freq * 2f, dt) * decay(dt, 0.12f) * 0.15f
                }
            }
            v
        }
    }
}

package com.sherubhai3d.app.audio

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
    private val crowdLock = Any()
    private val danceLock = Any()

    @Volatile
    private var crowdTrack: AudioTrack? = null

    @Volatile
    private var crowdWanted: Boolean = false

    @Volatile
    private var danceTrack: AudioTrack? = null

    @Volatile
    private var danceToken: Int = 0

    @Volatile
    private var lastDanceIndex: Int = -1

    /** Master SFX / dance / crowd volume multiplier in 0f..1f. */
    @Volatile
    var sfxVolume: Float = 1.0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            try { crowdTrack?.setVolume(0.24f * field) } catch (_: Exception) { }
            try { danceTrack?.setVolume(0.75f * field) } catch (_: Exception) { }
        }

    fun playCoin() = play(buildCoin())
    fun playCashRain() = play(buildCashRain())
    fun playRoar() = play(buildRoar())
    fun playGiggle() = play(buildGiggle())
    fun playMunch() = play(buildMunch())
    fun playPop() = play(buildPop())
    fun playSpinnerTick() = play(buildSpinnerTick())
    fun playSuccess() = play(buildSuccess())
    fun playSnore() = play(buildSnore())
    fun playTaDa() = play(buildTaDa())
    fun playWinCheer() = play(buildWinCheer())

    /** Plays one of 4 distinct, free synthesized dance beats without repeating back-to-back. */
    fun playRandomDanceSound() {
        val candidates = (0..3).filter { it != lastDanceIndex }
        val idx = candidates[(Math.random() * candidates.size).toInt().coerceIn(0, candidates.lastIndex)]
        lastDanceIndex = idx
        val token = ++danceToken
        executor.execute {
            if (token != danceToken) return@execute
            try {
                val samples = when (idx) {
                    0 -> buildDanceSalsa()
                    1 -> buildDanceHipHop()
                    2 -> buildDanceDisco()
                    else -> buildDanceBhangra()
                }
                if (samples.isEmpty() || token != danceToken) return@execute
                synchronized(danceLock) {
                    if (token != danceToken) return@synchronized
                    stopDanceTrackLocked()
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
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
                    track.setVolume(0.75f * sfxVolume)
                    track.play()
                    danceTrack = track
                    val ms = samples.size * 1000L / sampleRate + 120L
                    mainHandler.postDelayed({
                        synchronized(danceLock) {
                            if (danceTrack === track) {
                                stopDanceTrackLocked()
                            }
                        }
                    }, ms)
                }
            } catch (_: Exception) {
            }
        }
    }

    /** Stops any currently playing dance beat immediately. */
    fun stopDanceSound() {
        danceToken++
        synchronized(danceLock) {
            stopDanceTrackLocked()
        }
    }

    private fun stopDanceTrackLocked() {
        val track = danceTrack ?: return
        danceTrack = null
        try {
            track.pause()
            track.flush()
            track.stop()
        } catch (_: Exception) {
        }
        try {
            track.release()
        } catch (_: Exception) {
        }
    }

    /** Starts soft, low-volume looping crowd cheering for the Boli arena. */
    fun startCrowdAmbience() {
        crowdWanted = true
        executor.execute {
            if (!crowdWanted) return@execute
            try {
                val samples = buildCrowdAmbience()
                if (samples.isEmpty() || !crowdWanted) return@execute
                synchronized(crowdLock) {
                    if (!crowdWanted) return@synchronized
                    stopCrowdTrackLocked()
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
                    track.setLoopPoints(0, samples.size, -1)
                    track.setVolume(0.24f * sfxVolume)
                    track.play()
                    crowdTrack = track
                }
            } catch (_: Exception) {
            }
        }
    }

    /** Stops the looping background crowd ambience immediately. */
    fun stopCrowdAmbience() {
        crowdWanted = false
        synchronized(crowdLock) {
            stopCrowdTrackLocked()
        }
    }

    private fun stopCrowdTrackLocked() {
        val track = crowdTrack ?: return
        crowdTrack = null
        try {
            track.pause()
            track.flush()
            track.stop()
        } catch (_: Exception) {
        }
        try {
            track.release()
        } catch (_: Exception) {
        }
    }

    fun release() {
        stopCrowdAmbience()
        stopDanceSound()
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
                track.setVolume(sfxVolume)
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

    /** A short bright plastic "tick" for the prize-wheel pegs, like a real
     *  spinning wheel flapper. (Tried to download a free CC0 tick MP3 from
     *  SFXMint first, but their API download needs a free API key, so the
     *  tick is synthesized here like every other sound in this file.) */
    private fun buildSpinnerTick(): ShortArray = render(0.06f) { t ->
        sine(2800f, t) * decay(t, 0.012f) * 0.7f +
                sine(5200f, t) * decay(t, 0.008f) * 0.35f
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

    /** Warm, low-volume stadium crowd murmur + gentle claps, seamless 3s loop. */
    private fun buildCrowdAmbience(): ShortArray {
        val random = Random(4242L)
        var s1 = 0f
        var s2 = 0f
        var s3 = 0f
        val duration = 3.0f
        // Pre-place soft applause clap envelopes so they don't harsh-clip.
        val clapTimes = List(22) { random.nextFloat() * (duration - 0.12f) + 0.04f }
        return render(duration) { t ->
            val white = random.nextFloat() * 2f - 1f
            // 3-stage lowpass for a warm, soft stadium roar (no harsh hiss).
            s1 = s1 * 0.78f + white * 0.22f
            s2 = s2 * 0.78f + s1 * 0.22f
            s3 = s3 * 0.72f + s2 * 0.28f
            val swell = 0.65f + 0.35f * sin(2f * PI.toFloat() * (t / duration) * 2f)
            var claps = 0f
            for (cStart in clapTimes) {
                val dt = t - cStart
                if (dt in 0f..0.07f) {
                    claps += s1 * decay(dt, 0.02f) * 0.35f
                }
            }
            // Seamless fade at loop edges? Loop uses periodic swell, keep subtle fade.
            val edge = when {
                t < 0.06f -> t / 0.06f
                t > duration - 0.06f -> (duration - t) / 0.06f
                else -> 1f
            }
            (s3 * 0.38f * swell + claps * 0.22f) * edge
        }
    }

    /** Energetic crowd cheering + applause burst when Sheru wins. */
    private fun buildWinCheer(): ShortArray {
        val random = Random(9001L)
        var s1 = 0f
        var s2 = 0f
        val duration = 2.6f
        val clapTimes = List(42) { random.nextFloat() * 2.1f + 0.05f }
        return render(duration) { t ->
            val white = random.nextFloat() * 2f - 1f
            s1 = s1 * 0.68f + white * 0.32f
            s2 = s2 * 0.72f + s1 * 0.28f
            val attack = (t / 0.15f).coerceIn(0f, 1f)
            val tail = decay((t - 1.6f).coerceAtLeast(0f), 0.45f)
            var claps = 0f
            for (cStart in clapTimes) {
                val dt = t - cStart
                if (dt in 0f..0.08f) {
                    claps += s1 * decay(dt, 0.022f) * 0.55f
                }
            }
            val cheerTone = (sine(349f, t) * 0.06f + sine(440f, t) * 0.05f) *
                (0.5f + 0.5f * sin(2f * PI.toFloat() * 3f * t))
            (s2 * 0.55f + claps * 0.38f + cheerTone) * attack * tail
        }
    }

    /** Groove 1: Upbeat Latin Salsa rhythm + marimba melody (~3.6s). */
    private fun buildDanceSalsa(): ShortArray {
        val maraca = noise(2021L)
        val step = 0.225f
        val melody = listOf(523f, 659f, 784f, 659f, 880f, 784f, 659f, 587f, 523f, 659f, 784f, 1046f, 880f, 784f, 659f, 523f)
        return render(melody.size * step) { t ->
            val beatIdx = (t / step).toInt().coerceIn(0, melody.lastIndex)
            val dt = t - beatIdx * step
            val note = (sine(melody[beatIdx], dt) * 0.45f + sine(melody[beatIdx] * 2f, dt) * 0.12f) * decay(dt, 0.12f)
            val bassFreq = if (beatIdx % 2 == 0) 130.8f else 196.0f
            val bass = sine(bassFreq, dt) * decay(dt, 0.14f) * 0.45f
            val clave = if (beatIdx % 4 == 0 || beatIdx % 4 == 1 || beatIdx % 4 == 3) {
                sine(1650f, dt) * decay(dt, 0.018f) * 0.25f
            } else {
                0f
            }
            val shaker = maraca(t) * decay(dt, 0.04f) * 0.14f
            val fade = decay((t - (melody.size * step - 0.3f)).coerceAtLeast(0f), 0.15f)
            (note + bass + clave + shaker) * 0.72f * fade
        }
    }

    /** Groove 2: Punchy Hip Hop 808 kick + snare clap + synth riff (~3.6s). */
    private fun buildDanceHipHop(): ShortArray {
        val snareNoise = noise(3031L)
        val step = 0.225f
        val riff = listOf(220f, 0f, 261.6f, 293.7f, 329.6f, 0f, 293.7f, 261.6f, 220f, 0f, 329.6f, 392f, 329.6f, 293.7f, 261.6f, 220f)
        return render(riff.size * step) { t ->
            val beatIdx = (t / step).toInt().coerceIn(0, riff.lastIndex)
            val dt = t - beatIdx * step
            val kick = if (beatIdx % 4 == 0 || beatIdx % 8 == 5) {
                val f = 135f - 85f * (dt / 0.14f).coerceIn(0f, 1f)
                sine(f, dt) * decay(dt, 0.08f) * 0.75f
            } else {
                0f
            }
            val snare = if (beatIdx % 4 == 2) {
                (snareNoise(t) * 0.55f + sine(195f, dt) * 0.35f) * decay(dt, 0.055f)
            } else {
                snareNoise(t) * decay(dt, 0.018f) * 0.16f
            }
            val f = riff[beatIdx]
            val synth = if (f > 0f) {
                (sine(f, dt) * 0.4f + sine(f * 2f, dt) * 0.15f) * decay(dt, 0.14f)
            } else {
                0f
            }
            val fade = decay((t - (riff.size * step - 0.3f)).coerceAtLeast(0f), 0.15f)
            (kick + snare + synth) * 0.78f * fade
        }
    }

    /** Groove 3: Bouncy Disco / Party funk bassline + arpeggio (~3.6s). */
    private fun buildDanceDisco(): ShortArray {
        val hat = noise(4041L)
        val step = 0.20f
        val notes = listOf(440f, 554.4f, 659.3f, 880f, 659.3f, 554.4f, 440f, 587.3f, 440f, 554.4f, 659.3f, 880f, 987.8f, 880f, 659.3f, 554.4f, 440f, 659.3f)
        return render(notes.size * step) { t ->
            val idx = (t / step).toInt().coerceIn(0, notes.lastIndex)
            val dt = t - idx * step
            val kick = if (idx % 2 == 0) sine(110f - 60f * (dt / 0.1f).coerceIn(0f, 1f), dt) * decay(dt, 0.07f) * 0.6f else 0f
            val octaveBass = sine(if (idx % 2 == 0) 110f else 220f, dt) * decay(dt, 0.12f) * 0.42f
            val lead = sine(notes[idx], dt) * decay(dt, 0.11f) * 0.42f
            val openHat = if (idx % 2 == 1) hat(t) * decay(dt, 0.03f) * 0.2f else 0f
            val fade = decay((t - (notes.size * step - 0.3f)).coerceAtLeast(0f), 0.15f)
            (kick + octaveBass + lead + openHat) * 0.72f * fade
        }
    }

    /** Groove 4: Energetic Dhol / Bhangra dance rhythm + festive horn (~3.6s). */
    private fun buildDanceBhangra(): ShortArray {
        val snap = noise(5051L)
        val step = 0.22f
        val tumbi = listOf(587.3f, 659.3f, 740f, 659.3f, 587.3f, 740f, 880f, 740f, 587.3f, 659.3f, 740f, 880f, 987.8f, 880f, 740f, 587.3f)
        return render(tumbi.size * step) { t ->
            val idx = (t / step).toInt().coerceIn(0, tumbi.lastIndex)
            val dt = t - idx * step
            // Double dhol thump on downbeats
            val dhol1 = sine(95f - 30f * (dt / 0.1f).coerceIn(0f, 1f), dt) * decay(dt, 0.08f) * 0.6f
            val dt2 = dt - 0.10f
            val dhol2 = if (idx % 2 == 0 && dt2 >= 0f) sine(120f, dt2) * decay(dt2, 0.06f) * 0.45f else 0f
            val melody = (sine(tumbi[idx], dt) * 0.42f + sine(tumbi[idx] * 1.5f, dt) * 0.14f) * decay(dt, 0.11f)
            val clap = if (idx % 2 == 1) snap(t) * decay(dt, 0.025f) * 0.24f else 0f
            val fade = decay((t - (tumbi.size * step - 0.3f)).coerceAtLeast(0f), 0.15f)
            (dhol1 + dhol2 + melody + clap) * 0.75f * fade
        }
    }
}

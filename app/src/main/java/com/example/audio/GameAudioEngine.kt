package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural SFX + upbeat looping background arcade music synthesizer using AudioTrack.
 * Supports independent Music/SFX toggles and volume sliders with zero external audio files.
 */
class GameAudioEngine {

    @Volatile
    var enabled: Boolean = true // SFX toggle (preserved name)

    @Volatile
    var sfxVolume: Float = 0.85f

    @Volatile
    var musicEnabled: Boolean = true

    @Volatile
    var musicVolume: Float = 0.55f

    @Volatile
    private var appInForeground: Boolean = true

    @Volatile
    private var released: Boolean = false

    private val sampleRate = 22050
    private val executor = Executors.newFixedThreadPool(3)
    private var coinCombo = 0
    private var lastCoinTime = 0L

    private val musicThread: Thread

    init {
        musicThread = Thread({ runMusicLoop() }, "subway-music-loop").apply {
            isDaemon = true
            start()
        }
    }

    fun setForeground(foreground: Boolean) {
        appInForeground = foreground
    }

    private fun runMusicLoop() {
        // Sunny upbeat subway groove loop (~124 BPM, 4-bar chord progression: C - Am - F - G)
        val bassFreqs = doubleArrayOf(
            130.81, 130.81, 164.81, 130.81,
            110.00, 110.00, 130.81, 110.00,
            87.31,  87.31,  110.00, 130.81,
            98.00,  98.00,  123.47, 146.83
        )
        val leadFreqs = doubleArrayOf(
            523.25, 0.0,    659.25, 783.99,
            659.25, 0.0,    523.25, 440.00,
            523.25, 587.33, 659.25, 0.0,
            587.33, 523.25, 493.88, 392.00
        )
        val stepSamples = (sampleRate * 0.24).toInt() // ~240ms per 8th note
        val buf = ShortArray(stepSamples)

        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(stepSamples * 4)

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            track.play()
            var step = 0
            while (!released) {
                if (!musicEnabled || !appInForeground || musicVolume <= 0.01f) {
                    Thread.sleep(140L)
                    continue
                }
                val vol = musicVolume.coerceIn(0f, 1f) * 0.16f
                val bass = bassFreqs[step % bassFreqs.size]
                val lead = leadFreqs[step % leadFreqs.size]
                val isKick = (step % 4 == 0)
                val isHat = (step % 2 == 1)

                for (i in 0 until stepSamples) {
                    val t = i.toDouble() / sampleRate
                    val envBass = exp(-t * 9.0)
                    val bassSample = (sin(2.0 * PI * bass * t) + 0.3 * sin(4.0 * PI * bass * t)) * envBass * 0.52

                    val leadSample = if (lead > 0.0) {
                        val envLead = exp(-t * 6.5)
                        (sin(2.0 * PI * lead * t) * 0.65 + sin(4.0 * PI * lead * t) * 0.25) * envLead * 0.42
                    } else 0.0

                    val kick = if (isKick) {
                        sin(2.0 * PI * (120.0 * exp(-t * 28.0) + 42.0) * t) * exp(-t * 22.0) * 0.45
                    } else 0.0

                    val hat = if (isHat) {
                        (Random.nextDouble(-1.0, 1.0)) * exp(-t * 55.0) * 0.14
                    } else 0.0

                    val sample = (bassSample + leadSample + kick + hat) * vol
                    buf[i] = (sample.coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
                }
                track.write(buf, 0, stepSamples)
                step++
            }
        } catch (_: Throwable) {
            // Silently ignore on headless/JVM test environments where AudioTrack is unimplemented
        } finally {
            runCatching { track?.stop() }
            runCatching { track?.release() }
        }
    }

    private fun playPcm(samples: ShortArray) {
        if (!enabled || !appInForeground || sfxVolume <= 0.01f || released) return
        val gain = sfxVolume.coerceIn(0f, 1f)
        val scaled = if (gain >= 0.99f) samples else ShortArray(samples.size) { idx ->
            (samples[idx] * gain).toInt().coerceIn(-32768, 32767).toShort()
        }
        executor.execute {
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(scaled.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(scaled, 0, scaled.size)
                track.play()
                Thread.sleep((scaled.size * 1000L / sampleRate) + 40L)
                track.stop()
                track.release()
            }
        }
    }

    fun playCoin() {
        val now = System.currentTimeMillis()
        coinCombo = if (now - lastCoinTime < 480L) (coinCombo + 1).coerceAtMost(10) else 0
        lastCoinTime = now
        val pitchScale = 1f + coinCombo * 0.045f
        playPcm(buildToneSweep(0.11f, 880f * pitchScale, 1320f * pitchScale, 0.25f, 16f, 0.35f))
    }

    fun playKeyPickup() {
        val notes = floatArrayOf(783.99f, 1046.5f, 1567.98f)
        playArpeggio(notes, 0.07f, 0.26f)
    }

    fun playBoxPickup() {
        val notes = floatArrayOf(440f, 554.37f, 659.25f, 880f)
        playArpeggio(notes, 0.08f, 0.28f)
    }

    fun playBoxOpenFanfare() {
        val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f, 1318.5f)
        playArpeggio(notes, 0.09f, 0.30f)
    }

    fun playHeadstartRoar() {
        val n = (sampleRate * 0.55f).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = (1f - (t / 0.55f) * 0.6f).coerceIn(0f, 1f)
            val noise = Random.nextDouble(-1.0, 1.0) * 0.35
            val riser = sin(2.0 * PI * (180.0 + 780.0 * t / 0.55) * t) * 0.45
            out[i] = (((noise + riser) * env * 0.35).coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
        }
        playPcm(out)
    }

    fun playSwipe() {
        playPcm(buildNoiseSweep(0.08f, 0.14f, 20f))
    }

    fun playJump() {
        playPcm(buildToneSweep(0.16f, 260f, 640f, 0.24f, 9f, 0.2f))
    }

    fun playRoll() {
        playPcm(buildToneSweep(0.14f, 420f, 180f, 0.20f, 11f, 0.15f))
    }

    fun playPowerUp() {
        playArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), 0.075f, 0.25f)
    }

    fun playHoverboardStart() {
        playPcm(buildToneSweep(0.28f, 220f, 880f, 0.26f, 5.5f, 0.4f))
    }

    fun playHoverboardBreak() {
        val n = (sampleRate * 0.32f).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 8f)
            val noise = Random.nextDouble(-1.0, 1.0) * 0.55
            val drop = sin(2.0 * PI * (480.0 - 380.0 * t / 0.32) * t) * 0.45
            out[i] = (((noise + drop) * env * 0.35).coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
        }
        playPcm(out)
    }

    fun playPoliceWhistle() {
        val n = (sampleRate * 0.34f).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = when {
                t < 0.02f -> t / 0.02f
                t > 0.28f -> ((0.34f - t) / 0.06f).coerceAtLeast(0f)
                else -> 1f
            }
            val vibrato = sin(2.0 * PI * 28.0 * t) * 140.0
            val v = sin(2.0 * PI * (2450.0 + vibrato) * t) * env * 0.2
            out[i] = (v.coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
        }
        playPcm(out)
    }

    fun playTrainHorn() {
        val n = (sampleRate * 0.42f).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = when {
                t < 0.04f -> t / 0.04f
                t > 0.30f -> ((0.42f - t) / 0.12f).coerceAtLeast(0f)
                else -> 1f
            }
            val v = (
                sin(2.0 * PI * 220.0 * t) * 0.4 +
                    sin(2.0 * PI * 277.0 * t) * 0.35 +
                    sin(2.0 * PI * 440.0 * t) * 0.25
                ) * env * 0.22
            out[i] = (v.coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
        }
        playPcm(out)
    }

    fun playStumble() {
        val n = (sampleRate * 0.19f).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 14f)
            val thud = sin(2.0 * PI * (150.0 - 80.0 * t / 0.19) * t)
            val noise = Random.nextDouble(-1.0, 1.0) * 0.3
            out[i] = (((thud * 0.7 + noise) * env * 0.38).coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
        }
        playPcm(out)
    }

    fun playCrash() {
        val n = (sampleRate * 0.42f).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 7f)
            val boom = sin(2.0 * PI * (120.0 - 80.0 * t / 0.42) * t) * 0.65
            val crunch = Random.nextDouble(-1.0, 1.0) * 0.55
            out[i] = (((boom + crunch) * env * 0.42).coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
        }
        playPcm(out)
    }

    fun playCountdownTick(go: Boolean) {
        val freq = if (go) 1046.5f else 523.25f
        playPcm(buildToneSweep(if (go) 0.22f else 0.12f, freq, freq * 1.04f, 0.24f, 8f, 0.25f))
    }

    private fun playArpeggio(notes: FloatArray, noteDur: Float, vol: Float) {
        val noteLen = (sampleRate * noteDur).toInt()
        val out = ShortArray(noteLen * notes.size)
        notes.forEachIndexed { idx, freq ->
            for (i in 0 until noteLen) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * 9f)
                val v = (sin(2.0 * PI * freq * t) + 0.35 * sin(4.0 * PI * freq * t)) * env * vol
                out[idx * noteLen + i] = (v.coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
            }
        }
        playPcm(out)
    }

    private fun buildToneSweep(
        durationSec: Float,
        startFreq: Float,
        endFreq: Float,
        volume: Float,
        decay: Float,
        overtone: Float
    ): ShortArray {
        val n = (sampleRate * durationSec).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val progress = t / durationSec
            val freq = startFreq + (endFreq - startFreq) * progress
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * decay)
            val wave = sin(phase) + overtone * sin(phase * 2.0)
            out[i] = ((wave * env * volume).coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
        }
        return out
    }

    private fun buildNoiseSweep(durationSec: Float, volume: Float, decay: Float): ShortArray {
        val n = (sampleRate * durationSec).toInt()
        val out = ShortArray(n)
        var last = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * decay)
            val raw = Random.nextDouble(-1.0, 1.0)
            last = last * 0.72 + raw * 0.28
            out[i] = ((last * env * volume).coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
        }
        return out
    }

    fun release() {
        released = true
        musicThread.interrupt()
        executor.shutdownNow()
    }
}

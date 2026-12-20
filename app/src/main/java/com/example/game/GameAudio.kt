package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Ultra-lightweight procedural SFX synthesizer (web thwip, jump, web-zip, impact, rift seal, damage)
 * with zero external audio files required.
 */
class GameAudio {
    private val sampleRate = 22050
    private val pool = Executors.newSingleThreadExecutor()

    @Volatile
    var muted: Boolean = false

    private val thwipSamples: ShortArray = buildThwip()
    private val jumpSamples: ShortArray = buildToneSweep(210f, 520f, 0.14f, 0.28f)
    private val zipSamples: ShortArray = buildZip()
    private val hitSamples: ShortArray = buildHit()
    private val punchSamples: ShortArray = buildToneSweep(190f, 65f, 0.11f, 0.58f)
    private val riftSealSamples: ShortArray = buildRiftSeal()
    private val hurtSamples: ShortArray = buildToneSweep(165f, 75f, 0.20f, 0.36f)
    private val victorySamples: ShortArray = buildVictory()

    fun playThwip() = play(thwipSamples)
    fun playJump() = play(jumpSamples)
    fun playZip() = play(zipSamples)
    fun playHit() = play(hitSamples)
    fun playPunch() = play(punchSamples)
    fun playBossDefeated() = play(riftSealSamples)
    fun playHurt() = play(hurtSamples)
    fun playVictory() = play(victorySamples)

    private fun play(samples: ShortArray) {
        if (muted) return
        pool.execute {
            try {
                val byteSize = samples.size * 2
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
                    .setBufferSizeInBytes(byteSize.coerceAtLeast(4096))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep((samples.size * 1000L / sampleRate) + 30L)
                track.release()
            } catch (_: Throwable) {
                // Gracefully ignore audio errors on headless emulators
            }
        }
    }

    fun release() {
        pool.shutdownNow()
    }

    private fun buildThwip(): ShortArray {
        val len = (sampleRate * 0.16f).toInt()
        val out = ShortArray(len)
        val rng = Random(7)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val p = i.toFloat() / len
            val env = exp(-t * 22f) * (1f - exp(-t * 260f))
            val sweep = sin(2.0 * PI * (1350.0 - p * 1020.0) * t).toFloat()
            val hiss = (rng.nextFloat() * 2f - 1f) * 0.55f
            val s = (sweep * 0.5f + hiss * 0.5f) * env * 0.55f
            out[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun buildZip(): ShortArray {
        val len = (sampleRate * 0.22f).toInt()
        val out = ShortArray(len)
        val rng = Random(13)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val p = i.toFloat() / len
            val env = exp(-t * 10f) * (1f - exp(-t * 180f))
            val sweep = sin(2.0 * PI * (420.0 + p * 840.0) * t).toFloat()
            val air = (rng.nextFloat() * 2f - 1f) * 0.35f
            val s = (sweep * 0.6f + air * 0.4f) * env * 0.52f
            out[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun buildHit(): ShortArray {
        val len = (sampleRate * 0.13f).toInt()
        val out = ShortArray(len)
        val rng = Random(29)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 32f)
            val thump = sin(2.0 * PI * (240.0 - t * 900.0) * t).toFloat()
            val crack = (rng.nextFloat() * 2f - 1f) * 0.6f
            val s = (thump * 0.6f + crack * 0.4f) * env * 0.65f
            out[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun buildToneSweep(f0: Float, f1: Float, dur: Float, vol: Float): ShortArray {
        val len = (sampleRate * dur).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val p = i.toFloat() / len
            val freq = f0 + (f1 - f0) * p
            val env = exp(-t * 12f) * (1f - exp(-t * 220f))
            val s = sin(2.0 * PI * freq * t).toFloat() * env * vol
            out[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun buildRiftSeal(): ShortArray {
        val len = (sampleRate * 0.55f).toInt()
        val out = ShortArray(len)
        val notes = floatArrayOf(392f, 523.25f, 659.25f, 783.99f)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 3.8f) * (1f - exp(-t * 100f))
            var sum = 0f
            for (k in notes.indices) {
                val start = k * 0.06f
                if (t >= start) {
                    sum += sin(2.0 * PI * notes[k] * (t - start)).toFloat() * 0.25f
                }
            }
            out[i] = ((sum * env * 0.72f).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun buildVictory(): ShortArray {
        val len = (sampleRate * 0.85f).toInt()
        val out = ShortArray(len)
        val notes = floatArrayOf(261.63f, 329.63f, 392f, 523.25f, 659.25f)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 2.2f) * (1f - exp(-t * 80f))
            var sum = 0f
            for (k in notes.indices) {
                val start = k * 0.08f
                if (t >= start) {
                    sum += sin(2.0 * PI * notes[k] * (t - start)).toFloat() * 0.22f
                }
            }
            out[i] = ((sum * env * 0.78f).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}

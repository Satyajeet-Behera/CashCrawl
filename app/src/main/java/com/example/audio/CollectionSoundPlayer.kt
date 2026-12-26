package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Clean audio interface triggered when money, boost, or elimination events occur during gameplay.
 */
interface SoundFeedbackPlayer {
    fun setSfxEnabled(enabled: Boolean)
    fun playMoneyCollected(maxCashValue: Long)
    fun playBoostStarted()
    fun playBoostStopped()
    fun playElimination(isPlayer: Boolean)
    fun release()
}

/**
 * Pleasant, low-overhead synthesized arcade chime player using pre-computed PCM buffers.
 * Plays gentle bright chimes for coins/cash, soft whoosh chimes for two-finger boost,
 * and crisp impact cues for worm eliminations while respecting the SFX setting.
 */
class AndroidCollectionSoundPlayer : SoundFeedbackPlayer {

    @Volatile
    private var sfxEnabled: Boolean = true

    @Volatile
    private var released: Boolean = false

    @Volatile
    private var lastPlayedAtMs: Long = 0L

    private val executor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "CashCrawlSfx").apply { isDaemon = true }
    }

    private val coinChimePcm: ShortArray by lazy {
        synthesizeArpeggio(
            frequenciesHz = floatArrayOf(987.77f, 1318.51f),
            noteDurationSec = 0.048f,
            amplitude = 0.20f,
        )
    }

    private val cashStackChimePcm: ShortArray by lazy {
        synthesizeArpeggio(
            frequenciesHz = floatArrayOf(880f, 1174.66f, 1567.98f),
            noteDurationSec = 0.050f,
            amplitude = 0.23f,
        )
    }

    private val jackpotChimePcm: ShortArray by lazy {
        synthesizeArpeggio(
            frequenciesHz = floatArrayOf(783.99f, 987.77f, 1318.51f, 1567.98f),
            noteDurationSec = 0.052f,
            amplitude = 0.25f,
        )
    }

    private val boostStartPcm: ShortArray by lazy {
        synthesizeArpeggio(
            frequenciesHz = floatArrayOf(440f, 587.33f, 880f),
            noteDurationSec = 0.040f,
            amplitude = 0.16f,
        )
    }

    private val boostStopPcm: ShortArray by lazy {
        synthesizeArpeggio(
            frequenciesHz = floatArrayOf(587.33f, 440f),
            noteDurationSec = 0.036f,
            amplitude = 0.12f,
        )
    }

    private val npcEliminatedPcm: ShortArray by lazy {
        synthesizeArpeggio(
            frequenciesHz = floatArrayOf(523.25f, 783.99f, 1046.50f),
            noteDurationSec = 0.060f,
            amplitude = 0.24f,
        )
    }

    private val playerEliminatedPcm: ShortArray by lazy {
        synthesizeArpeggio(
            frequenciesHz = floatArrayOf(392.00f, 311.13f, 220.00f),
            noteDurationSec = 0.085f,
            amplitude = 0.24f,
        )
    }

    override fun setSfxEnabled(enabled: Boolean) {
        sfxEnabled = enabled
    }

    override fun playMoneyCollected(maxCashValue: Long) {
        if (!sfxEnabled || released || maxCashValue <= 0L) return

        val now = System.currentTimeMillis()
        if (now - lastPlayedAtMs < MIN_SFX_INTERVAL_MS && maxCashValue < 15L) return
        lastPlayedAtMs = now

        val pcm = when {
            maxCashValue >= 40L -> jackpotChimePcm
            maxCashValue >= 5L -> cashStackChimePcm
            else -> coinChimePcm
        }
        dispatchPcm(pcm)
    }

    override fun playBoostStarted() {
        if (!sfxEnabled || released) return
        dispatchPcm(boostStartPcm)
    }

    override fun playBoostStopped() {
        if (!sfxEnabled || released) return
        dispatchPcm(boostStopPcm)
    }

    override fun playElimination(isPlayer: Boolean) {
        if (!sfxEnabled || released) return
        dispatchPcm(if (isPlayer) playerEliminatedPcm else npcEliminatedPcm)
    }

    private fun dispatchPcm(pcm: ShortArray) {
        try {
            executor.execute {
                playPcmBuffer(pcm)
            }
        } catch (_: Throwable) {
            // Ignore rejected tasks during teardown
        }
    }

    override fun release() {
        released = true
        executor.shutdownNow()
    }

    private fun playPcmBuffer(pcm: ShortArray) {
        if (released || !sfxEnabled) return
        val byteCount = pcm.size * 2
        var track: AudioTrack? = null
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE_HZ)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            track = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(byteCount)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                AudioTrack(
                    attrs,
                    format,
                    byteCount,
                    AudioTrack.MODE_STATIC,
                    0,
                )
            }

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                return
            }

            track.write(pcm, 0, pcm.size)
            track.play()
            val playbackMs = ((pcm.size.toFloat() / SAMPLE_RATE_HZ) * 1000f).toLong() + 20L
            Thread.sleep(playbackMs)
        } catch (_: Throwable) {
            // Audio hardware may be unavailable in headless tests
        } finally {
            try {
                track?.stop()
            } catch (_: Throwable) {
            }
            try {
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun synthesizeArpeggio(
        frequenciesHz: FloatArray,
        noteDurationSec: Float,
        amplitude: Float,
    ): ShortArray {
        val samplesPerNote = (SAMPLE_RATE_HZ * noteDurationSec).toInt().coerceAtLeast(1)
        val totalSamples = samplesPerNote * frequenciesHz.size
        val out = ShortArray(totalSamples)

        for (n in frequenciesHz.indices) {
            val freq = frequenciesHz[n]
            val offset = n * samplesPerNote
            for (i in 0 until samplesPerNote) {
                val t = i.toFloat() / SAMPLE_RATE_HZ
                val progress = i.toFloat() / samplesPerNote
                val attack = (progress / 0.08f).coerceIn(0f, 1f)
                val decay = exp((-4.8f * progress).toDouble()).toFloat()
                val fundamental = sin(2.0 * PI * freq * t).toFloat()
                val overtone = 0.25f * sin(2.0 * PI * (freq * 2.0) * t).toFloat()
                val sample = ((fundamental + overtone) * attack * decay * amplitude)
                    .coerceIn(-0.95f, 0.95f)
                out[offset + i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }

    companion object {
        private const val SAMPLE_RATE_HZ = 22_050
        private const val MIN_SFX_INTERVAL_MS = 55L
    }
}

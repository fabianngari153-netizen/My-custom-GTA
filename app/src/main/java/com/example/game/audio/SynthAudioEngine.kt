package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SynthAudioEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var enabled: Boolean = true

    private var lastBumpMs = 0L
    private var lastSirenMs = 0L

    fun playPickup() {
        if (!enabled) return
        playToneSequence(listOf(660.0 to 0.06, 988.0 to 0.11), volume = 0.22f)
    }

    fun playTurbo() {
        if (!enabled) return
        playSweep(startHz = 180.0, endHz = 780.0, durationSec = 0.22, volume = 0.18f, noiseMix = 0.22f)
    }

    fun playStuntLaunch() {
        if (!enabled) return
        playSweep(startHz = 240.0, endHz = 1040.0, durationSec = 0.28, volume = 0.2f, noiseMix = 0.08f)
    }

    fun playBump(intensity: Float = 0.7f) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastBumpMs < 130L) return
        lastBumpMs = now
        val v = (0.14f + intensity.coerceIn(0f, 1f) * 0.18f)
        playSweep(startHz = 135.0, endHz = 48.0, durationSec = 0.12, volume = v, noiseMix = 0.35f)
    }

    fun playEmp() {
        if (!enabled) return
        playSweep(startHz = 920.0, endHz = 110.0, durationSec = 0.34, volume = 0.26f, noiseMix = 0.18f)
    }

    fun playEnterCar() {
        if (!enabled) return
        playToneSequence(listOf(160.0 to 0.06, 210.0 to 0.09), volume = 0.2f)
    }

    fun playRepaint() {
        if (!enabled) return
        playToneSequence(listOf(523.0 to 0.07, 659.0 to 0.07, 784.0 to 0.07, 1046.0 to 0.15), volume = 0.2f)
    }

    fun playSirenChirp() {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastSirenMs < 2400L) return
        lastSirenMs = now
        playSweep(startHz = 620.0, endHz = 940.0, durationSec = 0.24, volume = 0.08f, noiseMix = 0.0f)
    }

    fun playJobComplete() {
        if (!enabled) return
        playToneSequence(
            listOf(523.25 to 0.09, 659.25 to 0.09, 783.99 to 0.09, 1046.5 to 0.22),
            volume = 0.26f
        )
    }

    fun playBusted() {
        if (!enabled) return
        playToneSequence(listOf(330.0 to 0.16, 261.6 to 0.18, 196.0 to 0.28), volume = 0.25f)
    }

    private fun playToneSequence(notes: List<Pair<Double, Double>>, volume: Float) {
        scope.launch {
            val totalSamples = notes.sumOf { (it.second * sampleRate).toInt() }
            if (totalSamples <= 0) return@launch
            val pcm = ShortArray(totalSamples)
            var cursor = 0
            for ((freq, dur) in notes) {
                val count = (dur * sampleRate).toInt()
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val env = exp(-4.5 * i.toDouble() / count.coerceAtLeast(1))
                    val sample = sin(2.0 * PI * freq * t) * env * volume
                    pcm[cursor++] = (sample * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
                }
            }
            writePcm(pcm)
        }
    }

    private fun playSweep(
        startHz: Double,
        endHz: Double,
        durationSec: Double,
        volume: Float,
        noiseMix: Float
    ) {
        scope.launch {
            val count = (durationSec * sampleRate).toInt()
            if (count <= 0) return@launch
            val pcm = ShortArray(count)
            var phase = 0.0
            var noiseState = 1337
            for (i in 0 until count) {
                val p = i.toDouble() / count
                val freq = startHz + (endHz - startHz) * p
                phase += 2.0 * PI * freq / sampleRate
                noiseState = noiseState * 1103515245 + 12345
                val noise = ((noiseState shr 16) and 0x7FFF) / 16384.0 - 1.0
                val env = (1.0 - p) * (1.0 - p * 0.25)
                val sig = (sin(phase) * (1.0 - noiseMix) + noise * noiseMix) * env * volume
                pcm[i] = (sig * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
            }
            writePcm(pcm)
        }
    }

    private fun writePcm(pcm: ShortArray) {
        try {
            val bytes = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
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
                .setBufferSizeInBytes(bytes.coerceAtLeast(2048))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(((pcm.size.toLong() * 1000L) / sampleRate) + 40L)
            track.stop()
            track.release()
        } catch (_: Exception) {
            // Gracefully ignore audio errors on headless/restricted environments
        }
    }

    fun release() {
        scope.cancel()
    }
}

package com.focusflow.app.service

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.focusflow.app.data.SoundTrackId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Offline stereo DSP sound synthesizer for science-backed focus sounds.
 * Zero external audio files or internet streaming required.
 */
object FocusAudioEngine {
    private const val SAMPLE_RATE = 44100
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var playJob: Job? = null
    private var currentTrack: SoundTrackId = SoundTrackId.NONE
    @Volatile private var volume: Float = 0.45f

    fun setVolume(v: Float) {
        volume = v.coerceIn(0f, 1f)
    }

    fun play(track: SoundTrackId, vol: Float) {
        volume = vol.coerceIn(0f, 1f)
        if (track == SoundTrackId.NONE) {
            stop()
            return
        }
        if (track == currentTrack && playJob?.isActive == true) {
            return
        }
        stop()
        currentTrack = track
        playJob = scope.launch {
            runSynthLoop(track)
        }
    }

    fun stop() {
        currentTrack = SoundTrackId.NONE
        playJob?.cancel()
        playJob = null
    }

    fun isPlaying(): Boolean = currentTrack != SoundTrackId.NONE && playJob?.isActive == true

    private suspend fun kotlinx.coroutines.CoroutineScope.runSynthLoop(track: SoundTrackId) {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)
        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        val frames = 2048
        val buffer = ShortArray(frames * 2)
        val rng = Random(42)

        // Filter states
        var b0 = 0.0; var b1 = 0.0; var b2 = 0.0
        var brownL = 0.0; var brownR = 0.0
        var lpL = 0.0; var lpR = 0.0
        var phaseL = 0.0; var phaseR = 0.0
        var padTime = 0.0

        audioTrack.play()
        try {
            while (isActive) {
                val vol = volume
                for (i in 0 until frames) {
                    val samplePair: Pair<Double, Double> = when (track) {
                        SoundTrackId.WHITE_NOISE -> {
                            val wL = rng.nextDouble(-1.0, 1.0) * 0.25
                            val wR = rng.nextDouble(-1.0, 1.0) * 0.25
                            lpL += 0.16 * (wL - lpL)
                            lpR += 0.16 * (wR - lpR)
                            lpL to lpR
                        }
                        SoundTrackId.BROWN_NOISE -> {
                            brownL = (brownL + rng.nextDouble(-0.04, 0.04)).coerceIn(-1.0, 1.0) * 0.996
                            brownR = (brownR + rng.nextDouble(-0.04, 0.04)).coerceIn(-1.0, 1.0) * 0.996
                            (brownL * 0.55) to (brownR * 0.55)
                        }
                        SoundTrackId.RAIN -> {
                            val white = rng.nextDouble(-1.0, 1.0)
                            b0 = 0.997 * b0 + white * 0.029
                            b1 = 0.985 * b1 + white * 0.032
                            b2 = 0.950 * b2 + white * 0.048
                            val pink = (b0 + b1 + b2 + white * 0.02) * 0.35
                            val swell = 0.8 + 0.2 * sin(padTime * 0.35)
                            val drop = if (rng.nextInt(4500) == 0) rng.nextDouble(0.12, 0.28) else 0.0
                            lpL += 0.22 * ((pink * swell + drop) - lpL)
                            lpR += 0.20 * ((pink * swell + rng.nextDouble(-0.03, 0.03)) - lpR)
                            padTime += 1.0 / SAMPLE_RATE
                            lpL to lpR
                        }
                        SoundTrackId.LOFI_PAD -> {
                            val chordStep = ((padTime / 8.0).toInt()) % 4
                            val freqs = when (chordStep) {
                                0 -> doubleArrayOf(174.61, 220.00, 261.63, 329.63) // Fmaj7
                                1 -> doubleArrayOf(146.83, 174.61, 220.00, 261.63) // Dm7
                                2 -> doubleArrayOf(196.00, 246.94, 293.66, 349.23) // G7 soft
                                else -> doubleArrayOf(130.81, 164.81, 196.00, 246.94) // Cmaj7
                            }
                            val breath = 0.65 + 0.35 * sin(padTime * 0.45)
                            val fadePos = (padTime % 8.0)
                            val env = when {
                                fadePos < 1.2 -> fadePos / 1.2
                                fadePos > 6.8 -> (8.0 - fadePos) / 1.2
                                else -> 1.0
                            }.coerceIn(0.0, 1.0)
                            var sL = 0.0
                            var sR = 0.0
                            for (idx in freqs.indices) {
                                val f = freqs[idx]
                                val detune = if (idx % 2 == 0) 0.4 else -0.4
                                sL += sin(2.0 * PI * f * padTime) * 0.08
                                sR += sin(2.0 * PI * (f + detune) * padTime) * 0.08
                            }
                            val vinyl = rng.nextDouble(-0.008, 0.008)
                            padTime += 1.0 / SAMPLE_RATE
                            (sL * env * breath + vinyl) to (sR * env * breath + vinyl)
                        }
                        SoundTrackId.SPACE_DRONE -> {
                            val d1 = sin(2.0 * PI * 65.41 * padTime) * 0.22 // C2
                            val d2 = sin(2.0 * PI * 98.00 * padTime) * 0.14 // G2
                            val d3 = sin(2.0 * PI * 130.81 * padTime + sin(padTime * 0.2) * 0.5) * 0.10
                            val shimmer = sin(2.0 * PI * 261.63 * padTime) * (0.03 + 0.02 * sin(padTime * 0.17))
                            val lfo = 0.72 + 0.28 * sin(padTime * 0.12)
                            padTime += 1.0 / SAMPLE_RATE
                            ((d1 + d2 + d3 + shimmer) * lfo) to ((d1 + d2 * 0.95 + d3 + shimmer * 1.1) * lfo)
                        }
                        SoundTrackId.BINAURAL_GAMMA -> {
                            val base = 200.0
                            phaseL += (2.0 * PI * base) / SAMPLE_RATE
                            phaseR += (2.0 * PI * (base + 40.0)) / SAMPLE_RATE
                            if (phaseL > 2.0 * PI) phaseL -= 2.0 * PI
                            if (phaseR > 2.0 * PI) phaseR -= 2.0 * PI
                            val bed = sin(2.0 * PI * 100.0 * padTime) * 0.06
                            padTime += 1.0 / SAMPLE_RATE
                            (sin(phaseL) * 0.22 + bed) to (sin(phaseR) * 0.22 + bed)
                        }
                        SoundTrackId.BINAURAL_ALPHA -> {
                            val base = 220.0
                            phaseL += (2.0 * PI * base) / SAMPLE_RATE
                            phaseR += (2.0 * PI * (base + 10.0)) / SAMPLE_RATE
                            if (phaseL > 2.0 * PI) phaseL -= 2.0 * PI
                            if (phaseR > 2.0 * PI) phaseR -= 2.0 * PI
                            val bed = sin(2.0 * PI * 110.0 * padTime) * 0.05
                            padTime += 1.0 / SAMPLE_RATE
                            (sin(phaseL) * 0.22 + bed) to (sin(phaseR) * 0.22 + bed)
                        }
                        SoundTrackId.NONE -> 0.0 to 0.0
                    }

                    val outL = (samplePair.first * vol * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    val outR = (samplePair.second * vol * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    buffer[i * 2] = outL.toShort()
                    buffer[i * 2 + 1] = outR.toShort()
                }
                audioTrack.write(buffer, 0, buffer.size)
            }
        } finally {
            runCatching {
                audioTrack.pause()
                audioTrack.flush()
                audioTrack.stop()
                audioTrack.release()
            }
        }
    }
}

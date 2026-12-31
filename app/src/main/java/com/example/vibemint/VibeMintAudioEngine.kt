package com.example.vibemint

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

object VibeMintDsp {
    const val SAMPLE_RATE = 22050

    fun computeSpectrumSnapshot(
        preset: AmbientPreset,
        timeSec: Double,
        intensity: Float,
        activeGain: Float,
        bandCount: Int = 24
    ): List<Float> {
        val effGain = activeGain.coerceIn(0f, 1f)
        val effIntensity = intensity.coerceIn(0.25f, 1f)
        val beatHz = preset.tempoBpm / 60.0
        val pulse = (0.5 + 0.5 * sin(2.0 * PI * beatHz * timeSec)).toFloat()
        return List(bandCount) { idx ->
            val norm = idx.toFloat() / (bandCount - 1).coerceAtLeast(1)
            val rolloff = (1f - norm * (0.42f + preset.warmth * 0.34f)).coerceIn(0.18f, 1f)
            val waveA = abs(sin(timeSec * (1.7 + idx * 0.31))).toFloat()
            val waveB = abs(sin(timeSec * (0.85 + preset.harmonicRatios[idx % preset.harmonicRatios.size]))).toFloat()
            val raw = (0.14f + 0.52f * waveA * rolloff + 0.24f * waveB * pulse) * effIntensity * (0.24f + 0.76f * effGain)
            raw.coerceIn(0.05f, 1f)
        }
    }

    fun synthChapterSample(preset: AmbientPreset, t: Double, intensity: Float): Double {
        val f0 = preset.baseFreqHz.toDouble()
        val lfo = 0.74 + 0.26 * sin(2.0 * PI * 0.12 * t)
        val beatEnv = 0.62 + 0.38 * sin(2.0 * PI * (preset.tempoBpm / 120.0) * t)
        var acc = 0.0
        preset.harmonicRatios.forEachIndexed { idx, ratio ->
            val weight = when (idx) {
                0 -> 0.46
                1 -> 0.24 * intensity
                2 -> 0.17 * intensity
                else -> 0.11 * intensity * (1.15 - preset.warmth * 0.38)
            }
            val shimmer = 1.0 + (idx - 1) * 0.0017 * sin(0.38 * t)
            acc += weight * sin(2.0 * PI * (f0 * ratio * shimmer) * t)
        }
        return acc * 0.36 * lfo * (0.76 + 0.24 * beatEnv)
    }
}

/**
 * Isolated adaptive soundtrack synthesizer synchronized to the 11 chapters of vibeMINT 3.
 * Never modifies EssntPlaybackService, PlayerScreen, or the user's playback queue.
 */
class VibeMintAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var ambientJob: Job? = null
    private var audioTrack: AudioTrack? = null

    @Volatile private var currentPreset: AmbientPreset = AmbientPreset.CINEMATIC_OPENING
    @Volatile private var targetPreset: AmbientPreset = AmbientPreset.CINEMATIC_OPENING
    @Volatile private var transitionBlend: Float = 1f
    @Volatile private var volume: Float = 0.56f
    @Volatile private var intensity: Float = 0.76f
    @Volatile private var isMuted: Boolean = false
    @Volatile private var isPlaying: Boolean = true
    @Volatile private var isVoiceSpeaking: Boolean = false
    @Volatile private var chimeSamplesLeft: Int = 0

    private val _spectrumBands = MutableStateFlow(List(24) { 0.14f })
    val spectrumBands: StateFlow<List<Float>> = _spectrumBands.asStateFlow()

    fun startLoop() {
        if (ambientJob?.isActive == true) return
        ambientJob = scope.launch {
            val sampleRate = VibeMintDsp.SAMPLE_RATE
            val chunkSamples = 1024
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(chunkSamples * 4)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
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
            }.getOrNull()

            audioTrack = track
            runCatching { track?.play() }

            val pcm = ShortArray(chunkSamples)
            var sampleClock = 0L
            var smoothedGain = 0f

            while (isActive) {
                val targetGain = when {
                    isMuted || !isPlaying -> 0f
                    isVoiceSpeaking -> volume * 0.24f
                    else -> volume * 0.58f
                }.coerceIn(0f, 0.85f)

                if (transitionBlend < 1f) {
                    transitionBlend = (transitionBlend + 0.03f).coerceAtMost(1f)
                    if (transitionBlend >= 1f) currentPreset = targetPreset
                }

                val presetA = currentPreset
                val presetB = targetPreset
                val blend = transitionBlend
                val effIntensity = intensity.coerceIn(0.25f, 1f)

                for (i in 0 until chunkSamples) {
                    smoothedGain += (targetGain - smoothedGain) * 0.0045f
                    val t = sampleClock / sampleRate.toDouble()
                    val sigA = VibeMintDsp.synthChapterSample(presetA, t, effIntensity)
                    val sigB = if (blend < 1f) VibeMintDsp.synthChapterSample(presetB, t, effIntensity) else sigA
                    var mixed = sigA * (1.0 - blend) + sigB * blend

                    if (chimeSamplesLeft > 0) {
                        val chimeT = (15000 - chimeSamplesLeft) / sampleRate.toDouble()
                        val env = exp(-chimeT * 5.0)
                        mixed += 0.20 * env * (sin(2.0 * PI * 587.33 * chimeT) + 0.5 * sin(2.0 * PI * 880.0 * chimeT))
                        chimeSamplesLeft--
                    }

                    val out = (mixed * smoothedGain).coerceIn(-0.95, 0.95)
                    pcm[i] = (out * 32767.0).toInt().toShort()
                    sampleClock++
                }

                _spectrumBands.value = VibeMintDsp.computeSpectrumSnapshot(
                    preset = targetPreset,
                    timeSec = sampleClock / sampleRate.toDouble(),
                    intensity = effIntensity,
                    activeGain = if (isPlaying) smoothedGain.coerceAtLeast(0.22f) else 0.12f
                )

                if (track != null) {
                    runCatching { track.write(pcm, 0, pcm.size) }
                } else {
                    delay(42L)
                }
            }
        }
    }

    fun setChapterPreset(preset: AmbientPreset, playChime: Boolean = true) {
        if (targetPreset == preset) return
        currentPreset = targetPreset
        targetPreset = preset
        transitionBlend = 0f
        if (playChime && !isMuted && isPlaying) {
            chimeSamplesLeft = 15000
        }
    }

    fun updateControls(volume: Float, intensity: Float, muted: Boolean) {
        this.volume = volume.coerceIn(0f, 1f)
        this.intensity = intensity.coerceIn(0.25f, 1f)
        this.isMuted = muted
    }

    fun setPlaying(playing: Boolean) {
        this.isPlaying = playing
    }

    fun setVoiceSpeaking(speaking: Boolean) {
        this.isVoiceSpeaking = speaking
    }

    fun release() {
        ambientJob?.cancel()
        runCatching {
            audioTrack?.stop()
            audioTrack?.release()
        }
        audioTrack = null
        scope.cancel()
    }
}

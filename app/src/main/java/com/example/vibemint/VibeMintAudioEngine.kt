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
            val rolloff = (1f - norm * (0.38f + preset.warmth * 0.30f)).coerceIn(0.22f, 1f)
            val waveA = abs(sin(timeSec * (2.1 + idx * 0.34))).toFloat()
            val waveB = abs(sin(timeSec * (1.05 + preset.harmonicRatios[idx % preset.harmonicRatios.size]))).toFloat()
            val raw = (0.16f + 0.54f * waveA * rolloff + 0.26f * waveB * pulse) * effIntensity * (0.28f + 0.72f * effGain)
            raw.coerceIn(0.06f, 1f)
        }
    }

    fun synthChapterSample(preset: AmbientPreset, t: Double, intensity: Float): Double {
        val f0 = preset.baseFreqHz.toDouble()
        val lfo = 0.74 + 0.26 * sin(2.0 * PI * 0.14 * t)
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
        return acc * 0.34 * lfo * (0.76 + 0.24 * beatEnv)
    }
}

/**
 * Pure instrumental transition & visual spectrum engine for vibeMIT 4.
 * ZERO AI voice, ZERO TextToSpeech, ZERO spoken audio.
 * Mutes synthetic bed completely whenever a real user song is actively playing.
 */
class VibeMintAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var ambientJob: Job? = null
    private var audioTrack: AudioTrack? = null

    @Volatile private var currentPreset: AmbientPreset = AmbientPreset.CINEMATIC_OPENING
    @Volatile private var targetPreset: AmbientPreset = AmbientPreset.CINEMATIC_OPENING
    @Volatile private var transitionBlend: Float = 1f
    @Volatile private var volume: Float = 0.58f
    @Volatile private var intensity: Float = 0.80f
    @Volatile private var isMuted: Boolean = false
    @Volatile private var isPlaying: Boolean = true
    @Volatile private var realTrackActive: Boolean = false
    @Volatile private var chimeSamplesLeft: Int = 0

    private val _spectrumBands = MutableStateFlow(List(24) { 0.16f })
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
                // Only produce instrumental fallback audio when NO real user song is playing;
                // otherwise keep bed at 0 so the user's real song is the sole soundtrack.
                val targetGain = when {
                    isMuted || !isPlaying -> 0f
                    realTrackActive -> 0f
                    else -> volume * 0.42f
                }.coerceIn(0f, 0.72f)

                if (transitionBlend < 1f) {
                    transitionBlend = (transitionBlend + 0.03f).coerceAtMost(1f)
                    if (transitionBlend >= 1f) currentPreset = targetPreset
                }

                val presetA = currentPreset
                val presetB = targetPreset
                val blend = transitionBlend
                val effIntensity = intensity.coerceIn(0.25f, 1f)

                for (i in 0 until chunkSamples) {
                    smoothedGain += (targetGain - smoothedGain) * 0.006f
                    val t = sampleClock / sampleRate.toDouble()
                    val sigA = VibeMintDsp.synthChapterSample(presetA, t, effIntensity)
                    val sigB = if (blend < 1f) VibeMintDsp.synthChapterSample(presetB, t, effIntensity) else sigA
                    var mixed = (sigA * (1.0 - blend) + sigB * blend) * smoothedGain

                    if (chimeSamplesLeft > 0 && !isMuted && isPlaying) {
                        val chimeT = (12000 - chimeSamplesLeft) / sampleRate.toDouble()
                        val env = exp(-chimeT * 6.5)
                        val chimeScale = if (realTrackActive) 0.09 else 0.14
                        mixed += chimeScale * volume * env * (sin(2.0 * PI * 523.25 * chimeT) + 0.45 * sin(2.0 * PI * 783.99 * chimeT))
                        chimeSamplesLeft--
                    }

                    val out = mixed.coerceIn(-0.95, 0.95)
                    pcm[i] = (out * 32767.0).toInt().toShort()
                    sampleClock++
                }

                val visualGain = if (isPlaying) {
                    if (realTrackActive) (0.78f * volume.coerceAtLeast(0.45f)) else smoothedGain.coerceAtLeast(0.35f)
                } else {
                    0.12f
                }

                _spectrumBands.value = VibeMintDsp.computeSpectrumSnapshot(
                    preset = targetPreset,
                    timeSec = sampleClock / sampleRate.toDouble(),
                    intensity = effIntensity,
                    activeGain = visualGain
                )

                if (track != null) {
                    runCatching { track.write(pcm, 0, pcm.size) }
                } else {
                    delay(42L)
                }
            }
        }
    }

    fun setChapterPreset(preset: AmbientPreset, playTransition: Boolean = true) {
        if (targetPreset == preset) return
        currentPreset = targetPreset
        targetPreset = preset
        transitionBlend = 0f
        if (playTransition && !isMuted && isPlaying) {
            chimeSamplesLeft = 12000
        }
    }

    fun triggerTransitionChime() {
        if (!isMuted && isPlaying) {
            chimeSamplesLeft = 12000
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

    fun setRealTrackActive(active: Boolean) {
        this.realTrackActive = active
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

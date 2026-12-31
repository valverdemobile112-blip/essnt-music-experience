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
import kotlin.math.sqrt

/**
 * Pure-Kotlin PCM synthesis helpers for vibeMINT 3.
 * Completely independent from the VIBEATS main music player and 100% unit-testable on JVM.
 */
object VibeMintDsp {
    const val SAMPLE_RATE = 22050 // Crisp, lightweight, glitch-free synthesis for mobile ambient + tones

    fun generateStimulusPcm(stimulusId: PerceptualStimulusId): ShortArray {
        val totalSamples = ((stimulusId.durationMs / 1000.0) * SAMPLE_RATE).toInt().coerceAtLeast(SAMPLE_RATE)
        val out = ShortArray(totalSamples)
        when (stimulusId) {
            PerceptualStimulusId.TEMPO_A_VS_B -> {
                // First half: 92 BPM (0..1.45s), silence gap (1.45..1.85s), second half: 138 BPM (1.85..3.4s)
                renderPulseSegment(out, startSec = 0.05f, endSec = 1.45f, bpm = 92f, carrierHz = 440f)
                renderPulseSegment(out, startSec = 1.85f, endSec = 3.35f, bpm = 138f, carrierHz = 523.25f)
            }
            PerceptualStimulusId.CONSONANCE_PAIR -> {
                // Chord A (0.08..1.55s): Open major triad + octave (C4-E4-G4-C5) - clearly consonant
                renderChordSegment(
                    out, startSec = 0.08f, endSec = 1.55f,
                    freqs = listOf(261.63f, 329.63f, 392.00f, 523.25f),
                    amplitude = 0.28f
                )
                // Chord B (1.90..3.45s): Tense tritone + minor 2nd cluster (C4-C#4-F#4-B4)
                renderChordSegment(
                    out, startSec = 1.90f, endSec = 3.45f,
                    freqs = listOf(261.63f, 277.18f, 369.99f, 493.88f),
                    amplitude = 0.26f
                )
            }
            PerceptualStimulusId.TIMBRE_BRIGHT_PAIR -> {
                // Sound A (0.08..1.45s): Bright harmonic bell-like spectrum (1st..7th harmonics)
                renderHarmonicTone(
                    out, startSec = 0.08f, endSec = 1.45f, baseHz = 330f,
                    weights = listOf(0.45f, 0.35f, 0.28f, 0.22f, 0.16f, 0.12f, 0.09f)
                )
                // Sound B (1.80..3.25s): Warm dark sine/fundamental spectrum
                renderHarmonicTone(
                    out, startSec = 1.80f, endSec = 3.25f, baseHz = 330f,
                    weights = listOf(0.85f, 0.14f, 0.03f)
                )
            }
            PerceptualStimulusId.RHYTHM_PULSE_GUIDE -> {
                // 6 steady beats at 100 BPM (every 0.600s) with accent on beat 1 and beat 5
                val intervalSec = 0.60f
                for (beat in 0..5) {
                    val start = 0.12f + beat * intervalSec
                    val accent = (beat % 4 == 0)
                    renderPercussiveHit(
                        out,
                        startSec = start,
                        freqHz = if (accent) 740f else 520f,
                        peakAmp = if (accent) 0.55f else 0.36f,
                        decaySec = 0.14f
                    )
                }
            }
        }
        return out
    }

    fun computeSpectrumSnapshot(
        preset: AmbientPreset,
        timeSec: Double,
        intensity: Float,
        activeGain: Float,
        bandCount: Int = 24
    ): List<Float> {
        val effGain = activeGain.coerceIn(0f, 1f)
        val effIntensity = intensity.coerceIn(0.2f, 1f)
        val beatHz = preset.tempoBpm / 60.0
        val pulse = (0.5 + 0.5 * sin(2.0 * PI * beatHz * timeSec)).toFloat()
        return List(bandCount) { idx ->
            val norm = idx.toFloat() / (bandCount - 1).coerceAtLeast(1)
            val rolloff = (1f - norm * (0.45f + preset.warmth * 0.35f)).coerceIn(0.18f, 1f)
            val waveA = abs(sin(timeSec * (1.8 + idx * 0.33))).toFloat()
            val waveB = abs(sin(timeSec * (0.9 + preset.harmonicRatios[idx % preset.harmonicRatios.size]))).toFloat()
            val raw = (0.14f + 0.52f * waveA * rolloff + 0.22f * waveB * pulse) * effIntensity * (0.22f + 0.78f * effGain)
            raw.coerceIn(0.05f, 1f)
        }
    }

    private fun renderPulseSegment(
        buffer: ShortArray,
        startSec: Float,
        endSec: Float,
        bpm: Float,
        carrierHz: Float
    ) {
        val stepSec = 60f / bpm
        var t = startSec
        var beat = 0
        while (t < endSec - 0.12f) {
            val accented = beat % 2 == 0
            renderPercussiveHit(
                buffer = buffer,
                startSec = t,
                freqHz = if (accented) carrierHz * 1.25f else carrierHz,
                peakAmp = if (accented) 0.52f else 0.36f,
                decaySec = 0.11f
            )
            t += stepSec
            beat++
        }
    }

    private fun renderPercussiveHit(
        buffer: ShortArray,
        startSec: Float,
        freqHz: Float,
        peakAmp: Float,
        decaySec: Float
    ) {
        val startIdx = (startSec * SAMPLE_RATE).toInt().coerceIn(0, buffer.lastIndex)
        val lenSamples = ((decaySec * 2.2f) * SAMPLE_RATE).toInt()
        val endIdx = (startIdx + lenSamples).coerceAtMost(buffer.size)
        for (i in startIdx until endIdx) {
            val localSec = (i - startIdx) / SAMPLE_RATE.toFloat()
            val attack = (localSec / 0.008f).coerceAtMost(1f)
            val env = attack * exp((-localSec / decaySec).toDouble()).toFloat()
            val sampleVal = (sin(2.0 * PI * freqHz * localSec) + 0.35 * sin(2.0 * PI * freqHz * 2.0 * localSec)) * env * peakAmp
            addSampleClamped(buffer, i, sampleVal)
        }
    }

    private fun renderChordSegment(
        buffer: ShortArray,
        startSec: Float,
        endSec: Float,
        freqs: List<Float>,
        amplitude: Float
    ) {
        val startIdx = (startSec * SAMPLE_RATE).toInt().coerceIn(0, buffer.lastIndex)
        val endIdx = (endSec * SAMPLE_RATE).toInt().coerceIn(startIdx, buffer.size)
        val totalSec = (endIdx - startIdx) / SAMPLE_RATE.toFloat()
        val norm = 1.0 / freqs.size.coerceAtLeast(1)
        for (i in startIdx until endIdx) {
            val t = (i - startIdx) / SAMPLE_RATE.toFloat()
            val fadeIn = (t / 0.12f).coerceIn(0f, 1f)
            val fadeOut = ((totalSec - t) / 0.18f).coerceIn(0f, 1f)
            val env = fadeIn * fadeOut
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t) * norm
            }
            addSampleClamped(buffer, i, sum * env * amplitude)
        }
    }

    private fun renderHarmonicTone(
        buffer: ShortArray,
        startSec: Float,
        endSec: Float,
        baseHz: Float,
        weights: List<Float>
    ) {
        val startIdx = (startSec * SAMPLE_RATE).toInt().coerceIn(0, buffer.lastIndex)
        val endIdx = (endSec * SAMPLE_RATE).toInt().coerceIn(startIdx, buffer.size)
        val totalSec = (endIdx - startIdx) / SAMPLE_RATE.toFloat()
        val weightSum = weights.sum().coerceAtLeast(0.01f)
        for (i in startIdx until endIdx) {
            val t = (i - startIdx) / SAMPLE_RATE.toFloat()
            val fadeIn = (t / 0.08f).coerceIn(0f, 1f)
            val fadeOut = ((totalSec - t) / 0.18f).coerceIn(0f, 1f)
            val env = fadeIn * fadeOut
            var acc = 0.0
            weights.forEachIndexed { idx, w ->
                acc += (w / weightSum) * sin(2.0 * PI * baseHz * (idx + 1) * t)
            }
            addSampleClamped(buffer, i, acc * env * 0.42f)
        }
    }

    private fun addSampleClamped(buffer: ShortArray, index: Int, normalizedSample: Double) {
        val existing = buffer[index] / 32767.0
        val mixed = (existing + normalizedSample).coerceIn(-0.98, 0.98)
        buffer[index] = (mixed * 32767.0).toInt().toShort()
    }

    fun rmsEnergy(samples: ShortArray): Float {
        if (samples.isEmpty()) return 0f
        var sumSq = 0.0
        for (s in samples) {
            val v = s / 32767.0
            sumSq += v * v
        }
        return sqrt(sumSq / samples.size).toFloat().coerceIn(0f, 1f)
    }
}

/**
 * Isolated ambient & perceptual audio synthesizer for vibeMINT 3.
 * Never touches EssntStore, EssntPlaybackService, or the user's music queue.
 */
class VibeMintAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var ambientJob: Job? = null
    private var stimulusJob: Job? = null
    private var ambientTrack: AudioTrack? = null
    private var stimulusTrack: AudioTrack? = null

    @Volatile private var currentPreset: AmbientPreset = AmbientPreset.CINEMATIC_INTRO
    @Volatile private var targetPreset: AmbientPreset = AmbientPreset.CINEMATIC_INTRO
    @Volatile private var transitionBlend: Float = 1f
    @Volatile private var ambientVolume: Float = 0.55f
    @Volatile private var intensity: Float = 0.72f
    @Volatile private var isMuted: Boolean = false
    @Volatile private var isStagePlaying: Boolean = true
    @Volatile private var pausedForInteraction: Boolean = false
    @Volatile private var isVoiceSpeaking: Boolean = false
    @Volatile private var chimeTriggerRemainingSamples: Int = 0

    private val _spectrumBands = MutableStateFlow(List(24) { 0.14f })
    val spectrumBands: StateFlow<List<Float>> = _spectrumBands.asStateFlow()

    private val _activeStimulusId = MutableStateFlow<PerceptualStimulusId?>(null)
    val activeStimulusId: StateFlow<PerceptualStimulusId?> = _activeStimulusId.asStateFlow()

    fun startAmbientLoop() {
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

            ambientTrack = track
            runCatching { track?.play() }

            val pcm = ShortArray(chunkSamples)
            var sampleClock = 0L
            var smoothedGain = 0f

            while (isActive) {
                val stimulusActive = _activeStimulusId.value != null
                val targetGain = when {
                    isMuted || !isStagePlaying || pausedForInteraction || stimulusActive -> 0f
                    isVoiceSpeaking -> ambientVolume * 0.24f
                    else -> ambientVolume * 0.58f
                }.coerceIn(0f, 0.85f)

                if (transitionBlend < 1f) {
                    transitionBlend = (transitionBlend + 0.032f).coerceAtMost(1f)
                    if (transitionBlend >= 1f) currentPreset = targetPreset
                }

                val presetA = currentPreset
                val presetB = targetPreset
                val blend = transitionBlend
                val effIntensity = intensity.coerceIn(0.2f, 1f)

                for (i in 0 until chunkSamples) {
                    smoothedGain += (targetGain - smoothedGain) * 0.0045f
                    val t = sampleClock / sampleRate.toDouble()
                    val sigA = synthAmbientFrame(presetA, t, effIntensity)
                    val sigB = if (blend < 1f) synthAmbientFrame(presetB, t, effIntensity) else sigA
                    var mixed = sigA * (1.0 - blend) + sigB * blend

                    if (chimeTriggerRemainingSamples > 0) {
                        val chimeT = (16000 - chimeTriggerRemainingSamples) / sampleRate.toDouble()
                        val chimeEnv = exp(-chimeT * 5.2)
                        mixed += 0.22 * chimeEnv * (sin(2.0 * PI * 659.25 * chimeT) + 0.5 * sin(2.0 * PI * 987.77 * chimeT))
                        chimeTriggerRemainingSamples--
                    }

                    val out = (mixed * smoothedGain).coerceIn(-0.95, 0.95)
                    pcm[i] = (out * 32767.0).toInt().toShort()
                    sampleClock++
                }

                val activeDisplayGain = if (isStagePlaying && !pausedForInteraction) smoothedGain.coerceAtLeast(0.18f) else 0.12f
                _spectrumBands.value = VibeMintDsp.computeSpectrumSnapshot(
                    preset = targetPreset,
                    timeSec = sampleClock / sampleRate.toDouble(),
                    intensity = effIntensity,
                    activeGain = if (stimulusActive) 0.88f else activeDisplayGain
                )

                if (track != null) {
                    runCatching { track.write(pcm, 0, pcm.size) }
                } else {
                    delay(42L)
                }
            }
        }
    }

    private fun synthAmbientFrame(preset: AmbientPreset, t: Double, intensity: Float): Double {
        val f0 = preset.baseFreqHz.toDouble()
        val lfo = 0.72 + 0.28 * sin(2.0 * PI * 0.11 * t)
        val pulseFreq = preset.tempoBpm / 120.0
        val pulseEnv = 0.65 + 0.35 * sin(2.0 * PI * pulseFreq * t)
        var sum = 0.0
        preset.harmonicRatios.forEachIndexed { idx, ratio ->
            val weight = when (idx) {
                0 -> 0.48
                1 -> 0.24 * intensity
                2 -> 0.16 * intensity
                else -> 0.10 * intensity * (1.15 - preset.warmth * 0.4)
            }
            val detune = 1.0 + (idx - 1) * 0.0018 * sin(0.35 * t)
            sum += weight * sin(2.0 * PI * (f0 * ratio * detune) * t)
        }
        return sum * 0.36 * lfo * (0.75 + 0.25 * pulseEnv)
    }

    fun setChapterPreset(preset: AmbientPreset, playTransitionChime: Boolean = true) {
        if (targetPreset == preset) return
        currentPreset = targetPreset
        targetPreset = preset
        transitionBlend = 0f
        if (playTransitionChime && !isMuted) {
            chimeTriggerRemainingSamples = 16000
        }
    }

    fun updateControls(volume: Float, intensity: Float, muted: Boolean) {
        this.ambientVolume = volume.coerceIn(0f, 1f)
        this.intensity = intensity.coerceIn(0.2f, 1f)
        this.isMuted = muted
    }

    fun setStagePlaying(playing: Boolean) {
        this.isStagePlaying = playing
    }

    fun setPausedForInteraction(paused: Boolean) {
        this.pausedForInteraction = paused
    }

    fun setVoiceSpeaking(speaking: Boolean) {
        this.isVoiceSpeaking = speaking
    }

    fun playPerceptualStimulus(stimulusId: PerceptualStimulusId, onFinished: () -> Unit = {}) {
        stimulusJob?.cancel()
        runCatching {
            stimulusTrack?.pause()
            stimulusTrack?.flush()
            stimulusTrack?.release()
        }
        stimulusTrack = null
        _activeStimulusId.value = stimulusId

        stimulusJob = scope.launch {
            try {
                val samples = VibeMintDsp.generateStimulusPcm(stimulusId)
                val sampleRate = VibeMintDsp.SAMPLE_RATE
                val byteCount = samples.size * 2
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
                        .setBufferSizeInBytes(byteCount.coerceAtLeast(4096))
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                }.getOrNull()

                if (track != null) {
                    stimulusTrack = track
                    val vol = if (isMuted) 0.35f else (ambientVolume.coerceAtLeast(0.65f))
                    runCatching {
                        track.setVolume(vol)
                        track.write(samples, 0, samples.size)
                        track.play()
                    }
                }
                delay(stimulusId.durationMs.toLong() + 120L)
            } finally {
                _activeStimulusId.value = null
                runCatching {
                    stimulusTrack?.stop()
                    stimulusTrack?.release()
                }
                stimulusTrack = null
                onFinished()
            }
        }
    }

    fun release() {
        stimulusJob?.cancel()
        ambientJob?.cancel()
        runCatching {
            stimulusTrack?.stop()
            stimulusTrack?.release()
        }
        runCatching {
            ambientTrack?.stop()
            ambientTrack?.release()
        }
        stimulusTrack = null
        ambientTrack = null
        scope.cancel()
    }
}

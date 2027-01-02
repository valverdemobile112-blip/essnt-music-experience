package com.example.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow

data class RealSpectrumState(
    val bands: FloatArray = FloatArray(RealAudioVisualizerEngine.DEFAULT_BANDS),
    val isRealDataActive: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RealSpectrumState) return false
        return isRealDataActive == other.isRealDataActive && bands.contentEquals(other.bands)
    }

    override fun hashCode(): Int {
        var result = bands.contentHashCode()
        result = 31 * result + isRealDataActive.hashCode()
        return result
    }
}

/**
 * Real FFT audio spectrum analyzer using Android's [Visualizer].
 * Honesty & performance contract:
 * - Never generates fake/random bars.
 * - Attaches ONLY to a valid local MediaPlayer audio session when RECORD_AUDIO is granted.
 * - Exposes its own isolated StateFlow so FFT ticks never recompose unrelated screens
 *   (especially protected Navigation Bar, Music Experience Cards, and VIBE FLAME).
 * - Safely detaches/releases immediately on pause, stop, or teardown to save battery.
 */
class RealAudioVisualizerEngine(private val context: Context) {
    private var visualizer: Visualizer? = null
    private var attachedSessionId: Int = -1
    private val smoothed = FloatArray(DEFAULT_BANDS)

    private val _state = MutableStateFlow(RealSpectrumState())
    val state: StateFlow<RealSpectrumState> = _state.asStateFlow()

    fun attach(audioSessionId: Int) {
        if (audioSessionId <= 0) {
            release()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            release()
            return
        }
        if (attachedSessionId == audioSessionId && visualizer != null) {
            runCatching { visualizer?.enabled = true }
            return
        }
        release()
        runCatching {
            val v = Visualizer(audioSessionId).apply {
                captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(256)
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) = Unit

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (fft == null || fft.size < 4) return
                            val raw = computeLogSpectrumBands(fft, DEFAULT_BANDS)
                            for (i in raw.indices) {
                                // Fast attack, smooth decay for natural optical response
                                smoothed[i] = if (raw[i] >= smoothed[i]) {
                                    smoothed[i] * 0.35f + raw[i] * 0.65f
                                } else {
                                    (smoothed[i] * 0.78f + raw[i] * 0.22f).coerceAtLeast(0f)
                                }
                            }
                            _state.value = RealSpectrumState(
                                bands = smoothed.copyOf(),
                                isRealDataActive = true
                            )
                        }
                    },
                    (Visualizer.getMaxCaptureRate() / 2).coerceIn(5_000, 15_000),
                    false,
                    true
                )
                enabled = true
            }
            visualizer = v
            attachedSessionId = audioSessionId
        }.onFailure {
            release()
        }
    }

    fun setPaused() {
        runCatching { visualizer?.enabled = false }
        for (i in smoothed.indices) smoothed[i] = 0f
        _state.value = RealSpectrumState(isRealDataActive = false)
    }

    fun release() {
        runCatching {
            visualizer?.enabled = false
            visualizer?.release()
        }
        visualizer = null
        attachedSessionId = -1
        for (i in smoothed.indices) smoothed[i] = 0f
        _state.value = RealSpectrumState(isRealDataActive = false)
    }

    companion object {
        const val DEFAULT_BANDS = 16

        /**
         * Converts interleaved real/imag FFT bytes from Android Visualizer into normalized
         * logarithmically-spaced frequency bands in 0f..1f.
         */
        fun computeLogSpectrumBands(fft: ByteArray, bandCount: Int = DEFAULT_BANDS): FloatArray {
            val count = bandCount.coerceAtLeast(1)
            val result = FloatArray(count)
            val nBins = fft.size / 2
            if (nBins <= 2) return result

            val minBin = 1
            val maxBin = nBins - 1
            val logMin = ln(minBin.toDouble())
            val logMax = ln(maxBin.toDouble()).coerceAtLeast(logMin + 0.001)

            for (b in 0 until count) {
                val startFrac = b.toDouble() / count
                val endFrac = (b + 1).toDouble() / count
                val lo = kotlin.math.exp(logMin + startFrac * (logMax - logMin)).toInt().coerceIn(minBin, maxBin)
                val hi = kotlin.math.exp(logMin + endFrac * (logMax - logMin)).toInt().coerceIn(lo, maxBin)

                var peak = 0f
                for (k in lo..hi) {
                    val idx = k * 2
                    if (idx + 1 >= fft.size) break
                    val re = fft[idx].toFloat()
                    val im = fft[idx + 1].toFloat()
                    val mag = hypot(re, im)
                    if (mag > peak) peak = mag
                }
                val db = if (peak > 1f) 20f * log10(peak) else 0f
                result[b] = ((db / 44f).pow(1.05f)).coerceIn(0f, 1f)
            }
            return result
        }
    }
}

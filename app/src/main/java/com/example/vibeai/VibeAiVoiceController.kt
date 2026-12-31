package com.example.vibeai

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.sin

/**
 * Real Android SpeechRecognizer + TextToSpeech controller for VIBE AI Voice Mode.
 * Produces real-time microphone RMS / speaking waveform amplitudes and supports full interruption.
 */
class VibeAiVoiceController(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val _voiceState = MutableStateFlow(VibeAiVoiceState.IDLE)
    val voiceState: StateFlow<VibeAiVoiceState> = _voiceState.asStateFlow()

    private val _liveTranscript = MutableStateFlow("")
    val liveTranscript: StateFlow<String> = _liveTranscript.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _waveformBars = MutableStateFlow(List(BAR_COUNT) { 0.14f })
    val waveformBars: StateFlow<List<Float>> = _waveformBars.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady: Boolean = false
    @Volatile
    private var ttsInitFailed: Boolean = false
    @Volatile
    private var pendingSpeakText: String? = null
    @Volatile
    private var pendingSpeakLang: String = "es-ES"
    @Volatile
    private var pendingOnDone: (() -> Unit)? = null
    private val waveLock = Any()
    private var waveJob: Job? = null
    @Volatile
    private var currentRms: Float = 0f
    private val listeningSessionId = AtomicInteger(0)

    init {
        initTts()
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = (status == TextToSpeech.SUCCESS)
                ttsInitFailed = !ttsReady
                if (ttsReady) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _voiceState.value = VibeAiVoiceState.SPEAKING
                            startSpeakingWaveLoop()
                        }

                        override fun onDone(utteranceId: String?) {
                            stopWaveLoop()
                            _waveformBars.value = calmBars()
                            val doneCb = pendingOnDone
                            pendingOnDone = null
                            if (_voiceState.value == VibeAiVoiceState.SPEAKING) {
                                _voiceState.value = VibeAiVoiceState.IDLE
                            }
                            scope.launch(Dispatchers.Main) {
                                doneCb?.invoke()
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            stopWaveLoop()
                            _waveformBars.value = calmBars()
                            pendingOnDone = null
                            _voiceState.value = VibeAiVoiceState.ERROR
                            _errorMessage.value = "Error al reproducir respuesta por voz"
                            VibeAiErrorLog.record("voice_tts", "TTS utterance failed (code=$errorCode)")
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            onError(utteranceId, TextToSpeech.ERROR)
                        }
                    })
                    val pending = pendingSpeakText
                    val cb = pendingOnDone
                    if (!pending.isNullOrBlank()) {
                        pendingSpeakText = null
                        speak(pending, pendingSpeakLang, cb)
                    }
                } else {
                    pendingSpeakText = null
                    pendingOnDone = null
                    VibeAiErrorLog.record("voice_tts", "TTS initialization failed (status=$status)")
                }
            }
        }.onFailure { err ->
            ttsInitFailed = true
            VibeAiErrorLog.record("voice_tts", "TTS creation error: ${err.message}")
        }
    }

    fun startListening(
        languageTag: String = "es-ES",
        onFinalResult: (String) -> Unit
    ) {
        scope.launch(Dispatchers.Main) {
            stopSpeakingOnly()
            _errorMessage.value = null
            _liveTranscript.value = ""

            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _voiceState.value = VibeAiVoiceState.ERROR
                _errorMessage.value = "Reconocimiento de voz no disponible en este dispositivo"
                _waveformBars.value = calmBars()
                return@launch
            }

            val activeSession = listeningSessionId.incrementAndGet()
            runCatching {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            if (listeningSessionId.get() != activeSession) return
                            _voiceState.value = VibeAiVoiceState.LISTENING
                            startListeningWaveLoop()
                        }

                        override fun onBeginningOfSpeech() {
                            if (listeningSessionId.get() != activeSession) return
                            _voiceState.value = VibeAiVoiceState.LISTENING
                        }

                        override fun onRmsChanged(rmsdB: Float) {
                            if (listeningSessionId.get() != activeSession) return
                            currentRms = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1.0f)
                        }

                        override fun onBufferReceived(buffer: ByteArray?) = Unit

                        override fun onEndOfSpeech() {
                            if (listeningSessionId.get() != activeSession) return
                            stopWaveLoop()
                            _waveformBars.value = calmBars()
                        }

                        override fun onError(error: Int) {
                            if (listeningSessionId.get() != activeSession) return
                            stopWaveLoop()
                            _waveformBars.value = calmBars()
                            when (error) {
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                                SpeechRecognizer.ERROR_NO_MATCH -> {
                                    _voiceState.value = VibeAiVoiceState.PAUSED
                                    _errorMessage.value = "No detecté voz. Toca para hablar de nuevo."
                                }
                                SpeechRecognizer.ERROR_NETWORK,
                                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                                    _voiceState.value = VibeAiVoiceState.ERROR
                                    _errorMessage.value = "Sin conexión para reconocimiento de voz"
                                }
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                                    _voiceState.value = VibeAiVoiceState.ERROR
                                    _errorMessage.value = "Permiso de micrófono requerido"
                                }
                                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                                    _voiceState.value = VibeAiVoiceState.PAUSED
                                    _errorMessage.value = "El micrófono está ocupado. Espera un segundo y reintenta."
                                }
                                SpeechRecognizer.ERROR_AUDIO -> {
                                    _voiceState.value = VibeAiVoiceState.ERROR
                                    _errorMessage.value = "Error de captura de audio. Revisa el micrófono."
                                }
                                SpeechRecognizer.ERROR_SERVER -> {
                                    _voiceState.value = VibeAiVoiceState.ERROR
                                    _errorMessage.value = "El servicio de reconocimiento de voz falló. Reintenta."
                                }
                                SpeechRecognizer.ERROR_CLIENT -> {
                                    _voiceState.value = VibeAiVoiceState.PAUSED
                                    _errorMessage.value = "Sesión de voz interrumpida. Toca para reintentar."
                                }
                                else -> {
                                    _voiceState.value = VibeAiVoiceState.PAUSED
                                }
                            }
                        }

                        override fun onResults(results: Bundle?) {
                            if (listeningSessionId.get() != activeSession) return
                            stopWaveLoop()
                            _waveformBars.value = calmBars()
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val spoken = matches?.firstOrNull()?.trim().orEmpty()
                            if (spoken.isNotBlank()) {
                                _liveTranscript.value = spoken
                                _voiceState.value = VibeAiVoiceState.PROCESSING
                                startProcessingWaveLoop()
                                onFinalResult(spoken)
                            } else {
                                _voiceState.value = VibeAiVoiceState.PAUSED
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            if (listeningSessionId.get() != activeSession) return
                            val partial = partialResults
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                ?.trim()
                                .orEmpty()
                            if (partial.isNotBlank()) {
                                _liveTranscript.value = partial
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) = Unit
                    })
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                _voiceState.value = VibeAiVoiceState.LISTENING
                startListeningWaveLoop()
                speechRecognizer?.startListening(intent)
            }.onFailure { err ->
                _voiceState.value = VibeAiVoiceState.ERROR
                _errorMessage.value = err.message ?: "No se pudo iniciar el micrófono"
            }
        }
    }

    fun setProcessing(label: String = "") {
        if (label.isNotBlank()) _liveTranscript.value = label
        _voiceState.value = VibeAiVoiceState.PROCESSING
        startProcessingWaveLoop()
    }

    fun setError(message: String) {
        stopWaveLoop()
        _waveformBars.value = calmBars()
        _errorMessage.value = message
        _voiceState.value = VibeAiVoiceState.ERROR
    }

    fun pauseAll() {
        stopListeningOnly()
        stopSpeakingOnly()
        stopWaveLoop()
        _waveformBars.value = calmBars()
        _voiceState.value = VibeAiVoiceState.PAUSED
    }

    fun stopAll() {
        stopListeningOnly()
        stopSpeakingOnly()
        stopWaveLoop()
        _waveformBars.value = calmBars()
        _voiceState.value = VibeAiVoiceState.IDLE
        _liveTranscript.value = ""
        _errorMessage.value = null
    }

    fun speak(
        text: String,
        languageTag: String = "es-ES",
        onDone: (() -> Unit)? = null
    ) {
        val cleanText = cleanForSpeech(text)
        if (cleanText.isBlank()) {
            _voiceState.value = VibeAiVoiceState.IDLE
            onDone?.invoke()
            return
        }
        stopListeningOnly()
        pendingOnDone = onDone
        if (ttsInitFailed) {
            _voiceState.value = VibeAiVoiceState.PAUSED
            _errorMessage.value = "Síntesis de voz no disponible en este dispositivo"
            onDone?.invoke()
            return
        }
        if (!ttsReady || tts == null) {
            pendingSpeakText = cleanText
            pendingSpeakLang = languageTag
            return
        }
        val locale = Locale.forLanguageTag(languageTag)
        tts?.language = locale
        tts?.setSpeechRate(1.03f)
        _voiceState.value = VibeAiVoiceState.SPEAKING
        startSpeakingWaveLoop()
        val res = tts?.speak(cleanText.take(3600), TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        if (res == TextToSpeech.ERROR) {
            stopWaveLoop()
            _voiceState.value = VibeAiVoiceState.ERROR
            _errorMessage.value = "No se pudo reproducir la respuesta por voz"
        }
    }

    private fun stopListeningOnly() {
        listeningSessionId.incrementAndGet()
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    private fun stopSpeakingOnly() {
        pendingSpeakText = null
        pendingOnDone = null
        runCatching { tts?.stop() }
    }

    private fun stopWaveLoop() = synchronized(waveLock) {
        waveJob?.cancel()
        waveJob = null
    }

    private fun startListeningWaveLoop() = synchronized(waveLock) {
        waveJob?.cancel()
        waveJob = scope.launch(Dispatchers.Default) {
            var phase = 0f
            while (isActive) {
                phase += 0.25f
                val amp = currentRms.coerceIn(0.12f, 1.0f)
                val center = (BAR_COUNT - 1) / 2f
                _waveformBars.value = List(BAR_COUNT) { idx ->
                    val dist = abs(idx - center) / center
                    val envelope = (1f - dist * 0.72f).coerceIn(0.18f, 1f)
                    val osc = (sin((phase + idx * 0.55f).toDouble()).toFloat() * 0.5f + 0.5f)
                    (0.12f + amp * envelope * (0.45f + 0.55f * osc)).coerceIn(0.10f, 1f)
                }
                delay(55L)
            }
        }
    }

    private fun startProcessingWaveLoop() = synchronized(waveLock) {
        waveJob?.cancel()
        waveJob = scope.launch(Dispatchers.Default) {
            var phase = 0f
            while (isActive) {
                phase += 0.22f
                _waveformBars.value = List(BAR_COUNT) { idx ->
                    val wave = sin((phase - idx * 0.4f).toDouble()).toFloat() * 0.5f + 0.5f
                    (0.16f + wave * 0.34f).coerceIn(0.12f, 0.55f)
                }
                delay(70L)
            }
        }
    }

    private fun startSpeakingWaveLoop() = synchronized(waveLock) {
        waveJob?.cancel()
        waveJob = scope.launch(Dispatchers.Default) {
            var phase = 0f
            while (isActive) {
                phase += 0.34f
                val center = (BAR_COUNT - 1) / 2f
                _waveformBars.value = List(BAR_COUNT) { idx ->
                    val dist = abs(idx - center) / center
                    val envelope = (1f - dist * 0.65f).coerceIn(0.2f, 1f)
                    val o1 = abs(sin((phase + idx * 0.45f).toDouble()).toFloat())
                    val o2 = abs(sin((phase * 0.6f - idx * 0.3f).toDouble()).toFloat())
                    (0.15f + envelope * (o1 * 0.55f + o2 * 0.35f)).coerceIn(0.12f, 1f)
                }
                delay(55L)
            }
        }
    }

    fun release() {
        stopAll()
        runCatching { tts?.shutdown() }
        tts = null
    }

    companion object {
        private const val BAR_COUNT = 23

        private fun calmBars(): List<Float> {
            val center = (BAR_COUNT - 1) / 2f
            return List(BAR_COUNT) { idx ->
                val dist = abs(idx - center) / center
                (0.28f - dist * 0.16f).coerceIn(0.10f, 0.30f)
            }
        }

        fun cleanForSpeech(markdown: String): String {
            return markdown
                .replace(Regex("```[\\s\\S]*?```"), " ")
                .replace(Regex("[#*_`~>|]"), " ")
                .replace(Regex("\\[(.*?)]\\((.*?)\\)"), "$1")
                .replace(Regex("\\s+"), " ")
                .trim()
        }
    }
}

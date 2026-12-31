package com.example.vibeai

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.EssntStore
import com.example.data.YouTubeApi
import com.example.data.YouTubeTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

data class VibeAiUiState(
    val selectedTab: VibeAiTab = VibeAiTab.HOME,
    val screenMode: VibeAiScreenMode = VibeAiScreenMode.MAIN_TABS,
    val activeConversationId: String? = null,
    val selectedModelId: String = VibeAiModelCatalog.DEFAULT_MODEL_ID,
    val conversations: List<VibeAiConversation> = emptyList(),
    val memory: VibeAiMemoryProfile = VibeAiMemoryProfile(),
    val autoSpeakRepliesInVoiceMode: Boolean = true,
    val voiceLanguageTag: String = "es-ES",
    val pendingAttachments: List<VibeAiAttachment> = emptyList(),
    val draftText: String = "",
    val isSending: Boolean = false,
    val streamingReplyText: String = "",
    val activeProgressStages: List<VibeAiProgressStage> = emptyList(),
    val historySearchQuery: String = "",
    val isDrawerOpen: Boolean = false,
    val isAttachmentBubbleOpen: Boolean = false
) {
    val activeConversation: VibeAiConversation?
        get() = conversations.firstOrNull { it.id == activeConversationId }

    val selectedModel: VibeAiModelOption
        get() = VibeAiModelCatalog.find(selectedModelId)
}

class VibeAiViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val persistedInitial = VibeAiStorage.load(appContext)

    private val _uiState = MutableStateFlow(
        VibeAiUiState(
            selectedModelId = persistedInitial.selectedModelId,
            conversations = persistedInitial.conversations.sortedByDescending { it.updatedAtMs },
            memory = persistedInitial.memory,
            autoSpeakRepliesInVoiceMode = persistedInitial.autoSpeakRepliesInVoiceMode,
            voiceLanguageTag = persistedInitial.voiceLanguageTag
        )
    )
    val uiState: StateFlow<VibeAiUiState> = _uiState.asStateFlow()

    val voiceController = VibeAiVoiceController(appContext, viewModelScope)

    private val _diagnosticReport = MutableStateFlow<VibeAiDiagnosticReport?>(null)
    val diagnosticReport: StateFlow<VibeAiDiagnosticReport?> = _diagnosticReport.asStateFlow()

    private val _isRunningDiagnostics = MutableStateFlow(false)
    val isRunningDiagnostics: StateFlow<Boolean> = _isRunningDiagnostics.asStateFlow()

    private var storeRef: EssntStore? = null
    private var toolsExecutor: VibeAiToolsExecutor? = null
    private var geminiEngine: VibeAiGeminiEngine? = null
    private var activeSendJob: Job? = null
    private val activeRequestSeq = AtomicLong(0L)
    @Volatile private var activeRequestSeqSnapshot: Long = 0L
    @Volatile private var activeRequestConvId: String? = null
    private var lastSendSignature: String = ""
    private var lastSendTimestampMs: Long = 0L

    fun bind(store: EssntStore, navBridge: VibeAiNavigationBridge) {
        if (storeRef === store && toolsExecutor != null) return
        storeRef = store
        val exec = VibeAiToolsExecutor(
            store = store,
            navBridge = navBridge,
            memoryProvider = { _uiState.value.memory },
            onMemoryUpdated = { transform ->
                _uiState.update { s ->
                    s.copy(memory = transform(s.memory))
                }
                persistCurrentState()
            },
            onProgressUpdate = { stages ->
                val expectedConv = activeRequestConvId
                _uiState.update { s ->
                    if (s.isSending && expectedConv != null && s.activeConversationId == expectedConv) {
                        s.copy(activeProgressStages = stages)
                    } else s
                }
            }
        )
        toolsExecutor = exec
        geminiEngine = VibeAiGeminiEngine(
            toolsExecutor = exec,
            connectivityChecker = { VibeAiAppCheckManager.hasInternetConnection(appContext) },
            appCheckPreflightChecker = { VibeAiAppCheckManager.acquireValidAppCheckToken(forceRefresh = false, timeoutMs = 10_000L) }
        )
    }

    fun runDiagnostics(forceTokenRefresh: Boolean = false) {
        if (_isRunningDiagnostics.value) return
        _isRunningDiagnostics.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val report = VibeAiDiagnostics.runLiveDiagnostics(appContext, forceTokenRefresh)
                _diagnosticReport.value = report
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val safe = VibeAiDiagnostics.sanitizeSensitiveText(e.message ?: e::class.java.simpleName)
                VibeAiErrorLog.record("diagnostics", safe)
                _diagnosticReport.value = VibeAiDiagnosticReport(
                    checks = listOf(
                        VibeAiDiagnosticCheck(
                            id = "diagnostics_error",
                            label = "Diagnóstico",
                            level = VibeAiCheckLevel.ERROR,
                            detail = safe.ifBlank { "No se pudo completar el diagnóstico" }
                        )
                    ),
                    overallLevel = VibeAiCheckLevel.ERROR,
                    summary = "No se pudo completar el diagnóstico de VIBE AI."
                )
            } finally {
                _isRunningDiagnostics.value = false
            }
        }
    }

    fun updateDraftText(text: String) {
        _uiState.update { it.copy(draftText = text) }
    }

    private fun persistCurrentState() {
        val s = _uiState.value
        VibeAiStorage.save(
            appContext,
            VibeAiPersistedState(
                selectedModelId = s.selectedModelId,
                autoSpeakRepliesInVoiceMode = s.autoSpeakRepliesInVoiceMode,
                voiceLanguageTag = s.voiceLanguageTag,
                memory = s.memory,
                conversations = s.conversations.take(50)
            )
        )
    }

    fun selectTab(tab: VibeAiTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                screenMode = VibeAiScreenMode.MAIN_TABS,
                isDrawerOpen = false,
                isAttachmentBubbleOpen = false
            )
        }
    }

    fun setDrawerOpen(open: Boolean) {
        _uiState.update { it.copy(isDrawerOpen = open, isAttachmentBubbleOpen = false) }
    }

    fun setAttachmentBubbleOpen(open: Boolean) {
        _uiState.update { it.copy(isAttachmentBubbleOpen = open) }
    }

    fun toggleAttachmentBubble() {
        _uiState.update { it.copy(isAttachmentBubbleOpen = !it.isAttachmentBubbleOpen) }
    }

    fun selectModel(modelId: String) {
        val valid = VibeAiModelCatalog.find(modelId).id
        _uiState.update { it.copy(selectedModelId = valid) }
        persistCurrentState()
    }

    fun setAutoSpeakVoice(enabled: Boolean) {
        _uiState.update { it.copy(autoSpeakRepliesInVoiceMode = enabled) }
        persistCurrentState()
    }

    fun setVoiceLanguage(tag: String) {
        _uiState.update { it.copy(voiceLanguageTag = tag) }
        persistCurrentState()
    }

    fun updateHistoryQuery(query: String) {
        _uiState.update { it.copy(historySearchQuery = query) }
    }

    fun startNewConversation(enterConversationScreen: Boolean = false) {
        activeSendJob?.cancel()
        activeSendJob = null
        activeRequestConvId = null
        _uiState.update {
            it.copy(
                activeConversationId = null,
                pendingAttachments = emptyList(),
                isSending = false,
                streamingReplyText = "",
                activeProgressStages = emptyList(),
                isAttachmentBubbleOpen = false,
                isDrawerOpen = false,
                selectedTab = if (enterConversationScreen) it.selectedTab else VibeAiTab.HOME,
                screenMode = if (enterConversationScreen) VibeAiScreenMode.CONVERSATION else VibeAiScreenMode.MAIN_TABS
            )
        }
    }

    fun openConversation(conversationId: String) {
        val conv = _uiState.value.conversations.firstOrNull { it.id == conversationId } ?: return
        _uiState.update {
            it.copy(
                activeConversationId = conv.id,
                selectedModelId = conv.modelId,
                screenMode = VibeAiScreenMode.CONVERSATION,
                isDrawerOpen = false,
                isAttachmentBubbleOpen = false,
                activeProgressStages = if (activeRequestConvId == conv.id) it.activeProgressStages else emptyList(),
                streamingReplyText = if (activeRequestConvId == conv.id) it.streamingReplyText else ""
            )
        }
    }

    fun renameConversation(conversationId: String, newTitle: String) {
        val trimmed = newTitle.trim().take(70)
        if (trimmed.isBlank()) return
        _uiState.update { s ->
            s.copy(
                conversations = s.conversations.map {
                    if (it.id == conversationId) it.copy(title = trimmed, updatedAtMs = System.currentTimeMillis()) else it
                }
            )
        }
        persistCurrentState()
    }

    fun deleteConversation(conversationId: String) {
        _uiState.update { s ->
            val filtered = s.conversations.filterNot { it.id == conversationId }
            val nextActive = if (s.activeConversationId == conversationId) null else s.activeConversationId
            val nextMode = if (s.activeConversationId == conversationId && s.screenMode == VibeAiScreenMode.CONVERSATION) {
                VibeAiScreenMode.MAIN_TABS
            } else {
                s.screenMode
            }
            s.copy(
                conversations = filtered,
                activeConversationId = nextActive,
                screenMode = nextMode
            )
        }
        persistCurrentState()
    }

    fun clearActiveConversationMessages() {
        val cid = _uiState.value.activeConversationId ?: return
        _uiState.update { s ->
            s.copy(
                conversations = s.conversations.map {
                    if (it.id == cid) it.copy(messages = emptyList(), updatedAtMs = System.currentTimeMillis()) else it
                }
            )
        }
        persistCurrentState()
    }

    fun backFromConversationOrVoice() {
        voiceController.stopAll()
        _uiState.update {
            it.copy(
                screenMode = VibeAiScreenMode.MAIN_TABS,
                isAttachmentBubbleOpen = false,
                isDrawerOpen = false
            )
        }
    }

    fun enterVoiceMode() {
        _uiState.update {
            it.copy(
                screenMode = VibeAiScreenMode.VOICE,
                isAttachmentBubbleOpen = false,
                isDrawerOpen = false
            )
        }
        startVoiceListeningTurn()
    }

    fun exitVoiceMode() {
        voiceController.stopAll()
        val hasMessages = _uiState.value.activeConversation?.messages?.isNotEmpty() == true
        _uiState.update {
            it.copy(
                screenMode = if (hasMessages) VibeAiScreenMode.CONVERSATION else VibeAiScreenMode.MAIN_TABS
            )
        }
    }

    fun startVoiceListeningTurn() {
        val lang = _uiState.value.voiceLanguageTag
        voiceController.startListening(lang) { recognizedText ->
            sendMessage(recognizedText, fromVoiceMode = true)
        }
    }

    fun removePendingAttachment(id: String) {
        _uiState.update { s ->
            s.copy(pendingAttachments = s.pendingAttachments.filterNot { it.id == id })
        }
    }

    fun addLinkAttachment(urlInput: String) {
        val cleanUrl = urlInput.trim()
        if (cleanUrl.isBlank()) return
        val ytId = extractYouTubeVideoId(cleanUrl)
        val att = VibeAiAttachment(
            kind = if (ytId != null) VibeAiAttachmentKind.YOUTUBE else VibeAiAttachmentKind.LINK,
            displayName = if (ytId != null) "YouTube ($ytId)" else cleanUrl.removePrefix("https://").removePrefix("http://").take(36),
            subtitle = cleanUrl,
            url = cleanUrl,
            youtubeVideoId = ytId
        )
        _uiState.update { s ->
            s.copy(
                pendingAttachments = (s.pendingAttachments + att).take(5),
                isAttachmentBubbleOpen = false
            )
        }
    }

    fun addYouTubeAttachment(track: YouTubeTrack) {
        toolsExecutor?.cacheYouTubeTracks(listOf(track))
        val artist = YouTubeApi.extractArtistAndTitle(track.title, track.channelTitle).first
            .ifBlank { track.channelTitle }
        val att = VibeAiAttachment(
            kind = VibeAiAttachmentKind.YOUTUBE,
            displayName = track.title,
            subtitle = artist,
            url = track.url,
            youtubeVideoId = track.videoId
        )
        _uiState.update { s ->
            s.copy(
                pendingAttachments = (s.pendingAttachments + att).take(5),
                isAttachmentBubbleOpen = false
            )
        }
    }

    fun addBitmapAttachment(kind: VibeAiAttachmentKind, title: String, bitmap: Bitmap) {
        viewModelScope.launch(Dispatchers.IO) {
            val scaled = scaleBitmapDown(bitmap, 1024)
            val att = VibeAiAttachment(
                kind = kind,
                displayName = title,
                subtitle = "${scaled.width}×${scaled.height} px",
                mimeType = "image/jpeg",
                bitmap = scaled
            )
            _uiState.update { s ->
                s.copy(
                    pendingAttachments = (s.pendingAttachments + att).take(5),
                    isAttachmentBubbleOpen = false
                )
            }
        }
    }

    fun addUriAttachment(kind: VibeAiAttachmentKind, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val cr = appContext.contentResolver
            val mime = cr.getType(uri).orEmpty()
            var displayName = uri.lastPathSegment ?: kind.label
            var sizeBytes = -1L
            runCatching {
                cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) cursor.getString(nameIdx)?.let { displayName = it }
                        if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }

            if (mime.startsWith("image/") || kind == VibeAiAttachmentKind.GALLERY) {
                val bmp = runCatching {
                    cr.openInputStream(uri)?.use { stream -> decodeScaledBitmap(stream, 1024) }
                }.getOrNull()
                if (bmp != null) {
                    val att = VibeAiAttachment(
                        kind = kind,
                        displayName = displayName,
                        subtitle = formatSize(sizeBytes),
                        mimeType = mime.ifBlank { "image/jpeg" },
                        bitmap = bmp
                    )
                    _uiState.update { s ->
                        s.copy(
                            pendingAttachments = (s.pendingAttachments + att).take(5),
                            isAttachmentBubbleOpen = false
                        )
                    }
                    return@launch
                }
            }

            val textPreview = runCatching {
                val isTextReadable = mime.startsWith("text/") ||
                    mime.contains("json") ||
                    mime.contains("xml") ||
                    mime.contains("csv") ||
                    displayName.endsWith(".txt", ignoreCase = true) ||
                    displayName.endsWith(".md", ignoreCase = true) ||
                    displayName.endsWith(".json", ignoreCase = true) ||
                    displayName.endsWith(".csv", ignoreCase = true) ||
                    displayName.endsWith(".kt", ignoreCase = true) ||
                    displayName.endsWith(".py", ignoreCase = true)
                if (isTextReadable) {
                    cr.openInputStream(uri)?.bufferedReader()?.use { it.readText().take(8000) }
                } else {
                    "Archivo adjunto ($mime, ${formatSize(sizeBytes)}). Nombre: $displayName."
                }
            }.getOrNull()

            val att = VibeAiAttachment(
                kind = kind,
                displayName = displayName,
                subtitle = formatSize(sizeBytes),
                mimeType = mime.ifBlank { null },
                textContent = textPreview
            )
            _uiState.update { s ->
                s.copy(
                    pendingAttachments = (s.pendingAttachments + att).take(5),
                    isAttachmentBubbleOpen = false
                )
            }
        }
    }

    fun cancelActiveGeneration() {
        val job = activeSendJob ?: return
        activeSendJob = null
        val convId = _uiState.value.activeConversationId
        val partial = _uiState.value.streamingReplyText.trim()
        val stages = _uiState.value.activeProgressStages.map { st ->
            if (st.status == VibeAiProgressStage.STATUS_IN_PROGRESS) {
                st.copy(status = VibeAiProgressStage.STATUS_FAILED, detail = "Cancelado por el usuario")
            } else st
        }
        job.cancel()
        voiceController.pauseAll()
        if (convId != null) {
            val cancelMsg = VibeAiMessage(
                role = "assistant",
                text = if (partial.isNotBlank()) "$partial\n\n_(Respuesta detenida por el usuario)_" else "Solicitud cancelada por el usuario.",
                progressStages = stages,
                isCancelled = true,
                modelUsed = _uiState.value.selectedModelId
            )
            appendAssistantMessage(convId, cancelMsg)
        } else {
            _uiState.update {
                it.copy(
                    isSending = false,
                    streamingReplyText = "",
                    activeProgressStages = emptyList()
                )
            }
        }
    }

    fun retryMessage(errorMsg: VibeAiMessage) {
        val prompt = errorMsg.retryPrompt?.trim().orEmpty()
        val convId = _uiState.value.activeConversationId ?: return
        if (prompt.isBlank() || _uiState.value.isSending) return
        // Remove the failed assistant message and re-run against the preserved prior history
        val currentConv = _uiState.value.conversations.firstOrNull { it.id == convId } ?: return
        val withoutErr = currentConv.messages.filterNot { it.id == errorMsg.id }
        val priorWithoutLastUser = if (withoutErr.isNotEmpty() && withoutErr.last().role == "user") {
            withoutErr.dropLast(1)
        } else {
            withoutErr
        }
        _uiState.update { s ->
            s.copy(
                conversations = s.conversations.map { c ->
                    if (c.id == convId) c.copy(messages = withoutErr, updatedAtMs = System.currentTimeMillis()) else c
                }
            )
        }
        dispatchTurn(
            convId = convId,
            priorMessages = priorWithoutLastUser,
            text = prompt,
            attachments = emptyList(),
            fromVoiceMode = false
        )
    }

    fun sendMessage(rawText: String, fromVoiceMode: Boolean = false) {
        val text = rawText.trim()
        val atts = _uiState.value.pendingAttachments
        if (text.isBlank() && atts.isEmpty()) return

        // Guard against rapid duplicate sends (e.g., double tap)
        val now = System.currentTimeMillis()
        val sig = "$text|${atts.joinToString(",") { it.id }}"
        if (sig == lastSendSignature && (now - lastSendTimestampMs) < 1_200L) {
            return
        }
        lastSendSignature = sig
        lastSendTimestampMs = now

        val store = storeRef ?: run {
            VibeAiErrorLog.record("viewmodel", "sendMessage called before bind()")
            return
        }
        if (geminiEngine == null) {
            VibeAiErrorLog.record("viewmodel", "geminiEngine is null in sendMessage()")
            return
        }

        val existingId = _uiState.value.activeConversationId
        val existingConv = _uiState.value.conversations.firstOrNull { it.id == existingId }
        val convId = existingConv?.id ?: UUID.randomUUID().toString()
        val priorMessages = existingConv?.messages.orEmpty()

        val userMsg = VibeAiMessage(
            role = "user",
            text = if (text.isNotBlank()) text else "Adjunto enviado (${atts.joinToString { it.displayName }})",
            timestampMs = now,
            attachments = atts
        )

        val autoTitle = if (existingConv == null || existingConv.messages.isEmpty()) {
            (text.ifBlank { atts.firstOrNull()?.displayName ?: "Conversación" }).take(42)
        } else {
            existingConv.title
        }

        val updatedConv = (existingConv ?: VibeAiConversation(
            id = convId,
            title = autoTitle,
            createdAtMs = now,
            modelId = _uiState.value.selectedModelId
        )).copy(
            title = autoTitle,
            updatedAtMs = now,
            modelId = _uiState.value.selectedModelId,
            messages = priorMessages + userMsg
        )

        _uiState.update { s ->
            val rest = s.conversations.filterNot { it.id == convId }
            s.copy(
                activeConversationId = convId,
                conversations = listOf(updatedConv) + rest,
                pendingAttachments = emptyList(),
                draftText = "",
                isAttachmentBubbleOpen = false,
                isDrawerOpen = false,
                screenMode = if (fromVoiceMode) VibeAiScreenMode.VOICE else VibeAiScreenMode.CONVERSATION
            )
        }
        persistCurrentState()

        if (fromVoiceMode) {
            voiceController.setProcessing(userMsg.text)
        }

        dispatchTurn(
            convId = convId,
            priorMessages = priorMessages,
            text = text,
            attachments = atts,
            fromVoiceMode = fromVoiceMode
        )
    }

    private fun dispatchTurn(
        convId: String,
        priorMessages: List<VibeAiMessage>,
        text: String,
        attachments: List<VibeAiAttachment>,
        fromVoiceMode: Boolean
    ) {
        val store = storeRef ?: return
        val engine = geminiEngine ?: return

        activeSendJob?.cancel()
        val reqSeq = activeRequestSeq.incrementAndGet()
        activeRequestSeqSnapshot = reqSeq
        activeRequestConvId = convId
        _uiState.update {
            it.copy(
                isSending = true,
                streamingReplyText = "",
                activeProgressStages = emptyList()
            )
        }

        val thisJob = viewModelScope.launch {
            try {
                val appState = store.state.value
                val outcome = engine.sendTurn(
                    preferredModelId = _uiState.value.selectedModelId,
                    priorMessages = priorMessages,
                    userText = text,
                    attachments = attachments,
                    appState = appState,
                    memory = _uiState.value.memory,
                    onPartialText = { partial ->
                        if (activeRequestSeqSnapshot == reqSeq) {
                            _uiState.update { s ->
                                if (s.activeConversationId == convId) s.copy(streamingReplyText = partial) else s
                            }
                        }
                    },
                    onProgressStages = { stages ->
                        if (activeRequestSeqSnapshot == reqSeq) {
                            _uiState.update { s ->
                                if (s.activeConversationId == convId) s.copy(activeProgressStages = stages) else s
                            }
                        }
                    }
                )
                val finalStages = outcome.progressStages.ifEmpty {
                    if (_uiState.value.activeConversationId == convId) _uiState.value.activeProgressStages else emptyList()
                }
                val assistantMsg = VibeAiMessage(
                    role = "assistant",
                    text = outcome.text,
                    musicCards = outcome.musicCards,
                    actions = outcome.actions,
                    progressStages = finalStages,
                    modelUsed = outcome.modelUsed
                )
                appendAssistantMessage(convId, assistantMsg)
                if (fromVoiceMode) {
                    if (_uiState.value.autoSpeakRepliesInVoiceMode) {
                        voiceController.speak(outcome.text, _uiState.value.voiceLanguageTag)
                    } else {
                        voiceController.pauseAll()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val (category, friendly, safeDetail) = classifyAndFormatError(e)
                VibeAiErrorLog.record("viewmodel_send", "${category.name}: $safeDetail")
                if (e !is VibeAiDiagnosticException) {
                    VibeAiDiagnostics.recordTurnFailure(category, safeDetail)
                }
                val capturedStages = if (_uiState.value.activeConversationId == convId) {
                    _uiState.value.activeProgressStages.map { st ->
                        if (st.status == VibeAiProgressStage.STATUS_IN_PROGRESS) {
                            st.copy(status = VibeAiProgressStage.STATUS_FAILED, detail = "Interrumpido")
                        } else st
                    }
                } else emptyList()
                val errorMsg = VibeAiMessage(
                    role = "assistant",
                    text = friendly,
                    progressStages = capturedStages,
                    isError = true,
                    retryPrompt = text.ifBlank { null },
                    errorDetail = safeDetail.take(240),
                    errorCategory = category.name,
                    modelUsed = _uiState.value.selectedModelId
                )
                appendAssistantMessage(convId, errorMsg)
                if (fromVoiceMode) {
                    voiceController.setError(friendly)
                }
            } finally {
                if (activeRequestSeqSnapshot == reqSeq) {
                    activeRequestConvId = null
                }
                _uiState.update { s ->
                    if (s.isSending && activeSendJob == null) {
                        s.copy(isSending = false, streamingReplyText = "", activeProgressStages = emptyList())
                    } else {
                        s
                    }
                }
            }
        }
        activeSendJob = thisJob
        thisJob.invokeOnCompletion {
            if (activeSendJob === thisJob) {
                activeSendJob = null
                if (activeRequestSeqSnapshot == reqSeq) {
                    activeRequestConvId = null
                }
                _uiState.update { s ->
                    if (s.isSending) {
                        s.copy(isSending = false, streamingReplyText = "", activeProgressStages = emptyList())
                    } else s
                }
            }
        }
    }

    private fun appendAssistantMessage(convId: String, msg: VibeAiMessage) {
        _uiState.update { s ->
            val updatedList = s.conversations.map { conv ->
                if (conv.id == convId) {
                    val last = conv.messages.lastOrNull()
                    val shouldReplaceDuplicateError = msg.isError &&
                        last != null &&
                        last.isError &&
                        last.errorCategory == msg.errorCategory &&
                        last.retryPrompt == msg.retryPrompt
                    val nextMessages = if (shouldReplaceDuplicateError) {
                        conv.messages.dropLast(1) + msg
                    } else {
                        conv.messages + msg
                    }
                    conv.copy(
                        updatedAtMs = System.currentTimeMillis(),
                        messages = nextMessages
                    )
                } else conv
            }.sortedByDescending { it.updatedAtMs }
            s.copy(
                conversations = updatedList,
                isSending = false,
                streamingReplyText = "",
                activeProgressStages = emptyList()
            )
        }
        persistCurrentState()
    }

    // --- Interactive Music Card Actions ---

    fun playMusicCard(card: VibeAiMusicCard) {
        val store = storeRef ?: return
        viewModelScope.launch {
            val ytId = card.youtubeVideoId
            if (!ytId.isNullOrBlank()) {
                val cached = toolsExecutor?.resolveCachedYouTubeTrack(ytId)
                    ?: store.state.value.ytQueue.firstOrNull { it.videoId == ytId }
                    ?: store.state.value.ytHistory.firstOrNull { it.videoId == ytId }
                    ?: store.state.value.ytLiked.firstOrNull { it.videoId == ytId }
                    ?: YouTubeTrack(
                        videoId = ytId,
                        title = card.title,
                        channelTitle = card.artist,
                        thumbnailUrl = card.coverUrl ?: "https://i.ytimg.com/vi/$ytId/hqdefault.jpg",
                        url = "https://www.youtube.com/watch?v=$ytId"
                    )
                withContext(Dispatchers.Main) {
                    store.playYouTubeQueue(listOf(cached), 0, "VIBE AI")
                }
                return@launch
            }

            val localId = card.localTrackId
            if (!localId.isNullOrBlank()) {
                withContext(Dispatchers.Main) {
                    store.playTracks(listOf(localId), 0, "VIBE AI")
                }
                return@launch
            }

            val results = withContext(Dispatchers.IO) {
                runCatching { YouTubeApi.searchOfficialAudio("${card.title} ${card.artist}", 5).getOrDefault(emptyList()) }
                    .getOrDefault(emptyList())
            }
            if (results.isNotEmpty()) {
                toolsExecutor?.cacheYouTubeTracks(results)
                withContext(Dispatchers.Main) {
                    store.playYouTubeQueue(results, 0, "VIBE AI")
                }
            }
        }
    }

    fun toggleFavoriteCard(card: VibeAiMusicCard) {
        val store = storeRef ?: return
        val ytId = card.youtubeVideoId
        if (!ytId.isNullOrBlank()) {
            val yt = toolsExecutor?.resolveCachedYouTubeTrack(ytId)
                ?: store.state.value.ytLiked.firstOrNull { it.videoId == ytId }
                ?: YouTubeTrack(
                    videoId = ytId,
                    title = card.title,
                    channelTitle = card.artist,
                    thumbnailUrl = card.coverUrl ?: "https://i.ytimg.com/vi/$ytId/hqdefault.jpg",
                    url = "https://www.youtube.com/watch?v=$ytId"
                )
            store.toggleYtLike(yt)
            return
        }
        card.localTrackId?.let { store.toggleLike(it) }
    }

    fun openPlaylistPickerForCard(card: VibeAiMusicCard) {
        val store = storeRef ?: return
        val ytId = card.youtubeVideoId
        if (!ytId.isNullOrBlank()) {
            val yt = toolsExecutor?.resolveCachedYouTubeTrack(ytId)
                ?: YouTubeTrack(
                    videoId = ytId,
                    title = card.title,
                    channelTitle = card.artist,
                    thumbnailUrl = card.coverUrl ?: "https://i.ytimg.com/vi/$ytId/hqdefault.jpg",
                    url = "https://www.youtube.com/watch?v=$ytId"
                )
            store.openYouTubePlaylistPicker(yt)
            return
        }
        card.localTrackId?.let { store.openPlaylistPicker(it) }
    }

    // --- Memory & Privacy Controls ---

    fun setMemoryEnabled(enabled: Boolean) {
        _uiState.update { s ->
            s.copy(memory = s.memory.copy(enabled = enabled, updatedAtMs = System.currentTimeMillis()))
        }
        persistCurrentState()
    }

    fun removeMemoryArtist(artist: String) {
        _uiState.update { s ->
            s.copy(
                memory = s.memory.copy(
                    favoriteArtists = s.memory.favoriteArtists.filterNot { it == artist },
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }
        persistCurrentState()
    }

    fun removeMemoryGenre(genre: String) {
        _uiState.update { s ->
            s.copy(
                memory = s.memory.copy(
                    favoriteGenres = s.memory.favoriteGenres.filterNot { it == genre },
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }
        persistCurrentState()
    }

    fun removeMemoryNote(note: String) {
        _uiState.update { s ->
            s.copy(
                memory = s.memory.copy(
                    customNotes = s.memory.customNotes.filterNot { it == note },
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }
        persistCurrentState()
    }

    fun clearAllMemory() {
        _uiState.update { s ->
            s.copy(
                memory = VibeAiMemoryProfile(
                    enabled = s.memory.enabled,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }
        persistCurrentState()
    }

    override fun onCleared() {
        super.onCleared()
        voiceController.release()
    }

    companion object {
        private fun classifyAndFormatError(e: Exception): Triple<VibeAiErrorCategory, String, String> {
            if (e is VibeAiDiagnosticException) {
                return Triple(e.category, e.userMessage, e.sanitizedDetail)
            }
            val category = VibeAiDiagnostics.classifyThrowable(e)
            val safeDetail = VibeAiDiagnostics.sanitizeSensitiveText(e.message ?: e::class.java.simpleName)
            val userMessage = VibeAiDiagnostics.buildUserFriendlyError(category, safeDetail)
            return Triple(category, userMessage, safeDetail)
        }

        private fun extractYouTubeVideoId(url: String): String? {
            val regex = Regex("(?:youtube\\.com/watch\\?v=|youtu\\.be/|music\\.youtube\\.com/watch\\?v=)([A-Za-z0-9_-]{6,15})")
            return regex.find(url)?.groupValues?.getOrNull(1)
        }

        private fun formatSize(bytes: Long): String {
            if (bytes <= 0L) return "Archivo adjunto"
            return when {
                bytes < 1024 -> "$bytes B"
                bytes < 1024 * 1024 -> "${bytes / 1024} KB"
                else -> "${bytes / (1024 * 1024)} MB"
            }
        }

        private fun scaleBitmapDown(bitmap: Bitmap, maxDim: Int): Bitmap {
            val w = bitmap.width
            val h = bitmap.height
            if (w <= maxDim && h <= maxDim) return bitmap
            val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
            val nw = (w * scale).toInt().coerceAtLeast(1)
            val nh = (h * scale).toInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(bitmap, nw, nh, true)
        }

        private fun decodeScaledBitmap(stream: InputStream, maxDim: Int): Bitmap? {
            val raw = stream.readBytes()
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeByteArray(raw, 0, raw.size, opts) ?: return null
            return scaleBitmapDown(decoded, maxDim)
        }
    }
}

package com.example.vibeai.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.BuildConfig
import com.example.data.EssntStore
import com.example.data.EssntUiState
import com.example.data.YouTubeApi
import com.example.data.YouTubeTrack
import com.example.vibeai.VibeAiAppCheckManager
import com.example.ui.theme.LocalEssntVisuals
import com.example.vibeai.VibeAiAttachmentKind
import com.example.vibeai.VibeAiCheckLevel
import com.example.vibeai.VibeAiDiagnosticReport
import com.example.vibeai.VibeAiDiagnostics
import com.example.vibeai.VibeAiErrorCategory
import com.example.vibeai.VibeAiErrorLog
import com.example.vibeai.VibeAiModelCatalog
import com.example.vibeai.VibeAiNavigationBridge
import com.example.vibeai.VibeAiScreenMode
import com.example.vibeai.VibeAiStorage
import com.example.vibeai.VibeAiTab
import com.example.vibeai.VibeAiViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VibeAiHostScreen(
    store: EssntStore,
    appState: EssntUiState,
    navBridge: VibeAiNavigationBridge,
    onOpenProfileDrawerLink: () -> Unit,
    onExit: () -> Unit
) {
    val vibeVm: VibeAiViewModel = viewModel()
    LaunchedEffect(store, navBridge) {
        vibeVm.bind(store, navBridge)
    }

    val uiState by vibeVm.uiState.collectAsStateWithLifecycle()
    val voiceState by vibeVm.voiceController.voiceState.collectAsStateWithLifecycle()
    val waveformBars by vibeVm.voiceController.waveformBars.collectAsStateWithLifecycle()
    val liveTranscript by vibeVm.voiceController.liveTranscript.collectAsStateWithLifecycle()
    val voiceError by vibeVm.voiceController.errorMessage.collectAsStateWithLifecycle()
    val diagnosticSnapshot by VibeAiDiagnostics.snapshot.collectAsStateWithLifecycle()
    val diagnosticReport by vibeVm.diagnosticReport.collectAsStateWithLifecycle()
    val isRunningDiagnostics by vibeVm.isRunningDiagnostics.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDarkTheme = LocalEssntVisuals.current.isDark
    val isImeVisible = WindowInsets.isImeVisible

    var isScreenVisible by remember { mutableStateOf(false) }
    var isExiting by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { isScreenVisible = true }

    fun triggerAnimatedExit() {
        if (isExiting) return
        isExiting = true
        isScreenVisible = false
        scope.launch {
            delay(190)
            onExit()
        }
    }

    var showModelDialog by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var linkInput by remember { mutableStateOf("") }
    var showYouTubePickerDialog by remember { mutableStateOf(false) }
    var showConnectorsDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    // Zero-permission Photo Picker for Gallery
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            vibeVm.addUriAttachment(VibeAiAttachmentKind.GALLERY, uri)
        }
    }

    // Camera preview capture (does not require CAMERA manifest permission)
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            vibeVm.addBitmapAttachment(VibeAiAttachmentKind.CAMERA, "Foto de cámara", bitmap)
        }
    }

    var pendingDocKind by remember { mutableStateOf(VibeAiAttachmentKind.FILE) }
    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vibeVm.addUriAttachment(pendingDocKind, uri)
        }
    }

    fun handleToolClick(tool: VibeAiMenuTool) {
        when (tool) {
            VibeAiMenuTool.FILE -> {
                pendingDocKind = VibeAiAttachmentKind.FILE
                documentLauncher.launch(arrayOf("*/*"))
            }
            VibeAiMenuTool.DRIVE -> {
                pendingDocKind = VibeAiAttachmentKind.DRIVE
                documentLauncher.launch(arrayOf("application/*", "text/*", "image/*"))
            }
            VibeAiMenuTool.DOCUMENT -> {
                pendingDocKind = VibeAiAttachmentKind.DOCUMENT
                documentLauncher.launch(
                    arrayOf(
                        "text/plain",
                        "text/markdown",
                        "text/csv",
                        "application/pdf",
                        "application/json",
                        "application/msword",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                    )
                )
            }
            VibeAiMenuTool.CAMERA -> cameraLauncher.launch(null)
            VibeAiMenuTool.GALLERY -> galleryLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
            VibeAiMenuTool.YOUTUBE -> {
                vibeVm.setAttachmentBubbleOpen(false)
                showYouTubePickerDialog = true
            }
            VibeAiMenuTool.LINK -> {
                vibeVm.setAttachmentBubbleOpen(false)
                linkInput = ""
                showLinkDialog = true
            }
            VibeAiMenuTool.VOICE -> {
                vibeVm.enterVoiceMode()
            }
        }
    }

    fun shareActiveOrLatestConversation() {
        val conv = uiState.activeConversation ?: uiState.conversations.firstOrNull()
        val payload = if (conv != null && conv.messages.isNotEmpty()) {
            VibeAiStorage.encodeForShare(conv)
        } else {
            "VIBE AI en VIBEATS · Asistente inteligente con Google Gemini (${uiState.selectedModel.displayName})."
        }
        runCatching {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, payload)
            }
            context.startActivity(Intent.createChooser(send, "Compartir chat de VIBE AI"))
        }
    }

    BackHandler {
        when {
            showModelDialog -> showModelDialog = false
            showLinkDialog -> showLinkDialog = false
            showYouTubePickerDialog -> showYouTubePickerDialog = false
            showConnectorsDialog -> showConnectorsDialog = false
            showHelpDialog -> showHelpDialog = false
            showAboutDialog -> showAboutDialog = false
            uiState.isDrawerOpen -> vibeVm.setDrawerOpen(false)
            uiState.isAttachmentBubbleOpen -> vibeVm.setAttachmentBubbleOpen(false)
            uiState.screenMode == VibeAiScreenMode.VOICE -> vibeVm.exitVoiceMode()
            uiState.screenMode == VibeAiScreenMode.CONVERSATION -> vibeVm.backFromConversationOrVoice()
            uiState.selectedTab != VibeAiTab.HOME -> vibeVm.selectTab(VibeAiTab.HOME)
            else -> triggerAnimatedExit()
        }
    }

    val isRichWave = uiState.screenMode == VibeAiScreenMode.VOICE || uiState.screenMode == VibeAiScreenMode.CONVERSATION

    AnimatedVisibility(
        visible = isScreenVisible,
        enter = fadeIn(tween(220)) +
            scaleIn(initialScale = 0.97f, animationSpec = tween(240, easing = FastOutSlowInEasing)) +
            slideInVertically(animationSpec = tween(240, easing = FastOutSlowInEasing)) { it / 18 },
        exit = fadeOut(tween(180)) +
            scaleOut(targetScale = 0.97f, animationSpec = tween(190, easing = FastOutSlowInEasing)) +
            slideOutVertically(animationSpec = tween(190, easing = FastOutSlowInEasing)) { it / 18 }
    ) {
        VibeAiPearlBackground(
            richWaveMesh = isRichWave,
            modifier = Modifier.testTag("vibe_ai_host_screen")
        ) {
            AnimatedContent(
                targetState = uiState.screenMode,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    if (forward) {
                        (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 14 })
                            .togetherWith(
                                fadeOut(tween(180)) +
                                    slideOutHorizontally(tween(200)) { -it / 18 }
                            )
                    } else {
                        (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 14 })
                            .togetherWith(
                                fadeOut(tween(180)) +
                                    slideOutHorizontally(tween(200)) { it / 18 }
                            )
                    }
                },
                label = "vibe_ai_screen_mode"
            ) { mode ->
                when (mode) {
                    VibeAiScreenMode.VOICE -> {
                        VibeAiVoiceScreen(
                            uiState = uiState,
                            voiceState = voiceState,
                            waveformBars = waveformBars,
                            liveTranscript = liveTranscript,
                            errorMessage = voiceError,
                            onBack = { vibeVm.exitVoiceMode() },
                            onRetryOrResumeListening = { vibeVm.startVoiceListeningTurn() },
                            onPauseOrInterrupt = { vibeVm.voiceController.pauseAll() },
                            onStopAndExit = { vibeVm.exitVoiceMode() },
                            onToggleAutoSpeak = { vibeVm.setAutoSpeakVoice(it) },
                            onSwitchLanguage = { vibeVm.setVoiceLanguage(it) }
                        )
                    }

                    VibeAiScreenMode.CONVERSATION -> {
                        val conv = uiState.activeConversation
                        if (conv != null) {
                            VibeAiConversationScreen(
                                uiState = uiState,
                                appState = appState,
                                conversation = conv,
                                inputText = uiState.draftText,
                                onInputChange = { vibeVm.updateDraftText(it) },
                                onBack = { vibeVm.backFromConversationOrVoice() },
                                onNewChat = {
                                    vibeVm.updateDraftText("")
                                    vibeVm.startNewConversation(enterConversationScreen = false)
                                },
                                onSwitchModel = { showModelDialog = true },
                                onOpenVoiceMode = { vibeVm.enterVoiceMode() },
                                onShareConversation = { shareActiveOrLatestConversation() },
                                onClearMessages = { vibeVm.clearActiveConversationMessages() },
                                onToggleAttachments = { vibeVm.toggleAttachmentBubble() },
                                onRemoveAttachment = { vibeVm.removePendingAttachment(it) },
                                onSend = { vibeVm.sendMessage(uiState.draftText) },
                                onCancel = { vibeVm.cancelActiveGeneration() },
                                onRetry = { vibeVm.retryMessage(it) },
                                onPlayCard = { vibeVm.playMusicCard(it) },
                                onToggleFavoriteCard = { vibeVm.toggleFavoriteCard(it) },
                                onAddCardToPlaylist = { vibeVm.openPlaylistPickerForCard(it) },
                                onSelectMenuTool = ::handleToolClick
                            )
                        } else {
                            LaunchedEffect(Unit) {
                                vibeVm.backFromConversationOrVoice()
                            }
                        }
                    }

                    VibeAiScreenMode.MAIN_TABS -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                VibeAiTopChromeBar(
                                    uiState = uiState,
                                    onOpenDrawer = { vibeVm.setDrawerOpen(true) },
                                    onSelectModel = { vibeVm.selectModel(it) },
                                    onShare = { shareActiveOrLatestConversation() },
                                    onInfo = { showAboutDialog = true }
                                )

                                Box(
                                    contentAlignment = Alignment.TopCenter,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    AnimatedContent(
                                        targetState = uiState.selectedTab,
                                        transitionSpec = {
                                            fadeIn(tween(190, easing = FastOutSlowInEasing)) togetherWith
                                                fadeOut(tween(140))
                                        },
                                        label = "vibe_ai_tab_content"
                                    ) { tab ->
                                        when (tab) {
                                            VibeAiTab.HOME -> {
                                                VibeAiHomeContent(
                                                    uiState = uiState,
                                                    onSuggestionClick = { prompt ->
                                                        vibeVm.sendMessage(prompt)
                                                    }
                                                )
                                            }
                                            VibeAiTab.EXPLORE -> {
                                                VibeAiExploreTab(
                                                    onLaunchPrompt = { prompt ->
                                                        vibeVm.startNewConversation(enterConversationScreen = true)
                                                        vibeVm.sendMessage(prompt)
                                                    }
                                                )
                                            }
                                            VibeAiTab.HISTORY -> {
                                                VibeAiHistoryTab(
                                                    uiState = uiState,
                                                    onSearchQueryChange = { vibeVm.updateHistoryQuery(it) },
                                                    onNewConversation = { vibeVm.startNewConversation(enterConversationScreen = false) },
                                                    onOpenConversation = { vibeVm.openConversation(it) },
                                                    onRenameConversation = { id, t -> vibeVm.renameConversation(id, t) },
                                                    onDeleteConversation = { vibeVm.deleteConversation(it) }
                                                )
                                            }
                                            VibeAiTab.SETTINGS -> {
                                                VibeAiSettingsTab(
                                                    uiState = uiState,
                                                    isDarkTheme = isDarkTheme,
                                                    onSelectModel = { vibeVm.selectModel(it) },
                                                    onToggleAutoSpeakVoice = { vibeVm.setAutoSpeakVoice(it) },
                                                    onToggleDarkTheme = { dark ->
                                                        store.setSetting("apariencia", "tema", if (dark) "dark" else "light")
                                                    },
                                                    onToggleMemory = { vibeVm.setMemoryEnabled(it) },
                                                    onRemoveMemoryArtist = { vibeVm.removeMemoryArtist(it) },
                                                    onRemoveMemoryGenre = { vibeVm.removeMemoryGenre(it) },
                                                    onRemoveMemoryNote = { vibeVm.removeMemoryNote(it) },
                                                    onClearMemory = { vibeVm.clearAllMemory() },
                                                    onOpenConnectors = { showConnectorsDialog = true },
                                                    onOpenHelp = { showHelpDialog = true },
                                                    onOpenAbout = { showAboutDialog = true }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Bottom floating chrome: Attachment bubble + Composer + 4-tab capsule (IME-safe)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .imePadding()
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                if (uiState.selectedTab == VibeAiTab.HOME) {
                                    VibeAiAttachmentBubbleMenu(
                                        visible = uiState.isAttachmentBubbleOpen,
                                        onSelectTool = ::handleToolClick
                                    )

                                    VibeAiComposerBar(
                                        inputText = uiState.draftText,
                                        onInputChange = { vibeVm.updateDraftText(it) },
                                        pendingAttachments = uiState.pendingAttachments,
                                        isSending = uiState.isSending,
                                        isAttachmentOpen = uiState.isAttachmentBubbleOpen,
                                        onToggleAttachments = { vibeVm.toggleAttachmentBubble() },
                                        onRemoveAttachment = { vibeVm.removePendingAttachment(it) },
                                        onSend = { vibeVm.sendMessage(uiState.draftText) },
                                        onQuickVoice = { vibeVm.enterVoiceMode() },
                                        onCancel = { vibeVm.cancelActiveGeneration() }
                                    )
                                }

                                AnimatedVisibility(
                                    visible = !isImeVisible,
                                    enter = fadeIn(tween(180)) + expandVertically(tween(180)),
                                    exit = fadeOut(tween(120)) + shrinkVertically(tween(140))
                                ) {
                                    VibeAiBottomNavCapsule(
                                        selectedTab = uiState.selectedTab,
                                        onSelectTab = { vibeVm.selectTab(it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Panel 3: Lateral Drawer Overlay
            VibeAiSideDrawer(
                visible = uiState.isDrawerOpen,
                appState = appState,
                selectedTab = uiState.selectedTab,
                isDarkTheme = isDarkTheme,
                onToggleDarkTheme = { dark ->
                    store.setSetting("apariencia", "tema", if (dark) "dark" else "light")
                },
                onSelectTab = { vibeVm.selectTab(it) },
                onOpenProfile = {
                    vibeVm.setDrawerOpen(false)
                    onOpenProfileDrawerLink()
                },
                onOpenHelp = {
                    vibeVm.setDrawerOpen(false)
                    showHelpDialog = true
                },
                onOpenAbout = {
                    vibeVm.setDrawerOpen(false)
                    showAboutDialog = true
                },
                onOpenConnectors = {
                    vibeVm.setDrawerOpen(false)
                    showConnectorsDialog = true
                },
                onDismiss = { vibeVm.setDrawerOpen(false) }
            )
        }
    }

    // --- Interactive Dialogs ---

    if (showModelDialog) {
        AlertDialog(
            onDismissRequest = { showModelDialog = false },
            title = { Text("Seleccionar modelo Gemini") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VibeAiModelCatalog.models.forEach { option ->
                        val active = option.id == uiState.selectedModelId
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (active) 1.5.dp else 0.8.dp,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    vibeVm.selectModel(option.id)
                                    showModelDialog = false
                                }
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "${option.displayName} ${if (active) "✓" else ""}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${option.id} · ${option.description}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showModelDialog = false }) { Text("Cerrar") }
            }
        )
    }

    if (showLinkDialog) {
        AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            title = { Text("Adjuntar enlace") },
            text = {
                OutlinedTextField(
                    value = linkInput,
                    onValueChange = { linkInput = it },
                    placeholder = { Text("https://music.youtube.com/watch?v=...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vibeVm.addLinkAttachment(linkInput)
                        showLinkDialog = false
                    }
                ) { Text("Adjuntar") }
            },
            dismissButton = {
                TextButton(onClick = { showLinkDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showYouTubePickerDialog) {
        VibeAiYouTubePickerDialog(
            onSelect = { yt ->
                vibeVm.addYouTubeAttachment(yt)
                showYouTubePickerDialog = false
            },
            onDismiss = { showYouTubePickerDialog = false }
        )
    }

    if (showConnectorsDialog) {
        val geminiLevel = when {
            !diagnosticSnapshot.appCheckReady -> VibeAiCheckLevel.ERROR
            diagnosticSnapshot.isDebugBuild && !diagnosticSnapshot.debugTokenFromIntent -> VibeAiCheckLevel.WARN
            diagnosticSnapshot.lastCategory != VibeAiErrorCategory.NONE -> VibeAiCheckLevel.WARN
            diagnosticSnapshot.lastLatencyMs != null -> VibeAiCheckLevel.OK
            else -> VibeAiCheckLevel.PENDING
        }
        val geminiDetail = buildString {
            append(diagnosticSnapshot.appCheckProvider)
            if (diagnosticSnapshot.lastStatusSummary.isNotBlank()) {
                append(" · ")
                append(diagnosticSnapshot.lastStatusSummary)
            }
        }
        AlertDialog(
            onDismissRequest = { showConnectorsDialog = false },
            title = { Text("Conectores VIBE AI") },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(max = 380.dp)
                ) {
                    item {
                        ConnectorStatusRow(
                            title = "Google Gemini (${uiState.selectedModelId})",
                            detail = geminiDetail,
                            level = geminiLevel
                        )
                    }
                    item {
                        ConnectorStatusRow("Motor de Audio VIBEATS", "Reproducción, cola y control en tiempo real", VibeAiCheckLevel.OK)
                    }
                    item {
                        ConnectorStatusRow("YouTube Music", "Búsqueda y cards reproducibles", VibeAiCheckLevel.OK)
                    }
                    item {
                        ConnectorStatusRow("Biblioteca Local (${appState.playlists.size} playlists)", "Favoritos, estadísticas y playlists inteligentes", VibeAiCheckLevel.OK)
                    }
                    item {
                        ConnectorStatusRow("Voz Nativa Android", "SpeechRecognizer RMS + TextToSpeech", VibeAiCheckLevel.OK)
                    }
                    if (BuildConfig.DEBUG && diagnosticSnapshot.localDebugToken.isNotBlank()) {
                        item {
                            PersonalDebugTokenCard(debugToken = diagnosticSnapshot.localDebugToken)
                        }
                    }
                    item {
                        DiagnosticsReportSection(
                            report = diagnosticReport,
                            isRunning = isRunningDiagnostics,
                            inCooldown = diagnosticSnapshot.appCheckCooldownUntilMs > System.currentTimeMillis(),
                            lastRootError = diagnosticSnapshot.lastRealAppCheckError,
                            onRunDiagnostics = { vibeVm.runDiagnostics(forceTokenRefresh = false) },
                            onForceTokenRefresh = { vibeVm.runDiagnostics(forceTokenRefresh = true) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showConnectorsDialog = false }) { Text("Listo") }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("Ayuda y soporte · VIBE AI") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• Conversa sobre cualquier tema: ciencia, código, escritura, cultura o música.")
                    Text("• Pide acciones reales en VIBEATS: \"pon algo energético\", \"crea una playlist para estudiar\", \"sube el volumen al 80%\", \"agrega Daft Punk a la cola\".")
                    Text("• Usa el botón (+) para adjuntar imágenes, cámara, archivos, enlaces o videos de YouTube, o activa el Modo Voz en vivo.")
                    Text("• La memoria musical es opcional y puedes gestionarla en Ajustes.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) { Text("Entendido") }
            }
        )
    }

    if (showAboutDialog) {
        val recentErrors = remember(showAboutDialog, diagnosticReport) { VibeAiErrorLog.snapshot() }
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Acerca de VIBEATS y VIBE AI") },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.heightIn(max = 380.dp)
                ) {
                    item {
                        Text("VIBEATS v${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.Bold)
                    }
                    item {
                        Text(
                            "Asistente VIBE AI impulsado por Google Gemini (${uiState.selectedModelId}) vía Firebase AI Logic y protegido con App Check (${diagnosticSnapshot.appCheckProvider}) sin exponer claves API en el cliente.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    item {
                        Text(
                            text = buildString {
                                append("Estado: ${diagnosticSnapshot.lastStatusSummary}")
                                if (diagnosticSnapshot.projectId.isNotBlank()) {
                                    append(" · proyecto ${diagnosticSnapshot.projectId}")
                                }
                                if (diagnosticSnapshot.lastTokenRefreshCount > 0) {
                                    append(" · renovaciones: ${diagnosticSnapshot.lastTokenRefreshCount}")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (BuildConfig.DEBUG && diagnosticSnapshot.localDebugToken.isNotBlank()) {
                        item {
                            PersonalDebugTokenCard(debugToken = diagnosticSnapshot.localDebugToken)
                        }
                    }
                    item {
                        DiagnosticsReportSection(
                            report = diagnosticReport,
                            isRunning = isRunningDiagnostics,
                            inCooldown = diagnosticSnapshot.appCheckCooldownUntilMs > System.currentTimeMillis(),
                            lastRootError = diagnosticSnapshot.lastRealAppCheckError,
                            onRunDiagnostics = { vibeVm.runDiagnostics(forceTokenRefresh = false) },
                            onForceTokenRefresh = { vibeVm.runDiagnostics(forceTokenRefresh = true) },
                            buttonLabel = "Probar conexión y App Check"
                        )
                    }
                    if (recentErrors.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.heightIn(min = 4.dp))
                            Text(
                                text = "Registro reciente (${recentErrors.size} eventos):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = recentErrors.take(4).joinToString("\n") {
                                    "[${it.source}] ${VibeAiDiagnostics.sanitizeSensitiveText(it.message, 90)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Cerrar") }
            }
        )
    }
}

@Suppress("DEPRECATION")
@Composable
private fun PersonalDebugTokenCard(debugToken: String) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(
            text = "Modo personal (Debug App Check)",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Autoriza este token una sola vez en Firebase Console → App Check → Android → Administrar tokens de depuración:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = debugToken,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.onSurface
        )
        OutlinedButton(
            onClick = {
                clipboard.setText(AnnotatedString(debugToken))
                copied = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("vibe_ai_copy_debug_token_dialog_button")
        ) {
            Text(if (copied) "Token debug copiado ✓" else "Copiar token debug")
        }
        TextButton(
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(VibeAiAppCheckManager.FIREBASE_APPCHECK_CONSOLE_URL))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("vibe_ai_open_firebase_appcheck_dialog_button")
        ) {
            Text("Abrir Firebase App Check")
        }
    }
}

@Composable
private fun DiagnosticsReportSection(
    report: VibeAiDiagnosticReport?,
    isRunning: Boolean,
    inCooldown: Boolean = false,
    lastRootError: String = "",
    onRunDiagnostics: () -> Unit,
    onForceTokenRefresh: () -> Unit,
    buttonLabel: String = "Ejecutar diagnóstico"
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = onRunDiagnostics,
            enabled = !isRunning,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("vibe_ai_run_diagnostics_button")
        ) {
            if (isRunning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Verificando…")
            } else {
                Text(buttonLabel)
            }
        }
        OutlinedButton(
            onClick = onForceTokenRefresh,
            enabled = !isRunning && !inCooldown,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("vibe_ai_force_refresh_token_button")
        ) {
            Text(if (inCooldown) "Renovación en pausa temporal" else "Forzar renovación de token")
        }
        if (lastRootError.isNotBlank()) {
            Text(
                text = "Causa raíz registrada: $lastRootError",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        if (report != null) {
            Text(
                text = report.summary,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = when (report.overallLevel) {
                    VibeAiCheckLevel.OK -> MaterialTheme.colorScheme.primary
                    VibeAiCheckLevel.WARN -> MaterialTheme.colorScheme.tertiary
                    VibeAiCheckLevel.ERROR -> MaterialTheme.colorScheme.error
                    VibeAiCheckLevel.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            report.checks.forEach { check ->
                ConnectorStatusRow(
                    title = check.label,
                    detail = check.detail,
                    level = check.level
                )
            }
        }
    }
}

@Composable
private fun ConnectorStatusRow(
    title: String,
    detail: String,
    level: VibeAiCheckLevel = VibeAiCheckLevel.OK
) {
    val icon = when (level) {
        VibeAiCheckLevel.OK -> Icons.Rounded.CheckCircle
        VibeAiCheckLevel.WARN -> Icons.Rounded.WarningAmber
        VibeAiCheckLevel.ERROR -> Icons.Rounded.ErrorOutline
        VibeAiCheckLevel.PENDING -> Icons.Rounded.Schedule
    }
    val tint = when (level) {
        VibeAiCheckLevel.OK -> MaterialTheme.colorScheme.primary
        VibeAiCheckLevel.WARN -> MaterialTheme.colorScheme.tertiary
        VibeAiCheckLevel.ERROR -> MaterialTheme.colorScheme.error
        VibeAiCheckLevel.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Column {
            Text(text = title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(text = detail, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun VibeAiYouTubePickerDialog(
    onSelect: (YouTubeTrack) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<YouTubeTrack>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adjuntar canción de YouTube") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Buscar canción o artista") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (query.isBlank()) return@Button
                            searching = true
                            error = null
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    YouTubeApi.searchOfficialAudio(query.trim(), 8)
                                }
                                searching = false
                                res.onSuccess { list ->
                                    results = list.take(8)
                                }.onFailure { err ->
                                    error = err.message ?: "Error al buscar"
                                }
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Buscar", modifier = Modifier.size(18.dp))
                    }
                }

                if (searching) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(26.dp))
                    }
                }
                error?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.heightIn(max = 260.dp)
                ) {
                    items(results, key = { it.videoId }) { yt ->
                        val ytArtist = remember(yt.videoId) {
                            YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle).first
                                .ifBlank { yt.channelTitle }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(yt) }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Rounded.PlayCircleFilled, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(yt.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(ytArtist, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

package com.example.vibeai.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import com.example.BuildConfig
import com.example.data.EssntUiState
import com.example.ui.components.EssntLogo
import com.example.vibeai.VibeAiAppCheckManager
import com.example.vibeai.VibeAiConversation
import com.example.vibeai.VibeAiDiagnostics
import com.example.vibeai.VibeAiErrorCategory
import com.example.vibeai.VibeAiMessage
import com.example.vibeai.VibeAiModelCatalog
import com.example.vibeai.VibeAiMusicCard
import com.example.vibeai.VibeAiUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Top bar used on Home / Explore / History / Settings tabs matching Panel 1:
 * [☰] [v Modelo]  ---  [Share | (i)]
 */
@Composable
fun VibeAiTopChromeBar(
    uiState: VibeAiUiState,
    onOpenDrawer: () -> Unit,
    onSelectModel: (String) -> Unit,
    onShare: () -> Unit,
    onInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()
    var modelMenuExpanded by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VibeAiGlassCircleButton(
                icon = Icons.Rounded.Menu,
                contentDescription = "Abrir menú lateral",
                onClick = onOpenDrawer,
                testTag = "vibe_ai_drawer_button",
                visualSize = 42.dp
            )

            Box {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .shadow(6.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.08f))
                        .clip(CircleShape)
                        .background(c.glassSurfaceStrong)
                        .border(0.8.dp, c.glassBorder, CircleShape)
                        .clickable { modelMenuExpanded = true }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("vibe_ai_model_selector_pill")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Cambiar modelo",
                        tint = c.inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (uiState.selectedModelId == VibeAiModelCatalog.DEFAULT_MODEL_ID) {
                            "Modelo"
                        } else {
                            uiState.selectedModel.displayName.removePrefix("Gemini ")
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        ),
                        color = c.inkPrimary
                    )
                }

                DropdownMenu(
                    expanded = modelMenuExpanded,
                    onDismissRequest = { modelMenuExpanded = false }
                ) {
                    VibeAiModelCatalog.models.forEach { option ->
                        val active = option.id == uiState.selectedModelId
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = "${option.displayName} ${if (active) "✓" else ""}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "${option.id} · ${option.badge}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.inkSecondary
                                    )
                                }
                            },
                            onClick = {
                                modelMenuExpanded = false
                                onSelectModel(option.id)
                            }
                        )
                    }
                }
            }
        }

        // Grouped top-right glass capsule [ Share | Info ]
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .height(48.dp)
                .shadow(6.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.08f))
                .clip(CircleShape)
                .background(c.glassSurfaceStrong)
                .border(0.8.dp, c.glassBorder, CircleShape)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onShare)
                    .testTag("vibe_ai_top_share_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.IosShare,
                    contentDescription = "Compartir o exportar",
                    tint = c.inkPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }

            Box(
                modifier = Modifier
                    .width(0.6.dp)
                    .height(22.dp)
                    .background(c.glassDivider)
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onInfo)
                    .testTag("vibe_ai_top_info_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "Información de VIBE AI",
                    tint = c.inkPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private data class VibeAiQuickSuggestion(
    val label: String,
    val prompt: String,
    val icon: ImageVector,
    val testTag: String
)

/**
 * Panel 1: Main VIBE AI Home Screen ("¿En qué puedo ayudarte?")
 * Integrates gentle breathing logo motion and quick contextual glass suggestion chips.
 */
@Composable
fun VibeAiHomeContent(
    uiState: VibeAiUiState,
    onSuggestionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()
    val pulseTransition = rememberInfiniteTransition(label = "vibe_ai_home_logo")
    val logoScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_scale"
    )

    val quickSuggestions = remember {
        listOf(
            VibeAiQuickSuggestion(
                label = "Crear playlist",
                prompt = "Crea una playlist de 6 canciones con buena energía para escuchar ahora.",
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                testTag = "vibe_ai_quick_playlist"
            ),
            VibeAiQuickSuggestion(
                label = "¿Qué está sonando?",
                prompt = "¿Qué canción está sonando ahora mismo y qué información tienes sobre ella?",
                icon = Icons.Rounded.GraphicEq,
                testTag = "vibe_ai_quick_current"
            ),
            VibeAiQuickSuggestion(
                label = "Recomendar música",
                prompt = "Revisa mis estadísticas reales y recomiéndame 5 canciones ideales para mí.",
                icon = Icons.Rounded.AutoAwesome,
                testTag = "vibe_ai_quick_recommend"
            )
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .padding(bottom = 110.dp)
        ) {
            Box(modifier = Modifier.scale(logoScale)) {
                EssntLogo(size = 64.dp)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "¿En qué puedo ayudarte?",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 23.sp
                ),
                color = c.inkPrimary,
                textAlign = TextAlign.Center
            )

            if (uiState.selectedModelId != VibeAiModelCatalog.DEFAULT_MODEL_ID) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = CircleShape,
                    color = c.chipBg,
                    modifier = Modifier.border(0.7.dp, c.chipBorder, CircleShape)
                ) {
                    Text(
                        text = "${uiState.selectedModel.displayName} activo",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.inkSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                quickSuggestions.forEach { suggestion ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .shadow(4.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.06f))
                            .clip(CircleShape)
                            .background(c.glassSurfaceStrong)
                            .border(0.8.dp, c.glassBorder, CircleShape)
                            .clickable { onSuggestionClick(suggestion.prompt) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag(suggestion.testTag)
                    ) {
                        Icon(
                            imageVector = suggestion.icon,
                            contentDescription = null,
                            tint = c.accentViolet,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = suggestion.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = c.inkPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Panel 5: Full Conversation Screen with curved dome logo header, right user bubbles,
 * unbubbled VIBE AI Markdown responses directly on pearlescent waves, live progress cards,
 * one-time message animations, copy/retry actions, and proper IME/keyboard layout handling.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VibeAiConversationScreen(
    uiState: VibeAiUiState,
    appState: EssntUiState,
    conversation: VibeAiConversation,
    inputText: String,
    onInputChange: (String) -> Unit,
    onBack: () -> Unit,
    onNewChat: () -> Unit,
    onSwitchModel: () -> Unit,
    onOpenVoiceMode: () -> Unit,
    onShareConversation: () -> Unit,
    onClearMessages: () -> Unit,
    onToggleAttachments: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSend: () -> Unit,
    onCancel: () -> Unit,
    onRetry: (VibeAiMessage) -> Unit,
    onPlayCard: (VibeAiMusicCard) -> Unit,
    onToggleFavoriteCard: (VibeAiMusicCard) -> Unit,
    onAddCardToPlaylist: (VibeAiMusicCard) -> Unit,
    onSelectMenuTool: (VibeAiMenuTool) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var overflowOpen by remember { mutableStateOf(false) }

    // Track message IDs already animated so scrolling never replays entrance animations
    val animatedMessageIds = remember(conversation.id) { mutableStateMapOf<String, Boolean>() }
    val isImeVisible = WindowInsets.isImeVisible

    val messages = conversation.messages
    val totalItemCount = messages.size + if (uiState.isSending) 1 else 0

    val isNearBottom by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            layout.totalItemsCount <= 1 || lastVisible >= (layout.totalItemsCount - 2).coerceAtLeast(0)
        }
    }
    val showScrollToBottom by remember {
        derivedStateOf { totalItemCount > 2 && !isNearBottom }
    }

    LaunchedEffect(messages.size, uiState.isSending, isImeVisible) {
        if (totalItemCount > 0) {
            listState.animateScrollToItem((totalItemCount - 1).coerceAtLeast(0))
        }
    }

    val streamChunkKey = uiState.streamingReplyText.length / 48
    val progressKey = uiState.activeProgressStages.joinToString(",") { "${it.id}:${it.status}" }
    LaunchedEffect(streamChunkKey, progressKey) {
        if (uiState.isSending && isNearBottom && totalItemCount > 0) {
            listState.animateScrollToItem((totalItemCount - 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Top bar matching Panel 5: [<]   (Logo + VIBEATS)   [...]
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            VibeAiGlassCircleButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Volver",
                onClick = onBack,
                testTag = "vibe_ai_chat_back_button"
            )

            // Soft curved translucent dome brand header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .shadow(4.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.06f))
                    .clip(RoundedCornerShape(28.dp))
                    .background(c.glassSurface)
                    .border(0.8.dp, c.glassBorder, RoundedCornerShape(28.dp))
                    .padding(horizontal = 22.dp, vertical = 8.dp)
            ) {
                EssntLogo(size = 24.dp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "VIBEATS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        fontSize = 10.sp
                    ),
                    color = c.inkPrimary
                )
            }

            Box {
                VibeAiGlassCircleButton(
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = "Opciones de chat",
                    onClick = { overflowOpen = true },
                    testTag = "vibe_ai_chat_menu_button"
                )

                DropdownMenu(
                    expanded = overflowOpen,
                    onDismissRequest = { overflowOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Nueva conversación") },
                        onClick = {
                            overflowOpen = false
                            onNewChat()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Cambiar modelo (${uiState.selectedModel.displayName})") },
                        onClick = {
                            overflowOpen = false
                            onSwitchModel()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Hablar por voz") },
                        onClick = {
                            overflowOpen = false
                            onOpenVoiceMode()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Compartir conversación") },
                        onClick = {
                            overflowOpen = false
                            onShareConversation()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Limpiar mensajes") },
                        onClick = {
                            overflowOpen = false
                            onClearMessages()
                        }
                    )
                }
            }
        }

        // Messages Feed + floating scroll-to-bottom button
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 8.dp,
                    bottom = 14.dp
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .align(Alignment.TopCenter)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val shouldAnimate = animatedMessageIds[msg.id] != true
                    VibeAiOneTimeEntrance(
                        key = msg.id,
                        shouldAnimate = shouldAnimate,
                        onAnimated = { animatedMessageIds[msg.id] = true }
                    ) {
                        VibeAiMessageItem(
                            message = msg,
                            appState = appState,
                            onRetry = onRetry,
                            onPlayCard = onPlayCard,
                            onToggleFavoriteCard = onToggleFavoriteCard,
                            onAddCardToPlaylist = onAddCardToPlaylist
                        )
                    }
                }

                if (uiState.isSending) {
                    item(key = "streaming_live_slot") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing))
                        ) {
                            AnimatedVisibility(
                                visible = uiState.activeProgressStages.isNotEmpty(),
                                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                                exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
                            ) {
                                VibeAiProgressCard(
                                    stages = uiState.activeProgressStages,
                                    defaultExpanded = true
                                )
                            }

                            if (uiState.streamingReplyText.isBlank() && uiState.activeProgressStages.isEmpty()) {
                                VibeAiThinkingIndicator(
                                    label = "VIBE AI está pensando"
                                )
                            } else if (uiState.streamingReplyText.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = c.accentViolet,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "VIBE AI · ${uiState.selectedModel.displayName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.inkSecondary
                                    )
                                }
                                VibeAiMarkdownText(markdown = uiState.streamingReplyText)
                            }
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showScrollToBottom,
                enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.85f),
                exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.85f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 10.dp)
            ) {
                VibeAiGlassCircleButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Ir al último mensaje",
                    onClick = {
                        scope.launch {
                            if (totalItemCount > 0) {
                                listState.animateScrollToItem((totalItemCount - 1).coerceAtLeast(0))
                            }
                        }
                    },
                    testTag = "vibe_ai_scroll_to_bottom_button",
                    visualSize = 42.dp
                )
            }
        }

        // Bottom Composer + Attachment Bubble cleanly stacked above IME
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            AnimatedVisibility(
                visible = uiState.isAttachmentBubbleOpen,
                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
            ) {
                Box(modifier = Modifier.padding(bottom = 8.dp)) {
                    VibeAiAttachmentBubbleMenu(
                        visible = uiState.isAttachmentBubbleOpen,
                        onSelectTool = onSelectMenuTool
                    )
                }
            }

            VibeAiComposerBar(
                inputText = inputText,
                onInputChange = onInputChange,
                pendingAttachments = uiState.pendingAttachments,
                isSending = uiState.isSending,
                isAttachmentOpen = uiState.isAttachmentBubbleOpen,
                onToggleAttachments = onToggleAttachments,
                onRemoveAttachment = onRemoveAttachment,
                onSend = onSend,
                onQuickVoice = onOpenVoiceMode,
                onCancel = onCancel
            )
        }
    }
}

@Composable
private fun VibeAiOneTimeEntrance(
    key: String,
    shouldAnimate: Boolean,
    onAnimated: () -> Unit,
    content: @Composable () -> Unit
) {
    val alphaAnim = remember(key) { Animatable(if (shouldAnimate) 0f else 1f) }
    val offsetAnim = remember(key) { Animatable(if (shouldAnimate) 18f else 0f) }

    LaunchedEffect(key, shouldAnimate) {
        if (shouldAnimate) {
            launch {
                alphaAnim.animateTo(1f, tween(durationMillis = 240, easing = FastOutSlowInEasing))
            }
            offsetAnim.animateTo(0f, tween(durationMillis = 280, easing = FastOutSlowInEasing))
            onAnimated()
        }
    }

    Box(
        modifier = Modifier.graphicsLayer {
            alpha = alphaAnim.value
            translationY = offsetAnim.value
        }
    ) {
        content()
    }
}

@Suppress("DEPRECATION")
@Composable
private fun VibeAiMessageItem(
    message: VibeAiMessage,
    appState: EssntUiState,
    onRetry: (VibeAiMessage) -> Unit,
    onPlayCard: (VibeAiMusicCard) -> Unit,
    onToggleFavoriteCard: (VibeAiMusicCard) -> Unit,
    onAddCardToPlaylist: (VibeAiMusicCard) -> Unit
) {
    val c = rememberVibeAiColors()
    val isUser = message.role == "user"
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var copied by remember(message.id) { mutableStateOf(false) }
    var showErrorDetail by remember(message.id) { mutableStateOf(false) }

    if (isUser) {
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (message.attachments.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 6.dp)
                ) {
                    message.attachments.forEach { att ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = c.chipBg,
                            modifier = Modifier.border(0.7.dp, c.chipBorder, RoundedCornerShape(14.dp))
                        ) {
                            Text(
                                text = "${att.kind.label}: ${att.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .shadow(3.dp, RoundedCornerShape(22.dp), ambientColor = Color.Black.copy(alpha = 0.05f))
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.userBubbleBg)
                    .border(0.8.dp, c.userBubbleBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 22.sp),
                    color = c.inkPrimary
                )
            }
        }
    } else {
        // AI response: directly on clean pearlescent background (NO box/bubble)
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing))
        ) {
            if (message.progressStages.isNotEmpty()) {
                VibeAiProgressCard(
                    stages = message.progressStages,
                    defaultExpanded = message.isError
                )
            }

            if (message.isError) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = Color(0xFFD63851),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "No se pudo completar la solicitud",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFD63851)
                    )
                }
            }

            VibeAiMarkdownText(markdown = message.text)

            if (message.isCancelled) {
                Text(
                    text = "Generación detenida",
                    style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                    color = c.inkSecondary
                )
            }

            if (message.isError && (!message.retryPrompt.isNullOrBlank() || !message.errorDetail.isNullOrBlank())) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!message.retryPrompt.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(c.glassSurfaceStrong)
                                .border(0.8.dp, c.glassBorder, CircleShape)
                                .clickable { onRetry(message) }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("vibe_ai_retry_button_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Reintentar",
                                tint = c.accentViolet,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "Reintentar",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = c.inkPrimary
                            )
                        }
                    }

                    if (!message.errorDetail.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .clickable { showErrorDetail = !showErrorDetail }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = if (showErrorDetail) "Ocultar detalle" else "Ver detalle",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.inkSecondary
                            )
                            Icon(
                                imageVector = if (showErrorDetail) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = c.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showErrorDetail && !message.errorDetail.isNullOrBlank()) {
                    Text(
                        text = message.errorDetail.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        ),
                        color = c.inkSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.toolCircleBg)
                            .border(0.6.dp, c.glassBorder, RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    )
                }
            }

            val localDebugToken = if (BuildConfig.DEBUG) VibeAiAppCheckManager.status.localDebugToken else ""
            val parsedErrorCategory = message.errorCategory
                ?.let { name -> VibeAiErrorCategory.entries.firstOrNull { it.name == name } }
                ?: VibeAiErrorCategory.NONE
            val showDebugTokenSetup = BuildConfig.DEBUG &&
                message.isError &&
                localDebugToken.isNotBlank() &&
                VibeAiDiagnostics.isAppCheckCategory(parsedErrorCategory)
            if (showDebugTokenSetup) {
                val context = LocalContext.current
                val debugClipboard = LocalClipboardManager.current
                var debugTokenCopied by remember(message.id) { mutableStateOf(false) }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.glassSurfaceStrong)
                        .border(0.9.dp, c.accentViolet.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Token debug de este dispositivo:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = c.inkPrimary
                    )
                    Text(
                        text = localDebugToken,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp
                        ),
                        color = c.inkSecondary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(c.accentViolet.copy(alpha = 0.14f))
                                .border(0.8.dp, c.accentViolet.copy(alpha = 0.5f), CircleShape)
                                .clickable {
                                    debugClipboard.setText(AnnotatedString(localDebugToken))
                                    debugTokenCopied = true
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("vibe_ai_copy_debug_token_button_${message.id}")
                        ) {
                            Icon(
                                imageVector = if (debugTokenCopied) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                                contentDescription = "Copiar token debug",
                                tint = c.accentViolet,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (debugTokenCopied) "Copiado" else "Copiar token debug",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = c.inkPrimary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(c.toolCircleBg)
                                .border(0.8.dp, c.glassBorder, CircleShape)
                                .clickable {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse(VibeAiAppCheckManager.FIREBASE_APPCHECK_CONSOLE_URL)
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("vibe_ai_open_appcheck_console_button_${message.id}")
                        ) {
                            Text(
                                text = "Abrir Firebase",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = c.accentViolet
                            )
                        }
                    }
                }
            }

            if (message.actions.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    message.actions.forEach { chip ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(c.chipBg)
                                .border(0.7.dp, c.chipBorder, CircleShape)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = c.accentViolet,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = chip.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = c.inkPrimary
                            )
                        }
                    }
                }
            }

            if (message.musicCards.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    message.musicCards.forEach { card ->
                        VibeAiMusicCardRow(
                            card = card,
                            appState = appState,
                            onPlay = { onPlayCard(card) },
                            onToggleFavorite = { onToggleFavoriteCard(card) },
                            onAddToPlaylist = { onAddCardToPlaylist(card) }
                        )
                    }
                }
            }

            // Subtle AI response footer (Copy + Model used) without adding any bubble
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .clickable {
                            clipboard.setText(AnnotatedString(message.text))
                            copied = true
                            scope.launch {
                                delay(1600)
                                copied = false
                            }
                        }
                        .padding(horizontal = 8.dp)
                        .testTag("vibe_ai_copy_message_${message.id}")
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                        contentDescription = "Copiar respuesta",
                        tint = if (copied) c.accentViolet else c.inkSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (copied) "Copiado" else "Copiar",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (copied) c.accentViolet else c.inkSecondary
                    )
                }

                val modelLabel = message.modelUsed?.takeIf { it.isNotBlank() }?.let {
                    VibeAiModelCatalog.find(it).displayName.removePrefix("Gemini ")
                }
                if (!modelLabel.isNullOrBlank()) {
                    Text(
                        text = "· $modelLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.inkSecondary.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

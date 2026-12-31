package com.example.vibeai.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EssntUiState
import com.example.ui.components.EssntLogo
import com.example.vibeai.VibeAiConversation
import com.example.vibeai.VibeAiMessage
import com.example.vibeai.VibeAiModelCatalog
import com.example.vibeai.VibeAiMusicCard
import com.example.vibeai.VibeAiUiState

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

/**
 * Panel 1: Main VIBE AI Home Screen ("¿En qué puedo ayudarte?")
 */
@Composable
fun VibeAiHomeContent(
    uiState: VibeAiUiState,
    onSuggestionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            EssntLogo(size = 64.dp)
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
        }
    }
}

/**
 * Panel 5: Full Conversation Screen with curved dome logo header, right user bubbles,
 * unbubbled VIBE AI Markdown responses directly on pearlescent waves, and interactive Music Cards.
 */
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
    onPlayCard: (VibeAiMusicCard) -> Unit,
    onToggleFavoriteCard: (VibeAiMusicCard) -> Unit,
    onAddCardToPlaylist: (VibeAiMusicCard) -> Unit,
    onSelectMenuTool: (VibeAiMenuTool) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()
    val listState = rememberLazyListState()
    var overflowOpen by remember { mutableStateOf(false) }

    val messages = conversation.messages
    LaunchedEffect(messages.size, uiState.streamingReplyText) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem((messages.size).coerceAtLeast(0))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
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

            // Messages Feed
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 8.dp,
                    bottom = 112.dp
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                items(messages, key = { it.id }) { msg ->
                    VibeAiMessageItem(
                        message = msg,
                        appState = appState,
                        onPlayCard = onPlayCard,
                        onToggleFavoriteCard = onToggleFavoriteCard,
                        onAddCardToPlaylist = onAddCardToPlaylist
                    )
                }

                if (uiState.isSending) {
                    item(key = "streaming_live_bubble") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = c.accentViolet,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (uiState.streamingReplyText.isBlank()) {
                                        "VIBE AI está pensando..."
                                    } else {
                                        "VIBE AI · ${uiState.selectedModel.displayName}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.inkSecondary
                                )
                            }
                            if (uiState.streamingReplyText.isNotBlank()) {
                                VibeAiMarkdownText(markdown = uiState.streamingReplyText)
                            }
                        }
                    }
                }
            }
        }

        // Bottom Composer + Attachment Bubble Overlay
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            AnimatedVisibility(visible = uiState.isAttachmentBubbleOpen) {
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
                onQuickVoice = onOpenVoiceMode
            )
        }
    }
}

@Composable
private fun VibeAiMessageItem(
    message: VibeAiMessage,
    appState: EssntUiState,
    onPlayCard: (VibeAiMusicCard) -> Unit,
    onToggleFavoriteCard: (VibeAiMusicCard) -> Unit,
    onAddCardToPlaylist: (VibeAiMusicCard) -> Unit
) {
    val c = rememberVibeAiColors()
    val isUser = message.role == "user"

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
        // AI response: directly on clean background (no box/bubble) matching Panel 5
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (message.progressStages.isNotEmpty()) {
                VibeAiProgressCard(stages = message.progressStages)
            }
            VibeAiMarkdownText(markdown = message.text)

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
        }
    }
}

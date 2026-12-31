package com.example.vibeai.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddToQueue
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.EssntUiState
import com.example.ui.components.UserAvatarView
import com.example.ui.components.rememberRemoteBitmap
import com.example.vibeai.VibeAiAttachment
import com.example.vibeai.VibeAiAttachmentKind
import com.example.vibeai.VibeAiMusicCard
import com.example.vibeai.VibeAiProgressStage
import com.example.vibeai.VibeAiTab

enum class VibeAiMenuTool(
    val label: String,
    val icon: ImageVector,
    val kind: VibeAiAttachmentKind? = null,
    val isVoice: Boolean = false
) {
    FILE("Archivo", Icons.Rounded.AttachFile, VibeAiAttachmentKind.FILE),
    CAMERA("Cámara", Icons.Outlined.PhotoCamera, VibeAiAttachmentKind.CAMERA),
    GALLERY("Galería", Icons.Outlined.PhotoLibrary, VibeAiAttachmentKind.GALLERY),
    DRIVE("Drive", Icons.Rounded.CloudQueue, VibeAiAttachmentKind.DRIVE),
    YOUTUBE("YouTube", Icons.Rounded.PlayCircleFilled, VibeAiAttachmentKind.YOUTUBE),
    LINK("Enlace", Icons.Rounded.Link, VibeAiAttachmentKind.LINK),
    VOICE("Voz", Icons.Rounded.Mic, null, isVoice = true),
    DOCUMENT("Documento", Icons.Outlined.Description, VibeAiAttachmentKind.DOCUMENT)
}

@Composable
fun VibeAiGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    visualSize: Dp = 44.dp
) {
    val c = rememberVibeAiColors()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(visualSize)
                .shadow(6.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.08f))
                .clip(CircleShape)
                .background(c.glassSurface)
                .border(0.8.dp, c.glassBorder, CircleShape)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = c.inkPrimary,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

/**
 * Floating 4-Tab Pill Bar matching Panel 1 & Panel 2: Inicio | Explorar | Historial | Ajustes
 */
@Composable
fun VibeAiBottomNavCapsule(
    selectedTab: VibeAiTab,
    onSelectTab: (VibeAiTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()
    val tabs = VibeAiTab.entries

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .height(64.dp)
            .shadow(14.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.10f))
            .clip(RoundedCornerShape(28.dp))
            .background(c.glassSurfaceStrong)
            .border(0.8.dp, c.glassBorder, RoundedCornerShape(28.dp))
            .padding(horizontal = 6.dp)
    ) {
        tabs.forEachIndexed { index, tab ->
            val selected = tab == selectedTab
            val icon = when (tab) {
                VibeAiTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                VibeAiTab.EXPLORE -> Icons.Rounded.Search
                VibeAiTab.HISTORY -> Icons.Outlined.Schedule
                VibeAiTab.SETTINGS -> Icons.Outlined.Settings
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelectTab(tab) }
                    .testTag("vibe_ai_tab_${tab.name.lowercase()}")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = if (selected) c.inkPrimary else c.inkSecondary,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) c.inkPrimary else c.inkSecondary,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(if (selected) c.indicatorBar else Color.Transparent)
                    )
                }
            }
            if (index < tabs.lastIndex) {
                Box(
                    modifier = Modifier
                        .width(0.6.dp)
                        .height(34.dp)
                        .background(c.glassDivider)
                )
            }
        }
    }
}

/**
 * Floating Composer Row matching Panels 1 & 5: Standalone (+) glass circle + pill input + Send arrow.
 */
@Composable
fun VibeAiComposerBar(
    inputText: String,
    onInputChange: (String) -> Unit,
    pendingAttachments: List<VibeAiAttachment>,
    isSending: Boolean,
    isAttachmentOpen: Boolean,
    onToggleAttachments: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSend: () -> Unit,
    onQuickVoice: () -> Unit,
    onCancel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()
    val canSend = (inputText.isNotBlank() || pendingAttachments.isNotEmpty()) && !isSending
    val actionBgColor by animateColorAsState(
        targetValue = when {
            isSending -> c.accentPink
            canSend -> c.sendActiveBg
            else -> c.sendInactiveBg
        },
        animationSpec = tween(180),
        label = "composer_action_bg"
    )
    val actionScale by animateFloatAsState(
        targetValue = if (canSend || isSending) 1f else 0.94f,
        animationSpec = tween(160),
        label = "composer_action_scale"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
    ) {
        if (pendingAttachments.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp)
            ) {
                pendingAttachments.forEach { att ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.glassSurfaceStrong)
                            .border(0.8.dp, c.glassBorder, RoundedCornerShape(16.dp))
                            .padding(start = 10.dp, end = 4.dp)
                    ) {
                        if (att.bitmap != null) {
                            Image(
                                bitmap = att.bitmap.asImageBitmap(),
                                contentDescription = att.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Icon(
                                imageVector = when (att.kind) {
                                    VibeAiAttachmentKind.YOUTUBE -> Icons.Rounded.PlayCircleFilled
                                    VibeAiAttachmentKind.LINK -> Icons.Rounded.Link
                                    VibeAiAttachmentKind.DOCUMENT -> Icons.Outlined.Description
                                    else -> Icons.Rounded.AttachFile
                                },
                                contentDescription = null,
                                tint = c.accentViolet,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = att.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = c.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 140.dp)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { onRemoveAttachment(att.id) }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Quitar adjunto",
                                tint = c.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Standalone (+) circular glass button
            VibeAiGlassCircleButton(
                icon = if (isAttachmentOpen) Icons.Rounded.Close else Icons.Rounded.Add,
                contentDescription = "Adjuntar o herramientas",
                onClick = onToggleAttachments,
                testTag = "vibe_ai_plus_button",
                visualSize = 46.dp
            )

            // Message input pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .shadow(10.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.08f))
                    .clip(RoundedCornerShape(28.dp))
                    .background(c.glassSurfaceStrong)
                    .border(0.8.dp, c.glassBorder, RoundedCornerShape(28.dp))
                    .padding(start = 18.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp)
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = "Escribe un mensaje...",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                            color = c.inkSecondary
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = onInputChange,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = c.inkPrimary,
                            fontSize = 15.sp,
                            lineHeight = 21.sp
                        ),
                        cursorBrush = SolidColor(c.accentViolet),
                        maxLines = 5,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vibe_ai_message_input")
                    )
                }

                // Quick Voice shortcut when input is empty
                if (inputText.isBlank() && !isSending) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onQuickVoice)
                            .testTag("vibe_ai_quick_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Modo voz",
                            tint = c.inkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Send arrow or Stop circle button while generating
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            enabled = isSending || canSend,
                            onClick = { if (isSending) onCancel() else onSend() }
                        )
                        .testTag(if (isSending) "vibe_ai_stop_button" else "vibe_ai_send_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .scale(actionScale)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(actionBgColor)
                    ) {
                        Icon(
                            imageVector = if (isSending) Icons.Rounded.Stop else Icons.Rounded.ArrowUpward,
                            contentDescription = if (isSending) "Detener generación" else "Enviar mensaje",
                            tint = if (isSending) Color.White else c.sendActiveIcon,
                            modifier = Modifier.size(if (isSending) 19.dp else 20.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Panel 2: Floating Liquid Glass Attachments Bubble with pointer tail above (+).
 */
@Composable
fun VibeAiAttachmentBubbleMenu(
    visible: Boolean,
    onSelectTool: (VibeAiMenuTool) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.92f),
        exit = fadeOut() + scaleOut(targetScale = 0.92f),
        modifier = modifier
    ) {
        val row1 = remember { listOf(VibeAiMenuTool.FILE, VibeAiMenuTool.CAMERA, VibeAiMenuTool.GALLERY, VibeAiMenuTool.DRIVE) }
        val row2 = remember { listOf(VibeAiMenuTool.YOUTUBE, VibeAiMenuTool.LINK, VibeAiMenuTool.VOICE, VibeAiMenuTool.DOCUMENT) }

        Column(
            horizontalAlignment = Alignment.Start,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(18.dp, RoundedCornerShape(26.dp), ambientColor = Color.Black.copy(alpha = 0.14f))
                    .clip(RoundedCornerShape(26.dp))
                    .background(c.glassSurfaceStrong)
                    .border(0.9.dp, c.glassBorder, RoundedCornerShape(26.dp))
                    .padding(horizontal = 12.dp, vertical = 16.dp)
                    .testTag("vibe_ai_attachment_bubble")
            ) {
                listOf(row1, row2).forEach { rowTools ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowTools.forEach { tool ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectTool(tool) }
                                    .padding(vertical = 6.dp)
                                    .testTag("vibe_ai_tool_${tool.name.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(c.toolCircleBg)
                                        .border(0.6.dp, c.glassBorder, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = tool.label,
                                        tint = c.inkPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = tool.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                    color = c.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Pointer tail anchored above the standalone (+) button on the bottom-left
            Canvas(
                modifier = Modifier
                    .padding(start = 18.dp)
                    .size(width = 22.dp, height = 12.dp)
                    .offset(y = (-1).dp)
            ) {
                val tail = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width * 0.42f, size.height)
                    close()
                }
                drawPath(tail, color = c.glassSurfaceStrong)
                val outline = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width * 0.42f, size.height)
                    lineTo(size.width, 0f)
                }
                drawPath(outline, color = c.glassBorder, style = Stroke(width = 1.5f))
            }
        }
    }
}

/**
 * Panel 3: Rounded translucent lateral navigation drawer.
 */
@Composable
fun VibeAiSideDrawer(
    visible: Boolean,
    appState: EssntUiState,
    selectedTab: VibeAiTab,
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSelectTab: (VibeAiTab) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenConnectors: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = rememberVibeAiColors()

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.drawerScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(initialOffsetX = { -it }),
        exit = slideOutHorizontally(targetOffsetX = { -it })
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.78f)
                    .widthIn(max = 320.dp)
                    .shadow(24.dp, RoundedCornerShape(topEnd = 36.dp, bottomEnd = 36.dp))
                    .clip(RoundedCornerShape(topEnd = 36.dp, bottomEnd = 36.dp))
                    .background(c.drawerSurface)
                    .border(0.8.dp, c.glassBorder, RoundedCornerShape(topEnd = 36.dp, bottomEnd = 36.dp))
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 20.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("vibe_ai_side_drawer")
            ) {
                // Top User Profile Glass Pill Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = c.glassSurfaceStrong,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.7.dp, c.glassBorder, RoundedCornerShape(24.dp))
                        .clickable { onOpenProfile() }
                        .testTag("vibe_ai_drawer_profile")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        UserAvatarView(
                            avatar = appState.userAvatar,
                            firstName = appState.userFirstName,
                            lastName = appState.userLastName,
                            fallbackName = appState.displayUserName,
                            isSignedIn = appState.isSignedInWithGoogle,
                            size = 42.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = appState.displayUserName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = c.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (appState.isSignedInWithGoogle) "Cuenta vinculada" else "Usuario gratuito",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.inkSecondary,
                                maxLines = 1
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Abrir perfil",
                            tint = c.inkSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 4 Main Nav Pills
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VibeAiTab.entries.forEach { tab ->
                        val active = tab == selectedTab
                        val icon = when (tab) {
                            VibeAiTab.HOME -> if (active) Icons.Rounded.Home else Icons.Outlined.Home
                            VibeAiTab.EXPLORE -> Icons.Rounded.Search
                            VibeAiTab.HISTORY -> Icons.Outlined.Schedule
                            VibeAiTab.SETTINGS -> Icons.Outlined.Settings
                        }
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = if (active) c.glassSurfaceStrong else Color.Transparent,
                            shadowElevation = if (active) 3.dp else 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .then(
                                    if (active) Modifier.border(0.7.dp, c.glassBorder, RoundedCornerShape(24.dp)) else Modifier
                                )
                                .clickable { onSelectTab(tab) }
                                .testTag("vibe_ai_drawer_nav_${tab.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tab.label,
                                    tint = if (active) c.inkPrimary else c.inkSecondary,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                        fontSize = 15.sp
                                    ),
                                    color = c.inkPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = c.glassDivider, thickness = 0.7.dp)
                Spacer(modifier = Modifier.height(14.dp))

                // Dark mode switch
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onToggleDarkTheme(!isDarkTheme) }
                        .padding(horizontal = 10.dp)
                        .testTag("vibe_ai_drawer_dark_mode")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(c.toolCircleBg)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DarkMode,
                            contentDescription = "Modo oscuro",
                            tint = c.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Modo oscuro",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = c.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = onToggleDarkTheme
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                VibeAiDrawerActionRow(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    label = "Ayuda y soporte",
                    onClick = onOpenHelp,
                    testTag = "vibe_ai_drawer_help"
                )
                VibeAiDrawerActionRow(
                    icon = Icons.Outlined.Info,
                    label = "Acerca de VIBEATS",
                    onClick = onOpenAbout,
                    testTag = "vibe_ai_drawer_about"
                )
                VibeAiDrawerActionRow(
                    icon = Icons.Outlined.Extension,
                    label = "Conectores",
                    onClick = onOpenConnectors,
                    testTag = "vibe_ai_drawer_connectors"
                )
            }
        }
    }
}

@Composable
private fun VibeAiDrawerActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val c = rememberVibeAiColors()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(c.toolCircleBg)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = c.inkPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = c.inkPrimary,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = c.inkSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Interactive Music Card embedded directly inside VIBE AI responses.
 */
@Composable
fun VibeAiMusicCardRow(
    card: VibeAiMusicCard,
    appState: EssntUiState,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()
    val artworkBmp = rememberRemoteBitmap(
        url = card.coverUrl,
        highResVideoId = card.youtubeVideoId
    )
    val isFavorite = remember(card, appState.liked, appState.ytLiked) {
        when {
            !card.youtubeVideoId.isNullOrBlank() -> appState.ytLiked.any { it.videoId == card.youtubeVideoId }
            !card.localTrackId.isNullOrBlank() -> card.localTrackId in appState.liked
            else -> false
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(alpha = 0.06f))
            .clip(RoundedCornerShape(20.dp))
            .background(c.glassSurfaceStrong)
            .border(0.8.dp, c.glassBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onPlay)
            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
            .testTag("vibe_ai_music_card_${card.id}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(c.toolCircleBg)
        ) {
            if (artworkBmp != null) {
                Image(
                    bitmap = artworkBmp.asImageBitmap(),
                    contentDescription = card.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (!card.localTrackId.isNullOrBlank()) {
                Image(
                    painter = painterResource(R.drawable.cover_grafito),
                    contentDescription = card.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = card.title,
                    tint = c.accentViolet,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = card.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = c.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${card.artist} · ${card.album}",
                style = MaterialTheme.typography.bodySmall,
                color = c.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Favorite toggle (>= 48.dp touch target)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggleFavorite)
                .testTag("vibe_ai_card_fav_${card.id}")
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorito",
                tint = if (isFavorite) c.accentPink else c.inkSecondary,
                modifier = Modifier.size(20.dp)
            )
        }

        // Add to playlist (>= 48.dp touch target)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onAddToPlaylist)
                .testTag("vibe_ai_card_playlist_${card.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.AddToQueue,
                contentDescription = "Agregar a playlist",
                tint = c.inkSecondary,
                modifier = Modifier.size(20.dp)
            )
        }

        // Play circular button (>= 48.dp touch target)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onPlay)
                .testTag("vibe_ai_card_play_${card.id}")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(c.sendActiveBg)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Reproducir ${card.title}",
                    tint = c.sendActiveIcon,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun VibeAiThinkingIndicator(
    label: String = "VIBE AI está pensando",
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()
    val transition = rememberInfiniteTransition(label = "vibe_ai_thinking")
    val dot1 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520, delayMillis = 0, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dot1"
    )
    val dot2 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520, delayMillis = 160, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dot2"
    )
    val dot3 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520, delayMillis = 320, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dot3"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .padding(vertical = 4.dp)
            .testTag("vibe_ai_thinking_indicator")
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = c.accentViolet,
            modifier = Modifier
                .size(16.dp)
                .scale(0.9f + dot2 * 0.18f)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = c.inkSecondary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(dot1, dot2, dot3).forEach { alpha ->
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .alpha(alpha)
                        .clip(CircleShape)
                        .background(c.accentViolet)
                )
            }
        }
    }
}

@Composable
fun VibeAiProgressCard(
    stages: List<VibeAiProgressStage>,
    modifier: Modifier = Modifier,
    defaultExpanded: Boolean = true
) {
    val c = rememberVibeAiColors()
    if (stages.isEmpty()) return

    val completedCount = stages.count { it.status == VibeAiProgressStage.STATUS_COMPLETED }
    val failedCount = stages.count { it.status == VibeAiProgressStage.STATUS_FAILED }
    val isRunning = stages.any { it.status == VibeAiProgressStage.STATUS_IN_PROGRESS }
    val allFinished = !isRunning && stages.all {
        it.status == VibeAiProgressStage.STATUS_COMPLETED || it.status == VibeAiProgressStage.STATUS_FAILED
    }

    var expanded by remember(defaultExpanded, isRunning) {
        mutableStateOf(if (isRunning) true else defaultExpanded)
    }

    val fractionTarget = (completedCount.toFloat() / stages.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = if (isRunning && fractionTarget < 0.15f) 0.15f else fractionTarget,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "vibe_ai_progress_fraction"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(240, easing = FastOutSlowInEasing))
            .shadow(6.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(alpha = 0.08f))
            .clip(RoundedCornerShape(20.dp))
            .background(c.glassSurfaceStrong)
            .border(
                width = 0.8.dp,
                color = if (failedCount > 0) Color(0xFFD63851).copy(alpha = 0.45f) else c.glassBorder,
                shape = RoundedCornerShape(20.dp)
            )
            .padding(14.dp)
            .testTag("vibe_ai_progress_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = allFinished) { expanded = !expanded }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (isRunning) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = c.accentViolet,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (failedCount > 0) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (failedCount > 0) Color(0xFFD63851) else c.accentViolet,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = when {
                        isRunning -> "EJECUTANDO · $completedCount/${stages.size}"
                        failedCount > 0 -> "COMPLETADO CON AVISOS · $completedCount/${stages.size}"
                        else -> "PROGRESO COMPLETADO · $completedCount/${stages.size}"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.55.sp
                    ),
                    color = if (failedCount > 0) Color(0xFFD63851) else c.accentViolet
                )
            }
            if (allFinished) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Contraer progreso" else "Ver detalles",
                    tint = c.inkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        LinearProgressIndicator(
            progress = { animatedFraction },
            color = if (failedCount > 0) Color(0xFFD63851) else c.accentViolet,
            trackColor = c.chipBg,
            modifier = Modifier
                .fillMaxWidth()
                .height(3.5.dp)
                .clip(CircleShape)
        )

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                stages.forEach { stage ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(
                                    when (stage.status) {
                                        VibeAiProgressStage.STATUS_COMPLETED -> c.accentViolet.copy(alpha = 0.16f)
                                        VibeAiProgressStage.STATUS_IN_PROGRESS -> c.accentPink.copy(alpha = 0.16f)
                                        VibeAiProgressStage.STATUS_FAILED -> Color(0xFFD63851).copy(alpha = 0.16f)
                                        else -> c.toolCircleBg
                                    }
                                )
                        ) {
                            when (stage.status) {
                                VibeAiProgressStage.STATUS_IN_PROGRESS -> {
                                    CircularProgressIndicator(
                                        strokeWidth = 1.8.dp,
                                        color = c.accentPink,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                VibeAiProgressStage.STATUS_COMPLETED -> {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = c.accentViolet,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                VibeAiProgressStage.STATUS_FAILED -> {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = Color(0xFFD63851),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(c.inkSecondary.copy(alpha = 0.45f))
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stage.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (stage.status == VibeAiProgressStage.STATUS_IN_PROGRESS) FontWeight.SemiBold else FontWeight.Medium,
                                    fontSize = 13.5.sp
                                ),
                                color = if (stage.status == VibeAiProgressStage.STATUS_PENDING) c.inkSecondary else c.inkPrimary
                            )
                            if (stage.detail.isNotBlank()) {
                                Text(
                                    text = stage.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (stage.status == VibeAiProgressStage.STATUS_FAILED) Color(0xFFD63851) else c.inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}



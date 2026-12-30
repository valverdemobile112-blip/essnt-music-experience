package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SettingsBubbleSpec
import com.example.ui.components.GlassBubbleDialog
import com.example.ui.components.GlassIconButton
import com.example.ui.theme.LocalEssntVisuals
import kotlinx.coroutines.delay

@Composable
fun SettingsScreenHeader(
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    onBack: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val visuals = LocalEssntVisuals.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            label = "Atrás",
            onClick = onBack,
            modifier = Modifier.testTag("settings_back_button")
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            if (!badge.isNullOrBlank()) {
                Text(
                    text = badge.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = visuals.accent
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = visuals.foreground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = visuals.mutedForeground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailingAction != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingAction()
        }
    }
}

@Composable
fun SettingsBubbleCard(
    bubble: SettingsBubbleSpec,
    index: Int,
    statusChip: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visuals = LocalEssntVisuals.current
    var visible by remember { mutableStateOf(visuals.reduceMotion) }
    LaunchedEffect(Unit) {
        if (!visuals.reduceMotion) {
            delay((index * 36L).coerceAtMost(260L))
            visible = true
        } else {
            visible = true
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !visuals.reduceMotion) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "bubblePressScale"
    )

    val cornerRadius = (visuals.cardRadius.coerceAtLeast(22)).dp
    val accentWash = visuals.accent.copy(alpha = if (visuals.isDark) 0.13f else 0.08f)
    val surfaceTop = visuals.glassFillStrong
    val surfaceBottom = visuals.surface

    AnimatedVisibility(
        visible = visible,
        enter = if (visuals.reduceMotion) {
            fadeIn(tween(80))
        } else {
            fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 5 }
        },
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 164.dp)
                .scale(pressScale)
                .clip(RoundedCornerShape(cornerRadius))
                .background(
                    Brush.verticalGradient(listOf(surfaceTop, surfaceBottom))
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentWash, Color.Transparent),
                            center = Offset(size.width * 0.85f, size.height * 0.15f),
                            radius = size.maxDimension * 0.75f
                        ),
                        radius = size.maxDimension * 0.75f,
                        center = Offset(size.width * 0.85f, size.height * 0.15f)
                    )
                }
                .border(
                    width = if (pressed) 1.4.dp else 0.9.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            visuals.accent.copy(alpha = if (pressed) 0.65f else 0.28f),
                            visuals.border.copy(alpha = 0.85f)
                        )
                    ),
                    shape = RoundedCornerShape(cornerRadius)
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(bounded = true),
                    onClick = onClick
                )
                .padding(16.dp)
                .testTag("settings_bubble_${bubble.id}")
        ) {
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(visuals.accent.copy(alpha = 0.16f))
                            .border(0.7.dp, visuals.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = bubble.icon,
                            contentDescription = bubble.title,
                            tint = visuals.accent,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(visuals.surfaceElevated.copy(alpha = 0.9f))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = bubble.numberLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = visuals.foreground
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = visuals.mutedForeground,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = bubble.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = visuals.foreground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = bubble.shortSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!statusChip.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = statusChip,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = visuals.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsGroupCard(
    title: String? = null,
    footer: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val visuals = LocalEssntVisuals.current
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = visuals.mutedForeground,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(visuals.cardRadius.dp))
                .background(visuals.surface)
                .border(0.8.dp, visuals.border, RoundedCornerShape(visuals.cardRadius.dp)),
            content = content
        )
        if (!footer.isNullOrBlank()) {
            Text(
                text = footer,
                style = MaterialTheme.typography.bodySmall,
                color = visuals.mutedForeground,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    accentIcon: Boolean = false,
    destructive: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    val tintColor = when {
        destructive -> visuals.destructive
        accentIcon -> visuals.accent
        else -> visuals.foreground
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (accentIcon) visuals.accent.copy(alpha = 0.14f) else visuals.surfaceElevated
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tintColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = if (destructive) visuals.destructive else visuals.foreground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = visuals.mutedForeground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!badge.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = visuals.surfaceElevated,
                border = BorderStroke(0.6.dp, visuals.border)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = visuals.foreground,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = visuals.mutedForeground,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun ResetActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visuals = LocalEssntVisuals.current
    IconButton(
        onClick = onClick,
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.Rounded.RestartAlt,
            contentDescription = label,
            tint = visuals.foreground,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun ConfirmSettingsResetDialog(
    title: String,
    message: String,
    confirmLabel: String = "Restablecer",
    destructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    GlassBubbleDialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = visuals.foreground
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = visuals.mutedForeground
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Cancelar", color = visuals.foreground)
                }
                Button(
                    onClick = {
                        onConfirm()
                        onDismiss()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (destructive) visuals.destructive else visuals.foreground,
                        contentColor = visuals.background
                    ),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(confirmLabel)
                }
            }
        }
    }
}

package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.BubbleSubSection
import com.example.data.EqPresetsCatalog
import com.example.data.EssntUiState
import com.example.data.SettingsArchitecture
import com.example.data.SettingsDestinationKind
import com.example.data.formatStorageBytes
import com.example.ui.theme.LocalEssntVisuals

@Composable
fun SettingsBubbleScreen(
    bubbleId: String,
    state: EssntUiState,
    onBack: () -> Unit,
    onOpenSubSection: (BubbleSubSection) -> Unit,
    onResetBubble: (String) -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val bubble = SettingsArchitecture.getBubble(bubbleId) ?: return
    var showResetDialog by remember { mutableStateOf(false) }

    val groupedSubSections = remember(bubble.id) {
        bubble.subSections.groupBy { it.groupLabel }
    }

    fun badgeForSubSection(sub: BubbleSubSection): String? = when (sub.kind) {
        SettingsDestinationKind.EQUALIZER_SCREEN -> {
            val eqCfg = state.equalizerConfig
            if (!eqCfg.enabled) "Desactivado"
            else EqPresetsCatalog.resolveBandsForPreset(eqCfg.activePresetId, eqCfg.customPresets)?.name ?: "Flat"
        }
        SettingsDestinationKind.DEVICES_HUB -> {
            val count = state.registeredDevices.size
            if (count > 0) "$count equipo(s)" else "Activo"
        }
        SettingsDestinationKind.GESTURES_HUB -> {
            if (!state.gesturesConfig.masterEnabled) "Desactivado"
            else "${state.gesturesConfig.rules.count { it.enabled && it.action != "none" }} activos"
        }
        SettingsDestinationKind.STORAGE_DIAGNOSTICS -> formatStorageBytes(state.storageStats.totalBytes)
        SettingsDestinationKind.DASHBOARD -> "${state.dashboardApis.count { it.connected }} APIs"
        SettingsDestinationKind.UPDATER -> "v${BuildConfig.VERSION_NAME}"
        else -> when (sub.id) {
            "fundido_cruzado" -> {
                val sec = state.getSettingString("reproduccion", "crossfade").toIntOrNull() ?: 0
                if (sec == 0) "Off" else "${sec}s"
            }
            "velocidad_reproduccion" -> "${state.getSettingString("reproduccion", "velocidad")}×"
            "privacidad_hub" -> if (state.getSettingBool("privacidad", "privada")) "Privada" else "Normal"
            else -> null
        }
    }

    fun iconForSubSection(sub: BubbleSubSection): ImageVector = when (sub.kind) {
        SettingsDestinationKind.EQUALIZER_SCREEN -> Icons.Outlined.GraphicEq
        SettingsDestinationKind.DEVICES_HUB -> Icons.Outlined.Devices
        SettingsDestinationKind.GESTURES_HUB -> Icons.Outlined.TouchApp
        SettingsDestinationKind.STORAGE_DIAGNOSTICS -> Icons.Outlined.Storage
        SettingsDestinationKind.NOTIFICATIONS_ACCESS -> Icons.Outlined.Notifications
        SettingsDestinationKind.APPEARANCE_STUDIO -> Icons.Outlined.Palette
        SettingsDestinationKind.SUPPORT_HUB -> Icons.Outlined.Info
        SettingsDestinationKind.PRIVACY_DATA_HUB -> Icons.Outlined.AdminPanelSettings
        SettingsDestinationKind.LIBRARY_CONTENT_HUB -> Icons.Outlined.LibraryMusic
        SettingsDestinationKind.ACCOUNT_PROFILE_HUB -> Icons.Outlined.PersonOutline
        SettingsDestinationKind.MODULES -> Icons.Outlined.Extension
        SettingsDestinationKind.BACKUP -> Icons.Outlined.Backup
        SettingsDestinationKind.UPDATER -> Icons.Outlined.SystemUpdate
        SettingsDestinationKind.DASHBOARD -> Icons.Outlined.Hub
        SettingsDestinationKind.FLOW -> Icons.Outlined.Tune
        SettingsDestinationKind.STATS -> Icons.Outlined.AutoGraph
        SettingsDestinationKind.SMART_LIBRARY -> Icons.Outlined.LibraryMusic
        SettingsDestinationKind.HISTORY -> Icons.Outlined.History
        SettingsDestinationKind.SCHEMA_CHOICE -> {
            if (sub.itemKey == "velocidad") Icons.Outlined.Speed else Icons.Outlined.PlayCircle
        }
        else -> when (sub.sectionId) {
            "cuenta" -> Icons.Outlined.PersonOutline
            "reproduccion" -> Icons.Outlined.PlayCircle
            "calidad" -> Icons.Outlined.GraphicEq
            "apariencia" -> Icons.Outlined.Palette
            "notificaciones" -> Icons.Outlined.Notifications
            "privacidad" -> Icons.Outlined.Lock
            "descargas" -> Icons.Outlined.Download
            "musica_local" -> Icons.Outlined.FolderOpen
            "almacenamiento" -> Icons.Outlined.Storage
            "contenido" -> Icons.Outlined.Tune
            "idioma" -> Icons.Outlined.Language
            "accesibilidad" -> Icons.Outlined.AccessibilityNew
            "dispositivos" -> Icons.Outlined.Devices
            else -> Icons.Outlined.Build
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 42.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background)
            .navigationBarsPadding()
    ) {
        item {
            SettingsScreenHeader(
                title = bubble.title,
                badge = "BURBUJA ${bubble.numberLabel}",
                onBack = onBack,
                trailingAction = if (bubble.schemaSectionIdsForReset.isNotEmpty()) {
                    {
                        ResetActionButton(
                            label = "Restablecer ${bubble.title}",
                            onClick = { showResetDialog = true }
                        )
                    }
                } else null
            )
        }

        // Category Hero Description
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(visuals.cardRadius.dp))
                    .background(visuals.glassFillStrong)
                    .border(0.9.dp, visuals.accent.copy(alpha = 0.25f), RoundedCornerShape(visuals.cardRadius.dp))
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = bubble.icon,
                    contentDescription = null,
                    tint = visuals.accent,
                    modifier = Modifier.size(32.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = bubble.shortSubtitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = visuals.foreground
                    )
                    Text(
                        text = bubble.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground
                    )
                }
            }
        }

        // Grouped Secondary Sub-Sections
        groupedSubSections.forEach { (groupTitle, subs) ->
            item {
                SettingsGroupCard(title = groupTitle) {
                    subs.forEachIndexed { idx, sub ->
                        SettingsActionRow(
                            icon = iconForSubSection(sub),
                            title = sub.title,
                            subtitle = sub.subtitle,
                            badge = badgeForSubSection(sub),
                            accentIcon = idx == 0,
                            testTag = "bubble_sub_${sub.id}",
                            onClick = { onOpenSubSection(sub) }
                        )
                        if (idx < subs.lastIndex) {
                            HorizontalDivider(
                                color = visuals.border,
                                thickness = 0.6.dp,
                                modifier = Modifier.padding(start = 70.dp, end = 16.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showResetDialog) {
        ConfirmSettingsResetDialog(
            title = "Restablecer ${bubble.title}",
            message = "Todas las opciones de esta categoría volverán a sus valores predeterminados. Tus listas, descargas y música local no se borrarán.",
            onConfirm = { onResetBubble(bubble.id) },
            onDismiss = { showResetDialog = false }
        )
    }
}

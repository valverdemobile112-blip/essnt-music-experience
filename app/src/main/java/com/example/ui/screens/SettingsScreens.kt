package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.EssntUiState
import com.example.data.SettingItem
import com.example.data.SettingsSchema
import com.example.data.formatStorageBytes
import com.example.ui.components.EssntLogo
import com.example.ui.components.GlassIconButton
import com.example.ui.screens.settings.ConfirmSettingsResetDialog
import com.example.ui.screens.settings.ResetActionButton
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt

@Composable
fun SettingsIndexScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onOpenSection: (String) -> Unit,
    onOpenUpdater: () -> Unit,
    onOpenModules: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onOpenDashboard: () -> Unit = {}
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current

    LazyColumn(
        contentPadding = PaddingValues(bottom = 42.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background)
            .navigationBarsPadding()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                GlassIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, label = "Atrás", onClick = onBack)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Configuración", style = MaterialTheme.typography.headlineMedium, color = visuals.foreground)
                    Text("VIBEATS ${BuildConfig.VERSION_NAME} · ${SettingsSchema.sections.size} bloques", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                }
            }
        }

        // All 15 organized blocks grouped cleanly
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(visuals.surface)
                    .border(0.7.dp, visuals.border, RoundedCornerShape(24.dp))
            ) {
                SettingsSchema.sections.forEachIndexed { idx, section ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenSection(section.id) }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("settings_section_${section.id}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(visuals.surfaceElevated)
                        ) {
                            Icon(section.icon, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                color = visuals.foreground
                            )
                            Text(
                                text = section.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = visuals.mutedForeground
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = visuals.mutedForeground)
                    }
                    if (idx < SettingsSchema.sections.lastIndex) {
                        HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(start = 70.dp, end = 16.dp))
                    }
                }
            }
        }

        // ESSNT 4.0 Modular Tools (Internal Modules & Safe Backup)
        item {
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "VIBEATS · MÓDULOS Y DATOS",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                color = visuals.mutedForeground,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(visuals.surface)
                    .border(0.7.dp, visuals.border, RoundedCornerShape(24.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenModules)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("settings_modules_row")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(visuals.surfaceElevated)
                    ) {
                        Icon(Icons.Rounded.Extension, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Módulos internos", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium), color = visuals.foreground)
                        Text("Flow, Smart Library, Stats, Lyrics, Discover y Backup", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = visuals.mutedForeground)
                }
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(start = 70.dp, end = 16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenBackup)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("settings_backup_row")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(visuals.surfaceElevated)
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Copia de seguridad", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium), color = visuals.foreground)
                        Text("Exportar o restaurar listas y ajustes (sin tokens)", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = visuals.mutedForeground)
                }
            }
        }

        // Highlighted My Dashboard · External APIs Card
        item {
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "MY DASHBOARD · APIS",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                color = visuals.mutedForeground,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            val connectedCount = state.dashboardApis.count { it.connected }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(visuals.surface)
                    .border(0.8.dp, visuals.accent.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenDashboard)
                    .padding(18.dp)
                    .testTag("settings_dashboard_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(visuals.accent.copy(alpha = 0.14f))
                    ) {
                        Icon(Icons.Rounded.Hub, contentDescription = null, tint = visuals.accent, modifier = Modifier.size(24.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("My Dashboard", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = visuals.foreground)
                        Text(
                            text = if (connectedCount > 0) {
                                "$connectedCount APIs externas conectadas · Motor interno fijo"
                            } else {
                                "Conecta Spotify, Apple Music, YouTube y más APIs automáticamente"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = visuals.mutedForeground)
                }
            }
        }

        // Separated Official ESSNT UPDATER Block at bottom
        item {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "ACTUALIZADOR OFICIAL",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                color = visuals.mutedForeground,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF28282E), Color(0xFF131316), Color(0xFF060607))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenUpdater)
                    .padding(18.dp)
                    .testTag("settings_updater_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = OnArt.fg, modifier = Modifier.size(24.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ACTUALIZADOR", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OnArt.fg)
                        Text(
                            text = if (state.updaterUpToDate) "Versión ${BuildConfig.VERSION_NAME} · Actualizada" else "Actualización disponible",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnArt.dim
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = OnArt.fg)
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 30.dp)
            ) {
                EssntLogo(size = 28.dp, color = visuals.mutedForeground)
                Text("VIBEATS · versión ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
            }
        }
    }
}

@Composable
fun SettingsSectionScreen(
    sectionId: String,
    state: EssntUiState,
    onBack: () -> Unit,
    onToggle: (String, String, Boolean) -> Unit,
    onOpenChoice: (String, String) -> Unit,
    onOpenLink: (String) -> Unit,
    onAction: (String) -> Unit,
    onResetSection: (String) -> Unit = {},
    onOpenEqualizer: () -> Unit = {}
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val section = SettingsSchema.getSection(sectionId) ?: return
    var confirmDelete by remember { mutableStateOf(false) }
    var showResetSectionDialog by remember { mutableStateOf(false) }
    val hasResettableKeys = remember(section.id) {
        SettingsSchema.allResettableKeysInSection(section.id).isNotEmpty()
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 42.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background)
            .navigationBarsPadding()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                GlassIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, label = "Atrás", onClick = onBack)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(section.title, style = MaterialTheme.typography.headlineMedium, color = visuals.foreground)
                    Text("Bloque ${section.blockNumber}", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                }
                if (hasResettableKeys) {
                    ResetActionButton(
                        label = "Restablecer ${section.title}",
                        onClick = { showResetSectionDialog = true }
                    )
                }
            }
        }

        section.groups.forEach { group ->
            item {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    group.title?.let { t ->
                        Text(
                            text = t.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                            color = visuals.mutedForeground,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(visuals.surface)
                            .border(0.7.dp, visuals.border, RoundedCornerShape(22.dp))
                    ) {
                        group.items.forEachIndexed { idx, item ->
                            when (item) {
                                is SettingItem.Toggle -> {
                                    val checked = state.getSettingBool(section.id, item.key)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onToggle(section.id, item.key, !checked) }
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                            Text(item.label, style = MaterialTheme.typography.bodyLarge, color = visuals.foreground)
                                            item.detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground) }
                                        }
                                        Switch(
                                            checked = checked,
                                            onCheckedChange = { onToggle(section.id, item.key, it) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = visuals.background,
                                                checkedTrackColor = visuals.foreground
                                            )
                                        )
                                    }
                                }
                                is SettingItem.Choice -> {
                                    val isEqChoice = section.id == "calidad" && item.key == "ecualizador"
                                    val currentVal = state.getSettingString(section.id, item.key)
                                    val label = if (isEqChoice) {
                                        val eqCfg = state.equalizerConfig
                                        val presetName = com.example.data.EqPresetsCatalog
                                            .resolveBandsForPreset(eqCfg.activePresetId, eqCfg.customPresets)?.name
                                            ?: currentVal
                                        if (eqCfg.enabled) "7 bandas · $presetName" else "Desactivado ($presetName)"
                                    } else {
                                        item.options.firstOrNull { it.value == currentVal }?.label ?: currentVal
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (isEqChoice) onOpenEqualizer() else onOpenChoice(section.id, item.key)
                                            }
                                            .padding(horizontal = 16.dp, vertical = 16.dp)
                                    ) {
                                        Text(item.label, style = MaterialTheme.typography.bodyLarge, color = visuals.foreground, modifier = Modifier.weight(1f))
                                        Text(label, style = MaterialTheme.typography.bodyMedium, color = visuals.mutedForeground)
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = visuals.mutedForeground)
                                    }
                                }
                                is SettingItem.Info -> {
                                    val infoValue = when (item.key) {
                                        "plan" -> if (state.currentAccount != null) "Activa (${state.currentAccount?.name})" else item.value
                                        "cacheLetras" -> "${state.lyricsMap.size} letras · ${formatStorageBytes(state.storageStats.cacheBytes)}"
                                        "descargasEspacio" -> "${state.downloadedPlaylists.size} listas · ${formatStorageBytes(state.storageStats.downloadsBytes)}"
                                        "datosApp" -> formatStorageBytes(state.storageStats.appDataBytes)
                                        else -> item.value
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)
                                    ) {
                                        Text(item.label, style = MaterialTheme.typography.bodyLarge, color = visuals.foreground, modifier = Modifier.weight(1f))
                                        Text(
                                            text = infoValue,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = visuals.mutedForeground
                                        )
                                    }
                                }
                                is SettingItem.Pending -> {
                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                                        Text(item.label, style = MaterialTheme.typography.bodyLarge, color = visuals.mutedForeground)
                                        Text(item.detail, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground.copy(alpha = 0.8f))
                                    }
                                }
                                is SettingItem.Link -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenLink(item.route) }
                                            .padding(horizontal = 16.dp, vertical = 16.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.label, style = MaterialTheme.typography.bodyLarge, color = visuals.foreground)
                                            item.detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground) }
                                        }
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = visuals.mutedForeground)
                                    }
                                }
                                is SettingItem.Action -> {
                                    val label = if (item.actionId == "deleteAccount" && confirmDelete) {
                                        "Toca otra vez para confirmar"
                                    } else item.label
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (item.actionId == "deleteAccount" && !confirmDelete) {
                                                    confirmDelete = true
                                                } else {
                                                    confirmDelete = false
                                                    onAction(item.actionId)
                                                }
                                            }
                                            .padding(horizontal = 16.dp, vertical = 16.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = if (item.destructive) visuals.destructive else visuals.foreground
                                        )
                                        item.detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground) }
                                    }
                                }
                            }
                            if (idx < group.items.lastIndex) {
                                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                    group.footer?.let { f ->
                        Text(
                            text = f,
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }

    if (showResetSectionDialog) {
        ConfirmSettingsResetDialog(
            title = "Restablecer ${section.title}",
            message = "Las opciones de esta sección volverán a sus valores de fábrica sin afectar tus listas ni archivos.",
            onConfirm = { onResetSection(section.id) },
            onDismiss = { showResetSectionDialog = false }
        )
    }
}

@Composable
fun SettingsChoiceScreen(
    sectionId: String,
    itemKey: String,
    state: EssntUiState,
    onBack: () -> Unit,
    onSelect: (String, String, String) -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val item = SettingsSchema.getItem(sectionId, itemKey) as? SettingItem.Choice ?: return
    val current = state.getSettingString(sectionId, itemKey)

    LazyColumn(
        contentPadding = PaddingValues(bottom = 42.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background)
            .navigationBarsPadding()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                GlassIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, label = "Atrás", onClick = onBack)
                Spacer(modifier = Modifier.width(12.dp))
                Text(item.label, style = MaterialTheme.typography.headlineMedium, color = visuals.foreground)
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(visuals.surface)
                    .border(0.7.dp, visuals.border, RoundedCornerShape(22.dp))
            ) {
                item.options.forEachIndexed { idx, opt ->
                    val selected = opt.value == current
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(sectionId, itemKey, opt.value) }
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = visuals.foreground
                            )
                            opt.detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground) }
                        }
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = "Seleccionado", tint = visuals.accent)
                        }
                    }
                    if (idx < item.options.lastIndex) {
                        HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }
    }
}

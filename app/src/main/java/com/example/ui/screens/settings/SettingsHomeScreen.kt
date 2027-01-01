package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.EssntModuleRegistry
import com.example.data.BubbleSubSection
import com.example.data.EqPresetsCatalog
import com.example.data.EssntUiState
import com.example.data.SettingsArchitecture
import com.example.data.SettingsSearchResult
import com.example.data.formatStorageBytes
import com.example.ui.components.EssntLogo
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt

@Composable
fun SettingsHomeScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onOpenBubble: (String) -> Unit,
    onOpenSubSection: (String, BubbleSubSection) -> Unit,
    onOpenUpdater: () -> Unit,
    onOpenMyAuriculars: () -> Unit = {}
) {
    BackHandler {
        onBack()
    }
    val visuals = LocalEssntVisuals.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val searchResults: List<SettingsSearchResult> = remember(searchQuery) {
        if (searchQuery.isBlank()) emptyList() else SettingsArchitecture.search(searchQuery)
    }

    val eqCfg = state.equalizerConfig
    val eqLabel = EqPresetsCatalog.resolveBandsForPreset(eqCfg.activePresetId, eqCfg.customPresets)?.name ?: "Flat"
    val currentDevName = state.registeredDevices.firstOrNull { it.isCurrentDevice }?.customName ?: "Este dispositivo"
    val enabledGestures = state.gesturesConfig.rules.count { it.enabled && it.action != "none" }
    val activeModules = EssntModuleRegistry.resolveModules(BuildConfig.VERSION_NAME, state.disabledModules)
        .count { it.status == com.example.core.ModuleStatus.ACTIVE }

    fun chipForBubble(id: String): String = when (id) {
        SettingsArchitecture.BUBBLE_ACCOUNT_DEVICES ->
            if (state.isSignedInWithGoogle) "Sincronizado · $currentDevName" else currentDevName
        SettingsArchitecture.BUBBLE_MUSIC_EXPERIENCE ->
            "EQ: $eqLabel · ${if (state.isExtremeModeActive) "EXTREME" else "Hi-Res"}"
        SettingsArchitecture.BUBBLE_LIBRARY_CONTENT ->
            "${state.localTracks.size} locales · ${state.downloadedPlaylists.size} offline"
        SettingsArchitecture.BUBBLE_PERSONALIZATION ->
            "$enabledGestures gestos activos"
        SettingsArchitecture.BUBBLE_PRIVACY_SECURITY ->
            if (state.getSettingBool("privacidad", "privada")) "Sesión privada activa" else "Historial activo"
        SettingsArchitecture.BUBBLE_NOTIFICATIONS_ACCESS ->
            if (state.getSettingBool("notificaciones", "generales")) "Avisos activos" else "Silenciado"
        SettingsArchitecture.BUBBLE_SYSTEM_STORAGE ->
            formatStorageBytes(state.storageStats.totalBytes)
        SettingsArchitecture.BUBBLE_TOOLS_ADMIN ->
            "$activeModules módulos · v${BuildConfig.VERSION_NAME}"
        else -> ""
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
                title = "Configuración",
                subtitle = "Centro de control integral · 8 categorías",
                badge = "VIBEATS ${BuildConfig.VERSION_NAME}",
                onBack = onBack
            )
        }

        // Global Settings Search Input
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        "Buscar ecualizador, privacidad, gestos, caché, Bluetooth…",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = "Buscar ajustes", tint = visuals.mutedForeground)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda", tint = visuals.mutedForeground)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = visuals.surface,
                    unfocusedContainerColor = visuals.surface,
                    focusedBorderColor = visuals.accent,
                    unfocusedBorderColor = visuals.border,
                    focusedTextColor = visuals.foreground,
                    unfocusedTextColor = visuals.foreground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("settings_global_search_input")
            )
        }

        if (searchQuery.isNotBlank()) {
            item {
                Text(
                    text = "RESULTADOS (${searchResults.size})",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                    color = visuals.mutedForeground,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
            if (searchResults.isEmpty()) {
                item {
                    SettingsGroupCard {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().padding(28.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = visuals.mutedForeground, modifier = Modifier.size(30.dp))
                            Text("Sin coincidencias para \"$searchQuery\"", style = MaterialTheme.typography.titleSmall, color = visuals.foreground)
                            Text("Prueba con ecualizador, gestos, bluetooth, caché, privacidad o idioma.", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                        }
                    }
                }
            } else {
                item {
                    SettingsGroupCard {
                        searchResults.forEachIndexed { idx, res ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenSubSection(res.bubbleId, res.subSection) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("settings_search_result_${res.id}")
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = res.breadcrumb,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = visuals.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = res.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = visuals.foreground
                                    )
                                    Text(
                                        text = res.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = visuals.mutedForeground,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = visuals.mutedForeground)
                            }
                            if (idx < searchResults.lastIndex) {
                                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                }
            }
        } else {
            // Live Status Quick Chips
            item {
                val quickPills = listOf(
                    "EQ: $eqLabel" to {
                        val b = SettingsArchitecture.BUBBLE_MUSIC_EXPERIENCE
                        val sub = SettingsArchitecture.getBubble(b)!!.subSections.first()
                        onOpenSubSection(b, sub)
                    },
                    currentDevName to {
                        val b = SettingsArchitecture.BUBBLE_ACCOUNT_DEVICES
                        val sub = SettingsArchitecture.getBubble(b)!!.subSections.first { it.id == "admin_dispositivos" }
                        onOpenSubSection(b, sub)
                    },
                    "Espacio: ${formatStorageBytes(state.storageStats.totalBytes)}" to {
                        val b = SettingsArchitecture.BUBBLE_SYSTEM_STORAGE
                        val sub = SettingsArchitecture.getBubble(b)!!.subSections.first()
                        onOpenSubSection(b, sub)
                    }
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quickPills) { (label, action) ->
                        Surface(
                            shape = CircleShape,
                            color = visuals.surface,
                            border = BorderStroke(0.8.dp, visuals.border),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable(onClick = action)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = visuals.foreground,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Dedicated My Auriculars Headphone Control Center Entry Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = visuals.surface,
                    border = BorderStroke(1.dp, visuals.border),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onOpenMyAuriculars)
                        .testTag("settings_my_auriculars_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .border(0.8.dp, Color(0xFFE6E9EF), RoundedCornerShape(16.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = "My Auriculars",
                                tint = Color(0xFF141820),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "My Auriculars",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = visuals.foreground
                            )
                            Text(
                                text = "Administra y personaliza tus auriculares",
                                style = MaterialTheme.typography.bodySmall,
                                color = visuals.mutedForeground
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = visuals.mutedForeground
                        )
                    }
                }
            }

            // 8 Independent Main Bubbles Grid
            item {
                Text(
                    text = "CATEGORÍAS PRINCIPALES",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                    color = visuals.mutedForeground,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    val columns = when {
                        maxWidth >= 880.dp -> 4
                        maxWidth >= 600.dp -> 3
                        else -> 2
                    }
                    val rows = SettingsArchitecture.bubbles.chunked(columns)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        var globalIdx = 0
                        rows.forEach { rowItems ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                rowItems.forEach { bubble ->
                                    val idx = globalIdx++
                                    SettingsBubbleCard(
                                        bubble = bubble,
                                        index = idx,
                                        statusChip = chipForBubble(bubble.id),
                                        onClick = { onOpenBubble(bubble.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Highlighted Official Updater Card at bottom
            item {
                Text(
                    text = "ACTUALIZADOR OFICIAL",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                    color = visuals.mutedForeground,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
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
                            Text("ACTUALIZADOR VIBEATS", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OnArt.fg)
                            Text(
                                text = if (state.updaterUpToDate) "Versión ${BuildConfig.VERSION_NAME} · Actualizada" else "Nueva actualización disponible",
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
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                ) {
                    EssntLogo(size = 28.dp, color = visuals.mutedForeground)
                    Text(
                        "VIBEATS · versión ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground
                    )
                }
            }
        }
    }
}

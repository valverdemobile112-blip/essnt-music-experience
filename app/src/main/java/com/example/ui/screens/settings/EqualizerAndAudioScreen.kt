package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EqPresetDefinition
import com.example.data.EqPresetsCatalog
import com.example.data.EqualizerStateConfig
import com.example.data.EssntUiState
import com.example.ui.components.GlassBubbleDialog
import com.example.ui.theme.LocalEssntVisuals
import kotlin.math.roundToInt

@Composable
fun EqualizerAndAudioScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onUpdateConfig: ((EqualizerStateConfig) -> EqualizerStateConfig) -> Unit,
    onSelectPreset: (String) -> Unit,
    onCreateCustomPreset: (String, Boolean) -> Boolean,
    onSaveToCustomPreset: (String) -> Unit,
    onRenameCustomPreset: (String, String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onResetEq: () -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val eq = state.equalizerConfig
    val allPresets = remember(eq.customPresets) {
        eq.customPresets + EqPresetsCatalog.builtInPresets
    }
    val activePreset = allPresets.firstOrNull { it.id == eq.activePresetId }

    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<EqPresetDefinition?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }

    fun fmtDb(v: Float): String {
        val rounded = (v * 2f).roundToInt() / 2f
        return when {
            rounded > 0f -> "+${if (rounded % 1f == 0f) rounded.toInt() else rounded} dB"
            rounded < 0f -> "${if (rounded % 1f == 0f) rounded.toInt() else rounded} dB"
            else -> "0 dB"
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
                title = "Ecualizador Pro",
                subtitle = "7 bandas reales · ${allPresets.size} presets disponibles",
                badge = "EXPERIENCIA MUSICAL",
                onBack = onBack,
                trailingAction = {
                    ResetActionButton(
                        label = "Restablecer ecualizador",
                        onClick = { showResetDialog = true },
                        modifier = Modifier.testTag("eq_reset_button")
                    )
                }
            )
        }

        // Master Enable + Live Curve Graph
        item {
            SettingsGroupCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUpdateConfig { it.copy(enabled = !it.enabled) } }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("eq_master_toggle")
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (eq.enabled) "Ecualizador activado" else "Ecualizador desactivado (Bypass)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = visuals.foreground
                        )
                        Text(
                            text = if (eq.enabled) {
                                "Perfil activo: ${activePreset?.name ?: "Personalizado"}${if (state.isExtremeModeActive) " + EXTREME MODE" else ""}"
                            } else {
                                "Señal directa sin ecualización gráfica"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                    Switch(
                        checked = eq.enabled,
                        onCheckedChange = { enabled -> onUpdateConfig { it.copy(enabled = enabled) } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = visuals.background,
                            checkedTrackColor = visuals.foreground
                        )
                    )
                }

                HorizontalDivider(color = visuals.border, thickness = 0.6.dp)

                // Live Bezier Frequency Response Curve
                EqResponseCurveCanvas(
                    bandsDb = if (eq.enabled) eq.bandsDb else List(7) { 0f },
                    preampDb = if (eq.enabled) eq.preampDb else 0f,
                    accentColor = visuals.accent,
                    gridColor = visuals.border,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }

        // 15 Built-in Presets + Custom Presets Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = "PRESETS (${allPresets.size})",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
                        color = visuals.mutedForeground
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (activePreset?.isCustom == true) {
                            IconButton(onClick = { onSaveToCustomPreset(activePreset.id) }) {
                                Icon(Icons.Outlined.Save, contentDescription = "Guardar cambios en preset", tint = visuals.accent)
                            }
                            IconButton(onClick = { renameTarget = activePreset }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Renombrar preset", tint = visuals.foreground)
                            }
                            IconButton(onClick = { onDeleteCustomPreset(activePreset.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar preset", tint = visuals.destructive)
                            }
                        }
                        IconButton(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.testTag("eq_new_preset_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Crear preset personalizado", tint = visuals.foreground)
                        }
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(allPresets, key = { it.id }) { preset ->
                        val selected = eq.activePresetId == preset.id
                        Surface(
                            shape = CircleShape,
                            color = if (selected) visuals.foreground else visuals.surface,
                            border = BorderStroke(
                                width = if (selected) 1.2.dp else 0.8.dp,
                                color = if (selected) visuals.foreground else visuals.border
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { onSelectPreset(preset.id) }
                                .testTag("eq_preset_${preset.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = if (preset.isCustom) "★ ${preset.name}" else preset.name,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) visuals.background else visuals.foreground,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7-Band Sliders Grid (-12 dB .. +12 dB)
        item {
            SettingsGroupCard(
                title = "Bandas de frecuencia (60 Hz – 15 kHz)",
                footer = "Ajusta manualmente cada banda en pasos de 0.5 dB. Se aplica en tiempo real tanto a música local como a canciones online."
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    EqPresetsCatalog.bands.forEach { bandSpec ->
                        val gain = eq.bandsDb.getOrElse(bandSpec.index) { 0f }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = bandSpec.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = visuals.foreground,
                                modifier = Modifier.width(56.dp)
                            )
                            Slider(
                                value = gain,
                                enabled = eq.enabled,
                                onValueChange = { nextVal ->
                                    val snapped = ((nextVal * 2f).roundToInt() / 2f).coerceIn(-12f, 12f)
                                    onUpdateConfig { cfg ->
                                        val mutable = cfg.bandsDb.toMutableList()
                                        while (mutable.size < 7) mutable.add(0f)
                                        mutable[bandSpec.index] = snapped
                                        val nextPresetId = if (cfg.customPresets.any { it.id == cfg.activePresetId }) {
                                            cfg.activePresetId
                                        } else {
                                            "custom"
                                        }
                                        cfg.copy(activePresetId = nextPresetId, bandsDb = mutable)
                                    }
                                },
                                valueRange = -12f..12f,
                                colors = SliderDefaults.colors(
                                    thumbColor = visuals.accent,
                                    activeTrackColor = visuals.accent,
                                    inactiveTrackColor = visuals.surfaceElevated
                                ),
                                modifier = Modifier.weight(1f).testTag("eq_band_slider_${bandSpec.freqHz}")
                            )
                            Text(
                                text = fmtDb(gain),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (gain != 0f) visuals.accent else visuals.mutedForeground,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(62.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick Tonal Macros (Graves / Medios / Agudos)
        item {
            val bassAvg = ((eq.bandsDb.getOrElse(0) { 0f } + eq.bandsDb.getOrElse(1) { 0f }) / 2f)
            val midAvg = ((eq.bandsDb.getOrElse(2) { 0f } + eq.bandsDb.getOrElse(3) { 0f } + eq.bandsDb.getOrElse(4) { 0f }) / 3f)
            val trebleAvg = ((eq.bandsDb.getOrElse(5) { 0f } + eq.bandsDb.getOrElse(6) { 0f }) / 2f)

            SettingsGroupCard(title = "Control rápido tonal") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                ) {
                    MacroToneSlider(
                        label = "Graves (Bass)",
                        value = bassAvg,
                        enabled = eq.enabled,
                        valueText = fmtDb(bassAvg),
                        onChange = { target ->
                            onUpdateConfig { cfg ->
                                val list = cfg.bandsDb.toMutableList()
                                list[0] = target
                                list[1] = (target * 0.85f)
                                cfg.copy(activePresetId = "custom", bandsDb = list)
                            }
                        }
                    )
                    MacroToneSlider(
                        label = "Medios (Voz)",
                        value = midAvg,
                        enabled = eq.enabled,
                        valueText = fmtDb(midAvg),
                        onChange = { target ->
                            onUpdateConfig { cfg ->
                                val list = cfg.bandsDb.toMutableList()
                                list[2] = target * 0.8f
                                list[3] = target
                                list[4] = target * 0.85f
                                cfg.copy(activePresetId = "custom", bandsDb = list)
                            }
                        }
                    )
                    MacroToneSlider(
                        label = "Agudos (Brillo)",
                        value = trebleAvg,
                        enabled = eq.enabled,
                        valueText = fmtDb(trebleAvg),
                        onChange = { target ->
                            onUpdateConfig { cfg ->
                                val list = cfg.bandsDb.toMutableList()
                                list[5] = target * 0.9f
                                list[6] = target
                                cfg.copy(activePresetId = "custom", bandsDb = list)
                            }
                        }
                    )
                }
            }
        }

        // Preamp, Stereo Balance, Anti-clipping & Normalize
        item {
            SettingsGroupCard(
                title = "Preamplificador, Balance y Protección",
                footer = "El limitador anti-clipping protege contra distorsión cuando subes bandas por encima de 0 dB."
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Preamplificador", style = MaterialTheme.typography.bodyMedium, color = visuals.foreground, modifier = Modifier.weight(1f))
                        Text(fmtDb(eq.preampDb), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = visuals.accent)
                    }
                    Slider(
                        value = eq.preampDb,
                        enabled = eq.enabled,
                        onValueChange = { v ->
                            val snapped = ((v * 2f).roundToInt() / 2f).coerceIn(-12f, 12f)
                            onUpdateConfig { it.copy(preampDb = snapped) }
                        },
                        valueRange = -12f..12f,
                        colors = SliderDefaults.colors(thumbColor = visuals.accent, activeTrackColor = visuals.accent)
                    )

                    HorizontalDivider(color = visuals.border, thickness = 0.6.dp)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Balance estéreo (L / R)", style = MaterialTheme.typography.bodyMedium, color = visuals.foreground, modifier = Modifier.weight(1f))
                        val balPct = (eq.stereoBalance * 100f).roundToInt()
                        val balText = when {
                            balPct < -2 -> "Izq ${-balPct}%"
                            balPct > 2 -> "Der $balPct%"
                            else -> "Centro"
                        }
                        Text(balText, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = visuals.foreground)
                    }
                    Slider(
                        value = eq.stereoBalance,
                        onValueChange = { v ->
                            val clean = if (kotlin.math.abs(v) < 0.05f) 0f else v.coerceIn(-1f, 1f)
                            onUpdateConfig { it.copy(stereoBalance = clean) }
                        },
                        valueRange = -1f..1f,
                        colors = SliderDefaults.colors(thumbColor = visuals.foreground, activeTrackColor = visuals.foreground)
                    )
                }

                HorizontalDivider(color = visuals.border, thickness = 0.6.dp)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUpdateConfig { it.copy(antiClipping = !it.antiClipping) } }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Limitador anti-clipping", style = MaterialTheme.typography.bodyLarge, color = visuals.foreground)
                        Text("Evita saturación digital en picos altos", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    }
                    Switch(
                        checked = eq.antiClipping,
                        onCheckedChange = { c -> onUpdateConfig { it.copy(antiClipping = c) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = visuals.background, checkedTrackColor = visuals.foreground)
                    )
                }

                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUpdateConfig { it.copy(normalizeLoudness = !it.normalizeLoudness) } }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Normalizar sonoridad", style = MaterialTheme.typography.bodyLarge, color = visuals.foreground)
                        Text("Equilibra diferencias de volumen entre pistas", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    }
                    Switch(
                        checked = eq.normalizeLoudness,
                        onCheckedChange = { n -> onUpdateConfig { it.copy(normalizeLoudness = n) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = visuals.background, checkedTrackColor = visuals.foreground)
                    )
                }
            }
        }

        // Quick Actions (Duplicate & Create Custom Preset)
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                OutlinedButton(
                    onClick = { showCreateDialog = true },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Guardar / Duplicar")
                }
                OutlinedButton(
                    onClick = { showResetDialog = true },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Poner en Flat")
                }
            }
        }
    }

    if (showCreateDialog) {
        PresetNameDialog(
            title = "Nuevo preset personalizado",
            initialName = if (activePreset != null) "${activePreset.name} Pro" else "Mi Ecualizador",
            confirmLabel = "Guardar",
            onConfirm = { name ->
                onCreateCustomPreset(name, true)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    renameTarget?.let { target ->
        PresetNameDialog(
            title = "Renombrar preset",
            initialName = target.name,
            confirmLabel = "Actualizar",
            onConfirm = { newName ->
                onRenameCustomPreset(target.id, newName)
                renameTarget = null
            },
            onDismiss = { renameTarget = null }
        )
    }

    if (showResetDialog) {
        ConfirmSettingsResetDialog(
            title = "Restablecer ecualizador",
            message = "Las 7 bandas, el preamplificador y el balance volverán a 0 dB (Flat). Tus presets personalizados guardados se conservarán.",
            onConfirm = onResetEq,
            onDismiss = { showResetDialog = false }
        )
    }
}

@Composable
private fun EqResponseCurveCanvas(
    bandsDb: List<Float>,
    preampDb: Float,
    accentColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        // Grid lines (+12, +6, 0, -6, -12 dB)
        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
            val y = h * frac
            drawLine(
                color = gridColor.copy(alpha = if (frac == 0.5f) 0.9f else 0.35f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = if (frac == 0.5f) 1.5f else 1f
            )
        }

        val points = List(7) { idx ->
            val x = if (idx == 0) 8f else if (idx == 6) w - 8f else (8f + (w - 16f) * (idx / 6f))
            val effectiveDb = (bandsDb.getOrElse(idx) { 0f } + preampDb * 0.35f).coerceIn(-12f, 12f)
            val y = midY - (effectiveDb / 12f) * (h * 0.42f)
            Offset(x, y)
        }

        val curvePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(curvePath)
            lineTo(points.last().x, midY)
            lineTo(points.first().x, midY)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(accentColor.copy(alpha = 0.26f), accentColor.copy(alpha = 0.04f))
            )
        )
        drawPath(
            path = curvePath,
            color = accentColor,
            style = Stroke(width = 4.5f, cap = StrokeCap.Round)
        )
        points.forEach { pt ->
            drawCircle(color = accentColor, radius = 6.5f, center = pt)
        }
    }
}

@Composable
private fun MacroToneSlider(
    label: String,
    value: Float,
    enabled: Boolean,
    valueText: String,
    onChange: (Float) -> Unit
) {
    val visuals = LocalEssntVisuals.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = visuals.foreground, modifier = Modifier.width(106.dp))
        Slider(
            value = value.coerceIn(-12f, 12f),
            enabled = enabled,
            onValueChange = { v -> onChange(((v * 2f).roundToInt() / 2f).coerceIn(-12f, 12f)) },
            valueRange = -12f..12f,
            colors = SliderDefaults.colors(thumbColor = visuals.foreground, activeTrackColor = visuals.foreground),
            modifier = Modifier.weight(1f)
        )
        Text(valueText, style = MaterialTheme.typography.labelMedium, color = visuals.mutedForeground, textAlign = TextAlign.End, modifier = Modifier.width(56.dp))
    }
}

@Composable
private fun PresetNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    var name by remember { mutableStateOf(initialName) }
    GlassBubbleDialog(onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth().padding(22.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = visuals.foreground)
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 36) name = it },
                label = { Text("Nombre del preset") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("Cancelar", color = visuals.foreground)
                }
                Button(
                    onClick = { if (name.isNotBlank()) onConfirm(name) },
                    enabled = name.isNotBlank(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(confirmLabel)
                }
            }
        }
    }
}

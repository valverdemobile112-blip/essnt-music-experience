package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.EssntUiState
import com.example.data.GestureDirection
import com.example.data.GestureRuleConfig
import com.example.data.GesturesDefaults
import com.example.data.GesturesManagerConfig
import com.example.ui.components.GlassBubbleDialog
import com.example.ui.theme.LocalEssntVisuals
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun GestureManagerScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onUpdateGestures: ((GesturesManagerConfig) -> GesturesManagerConfig) -> Unit,
    onResetGestureRule: (String) -> Unit,
    onResetAllGestures: () -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val gCfg = state.gesturesConfig
    var actionPickerFor by remember { mutableStateOf<GestureRuleConfig?>(null) }
    var showResetAllDialog by remember { mutableStateOf(false) }

    fun updateRule(id: String, block: (GestureRuleConfig) -> GestureRuleConfig) {
        onUpdateGestures { cur ->
            cur.copy(rules = cur.rules.map { if (it.id == id) block(it) else it })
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
                title = "Gestos independientes",
                subtitle = "Configuración individual, sensibilidad, háptica y prueba en vivo",
                badge = "PERSONALIZACIÓN",
                onBack = onBack,
                trailingAction = {
                    ResetActionButton(
                        label = "Restablecer todos los gestos",
                        onClick = { showResetAllDialog = true }
                    )
                }
            )
        }

        // Master Gestures Toggle
        item {
            SettingsGroupCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUpdateGestures { it.copy(masterEnabled = !it.masterEnabled) } }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("gestures_master_toggle")
                ) {
                    Icon(Icons.Outlined.TouchApp, contentDescription = null, tint = visuals.accent, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Activar sistema de gestos", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = visuals.foreground)
                        Text("Habilita o suspende todos los gestos sin perder tus ajustes individuales", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    }
                    Switch(
                        checked = gCfg.masterEnabled,
                        onCheckedChange = { enabled -> onUpdateGestures { it.copy(masterEnabled = enabled) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = visuals.background, checkedTrackColor = visuals.foreground)
                    )
                }
            }
        }

        // Interactive Live Gesture Test Pad
        item {
            InteractiveGestureTestPad(config = gCfg)
        }

        // Independent Gesture Rule Cards
        items(gCfg.rules, key = { it.id }) { rule ->
            val enabledGlobally = gCfg.masterEnabled
            val currentActionLabel = GesturesDefaults.actionLabelFor(rule.id, rule.action)
            SettingsGroupCard(title = rule.title) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("gesture_card_${rule.id}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(rule.description, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                        }
                        Switch(
                            checked = rule.enabled,
                            enabled = enabledGlobally,
                            onCheckedChange = { on -> updateRule(rule.id) { it.copy(enabled = on) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = visuals.background, checkedTrackColor = visuals.foreground)
                        )
                    }

                    HorizontalDivider(color = visuals.border, thickness = 0.6.dp)

                    // Mapped Action Picker
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(visuals.surfaceElevated)
                            .clickable(enabled = enabledGlobally && rule.enabled) { actionPickerFor = rule }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(Icons.Outlined.Swipe, contentDescription = null, tint = visuals.accent, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Acción asignada", style = MaterialTheme.typography.labelSmall, color = visuals.mutedForeground)
                            Text(currentActionLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
                        }
                        Text("Cambiar", style = MaterialTheme.typography.labelMedium, color = visuals.accent)
                    }

                    // Sensitivity Slider
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Sensibilidad", style = MaterialTheme.typography.bodySmall, color = visuals.foreground, modifier = Modifier.weight(1f))
                            Text("${((rule.sensitivity * 10f).roundToInt() / 10f)}×", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = visuals.accent)
                        }
                        Slider(
                            value = rule.sensitivity,
                            enabled = enabledGlobally && rule.enabled,
                            onValueChange = { v -> updateRule(rule.id) { it.copy(sensitivity = v.coerceIn(0.5f, 1.5f)) } },
                            valueRange = 0.5f..1.5f,
                            colors = SliderDefaults.colors(thumbColor = visuals.accent, activeTrackColor = visuals.accent)
                        )
                    }

                    // Min Activation Distance Slider
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Distancia mínima de activación", style = MaterialTheme.typography.bodySmall, color = visuals.foreground, modifier = Modifier.weight(1f))
                            Text("${rule.minDistanceDp} dp", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = visuals.foreground)
                        }
                        Slider(
                            value = rule.minDistanceDp.toFloat(),
                            enabled = enabledGlobally && rule.enabled,
                            onValueChange = { v -> updateRule(rule.id) { it.copy(minDistanceDp = v.roundToInt().coerceIn(36, 140)) } },
                            valueRange = 36f..140f,
                            colors = SliderDefaults.colors(thumbColor = visuals.foreground, activeTrackColor = visuals.foreground)
                        )
                    }

                    // Visual & Haptic Independent Toggles + Individual Reset
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GestureChipToggle(
                            label = "Visual",
                            icon = Icons.Outlined.Visibility,
                            selected = rule.visualFeedback,
                            enabled = enabledGlobally && rule.enabled,
                            onClick = { updateRule(rule.id) { it.copy(visualFeedback = !it.visualFeedback) } },
                            modifier = Modifier.weight(1f)
                        )
                        GestureChipToggle(
                            label = "Háptica",
                            icon = Icons.Outlined.Vibration,
                            selected = rule.hapticFeedback,
                            enabled = enabledGlobally && rule.enabled,
                            onClick = { updateRule(rule.id) { it.copy(hapticFeedback = !it.hapticFeedback) } },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onResetGestureRule(rule.id) }
                        ) {
                            Icon(Icons.Outlined.RestartAlt, contentDescription = "Restaurar ${rule.title}", tint = visuals.mutedForeground)
                        }
                    }

                    // Scopes (Rows / Queue / Cards)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ScopeChip("Filas", rule.applyToRows, enabledGlobally && rule.enabled) {
                            updateRule(rule.id) { it.copy(applyToRows = !it.applyToRows) }
                        }
                        ScopeChip("Cola", rule.applyToQueue, enabledGlobally && rule.enabled) {
                            updateRule(rule.id) { it.copy(applyToQueue = !it.applyToQueue) }
                        }
                        ScopeChip("Tarjetas", rule.applyToCards, enabledGlobally && rule.enabled) {
                            updateRule(rule.id) { it.copy(applyToCards = !it.applyToCards) }
                        }
                    }
                }
            }
        }
    }

    actionPickerFor?.let { target ->
        val options = GesturesDefaults.availableActions[target.id].orEmpty()
        GlassBubbleDialog(onDismissRequest = { actionPickerFor = null }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Text(target.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = visuals.foreground)
                options.forEach { opt ->
                    val selected = opt.id == target.action
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) visuals.accent.copy(alpha = 0.14f) else visuals.surfaceElevated)
                            .clickable {
                                updateRule(target.id) { it.copy(action = opt.id) }
                                actionPickerFor = null
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(opt.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
                            Text(opt.detail, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                        }
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = "Seleccionado", tint = visuals.accent)
                        }
                    }
                }
            }
        }
    }

    if (showResetAllDialog) {
        ConfirmSettingsResetDialog(
            title = "Restablecer gestos",
            message = "Todos los gestos recuperarán sus acciones, sensibilidad, distancia y respuesta háptica predeterminadas.",
            onConfirm = onResetAllGestures,
            onDismiss = { showResetAllDialog = false }
        )
    }
}

@Composable
private fun InteractiveGestureTestPad(config: GesturesManagerConfig) {
    val visuals = LocalEssntVisuals.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestCfg by rememberUpdatedState(config)

    var feedbackTitle by remember { mutableStateOf("Desliza en esta zona para probar") }
    var feedbackDetail by remember { mutableStateOf("Detecta dirección, distancia real, sensibilidad y vibración háptica.") }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    SettingsGroupCard(title = "Panel de prueba interactivo") {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .background(visuals.glassFillStrong)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            dragX = 0f
                            dragY = 0f
                        },
                        onDrag = { _, dragAmount ->
                            dragX += dragAmount.x
                            dragY += dragAmount.y
                        },
                        onDragEnd = {
                            val cfg = latestCfg
                            if (!cfg.masterEnabled) {
                                feedbackTitle = "Gestos desactivados globalmente"
                                feedbackDetail = "Activa el interruptor superior para probar acciones."
                                return@detectDragGestures
                            }
                            val dirId = when {
                                abs(dragX) >= abs(dragY) && dragX > 0 -> GestureDirection.SWIPE_RIGHT.id
                                abs(dragX) >= abs(dragY) && dragX < 0 -> GestureDirection.SWIPE_LEFT.id
                                dragY < 0 -> GestureDirection.SWIPE_UP.id
                                else -> GestureDirection.SWIPE_DOWN.id
                            }
                            val rule = cfg.rules.firstOrNull { it.id == dirId }
                            val distPx = if (dirId == GestureDirection.SWIPE_RIGHT.id || dirId == GestureDirection.SWIPE_LEFT.id) abs(dragX) else abs(dragY)
                            val distDp = with(density) { distPx.toDp().value }
                            val requiredDp = ((rule?.minDistanceDp ?: 72) / (rule?.sensitivity ?: 1f)).roundToInt()

                            if (rule == null || !rule.enabled || rule.action == "none") {
                                feedbackTitle = "${rule?.title ?: dirId}: Inactivo"
                                feedbackDetail = "Desplazamiento ${distDp.roundToInt()} dp · Activa o asigna una acción."
                            } else if (distDp < requiredDp) {
                                feedbackTitle = "Deslizamiento corto (${distDp.roundToInt()} dp)"
                                feedbackDetail = "Se requieren ${requiredDp} dp con sensibilidad ${((rule.sensitivity * 10f).roundToInt() / 10f)}×."
                            } else {
                                if (rule.hapticFeedback) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                feedbackTitle = "✓ ${GesturesDefaults.actionLabelFor(rule.id, rule.action)}"
                                feedbackDetail = "${rule.title} · ${distDp.roundToInt()} dp superados · Háptica: ${if (rule.hapticFeedback) "Sí" else "No"}"
                            }
                        }
                    )
                }
                .padding(20.dp)
                .testTag("gestures_live_test_pad")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.Swipe, contentDescription = null, tint = visuals.accent, modifier = Modifier.size(28.dp))
                Text(feedbackTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = visuals.foreground, textAlign = TextAlign.Center)
                Text(feedbackDetail, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun GestureChipToggle(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visuals = LocalEssntVisuals.current
    Surface(
        shape = CircleShape,
        color = if (selected && enabled) visuals.accent.copy(alpha = 0.16f) else visuals.surfaceElevated,
        border = BorderStroke(0.7.dp, if (selected && enabled) visuals.accent else visuals.border),
        modifier = modifier.height(48.dp).clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            Icon(icon, contentDescription = null, tint = if (selected) visuals.accent else visuals.mutedForeground, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = visuals.foreground)
        }
    }
}

@Composable
private fun ScopeChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    Surface(
        shape = CircleShape,
        color = if (selected && enabled) visuals.foreground else visuals.surfaceElevated,
        modifier = Modifier.height(48.dp).clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected && enabled) visuals.background else visuals.mutedForeground
            )
        }
    }
}

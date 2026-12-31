package com.example.vibeai.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.components.EssntLogo
import com.example.vibeai.VibeAiConversation
import com.example.vibeai.VibeAiModelCatalog
import com.example.vibeai.VibeAiMoodCatalog
import com.example.vibeai.VibeAiMoodPreset
import com.example.vibeai.VibeAiUiState
import com.example.vibeai.VibeAiVoiceState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Panel 4: Real-time Voice Mode with concentric glowing rings around VIBEATS logo,
 * dynamic 23-bar SpeechRecognizer RMS / TTS waveform, 5 states, and circular stop button.
 */
@Composable
fun VibeAiVoiceScreen(
    uiState: VibeAiUiState,
    voiceState: VibeAiVoiceState,
    waveformBars: List<Float>,
    liveTranscript: String,
    errorMessage: String?,
    onBack: () -> Unit,
    onRetryOrResumeListening: () -> Unit,
    onPauseOrInterrupt: () -> Unit,
    onStopAndExit: () -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onSwitchLanguage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) onRetryOrResumeListening()
    }

    LaunchedEffect(Unit) {
        if (!hasMicPermission) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val ringPulse = remember(waveformBars, voiceState) {
        val avg = if (waveformBars.isEmpty()) 0.2f else waveformBars.average().toFloat()
        when (voiceState) {
            VibeAiVoiceState.LISTENING, VibeAiVoiceState.SPEAKING -> avg
            VibeAiVoiceState.PROCESSING -> 0.42f
            else -> 0.14f
        }
    }
    val outerSize by animateDpAsState(
        targetValue = 186.dp + (ringPulse * 34f).dp,
        animationSpec = tween(160),
        label = "voice_outer_ring"
    )
    val midSize by animateDpAsState(
        targetValue = 152.dp + (ringPulse * 22f).dp,
        animationSpec = tween(160),
        label = "voice_mid_ring"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar: [<]  [VIBEATS Dome]  [...]
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            VibeAiGlassCircleButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Salir de voz",
                onClick = onBack,
                testTag = "vibe_ai_voice_back_button"
            )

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
                    contentDescription = "Opciones de voz",
                    onClick = { menuExpanded = true },
                    testTag = "vibe_ai_voice_menu_button"
                )
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(if (uiState.autoSpeakRepliesInVoiceMode) "Lectura automática: Activada" else "Lectura automática: Desactivada")
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleAutoSpeak(!uiState.autoSpeakRepliesInVoiceMode)
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            val nextLang = if (uiState.voiceLanguageTag.startsWith("es")) "en-US" else "es-ES"
                            val label = if (nextLang == "en-US") "Cambiar idioma a Inglés" else "Cambiar idioma a Español"
                            Text(label)
                        },
                        onClick = {
                            menuExpanded = false
                            val nextLang = if (uiState.voiceLanguageTag.startsWith("es")) "en-US" else "es-ES"
                            onSwitchLanguage(nextLang)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Ver conversación en texto") },
                        onClick = {
                            menuExpanded = false
                            onBack()
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Central concentric glowing orb + EssntLogo
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(230.dp)
                .clickable(
                    onClick = {
                        when {
                            !hasMicPermission -> micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            voiceState == VibeAiVoiceState.SPEAKING -> onPauseOrInterrupt()
                            voiceState == VibeAiVoiceState.LISTENING -> onPauseOrInterrupt()
                            else -> onRetryOrResumeListening()
                        }
                    }
                )
                .testTag("vibe_ai_voice_orb")
        ) {
            Box(
                modifier = Modifier
                    .size(outerSize)
                    .clip(CircleShape)
                    .border(1.2.dp, Color.White.copy(alpha = if (c.isDark) 0.22f else 0.72f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(midSize)
                    .clip(CircleShape)
                    .border(1.5.dp, Color.White.copy(alpha = if (c.isDark) 0.34f else 0.90f), CircleShape)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(124.dp)
                    .shadow(16.dp, CircleShape, ambientColor = c.accentViolet.copy(alpha = 0.25f))
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                c.glassSurfaceStrong,
                                c.bgMistPrimary.copy(alpha = 0.55f)
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape)
            ) {
                EssntLogo(size = 52.dp)
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Dynamic 23-bar centered audio waveform
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .height(64.dp)
                .padding(horizontal = 24.dp)
        ) {
            waveformBars.forEach { level ->
                val animatedLevel by animateFloatAsState(
                    targetValue = level.coerceIn(0.10f, 1f),
                    animationSpec = tween(75),
                    label = "waveform_bar"
                )
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height((10f + animatedLevel * 50f).dp)
                        .clip(CircleShape)
                        .background(c.inkPrimary.copy(alpha = 0.45f + animatedLevel * 0.55f))
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Voice State Label ("Hablando...", "Escuchando...", etc.)
        Text(
            text = if (!hasMicPermission) "Permiso de micrófono requerido" else voiceState.statusLabel,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp
            ),
            color = if (voiceState == VibeAiVoiceState.ERROR) Color(0xFFD63851) else c.inkPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("vibe_ai_voice_status")
        )

        val subtext = errorMessage ?: liveTranscript
        if (subtext.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtext,
                style = MaterialTheme.typography.bodySmall,
                color = c.inkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .padding(horizontal = 24.dp)
            )
        } else if (!hasMicPermission) {
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                modifier = Modifier.testTag("vibe_ai_grant_mic_button")
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Permitir micrófono")
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Bottom circular stop control matching Panel 4: ( ■ ) "Toca para finalizar"
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 18.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .shadow(10.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.12f))
                    .clip(CircleShape)
                    .background(c.glassSurfaceStrong)
                    .border(0.9.dp, c.glassBorder, CircleShape)
                    .clickable(onClick = onStopAndExit)
                    .testTag("vibe_ai_voice_stop_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = "Finalizar modo voz",
                    tint = c.inkPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Toca para finalizar",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = c.inkPrimary
            )
        }
    }
}

/**
 * Tab 2: Explorar — 8 Mood Engine presets + Smart Playlist generator + Discovery prompts
 */
@Composable
fun VibeAiExploreTab(
    onLaunchPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()
    var playlistTopic by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 190.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 620.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Explorar con VIBE AI",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = c.inkPrimary
                )
                Text(
                    text = "Mood Engine, playlists inteligentes y descubrimiento musical en vivo",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkSecondary
                )
            }
        }

        // Smart Playlist Quick Generator Card
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black.copy(alpha = 0.06f))
                    .clip(RoundedCornerShape(24.dp))
                    .background(c.glassSurfaceStrong)
                    .border(0.8.dp, c.glassBorder, RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(c.chipBg)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = c.accentViolet)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Generador de Playlists Inteligentes",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = c.inkPrimary
                        )
                        Text(
                            text = "Describe una escena, vibra o género y VIBE AI la creará en tu biblioteca",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkSecondary
                        )
                    }
                }

                OutlinedTextField(
                    value = playlistTopic,
                    onValueChange = { playlistTopic = it },
                    placeholder = { Text("Ej: Synthwave nocturno para programar") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vibe_ai_smart_playlist_input")
                )

                Button(
                    onClick = {
                        val topic = playlistTopic.trim().ifBlank { "Éxitos frescos recomendados para mí" }
                        onLaunchPrompt("Crea una playlist inteligente llamada '$topic' con 8 canciones reales basadas en esta idea y muéstramelas.")
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("vibe_ai_smart_playlist_create_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Crear playlist en VIBEATS")
                }
            }
        }

        // Mood Engine Grid
        item {
            Text(
                text = "Mood Engine",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.inkPrimary
            )
        }

        item {
            val moods = VibeAiMoodCatalog.moods
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                moods.chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { preset ->
                            MoodCard(
                                preset = preset,
                                onClick = { onLaunchPrompt(preset.prompt) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Quick Knowledge + Music Match Ideas
        item {
            Text(
                text = "Preguntas e Inteligencia Musical",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.inkPrimary
            )
        }

        val quickIdeas = listOf(
            "Music Match: analiza lo que suena y busca 5 canciones similares" to "Mira mi canción actual o mi biblioteca y dime 5 canciones similares reales (Music Match).",
            "Resumen de mis estadísticas de escucha" to "Consulta mis estadísticas reales de escucha en VIBEATS y cuéntame cuáles son mis artistas más escuchados.",
            "Explícame el significado y contexto de mi canción favorita" to "Consulta mi biblioteca, toma una de mis favoritas recientes y explícame su historia y género musical.",
            "Pregúntame cualquier cosa de ciencia, tecnología o código" to "Explícame brevemente cómo funciona la compresión de audio digital (FLAC vs AAC) con ejemplos claros."
        )
        items(quickIdeas) { (label, prompt) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.glassSurfaceStrong)
                    .border(0.8.dp, c.glassBorder, RoundedCornerShape(18.dp))
                    .clickable { onLaunchPrompt(prompt) }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.accentViolet, modifier = Modifier.size(19.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = c.inkPrimary,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.inkSecondary)
            }
        }
    }
}

@Composable
private fun MoodCard(
    preset: VibeAiMoodPreset,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .heightIn(min = 84.dp)
            .shadow(4.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(alpha = 0.05f))
            .clip(RoundedCornerShape(20.dp))
            .background(c.glassSurfaceStrong)
            .border(0.8.dp, c.glassBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("vibe_ai_mood_${preset.id}")
    ) {
        Text(
            text = preset.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = c.inkPrimary
        )
        Text(
            text = preset.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = c.inkSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Tab 3: Historial — Search, create, rename, delete, and resume persistent conversations.
 */
@Composable
fun VibeAiHistoryTab(
    uiState: VibeAiUiState,
    onSearchQueryChange: (String) -> Unit,
    onNewConversation: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()
    var renameTarget by remember { mutableStateOf<VibeAiConversation?>(null) }
    var renameText by remember { mutableStateOf("") }
    val fmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }

    val filtered = remember(uiState.conversations, uiState.historySearchQuery) {
        val q = uiState.historySearchQuery.trim().lowercase()
        if (q.isBlank()) uiState.conversations
        else uiState.conversations.filter { conv ->
            conv.title.lowercase().contains(q) || conv.messages.any { it.text.lowercase().contains(q) }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 190.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 620.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Historial de chats",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.inkPrimary
                    )
                    Text(
                        text = "${uiState.conversations.size} conversaciones guardadas",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkSecondary
                    )
                }
                Button(
                    onClick = onNewConversation,
                    shape = CircleShape,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("vibe_ai_history_new_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Nuevo")
                }
            }
        }

        item {
            OutlinedTextField(
                value = uiState.historySearchQuery,
                onValueChange = onSearchQueryChange,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Buscar conversaciones...") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vibe_ai_history_search_input")
            )
        }

        if (filtered.isEmpty()) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = c.inkSecondary,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (uiState.conversations.isEmpty()) "Aún no hay conversaciones" else "Sin coincidencias",
                        style = MaterialTheme.typography.titleSmall,
                        color = c.inkPrimary
                    )
                    Text(
                        text = "Escribe un mensaje en Inicio para iniciar tu primera charla con VIBE AI.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { conv ->
                val lastText = conv.messages.lastOrNull()?.text.orEmpty()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.glassSurfaceStrong)
                        .border(0.8.dp, c.glassBorder, RoundedCornerShape(20.dp))
                        .clickable { onOpenConversation(conv.id) }
                        .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp)
                        .testTag("vibe_ai_history_item_${conv.id}")
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = conv.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = c.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (lastText.isNotBlank()) {
                            Text(
                                text = lastText,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${conv.messages.size} mensajes · ${fmt.format(Date(conv.updatedAtMs))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.inkSecondary
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                renameTarget = conv
                                renameText = conv.title
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Renombrar conversación",
                            tint = c.inkSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onDeleteConversation(conv.id) }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Eliminar conversación",
                            tint = Color(0xFFD63851),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Renombrar conversación") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Título") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameConversation(target.id, renameText)
                        renameTarget = null
                    }
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancelar") }
            }
        )
    }
}

/**
 * Tab 4: Ajustes de VIBE AI — Model selector, Voice preferences, Musical Memory Manager,
 * Dark Mode, Connectors, Help & About.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VibeAiSettingsTab(
    uiState: VibeAiUiState,
    isDarkTheme: Boolean,
    onSelectModel: (String) -> Unit,
    onToggleAutoSpeakVoice: (Boolean) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleMemory: (Boolean) -> Unit,
    onRemoveMemoryArtist: (String) -> Unit,
    onRemoveMemoryGenre: (String) -> Unit,
    onRemoveMemoryNote: (String) -> Unit,
    onClearMemory: () -> Unit,
    onOpenConnectors: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 190.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 620.dp)
    ) {
        item {
            Text(
                text = "Ajustes de VIBE AI",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = c.inkPrimary
            )
        }

        // Model selector card
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.glassSurfaceStrong)
                    .border(0.8.dp, c.glassBorder, RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "Motor Google Gemini",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = c.inkPrimary
                )
                VibeAiModelCatalog.models.forEach { option ->
                    val selected = option.id == uiState.selectedModelId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) c.chipBg else Color.Transparent)
                            .border(
                                width = if (selected) 1.dp else 0.6.dp,
                                color = if (selected) c.accentViolet else c.glassDivider,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelectModel(option.id) }
                            .padding(12.dp)
                            .testTag("vibe_ai_setting_model_${option.id}")
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = c.inkPrimary
                            )
                            Text(
                                text = "${option.id} · ${option.description}",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkSecondary
                            )
                        }
                        if (selected) {
                            Surface(shape = CircleShape, color = c.accentViolet) {
                                Text(
                                    text = "Activo",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Musical Memory Manager card
        item {
            val mem = uiState.memory
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.glassSurfaceStrong)
                    .border(0.8.dp, c.glassBorder, RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Psychology, contentDescription = null, tint = c.accentViolet)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Memoria Musical Opcional",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = c.inkPrimary
                        )
                        Text(
                            text = "Recuerda tus gustos musicales entre sesiones (solo local y editable)",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkSecondary
                        )
                    }
                    Switch(
                        checked = mem.enabled,
                        onCheckedChange = onToggleMemory,
                        modifier = Modifier.testTag("vibe_ai_memory_switch")
                    )
                }

                if (mem.favoriteArtists.isNotEmpty() || mem.favoriteGenres.isNotEmpty() || mem.customNotes.isNotEmpty()) {
                    HorizontalDivider(color = c.glassDivider, thickness = 0.6.dp)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        mem.favoriteArtists.forEach { artist ->
                            MemoryChip(label = "Artista: $artist", onDelete = { onRemoveMemoryArtist(artist) })
                        }
                        mem.favoriteGenres.forEach { genre ->
                            MemoryChip(label = "Género: $genre", onDelete = { onRemoveMemoryGenre(genre) })
                        }
                        mem.customNotes.forEach { note ->
                            MemoryChip(label = note, onDelete = { onRemoveMemoryNote(note) })
                        }
                    }
                    TextButton(onClick = onClearMemory) {
                        Text("Borrar toda la memoria musical", color = Color(0xFFD63851))
                    }
                } else {
                    Text(
                        text = "Sin preferencias guardadas todavía. Cuéntale a VIBE AI tus artistas o géneros favoritos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkSecondary
                    )
                }
            }
        }

        // Voice & Theme preferences
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.glassSurfaceStrong)
                    .border(0.8.dp, c.glassBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = c.inkPrimary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Leer respuestas en Modo Voz", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = c.inkPrimary)
                        Text("Síntesis automática al finalizar tu pregunta por voz", style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
                    }
                    Switch(
                        checked = uiState.autoSpeakRepliesInVoiceMode,
                        onCheckedChange = onToggleAutoSpeakVoice
                    )
                }
                HorizontalDivider(color = c.glassDivider, thickness = 0.6.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                ) {
                    Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = c.inkPrimary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Modo oscuro", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = c.inkPrimary)
                        Text("Sincronizado con Apariencia de VIBEATS", style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
                    }
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = onToggleDarkTheme
                    )
                }
            }
        }

        // System links
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.glassSurfaceStrong)
                    .border(0.8.dp, c.glassBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                SettingsLinkRow(Icons.Outlined.Extension, "Conectores activos de VIBEATS", onOpenConnectors)
                HorizontalDivider(color = c.glassDivider, thickness = 0.6.dp)
                SettingsLinkRow(Icons.AutoMirrored.Rounded.HelpOutline, "Ayuda y soporte", onOpenHelp)
                HorizontalDivider(color = c.glassDivider, thickness = 0.6.dp)
                SettingsLinkRow(Icons.Outlined.Info, "Acerca de VIBEATS y VIBE AI", onOpenAbout)
            }
        }
    }
}

@Composable
private fun MemoryChip(
    label: String,
    onDelete: () -> Unit
) {
    val c = rememberVibeAiColors()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(c.chipBg)
            .border(0.7.dp, c.chipBorder, CircleShape)
            .padding(start = 12.dp, end = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = c.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 200.dp)
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onDelete)
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Olvidar", tint = c.inkSecondary, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SettingsLinkRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val c = rememberVibeAiColors()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
    ) {
        Icon(icon, contentDescription = null, tint = c.inkPrimary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = c.inkPrimary,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.inkSecondary)
    }
}

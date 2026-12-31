package com.example.vibemint

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VoiceOverOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.EssntUiState
import com.example.data.MusicMetadataApi
import com.example.data.ReplayStats
import com.example.data.VibeMintCalendar
import com.example.data.YouTubeTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun VibeMintStageScreen(
    state: EssntUiState,
    onPlayTrack: (YouTubeTrack, String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val chapters = VibeMintChapter.entries
    val year = remember { VibeMintCalendar.currentState().year }

    val audioEngine = remember { VibeMintAudioEngine() }
    val spectrumBands by audioEngine.spectrumBands.collectAsState()

    // Exact 20:00 (1200s) master production timeline; pausing never shortens or alters 20:00 duration
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var isPlaying by remember { mutableStateOf(true) }
    var showAudioControls by remember { mutableStateOf(false) }
    var showDataAuditPanel by remember { mutableStateOf(false) }
    var showFullReport by remember { mutableStateOf(false) }

    var ambientVolume by remember { mutableFloatStateOf(0.55f) }
    var ambientIntensity by remember { mutableFloatStateOf(0.76f) }
    var isAmbientMuted by remember { mutableStateOf(false) }
    var voiceEnabled by remember { mutableStateOf(true) }
    var lastSpokenCueKey by remember { mutableStateOf("") }

    // Background metadata enrichment (artist portraits + verified albums) without blocking stage
    var artistAvatars by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var resolvedAlbums by remember { mutableStateOf<Map<String, Pair<String, String?>>>(emptyMap()) }
    var savedReports by remember { mutableStateOf(VibeMintReportStorage.loadSavedReports(context)) }
    var savedReportIds by remember { mutableStateOf(savedReports.map { it.id }.toSet()) }
    var activeReportOverride by remember { mutableStateOf<VibeMintAnnualReport?>(null) }

    val computedReport by produceState(
        initialValue = remember(year) {
            VibeMintEngine.buildAnnualRecap(
                replayPlays = emptyList(),
                likedVideos = emptyList(),
                favoriteGenres = state.favoriteGenres,
                favoriteArtists = state.favoriteArtists,
                targetYear = year
            )
        },
        state.replayPlays,
        state.ytLiked,
        state.ytAccountLiked,
        state.favoriteGenres,
        state.favoriteArtists,
        artistAvatars,
        resolvedAlbums,
        year
    ) {
        value = withContext(Dispatchers.Default) {
            VibeMintEngine.buildAnnualRecap(
                replayPlays = state.replayPlays,
                likedVideos = (state.ytLiked + state.ytAccountLiked).distinctBy { it.videoId },
                favoriteGenres = state.favoriteGenres,
                favoriteArtists = state.favoriteArtists,
                resolvedAlbums = resolvedAlbums,
                artistAvatars = artistAvatars,
                targetYear = year
            )
        }
    }

    // Resolve artist avatars and verified albums asynchronously for top items
    LaunchedEffect(state.replayPlays.size, year) {
        val yearEntries = state.replayPlays
            .filter { ReplayStats.entryYear(it) == year && it.count > 0 }
            .sortedByDescending { it.count }
        if (yearEntries.isEmpty()) return@LaunchedEffect

        withContext(Dispatchers.IO) {
            val artistNames = yearEntries
                .map { ReplayStats.primaryArtistName(it.track.title, it.track.channelTitle) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(10)
            for (batch in artistNames.chunked(3)) {
                val pairs = coroutineScope {
                    batch.map { name ->
                        async {
                            val url = runCatching { MusicMetadataApi.resolveArtistPortraitLight(name) }.getOrNull()
                            if (!url.isNullOrBlank()) name.lowercase(Locale.ROOT) to url else null
                        }
                    }.awaitAll().filterNotNull()
                }
                if (pairs.isNotEmpty()) {
                    withContext(Dispatchers.Main) { artistAvatars = artistAvatars + pairs }
                }
            }

            val albumCandidates = yearEntries.take(12).filter { !resolvedAlbums.containsKey(it.track.videoId) }
            for (batch in albumCandidates.chunked(3)) {
                val pairs = coroutineScope {
                    batch.map { play ->
                        async {
                            val info = runCatching {
                                MusicMetadataApi.resolveAlbumInfo(play.track.title, play.track.channelTitle)
                            }.getOrNull()
                            if (info != null) play.track.videoId to info else null
                        }
                    }.awaitAll().filterNotNull()
                }
                if (pairs.isNotEmpty()) {
                    withContext(Dispatchers.Main) { resolvedAlbums = resolvedAlbums + pairs }
                }
            }
        }
    }

    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                runCatching {
                    val es = Locale.forLanguageTag("es-ES")
                    val res = instance?.setLanguage(es)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        instance?.language = Locale.getDefault()
                    }
                    instance?.setSpeechRate(0.96f)
                    instance?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = audioEngine.setVoiceSpeaking(true)
                        override fun onDone(utteranceId: String?) = audioEngine.setVoiceSpeaking(false)
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) = audioEngine.setVoiceSpeaking(false)
                    })
                    ttsReady = true
                }
            }
        }
        instance
    }

    DisposableEffect(Unit) {
        audioEngine.startLoop()
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
            audioEngine.release()
        }
    }

    BackHandler {
        if (showFullReport) {
            showFullReport = false
            activeReportOverride = null
        } else {
            onClose()
        }
    }

    val currentChapter = remember(elapsedSec) { VibeMintChapter.forSecond(elapsedSec) }
    val currentChapterIdx = currentChapter.ordinal
    val chapterProgress = remember(elapsedSec, currentChapter) {
        ((elapsedSec - currentChapter.startSec) / currentChapter.durationSec.toFloat()).coerceIn(0f, 1f)
    }

    LaunchedEffect(ambientVolume, ambientIntensity, isAmbientMuted) {
        audioEngine.updateControls(ambientVolume, ambientIntensity, isAmbientMuted)
    }
    LaunchedEffect(isPlaying, showFullReport, currentChapter) {
        audioEngine.setChapterPreset(currentChapter.ambientPreset, playChime = currentChapterIdx > 0)
        audioEngine.setPlaying(isPlaying && !showFullReport)
    }

    val chapterScript = remember(currentChapter, computedReport) {
        VibeMintEngine.buildChapterScript(currentChapter, computedReport)
    }
    val currentCue = remember(chapterScript, chapterProgress) {
        chapterScript.lastOrNull { chapterProgress >= it.startFraction } ?: chapterScript.first()
    }

    LaunchedEffect(currentCue, voiceEnabled, ttsReady, isPlaying, showFullReport) {
        val key = "${currentChapter.number}_${currentCue.startFraction}"
        if (!voiceEnabled || !ttsReady || !isPlaying || showFullReport) {
            if (!voiceEnabled || !isPlaying || showFullReport) {
                runCatching { tts.stop() }
                audioEngine.setVoiceSpeaking(false)
            }
            return@LaunchedEffect
        }
        if (key != lastSpokenCueKey) {
            lastSpokenCueKey = key
            runCatching { tts.speak(currentCue.text, TextToSpeech.QUEUE_FLUSH, null, key) }
        }
    }

    // Master exact 20:00 (1200s) playback clock
    LaunchedEffect(isPlaying, showFullReport) {
        if (!isPlaying || showFullReport) return@LaunchedEffect
        while (true) {
            delay(200L)
            val next = elapsedSec + 0.2f
            if (next >= VibeMintChapter.TOTAL_DURATION_SEC.toFloat()) {
                elapsedSec = VibeMintChapter.TOTAL_DURATION_SEC.toFloat()
                isPlaying = false
                showFullReport = true
                break
            } else {
                elapsedSec = next
            }
        }
    }

    if (showFullReport) {
        val displayReport = activeReportOverride ?: computedReport
        VibeMintReportScreen(
            report = displayReport,
            savedReports = savedReports,
            isSaved = displayReport.id in savedReportIds,
            onSaveReport = { rep ->
                savedReports = VibeMintReportStorage.saveReport(context, rep)
                savedReportIds = savedReports.map { it.id }.toSet()
            },
            onSelectSavedReport = { rep -> activeReportOverride = rep },
            onPlayTrack = { track, src ->
                isPlaying = false
                onPlayTrack(track, src)
            },
            onOpenArtist = { name ->
                isPlaying = false
                onOpenArtist(name)
            },
            onRestartVideo = {
                activeReportOverride = null
                showFullReport = false
                elapsedSec = 0f
                lastSpokenCueKey = ""
                isPlaying = true
            },
            onClose = {
                activeReportOverride = null
                showFullReport = false
            }
        )
        return
    }

    val clockLabel = VibeMintChapter.formatClock(elapsedSec.toInt())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VibeMintPalette.DeepBlack)
            .testTag("vibemint3_stage_screen")
    ) {
        VibeStageVisualCanvas(
            chapter = currentChapter,
            chapterProgress = chapterProgress,
            spectrumBands = spectrumBands,
            isPlaying = isPlaying,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Top bar with unmodified official VIBEATS logo
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("vibemint3_stage_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Salir", tint = VibeMintPalette.CrispWhite)
                }
                Image(
                    painter = painterResource(id = R.drawable.vibeats_logo_v2),
                    contentDescription = "Logo oficial VIBEATS",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(32.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = currentChapter.codeTitle,
                        color = VibeMintPalette.NeonPink,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                    )
                    Text(
                        text = "$clockLabel / 20:00 · ${currentChapter.displayTitle}",
                        color = VibeMintPalette.CrispWhite,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { showDataAuditPanel = !showDataAuditPanel },
                    modifier = Modifier.testTag("vibemint3_data_audit_btn")
                ) {
                    Icon(Icons.Rounded.Info, "Disponibilidad de datos", tint = if (showDataAuditPanel) VibeMintPalette.ElectricBlue else VibeMintPalette.CrispWhite)
                }
                IconButton(
                    onClick = { showAudioControls = !showAudioControls },
                    modifier = Modifier.testTag("vibemint3_audio_mixer_btn")
                ) {
                    Icon(Icons.Rounded.Tune, "Controles de música y narración", tint = if (showAudioControls) VibeMintPalette.NeonPink else VibeMintPalette.CrispWhite)
                }
            }

            // 11-Chapter exact proportional 20:00 progress stepper
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                chapters.forEachIndexed { idx, ch ->
                    val segFill = when {
                        elapsedSec >= ch.endSec -> 1f
                        elapsedSec <= ch.startSec -> 0f
                        else -> ((elapsedSec - ch.startSec) / ch.durationSec.toFloat()).coerceIn(0f, 1f)
                    }
                    Box(
                        modifier = Modifier
                            .weight(ch.durationSec.toFloat())
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable {
                                elapsedSec = ch.startSec.toFloat()
                                lastSpokenCueKey = ""
                            }
                    ) {
                        if (segFill > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(segFill)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(ch.accentStart, ch.accentEnd)))
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showDataAuditPanel) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(VibeMintPalette.GlassDark.copy(alpha = 0.94f))
                        .border(1.dp, VibeMintPalette.ElectricBlue.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Text("Auditoría de datos reales (${computedReport.year})", color = VibeMintPalette.ElectricBlue, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text(computedReport.dataIntegrityNotice, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.bodySmall)
                }
            }

            AnimatedVisibility(visible = showAudioControls) {
                AudioMixerPanel(
                    preset = currentChapter.ambientPreset,
                    volume = ambientVolume,
                    intensity = ambientIntensity,
                    isMuted = isAmbientMuted,
                    voiceEnabled = voiceEnabled,
                    onVolumeChange = { ambientVolume = it },
                    onIntensityChange = { ambientIntensity = it },
                    onToggleMute = { isAmbientMuted = !isAmbientMuted },
                    onToggleVoice = { voiceEnabled = !voiceEnabled }
                )
            }

            // Continuous choreographed chapter visuals & real annual stats
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                VibeMintChapterBody(
                    chapter = currentChapter,
                    chapterProgress = chapterProgress,
                    report = computedReport,
                    currentCue = currentCue,
                    onPlayTrack = { track, src ->
                        isPlaying = false
                        onPlayTrack(track, src)
                    },
                    onOpenArtist = { name ->
                        isPlaying = false
                        onOpenArtist(name)
                    },
                    onShareHighlight = { moment ->
                        VibeMintReportStorage.shareHighlightText(context, moment, computedReport.year)
                    },
                    onOpenFullReport = { showFullReport = true }
                )
            }

            // Continuous 20:00 timeline scrubber
            Slider(
                value = elapsedSec,
                onValueChange = { newSec ->
                    elapsedSec = newSec.coerceIn(0f, VibeMintChapter.TOTAL_DURATION_SEC.toFloat())
                },
                valueRange = 0f..VibeMintChapter.TOTAL_DURATION_SEC.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = VibeMintPalette.NeonPink,
                    activeTrackColor = VibeMintPalette.ElectricBlue,
                    inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .testTag("vibemint3_timeline_scrubber")
            )

            // Cinematic Video Transport Controls (48dp+ touch targets)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(VibeMintPalette.GlassDark.copy(alpha = 0.90f))
                    .border(0.8.dp, VibeMintPalette.SubtleBorder, RoundedCornerShape(20.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(
                    onClick = {
                        if (currentChapterIdx > 0) {
                            elapsedSec = chapters[currentChapterIdx - 1].startSec.toFloat()
                            lastSpokenCueKey = ""
                        } else {
                            elapsedSec = 0f
                        }
                    },
                    modifier = Modifier.testTag("vibemint3_prev_chapter_btn")
                ) {
                    Icon(Icons.Rounded.SkipPrevious, "Capítulo anterior", tint = VibeMintPalette.CrispWhite)
                }

                IconButton(
                    onClick = {
                        computedReport.highlightMoments.firstOrNull()?.let { firstMoment ->
                            VibeMintReportStorage.shareHighlightText(context, firstMoment, computedReport.year)
                        }
                    },
                    modifier = Modifier.testTag("vibemint3_share_moment_btn")
                ) {
                    Icon(Icons.Rounded.Share, "Compartir momento destacado", tint = VibeMintPalette.CrispWhite)
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(VibeMintPalette.BrandGradient)
                        .clickable { isPlaying = !isPlaying }
                        .testTag("vibemint3_play_pause_btn")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pausar resumen" else "Reanudar resumen",
                        tint = VibeMintPalette.CrispWhite,
                        modifier = Modifier.size(28.dp)
                    )
                }

                IconButton(
                    onClick = {
                        if (currentChapterIdx < chapters.lastIndex) {
                            elapsedSec = chapters[currentChapterIdx + 1].startSec.toFloat()
                            lastSpokenCueKey = ""
                        }
                    },
                    enabled = currentChapterIdx < chapters.lastIndex,
                    modifier = Modifier.testTag("vibemint3_next_chapter_btn")
                ) {
                    Icon(
                        Icons.Rounded.SkipNext,
                        "Siguiente capítulo",
                        tint = if (currentChapterIdx < chapters.lastIndex) VibeMintPalette.CrispWhite else VibeMintPalette.MutedIce.copy(alpha = 0.3f)
                    )
                }

                IconButton(
                    onClick = { showFullReport = true },
                    modifier = Modifier.testTag("vibemint3_finish_report_btn")
                ) {
                    Icon(Icons.Rounded.Assessment, "Abrir informe anual completo", tint = VibeMintPalette.ElectricBlue)
                }
            }
        }
    }
}

@Composable
private fun AudioMixerPanel(
    preset: AmbientPreset,
    volume: Float,
    intensity: Float,
    isMuted: Boolean,
    voiceEnabled: Boolean,
    onVolumeChange: (Float) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleVoice: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(VibeMintPalette.GlassDark.copy(alpha = 0.94f))
            .border(1.dp, VibeMintPalette.Magenta.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(preset.label, color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(preset.styleSubtitle, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall)
            }
            IconButton(onClick = onToggleMute) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = if (isMuted) "Activar música" else "Silenciar música",
                    tint = if (isMuted) VibeMintPalette.NeonPink else VibeMintPalette.CrispWhite
                )
            }
            IconButton(onClick = onToggleVoice) {
                Icon(
                    imageVector = if (voiceEnabled) Icons.Rounded.RecordVoiceOver else Icons.Rounded.VoiceOverOff,
                    contentDescription = if (voiceEnabled) "Desactivar narrador" else "Activar narrador",
                    tint = if (voiceEnabled) VibeMintPalette.ElectricBlue else VibeMintPalette.MutedIce
                )
            }
        }
        Text("Volumen ambiental: ${(volume * 100).toInt()}%", color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall)
        Slider(
            value = volume,
            onValueChange = onVolumeChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = VibeMintPalette.NeonPink, activeTrackColor = VibeMintPalette.ElectricBlue)
        )
        Text("Intensidad sonora: ${(intensity * 100).toInt()}%", color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall)
        Slider(
            value = intensity,
            onValueChange = onIntensityChange,
            valueRange = 0.25f..1f,
            colors = SliderDefaults.colors(thumbColor = VibeMintPalette.Magenta, activeTrackColor = VibeMintPalette.VibrantPurple)
        )
    }
}

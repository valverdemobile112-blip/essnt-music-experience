package com.example.vibemint

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VoiceOverOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.EssntUiState
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun VibeMintStageScreen(
    state: EssntUiState,
    onExploreQuery: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val chapters = VibeMintChapter.entries
    val audioEngine = remember { VibeMintAudioEngine() }
    val spectrumBands by audioEngine.spectrumBands.collectAsState()
    val activeStimulusId by audioEngine.activeStimulusId.collectAsState()

    var currentChapterIdx by remember { mutableIntStateOf(0) }
    var chapterProgress by remember { mutableFloatStateOf(0f) }
    var isPlaying by remember { mutableStateOf(true) }
    var ambientVolume by remember { mutableFloatStateOf(0.58f) }
    var ambientIntensity by remember { mutableFloatStateOf(0.75f) }
    var isAmbientMuted by remember { mutableStateOf(false) }
    var voiceEnabled by remember { mutableStateOf(true) }
    var showAudioMixer by remember { mutableStateOf(false) }

    val responses = remember { mutableStateMapOf<String, PromptResponse>() }
    var activePrompt by remember { mutableStateOf<PromptSpec?>(null) }
    var savedReports by remember { mutableStateOf(VibeMintReportStorage.loadSavedReports(context)) }
    var savedReportIds by remember { mutableStateOf(savedReports.map { it.id }.toSet()) }
    var viewingSavedReport by remember { mutableStateOf<VibeMintReport?>(null) }
    var generatedReport by remember { mutableStateOf<VibeMintReport?>(null) }
    var lastSpokenCueKey by remember { mutableStateOf("") }

    // Optional TextToSpeech narrator isolated to vibeMINT 3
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
        audioEngine.startAmbientLoop()
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
            audioEngine.release()
        }
    }

    BackHandler {
        if (viewingSavedReport != null) {
            viewingSavedReport = null
        } else {
            onClose()
        }
    }

    val currentChapter = chapters[currentChapterIdx]
    val sessionPrompts = remember(responses.size, state.replayPlays.size) {
        VibeMintQuestionBank.buildSessionPrompts(
            responses = responses.toMap(),
            hasRealPlaybackHistory = state.replayPlays.isNotEmpty()
        )
    }

    // Sync audio controls & pause/resume state
    LaunchedEffect(ambientVolume, ambientIntensity, isAmbientMuted) {
        audioEngine.updateControls(ambientVolume, ambientIntensity, isAmbientMuted)
    }
    LaunchedEffect(isPlaying, activePrompt, currentChapterIdx) {
        audioEngine.setChapterPreset(currentChapter.ambientPreset, playTransitionChime = currentChapterIdx > 0)
        audioEngine.setStagePlaying(isPlaying && viewingSavedReport == null)
        audioEngine.setPausedForInteraction(activePrompt != null)
    }

    // Build report automatically when reaching Chapter 12 (FINAL_REPORT)
    LaunchedEffect(currentChapterIdx, responses.size) {
        if (currentChapter == VibeMintChapter.FINAL_REPORT && generatedReport == null) {
            val completedSec = chapters.take(currentChapterIdx + 1).sumOf { it.durationSec }
            generatedReport = VibeMintEngine.computeReport(
                responses = responses.toMap(),
                replayPlays = state.replayPlays,
                durationSecCompleted = completedSec
            )
        }
    }

    // Narration cue tracking + TextToSpeech trigger
    val currentCue = remember(currentChapter, chapterProgress) {
        currentChapter.narrationCues.lastOrNull { chapterProgress >= it.startFraction }
            ?: currentChapter.narrationCues.first()
    }
    LaunchedEffect(currentCue, voiceEnabled, ttsReady, isPlaying, activePrompt, viewingSavedReport) {
        val cueKey = "${currentChapter.number}_${currentCue.startFraction}"
        if (!voiceEnabled || !ttsReady || !isPlaying || activePrompt != null || viewingSavedReport != null) {
            if (!voiceEnabled || !isPlaying || activePrompt != null) {
                runCatching { tts.stop() }
                audioEngine.setVoiceSpeaking(false)
            }
            return@LaunchedEffect
        }
        if (cueKey != lastSpokenCueKey) {
            lastSpokenCueKey = cueKey
            runCatching {
                tts.speak(currentCue.text, TextToSpeech.QUEUE_FLUSH, null, cueKey)
            }
        }
    }

    // Smooth ~15-minute master playback ticker with automatic pause at interactive checkpoints
    LaunchedEffect(currentChapterIdx, isPlaying, activePrompt, viewingSavedReport, generatedReport) {
        if (currentChapter == VibeMintChapter.FINAL_REPORT || !isPlaying || activePrompt != null || viewingSavedReport != null) {
            return@LaunchedEffect
        }
        val tickMs = 200L
        val stepFrac = (tickMs / 1000f) / currentChapter.durationSec.toFloat()
        while (true) {
            delay(tickMs)
            val nextFrac = (chapterProgress + stepFrac).coerceAtMost(1f)
            chapterProgress = nextFrac

            // Pause automatically when hitting an unanswered prompt in this chapter
            val duePrompt = sessionPrompts.firstOrNull { spec ->
                spec.chapterIndex == currentChapterIdx &&
                    !responses.containsKey(spec.id) &&
                    nextFrac >= spec.triggerFraction
            }
            if (duePrompt != null) {
                activePrompt = duePrompt
                break
            }

            if (nextFrac >= 1f) {
                if (currentChapterIdx < chapters.lastIndex) {
                    currentChapterIdx++
                    chapterProgress = 0f
                }
                break
            }
        }
    }

    // Render saved report viewer or Chapter 12 Final Report directly
    val reportToDisplay = viewingSavedReport ?: if (currentChapter == VibeMintChapter.FINAL_REPORT) generatedReport else null
    if (reportToDisplay != null) {
        VibeMintReportScreen(
            report = reportToDisplay,
            savedReports = savedReports,
            isSaved = reportToDisplay.id in savedReportIds,
            onSaveReport = { rep ->
                savedReports = VibeMintReportStorage.saveReport(context, rep)
                savedReportIds = savedReports.map { it.id }.toSet()
            },
            onSelectSavedReport = { rep ->
                if (viewingSavedReport != null) viewingSavedReport = rep else generatedReport = rep
            },
            onExploreQuery = onExploreQuery,
            onRestartExperience = {
                viewingSavedReport = null
                generatedReport = null
                responses.clear()
                activePrompt = null
                currentChapterIdx = 0
                chapterProgress = 0f
                lastSpokenCueKey = ""
                isPlaying = true
            },
            onClose = {
                if (viewingSavedReport != null) {
                    viewingSavedReport = null
                } else {
                    onClose()
                }
            }
        )
        return
    }

    val totalElapsedSec = chapters.take(currentChapterIdx).sumOf { it.durationSec } +
        (currentChapter.durationSec * chapterProgress).toInt()
    val totalMinutesLabel = formatMmSs(totalElapsedSec)
    val targetTotalLabel = formatMmSs(VibeMintChapter.totalDurationSec)
    val nextPendingInChapter = sessionPrompts.firstOrNull {
        it.chapterIndex == currentChapterIdx && !responses.containsKey(it.id)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VibeMintPalette.Obsidian)
            .testTag("vibemint3_stage_screen")
    ) {
        // Real-time audio-reactive backdrop + frequency spectrum
        VibeStageVisualCanvas(
            chapter = currentChapter,
            spectrumBands = spectrumBands,
            isPlaying = isPlaying && activePrompt == null,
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
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("vibemint3_stage_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Salir de vibeMINT 3",
                        tint = VibeMintPalette.CrispWhite
                    )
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
                        text = "$totalMinutesLabel / $targetTotalLabel · ${responses.size}/${sessionPrompts.size} respuestas",
                        color = VibeMintPalette.MutedIce,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (savedReports.isNotEmpty()) {
                    IconButton(
                        onClick = { viewingSavedReport = savedReports.first() },
                        modifier = Modifier.testTag("vibemint3_open_saved_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "Ver informes guardados",
                            tint = VibeMintPalette.CrispWhite
                        )
                    }
                }
                IconButton(
                    onClick = { showAudioMixer = !showAudioMixer },
                    modifier = Modifier.testTag("vibemint3_audio_mixer_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Controles de música ambiental y voz",
                        tint = if (showAudioMixer) VibeMintPalette.NeonPink else VibeMintPalette.CrispWhite
                    )
                }
            }

            // 12-Chapter visual progress bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                chapters.forEachIndexed { idx, ch ->
                    val segFill = when {
                        idx < currentChapterIdx -> 1f
                        idx == currentChapterIdx -> chapterProgress.coerceIn(0f, 1f)
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable {
                                activePrompt = null
                                currentChapterIdx = idx
                                chapterProgress = 0f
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

            // Independent Audio & Narration Control Panel
            AnimatedVisibility(visible = showAudioMixer) {
                AudioMixerCard(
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

            // Main Stage Area: switches seamlessly between Audiovisual Chapter Stage & Interactive Checkpoint
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                if (activePrompt != null) {
                    VibeMintPromptCard(
                        spec = activePrompt!!,
                        existingResponse = responses[activePrompt!!.id],
                        activeStimulusId = activeStimulusId,
                        onPlayStimulus = { stim ->
                            runCatching { tts.stop() }
                            audioEngine.setVoiceSpeaking(false)
                            audioEngine.playPerceptualStimulus(stim)
                        },
                        onSubmitResponse = { resp ->
                            responses[resp.promptId] = resp
                            activePrompt = null
                            // Jump right past checkpoint trigger so playback smoothly advances
                            val nextUnanswered = sessionPrompts.firstOrNull {
                                it.chapterIndex == currentChapterIdx && !responses.containsKey(it.id)
                            }
                            if (nextUnanswered == null && chapterProgress < 0.94f) {
                                chapterProgress = 0.94f
                            }
                            isPlaying = true
                        }
                    )
                } else {
                    AnimatedContent(
                        targetState = currentChapter,
                        transitionSpec = { fadeIn(tween(360)) togetherWith fadeOut(tween(240)) },
                        label = "chapterStage"
                    ) { chapter ->
                        val previewReport = remember(chapter.number, responses.size) {
                            if (chapter == VibeMintChapter.ADVANCED_ANALYSIS || chapter == VibeMintChapter.INTELLIGENCE_INSIGHTS) {
                                VibeMintEngine.computeReport(
                                    responses = responses.toMap(),
                                    replayPlays = state.replayPlays,
                                    durationSecCompleted = totalElapsedSec
                                )
                            } else null
                        }
                        ChapterStageContent(
                            chapter = chapter,
                            currentCue = currentCue,
                            nextPrompt = nextPendingInChapter,
                            previewReport = previewReport,
                            onTriggerPromptNow = { prompt -> activePrompt = prompt },
                            onJumpToReportNow = {
                                val completedSec = totalElapsedSec.coerceAtLeast(1)
                                generatedReport = VibeMintEngine.computeReport(
                                    responses = responses.toMap(),
                                    replayPlays = state.replayPlays,
                                    durationSecCompleted = completedSec
                                )
                                currentChapterIdx = VibeMintChapter.FINAL_REPORT.ordinal
                            }
                        )
                    }
                }
            }

            // Bottom Cinematic Transport Controls (48dp+ touch targets)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(VibeMintPalette.GlassDark.copy(alpha = 0.88f))
                    .border(0.8.dp, VibeMintPalette.SubtleBorder, RoundedCornerShape(20.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(
                    onClick = {
                        if (currentChapterIdx > 0) {
                            activePrompt = null
                            currentChapterIdx--
                            chapterProgress = 0f
                            lastSpokenCueKey = ""
                        }
                    },
                    enabled = currentChapterIdx > 0,
                    modifier = Modifier.testTag("vibemint3_prev_chapter_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Capítulo anterior",
                        tint = if (currentChapterIdx > 0) VibeMintPalette.CrispWhite else VibeMintPalette.MutedIce.copy(alpha = 0.3f)
                    )
                }

                IconButton(
                    onClick = {
                        if (activePrompt == null) {
                            chapterProgress = (chapterProgress + 0.22f).coerceAtMost(0.99f)
                        }
                    },
                    enabled = activePrompt == null,
                    modifier = Modifier.testTag("vibemint3_advance_cue_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forward10,
                        contentDescription = "Avanzar segmento",
                        tint = VibeMintPalette.CrispWhite
                    )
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
                        imageVector = if (isPlaying && activePrompt == null) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying && activePrompt == null) "Pausar experiencia" else "Reanudar experiencia",
                        tint = VibeMintPalette.CrispWhite,
                        modifier = Modifier.size(28.dp)
                    )
                }

                IconButton(
                    onClick = {
                        if (activePrompt != null) activePrompt = null
                        if (currentChapterIdx < chapters.lastIndex) {
                            currentChapterIdx++
                            chapterProgress = 0f
                            lastSpokenCueKey = ""
                        }
                    },
                    enabled = currentChapterIdx < chapters.lastIndex,
                    modifier = Modifier.testTag("vibemint3_next_chapter_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Siguiente capítulo",
                        tint = if (currentChapterIdx < chapters.lastIndex) VibeMintPalette.CrispWhite else VibeMintPalette.MutedIce.copy(alpha = 0.3f)
                    )
                }

                IconButton(
                    onClick = {
                        generatedReport = VibeMintEngine.computeReport(
                            responses = responses.toMap(),
                            replayPlays = state.replayPlays,
                            durationSecCompleted = totalElapsedSec.coerceAtLeast(1)
                        )
                        currentChapterIdx = VibeMintChapter.FINAL_REPORT.ordinal
                    },
                    modifier = Modifier.testTag("vibemint3_finish_report_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Assessment,
                        contentDescription = "Generar informe ahora",
                        tint = VibeMintPalette.ElectricBlue
                    )
                }
            }
        }
    }
}

@Composable
private fun ChapterStageContent(
    chapter: VibeMintChapter,
    currentCue: NarrationCue,
    nextPrompt: PromptSpec?,
    previewReport: VibeMintReport?,
    onTriggerPromptNow: (PromptSpec) -> Unit,
    onJumpToReportNow: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 10.dp)
    ) {
        if (chapter == VibeMintChapter.INTRODUCTION) {
            // Showcase official unmodified VIBEATS emblem on Opening Chapter
            Image(
                painter = painterResource(id = R.drawable.vibeats_marca_v2),
                contentDescription = "Identidad oficial VIBEATS",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(108.dp)
            )
        }

        Text(
            text = chapter.displayTitle,
            color = VibeMintPalette.CrispWhite,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            textAlign = TextAlign.Center
        )
        Text(
            text = chapter.subtitle,
            color = VibeMintPalette.MutedIce,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )

        // Ambient music telemetry chip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .clip(CircleShape)
                .background(VibeMintPalette.GlassDark.copy(alpha = 0.78f))
                .border(0.8.dp, chapter.accentStart.copy(alpha = 0.55f), CircleShape)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(VibeMintPalette.NeonPink)
            )
            Text(
                text = "Música adaptativa: ${chapter.ambientPreset.label}",
                color = VibeMintPalette.CrispWhite,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Narration Teleprompter Card
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(VibeMintPalette.GlassDark.copy(alpha = 0.86f))
                .border(1.dp, chapter.accentEnd.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Text(
                text = currentCue.highlightTag.ifBlank { "NARRACIÓN" },
                color = chapter.accentEnd,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            )
            Text(
                text = currentCue.text,
                color = VibeMintPalette.CrispWhite,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp)
            )
        }

        // Chapters 9 & 10 show real live computed statistical previews on stage!
        if (previewReport != null) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(VibeMintPalette.GlassDark.copy(alpha = 0.90f))
                    .border(1.dp, VibeMintPalette.ElectricBlue.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = "Vista previa calculada en tiempo real",
                    color = VibeMintPalette.ElectricBlue,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                if (chapter == VibeMintChapter.ADVANCED_ANALYSIS) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VibeConsistencyRing(
                            percent = previewReport.consistencyIndexPct,
                            label = "Consistencia",
                            size = 84.dp
                        )
                        VibeConsistencyRing(
                            percent = previewReport.overallEngagementPct,
                            label = "Progreso",
                            accentStart = VibeMintPalette.Magenta,
                            accentEnd = VibeMintPalette.NeonPink,
                            size = 84.dp
                        )
                    }
                    VibeTrendSparkline(points = previewReport.trendPoints)
                } else {
                    VibeRadarChart(metrics = previewReport.radarMetrics)
                }
            }
        }

        if (nextPrompt != null) {
            Button(
                onClick = { onTriggerPromptNow(nextPrompt) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = chapter.accentEnd,
                    contentColor = VibeMintPalette.CrispWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("vibemint3_respond_now_btn")
            ) {
                Text("Responder ahora · ${nextPrompt.categoryTag}", fontWeight = FontWeight.Bold)
            }
        } else if (chapter == VibeMintChapter.PERSONALIZATION) {
            OutlinedButton(
                onClick = onJumpToReportNow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("vibemint3_open_final_report_btn")
            ) {
                Text("Abrir Informe Final Personalizado", color = VibeMintPalette.CrispWhite, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AudioMixerCard(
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(VibeMintPalette.GlassDark.copy(alpha = 0.94f))
            .border(1.dp, VibeMintPalette.ElectricBlue.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            .padding(14.dp)
            .testTag("vibemint3_audio_mixer_panel")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.label,
                    color = VibeMintPalette.CrispWhite,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = preset.styleSubtitle,
                    color = VibeMintPalette.MutedIce,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            IconButton(onClick = onToggleMute) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = if (isMuted) "Activar audio ambiental" else "Silenciar audio ambiental",
                    tint = if (isMuted) VibeMintPalette.NeonPink else VibeMintPalette.CrispWhite
                )
            }
            IconButton(onClick = onToggleVoice) {
                Icon(
                    imageVector = if (voiceEnabled) Icons.Rounded.RecordVoiceOver else Icons.Rounded.VoiceOverOff,
                    contentDescription = if (voiceEnabled) "Desactivar narración por voz" else "Activar narración por voz",
                    tint = if (voiceEnabled) VibeMintPalette.ElectricBlue else VibeMintPalette.MutedIce
                )
            }
        }
        Text(
            text = "Volumen ambiental: ${(volume * 100).toInt()}%",
            color = VibeMintPalette.MutedIce,
            style = MaterialTheme.typography.labelSmall
        )
        Slider(
            value = volume,
            onValueChange = onVolumeChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = VibeMintPalette.NeonPink,
                activeTrackColor = VibeMintPalette.ElectricBlue
            )
        )
        Text(
            text = "Intensidad armónica: ${(intensity * 100).toInt()}%",
            color = VibeMintPalette.MutedIce,
            style = MaterialTheme.typography.labelSmall
        )
        Slider(
            value = intensity,
            onValueChange = onIntensityChange,
            valueRange = 0.2f..1f,
            colors = SliderDefaults.colors(
                thumbColor = VibeMintPalette.Magenta,
                activeTrackColor = VibeMintPalette.VibrantPurple
            )
        )
    }
}

private fun formatMmSs(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

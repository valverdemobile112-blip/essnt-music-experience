package com.example.vibemint

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import kotlin.math.roundToInt

@Composable
fun VibeMintPromptCard(
    spec: PromptSpec,
    existingResponse: PromptResponse?,
    activeStimulusId: PerceptualStimulusId?,
    onPlayStimulus: (PerceptualStimulusId) -> Unit,
    onSubmitResponse: (PromptResponse) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIds = remember(spec.id) {
        mutableStateListOf<String>().apply {
            existingResponse?.selectedOptionIds?.let { addAll(it) }
        }
    }
    var ratingValue by remember(spec.id) {
        mutableIntStateOf(existingResponse?.ratingValue ?: 0)
    }
    val tapTimestampsMs = remember(spec.id) { mutableStateListOf<Long>() }
    var measuredBpm by remember(spec.id) {
        mutableStateOf(existingResponse?.tappedBpm)
    }
    var playedStimulus by remember(spec.id) {
        mutableStateOf(existingResponse != null)
    }

    val isStimulusPlaying = spec.stimulusId != null && activeStimulusId == spec.stimulusId

    val canSubmit = when (spec.type) {
        VibeMintPromptType.SINGLE_CHOICE,
        VibeMintPromptType.PAIRWISE_COMPARISON -> selectedIds.size == 1
        VibeMintPromptType.MULTI_SELECT,
        VibeMintPromptType.GENRE_SELECTION -> selectedIds.size in spec.minSelections..spec.maxSelections
        VibeMintPromptType.RATING_SCALE -> ratingValue in 1..5
        VibeMintPromptType.PERCEPTUAL_AUDIO_TEST -> selectedIds.size == 1
        VibeMintPromptType.RHYTHMIC_CHALLENGE -> measuredBpm != null
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(VibeMintPalette.GlassDark.copy(alpha = 0.96f))
            .border(1.1.dp, VibeMintPalette.Magenta.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
            .testTag("vibemint3_prompt_card_${spec.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = spec.categoryTag.uppercase(),
                color = VibeMintPalette.NeonPink,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
            )
            Text(
                text = "PAUSA INTERACTIVA",
                color = VibeMintPalette.ElectricBlue,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            )
        }

        Text(
            text = spec.title,
            color = VibeMintPalette.CrispWhite,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        )
        Text(
            text = spec.subtitle,
            color = VibeMintPalette.MutedIce,
            style = MaterialTheme.typography.bodySmall
        )

        spec.adaptiveReason?.let { reason ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(VibeMintPalette.IntenseViolet.copy(alpha = 0.25f))
                    .border(0.8.dp, VibeMintPalette.VibrantPurple.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VibeMintPalette.Magenta, modifier = Modifier.size(16.dp))
                Text(
                    text = reason,
                    color = VibeMintPalette.CrispWhite,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        // Perceptual / Reference audio button when stimulus exists
        spec.stimulusId?.let { stim ->
            Button(
                onClick = {
                    playedStimulus = true
                    onPlayStimulus(stim)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isStimulusPlaying) VibeMintPalette.NeonPink else VibeMintPalette.ElectricBlue,
                    contentColor = VibeMintPalette.CrispWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("vibemint3_play_stimulus_btn")
            ) {
                Icon(
                    imageVector = if (isStimulusPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isStimulusPlaying) "Reproduciendo: ${stim.label}..." else "Escuchar estímulo (${stim.label})",
                    maxLines = 1
                )
            }
        }

        when (spec.type) {
            VibeMintPromptType.RATING_SCALE -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    (1..5).forEach { score ->
                        val active = ratingValue == score
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (active) VibeMintPalette.BrandGradient
                                    else Brush.horizontalGradient(listOf(VibeMintPalette.GlassElevated, VibeMintPalette.GlassElevated))
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (active) Color.Transparent else VibeMintPalette.SubtleBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { ratingValue = score }
                                .testTag("vibemint3_rating_$score")
                        ) {
                            Text(
                                text = "$score",
                                color = VibeMintPalette.CrispWhite,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(spec.ratingLowLabel, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall)
                    Text(spec.ratingHighLabel, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall)
                }
            }

            VibeMintPromptType.RHYTHMIC_CHALLENGE -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        VibeMintPalette.ElectricBlue.copy(alpha = 0.28f),
                                        VibeMintPalette.NeonPink.copy(alpha = 0.28f)
                                    )
                                )
                            )
                            .border(1.2.dp, VibeMintPalette.ElectricBlue, RoundedCornerShape(18.dp))
                            .clickable {
                                val now = System.currentTimeMillis()
                                if (tapTimestampsMs.isNotEmpty() && now - tapTimestampsMs.last() > 2600L) {
                                    tapTimestampsMs.clear()
                                }
                                tapTimestampsMs.add(now)
                                if (tapTimestampsMs.size >= 4) {
                                    val intervals = (1 until tapTimestampsMs.size).map {
                                        (tapTimestampsMs[it] - tapTimestampsMs[it - 1]).coerceIn(220L, 1800L)
                                    }
                                    val avgMs = intervals.average()
                                    if (avgMs > 0.0) {
                                        measuredBpm = (60_000.0 / avgMs).toFloat().coerceIn(45f, 200f)
                                    }
                                }
                            }
                            .testTag("vibemint3_rhythm_tap_pad")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = VibeMintPalette.CrispWhite)
                                Text(
                                    text = if (tapTimestampsMs.size < 4) {
                                        "TOCA AL RITMO (${tapTimestampsMs.size}/4 mínimo)"
                                    } else {
                                        "Pulso medido: ${measuredBpm?.roundToInt() ?: 0} BPM (${tapTimestampsMs.size} toques)"
                                    },
                                    color = VibeMintPalette.CrispWhite,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            if (measuredBpm != null) {
                                val syncPct = VibeMintEngine.computeRhythmAccuracyPct(measuredBpm, 100f)
                                Text(
                                    text = "Precisión frente a 100 BPM: $syncPct%",
                                    color = VibeMintPalette.Magenta,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                    if (tapTimestampsMs.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                tapTimestampsMs.clear()
                                measuredBpm = null
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Reiniciar toques", color = VibeMintPalette.MutedIce)
                        }
                    }
                }
            }

            else -> {
                val multi = spec.type == VibeMintPromptType.MULTI_SELECT || spec.type == VibeMintPromptType.GENRE_SELECTION
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    spec.options.forEach { option ->
                        val chosen = option.id in selectedIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (chosen) VibeMintPalette.IntenseViolet.copy(alpha = 0.42f)
                                    else VibeMintPalette.GlassElevated.copy(alpha = 0.85f)
                                )
                                .border(
                                    width = if (chosen) 1.4.dp else 0.7.dp,
                                    color = if (chosen) VibeMintPalette.NeonPink else VibeMintPalette.SubtleBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    if (!multi) {
                                        selectedIds.clear()
                                        selectedIds.add(option.id)
                                    } else {
                                        if (chosen) selectedIds.remove(option.id)
                                        else if (selectedIds.size < spec.maxSelections) selectedIds.add(option.id)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("vibemint3_option_${option.id}")
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = option.label,
                                        color = VibeMintPalette.CrispWhite,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    if (option.tag.isNotBlank()) {
                                        Text(
                                            text = "· ${option.tag}",
                                            color = VibeMintPalette.ElectricBlue,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                if (option.detail.isNotBlank()) {
                                    Text(
                                        text = option.detail,
                                        color = VibeMintPalette.MutedIce,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            if (chosen) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Seleccionado",
                                    tint = VibeMintPalette.NeonPink,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .border(1.4.dp, VibeMintPalette.MutedIce.copy(alpha = 0.5f), CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (spec.type == VibeMintPromptType.PERCEPTUAL_AUDIO_TEST && !playedStimulus) {
            Text(
                text = "Sugerencia: pulsa 'Escuchar estímulo' arriba para comparar los pasajes reales antes de responder.",
                color = VibeMintPalette.ElectricBlue,
                style = MaterialTheme.typography.labelSmall
            )
        }

        Button(
            onClick = {
                val isCorrect = if (spec.correctOptionId != null) {
                    selectedIds.firstOrNull() == spec.correctOptionId
                } else null
                onSubmitResponse(
                    PromptResponse(
                        promptId = spec.id,
                        chapterIndex = spec.chapterIndex,
                        type = spec.type,
                        selectedOptionIds = selectedIds.toList(),
                        ratingValue = if (spec.type == VibeMintPromptType.RATING_SCALE) ratingValue else null,
                        tappedBpm = measuredBpm,
                        targetBpm = if (spec.type == VibeMintPromptType.RHYTHMIC_CHALLENGE) 100f else null,
                        isPerceptualCorrect = isCorrect,
                        answeredAtMs = System.currentTimeMillis()
                    )
                )
            },
            enabled = canSubmit,
            colors = ButtonDefaults.buttonColors(
                containerColor = VibeMintPalette.NeonPink,
                contentColor = VibeMintPalette.CrispWhite,
                disabledContainerColor = Color.White.copy(alpha = 0.14f),
                disabledContentColor = Color.White.copy(alpha = 0.45f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("vibemint3_submit_prompt_btn")
        ) {
            Text(
                text = if (canSubmit) "Registrar respuesta y continuar" else "Completa tu respuesta para continuar",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

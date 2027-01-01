package com.example.vibeflame

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import java.util.Locale

private val SpotifyGreen = Color(0xFF1DB954)
private val DeepBlack = Color(0xFF000000)
private val GlassWhite = Color(0xFFFFFFFF)

/**
 * Full VIBE FLAME screen — Spotify-palette (#1DB954 / #000000 / #FFFFFF) smooth luminous ambient
 * gradients with Liquid Glass cards, 12 unique 3D animated flames, progress, calendar, recoveries,
 * history, and level evolution celebration overlay.
 */
@Composable
fun VibeFlameScreen(
    flameState: VibeFlameState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onRecoverStreak: () -> Unit,
    onAcknowledgeEvolution: () -> Unit
) {
    BackHandler { onBack() }

    val todayKey = remember(flameState.lastActiveDate) {
        VibeFlameEngine.formatDateKey(System.currentTimeMillis())
    }
    val todaySec = flameState.secondsFor(todayKey)
    val todayDone = flameState.isTodayCompleted(todayKey)
    val level = flameState.currentLevel
    val nextLevel = flameState.nextLevel

    var showRecoveryDialog by remember { mutableStateOf(false) }
    var inspectedLevel by remember { mutableStateOf<VibeFlameLevel?>(null) }
    var monthOffset by remember { mutableIntStateOf(0) }

    val animatedProgress by animateFloatAsState(
        targetValue = flameState.levelProgress,
        animationSpec = tween(durationMillis = 700),
        label = "flame_level_progress"
    )
    val todayProgress by animateFloatAsState(
        targetValue = if (todayDone) 1f else (todaySec.toFloat() / VibeFlameEngine.REQUIRED_DAILY_SECONDS.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450),
        label = "flame_today_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBlack)
            .testTag("vibe_flame_screen")
    ) {
        // Luminous smooth ambient gradient inspired by Spotify palette (#1DB954 / #000000 / #FFFFFF)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to SpotifyGreen.copy(alpha = 0.24f),
                            0.28f to Color(0xFF0A2414),
                            0.62f to Color(0xFF040806),
                            1.0f to DeepBlack
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            GlassWhite.copy(alpha = 0.14f),
                            SpotifyGreen.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        radius = 780f
                    )
                )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding + 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(top = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(GlassWhite.copy(alpha = 0.12f))
                                .border(0.8.dp, GlassWhite.copy(alpha = 0.24f), CircleShape)
                                .clickable(onClick = onBack)
                                .testTag("vibe_flame_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Volver",
                                tint = GlassWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "VIBE FLAME",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = GlassWhite
                            )
                            Text(
                                text = "Mantén tu racha, sigue escuchando",
                                style = MaterialTheme.typography.bodySmall,
                                color = GlassWhite.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        // Glossy Level Pill Badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            GlassWhite.copy(alpha = 0.20f),
                                            level.primaryColor.copy(alpha = 0.26f)
                                        )
                                    )
                                )
                                .border(1.dp, GlassWhite.copy(alpha = 0.32f), CircleShape)
                                .clickable { inspectedLevel = level }
                                .padding(horizontal = 12.dp)
                                .testTag("vibe_flame_level_pill")
                        ) {
                            VibeFlame3DIcon(
                                level = level,
                                size = 28.dp,
                                unlocked = true,
                                contentDescription = null
                            )
                            Text(
                                text = "Nivel ${level.number}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = GlassWhite
                            )
                        }
                    }
                }
            }

            // Hero Progress Card (inspired by glossy 3D flame card reference)
            item {
                LiquidGlassCard(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    glowTint = level.primaryColor
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(116.dp)
                        ) {
                            VibeFlame3DIcon(
                                level = level,
                                size = 112.dp,
                                unlocked = flameState.currentStreak > 0,
                                contentDescription = "Tu llama actual ${level.displayName}"
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "TU RACHA ACTUAL",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.4.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = SpotifyGreen
                            )
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${flameState.currentStreak}",
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = GlassWhite
                                )
                                Text(
                                    text = if (flameState.currentStreak == 1) "día" else "días",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = GlassWhite.copy(alpha = 0.78f),
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(level.primaryColor)
                                )
                                Text(
                                    text = "${level.displayName} · ${level.rangeLabel}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = level.accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Level evolution progress bar
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (nextLevel != null) "Próximo nivel: ${nextLevel.displayName}" else "Nivel máximo alcanzado",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = GlassWhite
                        )
                        Text(
                            text = if (nextLevel != null) "Faltan ${flameState.daysToNextLevel} ${if (flameState.daysToNextLevel == 1) "día" else "días"}" else "LEGENDARIA",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = GlassWhite.copy(alpha = 0.76f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(GlassWhite.copy(alpha = 0.14f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress.coerceIn(0.04f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            SpotifyGreen,
                                            level.primaryColor,
                                            nextLevel?.primaryColor ?: Color(0xFFFFD700)
                                        )
                                    )
                                )
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Today's real playback counter (X:XX / 5:00) + Recoveries X/5
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Today panel
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(GlassWhite.copy(alpha = 0.08f))
                                .border(0.7.dp, GlassWhite.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                                .padding(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Hoy",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = GlassWhite.copy(alpha = 0.72f)
                                )
                                if (todayDone) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Día completado",
                                        tint = SpotifyGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${VibeFlameEngine.formatMmSs(todaySec)} / 5:00",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (todayDone) SpotifyGreen else GlassWhite
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(GlassWhite.copy(alpha = 0.14f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(todayProgress.coerceIn(0.03f, 1f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(if (todayDone) SpotifyGreen else level.primaryColor)
                                )
                            }
                        }

                        // Recoveries panel
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(GlassWhite.copy(alpha = 0.08f))
                                .border(
                                    0.7.dp,
                                    if (flameState.canRecoverStreak) SpotifyGreen.copy(alpha = 0.6f) else GlassWhite.copy(alpha = 0.16f),
                                    RoundedCornerShape(18.dp)
                                )
                                .clickable(enabled = flameState.canRecoverStreak) { showRecoveryDialog = true }
                                .padding(12.dp)
                                .testTag("vibe_flame_recoveries_box")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Recuperaciones",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = GlassWhite.copy(alpha = 0.72f),
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = null,
                                    tint = if (flameState.canRecoverStreak) SpotifyGreen else GlassWhite.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "${flameState.recoveriesAvailable} / ${VibeFlameEngine.MAX_RECOVERIES}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = GlassWhite
                            )
                            Text(
                                text = if (flameState.canRecoverStreak) "Toca para recuperar" else "Cada 14 días +1",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (flameState.canRecoverStreak) SpotifyGreen else GlassWhite.copy(alpha = 0.56f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (flameState.canRecoverStreak) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { showRecoveryDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("vibe_flame_recover_button")
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Recuperar racha de ${flameState.lostStreakSnapshot} días",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // Horizontal 12-level showcase carousel (glossy cards matching visual reference)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Whatshot, contentDescription = null, tint = SpotifyGreen, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Galería de 12 niveles",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = GlassWhite
                            )
                        }
                        Text(
                            text = "${flameState.highestLevelReached}/12",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = SpotifyGreen
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(VibeFlameLevel.entries, key = { it.number }) { lvl ->
                            val unlocked = lvl.number <= flameState.highestLevelReached
                            val isCurrent = lvl.number == level.number && flameState.currentStreak > 0
                            FlameLevelGalleryCard(
                                level = lvl,
                                unlocked = unlocked,
                                isCurrent = isCurrent,
                                onClick = { inspectedLevel = lvl },
                                modifier = Modifier
                                    .width(128.dp)
                                    .testTag("vibe_flame_level_card_${lvl.number}")
                            )
                        }
                    }
                }
            }

            // Full 12-level compact grid overview (3 columns x 4 rows)
            item {
                LiquidGlassCard(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    glowTint = SpotifyGreen
                ) {
                    Text(
                        text = "Evolución completa",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = GlassWhite
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    VibeFlameLevel.entries.chunked(3).forEachIndexed { rowIdx, rowLevels ->
                        if (rowIdx > 0) Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowLevels.forEach { lvl ->
                                val unlocked = lvl.number <= flameState.highestLevelReached
                                val isCurrent = lvl.number == level.number && flameState.currentStreak > 0
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            if (isCurrent) lvl.primaryColor.copy(alpha = 0.22f)
                                            else GlassWhite.copy(alpha = if (unlocked) 0.10f else 0.04f)
                                        )
                                        .border(
                                            width = if (isCurrent) 1.2.dp else 0.6.dp,
                                            color = if (isCurrent) lvl.primaryColor else GlassWhite.copy(alpha = if (unlocked) 0.22f else 0.10f),
                                            shape = RoundedCornerShape(18.dp)
                                        )
                                        .clickable { inspectedLevel = lvl }
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Box(contentAlignment = Alignment.TopEnd) {
                                        VibeFlame3DIcon(
                                            level = lvl,
                                            size = 48.dp,
                                            unlocked = unlocked,
                                            animated = isCurrent,
                                            contentDescription = "${lvl.displayName} ${lvl.rangeLabel}"
                                        )
                                        if (!unlocked) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "Bloqueado",
                                                tint = GlassWhite.copy(alpha = 0.65f),
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .padding(top = 2.dp, end = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = lvl.displayName,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        color = if (unlocked) GlassWhite else GlassWhite.copy(alpha = 0.55f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = lvl.rangeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = if (unlocked) lvl.accentColor.copy(alpha = 0.85f) else GlassWhite.copy(alpha = 0.38f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Monthly Streak Calendar
            item {
                LiquidGlassCard(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    glowTint = SpotifyGreen
                ) {
                    val cal = remember(monthOffset) {
                        Calendar.getInstance().apply {
                            set(Calendar.DAY_OF_MONTH, 1)
                            add(Calendar.MONTH, monthOffset)
                        }
                    }
                    val monthName = remember(monthOffset) {
                        cal.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.forLanguageTag("es-ES"))
                            ?.replaceFirstChar { it.uppercase() }
                            .orEmpty() + " ${cal.get(Calendar.YEAR)}"
                    }
                    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    val firstDayOffset = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
                    val year = cal.get(Calendar.YEAR)
                    val month = cal.get(Calendar.MONTH) + 1

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = SpotifyGreen, modifier = Modifier.size(20.dp))
                            Text(
                                text = monthName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = GlassWhite
                            )
                        }
                        Row {
                            IconButton(onClick = { monthOffset-- }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Mes anterior", tint = GlassWhite)
                            }
                            IconButton(
                                onClick = { if (monthOffset < 0) monthOffset++ },
                                enabled = monthOffset < 0
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Mes siguiente",
                                    tint = if (monthOffset < 0) GlassWhite else GlassWhite.copy(alpha = 0.25f)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("L", "M", "X", "J", "V", "S", "D").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = GlassWhite.copy(alpha = 0.55f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val totalCells = firstDayOffset + daysInMonth
                    val rows = (totalCells + 6) / 7
                    for (r in 0 until rows) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            for (c in 0 until 7) {
                                val dayNum = r * 7 + c - firstDayOffset + 1
                                if (dayNum in 1..daysInMonth) {
                                    val key = String.format(Locale.US, "%04d-%02d-%02d", year, month, dayNum)
                                    val status = when {
                                        flameState.dayStatuses[key] != null -> flameState.dayStatuses[key]!!
                                        key > todayKey -> DayStatus.FUTURE
                                        key == todayKey -> DayStatus.PENDING
                                        else -> DayStatus.FUTURE
                                    }
                                    val bg = when (status) {
                                        DayStatus.COMPLETED -> SpotifyGreen.copy(alpha = 0.38f)
                                        DayStatus.RECOVERED -> Color(0xFF00E5FF).copy(alpha = 0.30f)
                                        DayStatus.MISSED -> Color(0xFFFF1744).copy(alpha = 0.28f)
                                        DayStatus.PENDING -> GlassWhite.copy(alpha = 0.16f)
                                        DayStatus.FUTURE -> Color.Transparent
                                    }
                                    val borderColor = when {
                                        key == todayKey -> GlassWhite
                                        status == DayStatus.COMPLETED -> SpotifyGreen.copy(alpha = 0.7f)
                                        status == DayStatus.RECOVERED -> Color(0xFF00E5FF).copy(alpha = 0.7f)
                                        status == DayStatus.MISSED -> Color(0xFFFF1744).copy(alpha = 0.6f)
                                        else -> GlassWhite.copy(alpha = 0.08f)
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bg)
                                            .border(if (key == todayKey) 1.4.dp else 0.6.dp, borderColor, RoundedCornerShape(10.dp))
                                    ) {
                                        Text(
                                            text = "$dayNum",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (key == todayKey || status == DayStatus.COMPLETED) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (status == DayStatus.FUTURE) GlassWhite.copy(alpha = 0.35f) else GlassWhite
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    // Calendar legend
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CalendarLegendDot(color = SpotifyGreen, label = "Cumplido")
                        CalendarLegendDot(color = GlassWhite.copy(alpha = 0.55f), label = "Pendiente")
                        CalendarLegendDot(color = Color(0xFFFF1744), label = "Perdido")
                        CalendarLegendDot(color = Color(0xFF00E5FF), label = "Recuperado")
                    }
                }
            }

            // History Card
            item {
                LiquidGlassCard(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    glowTint = level.secondaryColor
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = SpotifyGreen, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Historial de racha",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = GlassWhite
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        HistoryStatBox("Mejor racha", "${flameState.bestStreak} días", Modifier.weight(1f))
                        HistoryStatBox("Nivel máx.", "Nv. ${flameState.highestLevelReached}", Modifier.weight(1f))
                        HistoryStatBox("Usadas", "${flameState.recoveriesUsed}", Modifier.weight(1f))
                    }
                    if (flameState.evolutionHistory.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        flameState.evolutionHistory.take(8).forEach { ev ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GlassWhite.copy(alpha = 0.06f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = when (ev.type) {
                                        "RECOVERY" -> Icons.Rounded.Restore
                                        "LEVEL_UP" -> Icons.Rounded.AutoAwesome
                                        else -> Icons.Rounded.Whatshot
                                    },
                                    contentDescription = null,
                                    tint = if (ev.type == "RECOVERY") Color(0xFF00E5FF) else SpotifyGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when (ev.type) {
                                            "RECOVERY" -> "Racha recuperada (${ev.streakDays} días)"
                                            "LEVEL_UP" -> "Evolución a ${ev.levelName}"
                                            else -> "Inicio de racha · Día 1"
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = GlassWhite
                                    )
                                    Text(
                                        text = "${ev.dateKey} · Nivel ${ev.levelNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GlassWhite.copy(alpha = 0.56f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Non-blocking Evolution Celebration Overlay when user reaches a new flame level
        AnimatedVisibility(
            visible = flameState.hasPendingEvolution,
            enter = fadeIn(tween(350)) + scaleIn(initialScale = 0.86f),
            exit = fadeOut(tween(250)) + scaleOut(targetScale = 0.92f),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(DeepBlack.copy(alpha = 0.78f))
                    .clickable { onAcknowledgeEvolution() }
                    .padding(24.dp)
            ) {
                LiquidGlassCard(
                    glowTint = level.primaryColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "¡EVOLUCIÓN DESBLOQUEADA!",
                            style = MaterialTheme.typography.labelMedium.copy(
                                letterSpacing = 1.6.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = SpotifyGreen
                        )
                        VibeFlame3DIcon(
                            level = level,
                            size = 152.dp,
                            unlocked = true,
                            contentDescription = "Evolución a ${level.displayName}"
                        )
                        Text(
                            text = "Nivel ${level.number} · ${level.displayName}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = GlassWhite
                        )
                        Text(
                            text = level.tagline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = GlassWhite.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onAcknowledgeEvolution,
                            colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 12.dp)
                                .testTag("vibe_flame_evolution_ok")
                        ) {
                            Text("Seguir escuchando", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Recovery confirmation dialog
    if (showRecoveryDialog) {
        AlertDialog(
            onDismissRequest = { showRecoveryDialog = false },
            containerColor = Color(0xFF101612),
            titleContentColor = GlassWhite,
            textContentColor = GlassWhite.copy(alpha = 0.82f),
            title = { Text("¿Recuperar tu racha?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Usarás 1 recuperación (${flameState.recoveriesAvailable}/${VibeFlameEngine.MAX_RECOVERIES} disponibles) para conservar tu racha de ${flameState.lostStreakSnapshot} días y mantener tu progreso en ${VibeFlameLevel.forDays(flameState.lostStreakSnapshot).displayName}."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRecoveryDialog = false
                        onRecoverStreak()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
                    modifier = Modifier.testTag("vibe_flame_confirm_recovery")
                ) {
                    Text("Recuperar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRecoveryDialog = false }) {
                    Text("Cancelar", color = GlassWhite.copy(alpha = 0.72f))
                }
            }
        )
    }

    // Level detail dialog
    inspectedLevel?.let { lvl ->
        val unlocked = lvl.number <= flameState.highestLevelReached
        AlertDialog(
            onDismissRequest = { inspectedLevel = null },
            containerColor = Color(0xFF0E1410),
            titleContentColor = GlassWhite,
            textContentColor = GlassWhite.copy(alpha = 0.82f),
            title = {
                Text("Nivel ${lvl.number} · ${lvl.displayName}", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VibeFlame3DIcon(level = lvl, size = 128.dp, unlocked = unlocked)
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(lvl.primaryColor.copy(alpha = 0.22f))
                            .border(0.8.dp, lvl.primaryColor.copy(alpha = 0.65f), CircleShape)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${lvl.rangeLabel} · ${if (unlocked) "Desbloqueado" else "Bloqueado"}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = GlassWhite
                        )
                    }
                    Text(
                        text = lvl.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedLevel = null }) {
                    Text("Cerrar", color = SpotifyGreen, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    glowTint: Color = SpotifyGreen,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        GlassWhite.copy(alpha = 0.14f),
                        glowTint.copy(alpha = 0.10f),
                        Color(0xFF0A0F0C).copy(alpha = 0.86f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        GlassWhite.copy(alpha = 0.34f),
                        glowTint.copy(alpha = 0.28f),
                        GlassWhite.copy(alpha = 0.08f)
                    )
                ),
                shape = RoundedCornerShape(28.dp)
            )
            .padding(20.dp),
        content = content
    )
}

@Composable
private fun FlameLevelGalleryCard(
    level: VibeFlameLevel,
    unlocked: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        (if (unlocked) level.primaryColor else GlassWhite).copy(alpha = if (isCurrent) 0.28f else 0.14f),
                        GlassWhite.copy(alpha = if (unlocked) 0.08f else 0.03f),
                        Color(0xFF090D0B).copy(alpha = 0.88f)
                    )
                )
            )
            .border(
                width = if (isCurrent) 1.5.dp else 0.8.dp,
                color = if (isCurrent) level.primaryColor else GlassWhite.copy(alpha = if (unlocked) 0.24f else 0.10f),
                shape = RoundedCornerShape(24.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 14.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd, modifier = Modifier.fillMaxWidth()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                VibeFlame3DIcon(
                    level = level,
                    size = 76.dp,
                    unlocked = unlocked,
                    animated = unlocked,
                    contentDescription = "Nivel ${level.number} ${level.displayName}"
                )
            }
            if (!unlocked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Bloqueado",
                    tint = GlassWhite.copy(alpha = 0.65f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Text(
            text = "Nivel ${level.number}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = GlassWhite
        )
        Text(
            text = level.displayName,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp
            ),
            color = if (unlocked) level.accentColor else GlassWhite.copy(alpha = 0.55f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(GlassWhite.copy(alpha = if (unlocked) 0.14f else 0.06f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = level.rangeLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                color = if (unlocked) GlassWhite else GlassWhite.copy(alpha = 0.45f)
            )
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = GlassWhite.copy(alpha = 0.72f)
        )
    }
}

@Composable
private fun HistoryStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GlassWhite.copy(alpha = 0.08f))
            .border(0.6.dp, GlassWhite.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = GlassWhite,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GlassWhite.copy(alpha = 0.62f),
            maxLines = 1
        )
    }
}

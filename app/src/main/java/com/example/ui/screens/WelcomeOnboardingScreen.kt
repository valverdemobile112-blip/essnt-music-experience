package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AvatarConfig
import com.example.data.Catalog
import com.example.data.EssntStore
import com.example.data.EssntUiState
import com.example.data.GoogleAuthHelper
import com.example.data.GoogleSignInOutcome
import com.example.data.YouTubeApi
import com.example.ui.components.AvatarStudioEditor
import com.example.ui.components.EssntLogo
import com.example.ui.components.UserAvatarView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SUGGESTED_SINGERS = listOf(
    "Quevedo",
    "Bad Bunny",
    "Feid",
    "KAROL G",
    "ROSALÍA",
    "Bizarrap",
    "Mora",
    "Myke Towers",
    "Duki",
    "Emilia",
    "The Weeknd",
    "Taylor Swift",
    "Rauw Alejandro",
    "Peso Pluma"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeOnboardingScreen(
    state: EssntUiState,
    store: EssntStore
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var step by remember { mutableIntStateOf(0) }
    var firstName by remember(state.userFirstName) { mutableStateOf(state.userFirstName) }
    var lastName by remember(state.userLastName) { mutableStateOf(state.userLastName) }
    var selectedGenres by remember(state.favoriteGenres) { mutableStateOf(state.favoriteGenres) }
    var selectedArtists by remember(state.favoriteArtists) { mutableStateOf(state.favoriteArtists) }
    var avatar by remember(state.userAvatar) { mutableStateOf(state.userAvatar) }

    var artistQuery by remember { mutableStateOf("") }
    var artistSearching by remember { mutableStateOf(false) }
    var artistResults by remember { mutableStateOf<List<String>>(emptyList()) }

    var googleLoading by remember { mutableStateOf(false) }
    var authFeedback by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = step > 0) {
        step = (step - 1).coerceAtLeast(0)
    }

    // Live debounced singer search via YouTubeApi
    LaunchedEffect(artistQuery) {
        val clean = artistQuery.trim()
        if (clean.length < 2) {
            artistResults = emptyList()
            artistSearching = false
            return@LaunchedEffect
        }
        artistSearching = true
        delay(320)
        val foundArtists = mutableListOf<String>()
        YouTubeApi.searchOfficialAudio(clean, maxResults = 8).onSuccess { tracks ->
            tracks.forEach { t ->
                val (parsedArtist, _) = YouTubeApi.extractArtistAndTitle(t.title, t.channelTitle)
                val cleanChannel = t.channelTitle
                    .replace(" - Topic", "", ignoreCase = true)
                    .replace("VEVO", "", ignoreCase = true)
                    .replace("Official", "", ignoreCase = true)
                    .trim()
                listOf(parsedArtist, cleanChannel).forEach { candidate ->
                    val norm = candidate.trim()
                    if (norm.length in 2..36 && foundArtists.none { it.equals(norm, ignoreCase = true) }) {
                        foundArtists.add(norm)
                    }
                }
            }
        }
        artistResults = foundArtists.take(10)
        artistSearching = false
    }

    val infiniteTransition = rememberInfiniteTransition(label = "vibrantAura")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(6500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraShift"
    )

    val vibrantPalette = listOf(
        Color(0xFFFF2D55), // Electric Magenta
        Color(0xFF7C3AED), // Deep Violet
        Color(0xFF06B6D4), // Cyan Neon
        Color(0xFFFF6B35)  // Solar Coral
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07070B))
    ) {
        // Animated vibrant background blobs
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        vibrantPalette[0].copy(alpha = 0.48f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.18f + 0.14f * pulse), h * (0.15f + 0.08f * pulse)),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * (0.18f + 0.14f * pulse), h * (0.15f + 0.08f * pulse))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        vibrantPalette[1].copy(alpha = 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.85f - 0.12f * pulse), h * (0.35f + 0.1f * pulse)),
                    radius = w * 0.82f
                ),
                radius = w * 0.82f,
                center = Offset(w * (0.85f - 0.12f * pulse), h * (0.35f + 0.1f * pulse))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        vibrantPalette[2].copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.25f + 0.25f * pulse), h * (0.86f - 0.08f * pulse)),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(w * (0.25f + 0.25f * pulse), h * (0.86f - 0.08f * pulse))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar: back + 6-step vibrant progress bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (step > 0) {
                    IconButton(
                        onClick = { step = (step - 1).coerceAtLeast(0) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Paso anterior",
                            tint = Color.White
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Spacer(modifier = Modifier.width(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    repeat(6) { idx ->
                        val active = idx <= step
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) {
                                        Brush.horizontalGradient(listOf(Color(0xFFFF2D55), Color(0xFF06B6D4)))
                                    } else {
                                        Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.16f)))
                                    }
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "${step + 1}/6",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState >= initialState
                    (slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(240))) togetherWith
                        (slideOutHorizontally(tween(220)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(180)))
                },
                label = "onboardingStepTransition",
                modifier = Modifier.weight(1f)
            ) { currentStep ->
                when (currentStep) {
                    // PANTALLA 1: Bienvenido a ESSNT con colores vibrantes
                    0 -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 20.dp)
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                // Animated pulsing halo + equalizer bars flanking the logo
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.padding(top = 6.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        listOf(0.45f, 0.85f, 0.6f, 1f).forEachIndexed { i, base ->
                                            val frac = ((base + (pulse - 0.5f) * (if (i % 2 == 0) 0.5f else -0.5f))).coerceIn(0.22f, 1f)
                                            Box(
                                                modifier = Modifier
                                                    .width(4.dp)
                                                    .height((14 + frac * 34).dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.verticalGradient(listOf(Color(0xFFFF2D55), Color(0xFF7C3AED)))
                                                    )
                                            )
                                        }
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(116.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    listOf(
                                                        Color(0xFFFF2D55).copy(alpha = 0.28f + 0.14f * pulse),
                                                        Color(0xFF7C3AED).copy(alpha = 0.16f),
                                                        Color.Transparent
                                                    )
                                                )
                                            )
                                            .border(
                                                width = 1.2.dp,
                                                brush = Brush.linearGradient(
                                                    listOf(
                                                        Color.White.copy(alpha = 0.48f),
                                                        Color(0xFF06B6D4).copy(alpha = 0.40f),
                                                        Color(0xFFFF2D55).copy(alpha = 0.45f)
                                                    )
                                                ),
                                                shape = CircleShape
                                            )
                                    ) {
                                        EssntLogo(
                                            size = 76.dp,
                                            color = Color.White
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        listOf(1f, 0.55f, 0.88f, 0.42f).forEachIndexed { i, base ->
                                            val frac = ((base + (pulse - 0.5f) * (if (i % 2 == 0) -0.5f else 0.5f))).coerceIn(0.22f, 1f)
                                            Box(
                                                modifier = Modifier
                                                    .width(4.dp)
                                                    .height((14 + frac * 34).dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.verticalGradient(listOf(Color(0xFF06B6D4), Color(0xFF7C3AED)))
                                                    )
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "AUDIO DE NUEVA GENERACIÓN",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 1.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }

                                Text(
                                    text = "Bienvenido a\nVIBEATS",
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        lineHeight = 46.sp
                                    ),
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    text = "Sonido de potencia real, transiciones suaves, letras sincronizadas con traducción al instante y tu resumen anual VibeMint.",
                                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                                    color = Color.White.copy(alpha = 0.78f),
                                    textAlign = TextAlign.Center
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                ) {
                                    listOf(
                                        "EXTREME MODE" to Color(0xFFFF2D55),
                                        "Traducción inteligente" to Color(0xFF06B6D4),
                                        "VibeMint anual" to Color(0xFF7C3AED),
                                        "Crossfade dual" to Color(0xFFFF6B35)
                                    ).forEach { (feature, accent) ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(accent.copy(alpha = 0.16f))
                                                .border(0.8.dp, accent.copy(alpha = 0.42f), CircleShape)
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(accent)
                                            )
                                            Text(
                                                text = feature,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                            ) {
                                Button(
                                    onClick = { step = 1 },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = Color(0xFF07070B)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                        .testTag("onboarding_start_button")
                                ) {
                                    Text(
                                        "Comenzar",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                                }

                                OutlinedButton(
                                    onClick = { step = 3 },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("onboarding_skip_to_login")
                                ) {
                                    Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Ya tengo cuenta · Continuar con Google")
                                }
                            }
                        }
                    }

                    // PANTALLA 2: Nos encantaría conocerte — Nombre y Apellido
                    1 -> {
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text(
                                    text = "Nos encantaría conocerte",
                                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                                Text(
                                    text = "Dinos tu nombre y apellido para personalizar tu perfil en VIBEATS.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White.copy(alpha = 0.76f)
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                val fieldColors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color(0xFFFF2D55),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                    focusedLabelColor = Color(0xFFFF85A1),
                                    unfocusedLabelColor = Color.White.copy(alpha = 0.65f),
                                    cursorColor = Color(0xFF06B6D4),
                                    focusedContainerColor = Color.White.copy(alpha = 0.06f),
                                    unfocusedContainerColor = Color.White.copy(alpha = 0.04f)
                                )

                                OutlinedTextField(
                                    value = firstName,
                                    onValueChange = { firstName = it },
                                    label = { Text("Tu nombre") },
                                    placeholder = { Text("Ej. Sofía", color = Color.White.copy(alpha = 0.35f)) },
                                    singleLine = true,
                                    colors = fieldColors,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_first_name_input")
                                )

                                OutlinedTextField(
                                    value = lastName,
                                    onValueChange = { lastName = it },
                                    label = { Text("Tu apellido") },
                                    placeholder = { Text("Ej. Martínez", color = Color.White.copy(alpha = 0.35f)) },
                                    singleLine = true,
                                    colors = fieldColors,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_last_name_input")
                                )

                                val previewName = listOf(firstName.trim(), lastName.trim())
                                    .filter { it.isNotBlank() }
                                    .joinToString(" ")
                                if (previewName.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .border(0.7.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
                                            .padding(14.dp)
                                    ) {
                                        UserAvatarView(
                                            avatar = avatar,
                                            firstName = firstName,
                                            lastName = lastName,
                                            isSignedIn = true,
                                            size = 46.dp
                                        )
                                        Column {
                                            Text(
                                                text = "Hola, $previewName",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                            Text(
                                                text = "Así aparecerá tu nombre en VIBEATS",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.65f)
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    store.setDraftProfileDetails(firstName, lastName)
                                    step = 2
                                },
                                enabled = firstName.isNotBlank(),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF07070B),
                                    disabledContainerColor = Color.White.copy(alpha = 0.22f),
                                    disabledContentColor = Color.White.copy(alpha = 0.50f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 24.dp)
                                    .height(56.dp)
                                    .testTag("onboarding_step2_next")
                            ) {
                                Text("Continuar", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                            }
                        }
                    }

                    // PANTALLA 3A: Seleccionar géneros y buscar cantantes
                    2 -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = "Elige tus gustos musicales",
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Text(
                                text = "Selecciona tus géneros favoritos y busca los cantantes que más escuchas.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.76f)
                            )

                            // Géneros
                            Text(
                                text = "GÉNEROS (${selectedGenres.size})",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Catalog.genres.forEach { genre ->
                                    val isSelected = genre.name in selectedGenres
                                    val parsedColor = runCatching {
                                        Color(android.graphics.Color.parseColor(genre.tintHex))
                                    }.getOrDefault(Color(0xFF7C3AED))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) parsedColor else Color.White.copy(alpha = 0.09f))
                                            .border(
                                                width = 1.dp,
                                                color = if (isSelected) Color.White.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.16f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                selectedGenres = if (isSelected) {
                                                    selectedGenres - genre.name
                                                } else {
                                                    selectedGenres + genre.name
                                                }
                                            }
                                            .padding(horizontal = 16.dp)
                                            .testTag("onboarding_genre_${genre.id}")
                                    ) {
                                        if (isSelected) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                        Text(
                                            text = genre.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Buscador de cantantes
                            Text(
                                text = "CANTANTES FAVORITOS (${selectedArtists.size})",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                color = Color.White.copy(alpha = 0.72f)
                            )

                            OutlinedTextField(
                                value = artistQuery,
                                onValueChange = { artistQuery = it },
                                placeholder = { Text("Buscar cantante (ej. Feid, Shakira, Duki…)", color = Color.White.copy(alpha = 0.45f)) },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.75f)) },
                                trailingIcon = {
                                    if (artistQuery.isNotEmpty()) {
                                        IconButton(onClick = { artistQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda", tint = Color.White.copy(alpha = 0.75f))
                                        }
                                    }
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color(0xFF06B6D4),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                                    focusedContainerColor = Color.White.copy(alpha = 0.08f),
                                    unfocusedContainerColor = Color.White.copy(alpha = 0.05f)
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_artist_search_input")
                            )

                            // Selected artists strip
                            if (selectedArtists.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    selectedArtists.forEach { artist ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.horizontalGradient(listOf(Color(0xFFFF2D55), Color(0xFF7C3AED)))
                                                )
                                                .clickable { selectedArtists = selectedArtists - artist }
                                                .padding(horizontal = 14.dp)
                                        ) {
                                            Text(artist, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                            Icon(Icons.Rounded.Close, contentDescription = "Quitar $artist", tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            // Live search results or curated suggestions
                            if (artistSearching) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    CircularProgressIndicator(color = Color(0xFF06B6D4), strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                    Text("Buscando cantantes…", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.72f))
                                }
                            }

                            val candidatePool = remember(artistQuery, artistResults, selectedArtists) {
                                val clean = artistQuery.trim()
                                val combined = mutableListOf<String>()
                                if (clean.length >= 2) {
                                    combined.add(clean)
                                }
                                artistResults.forEach { if (combined.none { c -> c.equals(it, true) }) combined.add(it) }
                                SUGGESTED_SINGERS
                                    .filter { clean.isBlank() || it.contains(clean, ignoreCase = true) }
                                    .forEach { if (combined.none { c -> c.equals(it, true) }) combined.add(it) }
                                combined.filterNot { c -> selectedArtists.any { s -> s.equals(c, ignoreCase = true) } }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                candidatePool.take(14).forEach { singer ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.10f))
                                            .border(0.8.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                            .clickable {
                                                selectedArtists = selectedArtists + singer
                                                if (artistQuery.trim().equals(singer, ignoreCase = true)) {
                                                    artistQuery = ""
                                                }
                                            }
                                            .padding(horizontal = 14.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF06B6D4), modifier = Modifier.size(18.dp))
                                        Text(
                                            text = singer,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    store.setDraftTastes(selectedGenres, selectedArtists)
                                    step = 3
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF07070B)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("onboarding_step3_next")
                            ) {
                                Text("Continuar", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    // PANTALLA 3B: Continuar con Google y selector de cuenta (Recuperación completa vs Empezar de 0)
                    3 -> {
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(
                                            Brush.linearGradient(listOf(Color(0xFF06B6D4), Color(0xFF7C3AED)))
                                        )
                                ) {
                                    Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                                }

                                Text(
                                    text = "Conecta con Google",
                                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )

                                Text(
                                    text = "Si ya tenías cuenta en VIBEATS, recuperaremos tus listas, canciones favoritas e historial automáticamente. Si es tu primera vez, empezarás desde 0.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White.copy(alpha = 0.78f)
                                )

                                // Connected / Recovered / Error card
                                if (state.isSignedInWithGoogle) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(Color(0xFF059669).copy(alpha = 0.24f))
                                            .border(1.dp, Color(0xFF34D399).copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                                            .padding(16.dp)
                                    ) {
                                        Text(
                                            text = if (state.cloudRecoveredExistingProfile) "Cuenta recuperada" else "Cuenta nueva vinculada",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                        Text(
                                            text = state.googleAuthEmail ?: state.displayUserName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.90f)
                                        )
                                        state.cloudRecoverySummary?.let { sum ->
                                            Text(
                                                text = sum,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFA7F3D0)
                                            )
                                        }
                                    }
                                }

                                authFeedback?.let { msg ->
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFFFD166)
                                    )
                                }
                                state.cloudError?.let { err ->
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFFF85A1)
                                    )
                                }
                            }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (googleLoading || state.cloudSyncing) return@Button
                                        authFeedback = null
                                        store.clearCloudError()
                                        googleLoading = true
                                        scope.launch {
                                            when (val res = GoogleAuthHelper.signInInteractive(context)) {
                                                is GoogleSignInOutcome.Success -> {
                                                    googleLoading = false
                                                    store.recoverOrInitializeFromGoogle(
                                                        firebaseUser = res.user,
                                                        draftFirstName = firstName,
                                                        draftLastName = lastName,
                                                        draftGenres = selectedGenres,
                                                        draftArtists = selectedArtists,
                                                        draftAvatar = avatar
                                                    ) { recoveredExisting ->
                                                        if (recoveredExisting) {
                                                            // Sync recovered fields into onboarding draft state
                                                            val latest = store.state.value
                                                            firstName = latest.userFirstName
                                                            lastName = latest.userLastName
                                                            selectedGenres = latest.favoriteGenres
                                                            selectedArtists = latest.favoriteArtists
                                                            avatar = latest.userAvatar
                                                        }
                                                        step = 4
                                                    }
                                                }
                                                GoogleSignInOutcome.Cancelled -> {
                                                    googleLoading = false
                                                    authFeedback = "Cancelaste el selector de cuentas de Google. Inténtalo cuando quieras o continúa sin sesión."
                                                }
                                                is GoogleSignInOutcome.Error -> {
                                                    googleLoading = false
                                                    authFeedback = res.message
                                                }
                                            }
                                        }
                                    },
                                    enabled = !googleLoading && !state.cloudSyncing,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = Color(0xFF07070B)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                        .testTag("onboarding_google_signin_button")
                                ) {
                                    if (googleLoading || state.cloudSyncing) {
                                        CircularProgressIndicator(
                                            color = Color(0xFF07070B),
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = if (state.cloudSyncing) "Sincronizando perfil…" else "Abriendo selector de Google…",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(0xFF4285F4), Color(0xFFEA4335), Color(0xFFFBBC05), Color(0xFF34A853))
                                                    )
                                                )
                                        ) {
                                            Text(
                                                text = "G",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color.White
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = if (state.isSignedInWithGoogle) "Cambiar cuenta de Google" else "Continuar con Google",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }

                                if (state.isSignedInWithGoogle) {
                                    Button(
                                        onClick = { step = 4 },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF7C3AED),
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.fillMaxWidth().height(52.dp)
                                    ) {
                                        Text("Ir a mi avatar", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { step = 4 },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White.copy(alpha = 0.85f)),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("onboarding_continue_guest")
                                    ) {
                                        Text("Continuar sin iniciar sesión")
                                    }
                                }
                            }
                        }
                    }

                    // PANTALLA 4: Hacerte tu avatar
                    4 -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = "Hazte tu avatar",
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Text(
                                text = "Elige colores vibrantes, un estilo único o una foto de tu galería.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.76f)
                            )

                            AvatarStudioEditor(
                                avatar = avatar,
                                firstName = firstName,
                                lastName = lastName,
                                fallbackName = state.displayUserName,
                                onAvatarChange = { updated ->
                                    avatar = updated
                                    store.updateUserAvatar(updated)
                                }
                            )

                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = { step = 5 },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF07070B)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("onboarding_step4_next")
                            ) {
                                Text("Guardar avatar", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    // PANTALLA 5: La bienvenida final
                    else -> {
                        val finalDisplay = listOf(firstName.trim(), lastName.trim())
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                            .ifBlank { state.displayUserName.takeIf { it != "Tu perfil" } ?: "a VIBEATS" }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 20.dp)
                        ) {
                            Spacer(modifier = Modifier.height(10.dp))

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(134.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(Color(0xFFFF2D55), Color(0xFF7C3AED), Color(0xFF06B6D4)))
                                        )
                                ) {
                                    UserAvatarView(
                                        avatar = avatar,
                                        firstName = firstName,
                                        lastName = lastName,
                                        fallbackName = finalDisplay,
                                        isSignedIn = true,
                                        size = 120.dp,
                                        borderWidth = 3.dp,
                                        borderColor = Color.White
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF06B6D4), modifier = Modifier.size(16.dp))
                                    Text(
                                        text = when {
                                            state.cloudRecoveredExistingProfile -> "Perfil recuperado de la nube"
                                            state.isSignedInWithGoogle -> "Cuenta nueva · Empiezas desde 0"
                                            else -> "Sin sesión iniciada · Empiezas desde 0"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                }

                                Text(
                                    text = if (finalDisplay == "a VIBEATS") "¡Todo listo!" else "¡Bienvenido, $finalDisplay!",
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    text = "Tu espacio musical está preparado con tus gustos, avatar y las canciones más recientes.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White.copy(alpha = 0.78f),
                                    textAlign = TextAlign.Center
                                )

                                if (selectedGenres.isNotEmpty() || selectedArtists.isNotEmpty()) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .border(0.7.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
                                            .padding(16.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color(0xFFFF85A1), modifier = Modifier.size(18.dp))
                                            Text(
                                                text = "Tu mezcla inicial",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                        }
                                        val summaryText = buildList {
                                            if (selectedGenres.isNotEmpty()) add("Géneros: ${selectedGenres.take(4).joinToString(", ")}")
                                            if (selectedArtists.isNotEmpty()) add("Cantantes: ${selectedArtists.take(4).joinToString(", ")}")
                                        }.joinToString("\n")
                                        Text(
                                            text = summaryText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.80f)
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    store.completeOnboarding(
                                        firstName = firstName,
                                        lastName = lastName,
                                        genres = selectedGenres,
                                        artists = selectedArtists,
                                        avatar = avatar
                                    )
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF07070B)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 24.dp)
                                    .height(58.dp)
                                    .testTag("onboarding_finish_button")
                            ) {
                                Text("Entrar a VIBEATS", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
    }
}

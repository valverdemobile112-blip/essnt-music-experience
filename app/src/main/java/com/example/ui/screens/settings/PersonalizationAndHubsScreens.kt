package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.SystemDeviceHelper
import com.example.data.EssntUiState
import com.example.data.SettingsArchitecture
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.UserAvatarView
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.LocalEssntVisuals

@Composable
fun AppearanceStudioScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onSetSetting: (String, String, String) -> Unit,
    onSetBool: (String, String, Boolean) -> Unit,
    onOpenGestures: () -> Unit,
    onResetAppearance: () -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val curTheme = state.getSettingString("apariencia", "tema")
    val curAccent = state.getSettingString("apariencia", "acento")
    val curGlass = state.getSettingString("apariencia", "glass")
    val curBlur = state.getSettingString("apariencia", "blur")
    val curCards = state.getSettingString("apariencia", "tarjetas")
    val curAnimSpeed = state.getSettingString("apariencia", "animSpeed").ifBlank { "1.0" }
    val introEnabled = state.getSettingBool("apariencia", "introAnimada")
    val dynamicCover = state.getSettingBool("apariencia", "fondo")
    val showVibeMint = state.getSettingBool("apariencia", "mostrarReplay")
    var showResetDialog by remember { mutableStateOf(false) }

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
                title = "Estudio de Apariencia",
                subtitle = "Vista previa en vivo de tema, acento, Liquid Glass y animaciones",
                badge = "PERSONALIZACIÓN",
                onBack = onBack,
                trailingAction = {
                    ResetActionButton("Restablecer apariencia", onClick = { showResetDialog = true })
                }
            )
        }

        // Live Liquid Glass Preview
        item {
            LiquidGlassSurface(
                shape = RoundedCornerShape(visuals.cardRadius.dp),
                strong = true,
                elevation = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(visuals.accent.copy(alpha = 0.2f))
                            ) {
                                Icon(Icons.Outlined.Palette, contentDescription = null, tint = visuals.accent)
                            }
                            Column {
                                Text("Vista previa Liquid Glass", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = visuals.foreground)
                                Text("Radio ${visuals.cardRadius} dp · Acento ${AccentPreset.fromKey(curAccent).label}", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                            }
                        }
                        Surface(shape = CircleShape, color = visuals.accent) {
                            Text("En vivo", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = visuals.accentForeground, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                    Text(
                        text = "Todos los cambios que hagas debajo se reflejan al instante sobre las tarjetas, bordes y botones de VIBEATS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground
                    )
                }
            }
        }

        // Theme Mode
        item {
            SettingsGroupCard(title = "Tema base") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                    listOf("system" to "Sistema", "dark" to "Oscuro", "light" to "Claro").forEach { (key, label) ->
                        val active = curTheme == key
                        Surface(
                            shape = CircleShape,
                            color = if (active) visuals.foreground else visuals.surfaceElevated,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { onSetSetting("apariencia", "tema", key) }
                                .testTag("theme_chip_$key")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) visuals.background else visuals.foreground)
                            }
                        }
                    }
                }
            }
        }

        // Accent Swatches
        item {
            SettingsGroupCard(title = "Color de acento") {
                LazyRow(contentPadding = PaddingValues(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AccentPreset.entries) { preset ->
                        val active = preset.key == curAccent
                        val swatchColor = if (visuals.isDark) preset.dark else preset.light
                        Surface(
                            shape = CircleShape,
                            color = if (active) visuals.surfaceElevated else visuals.surface,
                            border = BorderStroke(if (active) 1.5.dp else 0.7.dp, if (active) swatchColor else visuals.border),
                            modifier = Modifier.height(48.dp).clickable { onSetSetting("apariencia", "acento", preset.key) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(swatchColor))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(preset.label, style = MaterialTheme.typography.labelLarge, color = visuals.foreground)
                            }
                        }
                    }
                }
            }
        }

        // Glass Transparency, Blur, Card Radius & Animation Speed
        item {
            SettingsGroupCard(title = "Liquid Glass, bordes y animaciones") {
                StudioChipGroup(
                    label = "Transparencia cristal",
                    selected = curGlass,
                    options = listOf("subtle" to "Sutil", "balanced" to "Equilibrada", "ultra" to "Cristal"),
                    onSelect = { onSetSetting("apariencia", "glass", it) }
                )
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 14.dp))
                StudioChipGroup(
                    label = "Reflejos / Brillo",
                    selected = curBlur,
                    options = listOf("low" to "Baja", "medium" to "Media", "high" to "Alta"),
                    onSelect = { onSetSetting("apariencia", "blur", it) }
                )
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 14.dp))
                StudioChipGroup(
                    label = "Estilo de tarjetas",
                    selected = curCards,
                    options = listOf("sharp" to "12 dp", "rounded" to "22 dp", "pill" to "28 dp"),
                    onSelect = { onSetSetting("apariencia", "tarjetas", it) }
                )
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 14.dp))
                StudioChipGroup(
                    label = "Velocidad de animaciones",
                    selected = curAnimSpeed,
                    options = listOf("0.6" to "Rápidas", "1.0" to "Normal", "1.4" to "Suaves"),
                    onSelect = { onSetSetting("apariencia", "animSpeed", it) }
                )
            }
        }

        // Visual & Interface Toggles + Quick link to Gesture Manager
        item {
            SettingsGroupCard(title = "Preferencias de interfaz") {
                StudioSwitchRow("Intro animada al abrir", "Animación neón al iniciar la app", introEnabled) {
                    onSetBool("apariencia", "introAnimada", it)
                }
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                StudioSwitchRow("Fondo dinámico con portada", "Adapta el tinte ambiental del reproductor", dynamicCover) {
                    onSetBool("apariencia", "fondo", it)
                }
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                StudioSwitchRow("Acceso VibeMint en Inicio", "Muestra la tarjeta de resumen musical", showVibeMint) {
                    onSetBool("apariencia", "mostrarReplay", it)
                }
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsActionRow(
                    icon = Icons.Outlined.TouchApp,
                    title = "Abrir Gestor de Gestos",
                    subtitle = "Configura deslizamientos, distancia, háptica y panel de prueba",
                    onClick = onOpenGestures
                )
            }
        }
    }

    if (showResetDialog) {
        ConfirmSettingsResetDialog(
            title = "Restablecer Apariencia",
            message = "Tema, color, Liquid Glass, bordes y animaciones volverán a su estilo predeterminado.",
            onConfirm = onResetAppearance,
            onDismiss = { showResetDialog = false }
        )
    }
}

@Composable
fun PrivacyDataHubScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onToggleSetting: (String, String, Boolean) -> Unit,
    onOpenChoice: (String, String) -> Unit,
    onOpenDevices: () -> Unit,
    onClearHistory: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onResetPrivacy: () -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current
    val perms = remember { SystemDeviceHelper.inspectPermissions(context) }
    var showResetDialog by remember { mutableStateOf(false) }

    val privateSession = state.getSettingBool("privacidad", "privada")
    val activityVisible = state.getSettingBool("privacidad", "actividad")
    val explicitAllowed = state.getSettingBool("privacidad", "explicito")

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
                title = "Privacidad y Seguridad",
                subtitle = "Sesión privada, permisos reales de Android y control de datos",
                badge = "BURBUJA 05",
                onBack = onBack,
                trailingAction = {
                    ResetActionButton("Restablecer privacidad", onClick = { showResetDialog = true })
                }
            )
        }

        item {
            SettingsGroupCard(title = "Sesión privada y visibilidad") {
                StudioSwitchRow(
                    title = "Sesión privada",
                    subtitle = "No guarda canciones en el historial ni en VibeMint mientras está activa",
                    checked = privateSession,
                    onChange = { onToggleSetting("privacidad", "privada", it) }
                )
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                StudioSwitchRow(
                    title = "Mostrar actividad de escucha",
                    subtitle = "Comparte tu actividad reciente dentro de tu perfil",
                    checked = activityVisible,
                    onChange = { onToggleSetting("privacidad", "actividad", it) }
                )
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                StudioSwitchRow(
                    title = "Permitir contenido explícito",
                    subtitle = "Muestra canciones etiquetadas como explícitas",
                    checked = explicitAllowed,
                    onChange = { onToggleSetting("privacidad", "explicito", it) }
                )
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsActionRow(
                    icon = Icons.Outlined.Lock,
                    title = "Quién ve mi perfil",
                    badge = state.getSettingString("privacidad", "perfil"),
                    onClick = { onOpenChoice("privacidad", "perfil") }
                )
            }
        }

        // Live Android Permissions Inspector
        item {
            SettingsGroupCard(title = "Permisos de la aplicación en Android") {
                perms.forEachIndexed { idx, p ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = if (p.granted) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = if (p.granted) visuals.accent else visuals.mutedForeground,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.title, style = MaterialTheme.typography.bodyLarge, color = visuals.foreground)
                            Text(p.detail, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                        }
                    }
                    if (idx < perms.lastIndex) {
                        HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp)
                Box(modifier = Modifier.padding(14.dp)) {
                    OutlinedButton(
                        onClick = { SystemDeviceHelper.openAppDetailsSettings(context) },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Administrar permisos en Android")
                    }
                }
            }
        }

        item {
            SettingsGroupCard(title = "Protección y limpieza de datos") {
                SettingsActionRow(
                    icon = Icons.Outlined.Devices,
                    title = "Dispositivos y sesiones activas",
                    subtitle = "${state.registeredDevices.size} equipo(s) registrado(s)",
                    onClick = onOpenDevices
                )
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsActionRow(
                    icon = Icons.Outlined.DeleteOutline,
                    title = "Borrar historial de reproducción",
                    subtitle = "Incluye historial YouTube y estadísticas Replay",
                    destructive = true,
                    onClick = onClearHistory
                )
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsActionRow(
                    icon = Icons.Outlined.DeleteOutline,
                    title = "Borrar historial de búsquedas",
                    subtitle = "${state.searchHistory.size} búsquedas guardadas",
                    destructive = true,
                    onClick = onClearSearchHistory
                )
            }
        }
    }

    if (showResetDialog) {
        ConfirmSettingsResetDialog(
            title = "Restablecer Privacidad",
            message = "Las opciones de privacidad volverán a sus valores predeterminados.",
            onConfirm = onResetPrivacy,
            onDismiss = { showResetDialog = false }
        )
    }
}

@Composable
fun AccountProfileHubScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenAvatarEditor: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenDevices: () -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current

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
                title = "Perfil y Sincronización",
                subtitle = "Identidad VIBEATS, cuentas conectadas y respaldo en la nube",
                badge = "BURBUJA 01",
                onBack = onBack
            )
        }

        item {
            SettingsGroupCard(title = "Tu identidad") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { onOpenAvatarEditor() }.padding(16.dp)
                ) {
                    UserAvatarView(
                        avatar = state.userAvatar,
                        firstName = state.userFirstName,
                        lastName = state.userLastName,
                        fallbackName = state.displayUserName,
                        isSignedIn = state.isSignedInWithGoogle || state.currentAccount != null,
                        size = 56.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.displayUserName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = visuals.foreground)
                        Text(
                            text = state.googleAuthEmail ?: state.currentAccount?.email ?: "Perfil local sin cuenta Google",
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                    Text("Avatar", style = MaterialTheme.typography.labelLarge, color = visuals.accent)
                }
            }
        }

        item {
            SettingsGroupCard(title = "Sincronización real") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Icon(
                        imageVector = if (state.isSignedInWithGoogle) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = if (state.isSignedInWithGoogle) visuals.accent else visuals.mutedForeground,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.isSignedInWithGoogle) "Firebase + Google Sync activo" else "Sincronización en la nube inactiva",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = visuals.foreground
                        )
                        Text(
                            text = if (state.isSignedInWithGoogle) "Playlists, gustos y perfil sincronizados." else "Tus datos viven localmente hasta que inicies sesión con Google.",
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                }
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp)
                SettingsActionRow(
                    icon = Icons.Outlined.AccountCircle,
                    title = if (state.isSignedInWithGoogle) "Gestionar cuenta Google / YouTube" else "Iniciar sesión con Google",
                    subtitle = if (state.isYouTubeConnected) "YouTube conectado (${state.ytProfile?.title ?: "Canal"})" else "Conecta cuenta y playlists personales",
                    onClick = onOpenLogin
                )
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsActionRow(
                    icon = Icons.Outlined.Palette,
                    title = "Editar gustos y bienvenida",
                    subtitle = "${state.favoriteGenres.size} géneros · ${state.favoriteArtists.size} artistas elegidos",
                    onClick = onOpenOnboarding
                )
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsActionRow(
                    icon = Icons.Outlined.Devices,
                    title = "Dispositivos y sesiones",
                    onClick = onOpenDevices
                )
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsActionRow(
                    icon = Icons.Outlined.Hub,
                    title = "My Dashboard · APIs externas",
                    badge = "${state.dashboardApis.count { it.connected }}",
                    onClick = onOpenDashboard
                )
            }
        }
    }
}

@Composable
fun LibraryContentHubScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenLocalMusic: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSmartLibrary: () -> Unit,
    onOpenSection: (String) -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current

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
                title = "Géneros, Artistas y Biblioteca",
                subtitle = "Organización musical, fuentes locales y preferencias de catálogo",
                badge = "BURBUJA 03",
                onBack = onBack
            )
        }

        item {
            SettingsGroupCard(title = "Tus gustos musicales") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(
                        text = "Géneros favoritos (${state.favoriteGenres.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = visuals.foreground
                    )
                    Text(
                        text = if (state.favoriteGenres.isEmpty()) "Sin géneros seleccionados" else state.favoriteGenres.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground
                    )
                    HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "Artistas seguidos / favoritos (${state.favoriteArtists.size + state.followedArtists.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = visuals.foreground
                    )
                    val combinedArtists = (state.favoriteArtists + state.followedArtists).distinct()
                    Text(
                        text = if (combinedArtists.isEmpty()) "Sin artistas elegidos" else combinedArtists.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = onOpenOnboarding,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Editar géneros y cantantes favoritos") }
                }
            }
        }

        item {
            SettingsGroupCard(title = "Organización y herramientas de biblioteca") {
                SettingsActionRow(
                    icon = Icons.Outlined.FolderOpen,
                    title = "Música local",
                    subtitle = "${state.localTracks.size} pistas importadas",
                    onClick = onOpenLocalMusic
                )
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsActionRow(
                    icon = Icons.Outlined.Download,
                    title = "Descargas offline",
                    subtitle = "${state.downloadedPlaylists.size} listas guardadas sin conexión",
                    onClick = onOpenDownloads
                )
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsActionRow(
                    icon = Icons.Outlined.LibraryMusic,
                    title = "Smart Library (Duplicados y Metadatos)",
                    subtitle = "Analiza pistas repetidas o sin álbum",
                    onClick = onOpenSmartLibrary
                )
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsActionRow(
                    icon = Icons.Outlined.Settings,
                    title = "Orden y preferencias de contenido",
                    subtitle = "Idioma del catálogo, editoriales y ordenación",
                    onClick = { onOpenSection("contenido") }
                )
            }
        }
    }
}

@Composable
private fun StudioChipGroup(
    label: String,
    selected: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    val visuals = LocalEssntVisuals.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(14.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = visuals.foreground)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            options.forEach { (key, title) ->
                val active = selected == key
                Surface(
                    shape = CircleShape,
                    color = if (active) visuals.foreground else visuals.surfaceElevated,
                    modifier = Modifier.weight(1f).height(48.dp).clickable { onSelect(key) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = if (active) visuals.background else visuals.foreground)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    val visuals = LocalEssntVisuals.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = visuals.foreground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = visuals.background, checkedTrackColor = visuals.foreground)
        )
    }
}

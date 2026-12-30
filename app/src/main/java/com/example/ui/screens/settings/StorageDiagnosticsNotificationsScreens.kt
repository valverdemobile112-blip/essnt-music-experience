package com.example.ui.screens.settings

import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.audio.SystemDeviceHelper
import com.example.data.EssntUiState
import com.example.data.SettingsSchema
import com.example.data.formatStorageBytes
import com.example.ui.theme.LocalEssntVisuals

@Composable
fun StorageDiagnosticsScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onRefreshStorage: () -> Unit,
    onClearAllCache: () -> Unit,
    onClearTempFiles: () -> Unit,
    onClearImageCache: () -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(Unit) {
        onRefreshStorage()
    }

    var diagTick by remember { mutableStateOf(0) }
    val diagnostics = remember(state.storageBreakdown, state.lyricsMap.size, state.playing, diagTick) {
        SystemDeviceHelper.collectDiagnostics(context, state, state.storageBreakdown)
    }

    val bd = state.storageBreakdown
    val totalSafe = bd.totalBytes.coerceAtLeast(1L).toFloat()
    val dlFrac = (bd.downloadsBytes / totalSafe).coerceIn(0f, 1f)
    val imgFrac = (bd.imageCacheBytes / totalSafe).coerceIn(0f, 1f)
    val tmpFrac = (bd.tempFilesBytes / totalSafe).coerceIn(0f, 1f)
    val appFrac = (bd.appDataBytes / totalSafe).coerceIn(0f, 1f)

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
                title = "Sistema y Almacenamiento",
                subtitle = "Espacio real, limpieza segura y diagnóstico de componentes",
                badge = "SISTEMA Y RECURSOS",
                onBack = onBack,
                trailingAction = {
                    IconButton(onClick = {
                        onRefreshStorage()
                        diagTick++
                    }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Recalcular almacenamiento", tint = visuals.foreground)
                    }
                }
            )
        }

        // Visual Stacked Storage Breakdown Bar
        item {
            SettingsGroupCard(
                title = "Uso real de almacenamiento (${formatStorageBytes(bd.totalBytes)})",
                footer = "Las limpiezas de caché, imágenes o temporales nunca borran tus playlists, ajustes, favoritos ni pistas locales."
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(CircleShape)
                            .background(visuals.surfaceElevated)
                    ) {
                        if (dlFrac > 0.01f) Box(Modifier.fillMaxHeight().weight(dlFrac).background(visuals.accent))
                        if (imgFrac > 0.01f) Box(Modifier.fillMaxHeight().weight(imgFrac).background(Color(0xFF42D6A4)))
                        if (tmpFrac > 0.01f) Box(Modifier.fillMaxHeight().weight(tmpFrac).background(Color(0xFFF5A142)))
                        if (appFrac > 0.01f) Box(Modifier.fillMaxHeight().weight(appFrac).background(visuals.mutedForeground.copy(alpha = 0.65f)))
                    }

                    StorageLegendRow("Descargas offline", formatStorageBytes(bd.downloadsBytes), visuals.accent)
                    StorageLegendRow("Caché de letras (${state.lyricsMap.size})", formatStorageBytes(bd.lyricsCacheBytes), Color(0xFF5D8BFF))
                    StorageLegendRow("Caché de portadas e imágenes", formatStorageBytes(bd.imageCacheBytes), Color(0xFF42D6A4))
                    StorageLegendRow("Archivos temporales y codeCache", formatStorageBytes(bd.tempFilesBytes), Color(0xFFF5A142))
                    StorageLegendRow("Datos locales y preferencias", formatStorageBytes(bd.appDataBytes), visuals.mutedForeground)
                }

                HorizontalDivider(color = visuals.border, thickness = 0.6.dp)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                    Button(
                        onClick = onClearAllCache,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Limpiar toda la caché y temporales")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onClearTempFiles,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Solo temporales", maxLines = 1) }
                        OutlinedButton(
                            onClick = onClearImageCache,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Solo imágenes", maxLines = 1) }
                    }
                }
            }
        }

        // System Technical Specs
        item {
            SettingsGroupCard(title = "Información técnica del sistema") {
                DiagKeyVal("Dispositivo", "${diagnostics.manufacturer} ${diagnostics.model}")
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                DiagKeyVal("Sistema operativo", "Android ${diagnostics.androidVersion} (API ${diagnostics.apiLevel})")
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                DiagKeyVal("Red activa", diagnostics.networkTransport)
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                DiagKeyVal("Salida de audio", diagnostics.activeAudioOutput)
                if (diagnostics.totalRamMb > 0L) {
                    HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    DiagKeyVal("Memoria RAM", "${diagnostics.availableRamMb} MB libres / ${diagnostics.totalRamMb} MB")
                }
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                DiagKeyVal("ABIs soportadas", diagnostics.abis)
            }
        }

        // Component Health Status
        item {
            SettingsGroupCard(title = "Estado de componentes en vivo") {
                diagnostics.components.forEachIndexed { idx, comp ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = if (comp.healthy) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = if (comp.healthy) visuals.accent else visuals.destructive,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(comp.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
                            Text(comp.status, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = visuals.accent)
                            Text(comp.detail, style = MaterialTheme.typography.labelSmall, color = visuals.mutedForeground)
                        }
                    }
                    if (idx < diagnostics.components.lastIndex) {
                        HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }

        // Export / Share Diagnostic Report
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(diagnostics.toShareableReport()))
                        onToast("Diagnóstico técnico copiado al portapapeles")
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Copiar reporte")
                }
                Button(
                    onClick = {
                        val report = diagnostics.toShareableReport()
                        runCatching {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Diagnóstico VIBEATS ${BuildConfig.VERSION_NAME}")
                                putExtra(Intent.EXTRA_TEXT, report)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Compartir diagnóstico"))
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Exportar reporte")
                }
            }
        }
    }
}

@Composable
fun NotificationsAccessibilityHubScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onToggleSetting: (String, String, Boolean) -> Unit,
    onOpenChoice: (String, String) -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current
    val perms = remember { SystemDeviceHelper.inspectPermissions(context) }
    val notifEnabledSystem = perms.firstOrNull { it.id == "notifications" }?.granted ?: true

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
                title = "Notificaciones y Accesibilidad",
                subtitle = "Canales del sistema Android, lectura, contraste, háptica y movimiento",
                badge = "BURBUJA 06",
                onBack = onBack
            )
        }

        // System Notification Channel Banner
        item {
            SettingsGroupCard(title = "Estado del canal en Android") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = if (notifEnabledSystem) visuals.accent else visuals.destructive,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (notifEnabledSystem) "Notificaciones permitidas por Android" else "Bloqueadas en Ajustes de Android",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = visuals.foreground
                        )
                        Text(
                            text = "Gestiona los canales oficiales de reproducción y avisos directamente en el sistema.",
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                }
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp)
                Box(modifier = Modifier.padding(14.dp)) {
                    OutlinedButton(
                        onClick = { SystemDeviceHelper.openAppNotificationSettings(context) },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Abrir ajustes de notificación en Android")
                    }
                }
            }
        }

        // Notification Toggles
        item {
            val notifSection = SettingsSchema.getSection("notificaciones")
            if (notifSection != null) {
                SettingsGroupCard(title = "Categorías, sonido y vibración") {
                    val items = notifSection.groups.flatMap { it.items }.filterIsInstance<com.example.data.SettingItem.Toggle>()
                    items.forEachIndexed { idx, item ->
                        val checked = state.getSettingBool("notificaciones", item.key)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleSetting("notificaciones", item.key, !checked) }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.label, style = MaterialTheme.typography.bodyLarge, color = visuals.foreground)
                                item.detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground) }
                            }
                            Switch(
                                checked = checked,
                                onCheckedChange = { onToggleSetting("notificaciones", item.key, it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = visuals.background, checkedTrackColor = visuals.foreground)
                            )
                        }
                        if (idx < items.lastIndex) {
                            HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }

        // Accessibility Toggles & Lyrics Size
        item {
            val accSection = SettingsSchema.getSection("accesibilidad")
            if (accSection != null) {
                SettingsGroupCard(title = "Accesibilidad visual, háptica y movimiento") {
                    val items = accSection.groups.flatMap { it.items }
                    items.forEachIndexed { idx, item ->
                        when (item) {
                            is com.example.data.SettingItem.Toggle -> {
                                val checked = state.getSettingBool("accesibilidad", item.key)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleSetting("accesibilidad", item.key, !checked) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Text(item.label, style = MaterialTheme.typography.bodyLarge, color = visuals.foreground, modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = checked,
                                        onCheckedChange = { onToggleSetting("accesibilidad", item.key, it) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = visuals.background, checkedTrackColor = visuals.foreground)
                                    )
                                }
                            }
                            is com.example.data.SettingItem.Choice -> {
                                val valKey = state.getSettingString("accesibilidad", item.key)
                                val label = item.options.firstOrNull { it.value == valKey }?.label ?: valKey
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenChoice("accesibilidad", item.key) }
                                        .padding(horizontal = 16.dp, vertical = 16.dp)
                                ) {
                                    Text(item.label, style = MaterialTheme.typography.bodyLarge, color = visuals.foreground, modifier = Modifier.weight(1f))
                                    Text(label, style = MaterialTheme.typography.bodyMedium, color = visuals.accent)
                                }
                            }
                            else -> Unit
                        }
                        if (idx < items.lastIndex) {
                            HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SupportInfoHubScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenUpdater: () -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current
    var expandedFaq by remember { mutableStateOf<Int?>(0) }

    val faqs = remember {
        listOf(
            "¿Cómo funciona el Ecualizador de 7 bandas y EXTREME MODE?" to "El ecualizador ajusta frecuencias desde 60 Hz hasta 15 kHz tanto en archivos locales como en canciones online de YouTube usando DynamicsProcessing de Android y limitación anti-clipping.",
            "¿Por qué no se exportan contraseñas ni tokens en Backup?" to "VIBEATS filtra intencionalmente tokens OAuth de YouTube, claves de API y tokens de GitHub en todos los backups .json para proteger tus cuentas si compartes el archivo.",
            "¿Cómo importo música local sin permisos amplios de almacenamiento?" to "Usa Biblioteca → Música local → Importar archivos. Android concede acceso puntual y seguro únicamente a las canciones que elijas.",
            "¿Qué pasa si YouTube restringe un video en emulador?" to "VIBEATS incluye protección anti-saltos y búsqueda de versión alternativa desde el reproductor en caso de bloqueo de embebido."
        )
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
                title = "Información y Soporte",
                subtitle = "Ayuda interactiva, términos, privacidad y licencias",
                badge = "HERRAMIENTAS Y ADMINISTRACIÓN",
                onBack = onBack
            )
        }

        item {
            SettingsGroupCard(title = "Versión instalada") {
                DiagKeyVal("Aplicación", "VIBEATS")
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                DiagKeyVal("Versión / Build", "${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})")
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                DiagKeyVal("Última comprobación Updater", state.lastUpdateCheck)
            }
        }

        item {
            SettingsGroupCard(title = "Preguntas frecuentes (FAQ)") {
                faqs.forEachIndexed { idx, (q, a) ->
                    val open = expandedFaq == idx
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedFaq = if (open) null else idx }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null, tint = visuals.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(q, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
                        }
                        if (open) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(a, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                        }
                    }
                    if (idx < faqs.lastIndex) {
                        HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }

        item {
            SettingsGroupCard(title = "Términos, privacidad y licencias") {
                DiagKeyVal("Privacidad de datos", "Historial y ajustes locales en este dispositivo")
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                DiagKeyVal("Licencias Open Source", "Jetpack Compose · Material 3 · Geist Font · Kotlinx")
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                DiagKeyVal("Servicios externos", "YouTube IFrame API · LRCLIB · iTunes Search · Firebase")
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                OutlinedButton(
                    onClick = onOpenDiagnostics,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Outlined.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reportar fallo")
                }
                Button(
                    onClick = onOpenUpdater,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Buscar actualización")
                }
            }
        }
    }
}

@Composable
private fun StorageLegendRow(label: String, value: String, color: Color) {
    val visuals = LocalEssntVisuals.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = visuals.foreground, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
    }
}

@Composable
private fun DiagKeyVal(label: String, value: String) {
    val visuals = LocalEssntVisuals.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = visuals.foreground, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
    }
}

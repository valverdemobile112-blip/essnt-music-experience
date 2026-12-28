package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.EssntUiState
import com.example.data.UpdateChannel
import com.example.data.UpdaterApi
import com.example.ui.components.EssntLogo
import com.example.ui.components.GlassIconButton
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt

/**
 * 100% real Official ESSNT UPDATER Center:
 * Queries the real HTTPS GitHub Releases API (or a custom HTTPS manifest JSON),
 * displays real status/errors honestly, opens the Update Available push bubble,
 * downloads the APK with real progress, and launches the Android package installer.
 */
@Composable
fun UpdaterScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenUpdateBubble: () -> Unit,
    onSetManifestUrl: (String) -> Unit,
    onSetGithubToken: (String) -> Unit = {},
    onSetChannel: (UpdateChannel) -> Unit = {}
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    var urlInput by remember(state.updateManifestUrl) { mutableStateOf(state.updateManifestUrl) }
    var tokenInput by remember(state.githubUpdateToken) { mutableStateOf(state.githubUpdateToken) }
    var tokenVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            GlassIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, label = "Atrás", onClick = onBack)
            Spacer(modifier = Modifier.width(12.dp))
            Text("Actualizador", style = MaterialTheme.typography.headlineMedium, color = visuals.foreground)
        }

        // Hero Banner
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF28282F), Color(0xFF121216), Color(0xFF050506))))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_update_banner),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                EssntLogo(size = 40.dp, pearlescent = true)
                Spacer(modifier = Modifier.height(10.dp))
                Text("ESSNT MUSIC", style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 3.sp), color = OnArt.fg)
                Text("Versión ${BuildConfig.VERSION_NAME} · Compilación ${BuildConfig.VERSION_CODE}", style = MaterialTheme.typography.bodySmall, color = OnArt.dim)
                Spacer(modifier = Modifier.height(14.dp))
                if (state.updaterChecking) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(color = OnArt.fg, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Text("Comprobando GitHub Releases…", style = MaterialTheme.typography.bodyMedium, color = OnArt.fg)
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                state.updaterError != null -> Icons.Rounded.ErrorOutline
                                state.updaterUpToDate -> Icons.Rounded.CheckCircle
                                else -> Icons.Rounded.SystemUpdate
                            },
                            contentDescription = null,
                            tint = OnArt.fg,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(state.updaterStatusMessage, style = MaterialTheme.typography.labelLarge, color = OnArt.fg)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Channel Switcher (Stable vs Beta)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(CircleShape)
                .background(visuals.surface)
                .border(0.7.dp, visuals.border, CircleShape)
                .padding(4.dp)
        ) {
            UpdateChannel.entries.forEach { channel ->
                val selected = state.updateChannel == channel
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (selected) visuals.foreground else Color.Transparent)
                        .clickable { onSetChannel(channel) }
                        .padding(vertical = 10.dp)
                        .testTag("updater_channel_${channel.key}")
                ) {
                    Text(
                        text = channel.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                        color = if (selected) visuals.background else visuals.mutedForeground
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (state.availableUpdate != null) {
            Button(
                onClick = onOpenUpdateBubble,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(54.dp)
                    .testTag("open_update_bubble_button")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ver actualización v${state.availableUpdate.version}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Button(
            onClick = {
                onSetManifestUrl(urlInput)
                onSetGithubToken(tokenInput)
                onCheckUpdates()
            },
            enabled = !state.updaterChecking,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (state.availableUpdate != null) visuals.surfaceElevated else visuals.foreground,
                contentColor = if (state.availableUpdate != null) visuals.foreground else visuals.background
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(54.dp)
                .testTag("check_updates_button")
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Buscar actualizaciones", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        }

        state.updaterError?.let { err ->
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = visuals.destructive,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Build Metadata Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(visuals.surface)
                .border(0.7.dp, visuals.border, RoundedCornerShape(22.dp))
        ) {
            UpdaterMetaRow("Versión instalada", BuildConfig.VERSION_NAME)
            HorizontalDivider(color = visuals.border, modifier = Modifier.padding(horizontal = 16.dp))
            UpdaterMetaRow("Número de compilación", BuildConfig.VERSION_CODE.toString())
            HorizontalDivider(color = visuals.border, modifier = Modifier.padding(horizontal = 16.dp))
            UpdaterMetaRow("Canal seleccionado", state.updateChannel.label)
            HorizontalDivider(color = visuals.border, modifier = Modifier.padding(horizontal = 16.dp))
            UpdaterMetaRow("Verificación SHA-256", if (!state.availableUpdate?.sha256.isNullOrBlank()) "Disponible" else if (state.lastVerifiedSha256 != null) "Verificada" else "Automática al descargar")
            HorizontalDivider(color = visuals.border, modifier = Modifier.padding(horizontal = 16.dp))
            UpdaterMetaRow("Última comprobación", state.lastUpdateCheck)
            HorizontalDivider(color = visuals.border, modifier = Modifier.padding(horizontal = 16.dp))
            UpdaterMetaRow(
                label = "Estado",
                value = when {
                    state.availableUpdate != null -> "v${state.availableUpdate.version} disponible"
                    state.updaterError != null -> "Sin acceso / Error"
                    state.updaterUpToDate -> "Actualizada"
                    else -> "Pendiente"
                }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Official HTTPS Manifest URL
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Canal HTTPS (GitHub Releases o repo)", style = MaterialTheme.typography.labelLarge, color = visuals.mutedForeground)
                if (urlInput.trim() != UpdaterApi.DEFAULT_MANIFEST_URL) {
                    TextButton(onClick = {
                        urlInput = UpdaterApi.DEFAULT_MANIFEST_URL
                        onSetManifestUrl(UpdaterApi.DEFAULT_MANIFEST_URL)
                    }) {
                        Text("Restablecer", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(color = visuals.foreground),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("manifest_url_input")
            )
            Text("Token de GitHub (opcional, solo si tu repositorio es privado)", style = MaterialTheme.typography.labelLarge, color = visuals.mutedForeground)
            OutlinedTextField(
                value = tokenInput,
                onValueChange = { tokenInput = it },
                placeholder = { Text("ghp_… (dejar vacío si el repo es público)") },
                singleLine = true,
                visualTransformation = if (tokenVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { tokenVisible = !tokenVisible }) {
                        Icon(
                            imageVector = if (tokenVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (tokenVisible) "Ocultar token" else "Mostrar token",
                            tint = visuals.mutedForeground
                        )
                    }
                },
                textStyle = MaterialTheme.typography.bodySmall.copy(color = visuals.foreground),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("github_token_input")
            )
            Text(
                text = "Consulta la sección oficial de Releases en GitHub (con User-Agent seguro para evitar error HTTP 403). Si ya tienes instalada la última versión (v${BuildConfig.VERSION_NAME}) no mostrará el aviso de actualización.",
                style = MaterialTheme.typography.bodySmall,
                color = visuals.mutedForeground,
                textAlign = TextAlign.Start
            )
        }
    }
}

@Composable
private fun UpdaterMetaRow(label: String, value: String) {
    val visuals = LocalEssntVisuals.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = visuals.mutedForeground, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = visuals.foreground)
    }
}

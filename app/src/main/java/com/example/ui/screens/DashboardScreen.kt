package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ApiProviderType
import com.example.data.EssntUiState
import com.example.data.YouTubeApi
import com.example.ui.components.GlassIconButton
import com.example.ui.theme.LocalEssntVisuals

@Composable
fun DashboardScreen(
    state: EssntUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onAddAndConnectApi: (
        provider: ApiProviderType,
        customName: String,
        apiKeyOrToken: String,
        secondarySecret: String,
        baseUrl: String
    ) -> Unit,
    onTestApi: (String) -> Unit,
    onRemoveApi: (String) -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current

    var selectedProvider by remember { mutableStateOf(ApiProviderType.SPOTIFY) }
    var customName by remember { mutableStateOf("") }
    var apiKeyOrToken by remember { mutableStateOf("") }
    var secondarySecret by remember { mutableStateOf("") }
    var baseUrl by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(bottom = bottomPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background)
            .navigationBarsPadding()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                GlassIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, label = "Atrás", onClick = onBack)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("My Dashboard", style = MaterialTheme.typography.headlineMedium, color = visuals.foreground)
                    Text("Conecta tus propias APIs externas", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                }
            }
        }

        // Built-in immutable configuration card
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(visuals.surface)
                    .border(0.8.dp, visuals.border, RoundedCornerShape(22.dp))
                    .padding(16.dp)
                    .testTag("dashboard_builtin_locked_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(visuals.surfaceElevated)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Solo lectura", tint = visuals.foreground, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Configuración integrada de la app",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = visuals.foreground
                        )
                        Text(
                            text = "Preconfigurada en el código · No modificable",
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(visuals.foreground)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Fija", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = visuals.background)
                    }
                }
                Text(
                    text = buildString {
                        append("• Motor YouTube oficial (reproducción y búsqueda en vivo)")
                        if (YouTubeApi.builtInApiKey.isNotEmpty()) append(" · Clave integrada activa")
                        append("\n• Letras sincronizadas LRCLIB y metadatos iTunes activos por defecto.")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = visuals.mutedForeground
                )
            }
        }

        // Add New API Form
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(visuals.surface)
                    .border(0.8.dp, visuals.border, RoundedCornerShape(24.dp))
                    .padding(18.dp)
                    .testTag("dashboard_add_api_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.AddLink, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(22.dp))
                    Text(
                        text = "Añadir API y conectar automáticamente",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = visuals.foreground
                    )
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ApiProviderType.entries) { provider ->
                        val active = provider == selectedProvider
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(if (active) visuals.foreground else visuals.surfaceElevated)
                                .clickable { selectedProvider = provider }
                                .padding(horizontal = 16.dp)
                                .testTag("dashboard_provider_${provider.name.lowercase()}")
                        ) {
                            Text(
                                text = provider.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) visuals.background else visuals.foreground
                            )
                        }
                    }
                }

                Text(
                    text = selectedProvider.hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = visuals.mutedForeground
                )

                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Nombre (ej. Mi ${selectedProvider.label})") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("dashboard_name_input")
                )

                OutlinedTextField(
                    value = apiKeyOrToken,
                    onValueChange = { apiKeyOrToken = it },
                    label = {
                        Text(
                            when (selectedProvider) {
                                ApiProviderType.SPOTIFY -> "Bearer Token o Client ID"
                                ApiProviderType.APPLE_MUSIC -> "Apple MusicKit Developer Token"
                                ApiProviderType.YOUTUBE -> "YouTube Data API v3 Key"
                                ApiProviderType.CUSTOM -> "API Key o Bearer Token"
                            }
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("dashboard_key_input")
                )

                if (selectedProvider == ApiProviderType.SPOTIFY) {
                    OutlinedTextField(
                        value = secondarySecret,
                        onValueChange = { secondarySecret = it },
                        label = { Text("Client Secret (opcional si usas Client ID)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("dashboard_secret_input")
                    )
                }

                if (selectedProvider == ApiProviderType.CUSTOM) {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("URL HTTPS del endpoint (ej. https://api.midominio.com/v1/status)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("dashboard_url_input")
                    )
                }

                Button(
                    onClick = {
                        onAddAndConnectApi(
                            selectedProvider,
                            customName,
                            apiKeyOrToken,
                            secondarySecret,
                            baseUrl
                        )
                        customName = ""
                        apiKeyOrToken = ""
                        secondarySecret = ""
                        baseUrl = ""
                    },
                    enabled = apiKeyOrToken.isNotBlank() &&
                        (selectedProvider != ApiProviderType.CUSTOM || baseUrl.isNotBlank()),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = visuals.foreground,
                        contentColor = visuals.background
                    ),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("dashboard_connect_button")
                ) {
                    Text("Agregar y conectar automáticamente", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // User Connected APIs Section
        item {
            Text(
                text = "MIS APIS (${state.dashboardApis.size})",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                color = visuals.mutedForeground,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }

        if (state.dashboardApis.isEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(visuals.surface)
                        .border(0.7.dp, visuals.border, RoundedCornerShape(22.dp))
                        .padding(18.dp)
                ) {
                    Icon(Icons.Rounded.Hub, contentDescription = null, tint = visuals.mutedForeground, modifier = Modifier.size(28.dp))
                    Column {
                        Text("Todavía no agregaste APIs propias", style = MaterialTheme.typography.titleSmall, color = visuals.foreground)
                        Text("Pega tu clave de Spotify, Apple Music, YouTube o cualquier endpoint HTTPS arriba para conectarlo al instante.", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    }
                }
            }
        } else {
            items(state.dashboardApis, key = { it.id }) { conn ->
                val maskedKey = if (conn.apiKeyOrToken.length > 6) {
                    "••••••••${conn.apiKeyOrToken.takeLast(6)}"
                } else {
                    "••••••"
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(visuals.surface)
                        .border(0.8.dp, visuals.border, RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        when {
                            conn.verifying -> CircularProgressIndicator(color = visuals.foreground, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                            conn.connected -> Icon(Icons.Rounded.CheckCircle, contentDescription = "Conectada", tint = visuals.accent, modifier = Modifier.size(22.dp))
                            else -> Icon(Icons.Rounded.ErrorOutline, contentDescription = "Con error", tint = visuals.destructive, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = conn.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = visuals.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${conn.provider.label} · $maskedKey",
                                style = MaterialTheme.typography.bodySmall,
                                color = visuals.mutedForeground
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (conn.connected) visuals.foreground else visuals.surfaceElevated)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = when {
                                    conn.verifying -> "Conectando…"
                                    conn.connected -> "Conectada"
                                    else -> "Sin conexión"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (conn.connected) visuals.background else visuals.foreground
                            )
                        }
                    }
                    Text(
                        text = conn.statusDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (conn.connected) visuals.mutedForeground else visuals.destructive
                    )
                    if (conn.baseUrl.isNotBlank()) {
                        Text(
                            text = conn.baseUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = visuals.mutedForeground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { onTestApi(conn.id) },
                            enabled = !conn.verifying,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = visuals.surfaceElevated,
                                contentColor = visuals.foreground
                            ),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reconectar", style = MaterialTheme.typography.labelLarge)
                        }
                        IconButton(
                            onClick = { onRemoveApi(conn.id) },
                            modifier = Modifier.clip(CircleShape).background(visuals.surfaceElevated)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar ${conn.name}", tint = visuals.destructive)
                        }
                    }
                }
            }
        }
    }
}

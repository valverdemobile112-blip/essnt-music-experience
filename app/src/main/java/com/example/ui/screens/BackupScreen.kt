package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.data.EssntUiState
import com.example.ui.components.GlassIconButton
import com.example.ui.theme.LocalEssntVisuals

@Composable
fun BackupScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onExportJson: () -> String,
    onRestoreJson: (String) -> Result<String>
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val payload = onExportJson()
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(payload) }
                ?: error("No se pudo abrir el destino para escribir la copia.")
        }.onSuccess {
            isError = false
            statusMessage = "Copia de seguridad guardada correctamente (sin contraseñas ni tokens)."
        }.onFailure { err ->
            isError = true
            statusMessage = err.message ?: "Error al exportar la copia de seguridad."
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("No se pudo leer el archivo seleccionado.")
        }.fold(
            onSuccess = { raw ->
                onRestoreJson(raw).onSuccess { msg ->
                    isError = false
                    statusMessage = msg
                }.onFailure { err ->
                    isError = true
                    statusMessage = err.message ?: "Archivo de copia no válido."
                }
            },
            onFailure = { err ->
                isError = true
                statusMessage = err.message ?: "No se pudo abrir el archivo."
            }
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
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
            Column {
                Text("Copia de seguridad", style = MaterialTheme.typography.headlineMedium, color = visuals.foreground)
                Text("VIBEATS Backup seguro", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(visuals.surface)
                .border(0.7.dp, visuals.border, RoundedCornerShape(24.dp))
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = visuals.foreground)
                Text("Protección de credenciales", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
            }
            Text(
                text = "Se respaldan tus listas (${state.playlists.size}), sesiones Flow (${state.flowSessions.size}), favoritas (${state.liked.size + state.ytLiked.size}), módulos y preferencias. Nunca se exportan tokens, contraseñas ni claves privadas.",
                style = MaterialTheme.typography.bodySmall,
                color = visuals.mutedForeground
            )
        }

        Button(
            onClick = { exportLauncher.launch("essnt-music-backup.json") },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(52.dp)
                .testTag("backup_export_button")
        ) {
            Icon(Icons.Rounded.Upload, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Exportar copia de seguridad (.json)")
        }

        Button(
            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = visuals.surfaceElevated, contentColor = visuals.foreground),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(52.dp)
                .testTag("backup_import_button")
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Restaurar copia de seguridad")
        }

        statusMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) visuals.destructive else visuals.foreground,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }
}

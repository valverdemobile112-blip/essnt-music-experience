package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.EssntUiState
import com.example.ui.components.EssntLogo
import com.example.ui.components.GlassIconButton
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt

/**
 * Official ESSNT UPDATER Center — Honest version readout, update channel info,
 * and manifest check flow (never installs APKs silently or fakes updates).
 */
@Composable
fun UpdaterScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current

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
                .padding(28.dp)
        ) {
            EssntLogo(size = 48.dp, pearlescent = true)
            Spacer(modifier = Modifier.height(14.dp))
            Text("ESSNT MUSIC", style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 3.sp), color = OnArt.fg)
            Text("Versión ${BuildConfig.VERSION_NAME} · Compilación ${BuildConfig.VERSION_CODE}", style = MaterialTheme.typography.bodySmall, color = OnArt.dim)
            Spacer(modifier = Modifier.height(18.dp))
            if (state.updaterChecking) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = OnArt.fg, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Text("Comprobando actualizaciones…", style = MaterialTheme.typography.bodyMedium, color = OnArt.fg)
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
                        imageVector = if (state.updaterUpToDate) Icons.Rounded.CheckCircle else Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = OnArt.fg,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(state.updaterStatusMessage, style = MaterialTheme.typography.labelLarge, color = OnArt.fg)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = onCheckUpdates,
            enabled = !state.updaterChecking,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(54.dp)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Buscar actualizaciones", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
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
            UpdaterMetaRow("Canal de actualización", "Estable (Oficial)")
            HorizontalDivider(color = visuals.border, modifier = Modifier.padding(horizontal = 16.dp))
            UpdaterMetaRow("Última actualización", state.lastUpdatedDate)
            HorizontalDivider(color = visuals.border, modifier = Modifier.padding(horizontal = 16.dp))
            UpdaterMetaRow("Última comprobación", state.lastUpdateCheck)
            HorizontalDivider(color = visuals.border, modifier = Modifier.padding(horizontal = 16.dp))
            UpdaterMetaRow("Estado", if (state.updaterUpToDate) "Actualizada" else "Actualización lista")
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "Las actualizaciones nativas de Android requieren un APK firmado con la misma clave oficial y confirmación manual del usuario a través del instalador del sistema. Cuando se conecte el manifiesto HTTPS oficial, las nuevas versiones se mostrarán automáticamente aquí y en una ventana emergente al abrir la app.",
            style = MaterialTheme.typography.bodySmall,
            color = visuals.mutedForeground,
            textAlign = TextAlign.Start,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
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

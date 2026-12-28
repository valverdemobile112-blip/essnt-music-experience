package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.EssntModuleRegistry
import com.example.core.ModuleStatus
import com.example.data.EssntUiState
import com.example.ui.components.GlassIconButton
import com.example.ui.theme.LocalEssntVisuals

@Composable
fun ModulesScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onToggleModule: (String, Boolean) -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val modules = EssntModuleRegistry.resolveModules(BuildConfig.VERSION_NAME, state.disabledModules)

    LazyColumn(
        contentPadding = PaddingValues(bottom = 42.dp),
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
                Column {
                    Text("Módulos internos", style = MaterialTheme.typography.headlineMedium, color = visuals.foreground)
                    Text("Arquitectura modular segura · v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                }
            }
            Text(
                text = "Cada módulo funciona de forma aislada dentro de ESSNT MUSIC. No se ejecuta código externo descargado de Internet.",
                style = MaterialTheme.typography.bodySmall,
                color = visuals.mutedForeground,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }

        items(modules, key = { it.id }) { module ->
            val active = module.status == ModuleStatus.ACTIVE
            val incompatible = module.status == ModuleStatus.INCOMPATIBLE
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(visuals.surface)
                    .border(0.7.dp, visuals.border, RoundedCornerShape(22.dp))
                    .padding(16.dp)
                    .testTag("module_card_${module.id}")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(visuals.surfaceElevated)
                    ) {
                        Icon(Icons.Rounded.Extension, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = module.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = visuals.foreground
                        )
                        Text(
                            text = "v${module.version} · Min ESSNT ${module.minAppVersion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                    Switch(
                        checked = active,
                        enabled = !incompatible,
                        onCheckedChange = { onToggleModule(module.id, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = visuals.background,
                            checkedTrackColor = visuals.foreground
                        )
                    )
                }
                Text(
                    text = module.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = visuals.foreground.copy(alpha = 0.85f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) visuals.foreground.copy(alpha = 0.14f) else visuals.surfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = module.status.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (incompatible) visuals.destructive else visuals.foreground
                        )
                    }
                    val perms = if (module.requiredPermissions.isEmpty()) "Sin permisos" else module.requiredPermissions.joinToString(", ")
                    Text(perms, style = MaterialTheme.typography.labelSmall, color = visuals.mutedForeground)
                }
                if (module.dependencies.isNotEmpty()) {
                    Text(
                        text = "Dependencias: ${module.dependencies.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = visuals.mutedForeground
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

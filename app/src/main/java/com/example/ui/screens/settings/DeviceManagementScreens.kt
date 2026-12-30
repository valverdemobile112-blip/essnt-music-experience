package com.example.ui.screens.settings

import android.bluetooth.BluetoothManager
import android.content.Context
import android.os.Build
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speaker
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.audio.AudioDeviceKind
import com.example.audio.AudioOutputManager
import com.example.audio.ConnectedAudioDevice
import com.example.audio.SystemDeviceHelper
import com.example.data.EssntUiState
import com.example.data.RegisteredDeviceRecord
import com.example.ui.components.GlassBubbleDialog
import com.example.ui.theme.LocalEssntVisuals
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DeviceManagementHubScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onOpenDeviceDetail: (String) -> Unit,
    onRenameCurrentDevice: (String) -> Unit,
    onToggleSetting: (String, String, Boolean) -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current

    var activeOutputs by remember { mutableStateOf<List<ConnectedAudioDevice>>(emptyList()) }
    var pairedBtDevices by remember { mutableStateOf<List<ConnectedAudioDevice>>(emptyList()) }
    var refreshTick by remember { mutableStateOf(0) }
    var showRenameDialog by remember { mutableStateOf(false) }

    val hasBtPerm = AudioOutputManager.hasBluetoothPermission(context)
    val btAdapterEnabled = remember(refreshTick, hasBtPerm) {
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        runCatching { bm?.adapter?.isEnabled == true }.getOrDefault(false)
    }

    LaunchedEffect(refreshTick) {
        val outs = AudioOutputManager.getActiveAudioOutputs(context)
        activeOutputs = outs
        val activeNames = outs.map { it.name }.toSet()
        AudioOutputManager.loadPairedBluetoothAudioDevices(context, activeNames) { list ->
            pairedBtDevices = list
        }
    }

    val currentDevice = state.registeredDevices.firstOrNull { it.isCurrentDevice }
    val otherDevices = state.registeredDevices.filterNot { it.isCurrentDevice }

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
                title = "Dispositivos",
                subtitle = "Panel general, salidas de audio y sesiones activas",
                badge = "CUENTA Y HARDWARE",
                onBack = onBack,
                trailingAction = {
                    IconButton(onClick = { refreshTick++ }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Actualizar dispositivos", tint = visuals.foreground)
                    }
                }
            )
        }

        // Current Physical Device Card
        if (currentDevice != null) {
            item {
                SettingsGroupCard(title = "Dispositivo actual") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDeviceDetail(currentDevice.id) }
                            .padding(16.dp)
                            .testTag("device_current_card")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(visuals.accent.copy(alpha = 0.16f))
                        ) {
                            Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = visuals.accent, modifier = Modifier.size(26.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = currentDevice.customName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = visuals.foreground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = visuals.accent.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "Este equipo",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = visuals.accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${currentDevice.manufacturer} ${currentDevice.model} · ${currentDevice.osVersion}",
                                style = MaterialTheme.typography.bodySmall,
                                color = visuals.mutedForeground
                            )
                            Text(
                                text = "VIBEATS ${currentDevice.appVersion} (build ${currentDevice.versionCode}) · ${SystemDeviceHelper.detectNetworkTransport(context)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = visuals.mutedForeground
                            )
                        }
                        IconButton(onClick = { showRenameDialog = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Renombrar dispositivo", tint = visuals.foreground)
                        }
                    }
                }
            }
        }

        // Active Audio Outputs & Bluetooth
        item {
            SettingsGroupCard(
                title = "Salidas de audio activas",
                footer = "AudioOutputManager lee las rutas reales de Android AudioManager y la batería TWS cuando está disponible."
            ) {
                activeOutputs.forEachIndexed { idx, out ->
                    val icon = when (out.kind) {
                        AudioDeviceKind.BLUETOOTH -> Icons.Outlined.Bluetooth
                        AudioDeviceKind.BLUETOOTH_SPEAKER -> Icons.Outlined.Speaker
                        AudioDeviceKind.WIRED -> Icons.Outlined.Headphones
                        AudioDeviceKind.USB -> Icons.Outlined.Usb
                        else -> Icons.Outlined.PhoneAndroid
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (out.isActiveOutput) visuals.accent.copy(alpha = 0.16f) else visuals.surfaceElevated)
                        ) {
                            Icon(icon, contentDescription = null, tint = if (out.isActiveOutput) visuals.accent else visuals.foreground)
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(out.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
                            val batteryLabel = out.battery?.let { b ->
                                buildList {
                                    b.overallPercent?.let { add("Batería $it%") }
                                    b.leftPercent?.let { add("L $it%") }
                                    b.rightPercent?.let { add("R $it%") }
                                    b.casePercent?.let { add("Estuche $it%") }
                                }.joinToString(" · ").takeIf { it.isNotBlank() }
                            }
                            Text(
                                text = listOfNotNull(out.subtitle, batteryLabel).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = visuals.mutedForeground
                            )
                        }
                        if (out.isActiveOutput) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = "Salida activa", tint = visuals.accent)
                        }
                    }
                    if (idx < activeOutputs.lastIndex) {
                        HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
                if (pairedBtDevices.isNotEmpty()) {
                    HorizontalDivider(color = visuals.border, thickness = 0.8.dp)
                    pairedBtDevices.forEachIndexed { idx, bt ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { AudioOutputManager.connectPairedDevice(context, bt.address) }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Icon(Icons.Outlined.Bluetooth, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bt.name, style = MaterialTheme.typography.bodyLarge, color = visuals.foreground)
                                Text(bt.subtitle, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = visuals.mutedForeground)
                        }
                        if (idx < pairedBtDevices.lastIndex) {
                            HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                ) {
                    OutlinedButton(
                        onClick = { AudioOutputManager.openMediaOutputSwitcher(context) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Selector de audio", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { AudioOutputManager.openBluetoothSettings(context) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(if (btAdapterEnabled) "Bluetooth" else "Activar BT", maxLines = 1)
                    }
                }
            }
        }

        // Headphone & Connection Behavior
        item {
            SettingsGroupCard(title = "Preferencias de auriculares y salida") {
                val pauseUnplug = state.getSettingBool("dispositivos", "pausarAlDesconectar")
                val resumePlug = state.getSettingBool("dispositivos", "reanudarAlConectar")
                val rememberOut = state.getSettingBool("dispositivos", "recordar")
                DeviceSwitchRow(
                    title = "Pausar al desconectar auriculares",
                    subtitle = "Detiene la música automáticamente ante AUDIO_BECOMING_NOISY",
                    checked = pauseUnplug,
                    onCheckedChange = { onToggleSetting("dispositivos", "pausarAlDesconectar", it) }
                )
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                DeviceSwitchRow(
                    title = "Reanudar al conectar salida externa",
                    subtitle = "Reanuda si conectas auriculares/Bluetooth con una sesión pausada",
                    checked = resumePlug,
                    onCheckedChange = { onToggleSetting("dispositivos", "reanudarAlConectar", it) }
                )
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                DeviceSwitchRow(
                    title = "Recordar último dispositivo",
                    subtitle = "Conserva tu preferencia de salida de audio entre sesiones",
                    checked = rememberOut,
                    onCheckedChange = { onToggleSetting("dispositivos", "recordar", it) }
                )
            }
        }

        // Registered / Authorized Device History (Real records only)
        item {
            SettingsGroupCard(
                title = "Sesiones y equipos registrados (${state.registeredDevices.size})",
                footer = "Solo se muestran dispositivos reales registrados localmente en tu sesión sin simular equipos ficticios."
            ) {
                if (otherDevices.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(16.dp)
                    ) {
                        Icon(Icons.Outlined.Security, contentDescription = null, tint = visuals.mutedForeground)
                        Text(
                            text = "Únicamente este dispositivo tiene una sesión local activa en VIBEATS.",
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                } else {
                    otherDevices.forEachIndexed { idx, dev ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDeviceDetail(dev.id) }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Icon(Icons.Outlined.Devices, contentDescription = null, tint = visuals.foreground)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev.customName, style = MaterialTheme.typography.titleSmall, color = visuals.foreground)
                                Text("${dev.manufacturer} ${dev.model} · ${dev.osVersion}", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = visuals.mutedForeground)
                        }
                        if (idx < otherDevices.lastIndex) {
                            HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }

        // Honest external integrations notice
        item {
            SettingsGroupCard(title = "Transmisión externa (estado de integración)") {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Google Cast / AirPlay", style = MaterialTheme.typography.bodyLarge, color = visuals.mutedForeground)
                    Text("Pendiente de integración con SDK externo de transmisión.", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground.copy(alpha = 0.8f))
                    HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(vertical = 4.dp))
                    Text("Android Auto", style = MaterialTheme.typography.bodyLarge, color = visuals.mutedForeground)
                    Text("Pendiente de integración con servicio multimedia Media3 Car.", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground.copy(alpha = 0.8f))
                }
            }
        }
    }

    if (showRenameDialog && currentDevice != null) {
        RenameDeviceDialog(
            currentName = currentDevice.customName,
            onSave = {
                onRenameCurrentDevice(it)
                showRenameDialog = false
            },
            onDismiss = { showRenameDialog = false }
        )
    }
}

@Composable
fun DeviceDetailScreen(
    deviceId: String,
    state: EssntUiState,
    onBack: () -> Unit,
    onRenameCurrentDevice: (String) -> Unit,
    onRemoveDevice: (String) -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current
    val device: RegisteredDeviceRecord = state.registeredDevices.firstOrNull { it.id == deviceId }
        ?: state.registeredDevices.firstOrNull()
        ?: return

    var showRenameDialog by remember { mutableStateOf(false) }
    var showRevokeDialog by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.forLanguageTag("es-ES")) }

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
                title = device.customName,
                subtitle = "${device.manufacturer} ${device.model}",
                badge = if (device.isCurrentDevice) "DISPOSITIVO ACTUAL" else "SESIÓN REGISTRADA",
                onBack = onBack,
                trailingAction = if (device.isCurrentDevice) {
                    {
                        IconButton(onClick = { showRenameDialog = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Renombrar", tint = visuals.foreground)
                        }
                    }
                } else null
            )
        }

        item {
            SettingsGroupCard(title = "Especificaciones y estado") {
                DeviceInfoLine("Identificador local", device.id.take(18) + "…")
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                DeviceInfoLine("Fabricante / Modelo", "${device.manufacturer} ${device.model}")
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                DeviceInfoLine("Sistema operativo", "${device.osVersion} (API ${device.sdkInt})")
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                DeviceInfoLine("Versión de VIBEATS", "${device.appVersion} (build ${device.versionCode})")
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                DeviceInfoLine("Registro", dateFmt.format(Date(device.registeredAtMs)))
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                DeviceInfoLine("Última actividad", dateFmt.format(Date(device.lastActiveAtMs)))
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                DeviceInfoLine("Estado de autorización", if (device.isAuthorized) "Autorizado" else "Limitado")
            }
        }

        if (device.isCurrentDevice) {
            item {
                val dpOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                val btPerm = AudioOutputManager.hasBluetoothPermission(context)
                SettingsGroupCard(title = "Compatibilidad de audio y red") {
                    DeviceInfoLine("Motor DSP 7 bandas", if (dpOk) "DynamicsProcessing Nativo" else "Equalizer + Loudness")
                    HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    DeviceInfoLine("Permiso Bluetooth TWS", if (btPerm) "Concedido" else "Pendiente")
                    HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    DeviceInfoLine("Red activa", SystemDeviceHelper.detectNetworkTransport(context))
                }
            }
        }

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                if (device.isCurrentDevice) {
                    Button(
                        onClick = { showRenameDialog = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Renombrar este dispositivo")
                    }
                } else {
                    Button(
                        onClick = { showRevokeDialog = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = visuals.destructive, contentColor = visuals.background),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Revocar y eliminar dispositivo")
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        RenameDeviceDialog(
            currentName = device.customName,
            onSave = {
                onRenameCurrentDevice(it)
                showRenameDialog = false
            },
            onDismiss = { showRenameDialog = false }
        )
    }

    if (showRevokeDialog) {
        ConfirmSettingsResetDialog(
            title = "Revocar dispositivo",
            message = "¿Eliminar \"${device.customName}\" de la lista de dispositivos registrados?",
            confirmLabel = "Revocar",
            onConfirm = {
                onRemoveDevice(device.id)
                onBack()
            },
            onDismiss = { showRevokeDialog = false }
        )
    }
}

@Composable
private fun DeviceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val visuals = LocalEssntVisuals.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = visuals.foreground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = visuals.background,
                checkedTrackColor = visuals.foreground
            )
        )
    }
}

@Composable
private fun DeviceInfoLine(label: String, value: String) {
    val visuals = LocalEssntVisuals.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = visuals.foreground, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = visuals.mutedForeground)
    }
}

@Composable
private fun RenameDeviceDialog(
    currentName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    var text by remember { mutableStateOf(currentName) }
    GlassBubbleDialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth().padding(22.dp)
        ) {
            Text("Renombrar dispositivo", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = visuals.foreground)
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 48) text = it },
                label = { Text("Nombre del dispositivo") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Cancelar", color = visuals.foreground) }
                Button(
                    onClick = { if (text.isNotBlank()) onSave(text) },
                    enabled = text.isNotBlank(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Guardar") }
            }
        }
    }
}

package com.example.auriculars

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SpatialAudio
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EqPresetsCatalog
import com.example.data.EqualizerStateConfig
import com.example.data.EssntUiState

private enum class AuricularsView {
    AUTO,
    SELECTOR,
    DASHBOARD,
    SOUND_EFFECTS,
    GESTURES,
    ADVANCED,
    SUPPORT
}

/**
 * MY AURICULARS — Advanced Headphone Control Center (Pure White 3D Minimalist UI).
 * Top zone: 3D floating bubbles (device dashboard, L | Estuche | R battery, real audio controls).
 * Bottom zone: completely flat configuration rows without shadows or relief.
 */
@Composable
fun MyAuricularsScreen(
    state: EssntUiState,
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenGesturesManager: () -> Unit,
    onUpdateEqConfig: ((EqualizerStateConfig) -> EqualizerStateConfig) -> Unit,
    onSelectEqPreset: (String) -> Unit
) {
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf(AuricularsSnapshot()) }
    var permissionDeniedOnce by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableStateOf(0) }
    var viewMode by remember { mutableStateOf(AuricularsView.AUTO) }
    var selectedDeviceId by remember { mutableStateOf<String?>(null) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val allGranted = result.values.all { it }
        permissionDeniedOnce = !allGranted
        refreshTick++
    }

    // Real-time BroadcastReceiver for battery & connection updates without polling loops
    DisposableEffect(context) {
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED")
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refreshTick++
            }
        }
        runCatching { context.registerReceiver(receiver, filter) }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    LaunchedEffect(refreshTick) {
        HeadphoneManager.loadSnapshot(context) { loaded ->
            snapshot = loaded
            // Automatic smart routing (Case A / B / C)
            if (viewMode == AuricularsView.AUTO) {
                when {
                    loaded.connectedDevices.size == 1 -> {
                        selectedDeviceId = loaded.connectedDevices.first().id
                        viewMode = AuricularsView.DASHBOARD
                    }
                    loaded.devices.size > 1 -> {
                        val remembered = loaded.lastSelectedAddress?.let { addr ->
                            loaded.devices.firstOrNull { it.address == addr }
                        }
                        if (remembered != null && remembered.isConnected && loaded.connectedDevices.size == 1) {
                            selectedDeviceId = remembered.id
                            viewMode = AuricularsView.DASHBOARD
                        } else {
                            viewMode = AuricularsView.SELECTOR
                        }
                    }
                    loaded.devices.size == 1 -> {
                        selectedDeviceId = loaded.devices.first().id
                        viewMode = AuricularsView.DASHBOARD
                    }
                }
            }
        }
    }

    val activeDevice: HeadphoneDeviceInfo? = remember(snapshot, selectedDeviceId) {
        snapshot.devices.firstOrNull { it.id == selectedDeviceId }
            ?: snapshot.connectedDevices.firstOrNull()
            ?: snapshot.devices.firstOrNull()
    }

    val handleBack: () -> Unit = {
        when (viewMode) {
            AuricularsView.SOUND_EFFECTS,
            AuricularsView.GESTURES,
            AuricularsView.ADVANCED,
            AuricularsView.SUPPORT -> viewMode = AuricularsView.DASHBOARD
            AuricularsView.DASHBOARD -> {
                if (snapshot.devices.size > 1) viewMode = AuricularsView.SELECTOR else onBack()
            }
            AuricularsView.SELECTOR, AuricularsView.AUTO -> onBack()
        }
    }

    BackHandler(onBack = handleBack)

    val titleText = when (viewMode) {
        AuricularsView.SOUND_EFFECTS -> "Efectos de Sonido"
        AuricularsView.GESTURES -> "Gestos"
        AuricularsView.ADVANCED -> "Ajustes Avanzados"
        AuricularsView.SUPPORT -> "Ayuda y Soporte"
        AuricularsView.SELECTOR -> "Mis Dispositivos"
        else -> "My Auriculars"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AuricularsPalette.PureWhite)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Clean flat pure-white header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            IconButton(
                onClick = handleBack,
                modifier = Modifier.testTag("auriculars_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Atrás",
                    tint = AuricularsPalette.InkPrimary
                )
            }
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                ),
                color = AuricularsPalette.InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (viewMode == AuricularsView.DASHBOARD && snapshot.devices.size > 1) {
                TextButton(onClick = { viewMode = AuricularsView.SELECTOR }) {
                    Text(
                        "Cambiar",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = AuricularsPalette.InkPrimary
                    )
                }
            }
            IconButton(
                onClick = { refreshTick++ },
                modifier = Modifier.testTag("auriculars_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Actualizar estado",
                    tint = AuricularsPalette.InkPrimary
                )
            }
        }

        when {
            // Permission rationale screen (API 31+)
            !snapshot.hasConnectPermission -> {
                PermissionRationaleView(
                    deniedOnce = permissionDeniedOnce,
                    onRequestPermission = {
                        val perms = HeadphoneManager.requiredPermissions()
                        if (perms.isNotEmpty()) permLauncher.launch(perms)
                    },
                    onOpenSettings = { HeadphoneManager.openAppSettings(context) }
                )
            }

            // Sub-panels
            viewMode == AuricularsView.SOUND_EFFECTS && activeDevice != null -> {
                SoundEffectsPanel(
                    state = state,
                    device = activeDevice,
                    onUpdateEqConfig = onUpdateEqConfig,
                    onSelectPreset = onSelectEqPreset,
                    onOpenFullEq = onOpenEqualizer
                )
            }

            viewMode == AuricularsView.GESTURES && activeDevice != null -> {
                GesturesPanel(
                    device = activeDevice,
                    onOpenAppGestures = onOpenGesturesManager
                )
            }

            viewMode == AuricularsView.ADVANCED && activeDevice != null -> {
                AdvancedSettingsPanel(
                    device = activeDevice,
                    onOpenBluetoothSettings = { HeadphoneManager.openBluetoothSettings(context) },
                    onAttemptReconnect = { HeadphoneManager.attemptReconnect(context, activeDevice) }
                )
            }

            viewMode == AuricularsView.SUPPORT -> {
                HelpAndSupportPanel(
                    snapshot = snapshot,
                    device = activeDevice,
                    onRefresh = { refreshTick++ },
                    onOpenBluetoothSettings = { HeadphoneManager.openBluetoothSettings(context) }
                )
            }

            // Case B: Multiple devices selector
            viewMode == AuricularsView.SELECTOR -> {
                DeviceSelectorView(
                    devices = snapshot.devices,
                    lastSelectedAddress = snapshot.lastSelectedAddress,
                    onSelectDevice = { dev ->
                        selectedDeviceId = dev.id
                        HeadphoneManager.saveLastSelectedAddress(context, dev.address)
                        viewMode = AuricularsView.DASHBOARD
                    },
                    onOpenBluetoothSettings = { HeadphoneManager.openBluetoothSettings(context) }
                )
            }

            // Case A / D: Device Dashboard
            viewMode == AuricularsView.DASHBOARD && activeDevice != null -> {
                DeviceDashboardView(
                    device = activeDevice,
                    onAttemptReconnect = {
                        HeadphoneManager.attemptReconnect(context, activeDevice)
                    },
                    onOpenSoundSettings = { HeadphoneManager.openSystemSoundSettings(context) },
                    onOpenBluetoothSettings = { HeadphoneManager.openBluetoothSettings(context) },
                    onOpenEffects = { viewMode = AuricularsView.SOUND_EFFECTS },
                    onOpenGestures = { viewMode = AuricularsView.GESTURES },
                    onOpenAdvanced = { viewMode = AuricularsView.ADVANCED },
                    onOpenSupport = { viewMode = AuricularsView.SUPPORT }
                )
            }

            // Case C: Empty state (no compatible/connected devices)
            else -> {
                EmptyAuricularsView(
                    bluetoothEnabled = snapshot.bluetoothEnabled,
                    onScan = {
                        val perms = HeadphoneManager.requiredPermissions()
                        if (!HeadphoneManager.hasScanPermission(context) && perms.isNotEmpty()) {
                            permLauncher.launch(perms)
                        } else {
                            refreshTick++
                        }
                    },
                    onOpenBluetoothSettings = { HeadphoneManager.openBluetoothSettings(context) }
                )
            }
        }
    }
}

@Composable
private fun PermissionRationaleView(
    deniedOnce: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp)
    ) {
        Auricular3DBubble(
            cornerRadius = 32.dp,
            elevation = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(26.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bluetooth,
                    contentDescription = null,
                    tint = AuricularsPalette.InkPrimary,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = "Permiso de Dispositivos Cercanos",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AuricularsPalette.InkPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (deniedOnce) {
                        "Sin permiso de Bluetooth, My Auriculars no puede leer el nombre, estado de conexión ni batería real de tus auriculares. Puedes otorgarlo desde los ajustes del sistema."
                    } else {
                        "VIBEATS necesita permiso para detectar tus auriculares Bluetooth vinculados, mostrar su estado real de conexión y consultar la batería reportada por el dispositivo."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AuricularsPalette.InkSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = if (deniedOnce) onOpenSettings else onRequestPermission,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AuricularsPalette.InkPrimary,
                        contentColor = AuricularsPalette.PureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("auriculars_request_permission_button")
                ) {
                    Text(
                        if (deniedOnce) "Abrir ajustes de la app" else "Permitir Bluetooth",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyAuricularsView(
    bluetoothEnabled: Boolean,
    onScan: () -> Unit,
    onOpenBluetoothSettings: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp)
    ) {
        Auricular3DBubble(
            cornerRadius = 32.dp,
            elevation = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp)
            ) {
                Icon(
                    imageVector = if (bluetoothEnabled) Icons.Rounded.Headphones else Icons.Rounded.BluetoothDisabled,
                    contentDescription = null,
                    tint = AuricularsPalette.InkPrimary,
                    modifier = Modifier.size(54.dp)
                )
                Text(
                    text = if (bluetoothEnabled) "Sin auriculares conectados" else "Bluetooth desactivado",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AuricularsPalette.InkPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (bluetoothEnabled) {
                        "Conecta o vincula unos auriculares inalámbricos para ver su batería real y personalizar el audio."
                    } else {
                        "Activa Bluetooth en tu teléfono para detectar tus auriculares vinculados."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AuricularsPalette.InkSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onScan,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AuricularsPalette.InkPrimary,
                        contentColor = AuricularsPalette.PureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("auriculars_scan_button")
                ) {
                    Text("Buscar dispositivos")
                }
                OutlinedButton(
                    onClick = onOpenBluetoothSettings,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        "Dispositivos vinculados del sistema",
                        color = AuricularsPalette.InkPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceSelectorView(
    devices: List<HeadphoneDeviceInfo>,
    lastSelectedAddress: String?,
    onSelectDevice: (HeadphoneDeviceInfo) -> Unit,
    onOpenBluetoothSettings: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Selecciona el dispositivo que deseas administrar.",
                style = MaterialTheme.typography.bodyMedium,
                color = AuricularsPalette.InkSecondary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        items(devices.size) { index ->
            val dev = devices[index]
            val isLast = !lastSelectedAddress.isNullOrBlank() && dev.address == lastSelectedAddress
            Auricular3DBubble(
                cornerRadius = 24.dp,
                elevation = 12.dp,
                onClick = { onSelectDevice(dev) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auriculars_device_item_$index")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(AuricularsPalette.SoftSurface)
                            .border(1.dp, AuricularsPalette.HairlineBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = deviceIconFor(dev.deviceType),
                            contentDescription = null,
                            tint = if (dev.isConnected) AuricularsPalette.InkPrimary else AuricularsPalette.InkTertiary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = dev.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AuricularsPalette.InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = dev.modelLabel + if (isLast) " · Último elegido" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = AuricularsPalette.InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        AuricularsStatusChip(
                            text = when {
                                dev.isActiveOutput -> "Salida activa"
                                dev.isConnected -> "Conectado"
                                else -> "Desconectado"
                            },
                            active = dev.isConnected
                        )
                    }
                }
            }
        }
        item {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onOpenBluetoothSettings,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Administrar en Bluetooth del sistema", color = AuricularsPalette.InkPrimary)
            }
        }
    }
}

@Composable
private fun DeviceDashboardView(
    device: HeadphoneDeviceInfo,
    onAttemptReconnect: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenEffects: () -> Unit,
    onOpenGestures: () -> Unit,
    onOpenAdvanced: () -> Unit,
    onOpenSupport: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 36.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(AuricularsPalette.PureWhite)
    ) {
        // ZONE 1: 3D Device Hero Bubble
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Auricular3DBubble(
                    cornerRadius = 30.dp,
                    elevation = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp)
                    ) {
                        HeadphoneSilhouetteGraphic(
                            deviceType = device.deviceType,
                            isConnected = device.isConnected
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = device.name,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = AuricularsPalette.InkPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = device.modelLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = AuricularsPalette.InkSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AuricularsStatusChip(
                            text = when {
                                device.isActiveOutput -> "Conectado · Salida activa"
                                device.isConnected -> "Conectado"
                                else -> "Desconectado"
                            },
                            active = device.isConnected
                        )
                        if (!device.isConnected) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onAttemptReconnect,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AuricularsPalette.InkPrimary,
                                        contentColor = AuricularsPalette.PureWhite
                                    ),
                                    modifier = Modifier.height(44.dp)
                                ) {
                                    Text("Intentar conectar")
                                }
                                OutlinedButton(
                                    onClick = onOpenBluetoothSettings,
                                    shape = CircleShape,
                                    modifier = Modifier.height(44.dp)
                                ) {
                                    Text("Bluetooth", color = AuricularsPalette.InkPrimary)
                                }
                            }
                        }
                    }
                }

                // Exact 3-bubble Smart Battery Row: L | Estuche | R
                SmartBatteryRow(device = device)

                // ZONE 2: Dynamic real audio controls — ONLY shown when genuinely supported!
                if (device.capabilities.spatialAudio == CapabilityState.COMPATIBLE) {
                    Auricular3DBubble(
                        cornerRadius = 24.dp,
                        elevation = 12.dp,
                        onClick = onOpenSoundSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auriculars_spatial_audio_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(AuricularsPalette.SoftSurface)
                                    .border(1.dp, AuricularsPalette.HairlineBorder, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SpatialAudio,
                                    contentDescription = "Audio Espacial",
                                    tint = AuricularsPalette.InkPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Audio Espacial",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AuricularsPalette.InkPrimary
                                )
                                Text(
                                    text = buildString {
                                        append(if (device.spatialAudio.enabled) "Activo en sistema" else "Disponible en sistema")
                                        append(" · ")
                                        append(device.spatialAudio.immersiveLevelLabel)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AuricularsPalette.InkSecondary
                                )
                            }
                            Text(
                                text = if (device.spatialAudio.enabled) "ON" else "Ajustar",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (device.spatialAudio.enabled) AuricularsPalette.ConnectedDot else AuricularsPalette.InkPrimary
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(22.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .background(AuricularsPalette.HairlineBorder)
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        // ZONE 3: Completely FLAT configuration rows (NO shadows, NO relief)
        item {
            FlatSettingRow(
                icon = Icons.Outlined.GraphicEq,
                title = "Efectos de Sonido",
                subtitle = "Personaliza la experiencia de audio de tus auriculares",
                onClick = onOpenEffects,
                testTag = "auriculars_row_sound_effects"
            )
            FlatHairlineDivider()
            FlatSettingRow(
                icon = Icons.Outlined.TouchApp,
                title = "Gestos",
                subtitle = "Personaliza los controles de tus auriculares",
                onClick = onOpenGestures,
                testTag = "auriculars_row_gestures"
            )
            FlatHairlineDivider()
            FlatSettingRow(
                icon = Icons.Outlined.Settings,
                title = "Ajustes Avanzados",
                subtitle = "Códec, conexión, firmware reportado y compatibilidad",
                onClick = onOpenAdvanced,
                testTag = "auriculars_row_advanced"
            )
            FlatHairlineDivider()
            FlatSettingRow(
                icon = Icons.Outlined.HelpOutline,
                title = "Ayuda y Soporte",
                subtitle = "Diagnóstico de conexión, batería y audio en vivo",
                onClick = onOpenSupport,
                testTag = "auriculars_row_support"
            )
        }
    }
}

@Composable
private fun SoundEffectsPanel(
    state: EssntUiState,
    device: HeadphoneDeviceInfo,
    onUpdateEqConfig: ((EqualizerStateConfig) -> EqualizerStateConfig) -> Unit,
    onSelectPreset: (String) -> Unit,
    onOpenFullEq: () -> Unit
) {
    val eq = state.equalizerConfig
    val bands = eq.bandsDb
    val bassDb = bands.getOrNull(0) ?: 0f
    val midDb = bands.getOrNull(3) ?: 0f
    val trebleDb = bands.getOrNull(6) ?: 0f
    val presets = listOf("flat" to "Plano", "bass" to "Graves+", "vocal" to "Vocal", "electronic" to "Electrónica", "rock" to "Rock")

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Auricular3DBubble(cornerRadius = 22.dp, elevation = 10.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Procesamiento de audio de VIBEATS",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = AuricularsPalette.InkPrimary
                    )
                    Text(
                        text = "Estos ajustes aplican en tiempo real dentro de VIBEATS para ${device.name}, sin alterar el firmware ni otras aplicaciones.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AuricularsPalette.InkSecondary
                    )
                }
            }
        }
        item {
            Auricular3DBubble(cornerRadius = 24.dp, elevation = 12.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Perfiles rápidos", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = AuricularsPalette.InkPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        presets.take(3).forEach { (id, label) ->
                            val selected = eq.activePresetId == id
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) AuricularsPalette.InkPrimary else AuricularsPalette.SoftSurface)
                                    .border(1.dp, if (selected) AuricularsPalette.InkPrimary else AuricularsPalette.HairlineBorder, CircleShape)
                                    .clickable { onSelectPreset(id) }
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = if (selected) Color.White else AuricularsPalette.InkPrimary)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        presets.drop(3).forEach { (id, label) ->
                            val selected = eq.activePresetId == id
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) AuricularsPalette.InkPrimary else AuricularsPalette.SoftSurface)
                                    .border(1.dp, if (selected) AuricularsPalette.InkPrimary else AuricularsPalette.HairlineBorder, CircleShape)
                                    .clickable { onSelectPreset(id) }
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = if (selected) Color.White else AuricularsPalette.InkPrimary)
                            }
                        }
                    }
                }
            }
        }
        item {
            Auricular3DBubble(cornerRadius = 24.dp, elevation = 12.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EqQuickSlider("Graves (60 Hz)", bassDb) { v ->
                        onUpdateEqConfig { cfg ->
                            val updated = cfg.bandsDb.toMutableList()
                            if (updated.isNotEmpty()) updated[0] = v
                            if (updated.size > 1) updated[1] = v * 0.7f
                            cfg.copy(enabled = true, activePresetId = "custom", bandsDb = updated)
                        }
                    }
                    EqQuickSlider("Medios (1 kHz)", midDb) { v ->
                        onUpdateEqConfig { cfg ->
                            val updated = cfg.bandsDb.toMutableList()
                            if (updated.size > 3) updated[3] = v
                            cfg.copy(enabled = true, activePresetId = "custom", bandsDb = updated)
                        }
                    }
                    EqQuickSlider("Agudos (15 kHz)", trebleDb) { v ->
                        onUpdateEqConfig { cfg ->
                            val updated = cfg.bandsDb.toMutableList()
                            if (updated.size > 6) updated[6] = v
                            if (updated.size > 5) updated[5] = v * 0.7f
                            cfg.copy(enabled = true, activePresetId = "custom", bandsDb = updated)
                        }
                    }
                }
            }
        }
        item {
            Button(
                onClick = onOpenFullEq,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuricularsPalette.InkPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Abrir Ecualizador Pro de 7 bandas")
            }
        }
    }
}

@Composable
private fun EqQuickSlider(label: String, valueDb: Float, onChange: (Float) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = AuricularsPalette.InkPrimary)
            Text(String.format("%+.1f dB", valueDb), style = MaterialTheme.typography.bodySmall, color = AuricularsPalette.InkSecondary)
        }
        Slider(
            value = valueDb,
            onValueChange = onChange,
            valueRange = -12f..12f,
            colors = SliderDefaults.colors(
                thumbColor = AuricularsPalette.InkPrimary,
                activeTrackColor = AuricularsPalette.InkPrimary,
                inactiveTrackColor = AuricularsPalette.HairlineBorder
            )
        )
    }
}

@Composable
private fun GesturesPanel(
    device: HeadphoneDeviceInfo,
    onOpenAppGestures: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Auricular3DBubble(cornerRadius = 24.dp, elevation = 12.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Gestos de hardware no expuestos",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AuricularsPalette.InkPrimary
                )
                Text(
                    text = "Android Bluetooth estándar no permite a apps externas reprogramar toques propietarios de ${device.name}. Para no mostrar controles ficticios, la reasignación de toques del auricular permanece desactivada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AuricularsPalette.InkSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Los botones multimedia estándar (Reproducir / Pausar / Siguiente / Anterior) sí funcionan automáticamente con VIBEATS.",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = AuricularsPalette.InkPrimary
                )
            }
        }
        OutlinedButton(
            onClick = onOpenAppGestures,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Configurar gestos táctiles dentro de VIBEATS", color = AuricularsPalette.InkPrimary)
        }
    }
}

@Composable
private fun AdvancedSettingsPanel(
    device: HeadphoneDeviceInfo,
    onOpenBluetoothSettings: () -> Unit,
    onAttemptReconnect: () -> Unit
) {
    var showUnpairInfo by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(vertical = 8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Auricular3DBubble(cornerRadius = 24.dp, elevation = 12.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Información real del dispositivo", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = AuricularsPalette.InkPrimary)
                        InfoLine("Nombre", device.name)
                        InfoLine("Tipo", device.modelLabel)
                        InfoLine("Estado", device.profileSummary.ifBlank { if (device.isConnected) "Conectado" else "Desconectado" })
                        device.maskedAddress?.let { InfoLine("Dirección", it) }
                        InfoLine("Códec Bluetooth", device.codecLabel ?: "No reportado por el sistema")
                        device.sampleRateHz?.let { InfoLine("Frecuencia", "${it / 1000.0} kHz") }
                        device.bitsPerSample?.let { InfoLine("Profundidad", "$it-bit") }
                        InfoLine("Firmware", device.firmwareVersion ?: "No expuesto por el fabricante")
                    }
                }
                Auricular3DBubble(cornerRadius = 24.dp, elevation = 10.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Matriz de compatibilidad real", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = AuricularsPalette.InkPrimary)
                        InfoLine("Batería global", device.capabilities.batteryOverall.label)
                        InfoLine("Batería L / R / Estuche", "${device.capabilities.batteryLeft.label} · ${device.capabilities.batteryRight.label} · ${device.capabilities.batteryCase.label}")
                        InfoLine("Audio Espacial (OS)", device.capabilities.spatialAudio.label)
                        InfoLine("Cancelación de ruido (ANC)", device.capabilities.anc.label)
                        InfoLine("Modo Transparencia", device.capabilities.transparency.label)
                        InfoLine("Ecualizador VIBEATS", device.capabilities.vibeatsEqualizer.label)
                        InfoLine("Gestos del fabricante", device.capabilities.vendorGestures.label)
                    }
                }
            }
        }
        item {
            Spacer(modifier = Modifier.height(10.dp))
            FlatSettingRow(
                icon = Icons.Rounded.Bluetooth,
                title = "Abrir Bluetooth del sistema",
                subtitle = "Gestionar vinculación, perfil de audio o desvincular",
                onClick = onOpenBluetoothSettings
            )
            FlatHairlineDivider()
            if (!device.isConnected) {
                FlatSettingRow(
                    icon = Icons.Rounded.Refresh,
                    title = "Intentar reconectar",
                    subtitle = "Solicitar conexión A2DP al dispositivo vinculado",
                    onClick = onAttemptReconnect
                )
                FlatHairlineDivider()
            }
            FlatSettingRow(
                icon = Icons.Outlined.Settings,
                title = "Eliminar vínculo",
                subtitle = "Se realiza desde los ajustes seguros de Android",
                onClick = { showUnpairInfo = true }
            )
        }
    }

    if (showUnpairInfo) {
        AlertDialog(
            onDismissRequest = { showUnpairInfo = false },
            containerColor = AuricularsPalette.PureWhite,
            title = { Text("Desvincular ${device.name}", color = AuricularsPalette.InkPrimary) },
            text = { Text("Android protege la eliminación de vínculos Bluetooth. Puedes desvincular este equipo de forma segura en Ajustes de Bluetooth del sistema.", color = AuricularsPalette.InkSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showUnpairInfo = false
                    onOpenBluetoothSettings()
                }) {
                    Text("Abrir Bluetooth", color = AuricularsPalette.InkPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnpairInfo = false }) {
                    Text("Cancelar", color = AuricularsPalette.InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun HelpAndSupportPanel(
    snapshot: AuricularsSnapshot,
    device: HeadphoneDeviceInfo?,
    onRefresh: () -> Unit,
    onOpenBluetoothSettings: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Auricular3DBubble(cornerRadius = 24.dp, elevation = 12.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Diagnóstico en vivo", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = AuricularsPalette.InkPrimary)
                    InfoLine("Bluetooth del teléfono", if (snapshot.bluetoothEnabled) "Encendido" else "Apagado")
                    InfoLine("Permiso BLUETOOTH_CONNECT", if (snapshot.hasConnectPermission) "Concedido" else "Pendiente")
                    InfoLine("Dispositivos detectados", "${snapshot.devices.size} (${snapshot.connectedDevices.size} conectados)")
                    InfoLine("Audio Espacial Android", snapshot.spatialAudio.immersiveLevelLabel)
                    if (device != null) {
                        InfoLine("Batería reportada", device.battery?.let { "Sí (${it.overallPercent ?: it.leftPercent ?: "--"}%)" } ?: "No informada por el auricular")
                    }
                }
            }
        }
        item {
            Auricular3DBubble(cornerRadius = 24.dp, elevation = 10.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Guía rápida", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = AuricularsPalette.InkPrimary)
                    GuideLine("¿Por qué no aparece el estuche o L/R?", "Algunos fabricantes solo envían un porcentaje global por Bluetooth clásico. Solo Fast Pair / TWS compatibles exponen L, R y estuche por separado.")
                    GuideLine("¿Por qué no aparecen ANC o Transparencia?", "Esos modos requieren protocolos privados del fabricante. My Auriculars nunca simula botones que no controlen el hardware real.")
                    GuideLine("Latencia o desfase de audio", "Si notas retraso, revisa la salida activa en Bluetooth y cambia el códec en las opciones del sistema si tu teléfono lo permite.")
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onRefresh,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = AuricularsPalette.InkPrimary, contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Volver a probar")
                }
                OutlinedButton(
                    onClick = onOpenBluetoothSettings,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Bluetooth", color = AuricularsPalette.InkPrimary)
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = AuricularsPalette.InkSecondary, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = AuricularsPalette.InkPrimary,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun GuideLine(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = AuricularsPalette.InkPrimary)
        Text(body, style = MaterialTheme.typography.bodySmall, color = AuricularsPalette.InkSecondary)
    }
}

package com.example.audio

import android.Manifest
import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.DynamicsProcessing
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.data.AppStorageBreakdown
import com.example.data.EssntUiState
import com.example.data.RegisteredDeviceRecord
import com.example.data.formatStorageBytes
import java.util.UUID

data class AndroidPermissionStatus(
    val id: String,
    val title: String,
    val detail: String,
    val granted: Boolean,
    val isRuntimePermission: Boolean
)

data class ComponentDiagnosticRow(
    val name: String,
    val status: String,
    val healthy: Boolean,
    val detail: String
)

data class SystemDiagnosticsSnapshot(
    val generatedAtMs: Long,
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val apiLevel: Int,
    val abis: String,
    val networkTransport: String,
    val activeAudioOutput: String,
    val notificationsEnabled: Boolean,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val storageBreakdown: AppStorageBreakdown,
    val components: List<ComponentDiagnosticRow>
) {
    fun toShareableReport(): String = buildString {
        appendLine("VIBEATS ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) — Diagnóstico Técnico")
        appendLine("Dispositivo: $manufacturer $model · Android $androidVersion (API $apiLevel)")
        appendLine("Arquitectura ABI: $abis")
        appendLine("Red activa: $networkTransport")
        appendLine("Salida de audio activa: $activeAudioOutput")
        appendLine("Notificaciones del sistema: ${if (notificationsEnabled) "Permitidas" else "Desactivadas"}")
        if (totalRamMb > 0) {
            appendLine("Memoria RAM: ${availableRamMb} MB libres de ${totalRamMb} MB")
        }
        appendLine("Almacenamiento VIBEATS: ${formatStorageBytes(storageBreakdown.totalBytes)}")
        appendLine("  - Descargas offline: ${formatStorageBytes(storageBreakdown.downloadsBytes)}")
        appendLine("  - Caché letras/API: ${formatStorageBytes(storageBreakdown.lyricsCacheBytes)}")
        appendLine("  - Caché imágenes: ${formatStorageBytes(storageBreakdown.imageCacheBytes)}")
        appendLine("  - Temporales/CodeCache: ${formatStorageBytes(storageBreakdown.tempFilesBytes)}")
        appendLine("  - Datos locales y preferencias: ${formatStorageBytes(storageBreakdown.appDataBytes)}")
        appendLine("Estado de componentes:")
        components.forEach { c ->
            appendLine("  [${if (c.healthy) "OK" else "ATENCIÓN"}] ${c.name}: ${c.status} — ${c.detail}")
        }
    }
}

/**
 * Monitors real hardware audio route changes:
 * - ACTION_AUDIO_BECOMING_NOISY when headphones or Bluetooth disconnect -> notifies callback to pause.
 * - AudioDeviceCallback when external audio output connects -> notifies callback to optionally resume.
 */
class HardwareAudioRouteMonitor(
    private val context: Context,
    private val onAudioBecomingNoisy: () -> Unit,
    private val onExternalOutputConnected: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private var registered = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private var audioManager: AudioManager? = null
    private var deviceCallback: AudioDeviceCallback? = null

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                onAudioBecomingNoisy()
            }
        }
    }

    fun start() {
        if (registered) return
        registered = true
        runCatching {
            val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.registerReceiver(noisyReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                appContext.registerReceiver(noisyReceiver, filter)
            }
        }
        runCatching {
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audioManager = am
            var initialSnapshotDone = false
            val cb = object : AudioDeviceCallback() {
                override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                    if (!initialSnapshotDone) {
                        initialSnapshotDone = true
                        return
                    }
                    val external = addedDevices.firstOrNull { dev ->
                        dev.isSink && dev.type in setOf(
                            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                            AudioDeviceInfo.TYPE_WIRED_HEADSET,
                            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                            AudioDeviceInfo.TYPE_USB_HEADSET,
                            AudioDeviceInfo.TYPE_USB_DEVICE
                        )
                    }
                    if (external != null) {
                        val name = external.productName?.toString()?.trim().orEmpty()
                            .ifBlank { "Auriculares / Audio externo" }
                        onExternalOutputConnected(name)
                    }
                }
            }
            deviceCallback = cb
            am?.registerAudioDeviceCallback(cb, mainHandler)
        }
    }

    fun stop() {
        if (!registered) return
        registered = false
        runCatching { appContext.unregisterReceiver(noisyReceiver) }
        runCatching {
            deviceCallback?.let { audioManager?.unregisterAudioDeviceCallback(it) }
        }
        deviceCallback = null
    }
}

object SystemDeviceHelper {
    fun buildCurrentDeviceRecord(
        existingId: String?,
        existingCustomName: String?,
        existingRegisteredAt: Long?
    ): RegisteredDeviceRecord {
        val now = System.currentTimeMillis()
        val id = existingId?.takeIf { it.isNotBlank() } ?: "dev-${UUID.randomUUID()}"
        val manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }.ifBlank { "Android" }
        val model = Build.MODEL.orEmpty().ifBlank { "Dispositivo" }
        val defaultName = if (model.startsWith(manufacturer, ignoreCase = true)) model else "$manufacturer $model"
        return RegisteredDeviceRecord(
            id = id,
            customName = existingCustomName?.takeIf { it.isNotBlank() } ?: defaultName,
            manufacturer = manufacturer,
            model = model,
            osVersion = "Android ${Build.VERSION.RELEASE}",
            sdkInt = Build.VERSION.SDK_INT,
            appVersion = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            registeredAtMs = existingRegisteredAt ?: now,
            lastActiveAtMs = now,
            isCurrentDevice = true,
            isAuthorized = true
        )
    }

    fun inspectPermissions(context: Context): List<AndroidPermissionStatus> {
        val out = mutableListOf<AndroidPermissionStatus>()
        val notifEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val notifPermGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            notifEnabled
        }
        out.add(
            AndroidPermissionStatus(
                id = "notifications",
                title = "Notificaciones multimedia y avisos",
                detail = if (notifEnabled && notifPermGranted) "Habilitado para controles y avisos" else "Bloqueado en el sistema",
                granted = notifEnabled && notifPermGranted,
                isRuntimePermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            )
        )

        val btGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else true
        out.add(
            AndroidPermissionStatus(
                id = "bluetooth",
                title = "Bluetooth y batería de auriculares",
                detail = if (btGranted) "Acceso activo para salidas y TWS" else "Requiere permiso Dispositivos cercanos",
                granted = btGranted,
                isRuntimePermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            )
        )

        val mediaAudioGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
        out.add(
            AndroidPermissionStatus(
                id = "local_audio",
                title = "Biblioteca de audio local",
                detail = if (mediaAudioGranted) "Lectura concedida (y selector Photo/Document Picker activo)" else "Puedes importar archivos vía selector seguro sin permiso amplio",
                granted = mediaAudioGranted,
                isRuntimePermission = true
            )
        )

        val canInstallApk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else true
        out.add(
            AndroidPermissionStatus(
                id = "install_apk",
                title = "Instalador oficial VIBEATS Updater",
                detail = if (canInstallApk) "Permitido para actualizar APK verificado por SHA-256" else "Pendiente de aprobar en Ajustes si usas el actualizador",
                granted = canInstallApk,
                isRuntimePermission = false
            )
        )
        return out
    }

    fun openAppDetailsSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openAppNotificationSettings(context: Context) {
        val launched = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            } else false
        }.getOrDefault(false)
        if (!launched) openAppDetailsSettings(context)
    }

    fun detectNetworkTransport(context: Context): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return "Desconocida"
        val net = cm.activeNetwork ?: return "Sin conexión"
        val caps = cm.getNetworkCapabilities(net) ?: return "Sin red activa"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi conectado"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Datos móviles"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Conectado"
        }
    }

    fun collectDiagnostics(
        context: Context,
        state: EssntUiState,
        breakdown: AppStorageBreakdown
    ): SystemDiagnosticsSnapshot {
        val outputs = AudioOutputManager.getActiveAudioOutputs(context)
        val activeOutput = outputs.firstOrNull { it.isActiveOutput }?.name ?: "Altavoz integrado"
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        runCatching { am?.getMemoryInfo(memInfo) }
        val totalRam = if (memInfo.totalMem > 0L) memInfo.totalMem / (1024L * 1024L) else 0L
        val availRam = if (memInfo.availMem > 0L) memInfo.availMem / (1024L * 1024L) else 0L

        val net = detectNetworkTransport(context)
        val notifOk = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val hasDp = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        val dpDetail = if (hasDp) {
            runCatching {
                DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2, true, 7, true, 3, false, 0, true
                ).build()
                "DynamicsProcessing (7 bandas + MBC + Limitador) compatible"
            }.getOrElse { "DynamicsProcessing no disponible en HAL · Respaldo Equalizer/Loudness activo" }
        } else {
            "API ${Build.VERSION.SDK_INT}: respaldo Equalizer + LoudnessEnhancer"
        }

        val components = listOf(
            ComponentDiagnosticRow(
                name = "Motor DSP y Ecualizador",
                status = if (hasDp) "DynamicsProcessing activo" else "Compatibilidad API <28",
                healthy = true,
                detail = dpDetail
            ),
            ComponentDiagnosticRow(
                name = "Amplificador Online (YouTube)",
                status = if (state.activeYouTubeTrack != null && state.playing) "Amplificando sesión online" else "En espera",
                healthy = true,
                detail = "Solo aplica ganancia digital a pistas online con techo -0.6 dBFS"
            ),
            ComponentDiagnosticRow(
                name = "Reproducción local y Offline",
                status = "${state.localTracks.size} pistas · ${state.downloadedPlaylists.size} descargas",
                healthy = true,
                detail = "Motor MediaPlayer aislado con balance y fundido cruzado"
            ),
            ComponentDiagnosticRow(
                name = "Letras LRCLIB + YouTube API",
                status = if (net == "Sin conexión") "Modo offline" else "Conectividad lista ($net)",
                healthy = net != "Sin conexión",
                detail = "${state.lyricsMap.size} letras en caché · ${state.dashboardApis.count { it.connected }} APIs extra"
            ),
            ComponentDiagnosticRow(
                name = "Sincronización Firebase / Google",
                status = if (state.isSignedInWithGoogle) "Conectada (${state.googleAuthEmail.orEmpty()})" else "Solo almacenamiento local",
                healthy = true,
                detail = if (state.isSignedInWithGoogle) "Perfil y bibliotecas sincronizados" else "Inicia sesión para respaldo en la nube"
            )
        )

        return SystemDiagnosticsSnapshot(
            generatedAtMs = System.currentTimeMillis(),
            manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }.ifBlank { "Android" },
            model = Build.MODEL.orEmpty().ifBlank { "Dispositivo" },
            androidVersion = Build.VERSION.RELEASE,
            apiLevel = Build.VERSION.SDK_INT,
            abis = Build.SUPPORTED_ABIS.joinToString(", ").ifBlank { "ARM" },
            networkTransport = net,
            activeAudioOutput = activeOutput,
            notificationsEnabled = notifOk,
            totalRamMb = totalRam,
            availableRamMb = availRam,
            storageBreakdown = breakdown,
            components = components
        )
    }
}

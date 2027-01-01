package com.example.auriculars

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.Spatializer
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.audio.AudioDeviceKind
import com.example.audio.AudioOutputManager
import com.example.audio.DeviceBatteryInfo
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Compatibility-first Bluetooth & Audio detection engine for My Auriculars.
 * Reads ONLY genuine Android platform metadata, profile states, and OS APIs.
 * Never fabricates battery levels, codecs, firmware versions, or proprietary ANC controls.
 */
object HeadphoneManager {
    private const val PREFS_NAME = "vibeats_my_auriculars"
    private const val KEY_LAST_DEVICE_ADDR = "last_selected_device_address"

    // Standard Android BluetoothDevice metadata keys (API 29+)
    private const val METADATA_HARDWARE_VERSION = 3
    private const val METADATA_SOFTWARE_VERSION = 4
    private const val METADATA_IS_UNTETHERED_HEADSET = 6
    private const val METADATA_MAIN_CHARGING = 13
    private const val METADATA_UNTETHERED_LEFT_CHARGING = 14
    private const val METADATA_UNTETHERED_RIGHT_CHARGING = 15

    fun hasConnectPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasScanPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            emptyArray()
        }
    }

    fun getLastSelectedAddress(context: Context): String? {
        return runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LAST_DEVICE_ADDR, null)
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun saveLastSelectedAddress(context: Context, address: String?) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .apply {
                    if (address.isNullOrBlank()) remove(KEY_LAST_DEVICE_ADDR)
                    else putString(KEY_LAST_DEVICE_ADDR, address)
                }
                .apply()
        }
    }

    fun maskMacAddress(address: String?): String? {
        if (address.isNullOrBlank()) return null
        val parts = address.split(":")
        if (parts.size != 6) return address.takeLast(5)
        return "••:••:••:${parts[3]}:${parts[4]}:${parts[5]}"
    }

    fun querySpatialAudioStatus(context: Context): SpatialAudioStatus {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return SpatialAudioStatus(
                supportedByPlatform = false,
                availableForOutput = false,
                enabled = false,
                headTrackerAvailable = false,
                immersiveLevelLabel = "Requiere Android 13+"
            )
        }
        return runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return SpatialAudioStatus()
            val spatializer = am.spatializer
            val level = spatializer.immersiveAudioLevel
            val levelLabel = when (level) {
                Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_MULTICHANNEL -> "Multicanal real"
                Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_NONE -> "No compatible en esta salida"
                else -> "Audio espacial compatible"
            }
            val supported = level != Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_NONE
            val available = supported && spatializer.isAvailable
            SpatialAudioStatus(
                supportedByPlatform = supported,
                availableForOutput = available,
                enabled = spatializer.isEnabled,
                headTrackerAvailable = if (supported) runCatching { spatializer.isHeadTrackerAvailable }.getOrDefault(false) else false,
                immersiveLevelLabel = levelLabel
            )
        }.getOrElse {
            SpatialAudioStatus(immersiveLevelLabel = "No disponible")
        }
    }

    /**
     * Attempts to open Android's native Spatial Audio / Sound settings screen so the user
     * can toggle platform-managed spatialization (third-party apps cannot hold
     * MODIFY_DEFAULT_AUDIO_EFFECTS).
     */
    fun openSystemSoundSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_SOUND_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openBluetoothSettings(context: Context) {
        AudioOutputManager.openBluetoothSettings(context)
    }

    fun openAppSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun attemptReconnect(context: Context, device: HeadphoneDeviceInfo) {
        if (!device.address.isNullOrBlank()) {
            AudioOutputManager.connectPairedDevice(context, device.address)
        } else {
            openBluetoothSettings(context)
        }
    }

    @SuppressLint("MissingPermission")
    fun loadSnapshot(
        context: Context,
        onResult: (AuricularsSnapshot) -> Unit
    ) {
        val hasConnect = hasConnectPermission(context)
        val hasScan = hasScanPermission(context)
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter? = runCatching { btManager?.adapter }.getOrNull()
        val btSupported = adapter != null
        val btEnabled = runCatching { adapter?.isEnabled == true }.getOrDefault(false)
        val spatialStatus = querySpatialAudioStatus(context)
        val lastAddr = getLastSelectedAddress(context)

        // Always inspect active wired/USB/BT audio outputs via AudioManager (zero extra permission needed)
        val activeOutputs = AudioOutputManager.getActiveAudioOutputs(context)
            .filter { it.kind != AudioDeviceKind.PHONE_SPEAKER }
        val activeNamesLower = activeOutputs.map { it.name.lowercase(Locale.ROOT) }.toSet()

        if (!hasConnect || adapter == null || !btEnabled) {
            // Surface wired/USB or generic active BT output without violating Bluetooth permissions
            val fallbackDevices = activeOutputs.map { out ->
                val type = when (out.kind) {
                    AudioDeviceKind.WIRED -> HeadphoneDeviceType.WIRED
                    AudioDeviceKind.USB -> HeadphoneDeviceType.USB
                    AudioDeviceKind.BLUETOOTH_SPEAKER -> HeadphoneDeviceType.BLUETOOTH_SPEAKER
                    else -> HeadphoneDeviceType.TWS_EARBUDS
                }
                val caps = HeadphoneCapabilities(
                    batteryOverall = if (!hasConnect && out.kind == AudioDeviceKind.BLUETOOTH) CapabilityState.PERMISSION_REQUIRED else CapabilityState.UNSUPPORTED,
                    batteryLeft = if (!hasConnect && out.kind == AudioDeviceKind.BLUETOOTH) CapabilityState.PERMISSION_REQUIRED else CapabilityState.UNSUPPORTED,
                    batteryRight = if (!hasConnect && out.kind == AudioDeviceKind.BLUETOOTH) CapabilityState.PERMISSION_REQUIRED else CapabilityState.UNSUPPORTED,
                    batteryCase = if (!hasConnect && out.kind == AudioDeviceKind.BLUETOOTH) CapabilityState.PERMISSION_REQUIRED else CapabilityState.UNSUPPORTED,
                    spatialAudio = if (spatialStatus.availableForOutput && out.isActiveOutput) CapabilityState.COMPATIBLE else CapabilityState.UNSUPPORTED,
                    vibeatsEqualizer = CapabilityState.COMPATIBLE,
                    codecInfo = CapabilityState.UNKNOWN,
                    connectionManagement = if (out.kind == AudioDeviceKind.BLUETOOTH) CapabilityState.PERMISSION_REQUIRED else CapabilityState.UNAVAILABLE
                )
                HeadphoneDeviceInfo(
                    id = out.id,
                    name = out.name,
                    modelLabel = type.displayLabel,
                    deviceType = type,
                    isConnected = out.isConnected,
                    isActiveOutput = out.isActiveOutput,
                    profileSummary = out.subtitle,
                    battery = out.battery,
                    spatialAudio = spatialStatus,
                    capabilities = caps
                )
            }
            onResult(
                AuricularsSnapshot(
                    hasConnectPermission = hasConnect,
                    hasScanPermission = hasScan,
                    bluetoothSupported = btSupported,
                    bluetoothEnabled = btEnabled,
                    devices = fallbackDevices,
                    connectedDevices = fallbackDevices.filter { it.isConnected },
                    lastSelectedAddress = lastAddr,
                    spatialAudio = spatialStatus,
                    lastUpdatedAtMs = System.currentTimeMillis()
                )
            )
            return
        }

        val bonded = runCatching { adapter.bondedDevices.orEmpty() }.getOrDefault(emptySet())
        val audioBonded = bonded.filter { isLikelyAudioDevice(it) }

        if (audioBonded.isEmpty() && activeOutputs.isEmpty()) {
            onResult(
                AuricularsSnapshot(
                    hasConnectPermission = hasConnect,
                    hasScanPermission = hasScan,
                    bluetoothSupported = true,
                    bluetoothEnabled = true,
                    devices = emptyList(),
                    connectedDevices = emptyList(),
                    lastSelectedAddress = lastAddr,
                    spatialAudio = spatialStatus,
                    lastUpdatedAtMs = System.currentTimeMillis()
                )
            )
            return
        }

        val delivered = AtomicBoolean(false)
        fun emit(connectedAddresses: Set<String>, codecByAddress: Map<String, CodecSnapshot>) {
            if (!delivered.compareAndSet(false, true)) return
            val list = mutableListOf<HeadphoneDeviceInfo>()
            val seenIds = mutableSetOf<String>()

            for (dev in audioBonded) {
                val rawName = runCatching { dev.name?.trim() }.getOrNull().orEmpty()
                    .ifBlank { "Dispositivo Bluetooth" }
                val address = runCatching { dev.address }.getOrNull().orEmpty()
                val isConn = address in connectedAddresses ||
                    activeNamesLower.contains(rawName.lowercase(Locale.ROOT))
                val isActive = isConn && activeNamesLower.contains(rawName.lowercase(Locale.ROOT))
                val devType = inferDeviceType(dev, rawName)
                val battery = if (isConn) AudioOutputManager.readBatteryInfo(dev) else null
                val charging = if (isConn) readChargingState(dev) else null
                val firmware = readFirmwareVersion(dev)
                val codec = codecByAddress[address]

                val caps = buildCapabilities(
                    isConnected = isConn,
                    isActiveOutput = isActive,
                    battery = battery,
                    firmware = firmware,
                    codec = codec,
                    spatialStatus = spatialStatus,
                    hasConnectPermission = true
                )

                val profileText = when {
                    isActive -> "Audio A2DP activo · Conectado"
                    isConn -> "Bluetooth conectado"
                    else -> "Vinculado · Desconectado"
                }

                val info = HeadphoneDeviceInfo(
                    id = "bt_$address",
                    name = rawName,
                    modelLabel = devType.displayLabel,
                    address = address.ifBlank { null },
                    maskedAddress = maskMacAddress(address),
                    deviceType = devType,
                    isConnected = isConn,
                    isActiveOutput = isActive,
                    profileSummary = profileText,
                    battery = battery,
                    batteryCharging = charging,
                    firmwareVersion = firmware,
                    codecLabel = codec?.name,
                    sampleRateHz = codec?.sampleRateHz,
                    bitsPerSample = codec?.bitsPerSample,
                    spatialAudio = if (isActive) spatialStatus else SpatialAudioStatus(
                        supportedByPlatform = spatialStatus.supportedByPlatform,
                        availableForOutput = false,
                        enabled = false,
                        immersiveLevelLabel = if (isConn) "Activa salida para verificar" else "Desconectado"
                    ),
                    capabilities = caps
                )
                seenIds.add(info.id)
                list.add(info)
            }

            // Include active wired / USB audio outputs alongside Bluetooth devices
            for (out in activeOutputs) {
                if (out.kind == AudioDeviceKind.WIRED || out.kind == AudioDeviceKind.USB) {
                    val type = if (out.kind == AudioDeviceKind.WIRED) HeadphoneDeviceType.WIRED else HeadphoneDeviceType.USB
                    list.add(
                        HeadphoneDeviceInfo(
                            id = out.id,
                            name = out.name,
                            modelLabel = type.displayLabel,
                            deviceType = type,
                            isConnected = true,
                            isActiveOutput = out.isActiveOutput,
                            profileSummary = out.subtitle,
                            spatialAudio = spatialStatus,
                            capabilities = HeadphoneCapabilities(
                                batteryOverall = CapabilityState.UNSUPPORTED,
                                batteryLeft = CapabilityState.UNSUPPORTED,
                                batteryRight = CapabilityState.UNSUPPORTED,
                                batteryCase = CapabilityState.UNSUPPORTED,
                                spatialAudio = if (spatialStatus.availableForOutput && out.isActiveOutput) CapabilityState.COMPATIBLE else CapabilityState.UNSUPPORTED,
                                vibeatsEqualizer = CapabilityState.COMPATIBLE,
                                connectionManagement = CapabilityState.UNAVAILABLE
                            )
                        )
                    )
                }
            }

            val sorted = list.sortedWith(
                compareByDescending<HeadphoneDeviceInfo> { it.isActiveOutput }
                    .thenByDescending { it.isConnected }
                    .thenBy { it.name.lowercase(Locale.ROOT) }
            )

            onResult(
                AuricularsSnapshot(
                    hasConnectPermission = true,
                    hasScanPermission = hasScan,
                    bluetoothSupported = true,
                    bluetoothEnabled = true,
                    devices = sorted,
                    connectedDevices = sorted.filter { it.isConnected },
                    lastSelectedAddress = lastAddr,
                    spatialAudio = spatialStatus,
                    lastUpdatedAtMs = System.currentTimeMillis()
                )
            )
        }

        val proxyStarted = runCatching {
            adapter.getProfileProxy(
                context.applicationContext,
                object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
                        val connAddrs = runCatching {
                            proxy?.connectedDevices?.mapNotNull { runCatching { it.address }.getOrNull() }?.toSet()
                        }.getOrDefault(emptySet()).orEmpty()
                        val codecMap = mutableMapOf<String, CodecSnapshot>()
                        if (proxy is BluetoothA2dp) {
                            proxy.connectedDevices.orEmpty().forEach { dev ->
                                val addr = runCatching { dev.address }.getOrNull() ?: return@forEach
                                readCodecInfo(proxy, dev)?.let { codecMap[addr] = it }
                            }
                        }
                        runCatching { adapter.closeProfileProxy(profile, proxy) }
                        emit(connAddrs, codecMap)
                    }

                    override fun onServiceDisconnected(profile: Int) = Unit
                },
                BluetoothProfile.A2DP
            )
        }.getOrDefault(false)

        if (!proxyStarted) {
            emit(emptySet(), emptyMap())
        }
    }

    private data class CodecSnapshot(
        val name: String,
        val sampleRateHz: Int? = null,
        val bitsPerSample: Int? = null
    )

    private fun readCodecInfo(a2dp: BluetoothA2dp, device: BluetoothDevice): CodecSnapshot? {
        return runCatching {
            val m = a2dp.javaClass.getMethod("getCodecStatus", BluetoothDevice::class.java)
            val status = m.invoke(a2dp, device) ?: return@runCatching null
            val configMethod = status.javaClass.getMethod("getCodecConfig")
            val config = configMethod.invoke(status) ?: return@runCatching null
            val typeInt = (config.javaClass.getMethod("getCodecType").invoke(config) as? Int) ?: return@runCatching null
            val codecName = when (typeInt) {
                0 -> "SBC"
                1 -> "AAC"
                2 -> "aptX"
                3 -> "aptX HD"
                4 -> "LDAC"
                5 -> "LC3"
                else -> "Bluetooth Audio ($typeInt)"
            }
            val srMask = (config.javaClass.getMethod("getSampleRate").invoke(config) as? Int) ?: 0
            val sampleRate = when (srMask) {
                1 -> 44100
                2 -> 48000
                4 -> 88200
                8 -> 96000
                16 -> 176400
                32 -> 192000
                else -> null
            }
            val bpsMask = (config.javaClass.getMethod("getBitsPerSample").invoke(config) as? Int) ?: 0
            val bits = when (bpsMask) {
                1 -> 16
                2 -> 24
                4 -> 32
                else -> null
            }
            CodecSnapshot(name = codecName, sampleRateHz = sampleRate, bitsPerSample = bits)
        }.getOrNull()
    }

    private fun readChargingState(device: BluetoothDevice): Boolean? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            val getMeta = device.javaClass.getMethod("getMetadata", Int::class.javaPrimitiveType)
            fun readBool(key: Int): Boolean? {
                val bytes = getMeta.invoke(device, key) as? ByteArray ?: return null
                val str = String(bytes, Charsets.UTF_8).trim()
                return when {
                    str.equals("true", ignoreCase = true) -> true
                    str.equals("false", ignoreCase = true) -> false
                    else -> null
                }
            }
            readBool(METADATA_MAIN_CHARGING)
                ?: readBool(METADATA_UNTETHERED_LEFT_CHARGING)
                ?: readBool(METADATA_UNTETHERED_RIGHT_CHARGING)
        }.getOrNull()
    }

    private fun readFirmwareVersion(device: BluetoothDevice): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            val getMeta = device.javaClass.getMethod("getMetadata", Int::class.javaPrimitiveType)
            val sw = (getMeta.invoke(device, METADATA_SOFTWARE_VERSION) as? ByteArray)
                ?.let { String(it, Charsets.UTF_8).trim() }
                ?.takeIf { it.isNotBlank() }
            val hw = (getMeta.invoke(device, METADATA_HARDWARE_VERSION) as? ByteArray)
                ?.let { String(it, Charsets.UTF_8).trim() }
                ?.takeIf { it.isNotBlank() }
            sw ?: hw
        }.getOrNull()
    }

    private fun buildCapabilities(
        isConnected: Boolean,
        isActiveOutput: Boolean,
        battery: DeviceBatteryInfo?,
        firmware: String?,
        codec: CodecSnapshot?,
        spatialStatus: SpatialAudioStatus,
        hasConnectPermission: Boolean
    ): HeadphoneCapabilities {
        if (!hasConnectPermission) {
            return HeadphoneCapabilities(
                batteryOverall = CapabilityState.PERMISSION_REQUIRED,
                batteryLeft = CapabilityState.PERMISSION_REQUIRED,
                batteryRight = CapabilityState.PERMISSION_REQUIRED,
                batteryCase = CapabilityState.PERMISSION_REQUIRED,
                spatialAudio = CapabilityState.UNSUPPORTED,
                connectionManagement = CapabilityState.PERMISSION_REQUIRED
            )
        }
        return HeadphoneCapabilities(
            batteryOverall = when {
                !isConnected -> CapabilityState.UNAVAILABLE
                battery?.overallPercent != null -> CapabilityState.COMPATIBLE
                else -> CapabilityState.UNKNOWN
            },
            batteryLeft = when {
                !isConnected -> CapabilityState.UNAVAILABLE
                battery?.leftPercent != null -> CapabilityState.COMPATIBLE
                else -> CapabilityState.UNKNOWN
            },
            batteryRight = when {
                !isConnected -> CapabilityState.UNAVAILABLE
                battery?.rightPercent != null -> CapabilityState.COMPATIBLE
                else -> CapabilityState.UNKNOWN
            },
            batteryCase = when {
                !isConnected -> CapabilityState.UNAVAILABLE
                battery?.casePercent != null -> CapabilityState.COMPATIBLE
                else -> CapabilityState.UNKNOWN
            },
            spatialAudio = when {
                isActiveOutput && spatialStatus.availableForOutput -> CapabilityState.COMPATIBLE
                spatialStatus.supportedByPlatform -> CapabilityState.UNAVAILABLE
                else -> CapabilityState.UNSUPPORTED
            },
            // Standard Android Bluetooth APIs do not expose proprietary ANC/Transparency/Adaptive
            // or vendor gesture remapping without manufacturer SDK authorization.
            anc = CapabilityState.UNSUPPORTED,
            transparency = CapabilityState.UNSUPPORTED,
            adaptiveAudio = CapabilityState.UNSUPPORTED,
            vibeatsEqualizer = CapabilityState.COMPATIBLE,
            vendorGestures = CapabilityState.UNSUPPORTED,
            firmwareInfo = if (!firmware.isNullOrBlank()) CapabilityState.COMPATIBLE else CapabilityState.UNKNOWN,
            codecInfo = if (codec != null) CapabilityState.COMPATIBLE else if (isConnected) CapabilityState.UNKNOWN else CapabilityState.UNAVAILABLE,
            connectionManagement = CapabilityState.COMPATIBLE
        )
    }

    @SuppressLint("MissingPermission")
    private fun isLikelyAudioDevice(device: BluetoothDevice): Boolean {
        val major = runCatching { device.bluetoothClass?.majorDeviceClass }.getOrNull()
        return major == BluetoothClass.Device.Major.AUDIO_VIDEO ||
            major == BluetoothClass.Device.Major.WEARABLE ||
            major == null
    }

    @SuppressLint("MissingPermission")
    private fun inferDeviceType(device: BluetoothDevice, name: String): HeadphoneDeviceType {
        val devClass = runCatching { device.bluetoothClass?.deviceClass }.getOrNull()
        val lower = name.lowercase(Locale.ROOT)
        if (devClass == BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER ||
            devClass == BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO ||
            devClass == BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO ||
            "speaker" in lower || "parlante" in lower || "flip" in lower || "charge" in lower || "boom" in lower
        ) {
            return HeadphoneDeviceType.BLUETOOTH_SPEAKER
        }
        val untethered = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val m = device.javaClass.getMethod("getMetadata", Int::class.javaPrimitiveType)
                val b = m.invoke(device, METADATA_IS_UNTETHERED_HEADSET) as? ByteArray
                b?.let { String(it, Charsets.UTF_8).equals("true", ignoreCase = true) } == true
            }.getOrDefault(false)
        } else false
        if (untethered || "buds" in lower || "pods" in lower || "ear" in lower || "tws" in lower || "freebuds" in lower) {
            return HeadphoneDeviceType.TWS_EARBUDS
        }
        if ("neck" in lower || "band" in lower || "collar" in lower) {
            return HeadphoneDeviceType.NECKBAND
        }
        if (devClass == BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES ||
            "wh-" in lower || "xm" in lower || "hd " in lower || "studio" in lower || "max" in lower || "quietcomfort" in lower
        ) {
            return HeadphoneDeviceType.OVER_EAR
        }
        return HeadphoneDeviceType.TWS_EARBUDS
    }
}

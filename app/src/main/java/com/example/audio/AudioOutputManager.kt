package com.example.audio

import android.Manifest
import android.annotation.SuppressLint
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
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

enum class AudioDeviceKind {
    PHONE_SPEAKER,
    WIRED,
    BLUETOOTH,
    BLUETOOTH_SPEAKER,
    USB,
    OTHER
}

data class DeviceBatteryInfo(
    val overallPercent: Int? = null,
    val leftPercent: Int? = null,
    val rightPercent: Int? = null,
    val casePercent: Int? = null,
    val isDualEarbuds: Boolean = false
)

data class ConnectedAudioDevice(
    val id: String,
    val name: String,
    val subtitle: String,
    val kind: AudioDeviceKind,
    val isConnected: Boolean,
    val isActiveOutput: Boolean = false,
    val battery: DeviceBatteryInfo? = null,
    val address: String? = null
)

object AudioOutputManager {
    // Hidden BluetoothDevice metadata keys (Android 10+ Fast Pair / TWS standard)
    private const val METADATA_UNTETHERED_LEFT_BATTERY = 10
    private const val METADATA_UNTETHERED_RIGHT_BATTERY = 11
    private const val METADATA_UNTETHERED_CASE_BATTERY = 12
    private const val METADATA_IS_UNTETHERED_HEADSET = 6

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun readBatteryInfo(device: BluetoothDevice): DeviceBatteryInfo? {
        val overall = runCatching {
            val m = device.javaClass.getMethod("getBatteryLevel")
            val v = (m.invoke(device) as? Int) ?: -1
            if (v in 0..100) v else null
        }.getOrNull()

        var left: Int? = null
        var right: Int? = null
        var casePct: Int? = null
        var isUntethered = false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val getMeta = device.javaClass.getMethod("getMetadata", Int::class.javaPrimitiveType)
                fun readIntMeta(key: Int): Int? {
                    val bytes = getMeta.invoke(device, key) as? ByteArray ?: return null
                    val str = String(bytes, Charsets.UTF_8).trim()
                    return str.toIntOrNull()?.takeIf { it in 0..100 }
                }
                left = readIntMeta(METADATA_UNTETHERED_LEFT_BATTERY)
                right = readIntMeta(METADATA_UNTETHERED_RIGHT_BATTERY)
                casePct = readIntMeta(METADATA_UNTETHERED_CASE_BATTERY)
                val untetheredBytes = getMeta.invoke(device, METADATA_IS_UNTETHERED_HEADSET) as? ByteArray
                isUntethered = untetheredBytes?.let { String(it, Charsets.UTF_8).equals("true", ignoreCase = true) } == true
            }
        }

        val hasDual = isUntethered || left != null || right != null
        if (overall == null && left == null && right == null && casePct == null) {
            return null
        }
        return DeviceBatteryInfo(
            overallPercent = overall,
            leftPercent = left,
            rightPercent = right,
            casePercent = casePct,
            isDualEarbuds = hasDual
        )
    }

    @SuppressLint("MissingPermission")
    private fun isSpeakerDevice(device: BluetoothDevice): Boolean {
        val devClass = runCatching { device.bluetoothClass?.deviceClass }.getOrNull() ?: return false
        return devClass == BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER ||
            devClass == BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO ||
            devClass == BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO ||
            devClass == BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO
    }

    @SuppressLint("MissingPermission")
    fun getActiveAudioOutputs(context: Context): List<ConnectedAudioDevice> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return emptyList()
        val devices = runCatching { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull() ?: return emptyList()
        val hasBtPerm = hasBluetoothPermission(context)

        // Pre-index bonded Bluetooth devices by name for instant battery lookup on active outputs
        val btByName: Map<String, BluetoothDevice> = if (hasBtPerm) {
            val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = runCatching { btManager?.adapter }.getOrNull()
            runCatching { adapter?.bondedDevices.orEmpty() }
                .getOrDefault(emptySet())
                .associateBy { runCatching { it.name?.trim()?.lowercase() }.getOrNull().orEmpty() }
        } else emptyMap()

        val result = mutableListOf<ConnectedAudioDevice>()
        val seenNames = mutableSetOf<String>()

        var hasExternalActive = false
        for (dev in devices) {
            val isBt = dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET || dev.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))

            val kind = when {
                isBt -> AudioDeviceKind.BLUETOOTH
                dev.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    dev.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> AudioDeviceKind.WIRED
                dev.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                    dev.type == AudioDeviceInfo.TYPE_USB_HEADSET -> AudioDeviceKind.USB
                dev.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> AudioDeviceKind.PHONE_SPEAKER
                else -> continue
            }
            if (kind == AudioDeviceKind.PHONE_SPEAKER) continue

            val rawName = runCatching { dev.productName?.toString()?.trim() }.getOrNull().orEmpty()
            val label = when {
                rawName.isNotBlank() -> rawName
                isBt -> if (hasBtPerm) "Audio Bluetooth" else "Dispositivo Bluetooth"
                kind == AudioDeviceKind.WIRED -> "Auriculares con cable"
                kind == AudioDeviceKind.USB -> "Audio USB"
                else -> "Salida externa"
            }
            val key = "${kind.name}::${label.lowercase()}"
            if (!seenNames.add(key)) continue
            hasExternalActive = true

            val matchedBt = if (isBt && hasBtPerm) btByName[label.lowercase()] else null
            val resolvedKind = if (matchedBt != null && isSpeakerDevice(matchedBt)) {
                AudioDeviceKind.BLUETOOTH_SPEAKER
            } else kind
            val batteryInfo = matchedBt?.let { readBatteryInfo(it) }

            result.add(
                ConnectedAudioDevice(
                    id = "out_${dev.id}",
                    name = label,
                    subtitle = when (resolvedKind) {
                        AudioDeviceKind.BLUETOOTH_SPEAKER -> "Parlante Bluetooth · Conectado"
                        AudioDeviceKind.BLUETOOTH -> "Bluetooth · Conectado"
                        AudioDeviceKind.WIRED -> "Cable · Conectado"
                        AudioDeviceKind.USB -> "USB · Conectado"
                        else -> "Salida activa"
                    },
                    kind = resolvedKind,
                    isConnected = true,
                    isActiveOutput = true,
                    battery = batteryInfo,
                    address = matchedBt?.let { runCatching { it.address }.getOrNull() }
                )
            )
        }

        // Always include phone speaker option
        result.add(
            ConnectedAudioDevice(
                id = "builtin_speaker",
                name = "Este teléfono",
                subtitle = if (!hasExternalActive) "Reproduciendo aquí" else "Altavoz integrado",
                kind = AudioDeviceKind.PHONE_SPEAKER,
                isConnected = true,
                isActiveOutput = !hasExternalActive
            )
        )
        return result
    }

    @SuppressLint("MissingPermission")
    fun loadPairedBluetoothAudioDevices(
        context: Context,
        activeNames: Set<String>,
        onResult: (List<ConnectedAudioDevice>) -> Unit
    ) {
        if (!hasBluetoothPermission(context)) {
            onResult(emptyList())
            return
        }
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter? = runCatching { btManager?.adapter }.getOrNull()
        if (adapter == null || !runCatching { adapter.isEnabled }.getOrDefault(false)) {
            onResult(emptyList())
            return
        }

        val bonded = runCatching { adapter.bondedDevices.orEmpty() }.getOrDefault(emptySet())
        val audioBonded = bonded.filter { isLikelyAudioDevice(it) }
        if (audioBonded.isEmpty()) {
            onResult(emptyList())
            return
        }

        val delivered = java.util.concurrent.atomic.AtomicBoolean(false)
        fun emitWithConnected(connectedAddresses: Set<String>) {
            if (!delivered.compareAndSet(false, true)) return
            val list = audioBonded.map { dev ->
                val name = runCatching { dev.name?.trim() }.getOrNull().orEmpty().ifBlank { "Dispositivo Bluetooth" }
                val address = runCatching { dev.address }.getOrNull().orEmpty()
                val isConn = address in connectedAddresses || activeNames.any { it.equals(name, ignoreCase = true) }
                val isSpk = isSpeakerDevice(dev)
                val batteryInfo = if (isConn) readBatteryInfo(dev) else null
                ConnectedAudioDevice(
                    id = "bt_$address",
                    name = name,
                    subtitle = when {
                        isConn && isSpk -> "Parlante Bluetooth · Conectado"
                        isConn -> "Bluetooth · Conectado"
                        else -> "Vinculado · Toca para conectar"
                    },
                    kind = if (isSpk) AudioDeviceKind.BLUETOOTH_SPEAKER else AudioDeviceKind.BLUETOOTH,
                    isConnected = isConn,
                    isActiveOutput = isConn && activeNames.any { it.equals(name, ignoreCase = true) },
                    battery = batteryInfo,
                    address = address
                )
            }.sortedWith(
                compareByDescending<ConnectedAudioDevice> { it.isActiveOutput }
                    .thenByDescending { it.isConnected }
                    .thenBy { it.name.lowercase() }
            )
            onResult(list)
        }

        val proxyStarted = runCatching {
            adapter.getProfileProxy(
                context.applicationContext,
                object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
                        val connected = runCatching {
                            proxy?.connectedDevices?.mapNotNull { runCatching { it.address }.getOrNull() }?.toSet()
                        }.getOrNull().orEmpty()
                        emitWithConnected(connected)
                        runCatching {
                            if (proxy != null) adapter.closeProfileProxy(profile, proxy)
                        }
                    }

                    override fun onServiceDisconnected(profile: Int) = Unit
                },
                BluetoothProfile.A2DP
            )
        }.getOrDefault(false)

        if (!proxyStarted) {
            emitWithConnected(emptySet())
        }
    }

    /** Attempts direct A2DP connect via proxy; falls back to Bluetooth settings if restricted by OEM. */
    @SuppressLint("MissingPermission")
    fun connectPairedDevice(context: Context, address: String?) {
        if (address.isNullOrBlank() || !hasBluetoothPermission(context)) {
            openBluetoothSettings(context)
            return
        }
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = runCatching { btManager?.adapter }.getOrNull()
        val device = runCatching { adapter?.getRemoteDevice(address) }.getOrNull()
        if (adapter == null || device == null) {
            openBluetoothSettings(context)
            return
        }
        val started = runCatching {
            adapter.getProfileProxy(
                context.applicationContext,
                object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
                        val ok = runCatching {
                            if (proxy != null) {
                                val method = proxy.javaClass.getMethod("connect", BluetoothDevice::class.java)
                                method.invoke(proxy, device) as? Boolean ?: false
                            } else false
                        }.getOrDefault(false)
                        if (!ok) openBluetoothSettings(context)
                        runCatching { if (proxy != null) adapter.closeProfileProxy(profile, proxy) }
                    }

                    override fun onServiceDisconnected(profile: Int) = Unit
                },
                BluetoothProfile.A2DP
            )
        }.getOrDefault(false)
        if (!started) openBluetoothSettings(context)
    }

    @SuppressLint("MissingPermission")
    private fun isLikelyAudioDevice(device: BluetoothDevice): Boolean {
        val major = runCatching { device.bluetoothClass?.majorDeviceClass }.getOrNull() ?: return true
        return major == BluetoothClass.Device.Major.AUDIO_VIDEO ||
            major == BluetoothClass.Device.Major.WEARABLE ||
            major == BluetoothClass.Device.Major.MISC ||
            major == BluetoothClass.Device.Major.UNCATEGORIZED
    }

    fun openBluetoothSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    fun openMediaOutputSwitcher(context: Context) {
        val panelIntent = Intent("com.android.settings.panel.action.VOLUME").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.startActivity(panelIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (!launched) {
            openBluetoothSettings(context)
        }
    }
}

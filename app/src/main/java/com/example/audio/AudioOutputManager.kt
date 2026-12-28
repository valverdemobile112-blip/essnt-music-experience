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
    USB,
    OTHER
}

data class ConnectedAudioDevice(
    val id: String,
    val name: String,
    val subtitle: String,
    val kind: AudioDeviceKind,
    val isConnected: Boolean,
    val isActiveOutput: Boolean = false
)

object AudioOutputManager {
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

    fun getActiveAudioOutputs(context: Context): List<ConnectedAudioDevice> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return emptyList()
        val devices = runCatching { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull() ?: return emptyList()
        val hasBtPerm = hasBluetoothPermission(context)

        val result = mutableListOf<ConnectedAudioDevice>()
        val seenNames = mutableSetOf<String>()

        var hasExternalActive = false
        for (dev in devices) {
            val kind = when (dev.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> AudioDeviceKind.BLUETOOTH
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> AudioDeviceKind.WIRED
                AudioDeviceInfo.TYPE_USB_DEVICE,
                AudioDeviceInfo.TYPE_USB_HEADSET -> AudioDeviceKind.USB
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> AudioDeviceKind.PHONE_SPEAKER
                else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET || dev.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
                ) {
                    AudioDeviceKind.BLUETOOTH
                } else {
                    continue
                }
            }
            if (kind == AudioDeviceKind.PHONE_SPEAKER) continue

            val rawName = runCatching { dev.productName?.toString()?.trim() }.getOrNull().orEmpty()
            val label = when {
                rawName.isNotBlank() -> rawName
                kind == AudioDeviceKind.BLUETOOTH -> if (hasBtPerm) "Audio Bluetooth" else "Dispositivo Bluetooth"
                kind == AudioDeviceKind.WIRED -> "Auriculares con cable"
                kind == AudioDeviceKind.USB -> "Audio USB"
                else -> "Salida externa"
            }
            val key = "${kind.name}::${label.lowercase()}"
            if (!seenNames.add(key)) continue
            hasExternalActive = true
            result.add(
                ConnectedAudioDevice(
                    id = "out_${dev.id}",
                    name = label,
                    subtitle = when (kind) {
                        AudioDeviceKind.BLUETOOTH -> "Bluetooth · Conectado"
                        AudioDeviceKind.WIRED -> "Cable · Conectado"
                        AudioDeviceKind.USB -> "USB · Conectado"
                        else -> "Salida activa"
                    },
                    kind = kind,
                    isConnected = true,
                    isActiveOutput = true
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
                ConnectedAudioDevice(
                    id = "bt_$address",
                    name = name,
                    subtitle = if (isConn) "Bluetooth · Conectado" else "Vinculado · Toca para administrar",
                    kind = AudioDeviceKind.BLUETOOTH,
                    isConnected = isConn,
                    isActiveOutput = isConn && activeNames.any { it.equals(name, ignoreCase = true) }
                )
            }.sortedWith(compareByDescending<ConnectedAudioDevice> { it.isActiveOutput }.thenByDescending { it.isConnected }.thenBy { it.name.lowercase() })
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

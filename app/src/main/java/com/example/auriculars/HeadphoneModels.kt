package com.example.auriculars

import com.example.audio.DeviceBatteryInfo

/**
 * Isolated data models for the VIBEATS "My Auriculars" control center.
 * Every field represents real platform-reported state — never simulated values.
 */
enum class HeadphoneDeviceType(val displayLabel: String) {
    TWS_EARBUDS("Auriculares inalámbricos TWS"),
    OVER_EAR("Auriculares de diadema"),
    NECKBAND("Auriculares de banda"),
    BLUETOOTH_SPEAKER("Altavoz Bluetooth"),
    WIRED("Auriculares con cable"),
    USB("Audio USB"),
    UNKNOWN("Dispositivo de audio")
}

enum class CapabilityState(val label: String) {
    COMPATIBLE("Compatible"),
    UNAVAILABLE("No disponible ahora"),
    UNSUPPORTED("No compatible"),
    PERMISSION_REQUIRED("Permiso requerido"),
    UNKNOWN("No reportado")
}

data class HeadphoneCapabilities(
    val batteryOverall: CapabilityState = CapabilityState.UNKNOWN,
    val batteryLeft: CapabilityState = CapabilityState.UNKNOWN,
    val batteryRight: CapabilityState = CapabilityState.UNKNOWN,
    val batteryCase: CapabilityState = CapabilityState.UNKNOWN,
    val spatialAudio: CapabilityState = CapabilityState.UNSUPPORTED,
    val anc: CapabilityState = CapabilityState.UNSUPPORTED,
    val transparency: CapabilityState = CapabilityState.UNSUPPORTED,
    val adaptiveAudio: CapabilityState = CapabilityState.UNSUPPORTED,
    val vibeatsEqualizer: CapabilityState = CapabilityState.COMPATIBLE,
    val vendorGestures: CapabilityState = CapabilityState.UNSUPPORTED,
    val firmwareInfo: CapabilityState = CapabilityState.UNKNOWN,
    val codecInfo: CapabilityState = CapabilityState.UNKNOWN,
    val connectionManagement: CapabilityState = CapabilityState.COMPATIBLE
) {
    fun compatibleAudioControlsCount(): Int {
        var count = 0
        if (spatialAudio == CapabilityState.COMPATIBLE) count++
        if (anc == CapabilityState.COMPATIBLE) count++
        if (transparency == CapabilityState.COMPATIBLE) count++
        if (adaptiveAudio == CapabilityState.COMPATIBLE) count++
        return count
    }
}

data class SpatialAudioStatus(
    val supportedByPlatform: Boolean = false,
    val availableForOutput: Boolean = false,
    val enabled: Boolean = false,
    val headTrackerAvailable: Boolean = false,
    val immersiveLevelLabel: String = "No compatible"
)

data class HeadphoneDeviceInfo(
    val id: String,
    val name: String,
    val modelLabel: String,
    val address: String? = null,
    val maskedAddress: String? = null,
    val deviceType: HeadphoneDeviceType = HeadphoneDeviceType.UNKNOWN,
    val isConnected: Boolean = false,
    val isActiveOutput: Boolean = false,
    val profileSummary: String = "",
    val battery: DeviceBatteryInfo? = null,
    val batteryCharging: Boolean? = null,
    val firmwareVersion: String? = null,
    val codecLabel: String? = null,
    val sampleRateHz: Int? = null,
    val bitsPerSample: Int? = null,
    val spatialAudio: SpatialAudioStatus = SpatialAudioStatus(),
    val capabilities: HeadphoneCapabilities = HeadphoneCapabilities()
)

data class AuricularsSnapshot(
    val hasConnectPermission: Boolean = false,
    val hasScanPermission: Boolean = false,
    val bluetoothSupported: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val isScanning: Boolean = false,
    val devices: List<HeadphoneDeviceInfo> = emptyList(),
    val connectedDevices: List<HeadphoneDeviceInfo> = emptyList(),
    val lastSelectedAddress: String? = null,
    val spatialAudio: SpatialAudioStatus = SpatialAudioStatus(),
    val lastUpdatedAtMs: Long = 0L
)

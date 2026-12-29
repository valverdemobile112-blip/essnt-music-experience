package com.example.core

import android.util.Log

enum class ModuleStatus(val label: String) {
    ACTIVE("Activo"),
    DISABLED("Desactivado"),
    INCOMPATIBLE("Incompatible")
}

enum class EssntModuleId(val id: String) {
    FLOW("essnt.flow"),
    SMART_LIBRARY("essnt.smart_library"),
    STATS("essnt.stats"),
    LYRICS("essnt.lyrics"),
    DISCOVER("essnt.discover"),
    BACKUP("essnt.backup")
}

data class EssntModuleDescriptor(
    val id: String,
    val name: String,
    val version: String,
    val description: String,
    val dependencies: List<String> = emptyList(),
    val requiredPermissions: List<String> = emptyList(),
    val minAppVersion: String = "3.0.0",
    val status: ModuleStatus = ModuleStatus.ACTIVE
)

/**
 * Controlled internal module registry for ESSNT MUSIC.
 * Supports dependency checking, compatibility checks, user enable/disable toggles,
 * and fault isolation without executing arbitrary remote code.
 */
object EssntModuleRegistry {
    private const val TAG = "EssntModules"

    private val baseDescriptors: List<EssntModuleDescriptor> = listOf(
        EssntModuleDescriptor(
            id = EssntModuleId.FLOW.id,
            name = "VIBEATS Flow",
            version = "1.0.0",
            description = "Sesiones de escucha y colas inteligentes guardables y recuperables.",
            dependencies = emptyList(),
            requiredPermissions = emptyList(),
            minAppVersion = "4.0.0"
        ),
        EssntModuleDescriptor(
            id = EssntModuleId.SMART_LIBRARY.id,
            name = "VIBEATS Smart Library",
            version = "1.0.0",
            description = "Detección de duplicados, metadatos incompletos y filtros avanzados.",
            dependencies = emptyList(),
            requiredPermissions = emptyList(),
            minAppVersion = "4.0.0"
        ),
        EssntModuleDescriptor(
            id = EssntModuleId.STATS.id,
            name = "VIBEATS Listening Stats",
            version = "1.0.0",
            description = "Canciones y artistas más escuchados, tiempo total y resúmenes por período.",
            dependencies = emptyList(),
            requiredPermissions = emptyList(),
            minAppVersion = "4.0.0"
        ),
        EssntModuleDescriptor(
            id = EssntModuleId.LYRICS.id,
            name = "VIBEATS Lyrics",
            version = "1.2.0",
            description = "Letras sincronizadas LRC y locales integradas al reproductor (LRCLIB).",
            dependencies = emptyList(),
            requiredPermissions = listOf("INTERNET"),
            minAppVersion = "3.0.0"
        ),
        EssntModuleDescriptor(
            id = EssntModuleId.DISCOVER.id,
            name = "VIBEATS Discover",
            version = "1.2.0",
            description = "Exploración musical, tendencias y búsqueda oficial compatible con YouTube.",
            dependencies = emptyList(),
            requiredPermissions = listOf("INTERNET"),
            minAppVersion = "3.0.0"
        ),
        EssntModuleDescriptor(
            id = EssntModuleId.BACKUP.id,
            name = "VIBEATS Backup",
            version = "1.0.0",
            description = "Copias de seguridad seguras en JSON de listas, sesiones y ajustes (sin credenciales).",
            dependencies = listOf(EssntModuleId.FLOW.id),
            requiredPermissions = emptyList(),
            minAppVersion = "4.0.0"
        )
    )

    fun isCompatible(minAppVersion: String, currentAppVersion: String): Boolean {
        val minParts = parseVersionParts(minAppVersion)
        val curParts = parseVersionParts(currentAppVersion)
        val maxLen = maxOf(minParts.size, curParts.size)
        for (i in 0 until maxLen) {
            val m = minParts.getOrElse(i) { 0 }
            val c = curParts.getOrElse(i) { 0 }
            if (c > m) return true
            if (c < m) return false
        }
        return true
    }

    private fun parseVersionParts(version: String): List<Int> {
        return version
            .trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .split('.')
            .map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
    }

    fun resolveModules(
        currentAppVersion: String,
        disabledIds: Set<String>
    ): List<EssntModuleDescriptor> {
        val compatibleIds = baseDescriptors
            .filter { isCompatible(it.minAppVersion, currentAppVersion) }
            .map { it.id }
            .toSet()

        return baseDescriptors.map { mod ->
            val compatible = mod.id in compatibleIds && mod.dependencies.all { it in compatibleIds }
            val status = when {
                !compatible -> ModuleStatus.INCOMPATIBLE
                mod.id in disabledIds -> ModuleStatus.DISABLED
                else -> ModuleStatus.ACTIVE
            }
            mod.copy(status = status)
        }
    }

    fun isModuleEnabled(
        moduleId: EssntModuleId,
        currentAppVersion: String,
        disabledIds: Set<String>
    ): Boolean {
        return resolveModules(currentAppVersion, disabledIds)
            .firstOrNull { it.id == moduleId.id }
            ?.status == ModuleStatus.ACTIVE
    }

    /**
     * Executes an internal module operation inside a fault-isolated boundary so a failure
     * inside one module cannot crash the rest of ESSNT MUSIC.
     */
    inline fun <T> runSafely(
        moduleId: EssntModuleId,
        fallback: T,
        block: () -> T
    ): T {
        return try {
            block()
        } catch (e: Throwable) {
            runCatching {
                Log.w("EssntModules", "Isolated failure in module ${moduleId.id}: ${e.message}")
            }
            fallback
        }
    }
}

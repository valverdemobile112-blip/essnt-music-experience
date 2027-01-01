package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.Normalizer

/**
 * Hierarchical 8-Bubble Settings Architecture + Unified Global Search Index
 * for VIBEATS 13.5.0 ULTIMATE SETTINGS SYSTEM.
 */

enum class SettingsDestinationKind {
    SCHEMA_SECTION,       // Opens a SettingsSchema sectionId
    SCHEMA_CHOICE,        // Opens a specific Choice inside a schema section
    EQUALIZER_SCREEN,     // Opens the dedicated 7-band EQ & Presets screen
    DEVICES_HUB,          // Opens the dedicated Device Management center
    MY_AURICULARS,        // Opens My Auriculars Headphone Control Center
    GESTURES_HUB,         // Opens the dedicated Independent Gesture Manager + Test Pad
    STORAGE_DIAGNOSTICS,  // Opens the granular Storage Breakdown + Diagnostics hub
    NOTIFICATIONS_ACCESS, // Opens Notifications & Accessibility hub
    APPEARANCE_STUDIO,    // Opens Personalization & Live Liquid Glass Studio
    SUPPORT_HUB,          // Opens Info, FAQ, Terms, Privacy, Licenses & Bug Report
    PRIVACY_DATA_HUB,     // Opens Privacy, Permissions & Data Manager
    LIBRARY_CONTENT_HUB,  // Opens Library, Genres, Artists & Smart Organization
    ACCOUNT_PROFILE_HUB,  // Opens Account, Profile, Sessions & Sync Hub
    MODULES,              // Existing Route.Modules
    BACKUP,               // Existing Route.Backup
    UPDATER,              // Existing Route.Updater
    DASHBOARD,            // Existing Route.MyDashboard
    FLOW,                 // Existing Route.Flow
    STATS,                // Existing Route.Stats
    SMART_LIBRARY,        // Existing Route.SmartLibrary
    LOCAL_MUSIC,          // Existing Route.LocalMusic
    DOWNLOADS,            // Existing Route.Downloads
    HISTORY,              // Existing Route.History
    LOGIN                 // Existing Route.Login
}

data class BubbleSubSection(
    val id: String,
    val groupLabel: String,
    val title: String,
    val subtitle: String,
    val kind: SettingsDestinationKind,
    val sectionId: String? = null,
    val itemKey: String? = null,
    val keywords: List<String> = emptyList()
)

data class SettingsBubbleSpec(
    val id: String,
    val numberLabel: String,
    val title: String,
    val shortSubtitle: String,
    val description: String,
    val icon: ImageVector,
    val badgeIcon: ImageVector,
    val subSections: List<BubbleSubSection>,
    val schemaSectionIdsForReset: List<String>
)

data class SettingsSearchResult(
    val id: String,
    val title: String,
    val subtitle: String,
    val breadcrumb: String,
    val bubbleId: String,
    val subSection: BubbleSubSection
)

object SettingsArchitecture {
    const val BUBBLE_ACCOUNT_DEVICES = "cuenta_dispositivos"
    const val BUBBLE_MUSIC_EXPERIENCE = "experiencia_musical"
    const val BUBBLE_LIBRARY_CONTENT = "biblioteca_contenido"
    const val BUBBLE_PERSONALIZATION = "personalizacion"
    const val BUBBLE_PRIVACY_SECURITY = "privacidad_seguridad"
    const val BUBBLE_NOTIFICATIONS_ACCESS = "notificaciones_accesibilidad"
    const val BUBBLE_SYSTEM_STORAGE = "sistema_almacenamiento"
    const val BUBBLE_TOOLS_ADMIN = "herramientas_admin"

    val bubbles: List<SettingsBubbleSpec> = listOf(
        SettingsBubbleSpec(
            id = BUBBLE_ACCOUNT_DEVICES,
            numberLabel = "01",
            title = "Cuenta y Dispositivos",
            shortSubtitle = "Perfil, equipos, sesiones y APIs",
            description = "Administra tu cuenta VIBEATS, perfil personalizado, dispositivos vinculados, sesiones activas, sincronización y conexiones externas en My Dashboard.",
            icon = Icons.Outlined.PersonOutline,
            badgeIcon = Icons.Outlined.Devices,
            schemaSectionIdsForReset = listOf("cuenta", "dispositivos"),
            subSections = listOf(
                BubbleSubSection(
                    id = "cuenta_integraciones",
                    groupLabel = "Identidad y Perfil",
                    title = "Cuenta e integraciones",
                    subtitle = "Sesión Google, YouTube, bienvenida y acciones de cuenta",
                    kind = SettingsDestinationKind.SCHEMA_SECTION,
                    sectionId = "cuenta",
                    keywords = listOf("google", "youtube", "oauth", "cerrar sesion", "plan", "login")
                ),
                BubbleSubSection(
                    id = "perfil_avatar",
                    groupLabel = "Identidad y Perfil",
                    title = "Perfil y Avatar",
                    subtitle = "Nombre, avatar editorial, géneros y preferencias iniciales",
                    kind = SettingsDestinationKind.ACCOUNT_PROFILE_HUB,
                    sectionId = "cuenta",
                    keywords = listOf("avatar", "nombre", "foto", "perfil", "bienvenida", "onboarding")
                ),
                BubbleSubSection(
                    id = "admin_dispositivos",
                    groupLabel = "Dispositivos y Sesiones",
                    title = "Administración de dispositivos",
                    subtitle = "Este dispositivo, salidas de audio, Bluetooth y compatibilidad",
                    kind = SettingsDestinationKind.DEVICES_HUB,
                    sectionId = "dispositivos",
                    keywords = listOf("bluetooth", "auriculares", "parlante", "bateria", "hw", "modelo", "renombrar", "dispositivo")
                ),
                BubbleSubSection(
                    id = "my_auriculars",
                    groupLabel = "Dispositivos y Sesiones",
                    title = "My Auriculars",
                    subtitle = "Administra y personaliza tus auriculares",
                    kind = SettingsDestinationKind.MY_AURICULARS,
                    sectionId = "dispositivos",
                    keywords = listOf("my auriculars", "auriculares", "headphones", "earbuds", "bluetooth", "bateria", "estuche", "espacial", "codec", "sonido", "gestos")
                ),
                BubbleSubSection(
                    id = "sesiones_activas",
                    groupLabel = "Dispositivos y Sesiones",
                    title = "Sesiones activas",
                    subtitle = "Control de sesión en este teléfono y registros de dispositivos",
                    kind = SettingsDestinationKind.DEVICES_HUB,
                    sectionId = "dispositivos",
                    keywords = listOf("sesion", "revocar", "dispositivos activos", "cerrar")
                ),
                BubbleSubSection(
                    id = "seguridad_cuenta",
                    groupLabel = "Seguridad y Sincronización",
                    title = "Seguridad de cuenta y permisos",
                    subtitle = "Estado de permisos Android, credenciales protegidas y acceso",
                    kind = SettingsDestinationKind.PRIVACY_DATA_HUB,
                    sectionId = "privacidad",
                    keywords = listOf("permisos", "seguridad", "proteccion", "tokens")
                ),
                BubbleSubSection(
                    id = "conexiones_dispositivos",
                    groupLabel = "Dispositivos y Sesiones",
                    title = "Conexiones entre dispositivos",
                    subtitle = "Recordar última salida, Cast/Android Auto y conmutador de audio",
                    kind = SettingsDestinationKind.SCHEMA_SECTION,
                    sectionId = "dispositivos",
                    keywords = listOf("cast", "airplay", "android auto", "recordar", "salida")
                ),
                BubbleSubSection(
                    id = "sincronizacion_nube",
                    groupLabel = "Seguridad y Sincronización",
                    title = "Sincronización",
                    subtitle = "Estado real de sincronización con Google Cloud y YouTube",
                    kind = SettingsDestinationKind.ACCOUNT_PROFILE_HUB,
                    sectionId = "cuenta",
                    keywords = listOf("sync", "nube", "firebase", "respaldo")
                ),
                BubbleSubSection(
                    id = "my_dashboard_apis",
                    groupLabel = "Integraciones externas",
                    title = "My Dashboard",
                    subtitle = "Conecta Spotify, Apple Music, YouTube Data API y endpoints HTTPS",
                    kind = SettingsDestinationKind.DASHBOARD,
                    keywords = listOf("spotify", "apple music", "api", "dashboard", "token", "endpoint")
                )
            )
        ),
        SettingsBubbleSpec(
            id = BUBBLE_MUSIC_EXPERIENCE,
            numberLabel = "02",
            title = "Experiencia Musical",
            shortSubtitle = "Audio, EQ 7 bandas, fundido y cola",
            description = "Control total sobre el motor de sonido de VIBEATS: ecualizador de 7 bandas, 15 presets + personalizados, fundido cruzado, calidad y comportamiento del reproductor.",
            icon = Icons.Outlined.GraphicEq,
            badgeIcon = Icons.Outlined.GraphicEq,
            schemaSectionIdsForReset = listOf("reproduccion", "calidad"),
            subSections = listOf(
                BubbleSubSection(
                    id = "ecualizador_7_bandas",
                    groupLabel = "Procesamiento de Sonido",
                    title = "Ecualizador profesional (7 bandas)",
                    subtitle = "60 Hz a 15 kHz, 15 presets, preamplificador, balance y anti-clipping",
                    kind = SettingsDestinationKind.EQUALIZER_SCREEN,
                    sectionId = "calidad",
                    keywords = listOf("eq", "ecualizador", "frecuencia", "graves", "bass", "agudos", "treble", "preamp", "balance", "preset", "reggaeton", "trap", "rock", "pop", "vocal")
                ),
                BubbleSubSection(
                    id = "calidad_audio",
                    groupLabel = "Procesamiento de Sonido",
                    title = "Calidad de audio y EXTREME MODE",
                    subtitle = "ULTRA Hi-Res 24-bit, Wi-Fi, datos móviles, normalización y refuerzo",
                    kind = SettingsDestinationKind.SCHEMA_SECTION,
                    sectionId = "calidad",
                    keywords = listOf("ultra", "hires", "extreme mode", "lossless", "320", "kbps", "wifi", "datos", "normalizar", "refuerzo")
                ),
                BubbleSubSection(
                    id = "reproduccion_general",
                    groupLabel = "Motor de Reproducción",
                    title = "Reproducción",
                    subtitle = "Reproducción continua, sin pausas, segundo plano e historial",
                    kind = SettingsDestinationKind.SCHEMA_SECTION,
                    sectionId = "reproduccion",
                    keywords = listOf("segundo plano", "sin pausas", "gapless", "historial")
                ),
                BubbleSubSection(
                    id = "fundido_cruzado",
                    groupLabel = "Motor de Reproducción",
                    title = "Fundido cruzado (Crossfade)",
                    subtitle = "Transición equal-power de 0 a 12 segundos entre canciones",
                    kind = SettingsDestinationKind.SCHEMA_CHOICE,
                    sectionId = "reproduccion",
                    itemKey = "crossfade",
                    keywords = listOf("crossfade", "fundido", "transicion", "mezcla")
                ),
                BubbleSubSection(
                    id = "cola_reproduccion_auto",
                    groupLabel = "Motor de Reproducción",
                    title = "Cola inteligente y reproducción automática",
                    subtitle = "Autoplay al terminar la lista y continuidad de sesión",
                    kind = SettingsDestinationKind.SCHEMA_SECTION,
                    sectionId = "reproduccion",
                    keywords = listOf("cola", "autoplay", "automatica", "radio")
                ),
                BubbleSubSection(
                    id = "velocidad_reproduccion",
                    groupLabel = "Motor de Reproducción",
                    title = "Velocidad de reproducción",
                    subtitle = "Velocidad predeterminada entre 0.75× y 2×",
                    kind = SettingsDestinationKind.SCHEMA_CHOICE,
                    sectionId = "reproduccion",
                    itemKey = "velocidad",
                    keywords = listOf("velocidad", "speed", "tempo", "lento", "rapido")
                ),
                BubbleSubSection(
                    id = "preferencias_audio_hw",
                    groupLabel = "Salidas y Auriculares",
                    title = "Preferencias de audio y auriculares",
                    subtitle = "Pausar al desconectar cable/BT, recordar salida y balance estéreo",
                    kind = SettingsDestinationKind.DEVICES_HUB,
                    sectionId = "dispositivos",
                    keywords = listOf("auriculares", "desconectar", "pausa automatica", "jack", "bluetooth")
                )
            )
        ),
        SettingsBubbleSpec(
            id = BUBBLE_LIBRARY_CONTENT,
            numberLabel = "03",
            title = "Biblioteca y Contenido",
            shortSubtitle = "Local, descargas, géneros y Discover",
            description = "Organiza tus archivos locales, límites de descargas sin conexión, preferencias editoriales, artistas, géneros favoritos y herramientas inteligentes de biblioteca.",
            icon = Icons.Outlined.LibraryMusic,
            badgeIcon = Icons.Outlined.LibraryMusic,
            schemaSectionIdsForReset = listOf("musica_local", "descargas", "contenido"),
            subSections = listOf(
                BubbleSubSection(
                    id = "musica_local_cfg",
                    groupLabel = "Archivos y Offline",
                    title = "Música local",
                    subtitle = "Importar archivos sin permisos amplios, metadatos y orden",
                    kind = SettingsDestinationKind.SCHEMA_SECTION,
                    sectionId = "musica_local",
                    keywords = listOf("mp3", "flac", "wav", "importar", "carpeta", "metadatos")
                ),
                BubbleSubSection(
                    id = "descargas_cfg",
                    groupLabel = "Archivos y Offline",
                    title = "Descargas offline",
                    subtitle = "Solo Wi-Fi, descargas automáticas, límite en GB y playlists guardadas",
                    kind = SettingsDestinationKind.SCHEMA_SECTION,
                    sectionId = "descargas",
                    keywords = listOf("offline", "sin conexion", "descargar", "limite", "gb")
                ),
                BubbleSubSection(
                    id = "contenido_pref",
                    groupLabel = "Catálogo y Gustos",
                    title = "Contenido y recomendaciones",
                    subtitle = "Idioma del catálogo, algoritmo personalizado y selecciones editoriales",
                    kind = SettingsDestinationKind.SCHEMA_SECTION,
                    sectionId = "contenido",
                    keywords = listOf("catalogo", "algoritmo", "recomendaciones", "editoriales")
                ),
                BubbleSubSection(
                    id = "generos_artistas_pref",
                    groupLabel = "Catálogo y Gustos",
                    title = "Géneros, artistas y organización",
                    subtitle = "Tu selección de géneros, artistas seguidos y reglas de biblioteca",
                    kind = SettingsDestinationKind.LIBRARY_CONTENT_HUB,
                    sectionId = "contenido",
                    keywords = listOf("generos", "artistas", "organizacion", "seguidos", "gustos")
                ),
                BubbleSubSection(
                    id = "smart_library_access",
                    groupLabel = "Herramientas de Biblioteca",
                    title = "Smart Library",
                    subtitle = "Detector de duplicados locales y metadatos incompletos",
                    kind = SettingsDestinationKind.SMART_LIBRARY,
                    keywords = listOf("duplicados", "smart library", "limpiar pistas")
                )
            )
        ),
        SettingsBubbleSpec(
            id = BUBBLE_PERSONALIZATION,
            numberLabel = "04",
            title = "Personalización",
            shortSubtitle = "Temas, Liquid Glass, gestos e idioma",
            description = "Diseña la apariencia visual de VIBEATS en tiempo real: modo oscuro/claro, acentos cromáticos, transparencia Liquid Glass, animaciones, idioma y gestos independientes.",
            icon = Icons.Outlined.Palette,
            badgeIcon = Icons.Outlined.Palette,
            schemaSectionIdsForReset = listOf("apariencia", "gestos", "idioma"),
            subSections = listOf(
                BubbleSubSection(
                    id = "estudio_personalizacion",
                    groupLabel = "Vista Previa en Vivo",
                    title = "Estudio de apariencia y Liquid Glass",
                    subtitle = "Temas, colores de acento, cristal, reflejos y estilo de tarjetas",
                    kind = SettingsDestinationKind.APPEARANCE_STUDIO,
                    sectionId = "apariencia",
                    keywords = listOf("tema", "oscuro", "claro", "color", "acento", "liquid glass", "blur", "tarjetas", "portada", "vibemint")
                ),
                BubbleSubSection(
                    id = "apariencia_clasica",
                    groupLabel = "Vista Previa en Vivo",
                    title = "Opciones detalladas de apariencia",
                    subtitle = "Tema del sistema, fondo dinámico con carátula e Inicio",
                    kind = SettingsDestinationKind.SCHEMA_SECTION,
                    sectionId = "apariencia",
                    keywords = listOf("carmesi", "cobalto", "ambar", "esmeralda", "monocromo")
                ),
                BubbleSubSection(
                    id = "gestor_gestos",
                    groupLabel = "Interacción Táctil",
                    title = "Gestos independientes y panel de prueba",
                    subtitle = "Acciones por dirección, sensibilidad, distancia, háptica y test en vivo",
                    kind = SettingsDestinationKind.GESTURES_HUB,
                    sectionId = "gestos",
                    keywords = listOf("gestos", "deslizar", "swipe", "sensibilidad", "distancia", "prueba")
                ),
                BubbleSubSection(
                    id = "idioma_region_cfg",
                    groupLabel = "Idioma y Traducción",
                    title = "Idioma, región y traducción inteligente",
                    subtitle = "22 idiomas disponibles y traducción bilingüe de letras",
                    kind = SettingsDestinationKind.SCHEMA_SECTION,
                    sectionId = "idioma",
                    keywords = listOf("idioma", "espanol", "english", "region", "traduccion", "letras")
                )
            )
        ),
        SettingsBubbleSpec(
            id = BUBBLE_PRIVACY_SECURITY,
            numberLabel = "05",
            title = "Privacidad y Seguridad",
            shortSubtitle = "Sesión privada, permisos e historial",
            description = "Protege tu actividad musical, controla la visibilidad del perfil, activa la sesión privada, revisa permisos reales de Android y administra o limpia tu historial.",
            icon = Icons.Outlined.Security,
            badgeIcon = Icons.Outlined.AdminPanelSettings,
            schemaSectionIdsForReset = listOf("privacidad"),
            subSections = listOf(
                BubbleSubSection(
                    id = "privacidad_hub",
                    groupLabel = "Control de Privacidad",
                    title = "Centro de privacidad y permisos",
                    subtitle = "Visibilidad, sesión privada, permisos del sistema y administración de datos",
                    kind = SettingsDestinationKind.PRIVACY_DATA_HUB,
                    sectionId = "privacidad",
                    keywords = listOf("incognito", "privada", "permisos", "seguridad", "proteccion", "datos")
                ),
                BubbleSubSection(
                    id = "privacidad_opciones",
                    groupLabel = "Control de Privacidad",
                    title = "Opciones de privacidad y contenido explícito",
                    subtitle = "Perfil, actividad de escucha, sesión privada y borrado rápido",
                    kind = SettingsDestinationKind.SCHEMA_SECTION,
                    sectionId = "privacidad",
                    keywords = listOf("explicito", "perfil publico", "actividad", "historial", "busquedas")
                ),
                BubbleSubSection(
                    id = "historial_acceso",
                    groupLabel = "Datos de Escucha",
                    title = "Historial de reproducción",
                    subtitle = "Consulta o limpia el registro de canciones reproducidas",
                    kind = SettingsDestinationKind.HISTORY,
                    keywords = listOf("historial", "recientes", "borrar historial")
                )
            )
        ),
        SettingsBubbleSpec(
            id = BUBBLE_NOTIFICATIONS_ACCESS,
            numberLabel = "06",
            title = "Notificaciones y Accesibilidad",
            shortSubtitle = "Avisos, sonidos, lectura y háptica",
            description = "Configura alertas de lanzamientos y actualizaciones, estado real del canal en Android, tamaño de texto y letras, contraste, respuesta háptica y reducción de movimiento.",
            icon = Icons.Outlined.Notifications,
            badgeIcon = Icons.Outlined.AccessibilityNew,
            schemaSectionIdsForReset = listOf("notificaciones", "accesibilidad"),
            subSections = listOf(
                BubbleSubSection(
                    id = "notificaciones_access_hub",
                    groupLabel = "Centro Integrado",
                    title = "Notificaciones, vibración y accesibilidad",
                    subtitle = "Canales del sistema Android, avisos, háptica y confort visual",
                    kind = SettingsDestinationKind.NOTIFICATIONS_ACCESS,
                    sectionId = "notificaciones",
                    keywords = listOf("canal", "sistema", "alerta", "sonido", "vibracion", "movimiento")
                ),
                BubbleSubSection(
                    id = "notificaciones_categorias",
                    groupLabel = "Categorías de Aviso",
                    title = "Categorías de notificaciones",
                    subtitle = "Lanzamientos, álbumes, recomendaciones, playlists y Updater",
                    kind = SettingsDestinationKind.SCHEMA_SECTION,
                    sectionId = "notificaciones",
                    keywords = listOf("lanzamientos", "albumes", "recomendaciones", "playlists", "avisos")
                ),
                BubbleSubSection(
                    id = "accesibilidad_detalles",
                    groupLabel = "Accesibilidad y Movimiento",
                    title = "Accesibilidad visual, háptica y movimiento",
                    subtitle = "Textos grandes, alto contraste, tamaño de letras y reducir animaciones",
                    kind = SettingsDestinationKind.SCHEMA_SECTION,
                    sectionId = "accesibilidad",
                    keywords = listOf("letra grande", "tamano letra", "contraste", "reducir animaciones", "haptica")
                )
            )
        ),
        SettingsBubbleSpec(
            id = BUBBLE_SYSTEM_STORAGE,
            numberLabel = "07",
            title = "Sistema y Almacenamiento",
            shortSubtitle = "Espacio real, caché y diagnóstico",
            description = "Analiza el uso real de almacenamiento de VIBEATS por categoría, limpia caché o archivos temporales de forma segura y ejecuta diagnósticos técnicos de componentes.",
            icon = Icons.Outlined.Storage,
            badgeIcon = Icons.Outlined.Storage,
            schemaSectionIdsForReset = listOf("almacenamiento"),
            subSections = listOf(
                BubbleSubSection(
                    id = "almacenamiento_diagnostico_hub",
                    groupLabel = "Almacenamiento y Salud",
                    title = "Almacenamiento, caché y temporales",
                    subtitle = "Desglose real en bytes, descargas, datos locales y limpieza selectiva segura",
                    kind = SettingsDestinationKind.STORAGE_DIAGNOSTICS,
                    sectionId = "almacenamiento",
                    keywords = listOf("cache", "temporales", "mb", "gb", "almacenamiento", "espacio")
                ),
                BubbleSubSection(
                    id = "diagnostico_sistema_componentes",
                    groupLabel = "Diagnóstico e Ingeniería",
                    title = "Diagnóstico, información técnica y recursos",
                    subtitle = "Estado de DSP, audio, red, Bluetooth, RAM/CPU y reporte técnico compartible",
                    kind = SettingsDestinationKind.STORAGE_DIAGNOSTICS,
                    sectionId = "almacenamiento",
                    keywords = listOf("diagnostico", "componentes", "cpu", "ram", "red", "reporte", "tecnica")
                ),
                BubbleSubSection(
                    id = "almacenamiento_resumen",
                    groupLabel = "Uso Rápido",
                    title = "Resumen clásico de almacenamiento",
                    subtitle = "Caché de letras LRCLIB, descargas offline y datos de biblioteca",
                    kind = SettingsDestinationKind.SCHEMA_SECTION,
                    sectionId = "almacenamiento",
                    keywords = listOf("limpiar cache", "letras", "descargas", "biblioteca")
                )
            )
        ),
        SettingsBubbleSpec(
            id = BUBBLE_TOOLS_ADMIN,
            numberLabel = "08",
            title = "Herramientas y Administración",
            shortSubtitle = "Módulos, backup, soporte y Updater",
            description = "Gestiona los módulos internos de VIBEATS (Flow, Stats, Lyrics, Discover), realiza copias de seguridad seguras, revisa documentación y actualiza la aplicación.",
            icon = Icons.Outlined.Build,
            badgeIcon = Icons.Outlined.Extension,
            schemaSectionIdsForReset = emptyList(),
            subSections = listOf(
                BubbleSubSection(
                    id = "modulos_internos",
                    groupLabel = "Módulos de VIBEATS",
                    title = "Módulos internos",
                    subtitle = "Activa o desactiva Flow, Smart Library, Stats, Lyrics, Discover y Backup",
                    kind = SettingsDestinationKind.MODULES,
                    keywords = listOf("modulos", "flow", "stats", "lyrics", "discover", "smart library")
                ),
                BubbleSubSection(
                    id = "flow_acceso",
                    groupLabel = "Módulos de VIBEATS",
                    title = "VIBEATS Flow",
                    subtitle = "Sesiones de escucha y colas inteligentes guardadas",
                    kind = SettingsDestinationKind.FLOW,
                    keywords = listOf("flow", "sesiones", "colas")
                ),
                BubbleSubSection(
                    id = "stats_acceso",
                    groupLabel = "Módulos de VIBEATS",
                    title = "VIBEATS Stats · VibeMint",
                    subtitle = "Estadísticas reales de escucha, artistas y canciones top",
                    kind = SettingsDestinationKind.STATS,
                    keywords = listOf("stats", "estadisticas", "vibemint", "replay")
                ),
                BubbleSubSection(
                    id = "backup_restauracion",
                    groupLabel = "Copia y Restauración",
                    title = "Backup y restauración (.json)",
                    subtitle = "Exporta o restaura listas, ajustes, presets EQ y gestos (sin tokens)",
                    kind = SettingsDestinationKind.BACKUP,
                    keywords = listOf("backup", "copia", "restaurar", "exportar", "json")
                ),
                BubbleSubSection(
                    id = "info_soporte",
                    groupLabel = "Información y Soporte",
                    title = "Centro de soporte, FAQ y licencias",
                    subtitle = "Ayuda interactiva, términos, privacidad, licencias y diagnóstico",
                    kind = SettingsDestinationKind.SUPPORT_HUB,
                    sectionId = "info",
                    keywords = listOf("ayuda", "faq", "licencias", "terminos", "soporte", "version", "compilacion")
                ),
                BubbleSubSection(
                    id = "updater_oficial",
                    groupLabel = "Actualizaciones",
                    title = "Actualizador oficial VIBEATS",
                    subtitle = "Comprobación HTTPS en GitHub Releases, SHA-256 y canal Estable/Beta",
                    kind = SettingsDestinationKind.UPDATER,
                    keywords = listOf("actualizar", "updater", "version", "apk", "release", "beta")
                )
            )
        )
    )

    fun getBubble(bubbleId: String): SettingsBubbleSpec? = bubbles.firstOrNull { it.id == bubbleId }

    fun bubbleForSection(sectionId: String): SettingsBubbleSpec? =
        bubbles.firstOrNull { b ->
            sectionId in b.schemaSectionIdsForReset || b.subSections.any { it.sectionId == sectionId }
        }

    fun normalizeForSearch(raw: String): String {
        val decomposed = Normalizer.normalize(raw.lowercase().trim(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }

    /**
     * Searches across all 8 Main Bubbles, their Subsections, SettingsSchema sections/items/choices,
     * and the 15 EQ presets + Gesture names. Returns deduplicated direct navigation results.
     */
    fun search(query: String): List<SettingsSearchResult> {
        val q = normalizeForSearch(query)
        if (q.isBlank()) return emptyList()
        val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }
        val results = mutableListOf<SettingsSearchResult>()
        val seenIds = mutableSetOf<String>()

        fun matches(haystack: String): Boolean {
            val norm = normalizeForSearch(haystack)
            return tokens.all { norm.contains(it) }
        }

        // 1. Subsections inside the 8 Bubbles
        for (bubble in bubbles) {
            for (sub in bubble.subSections) {
                val hay = buildString {
                    append(bubble.title).append(' ')
                    append(sub.title).append(' ')
                    append(sub.subtitle).append(' ')
                    append(sub.groupLabel).append(' ')
                    append(sub.keywords.joinToString(" "))
                }
                if (matches(hay) && seenIds.add("sub_${sub.id}")) {
                    results.add(
                        SettingsSearchResult(
                            id = "sub_${sub.id}",
                            title = sub.title,
                            subtitle = sub.subtitle,
                            breadcrumb = "${bubble.numberLabel} · ${bubble.title}",
                            bubbleId = bubble.id,
                            subSection = sub
                        )
                    )
                }
            }
        }

        // 2. Every individual item inside SettingsSchema (mapped to its owning Bubble + SubSection)
        for (section in SettingsSchema.sections) {
            val ownerBubble = bubbleForSection(section.id) ?: continue
            val defaultSub = ownerBubble.subSections.firstOrNull { it.sectionId == section.id }
                ?: ownerBubble.subSections.first()
            for (group in section.groups) {
                for (item in group.items) {
                    val choiceText = (item as? SettingItem.Choice)?.options
                        ?.joinToString(" ") { "${it.label} ${it.detail.orEmpty()}" }.orEmpty()
                    val hay = "${section.title} ${group.title.orEmpty()} ${item.label} $choiceText"
                    if (matches(hay)) {
                        val targetSub = if (item is SettingItem.Choice && item.key == "ecualizador") {
                            ownerBubble.subSections.firstOrNull { it.kind == SettingsDestinationKind.EQUALIZER_SCREEN } ?: defaultSub
                        } else if (section.id == "gestos") {
                            ownerBubble.subSections.firstOrNull { it.kind == SettingsDestinationKind.GESTURES_HUB } ?: defaultSub
                        } else if (item is SettingItem.Choice) {
                            BubbleSubSection(
                                id = "choice_${section.id}_${item.key}",
                                groupLabel = section.title,
                                title = item.label,
                                subtitle = item.detail ?: section.title,
                                kind = SettingsDestinationKind.SCHEMA_CHOICE,
                                sectionId = section.id,
                                itemKey = item.key
                            )
                        } else {
                            defaultSub
                        }
                        val uid = "item_${section.id}_${item.key}"
                        if (seenIds.add(uid)) {
                            results.add(
                                SettingsSearchResult(
                                    id = uid,
                                    title = item.label,
                                    subtitle = (item as? SettingItem.Toggle)?.detail
                                        ?: (item as? SettingItem.Choice)?.detail
                                        ?: (item as? SettingItem.Link)?.detail
                                        ?: section.title,
                                    breadcrumb = "${ownerBubble.numberLabel} · ${ownerBubble.title} → ${section.title}",
                                    bubbleId = ownerBubble.id,
                                    subSection = targetSub
                                )
                            )
                        }
                    }
                }
            }
        }

        // 3. EQ Presets quick search
        val eqBubble = getBubble(BUBBLE_MUSIC_EXPERIENCE)
        val eqSub = eqBubble?.subSections?.firstOrNull { it.kind == SettingsDestinationKind.EQUALIZER_SCREEN }
        if (eqBubble != null && eqSub != null) {
            for (preset in EqPresetsCatalog.builtInPresets) {
                if (matches("${preset.name} ${preset.category} ecualizador eq preset") && seenIds.add("eq_${preset.id}")) {
                    results.add(
                        SettingsSearchResult(
                            id = "eq_${preset.id}",
                            title = "Preset EQ: ${preset.name}",
                            subtitle = "Ecualizador 7 bandas · Categoría ${preset.category}",
                            breadcrumb = "${eqBubble.numberLabel} · ${eqBubble.title} → Ecualizador",
                            bubbleId = eqBubble.id,
                            subSection = eqSub
                        )
                    )
                }
            }
        }

        return results.take(30)
    }
}

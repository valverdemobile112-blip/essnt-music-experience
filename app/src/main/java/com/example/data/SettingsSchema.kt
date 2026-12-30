package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector

data class ChoiceOption(val value: String, val label: String, val detail: String? = null)

sealed class SettingItem {
    abstract val key: String
    abstract val label: String

    data class Toggle(
        override val key: String,
        override val label: String,
        val detail: String? = null,
        val default: Boolean
    ) : SettingItem()

    data class Choice(
        override val key: String,
        override val label: String,
        val detail: String? = null,
        val default: String,
        val options: List<ChoiceOption>
    ) : SettingItem()

    data class Info(
        override val key: String,
        override val label: String,
        val value: String
    ) : SettingItem()

    data class Pending(
        override val key: String,
        override val label: String,
        val detail: String
    ) : SettingItem()

    data class Link(
        override val key: String,
        override val label: String,
        val detail: String? = null,
        val route: String
    ) : SettingItem()

    data class Action(
        override val key: String,
        override val label: String,
        val actionId: String,
        val detail: String? = null,
        val destructive: Boolean = false
    ) : SettingItem()
}

data class SettingGroup(
    val title: String? = null,
    val footer: String? = null,
    val items: List<SettingItem>
)

data class SettingSection(
    val id: String,
    val blockNumber: Int,
    val title: String,
    val icon: ImageVector,
    val summary: String,
    val groups: List<SettingGroup>
)

object SettingsSchema {
    private val qualityOptions = listOf(
        ChoiceOption("auto", "Automática", "Se ajusta a tu conexión"),
        ChoiceOption("low", "Baja", "Ahorra datos (96 kbps)"),
        ChoiceOption("normal", "Normal", "Estándar (160 kbps)"),
        ChoiceOption("high", "Alta", "Alta definición (320 kbps)"),
        ChoiceOption("lossless", "Sin pérdida", "Calidad estudio 16-bit / 44.1 kHz"),
        ChoiceOption("ultra", "ULTRA", "Máxima fidelidad Hi-Res · Sin compresión 24-bit")
    )

    // All 15 categorized blocks for VIBEATS
    val sections: List<SettingSection> = listOf(
        SettingSection(
            id = "cuenta",
            blockNumber = 1,
            title = "Cuenta e integraciones",
            icon = Icons.Outlined.PersonOutline,
            summary = "Perfil, sesiones, seguridad, APIs y My Dashboard",
            groups = listOf(
                SettingGroup(
                    title = "Cuenta",
                    items = listOf(
                        SettingItem.Info("plan", "Plan actual", "VIBEATS Libre"),
                        SettingItem.Link("gestionar", "Continuar con Google", "Iniciar sesión o cambiar de cuenta", "login"),
                        SettingItem.Link("avatar", "Personalizar avatar", "Estilo, colores vibrantes o foto", "avatar"),
                        SettingItem.Link("bienvenida", "Asistente de bienvenida", "Editar nombre, géneros y cantantes", "onboarding"),
                        SettingItem.Info("correo", "Sesiones activas", "Este dispositivo")
                    )
                ),
                SettingGroup(
                    title = "Integraciones y My Dashboard",
                    footer = "La configuración interna de la app (YouTube oficial + LRCLIB) viene preconfigurada y no se puede modificar. Desde My Dashboard puedes añadir tus propias APIs externas.",
                    items = listOf(
                        SettingItem.Link(
                            key = "abrirDashboard",
                            label = "My Dashboard · Tus APIs",
                            detail = "Conecta Spotify, Apple Music, YouTube y más automáticamente",
                            route = "dashboard"
                        ),
                        SettingItem.Info("lrclib", "Letras LRCLIB (Integrado)", "Fijo · No modificable"),
                        SettingItem.Info(
                            "youtube",
                            "Motor YouTube interno",
                            if (YouTubeApi.builtInApiKey.isNotEmpty()) "Integrado · No modificable" else "Integrado (búsqueda en vivo)"
                        )
                    )
                ),
                SettingGroup(
                    items = listOf(
                        SettingItem.Action("muestra", "Restaurar datos de ejemplo", "restoreSample", "Vuelve a cargar la biblioteca inicial"),
                        SettingItem.Action("borrarMuestra", "Borrar datos de ejemplo", "clearSample", destructive = true),
                        SettingItem.Action("salir", "Cerrar sesión", "signOut"),
                        SettingItem.Action("eliminar", "Eliminar cuenta local", "deleteAccount", destructive = true)
                    )
                )
            )
        ),
        SettingSection(
            id = "reproduccion",
            blockNumber = 2,
            title = "Reproducción",
            icon = Icons.Outlined.PlayCircle,
            summary = "Cola inteligente, fundido, velocidad y segundo plano",
            groups = listOf(
                SettingGroup(
                    items = listOf(
                        SettingItem.Toggle("continua", "Reproducción continua", "Sigue con música similar al terminar la cola", true),
                        SettingItem.Toggle("sinPausas", "Reproducción sin pausas", null, true),
                        SettingItem.Toggle("guardarHistorial", "Guardar historial de reproducción", null, true),
                        SettingItem.Toggle("segundoPlano", "Mantener reproducción en segundo plano", null, true)
                    )
                ),
                SettingGroup(
                    title = "Transiciones",
                    items = listOf(
                        SettingItem.Choice(
                            "crossfade",
                            "Fundido entre canciones",
                            "Duración del fundido cruzado real (equal-power) en primer y segundo plano",
                            default = "3",
                            options = (0..12).map { sec ->
                                when (sec) {
                                    0 -> ChoiceOption("0", "Desactivado", "Transición directa sin superposición")
                                    1 -> ChoiceOption("1", "1 segundo", "Cambio rápido suave")
                                    else -> ChoiceOption("$sec", "$sec segundos", if (sec == 3) "Equilibrado (recomendado)" else null)
                                }
                            }
                        ),
                        SettingItem.Choice(
                            "velocidad",
                            "Velocidad predeterminada",
                            default = "1.0",
                            options = listOf(
                                ChoiceOption("0.75", "0.75×"),
                                ChoiceOption("1.0", "Normal (1×)"),
                                ChoiceOption("1.25", "1.25×"),
                                ChoiceOption("1.5", "1.5×"),
                                ChoiceOption("2.0", "2×")
                            )
                        )
                    )
                )
            )
        ),
        SettingSection(
            id = "calidad",
            blockNumber = 3,
            title = "Calidad de audio",
            icon = Icons.Outlined.GraphicEq,
            summary = "ULTRA Hi-Res, Wi-Fi, datos móviles y ecualizador",
            groups = listOf(
                SettingGroup(
                    title = "Transmisión",
                    items = listOf(
                        SettingItem.Choice("wifi", "Calidad con Wi-Fi", default = "ultra", options = qualityOptions),
                        SettingItem.Choice("datos", "Calidad con datos móviles", default = "high", options = qualityOptions),
                        SettingItem.Choice("descarga", "Calidad de descarga", default = "lossless", options = qualityOptions.drop(1))
                    )
                ),
                SettingGroup(
                    title = "EXTREME MODE · Potencia real",
                    footer = "Procesamiento DSP en tiempo real (DynamicsProcessing: pre-EQ, compresor multibanda, graves profundos, claridad vocal y limitador anti-distorsión con techo seguro).",
                    items = listOf(
                        SettingItem.Toggle(
                            "extremeMode",
                            "EXTREME MODE",
                            "Maximiza sonoridad percibida, graves contundentes y pegada con control de distorsión",
                            false
                        ),
                        SettingItem.Choice(
                            "extremeIntensity",
                            "Intensidad EXTREME MODE",
                            "Ajusta la agresividad dinámica dentro de límites seguros",
                            default = "70",
                            options = listOf(
                                ChoiceOption("25", "Suave (25%)", "Realce natural"),
                                ChoiceOption("50", "Equilibrada (50%)", "Pegada clara"),
                                ChoiceOption("70", "Alta (70%)", "Recomendada"),
                                ChoiceOption("85", "Extrema (85%)", "Máxima energía"),
                                ChoiceOption("100", "Full Power (100%)", "Tope seguro con limitador")
                            )
                        ),
                        SettingItem.Toggle(
                            "ultraDsp",
                            "Procesamiento ULTRA Hi-Res",
                            "Maximiza claridad, rango dinámico y nitidez en todo el motor",
                            true
                        ),
                        SettingItem.Choice(
                            "ecualizador",
                            "Ecualizador",
                            default = "flat",
                            options = listOf(
                                ChoiceOption("flat", "Flat (Referencia)"),
                                ChoiceOption("bass_boost", "Bass Boost"),
                                ChoiceOption("deep_bass", "Deep Bass"),
                                ChoiceOption("hip_hop", "Hip-Hop"),
                                ChoiceOption("trap", "Trap"),
                                ChoiceOption("reggaeton", "Reggaetón"),
                                ChoiceOption("urbano", "Urbano"),
                                ChoiceOption("pop", "Pop"),
                                ChoiceOption("rock", "Rock"),
                                ChoiceOption("electronic", "Electronic"),
                                ChoiceOption("vocal", "Vocal"),
                                ChoiceOption("acoustic", "Acoustic"),
                                ChoiceOption("classical", "Classical"),
                                ChoiceOption("treble_boost", "Treble Boost"),
                                ChoiceOption("club", "Club")
                            )
                        ),
                        SettingItem.Toggle("normalizar", "Normalizar volumen", "Equilibra el nivel entre canciones", true),
                        SettingItem.Choice(
                            "refuerzoVolumen",
                            "Nivel de volumen",
                            default = "alto",
                            options = listOf(
                                ChoiceOption("indigencia", "Indigencia"),
                                ChoiceOption("aburrido", "Aburrido"),
                                ChoiceOption("bajo", "Bajo"),
                                ChoiceOption("medio", "Medio"),
                                ChoiceOption("alto", "Alto (+24 dB)"),
                                ChoiceOption("agresivo", "Agresivo (+60 dB)"),
                                ChoiceOption("rompe_oido", "Rompe oido (+120 dB)"),
                                ChoiceOption("destroza_timpanos", "Destroza tímpanos (+200 dB)")
                            )
                        ),
                        SettingItem.Info("formatos", "Formatos compatibles", "FLAC, WAV, ALAC, AAC, MP3, OGG · 24-bit")
                    )
                )
            )
        ),
        SettingSection(
            id = "apariencia",
            blockNumber = 4,
            title = "Apariencia",
            icon = Icons.Outlined.Palette,
            summary = "Blanco puro, negro profundo, acentos y Liquid Glass",
            groups = listOf(
                SettingGroup(
                    title = "Tema y color",
                    items = listOf(
                        SettingItem.Choice(
                            "tema",
                            "Tema",
                            default = "dark",
                            options = listOf(
                                ChoiceOption("system", "Automático", "Sigue al sistema"),
                                ChoiceOption("light", "Claro", "Blanco puro y cristal perla"),
                                ChoiceOption("dark", "Oscuro", "Negro profundo y carbón")
                            )
                        ),
                        SettingItem.Choice(
                            "acento",
                            "Color de acento",
                            default = "mono",
                            options = listOf(
                                ChoiceOption("mono", "Monocromo VIBEATS"),
                                ChoiceOption("crimson", "Carmesí"),
                                ChoiceOption("cobalt", "Cobalto"),
                                ChoiceOption("amber", "Ámbar"),
                                ChoiceOption("emerald", "Esmeralda")
                            )
                        )
                    )
                ),
                SettingGroup(
                    title = "Liquid Glass y tarjetas",
                    items = listOf(
                        SettingItem.Choice(
                            "glass",
                            "Transparencia Liquid Glass",
                            default = "balanced",
                            options = listOf(
                                ChoiceOption("subtle", "Sutil", "Mayor opacidad"),
                                ChoiceOption("balanced", "Equilibrada", "Recomendada"),
                                ChoiceOption("ultra", "Cristal", "Más translúcida")
                            )
                        ),
                        SettingItem.Choice(
                            "blur",
                            "Intensidad de reflejos",
                            default = "high",
                            options = listOf(
                                ChoiceOption("low", "Baja"),
                                ChoiceOption("medium", "Media"),
                                ChoiceOption("high", "Alta")
                            )
                        ),
                        SettingItem.Choice(
                            "tarjetas",
                            "Estilo de tarjetas",
                            default = "rounded",
                            options = listOf(
                                ChoiceOption("sharp", "Compactas (12 dp)"),
                                ChoiceOption("rounded", "Editoriales (22 dp)"),
                                ChoiceOption("pill", "Suaves (28 dp)")
                            )
                        )
                    )
                ),
                SettingGroup(
                    title = "Reproductor, Animaciones e Inicio",
                    items = listOf(
                        SettingItem.Toggle("fondo", "Fondo dinámico con la portada", null, true),
                        SettingItem.Toggle("mostrarReplay", "Mostrar acceso VibeMint en Inicio", null, true),
                        SettingItem.Toggle("introAnimada", "Intro animada al abrir VIBEATS", "Muestra el ensamblaje neón de bienvenida", true),
                        SettingItem.Choice(
                            "animSpeed",
                            "Velocidad de animaciones",
                            default = "1.0",
                            options = listOf(
                                ChoiceOption("0.6", "Rápidas (0.6×)"),
                                ChoiceOption("1.0", "Equilibradas (1.0×)"),
                                ChoiceOption("1.4", "Suaves (1.4×)")
                            )
                        )
                    )
                )
            )
        ),
        SettingSection(
            id = "notificaciones",
            blockNumber = 5,
            title = "Notificaciones",
            icon = Icons.Outlined.Notifications,
            summary = "Lanzamientos, VibeMint, playlists y avisos",
            groups = listOf(
                SettingGroup(
                    footer = "Puedes abrir los canales oficiales del sistema Android desde Notificaciones y Accesibilidad.",
                    items = listOf(
                        SettingItem.Toggle("generales", "Notificaciones generales", null, true),
                        SettingItem.Toggle("lanzamientos", "Nuevos lanzamientos", "De artistas que sigues", true),
                        SettingItem.Toggle("albumes", "Nuevos álbumes", null, true),
                        SettingItem.Toggle("recomendaciones", "Recomendaciones personalizadas", null, false),
                        SettingItem.Toggle("playlists", "Actividad de playlists", null, false),
                        SettingItem.Toggle("actualizaciones", "Avisos de VIBEATS Updater", null, true),
                        SettingItem.Toggle("sonidoAvisos", "Sonidos en avisos de la app", null, true),
                        SettingItem.Toggle("vibracionAvisos", "Vibración en avisos y alertas", null, true)
                    )
                )
            )
        ),
        SettingSection(
            id = "privacidad",
            blockNumber = 6,
            title = "Privacidad y seguridad",
            icon = Icons.Outlined.Lock,
            summary = "Perfil, sesión privada, historial y datos",
            groups = listOf(
                SettingGroup(
                    items = listOf(
                        SettingItem.Choice(
                            "perfil",
                            "Quién ve mi perfil",
                            default = "public",
                            options = listOf(
                                ChoiceOption("public", "Público"),
                                ChoiceOption("followers", "Solo seguidores"),
                                ChoiceOption("private", "Privado")
                            )
                        ),
                        SettingItem.Toggle("actividad", "Mostrar actividad de escucha", null, true),
                        SettingItem.Toggle("privada", "Sesión privada", "No guarda historial mientras esté activa", false),
                        SettingItem.Toggle("explicito", "Permitir contenido explícito", null, true)
                    )
                ),
                SettingGroup(
                    items = listOf(
                        SettingItem.Action("borrarHistorial", "Borrar historial de reproducción", "clearHistory", destructive = true),
                        SettingItem.Action("borrarBusquedas", "Borrar historial de búsqueda", "clearSearchHistory", destructive = true)
                    )
                )
            )
        ),
        SettingSection(
            id = "descargas",
            blockNumber = 7,
            title = "Descargas",
            icon = Icons.Outlined.Download,
            summary = "Música sin conexión y límites",
            groups = listOf(
                SettingGroup(
                    footer = "Las playlists descargadas guardan portadas, letras, pistas locales y metadatos en el almacenamiento interno de VIBEATS sin pedir permisos adicionales.",
                    items = listOf(
                        SettingItem.Toggle("soloWifi", "Descargar solo con Wi-Fi", null, true),
                        SettingItem.Toggle("auto", "Descargar lo que guardo", null, false),
                        SettingItem.Choice(
                            "limite",
                            "Límite de almacenamiento",
                            default = "5",
                            options = listOf(
                                ChoiceOption("1", "1 GB"),
                                ChoiceOption("5", "5 GB"),
                                ChoiceOption("10", "10 GB"),
                                ChoiceOption("0", "Sin límite")
                            )
                        ),
                        SettingItem.Link("verDescargas", "Ver descargas", null, "downloads")
                    )
                )
            )
        ),
        SettingSection(
            id = "musica_local",
            blockNumber = 8,
            title = "Música local",
            icon = Icons.Outlined.FolderOpen,
            summary = "Importar archivos de audio desde tu dispositivo",
            groups = listOf(
                SettingGroup(
                    footer = "Usa el selector seguro de Android sin solicitar permisos amplios de almacenamiento.",
                    items = listOf(
                        SettingItem.Link("abrirLocal", "Administrar música local", "Importar y reproducir archivos", "local_music"),
                        SettingItem.Toggle("portadasLocal", "Leer metadatos y duración", null, true),
                        SettingItem.Choice(
                            "ordenLocal",
                            "Ordenar por",
                            default = "recent",
                            options = listOf(
                                ChoiceOption("recent", "Añadidos recientemente"),
                                ChoiceOption("title", "Título A–Z"),
                                ChoiceOption("artist", "Artista A–Z")
                            )
                        )
                    )
                )
            )
        ),
        SettingSection(
            id = "almacenamiento",
            blockNumber = 9,
            title = "Almacenamiento",
            icon = Icons.Outlined.Storage,
            summary = "Caché, letras y datos locales",
            groups = listOf(
                SettingGroup(
                    items = listOf(
                        SettingItem.Info("cacheLetras", "Caché de letras LRCLIB", "En memoria"),
                        SettingItem.Info("descargasEspacio", "Descargas offline", "0 MB"),
                        SettingItem.Info("datosApp", "Datos locales de biblioteca", "Persistentes")
                    )
                ),
                SettingGroup(
                    items = listOf(
                        SettingItem.Action("limpiarCache", "Limpiar caché", "clearCache", "Libera letras y datos temporales")
                    )
                )
            )
        ),
        SettingSection(
            id = "contenido",
            blockNumber = 10,
            title = "Contenido y preferencias",
            icon = Icons.Outlined.Tune,
            summary = "Géneros, recomendaciones y algoritmo",
            groups = listOf(
                SettingGroup(
                    items = listOf(
                        SettingItem.Choice(
                            "idiomaContenido",
                            "Idioma preferido del catálogo",
                            default = "es",
                            options = listOf(
                                ChoiceOption("es", "Español"),
                                ChoiceOption("en", "English"),
                                ChoiceOption("all", "Todos")
                            )
                        ),
                        SettingItem.Toggle("descubrimiento", "Recomendaciones personalizadas", null, true),
                        SettingItem.Toggle("editoriales", "Mostrar selecciones editoriales", null, true)
                    )
                )
            )
        ),
        SettingSection(
            id = "idioma",
            blockNumber = 11,
            title = "Idioma y región",
            icon = Icons.Outlined.Language,
            summary = "22 idiomas, región y traducción inteligente de letras",
            groups = listOf(
                SettingGroup(
                    title = "Idioma de la app",
                    items = listOf(
                        SettingItem.Choice(
                            "appIdioma",
                            "Idioma de la aplicación",
                            default = "es",
                            options = listOf(
                                ChoiceOption("es", "Español (Principal)", "Español estándar"),
                                ChoiceOption("es_latam", "Español (Latinoamérica)", "Neutro latinoamericano"),
                                ChoiceOption("es_ar", "Español (Argentina)", "Variante rioplatense"),
                                ChoiceOption("ca", "Català", "Catalán"),
                                ChoiceOption("gl", "Galego", "Gallego"),
                                ChoiceOption("en", "English", "Inglés"),
                                ChoiceOption("pt", "Português", "Portugués"),
                                ChoiceOption("pt_br", "Português (Brasil)", "Portugués brasileño"),
                                ChoiceOption("zh_cn", "中文 (简体)", "Chino simplificado"),
                                ChoiceOption("zh_tw", "中文 (繁體)", "Chino tradicional"),
                                ChoiceOption("ja", "日本語", "Japonés"),
                                ChoiceOption("ko", "한국어", "Coreano"),
                                ChoiceOption("fr", "Français", "Francés"),
                                ChoiceOption("it", "Italiano", "Italiano"),
                                ChoiceOption("de", "Deutsch", "Alemán"),
                                ChoiceOption("ru", "Русский", "Ruso"),
                                ChoiceOption("ar", "العربية", "Árabe"),
                                ChoiceOption("hi", "हिन्दी", "Hindi"),
                                ChoiceOption("tr", "Türkçe", "Turco"),
                                ChoiceOption("pl", "Polski", "Polaco"),
                                ChoiceOption("nl", "Nederlands", "Neerlandés"),
                                ChoiceOption("sv", "Svenska", "Sueco")
                            )
                        ),
                        SettingItem.Choice(
                            "region",
                            "Región",
                            default = "latam",
                            options = listOf(
                                ChoiceOption("latam", "Latinoamérica"),
                                ChoiceOption("ar", "Argentina"),
                                ChoiceOption("es", "España"),
                                ChoiceOption("us", "Estados Unidos"),
                                ChoiceOption("br", "Brasil"),
                                ChoiceOption("jp", "Japón"),
                                ChoiceOption("kr", "Corea del Sur"),
                                ChoiceOption("cn", "China"),
                                ChoiceOption("eu", "Europa")
                            )
                        )
                    )
                ),
                SettingGroup(
                    title = "Traducción inteligente",
                    footer = "Si las letras están en otro idioma (por ejemplo inglés), se traducen automáticamente al idioma de tu app mientras escuchas la canción en su idioma original.",
                    items = listOf(
                        SettingItem.Toggle(
                            "traduccionInteligente",
                            "Traducción inteligente de letras",
                            "Muestra el verso traducido debajo de la letra original",
                            true
                        )
                    )
                )
            )
        ),
        SettingSection(
            id = "accesibilidad",
            blockNumber = 12,
            title = "Accesibilidad",
            icon = Icons.Outlined.AccessibilityNew,
            summary = "Texto, contraste, háptica y movimiento",
            groups = listOf(
                SettingGroup(
                    items = listOf(
                        SettingItem.Toggle("haptica", "Respuesta táctil", null, true),
                        SettingItem.Toggle("letraGrande", "Textos más grandes", null, false),
                        SettingItem.Toggle("reducirAnimaciones", "Reducir animaciones", null, false),
                        SettingItem.Toggle("contraste", "Aumentar contraste del reproductor", null, false),
                        SettingItem.Choice(
                            "tamanoLetra",
                            "Tamaño de letras sincronizadas",
                            default = "m",
                            options = listOf(
                                ChoiceOption("s", "Pequeña"),
                                ChoiceOption("m", "Mediana"),
                                ChoiceOption("l", "Grande")
                            )
                        )
                    )
                )
            )
        ),
        SettingSection(
            id = "dispositivos",
            blockNumber = 13,
            title = "Conexiones y dispositivos",
            icon = Icons.Outlined.Devices,
            summary = "Dispositivos activos y salidas de audio",
            groups = listOf(
                SettingGroup(
                    title = "Este dispositivo",
                    items = listOf(
                        SettingItem.Info("telefono", "Este teléfono Android", "Activo")
                    )
                ),
                SettingGroup(
                    title = "Reproducción externa",
                    items = listOf(
                        SettingItem.Pending("cast", "Google Cast / AirPlay", "Disponible al integrar el SDK externo de transmisión"),
                        SettingItem.Pending("auto", "Android Auto", "Próximamente con servicio multimedia Media3")
                    )
                ),
                SettingGroup(
                    title = "Comportamiento de auriculares y salidas",
                    items = listOf(
                        SettingItem.Toggle("recordar", "Recordar último dispositivo de salida", null, true),
                        SettingItem.Toggle("pausarAlDesconectar", "Pausar al desconectar auriculares o Bluetooth", "Detiene el audio automáticamente al desenchufar", true),
                        SettingItem.Toggle("reanudarAlConectar", "Reanudar al conectar auriculares Bluetooth", "Continúa la reproducción si había sesión pausada", false)
                    )
                )
            )
        ),
        SettingSection(
            id = "info",
            blockNumber = 14,
            title = "Información y soporte",
            icon = Icons.Outlined.Info,
            summary = "Ayuda, privacidad, términos y licencias",
            groups = listOf(
                SettingGroup(
                    items = listOf(
                        SettingItem.Info("version", "Versión instalada", com.example.BuildConfig.VERSION_NAME),
                        SettingItem.Info("build", "Compilación", com.example.BuildConfig.VERSION_CODE.toString()),
                        SettingItem.Info("licencias", "Fuentes y licencias", "Geist · LRCLIB · Material Icons"),
                        SettingItem.Info("privacidadDoc", "Privacidad", "Tus datos permanecen en este teléfono"),
                        SettingItem.Info("soporte", "Contacto y soporte", "VIBEATS Official")
                    )
                )
            )
        ),
        SettingSection(
            id = "gestos",
            blockNumber = 15,
            title = "Gestos",
            icon = Icons.Outlined.TouchApp,
            summary = "Deslizar para eliminar, añadir o reproducir a continuación",
            groups = listOf(
                SettingGroup(
                    title = "Gestos en listas, playlists y cola",
                    footer = "Desliza cualquier canción a la derecha para ponerla a continuación, o hacia la izquierda en tus playlists y cola para quitarla o añadirla rápido.",
                    items = listOf(
                        SettingItem.Toggle(
                            "deslizarSiguiente",
                            "Deslizar derecha: Reproducir a continuación",
                            "Inserta la pista justo después de la canción actual",
                            true
                        ),
                        SettingItem.Toggle(
                            "deslizarEliminar",
                            "Deslizar izquierda: Eliminar o añadir",
                            "Elimina en playlists y cola; en otras listas añade a tu lista o cola",
                            true
                        ),
                        SettingItem.Toggle(
                            "deslizarReproductor",
                            "Deslizar portada para cambiar de canción",
                            "Pasa a la canción anterior o siguiente deslizando sobre la carátula",
                            true
                        ),
                        SettingItem.Toggle(
                            "hapticaGestos",
                            "Vibración háptica en gestos",
                            "Confirma con una vibración breve cuando se activa el gesto",
                            true
                        )
                    )
                )
            )
        )
    )

    fun getSection(id: String): SettingSection? = sections.firstOrNull { it.id == id }
    fun getItem(sectionId: String, key: String): SettingItem? =
        getSection(sectionId)?.groups?.flatMap { it.items }?.firstOrNull { it.key == key }
    fun settingKey(sectionId: String, key: String): String = "$sectionId.$key"

    fun allResettableKeysInSection(sectionId: String): List<String> {
        val base = getSection(sectionId)?.groups
            ?.flatMap { it.items }
            ?.filter { it is SettingItem.Toggle || it is SettingItem.Choice }
            ?.map { settingKey(sectionId, it.key) }
            .orEmpty()
        val extra = when (sectionId) {
            "calidad" -> listOf(EqPresetsCatalog.SETTINGS_KEY_EQ_CONFIG)
            "gestos" -> listOf(GesturesDefaults.SETTINGS_KEY_GESTURES_CONFIG)
            else -> emptyList()
        }
        return (base + extra).distinct()
    }
}

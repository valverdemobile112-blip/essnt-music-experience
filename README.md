<div align="center">
  <img src="app/src/main/res/drawable/ic_essnt_logo_v7.png" alt="VIBEATS Logo" width="110" />

  # VIBEATS · v20.0.0

  **Reproductor y plataforma musical nativa para Android con identidad oficial v2, experiencia audiovisual vibeMIT 4 *No AI Voice / Pure Music Experience* (20 minutos exactos, 11 capítulos automáticos con tus canciones reales como banda sonora, portadas y fondos vibrantes sin voces de IA), filtro estricto de contenido 100 % musical, optimización global de rendimiento, asistente oficial VIBE AI (Google Gemini), configuración modular por 8 burbujas, ecualizador Pro de 7 bandas, diseño *Liquid Glass*, descargas offline, motor *EXTREME MODE*, fundido cruzado dual-deck y *VIBEMINT 2.0*.**

  ![Platform](https://img.shields.io/badge/Android-API%2024%E2%80%9336-3DDC84?style=for-the-badge&logo=android&logoColor=white)
  ![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
  ![Material 3](https://img.shields.io/badge/Material%20Design%203-Liquid%20Glass-0A84FF?style=for-the-badge)
  ![Version](https://img.shields.io/badge/Release-v20.0.0%20(build%202000)-FF2D55?style=for-the-badge)
</div>

---

## Acerca del proyecto

**VIBEATS** *(anteriormente ESSNT MUSIC)* es una aplicación musical nativa para Android desarrollada íntegramente en **Kotlin**, **Jetpack Compose** y **Material 3**, diseñada para ofrecer una experiencia sonora potente, fluida hasta **144 Hz** y visualmente inmersiva tanto en formato vertical como horizontal.

El proyecto combina streaming y descubrimiento musical público de YouTube, sincronización opcional con cuenta de YouTube, reproducción de música local sin permisos invasivos, procesamiento DSP real en tiempo de ejecución y analítica personal anual sin datos ficticios.

---

## Características destacadas (v20.0.0)

### vibeMIT 4 · No AI Voice / Pure Music Experience (20:00)
- **Pura música real del usuario + cero voces artificiales:** elimina por completo cualquier narración o Text-to-Speech. Cada capítulo y escena reproduce automáticamente canciones reales de tu historial (artista top, canción #1, favoritas, álbumes verificados y descubrimientos).
- **Estilo visual dinámico VIBEATS (20:00 exactos):** 11 capítulos automáticos con portadas originales animadas, fotos de artistas, fondos vibrantes cambiantes, visualizaciones estadísticas e informe anual exportable (`.txt` / `.json`).

### Optimización Global y Filtro Estricto Musical
- **Rendimiento técnico optimizado:** deduplicación single-flight en búsquedas y metadatos, `LruCache` acotado por bytes para portadas (`<= 24 MB` con submuestreo adaptativo) y mejora de `2.10x` en el *hot-path* de clasificación y deduplicación de pistas.
- **Contenido estrictamente musical (`MusicContentFilter`):** exclusión previa a visualización de vlogs, reacciones, retos, humor, reseñas, podcasts, gameplays y videos no musicales.

### VIBE AI · Asistente inteligente oficial (`VIBE ASISTEMT`)
- **Acceso rápido y diagnóstico real de Firebase AI Logic / App Check:** selector de modelo (`gemini-3.5-flash-lite` por defecto, `gemini-4-hydrogen` y `gemini-3.8-flash`), renovación controlada de token App Check, redacción automática de secretos y panel de diagnóstico en vivo en *Conectores* y *Acerca de*.
- **Control musical y conversación en tiempo real:** herramientas conectadas a VIBEATS (reproducción, búsqueda real, cola, playlists inteligentes, biblioteca, favoritos, estadísticas, *Mood Engine* de 8 estados), continuidad resumida para conversaciones largas, tarjetas reproducibles en chat, menú `+` Liquid Glass, menú lateral con *Modo oscuro* y **Modo Voz** interactivo con onda dinámica.

### Ultimate Settings System (Configuración por 8 Burbujas)
- **Centro de control por burbujas independientes:** 8 burbujas jerárquicas (*Cuenta y Dispositivos*, *Experiencia Musical*, *Biblioteca y Contenido*, *Personalización*, *Privacidad y Seguridad*, *Notificaciones y Accesibilidad*, *Sistema y Almacenamiento*, *Herramientas y Administración*), buscador global instantáneo y restablecimiento por ajuste, sección o burbuja.
- **Ecualizador Pro de 7 bandas + DSP real:** bandas `60 Hz – 15 kHz`, 15 presets, presets personalizados, preamp, balance estéreo y protección anti-clipping sobre audio local y online (`DynamicsProcessing`).
- **Dispositivos, Gestos y Diagnóstico reales:** monitor de conexión/desconexión de auriculares (`AudioDeviceCallback`), gestor independiente de gestos con panel de prueba en vivo y desglose real de almacenamiento en disco.

### Intro de marca, audio de alto impacto y estabilidad
- **Intro animada de 2,8 s y splash negro nativo:** al iniciar la app desde cero, un punto de luz recorre el logo VIBEATS v2 de la cola a la cabeza con dos pulsos de rebote, impacto violeta/magenta, `VIBEATS` letra por letra y `"Sentí la música"` (con toque para saltar y modo reducir movimiento).
- **Reproductor rediseñado y reproducción continua estable:** nuevo diseño vertical de portada a sangre con cápsula compacta **`Portada | Video`**, acceso **`♫ Letra >`**, controles amplios y elevados, barra de progreso más gruesa (`7 dp` / `13 dp`) y salida de audio en vivo; motor `YT.Player` sin carrera, `AudioFocus` nativo exclusivo para `MediaPlayer`, cortacircuitos contra saltos en cascada y comandos explícitos `onPlay`/`onPause` en `MediaSession`.
- **EXTREME MODE (procesamiento DSP real):** sistema de potencia sonora con activación independiente, medidor visual de potencia, control de intensidad y límites de seguridad combinando `LoudnessEnhancer`, `Equalizer`, `BassBoost`, foco de audio nativo y `DynamicsCompressorNode` en WebAudio.
- **Crossfade Dual-Deck (0–12 s):** motor de fundido cruzado real con curva **equal-power** (`cos`/`sin`), temporización monotónica (`SystemClock.elapsedRealtime`), soporte para pista local y streaming, y latido persistente en `EssntPlaybackService`.
- **Gestión de salida y batería Bluetooth real:** lectura del nivel de batería en auriculares TWS (izquierdo, derecho y estuche cuando el hardware lo reporta) o parlantes conectados, además de cambio rápido de dispositivo desde el reproductor.

### Experiencia visual y descargas
- **Descargas offline por playlist y almacenamiento real:** menú de opciones **3 puntos (`⋮`)** en playlists con descarga al almacenamiento interno de la app (sin pedir permisos adicionales), gestión en **Descargas** y cálculo real de bytes en **Configuración → Almacenamiento**.
- **Interfaz Liquid Glass adaptativa y Modo Horizontal:** tema claro blanco puro y tema oscuro negro profundo, barra lateral flotante (`NavigationRail`), reproductor de dos paneles, gesto de cierre deslizando hacia abajo y aislamiento táctil preciso.

### Descubrimiento, letras y analítica
- **Motor de búsqueda optimizado:** expansión progresiva de consultas sin restringir resultados a *"official audio"*, normalización sin tildes, puntuación por relevancia musical, preservación de variantes (*live*, *remix*, *acoustic*) y filtrado de ruido.
- **Letras sincronizadas + Traducción inteligente:** cliente LRCLIB en tiempo real con desplazamiento por verso, división de duetos y traducción automática al idioma seleccionado en la app.
- **VIBEMINT 2.0:** resumen anual interactivo de 14 capítulos con datos 100 % reales y tarjetas PNG exportables de `1080×1920`.
- **Biblioteca y listas externas:** creación de playlists, listas COLAB, importación desde enlaces de YouTube / YouTube Music / Spotify y reproductor nativo para archivos locales (`OpenMultipleDocuments`).

---

## Arquitectura del proyecto

```text
├── app/src/main/java/com/example/
│   ├── data/
│   │   ├── Store.kt                  # Estado global, cola, crossfade dual-deck y ticker unificado
│   │   ├── YouTubeApi.kt             # Búsqueda progresiva, ranking musical y extracción pública
│   │   ├── ReplayStats.kt            # Motor analítico VibeMint 2.0 con métricas reales
│   │   ├── LyricsApi.kt              # Cliente LRCLIB + sincronización LRC y traducción
│   │   ├── SettingsSchema.kt         # Esquema completo de configuración (15 bloques)
│   │   └── UpdaterApi.kt             # Verificador de actualizaciones en GitHub + SHA-256
│   ├── service/
│   │   └── EssntPlaybackService.kt   # Servicio en primer plano, MediaSession y tick en segundo plano
│   └── ui/
│       ├── screens/                  # Inicio, Explorar, Radio, Biblioteca, Buscar, Reproductor y VibeMint
│       ├── components/               # Liquid Glass, tarjetas PNG VibeMintShareCard, menús y portadas
│       └── theme/                    # ColorScheme, tipografía local y tokens visuales
├── lanzamientos/                     # APK release firmado vigente y su archivo .sha256
└── .github/workflows/release.yml     # Pipeline CI de compilación, pruebas y GitHub Releases
```

---

## Descarga y compilación

### Último lanzamiento en el repositorio
- **Archivo APK:** `lanzamientos/VIBEATS-v20.0.0.apk`
- **Versión:** `20.0.0` (`versionCode = 2000`)
- **Application ID:** `com.aistudio.essntmusic.xqkwmr`
- **Verificación SHA-256:** `lanzamientos/VIBEATS-v19.0.0.apk.sha256`

### Compilar desde código fuente
```sh
# Ejecutar pruebas unitarias y compilar APK debug
./gradlew :app:testDebugUnitTest :app:assembleDebug

# Compilar APK release firmado
./gradlew :app:assembleRelease
```

---

## Licencia y uso
Proyecto Android desarrollado para **VIBEATS**. Las claves privadas o tokens de API opcionales (YouTube Data API v3, Spotify o configuraciones personales) se gestionan mediante variables de entorno locales y nunca deben incluirse en el control de versiones.

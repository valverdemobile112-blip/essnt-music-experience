<div align="center">
  <img src="app/src/main/res/drawable/ic_essnt_logo_v7.png" alt="VIBEATS Logo" width="110" />

  # VIBEATS · v11.0.0

  **Reproductor y plataforma musical nativa para Android con diseño *Liquid Glass*, portada animada estilo *Canvas*, descargas offline por playlist, motor de audio *EXTREME MODE*, fundido cruzado real de doble pista, letras sincronizadas con traducción inteligente y *VIBEMINT 2.0*.**

  ![Platform](https://img.shields.io/badge/Android-API%2024%E2%80%9336-3DDC84?style=for-the-badge&logo=android&logoColor=white)
  ![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
  ![Material 3](https://img.shields.io/badge/Material%20Design%203-Liquid%20Glass-0A84FF?style=for-the-badge)
  ![Version](https://img.shields.io/badge/Release-v11.0.0%20(build%201100)-FF2D55?style=for-the-badge)
</div>

---

## Acerca del proyecto

**VIBEATS** *(anteriormente ESSNT MUSIC)* es una aplicación musical nativa para Android desarrollada íntegramente en **Kotlin**, **Jetpack Compose** y **Material 3**, diseñada para ofrecer una experiencia sonora potente, fluida hasta **144 Hz** y visualmente inmersiva tanto en formato vertical como horizontal.

El proyecto combina streaming y descubrimiento musical público de YouTube, sincronización opcional con cuenta de YouTube, reproducción de música local sin permisos invasivos, procesamiento DSP real en tiempo de ejecución y analítica personal anual sin datos ficticios.

---

## Características destacadas (v11.0.0)

### Audio de alto impacto, estabilidad y transiciones
- **Reproducción continua estable:** sincronización atómica del estado deseado en el doble motor WebView para evitar saltos silenciosos donde avanza la portada sin iniciar el audio, recuperación automática ante pistas bloqueadas, gestión real de AudioFocus y temporizadores vivos en segundo plano.
- **EXTREME MODE (procesamiento DSP real):** sistema de potencia sonora con activación independiente, medidor visual de potencia, control de intensidad y límites de seguridad combinando `LoudnessEnhancer`, `Equalizer`, `BassBoost`, foco de audio nativo y `DynamicsCompressorNode` en WebAudio.
- **Crossfade Dual-Deck (0–12 s):** motor de fundido cruzado real con curva **equal-power** (`cos`/`sin`), temporización monotónica (`SystemClock.elapsedRealtime`), soporte para pista local y streaming, y latido persistente en `EssntPlaybackService`.
- **Gestión de salida y batería Bluetooth real:** lectura del nivel de batería en auriculares TWS (izquierdo, derecho y estuche cuando el hardware lo reporta) o parlantes conectados, además de cambio rápido de dispositivo desde el reproductor.

### Experiencia visual, portadas Canvas y descargas
- **Portadas animadas estilo Canvas (opcional):** movimiento orgánico continuo en las portadas del reproductor (`PORTADA` y modo horizontal) activable o desactivable desde **Configuración → Apariencia** manteniendo intacto el tamaño y estética.
- **Descargas offline por playlist y almacenamiento real:** nuevo menú de opciones **3 puntos (`⋮`)** en playlists con descarga al almacenamiento interno de la app (sin pedir permisos adicionales), gestión en **Descargas** y cálculo real de bytes en **Configuración → Almacenamiento**.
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
- **Archivo APK:** `lanzamientos/VIBEATS-v11.0.0.apk`
- **Versión:** `11.0.0` (`versionCode = 1100`)
- **Application ID:** `com.aistudio.essntmusic.xqkwmr`
- **Verificación SHA-256:** `lanzamientos/VIBEATS-v11.0.0.apk.sha256`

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

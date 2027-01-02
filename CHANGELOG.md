# Changelog — VIBEATS

## [30.0.0] — 2027-01-01 (versionCode 3000 · Lanzamiento Público Global)
### VIBEATS 30.0.0 — LIQUID GLASS TRANSLÚCIDO, LETRAS SIN RETRASO, 7 SUGERENCIAS POR PLAYLIST Y TRANSICIONES GLOBALES
- **01 Home Limpio sin Módulo Superior IA (`HomeScreen.kt`):**
  - Eliminada la tarjeta superior *"Seguir escuchando"* con ícono IA (`SmartHomeInsightsBar`), preservando intactas las tarjetas de *Experiencia Musical* y la identidad visual de Inicio.
- **02 Sincronización Calibrada y Vista Compacta de Letras (`LyricsApi.kt`, `PlayerScreen.kt`):**
  - Nuevo calibrador `LyricsSyncTiming` (`0.78 s` YouTube / `0.36 s` local), reloj monotónico anti-retroceso y cálculo proporcional `scrollAnchorOffsetPx` para que el verso que se está cantando quede iluminado a tiempo y siempre visible en la parte superior/media sin usar pantalla completa (manteniendo intacta la vista en pantalla completa).
- **03 Barra de Navegación Liquid Glass Translúcida con Íconos Ampliados (`LiquidGlass.kt`, `MiniPlayerBar.kt`, `EssntApp.kt`):**
  - Relleno óptico translúcido (`0.28f`/`0.34f`) con banda cáustica superior más luminosa, meniscos nítidos, cápsula inferior de `70 dp` con íconos ampliados (`26 dp` en tabs / `30 dp` en Buscar / `27 dp` colapsados / `24 dp` rail) y píldora activa brillante.
- **04 7 Sugerencias Personalizadas en Todas las Playlists (`SmartQueueEngine.kt`, `CollectionScreens.kt`, `EssntApp.kt`, `Store.kt`):**
  - Cada playlist (personales, *Canciones favoritas*, editoriales y playlists de YouTube) muestra 7 recomendaciones al final basadas estrictamente en los artistas y géneros de las canciones que ya contiene (sin repetir canciones existentes) con botón `+` conectado.
- **05 Transición Suave Entre Canciones Incluso Sin Crossfade (`CrossfadeMath.kt`, `Store.kt`):**
  - Nuevas curvas `smoothEntryGain` (`0.05 -> 1.0`) y `smoothExitGain` (`1.0 -> 0.0`) aplicadas tanto a `MediaPlayer` local como a los decks de YouTube para evitar cortes bruscos o entradas repentinas entre pistas.
- **06 Transiciones Direccionales en Toda la App (`EssntApp.kt`, `DeepEvolutionGlass.kt`, `GlobalSheets.kt`):**
  - Transiciones direccionales push/pop entre pantallas (`Home`, `Biblioteca`, `Configuración`, `Playlists`, `My Auriculars`, etc.), deslizamiento direccional entre pestañas principales, popovers con deslizamiento + spring y menús desplegables suavizados con `animateContentSize` / `AnimatedVisibility`.

## [29.0.0] — 2027-01-01 (versionCode 2900 · Lanzamiento Público Global)
### VIBEATS 29.0.0 — DEEP EVOLUTION MASTER TRANSFORMATION
- **01 Liquid Glass System Aislado & Motion Design (`DeepEvolutionGlass.kt`):**
  - Nuevas superficies reutilizables `DeepGlassSurface`, `DeepGlassPopoverMenu`, `DeepGlassPanel`, `DeepGlassActionChip` (`48 dp` + microinteracción spring) y `DeepMotionSpecs`, completamente aisladas de `LiquidGlass.kt` para no alterar ninguno de los 3 componentes protegidos.
- **02 Audio Intelligence & VIBE HELLO (`VibeAudioIntelligence.kt`, `VibeHelloEngine.kt`, `Store.kt`, `PlayerScreen.kt`):**
  - Motor de perfilado por metadatos reales (`METADATA_HEURISTIC`, `isMeasuredFromPcm = false`, sin BPM/tonalidad fabricados) con popover honesto en Now Playing (`player_audio_intel_button` / `DeepGlassPopoverMenu`).
  - Motor de crossfade dual-deck `VIBE HELLO` con 4 estrategias equal-power (`TEMPO_COMPATIBLE_SMOOTH`, `LOW_ENERGY_BRIDGE`, `SHORT_PUNCHY`, `OUTRO_SAFE_FADE`), límites seguros para pistas cortas e indicador flotante real (`VibeHelloTransitionBanner`).
- **03 Letras Multi-Proveedor con Caché TTL (`LyricsApi.kt`, `Store.kt`):**
  - Contrato desacoplado `LyricsProvider`, caché LRU acotada (`128` entradas, TTL `24 h` aciertos / `30 min` vacíos), proveedor secundario público `LyricsOvhProvider` (solo texto plano, sin timestamps inventados) y `LyricsProviderRegistry` con fallback automático (`LRCLIB` → `LYRICS.OVH`).
- **04 Smart Home, Smart Queue, Search & Biblioteca (`SmartQueueEngine.kt`, `HomeScreen.kt`, `SearchScreen.kt`, `LibraryScreen.kt`, `PlayerScreen.kt`):**
  - `SmartHomeInsightsBar` con datos reales de escucha (`continueTrack`, género top, minutos reales).
  - `SearchSmartSuggestionsRow` sin acentos con tolerancia a subsecuencias sobre historial, artistas y géneros.
  - Panel de **Sugerencias inteligentes** en la cola de YouTube dentro de `PlayerScreen` (`DeepGlassPanel` + acción *Siguiente*).
  - Buscador interno (`library_internal_search`) y filtros consistentes (`Todo`, `Playlists`, `Favoritas`) para YouTube y listas locales, ubicados estrictamente debajo del carrusel protegido y VIBE FLAME.
- **05 Visualizador de Espectro Real (`RealAudioVisualizerEngine.kt`):**
  - Análisis FFT real de 16 bandas logarítmicas mediante Android `Visualizer` sobre sesiones locales `MediaPlayer` con permiso `RECORD_AUDIO` concedido, en `StateFlow` aislado y apagado inmediato en pausa/cierre (cero barras aleatorias).
- **06 Auditoría de Licencias GPL-3.0 (`LICENSES_AUDIT.md`) y Regresión Protegida:**
  - Verificación completa de dependencias (Apache-2.0 / EPL-1.0 / Google SDK Terms; cero código, binarios ni modelos ONNX de BitChord).
  - **Componentes protegidos intactos:** *Main Navigation Bar*, *Music Experience Cards*, *VIBE FLAME* y `LiquidGlass.kt` sin modificaciones respecto a `v28.1.0`.
- **07 Pruebas y Publicación:**
  - `DeepEvolutionTest.kt` ampliada a 13 tests. **106/106 tests unitarios**, `assembleDebug`, `assembleRelease` y `lintVitalRelease` aprobados sin errores.
  - Eliminadas versiones anteriores en `lanzamientos/` y publicados `VIBEATS-v29.0.0-release.apk`, `VIBEATS-v29.0.0-debug.apk` y sus `.sha256`.

## [28.1.0] — 2027-01-01 (versionCode 2810 · Lanzamiento Público Global)
### VIBEATS 28.1.0 — FINAL PLAYBACK & NAVIGATION UPDATE
- **01 Crossfade Dual-Deck Real con Curva S Equal-Power (`CrossfadeMath.kt`, `Store.kt`):**
  - Transición simultánea real mediante curva S (`smoothstep`) mapeada a ganancia `cos`/`sin` **equal-power** para audio local (`MediaPlayer`) y doble reproductor YouTube WebView.
  - Eliminado el salto inicial (`0.04f` → `0.0f`), ampliada la espera de arranque real del deck entrante (`2800 ms` → `5500 ms` con 3 reintentos de reproducción) para evitar caídas al silencio mientras carga WebView, y ticks a `32 ms` con guardias de identidad ante saltos rápidos o pausas explícitas.
- **02 Sincronización y Claridad de Letras (`PlayerScreen.kt`):**
  - Ajuste de tolerancia de deriva (`0.35 s` y corrección hacia atrás `0.08 s`) y prevención de saltos redundantes de `animateScrollToItem` manteniendo intacta la iluminación uniforme de enunciado completo.
  - Nueva etiqueta discreta **"Letra sin sincronización temporal"** cuando solo hay letra plana disponible.
- **03 Playlists de YouTube — Buscador Interno y Eliminación Individual (`CollectionScreens.kt`, `GlobalSheets.kt`, `Store.kt`, `YouTubeAccountApi.kt`):**
  - Nueva barra de búsqueda instantánea (`Buscar en playlist`) por título o artista/canal con botón para limpiar y estado vacío dedicado.
  - Eliminación individual únicamente de esa playlist mediante gesto **deslizar** y menú de 3 puntos (**"Eliminar de esta playlist"**) con ventana de **Deshacer** y `DELETE /youtube/v3/playlistItems` real cuando hay token OAuth válido.
- **04 Liquid Glass 2.0 y Rediseño de los 5 Botones de Navegación (`LiquidGlass.kt`, `VibeNavIcons.kt`, `EssntApp.kt`):**
  - Superficie `LiquidGlassSurface` renovada con relleno calibrado, reflejo cáustico diagonal, brillo especular superior, rebote inferior sutil y borde refractivo doble manteniendo el contenido frontal nítido.
  - Nuevos íconos vectoriales en Canvas (`Inicio`, `Explorar`, `Radio`, `Biblioteca`, `Buscar`) integrados en barra inferior, barra lateral (`NavigationRail`) y botones colapsados, conservando la estructura, rutas, colores y dimensiones propias de VIBEATS.
- **05 Pruebas y Publicación:**
  - Nueva suite `PlaybackAndPlaylistTest.kt` (5 tests). **93/93 tests unitarios**, `assembleDebug`, `assembleRelease` y `lintVitalRelease` completados sin errores.
  - Eliminadas versiones anteriores en `lanzamientos/` y publicados `VIBEATS-v28.1.0-release.apk`, `VIBEATS-v28.1.0-debug.apk` y sus `.sha256`.

## [28.0.0] — 2027-01-01 (versionCode 2800 · Lanzamiento Público Global)
### VIBEATS 28.0.0 — VIBE FLAME (12 NIVELES 3D), PRECISIÓN REAL DE MINUTOS & LIQUID GLASS ARTWORK
- **01 VIBE FLAME — Sistema completo de rachas musicales con 12 niveles y llamas 3D (`com.example.vibeflame`):**
  - **Día 1 al entrar por primera vez:** inicialización automática en Día 1 (`CHISPA`), racha persistente local aislada (`SharedPreferences` JSON sin modificar `PersistedState` ni Firestore).
  - **Regla diaria real (> 5 min):** cada día se completa únicamente al superar `300 s` de reproducción efectiva real (excluyendo pausas, buffering y seeks), evitando duplicados y validando fechas.
  - **12 niveles oficiales exactos:** `CHISPA` (1–3), `BRASA` (4–6), `LLAMA` (7–13), `FOGATA` (14–20), `INCENDIO` (21–29), `INFERNO` (30–44), `FUEGO ETERNO` (45–59), `SOLAR` (60–89), `FÉNIX` (90–119), `CÓSMICA` (120–179), `SUPREMA` (180–249) y `LEGENDARIA` (250+).
  - **12 modelos 3D distintos (`VibeFlame3DIcon`):** cada nivel renderiza su propia silueta volumétrica animada en Canvas, núcleo luminoso, reflejos vítreos, sombras de contacto, chispas y anillos orbitales/corona en niveles superiores.
  - **Recuperaciones (máx. 5):** confirmación explícita antes de usar 1 recuperación, preservación del progreso previo, registro en historial y prevención de duplicados.
  - **Pantalla completa `VibeFlameScreen`:** fondo degradado luminoso paleta Spotify (`#1DB954`, `#000000`, `#FFFFFF`), tarjetas Liquid Glass, galería de 12 niveles, calendario mensual, historial y animación de evolución al subir de nivel.
  - **Insignia compacta en Biblioteca:** acceso rápido desde la esquina superior de `LibraryScreen` sin rediseñar el resto de Biblioteca.
- **02 Precisión real de minutos, reinicio único V28 y metadatos oficiales (`ReplayStats.kt`, `MusicMetadataApi.kt`, `Store.kt`):**
  - **Experiencia musical independiente:** permanece siempre visible aunque finalice VibeMIT.
  - **Reinicio único de estadísticas (`v28_stats_reset_done`):** limpia por única vez minutos previos y `replayPlays` al iniciar V28.0.0.
  - **Cero minutos simulados ni doble conteo:** eliminada la estimación falsa `total * 3.3f` y la suma duplicada `state.seconds / 60 + estimatedMinutes`; ahora se muestra únicamente `trackedMinutes` real.
  - **Tops ordenados por tiempo real (`listeningSeconds`):** artista oficial (sin canales genéricos como `Lyrics`/`VEVO`/`Topic`), canción oficial, **solo álbumes oficiales verificados** (excluye `Single` y títulos duplicados) y clasificador inteligente de géneros (separa correctamente **Reggaetón** vs **Pop** y **Trap** vs **Hip-Hop**).
- **03 Rediseño Liquid Glass con portadas oficiales (`LibraryExperienceScreen.kt`, `LibraryScreen.kt`):**
  - Las tarjetas del carrusel, el héroe, las secciones y las filas de ranking reemplazan los fondos planos de color por **portadas oficiales reales** detrás de velos degradados Liquid Glass proporcionales y bordes reflectantes.
- **04 Pruebas y distribución:**
  - Nueva suite `VibeFlameAndStatsTest.kt` y actualización de `StoreTest.kt`. **88/88 tests unitarios**, `assembleDebug` y `assembleRelease` pasaron sin errores.
  - Se conservan los archivos de `v27.2.0` en `lanzamientos/` junto a los nuevos `VIBEATS-v28.0.0-release.apk`, `VIBEATS-v28.0.0-debug.apk` y sus `.sha256`.

## [27.2.0] — 2027-01-01 (versionCode 2720 · Lanzamiento Público Global)
### VIBEATS 27.2.0 — LETRAS DE ENUNCIADO COMPLETO & EMPAREJAMIENTO ESTRICTO
- **01 Iluminación de enunciado completo (sin palabra x palabra ni subrayados):**
  - Se eliminó por completo la iluminación palabra por palabra / letra por letra en `PlayerScreen.kt`. Ahora **todo el verso (enunciado completo)** se enciende uniformemente al mismo tiempo en blanco brillante con transición suave de color, elevación spring y sombra suave sin subrayados, cajas ni rectángulos.
  - Se mantiene la sincronización fluida a 60 fps (`withFrameNanos`) y el muestreo de progreso de YouTube cada `100 ms`.
- **02 Corrección de raíz de letras equivocadas (`LyricsApi.kt`, `YouTubeApi.kt`, `Store.kt`):**
  - **Fix crítico del regex de limpieza:** se eliminó la regla agresiva que borraba todo después de la palabra `"with"` en títulos en inglés (ej. *"Stay With Me"* quedaba recortado a *"Stay"* y buscaba otra canción).
  - **Verificación estricta de identidad antes de aceptar una letra:** normalización sin tildes/puntuación, comparación por tokens y umbral mínimo obligatorio (`MIN_ACCEPTABLE_SCORE = 120`). Ya no permite que `syncedLyrics` haga ganar a una canción con título o artista distinto (ni `searchLyricsByQuery` toma el primer resultado ciegamente).
  - **Rechazo de variantes erróneas y desfasajes:** descarta pistas `instrumental`, `karaoke`, `cover`, `parodia`, `slowed`, `sped up`, `nightcore`, `8d`, `mashup` cuando la canción no los pide y rechaza diferencias de duración `> 45 s`.
  - **Detección de títulos invertidos de YouTube (`Título - Artista`):** `YouTubeApi.extractArtistAndTitle` detecta si el canal coincide con el lado derecho y lo invierte automáticamente; además `LyricsApi` prueba ambas orientaciones bajo validación estricta.
  - **Reintento automático con duración real:** si la duración de YouTube todavía era `0` y no hubo coincidencia, `Store` reintenta automáticamente al llegar la duración real del video.
- **03 Pruebas unitarias:** añadida suite `LyricsMatchingTest.kt` (8 casos nuevos). Los 80 tests unitarios, `assembleDebug` y `assembleRelease` pasaron sin errores.

## [27.1.0] — 2027-01-01 (versionCode 2710 · Lanzamiento Público Global)
### VIBEATS 27.1.0 — MY AURICULARS, LETRAS 60 FPS & VIBE AI GLOBAL
- **01 My Auriculars (Centro de Control de Auriculares Bluetooth):**
  - Nueva sección dedicada e independiente dentro de **Configuración** (`com.example.auriculars`), con tarjeta de acceso directo arriba de la grilla de 8 burbujas y entrada en búsqueda global.
  - Diseño minimalista en **blanco puro (`#FFFFFF`)** con burbujas 3D flotantes en la zona superior (dashboard del dispositivo, fila exacta de 3 burbujas de batería **`AURICULAR IZQUIERDO (L) | ESTUCHE | AURICULAR DERECHO (R)`** con `--` honesto cuando el hardware no reporta dato individual, y controles de audio compatibles) y filas completamente **planas sin sombras ni relieve** en la zona inferior (*Efectos de Sonido*, *Gestos*, *Ajustes Avanzados* y *Ayuda y Soporte*).
  - Detección automática inteligente en tiempo real mediante `BroadcastReceiver` (Caso A: 1 conectado → Dashboard; Caso B: múltiples → Selector; Caso C: ninguno → Estado vacío; Caso D: desconectado → Reconexión). Lectura real de códec A2DP, metadatos Bluetooth y disponibilidad de `Spatializer` (Android 13+). Sin valores falsos ni controles propietarios simulados.
- **02 VIBE AI en Compilación Global (Release):**
  - Corrección de la tarea Gradle `syncAppCheckSiteKey` para evitar sobrescribir o duplicar el recurso `recaptcha_site_key` cuando ya existe en `firebase_applet_config.xml` y cumplir con la API de variantes de AGP 9 (salida en `values/values.xml`).
  - Se conserva `RecaptchaAppCheckProviderFactory` en builds de Release con la clave aprovisionada. *(Nota: en APKs instalados fuera de Google Play se requiere que la clave reCAPTCHA Enterprise de Android en Google Cloud incluya el SHA-1 de firma correspondiente para evitar HTTP 403).*
- **03 Letras Sincronizadas 60 FPS + Elevación de Línea Completa:**
  - Muestreo de progreso de YouTube reducido de `250 ms` a `100 ms` (10 Hz) e interpolación continua a **60 fps** (`withFrameNanos`) anclada al reloj monotónico, eliminando el atraso de lectura.
  - Anticipación calibrada (`+0.38s` en YouTube, `+0.16s` en `MediaPlayer` local), iluminación progresiva palabra por palabra sin subrayados ni cajas/rectángulos, y animación spring de **elevación completa** (`translationY`, `scale` y sombra suave sobre el texto) cada vez que un verso se vuelve activo.
- **04 Playlists Avanzadas (Multi-selección, Orden y 7 Sugerencias):**
  - Nuevo modo **Seleccionar** en playlists propias con casillas múltiples, botón **Todas** y eliminación por lotes con **Deshacer** y sincronización en la nube (`removeBatchFromPlaylist`).
  - Filtros de ordenación: **Original**, **Título**, **Artista** y **Duración**, además de la barra de búsqueda integrada.
  - Sección **Sugerencias para tu playlist** debajo de la última canción con hasta **7 canciones recomendadas** basadas en los artistas/contenido dominante de la lista y botón `+` para añadirlas al instante.
- **05 Calidad y Estabilidad:**
  - Corrección de duplicado sintáctico en `VibeAiTest.kt`. Suite de pruebas unitarias (`testDebugUnitTest`), `assembleDebug` y `assembleRelease` ejecutados con éxito.

## [27.0.0] — 2027-01-01 (versionCode 2700 · Lanzamiento Público Global)
### VIBEATS 27.0.0 — THE NEXT MUSICAL EVOLUTION (ADVANCED PERFORM · 2027)
- **01 Letras Sincronizadas Avanzadas (Iluminación progresiva palabra por palabra):**
  - Implementación de iluminación progresiva directa sobre el texto en el reproductor principal (`PlayerScreen.kt`): el color y luminosidad de cada palabra se encienden suavemente en tiempo real a medida que avanza la canción sin cajas de realce, subrayados ni rectángulos de fondo.
  - Opacidad tenue previa (`alpha = 0.38f`) que transiciona a blanco brillante e iluminación activa (`alpha = 1.0f`) coordinada con `lineProgress`, con pausa y reanudación limpia sin desincronización.
- **02 Calidad de Audio Máxima (Lossless First):**
  - Insignias técnicas completas en pantalla de reproducción y ficha técnica: Códec de audio, Bitrate (kbps), Frecuencia de muestreo (kHz) y Profundidad de bits (16-bit / 24-bit Lossless).
  - Conservación de fuentes originales y procesamiento de alta fidelidad sin compresión destructiva.
- **03 Compatibilidad y Filtro Estricto de Música:**
  - Validación continua de disponibilidad, formato, duración y acceso al flujo de audio de cada pista.
  - Filtro estricto activo en búsqueda, exploración y reproducción que garantiza un catálogo 100 % musical.
- **04 Gestión de Playlists 2.0:**
  - Botón y barra de búsqueda dedicada **"Buscar en playlist"** en `CollectionScreens.kt` con filtrado en tiempo real por título y artista, botón de limpiar búsqueda y estado vacío intuitivo.
  - Gesto de deslizamiento individual **"Eliminar de lista de reproducción"** en `SwipeTrackRow.kt` que remueve la pista de la lista sin tocar el almacenamiento local ni borrar archivos originales.
- **05 VIBE SING (Experiencia Karaoke 2027):**
  - Nueva sección dedicada dentro de Explorar (`VibeSingScreen.kt`) con tres modos de reproducción independientes: **KARAOKE**, **COMPACTO** y **PANTALLA COMPLETA**.
  - Pistas optimizadas para cantar, visualización de métricas de voz y vista previa de letra interactiva con iluminación palabra por palabra.
- **06 Navegación Adaptativa Liquid Glass 3.0:**
  - Barra de navegación inferior flotante con morphing dinámico según desplazamiento (`EssntApp.kt`).
  - **Modo Expandido:** 5 pestañas completas (*Inicio, Explorar, Radio, Biblioteca, Buscar*) más mini-reproductor integrado.
  - **Modo Compacto:** 3 elementos flotantes independientes (`[Boton Inicio]` | `[Mini Reproductor]` | `[Boton Buscar]`) que aparecen al desplazarse hacia abajo y se expanden fluidamente al desplazarse hacia arriba.
- **07 Cierre Oficial VibeMIT 2026 y Bienvenida 2027:**
  - Pantalla cinematográfica conmemorativa (`VibeMintClosingScreen.kt`) con visuales generativos, cierre oficial de agradecimiento y bienvenida a la nueva era musical 2027.
- **08 Rendimiento Global y Estabilidad:**
  - Tiempos de renderizado optimizados, consumo de memoria reducido y cero regresiones en módulos existentes.

## [20.0.0] — 2026-12-31 (versionCode 2000 · Lanzamiento Público Global)
### VIBEATS 20.0.0 — vibeMIT 4 (NO AI VOICE · PURE MUSIC EXPERIENCE)
- **Prohibición absoluta de voces de IA (`ZERO TextToSpeech / ZERO locución`):** eliminado por completo `TextToSpeech`, cualquier narrador hablado y botones o lecturas de voz dentro del recorrido audiovisual de `20:00` (`VibeMintStageScreen.kt`, `VibeMintAudioEngine.kt`).
- **Las canciones reales del usuario son la banda sonora (`VibeMintSoundtrackPlayer.kt`, `VibeMintEngine.buildSoundtrackSchedule`):** motor aislado dentro de `vibemint/` que reproduce automáticamente canciones reales del historial, artistas destacados, himnos favoritos, álbumes verificados y descubrimientos sincronizados con cada capítulo y escena sin alterar el reproductor principal ni inflar conteos.
- **Formato audiovisual estilo Spotify Wrapped con identidad VIBEATS (`VibeMintCharts.kt`, `VibeMintChapterViews.kt`):** fondos vibrantes con degradados dinámicos que cambian en cada escena, portadas y fotografías grandes animadas con pulso musical, collages flotantes, estadísticas animadas (anillos, dona, barras mensuales, pulso 24h y radar de 6 ejes) y flujo 100 % automático de `20:00` con solo pulsar reproducir.
- **Conservación de los pilares 18.0.0 y reproductor principal:** se mantienen intactos el reproductor principal, las optimizaciones de rendimiento y el filtro estricto de contenido musical (`MusicContentFilter.kt`).

## [19.0.0] — 2026-12-31 (versionCode 1900 · Lanzamiento Público Global)
### VIBEATS 19.0.0 — THE YEAR IN MUSIC (vibeMINT 3 · Resumen Anual Audiovisual de 20 Minutos)
- **Rediseño total de vibeMINT 3 (cero encuestas, cero cuestionarios, cero exámenes):**
  - **Experiencia audiovisual personalizada de exactamente 20:00 minutos (`1200 s`)** dividida en 11 capítulos continuos con marcas exactas: *01 Introduction (00:00–01:00)*, *02 Your Year in Music (01:00–02:30)*, *03 Your Top Artists (02:30–04:30)*, *04 Your Top Songs (04:30–06:30)*, *05 Your Albums (06:30–08:00)*, *06 Your Musical Taste (08:00–10:00)*, *07 Your Music Through the Months (10:00–12:00)*, *08 Your Discoveries (12:00–13:30)*, *09 Advanced Music Statistics (13:30–16:00)*, *10 Your Music Identity (16:00–18:00)* y *11 The Final Recap (18:00–20:00)*.
  - **100 % datos reales de VIBEATS (`VibeMintEngine.kt`):** cálculo real de Top 10 Artistas, Top 10 Canciones, canciones favoritas en rotación, álbumes verificados (`albumName` + enriquecimiento `MusicMetadataApi`), géneros predominantes, tiempo total medido vs. estimado, actividad mensual, evolución entre períodos, cambios de hábitos por horario, descubrimientos (artistas, canciones y géneros), comparativas anuales e identidad musical.
  - **Auditoría explícita de disponibilidad e integridad:** distingue datos confirmados de períodos sin registros en VIBEATS sin inventar estadísticas ni asumir ausencia de escucha musical, conservando la duración completa de `20:00` incluso con historiales reducidos.
  - **Video interactivo y música integrada (`VibeMintStageScreen.kt`, `VibeMintChapterViews.kt`, `VibeMintAudioEngine.kt`):** controles de pausar/reanudar, línea temporal global `00:00–20:00`, salto entre los 11 capítulos, narrador opcional (`TextToSpeech`), banda sonora adaptativa por capítulo aislada del reproductor principal, apertura directa de artistas y canciones en VIBEATS, compartición de momentos destacados e informe anual completo exportable a `.txt` y `.json`.
- **Conservación de los pilares 18.0.0:** se mantienen intactos la optimización global de rendimiento y el filtro estricto de contenido exclusivamente musical (`MusicContentFilter.kt`), así como el reproductor principal de VIBEATS sin modificaciones.

## [18.0.0] — 2026-12-31 (versionCode 1800 · Lanzamiento Público Global)
### VIBEATS 18.0.0 — THE NEXT EVOLUTION (vibeMINT 3 · Optimización Global · Filtro Estricto Musical)
- **Pilar 01 · vibeMINT 3 (`app/src/main/java/com/example/vibemint/`, acceso directo en `ReplayScreen` y ruta aislada `Route.VibeMint3`):**
  - **Experiencia audiovisual interactiva de ~15 minutos (900 s exactos):** 12 capítulos especializados (*Introduction*, *Welcome Experience*, *Music Identity*, *Music Discovery*, *Music Perception*, *Listening Experience*, *Emotional Connection*, *Interactive Challenges*, *Advanced Analysis*, *Intelligence Insights*, *Personalization* y *Final Report*).
  - **Escenario audiovisual sincronizado y música ambiental adaptativa aislada:** motor PCM independiente (`VibeMintAudioEngine` / `VibeMintDsp` sobre `AudioTrack`, 100 % aislado del reproductor principal) con presets por capítulo, fundidos cruzados, control independiente de volumen e intensidad, pausa/atenuación automática durante interacciones o narración `TextToSpeech`, analizador espectral de 24 bandas y ondas armónicas usando el logo oficial `vibeats_logo_v2` / `vibeats_marca_v2` sin modificaciones.
  - **Participación activa, pruebas reales de oído y ramificación adaptativa:** selección simple, múltiple, escalas 1–5, selección de géneros, comparaciones A/B, pruebas reales de discriminación de tempo, consonancia y brillo tímbrico, y desafío rítmico interactivo en vivo (100 BPM) con medición real de toques.
  - **Estadísticas avanzadas e informe individual:** gráficos animados (anillo de consistencia, gráfico circular/dona, radar de 6 ejes, barras de hábitos/emociones, comparadores bipolares de dimensiones y curva de evolución por capítulo), explicación transparente de metodología (sin diagnósticos clínicos ni datos inventados), guardado persistente local (`vibemint3_reports.json`) y exportación/compartición real en `.txt` y `.json` mediante `FileProvider`.
- **Pilar 02 · Optimización Global de Rendimiento (sin cambios visibles ni estructurales):**
  - **Red y deduplicación (`YouTubeApi.kt`, `MusicMetadataApi.kt`):** Regex precompilados, deduplicación single-flight (`Mutex` + `CompletableDeferred`) para búsquedas, Charts y retratos de artistas, y lectura HTML acotada (`1.6 MB`). Mejora medida en benchmark JVM: `YouTubeApi` hot-path bajó de `1627.05 ms` a `775.26 ms` (**2.10x más rápido / -52.4 % tiempo de CPU**).
  - **Imágenes, caché y Compose (`RemoteArtwork.kt`, `LyricsApi.kt`, `OfflineDownloadManager.kt`, `Store.kt` y pantallas principales):** `LruCache` acotado por bytes (`<= 24 MB`), decodificación adaptativa (`360 px` en miniaturas de lista `<= 80 dp` vs `960 px` en carátula principal), `albumCache` LRU acotado a `160` entradas, recorrido único de almacenamiento y memoización de colores/listados para evitar recomposiciones redundantes.
- **Pilar 03 · Filtro Estricto de Contenido Exclusivamente Musical (`MusicContentFilter.kt`):**
  - Clasificador previo a visualización integrado en `YouTubeApi`, `Store` (inicio, géneros, búsqueda, importación y playlists públicas) y `VibeAiToolsExecutor` que excluye *challenges*, bromas, humor, memes, reacciones (*reacciona*, *reacciones*, *reacts*), vlogs, *GRWM*, tutoriales, reseñas, *unboxing*, *gameplay*, podcasts, compilaciones, shorts y videos no musicales con música de fondo, exigiendo evidencia musical positiva en candidatos no verificados sin alterar el reproductor.

## [17.3.0] — 2026-12-31 (versionCode 1730 · Compilación personal Debug)
### VIBEATS 17.3.0 · Compilación personal con Debug App Check asistido en dispositivo
- **Propósito:** edición personal (`debug` APK, no distribución global) para ejecutar VIBE AI directamente en el teléfono del propietario mediante **`DebugAppCheckProviderFactory`** sin depender de la validación de score de reCAPTCHA Enterprise para APKs fuera de Google Play ni de ADB/Logcat.
- **Cambios en VIBE AI (`VibeAiAppCheck.kt`, `VibeAiDiagnostics.kt`, `VibeAiHostScreen.kt`, `VibeAiHomeAndChatScreens.kt`):**
  - Persistencia síncrona (`.commit()`) de un UUID estable de dispositivo como secreto de depuración de Firebase App Check cuando no llega por Intent (`BuildConfig.DEBUG == true` exclusivamente).
  - Exposición segura **solo en compilaciones debug** del UUID local con botones de un toque **Copiar token debug** y **Abrir Firebase App Check** tanto en *Conectores VIBE AI* / *Acerca de* como dentro de la tarjeta de error si aún falta autorizarlo en Firebase Console.

## [17.2.0] — 2026-12-31 (versionCode 1720)
### VIBEATS 17.2.0 · Corrección de `Too many attempts.` y pre-verificación real de App Check en VIBE AI
- **Alcance estricto:** cambios limitados exclusivamente a **VIBE AI** (`app/src/main/java/com/example/vibeai/`), pruebas unitarias (`VibeAiTest.kt`), versión (`app/build.gradle.kts`) y documentación.
- **Causa raíz identificada en v17.1.0 (`firebase-appcheck:20.0.0` + `firebase-ai:18.1.0`):**
  - Cuando el intercambio `exchangeRecaptchaEnterpriseToken` fallaba, `AppCheckHeaderProvider` de Firebase AI ocultaba el error real y enviaba un token inválido a Gemini (`403 Firebase App Check token is invalid.`).
  - Acto seguido, el reintento forzado inmediato (`getAppCheckToken(true)`) chocaba con `RetryManager` y devolvía `Too many attempts.`, ocultando el código HTTP y motivo original del servidor.
- **Soluciones reales implementadas (`VibeAiAppCheck.kt`, `VibeAiDiagnostics.kt`, `VibeAiGeminiEngine.kt`, `VibeAiViewModel.kt`, `VibeAiHostScreen.kt`):**
  - **Pre-verificación sin forzar (`forceRefresh = false`):** `VibeAiGeminiEngine` valida el token de App Check antes de llamar a `Firebase.ai`, capturando directamente el error real de red/reCAPTCHA/HTTP sin dejar que `AppCheckHeaderProvider` lo enmascare ni disparar reintentos ciegos.
  - **Gestión de enfriamiento (`APP_CHECK_THROTTLED`):** nuevo estado de enfriamiento que impide llamadas repetidas a `getAppCheckToken(true)` mientras `RetryManager` esté bloqueado, evitando bucles y bloqueos de `Too many attempts.`.
  - **Preservación de causa raíz:** `lastRealAppCheckError` conserva el último error HTTP/reCAPTCHA real incluso si luego ocurre `Too many attempts.`, mostrándolo en *Ver detalle*, *Conectores* y *Acerca de*.
  - **Validación de clave y firma:** validación de formato de `recaptcha_site_key` (`6L…`) y verificación informativa del SHA-1 real del APK instalado en el panel de diagnóstico.
  - **Diagnóstico seguro en UI:** el botón **Ejecutar diagnóstico** ahora consulta sin forzar renovación; se añade **Forzar renovación de token** (deshabilitado durante el enfriamiento).

## [17.1.0] — 2026-12-31 (versionCode 1710)
### VIBEATS 17.1.0 · Reparación de Firebase AI Logic / App Check y evolución de VIBE AI
- **Alcance estricto:** actualización centrada exclusivamente en el módulo **VIBE AI** (`app/src/main/java/com/example/vibeai/`) y su configuración Firebase asociada (`gen-lang-client-0620879859`). Sin cambios en el reproductor, biblioteca, navegación principal ni otros módulos de VIBEATS.
- **Reparación y endurecimiento de Firebase AI Logic / App Check (`VibeAiAppCheck.kt`, `VibeAiDiagnostics.kt`, `VibeAiGeminiEngine.kt`):**
  - Re-aprovisionamiento sincronizado de Firebase (`firestore` + `ai_logic`) con los certificados SHA-1/SHA-256 reales de `debugConfig` para `com.aistudio.essntmusic.xqkwmr`.
  - Nuevo `VibeAiAppCheckManager` con guardia `AtomicBoolean` contra doble instalación, renovación automática explícita (`setTokenAutoRefreshEnabled(true)`), detección de placeholders de `recaptcha_site_key`, chequeo real de Google Play Services y adquisición/renovación de token con timeout acotado sin registrar nunca valores sensibles.
  - Recuperación automática controlada: ante errores recuperables de token App Check inválido o expirado se ejecuta **un único** intento de renovación forzada (`getAppCheckToken(true)`), evitando bucles infinitos y failover innecesario de modelo en errores `403`.
- **Diagnóstico real y privacidad de registros (`VibeAiDiagnostics.kt`, `VibeAiHostScreen.kt`, `VibeAiModels.kt`, `VibeAiViewModel.kt`):**
  - Clasificación estructurada de errores (conectividad, inicialización Firebase, token debug no registrado, token inválido, atestación, cuota, modelo no disponible, timeout, servidor y respuesta vacía) con mensajes honestos diferenciados para debug vs. release.
  - Redacción automática de secretos (`JWT`, `AIza…`, `Bearer`, `token=`, cadenas largas) en `VibeAiErrorLog` y en el detalle técnico mostrado en UI.
  - Diálogos **Conectores** y **Acerca de** actualizados para reflejar el estado real en vivo (sin texto fijo `"App Check activo"`) e incluir botón **Ejecutar diagnóstico / Probar conexión y App Check**.
  - Prevención de tarjetas de error duplicadas consecutivas y aislamiento por secuencia/conversación para evitar fugas de progreso entre chats.
- **Inteligencia conversacional, continuidad, herramientas y voz (`VibeAiGeminiEngine.kt`, `VibeAiToolsExecutor.kt`, `VibeAiVoiceController.kt`):**
  - Resumen de continuidad de conversación (`buildConversationContinuityDigest`) que preserva temas iniciales, acciones confirmadas y canciones relevantes cuando chats extensos recortan los turnos más antiguos, manteniendo aislamiento total por conversación.
  - Prompt de sistema evolucionado (profundidad adaptativa, autocorrección, subgéneros musicales, explicación de recomendaciones, creatividad lírica/BPM, análisis de biblioteca y aclaraciones ante ambigüedad).
  - Detección de ambigüedad multi-playlist en `edit_playlist`, seguimiento preciso de efectos secundarios con `AtomicBoolean` ante timeouts/excepciones, y protección contra callbacks obsoletos de voz (`listeningSessionId`) + manejo de fallo de inicialización TTS.

## [17.0.0] — 2026-12-31 (versionCode 1700)
### VIBEATS 17.0.0 · Nueva identidad gráfica, intro 2,8 s y evolución de VIBE AI
- **Nueva identidad gráfica VIBEATS v2 (`EssntLogo.kt`, `drawable/`, `mipmap-*/`):**
  - Integración fiel de los PNG originales proporcionados (`vibeats-logo-sin-fondo_47631dd1.png`, proporción exacta `1024×637`, y `vibeats-marca_3f6122dd.png`) sin redibujar ni deformar curvas.
  - Nuevo ícono adaptativo (`66dp` centrado sobre `#000000`) e íconos legacy cuadrados y circulares (`ic_launcher_round.png` con máscara circular real) regenerados en `mdpi`–`xxxhdpi`.
- **Nueva introducción animada de 2,8 s y splash nativo negro (`VibeatsIntroOverlay.kt`, `themes.xml`):**
  - Splash nativo cambiado a `android:Theme.Material.NoActionBar` con fondo, barra de estado y navegación en `#000000`.
  - Secuencia determinista de `2800 ms` sobre el PNG v2 intacto con coordenadas medidas directamente de la imagen: punto de luz en cola (0,0–0,3 s), revelado acelerado con dos pulsos de rebote (0,3–1,2 s), impacto en cabeza `1 → 1,12 → 1` con destello violeta/magenta (1,2–1,6 s), desplazamiento + `VIBEATS` letra por letra (1,6–2,2 s), `"Sentí la música"` (2,2–2,5 s) y fundido final (2,5–2,8 s).
  - Sin audio, toque para saltar (fundido de 180 ms), arranque en frío únicamente y soporte de reducir movimiento tanto de la app como del sistema Android.
- **Evolución del módulo VIBE AI (`app/src/main/java/com/example/vibeai/`):**
  - Corrección de teclado (`imePadding` + `navigationBarsPadding`) y ocultación de la barra inferior al escribir; borradores persistentes; transiciones suaves de apertura/cierre, pestañas y modos; animaciones únicas por mensaje; botón flotante para bajar; acciones de **Copiar**, **Reintentar** con detalle desplegable y **Detener**.
  - Markdown enriquecido sin burbujas (títulos, listas, tablas desplazables, bloques de código copiables, citas, enlaces y formato matemático), indicador animado de pensamiento y tarjetas de progreso real por etapas en `create_smart_playlist`.
  - Búsquedas paralelas con timeouts separados entre modelo y herramientas, deduplicación de llamadas, prevención de efectos secundarios duplicados, herramientas `edit_playlist` y `get_track_info`, y guardado atómico con copia `.bak`.
  - **Contexto conversacional y orquestación (Tarea 4.1):** resumen factual de `musicCards` (`yt:<id>` / `local:<id>`) y `actions` en el historial para resolver referencias a turnos anteriores, límite de **18 turnos / 12 000 caracteres** manteniendo pares completos `user -> model`, y fusión de etapas de progreso entre múltiples herramientas en el mismo turno.
- **Pruebas unitarias (`VibeAiTest.kt`):**
  - 53/53 pruebas unitarias aprobadas (`VibeAiTest`: 16/16), incluyendo validaciones de declaraciones de herramientas, deduplicación, presupuesto de caracteres, contexto de tarjetas previas, fusión de progreso, parser de tablas Markdown, log acotado y serialización de almacenamiento.

## [14.0.0] — 2026-12-30 (versionCode 1400)
### VIBEATS 14.0.0 · Integración completa de VIBE AI (VIBE ASISTEMT)
- **Asistente oficial VIBE AI con Google Gemini (`VibeAiGeminiEngine.kt`, `VibeAiAppCheck.kt`):**
  - Acceso directo desde el botón **`VIBE ASISTEMT`** añadido debajo de *Integraciones* en el menú push de perfil (`GlobalSheets.kt`) hacia la ruta aislada `Route.VibeAi`.
  - Integración mediante **Firebase AI Logic y App Check** sin claves API expuestas en la aplicación, utilizando **`gemini-3.5-flash-lite`** como modelo objetivo predeterminado y selector de modelos (`gemini-4-hydrogen`, `gemini-3.8-flash`).
- **Interfaz fiel a los 5 paneles de referencia (`vibeai/ui/`):**
  - **Inicio:** logo oficial de VIBEATS, saludo minimalista, selector superior `[Modelo]`, cápsula `[Compartir | Info]`, caja flotante con `+` y barra inferior flotante de 4 pestañas (*Inicio*, *Explorar*, *Historial*, *Ajustes*).
  - **Menú `+` Liquid Glass:** burbuja flotante con cola inferior y 8 herramientas conectadas (*Archivo*, *Cámara*, *Galería*, *Drive*, *YouTube*, *Enlace*, *Voz*, *Documento*).
  - **Menú lateral translúcido:** tarjeta de perfil, navegación rápida, interruptor real *Modo oscuro*, *Ayuda y soporte*, *Acerca de VIBEATS* y *Conectores*.
  - **Modo Voz en tiempo real (`VibeAiVoiceController.kt`):** anillo luminoso alrededor del logo oficial, onda dinámica de 23 barras conectada a `SpeechRecognizer` (RMS) y `TextToSpeech`, 5 estados claros e interrupción / finalización táctil.
  - **Conversación avanzada:** mensajes de usuario a la derecha, respuestas de VIBE AI en streaming Markdown directo sobre el fondo perlado, chips de acciones ejecutadas y tarjetas musicales interactivas con reproducción, favorito y playlist.
- **Control real de VIBEATS y memoria musical (`VibeAiToolsExecutor.kt`, `VibeAiViewModel.kt`, `VibeAiModels.kt`):**
  - 15 herramientas reales conectadas a reproducción, búsqueda en catálogo/YouTube, cola, playlists inteligentes, biblioteca, favoritos, estadísticas, navegación, *Mood Engine* de 8 estados e historial persistido con memoria musical opcional gestionable por privacidad.
- **Pruebas unitarias agregadas (`VibeAiTest.kt`):**
  - Verificación de catálogo de modelos (`gemini-3.5-flash-lite`), 8 presets de ánimo, menú de herramientas, limpieza Markdown para voz y formato de exportación de chat (`43/43` pruebas unitarias superadas).

## [13.5.0] — 2026-12-30 (versionCode 1350)
### VIBEATS 13.5.0 · Ultimate Settings System (Reconstrucción integral por Burbujas)
- **Nueva arquitectura jerárquica por 8 Burbujas Principales (`SettingsArchitecture.kt`, `SettingsHomeScreen.kt`, `SettingsBubbleScreen.kt`):**
  - Reorganización completa de Configuración en 8 burbujas independientes y adaptables (2/3/4 columnas): **01 Cuenta y Dispositivos**, **02 Experiencia Musical**, **03 Biblioteca y Contenido**, **04 Personalización**, **05 Privacidad y Seguridad**, **06 Notificaciones y Accesibilidad**, **07 Sistema y Almacenamiento**, **08 Herramientas y Administración**.
  - Cada burbuja abre su pantalla dedicada con descripción editorial, agrupaciones lógicas, insignias en vivo y restablecimiento por categoría con confirmación.
- **Buscador global de ajustes con salto directo:**
  - Búsqueda instantánea insensible a tildes sobre burbujas, subsecciones, ajustes, presets y acciones clave con ruta de navegación (*breadcrumb*).
- **Ecualizador Pro real de 7 bandas + Presets (`EqualizerAndAudioScreen.kt`, `ExtremeAudioEngine.kt`, `OnlineAudioBooster.kt`):**
  - Bandas reales **`60 Hz, 150 Hz, 400 Hz, 1 kHz, 2.4 kHz, 6 kHz, 15 kHz`** conectadas al motor DSP tanto local (`DynamicsProcessing` / `Equalizer`) como online (`OnlineAudioBooster` Pre-EQ preservando intacto el refuerzo `v13.2.0` cuando la curva está plana).
  - Curva interactiva en tiempo real, **15 presets integrados**, CRUD completo de presets personalizados, macros Graves/Medios/Agudos, Preamp (`±12 dB`), Balance estéreo (`Izq/Der`), Anti-clipping y Normalización.
- **Administración real de dispositivos y hardware de audio (`DeviceManagementScreens.kt`, `PlaybackHardwareController.kt`):**
  - Identificación real del equipo actual (`android.os.Build`), renombrado persistente, detalles por dispositivo, monitor `HardwareAudioRouteMonitor` (*pausa automática al desconectar auriculares* / *reanudar al conectar*), lectura Bluetooth/TWS existente sin dispositivos inventados y estados transparentes para integraciones pendientes (Cast / Android Auto).
- **Gestor independiente de gestos + Laboratorio en vivo (`GestureManagerScreen.kt`, `SwipeTrackRow.kt`):**
  - Configuración independiente para los 5 gestos principales con interruptor maestro, acción asignable, sensibilidad, distancia mínima en `dp`, feedback visual/háptico, ámbitos y un panel interactivo **Probar gestos en vivo**.
- **Almacenamiento granular, Diagnóstico, Privacidad, Notificaciones y Personalización (`StorageDiagnosticsNotificationsScreens.kt`, `PersonalizationAndHubsScreens.kt`):**
  - Medición real de bytes en disco (descargas offline, caché de imágenes/portadas, temporales, datos locales), limpiezas selectivas seguras, reporte técnico exportable/compartible, inspector real de permisos Android, Estudio en vivo de Apariencia/Liquid Glass/Velocidad de animaciones/Intro animada y Hub de Soporte, FAQ y Licencias.
- **Pruebas unitarias agregadas (`SettingsSystemTest.kt`):**
  - Cobertura de las 8 burbujas, buscador global, 7 bandas y 15 presets, clamping y serialización EQ/Gestos/Dispositivos, claves de reinicio por sección y preservación del booster online `v13.2.0`.

## [13.2.0] — 2026-12-30 (versionCode 1320)
### Amplificación digital real y controlada exclusivamente para canciones online
- **Nuevo motor DSP exclusivo para audio online (`OnlineAudioBooster.kt`, `Store.kt`):**
  - Causa raíz resuelta: el amplificador WebAudio dentro de `PersistentYouTubeHost.kt` quedaba bloqueado por política cross-origin en el iframe de YouTube (`frame.contentDocument == null`), dejando las canciones online sin ganancia real adicional (`0 dB`), mientras que `ExtremeAudioEngine` solo se aplicaba al `audioSessionId` del `MediaPlayer` local.
  - Se implementó `OnlineAudioBooster` sobre la mezcla de salida de Android (sesión `0`) usando **`DynamicsProcessing`** (API 28+: ganancia de entrada dividida + compresor multibanda de 3 bandas con *soft knee* + limitador estricto anti-clipping en `-0.6 dBFS`) con respaldo automático a **`LoudnessEnhancer(0)`** cuando el dispositivo no admite `DynamicsProcessing` en la mezcla global.
  - La amplificación escala de forma progresiva con el volumen, se mantiene viva sin chasquidos al cambiar de canción, pausar, reanudar o buscar dentro de la pista, y **se desactiva y libera de inmediato** cuando la reproducción pasa a canciones locales, dejando las pistas locales 100 % intactas.
- **Pruebas unitarias agregadas (`OnlineAudioBoosterTest.kt`):**
  - Validación de escalado progresivo por volumen, apagado en silencio/desactivado, monotonía de niveles y techo estricto anti-clipping (`-0.6 dBFS`).
- **Restricciones absolutas respetadas:**
  - Sin ningún cambio en interfaz, controles, botones, animaciones, barra de navegación, barra de progreso, letras, fundido cruzado, transiciones, APIs ni audio local.

## [13.0.1] — 2026-12-30 (versionCode 1301)
### Actualización menor de mantenimiento
- **Limpieza de compilación en la intro animada (`VibeatsIntroOverlay.kt`):**
  - Se aplicó el objetivo explícito `@param:DrawableRes` en `RibbonSpec.resId` para eliminar el aviso de Kotlin (`KT-73255`) en compilaciones release.
- **Sin cambios funcionales ni regresiones:**
  - Mantiene intactos la intro animada de `v13.0.0`, el reproductor vertical rediseñado, la barra de progreso mejorada, toda la estabilidad de reproducción, el 100 % de las animaciones y las APIs existentes.

## [13.0.0] — 2026-12-30 (versionCode 1300)
### Lanzamiento mayor: nueva intro animada épica de VIBEATS
- **Intro cinematográfica de apertura (`VibeatsIntroOverlay.kt`, `MainActivity.kt`):**
  - Se extrajeron las **6 cintas neón reales** del logo oficial (`vibeats_ribbon_l1..l3`, `r1..r3`) y la **tipografía blanca exacta** `VIBEATS` (`vibeats_wordmark.png`) en recursos transparentes de alta nitidez.
  - Coreografía completa en 4 fases sobre fondo negro absoluto: pulso de ignición de plasma con aura violeta/magenta/cian → ensamblaje escalonado con física de resorte de las 6 cintas → onda de choque con chispas radiales y destello neón → deslizamiento horizontal del emblema y escritura izquierda-a-derecha de **`VIBEATS`** con cursor de luz neón y barrido metálico `SrcAtop`, seguido de disolución suave hacia la app.
  - Incluye omisión por toque, soporte responsivo vertical/horizontal, respeto automático a *Reducir animaciones* e iconos de barras del sistema claros durante la intro.
- **Preservación total:**
  - Intactas toda la estabilidad de reproducción, el reproductor rediseñado, la barra de progreso mejorada de v12.5.0, el 100 % de las animaciones y todas las APIs existentes.

## [12.5.0] — 2026-12-30 (versionCode 1250)
### Versión intermedia: barra de progreso mejorada y controles más amplios y elevados
- **Barra de progreso más gruesa y precisa (`FluidBar.kt`, `PlayerScreen.kt`):**
  - Incrementado el grosor a `7 dp` en reposo / `13 dp` al deslizar con zona táctil accesible de `48 dp`.
  - Corregida la captura de callbacks en `pointerInput` mediante `rememberUpdatedState`, permitiendo tocar o deslizar a cualquier punto exacto de la canción con vista previa fluida en YouTube y salto inmediato al soltar.
- **Controles del reproductor vertical agrandados y elevados (`PlayerScreen.kt`):**
  - Botones de transporte más grandes y con mayor presencia (`FastRewind` / `FastForward` `54 dp`, `Play/Pause` `70 dp`), mayor separación horizontal y más altura vertical sobre la barra de volumen.
  - Barra inferior de 3 iconos (`Letra`, `Salida de audio`, `Cola`) ampliada a `28 dp`, botones circulares translúcidos para favorito y opciones (`•••`), fila de vista previa de letra más cómoda y mayor elevación sobre el indicador del dispositivo de salida.
- **Estabilidad preservada al 100 %:**
  - Sin cambios en la lógica de reproducción ya estabilizada ni en las animaciones o APIs existentes.

## [12.0.1] — 2026-12-30 (versionCode 1201)
### Cortacircuitos contra saltos automáticos en cascada (emulador / errores de YouTube)
- **Eliminado el bucle de saltos automáticos en cascada (`EssntApp.kt`):**
  - Causa raíz detectada: cuando YouTube bloquea la reproducción integrada en el emulador o en una red restringida (códigos `101`, `150`, `153`, `5`), `onPlaybackError` intentaba una versión alternativa y saltaba automáticamente a la siguiente canción con `store.next(auto = true)` sin límite de fallos consecutivos (además de leer `state.playing` obsoleto dentro del callback asíncrono y reiniciar `triedYtIds` si cambiaba `source`).
  - Se agregó un cortacircuitos (`consecutiveYtErrorSkips`) y una lista `triedYtIds` acotada a 40 IDs: tras un solo fallo consecutivo (o si la alternativa también falla), se detiene inmediatamente, pausa de forma honesta y muestra el mensaje de error sin seguir saltando la cola.
- **Blindaje contra eventos `ended` y `error` espurios (`PersistentYouTubeHost.kt`, `Store.kt`):**
  - `emitEndedOnce` en JS y `onYouTubeTrackEnded` en `Store.kt` ya no disparan fin de pista ni saltan de canción si el video nunca empezó a reproducirse realmente.
  - `onError` en JS ignora videos en `cue` o que no coinciden con el ID activo; `essntSetPlaying(true)` limpia `isCueOnly` y restaura volumen antes de `unMute()`, `essntLoadVideo` evita reutilizar pistas obsoletas y el límite de reintentos de arranque se unificó en 3.
  - `switchToAlternateYouTubeVersion` ahora reinicia los contadores de inicio y llama explícitamente a `YouTubeDeckController.loadVideo(...)` sobre el deck activo.

## [12.0.0] — 2026-12-30 (versionCode 1200)
### Salto de generación: rediseño del reproductor y estabilidad total de reproducción
- **Rediseño del reproductor vertical (`PlayerScreen.kt`):**
  - Proporciones y jerarquía visual renovadas inspiradas en la referencia enviada: portada a sangre superior (`0.60f`) con fundido vertical `DstIn` suave hacia el color dominante, tirador superior compacto (`36×4 dp`) y cápsula compacta **`Portada | Video`** (`30 dp` visuales dentro de objetivo táctil mínimo de `48 dp`).
  - Fila limpia de título (`22 sp` Bold), artista (`16 sp`), favorito y menú (`•••`), junto a acceso interactivo **`♫ Letra >`** con vista previa del verso sincronizado encima de la barra de progreso.
  - Controles inferiores rediseñados: barra de progreso más fina (`4 dp` / `10 dp`), controles centrados y amplios **`FastRewind` / `Play-Pause` / `FastForward`**, barra de volumen, barra inferior de 3 iconos (**Letra**, **Salida de audio**, **Cola**) y etiqueta activa del dispositivo de salida en tiempo real (`AudioDeviceCallback`).
  - En la vista **Cola**, nueva fila horizontal de píldoras rápidas para **Aleatorio**, **Repetir** y **Autoplay** sobre *Seguir reproduciendo*, más acceso rápido a **Velocidad / temporizador** dentro del panel de salida de audio.
- **Estabilidad integral de reproducción y cambio de canción para todas las pistas (`PersistentYouTubeHost.kt`, `Store.kt`, `EssntPlaybackService.kt`):**
  - Consolidación de la corrección raíz de `AudioFocus` (exclusivo de `MediaPlayer`, sin competir con Chromium WebView), comandos explícitos `onPlay` / `onPause` en `MediaSession` y detección real de `PLAYING` (`lastObservedPlayerState`, `lastPlayingAt`).
  - `essntSetPlaying(true)` limpia `isCueOnly`, restaura volumen antes de `unMute()` y evita colisiones de carga; `essntLoadVideo` solo reutiliza un video si coincide el ID o está en `CUED` recién cargado (`< 1.0 s`).
  - Límite de 3 reintentos de arranque con sincronización honesta si no inicia, watchdog de fin de pista endurecido (`st === 1 && desiredPlaying`) y prevención de llamadas `essntSetPlaying` duplicadas desde Compose.
- **Preservación total de animaciones y APIs:**
  - Se conservan el 100 % de las animaciones de interfaz (salvo las portadas Canvas ya retiradas en v11.4.0) y todas las APIs existentes intactas.

## [11.4.1] — 2026-12-30 (versionCode 1141)
### Corrección raíz definitiva del rebote Play → Pausa (~1 s) y cambio de canción
- **Eliminado el conflicto de `AudioFocus` entre VIBEATS y Chromium WebView (`Store.kt`):**
  - Causa raíz confirmada en grabación real: desde v10.0.0, `Store` pedía `AUDIOFOCUS_GAIN` al reproducir o cambiar de canción en YouTube (`playYouTubeQueue`, `togglePlay`, `syncYouTubePlaying`). Al arrancar el audio dentro del WebView, Chromium solicitaba su propio foco en Android, provocando `AUDIOFOCUS_LOSS` en `Store.audioFocusListener`, que inmediatamente pausaba el deck activo (`setPlaying(false)`), marcaba `explicitUserPaused = true` y devolvía el botón a `▶` en ~1 s (también afectaba la selección de nuevas canciones y el cambio automático).
  - Ahora `Store` solo gestiona `AudioFocus` para audio local (`MediaPlayer`), mientras Chromium WebView gestiona directamente el foco del sistema para streaming de YouTube (llamadas, otras apps, alarmas), igual que en la rama v7/v8.
- **Sincronización real `PLAYING -> PAUSED` y fin de pista (`PersistentYouTubeHost.kt`, `Store.kt`):**
  - `currentVideoStarted` / `ytActiveVideoHasStarted` solo se activan cuando el reproductor está realmente en estado `1` (`PLAYING`), evitando que un video pausado en `0:02` se marque como iniciado.
  - Los eventos `PAUSED (2)` en primer plano solo envían `fromPlayerControl = true` tras una reproducción real confirmada (o si agota los reintentos de arranque para no mentir con el icono).
  - El watchdog de fin de pista en `Store.updateYouTubeProgressFloat` ahora exige `canAutoSkipNow`, y en JS solo actúa con `st === 1 && desiredPlaying`.
- **Reanudación real en `RepeatMode.ONE` / `RepeatMode.ALL` y comandos explícitos de `MediaSession` (`Store.kt`, `EssntPlaybackService.kt`):**
  - `RepeatMode.ONE` y `RepeatMode.ALL` de una sola canción ahora envían `YouTubeDeckController.setPlaying(deck, true)` después de `seek(0)`.
  - `PlaybackServiceBridge` incorpora `onPlay` / `onPause` explícitos para evitar que `MediaSession` / Bluetooth inviertan el estado al enviar `PLAY` o `PAUSE`.

## [11.4.0] — 2026-12-30 (versionCode 1140)
### Auditoría profunda, motor YouTube sin carrera, sincronización bidireccional y limpieza Canvas
- **Reconstrucción limpia del arranque de `YT.Player` (`PersistentYouTubeHost.kt`):**
  - Se eliminó la condición de carrera del `<iframe src>` estático reemplazándolo por creación oficial directa `new YT.Player('yt-player', ...)` con cola de estado única antes de `onReady`.
  - Se suprimieron los comandos duplicados simultáneos (`onReady -> essntLoadVideo`, `LaunchedEffect` al montar y `setInterval` a 100 ms), bajando el polling a 250 ms (4 Hz) y añadiendo reintento único si `iframe_api` tarda en responder.
  - Se evitó la lluvia de excepciones cross-origin en `applyBoostBestEffort` durante crossfades.
- **Sincronización bidireccional Play/Pause y manejo seguro de errores (`PersistentYouTubeHost.kt`, `EssntApp.kt`, `Store.kt`):**
  - `essntSetInteractive` + `onStateChangeEx(ytState, fromPlayerControl)` sincronizan inmediatamente pausas realizadas desde los controles visibles de YouTube.
  - Los errores irrecuperables ahora pausan correctamente (`fromPlayerControl = true`) en lugar de reintentar indefinidamente sobre pistas rotas, y el botón **Reintentar** reactiva `desiredPlaying = true` antes de recargar el WebView.
  - `processPlaybackTick` deja de avanzar progreso fantasma si no hay reportes recientes del WebView, y `runUnifiedYouTubeCrossfade` restaura `ytCrossfadeFactor = 1f` al cancelarse.
- **Rendimiento y máscara opaca del WebView oculto (`EssntApp.kt`):**
  - Se eliminó `.alpha(0.005f)` (y su `SaveLayer` de hardware), manteniendo los decks ocultos en `zIndex(-10f)` detrás del `AnimatedContent` raíz con fondo opaco (`zIndex(0f).background(visuals.background)`) y usando `acceptTouches` real en `BackgroundFriendlyWebView`.
- **Scroll fluido en letras (`PlayerScreen.kt`):**
  - Se eliminó el estado observable por píxel en `LyricsView` (`scrollClock`) que recomponía y reiniciaba `LaunchedEffect`, y se limitó `maybeRevealControls` a una llamada cada 280 ms.
- **Eliminación exclusiva de portadas animadas Canvas (`SettingsSchema.kt`, `PlayerScreen.kt`, `StoreTest.kt`):**
  - Se retiraron `portadaAnimada`, `coverCanvas`, `canvasMotionModifier`, `landCanvasModifier` y sus brillos asociados. Se conservan las portadas estáticas y el **100 % de las demás animaciones** de VIBEATS.

## [11.3.0] — 2026-12-29 (versionCode 1130)
### Saneamiento profundo y erradicación definitiva de errores de cambio y arranque de canciones
- **Mantenimiento persistente de decks duales sin desmonte (`EssntApp.kt`):**
  - Los decks 0 y 1 ahora se mantienen vivos y calientes en memoria durante toda la sesión musical activa sin ser desmontados ni destruidos entre canciones. Se eliminaron las condiciones de desmonte que provocaban que los comandos de reproducción hacia decks inactivos se perdieran en el vacío.
- **Eliminación del salto erróneo por `alreadyLoadedViaJs` y auto-reanudación en `attach` (`PersistentYouTubeHost.kt`):**
  - Se suprimió la condición que omitía cargar canciones en el WebView creyendo falsamente que ya habían sido despachadas por JS. Al cambiar de canción o adjuntar un WebView nuevo o re-montado, el estado deseado se ejecuta inmediatamente y sin excepciones.
- **Inmunidad contra pausas falsas en carga y buffer (`PersistentYouTubeHost.kt` & `Store.kt`):**
  - El estado transitorio 2 (PAUSED) emitido naturalmente por YouTube al inicializar un nuevo video ya no silencia ni desactiva `playing = true` en la app mientras el usuario desea reproducción. La app ahora reanuda `playVideo()` de inmediato y detecta estados 5 (CUED) y -1 (UNSTARTED) para comenzar a reproducir al instante.
  - Al iniciar con éxito la nueva pista (`isPlaying = true`), se liberan automáticamente los candados de avance automático (`lastAutoEndedVideoId = null`) para garantizar que la siguiente pista también avance y se reproduzca sola sin intervención manual.

## [11.2.0] — 2026-12-29 (versionCode 1120)
### Corrección raíz definitiva: reproducción instantánea desde listas y transiciones automáticas continuas
- **Solución al error de canciones que no inician hasta abrir el reproductor grande (`EssntApp.kt` y `PersistentYouTubeHost.kt`):**
  - Investigada la causa exacta: cuando el reproductor no estaba expandido o se encontraba en vistas como letras, el WebView de YouTube se posicionaba fuera de pantalla a (-8000, -8000), lo que provocaba que el compositor de Chromium suspendiera los temporizadores, la API de Media y el autoplay de YouTube. Se reestructuró la posición en segundo plano para mantenerse en el viewport con `zIndex(-10f)` y `alpha(0.005f)` totalmente transparente e ignorando toques, permitiendo que cualquier canción comience a sonar de inmediato al primer toque desde cualquier lista (Inicio, Búsqueda, Explorar, Álbumes o Playlists) sin obligar a abrir el reproductor grande.
- **Aniquilación del error de pausa en cambio automático de canción (`PersistentYouTubeHost.kt` y `Store.kt`):**
  - Se eliminó el bloqueo por el cual `curData.video_id === videoId` reutilizaba estados anteriores en pausa durante el salto automático (`loadVideoById`), y se añadió un watchdog proactivo por JavaScript (`setInterval` + postMessage) que detecta si el reproductor entra en estado pausado (`st === 2`) tras iniciar una pista y reactiva `playVideo()` automáticamente. El cambio automático ahora inicia y reproduce la siguiente canción de forma 100% autónoma y continua.

## [11.1.0] — 2026-12-29 (versionCode 1110)
### Corrección crítica del cambio automático de canciones (reproducción pausada tras salto)
- **Inicio garantizado al avanzar automáticamente de canción:**
  - Solucionado el error por el cual al terminar una canción de YouTube y pasar a la siguiente el reproductor quedaba en pausa: `next()` con `auto = true` ahora asegura `playing = true` y reactiva inmediatamente el deck activo (`YouTubeDeckController.setPlaying`) para que la música suene de forma continua sin pausas inesperadas.

## [11.0.0] — 2026-12-29 (versionCode 1100)
### Actualización integral y optimización del motor de audio, crossfade y barras de progreso
- **Motor de audio y cambio automático robustecido:**
  - Sincronización atómica estricta entre el inicio del motor WebView y la actualización de metadatos, eliminando paradas al finalizar canciones y asegurando la reproducción inmediata al primer toque.
- **Crossfade dual-deck de alta fluidez (30–60 FPS):**
  - Optimización del ciclo de interpolación equal-power y rampa de volumen para evitar cortes y transiciones entrecortadas.
- **Barra de progreso de alta precisión táctil:**
  - Mejora de la sensibilidad y respuesta inmediata al tocar o arrastrar cualquier posición de la barra de tiempo.
- **Letras inmersivas y scroll vertical optimizado:**
  - Experiencia de lectura fluida con desplazamiento libre y recuperación de autoseguimiento inteligente.

## [10.4.0] — 2026-12-29 (versionCode 1040)
### Corrección definitiva de inicio de reproducción y sincronización de decks en YouTube
- **Reproducción instantánea y fiable al seleccionar canciones de YouTube:**
  - Solucionado el problema por el cual algunas canciones requerían tocar play dos veces o se demoraban en iniciar: el controlador WebView (`PersistentYouTubeHost.kt`) ahora fuerza explícitamente `playVideo()` 400 ms y 1100 ms después de cargar cualquier video y reanuda los temporizadores automáticamente para que nunca se queden congeladas en silencio.
- **Scrubbing en tiempo real, scroll libre en letras, salto automático y gestos fluidos:**
  - Se mantienen todas las mejoras de versiones anteriores (barra de progreso interactiva, scroll libre sin interrupciones en letras, transición automática de fin de pista y cierre deslizante al minireproductor).

## [10.3.0] — 2026-12-29 (versionCode 1030)
### Scrubbing en tiempo real en la barra de progreso, transición automática de canciones y gestos fluidos
- **Barra de progreso interactiva en tiempo real para YouTube y archivos locales (`PlayerScreen`):**
  - Al arrastrar la barra de progreso (FluidBar) se actualiza y salta instantáneamente a cualquier punto de la canción en curso tanto en streaming de YouTube como en reproducción local.
- **Salto automático garantizado al terminar cada canción de YouTube:**
  - Solucionado el error por el cual algunas pistas de streaming no avanzaban automáticamente a la siguiente al finalizar: el watchdog de fin de pista ahora detecta de forma fiable el cierre o el umbral de duración (≤ 0,30 s) sin falsos bloqueos.
- **Scroll libre dentro de la letra de la canción (`LyricsView` y burbuja de letras):**
  - Desplazamiento vertical fluido en letras sincronizadas y texto plano: al desplazarte manualmente por la letra, el seguimiento automático espera 4,5 segundos sin interrumpir ni devolverte de golpe al verso actual, y el umbral de salida solo se activa al tirar intencionalmente más allá del borde.
- **Salida por scroll en visualización completa de letras y deslizante superior al minireproductor:**
  - Control unificado para revelar controles, salir de letras al tirar del borde y contraer suavemente el reproductor expandido dentro del minireproductor inferior.

## [10.2.0] — 2026-12-29 (versionCode 1020)
### Corrección crítica de transición automática de canciones, scroll libre y gestos
- **Salto automático garantizado al terminar cada canción de YouTube:**
  - Solucionado el error por el cual algunas pistas de streaming no avanzaban automáticamente a la siguiente al finalizar: el watchdog de fin de pista ahora detecta de forma fiable el cierre del archivo o el umbral de duración (≤ 0,30 s) sin falsos bloqueos de tiempo inicial.
- **Scroll libre dentro de la letra de la canción (`LyricsView` y burbuja de letras):**
  - Restaurado el desplazamiento vertical fluido en letras sincronizadas y texto plano: al desplazarte manualmente por la letra, el seguimiento automático espera 4,5 segundos sin interrumpir ni devolverte de golpe al verso actual, y el umbral de salida solo se activa al tirar intencionalmente más allá del borde sin impedir leer toda la canción.
- **Salida por scroll en visualización completa de letras (`LyricsView`):**
  - Al deslizar o hacer scroll hacia arriba en letras sincronizadas, texto plano, letras cortas, carga o error, se muestran inmediatamente los controles ocultos (reiniciando el temporizador inmersivo de 6 s sin perder seguimiento de overscroll a mitad del gesto) y el desplazamiento hacia arriba más allá del borde regresa limpiamente al reproductor principal (`PORTADA` / `VIDEO`).
- **Deslizante superior de cierre con efecto de encaje en el minireproductor:**
  - Gesto vertical unificado en la barra superior (`player_close_handle`), zona superior de `MediaView.VIDEO`, cabecera horizontal y franja superior inmersiva para contraer progresivamente el reproductor expandido y meterlo sin parpadeos dentro del minireproductor inferior, restableciendo correctamente el estado de colapso al cerrar.

## [10.1.0] — 2026-12-29 (versionCode 1010)
### Navegación gestual restaurada: salida por scroll en letras y encaje superior al minireproductor
- **Salida por scroll en visualización completa de letras (`LyricsView`):**
  - Al deslizar o hacer scroll hacia arriba en letras sincronizadas, texto plano, carga o vistas cortas se muestran inmediatamente los controles ocultos (con reinicio del temporizador inmersivo de 6 s) y el desplazamiento adicional hacia arriba sale limpiamente de la vista de letras hacia el reproductor principal (`PORTADA` / `VIDEO`) sin eliminar ninguna función existente.
- **Deslizante superior de cierre con efecto de encaje en el minireproductor:**
  - Gestos unificados en la barra superior del reproductor expandido (`player_close_handle`), zona superior de `MediaView.VIDEO`, cabecera en modo horizontal y franja superior en letras inmersivas para contraer progresivamente el reproductor grande y meterlo con precisión dentro del minireproductor inferior.

## [10.0.0] — 2026-12-29 (versionCode 1000)
### Salto generacional: Estabilidad de audio, menús de playlist (⋮), Descargas offline y Portadas estilo Canvas
- **Corrección integral de salto sin audio, paradas aleatorias y bloqueos (ANR):**
  - Sincronización atómica del estado deseado por deck en `YouTubeDeckController` para evitar que al avanzar a la siguiente canción cambie la portada sin iniciar el audio; eliminación de recargas destructivas cuando el IFrame aún inicializa y watchdog automático en JS/WebView.
  - Recuperación automática ante errores de pista (`switchToAlternateYouTubeVersion` / avance seguro en cola), gestión real de foco de audio (`AudioManager.OnAudioFocusChangeListener`) con pausa y reanudación automática en interrupciones transitorias, y reactivación de temporizadores WebView en segundo plano.
  - Descarga a hilos secundarios (`Dispatchers.IO` / `Dispatchers.Default`) de la persistencia JSON, importación de audios locales, decodificación de bitmaps y extracción de colores ambientales para evitar congelamientos de UI.
- **Menú de 3 puntos (`⋮`) y acciones completas en Playlists:**
  - Añadido acceso `⋮` en listas locales, editoriales, Biblioteca, Buscar y playlists de YouTube con opciones para **Descargar / Eliminar descarga**, **Reproducir**, **Aleatorio**, **Compartir**, **Reproducir a continuación**, **Añadir a la cola**, **Guardar copia**, **Editar**, **Añadir canciones** y **Eliminar playlist**.
- **Sección Descargas funcional y almacenamiento real de la app:**
  - Nuevo gestor `OfflineDownloadManager` en almacenamiento interno (`vibeats_downloads`, cero permisos invasivos) que guarda portadas, letras LRCLIB, copias locales de audio y manifiestos reales, mostrando los MB exactos ocupados en **Descargas**, en las tarjetas de **Biblioteca** y en **Configuración → Almacenamiento**.
- **Portadas animadas estilo Canvas (opcionales):**
  - Movimiento orgánico continuo y brillo diagonal sutil en las portadas del reproductor (modo `PORTADA` y modo horizontal, sin usar video), manteniendo exactamente el tamaño y estética originales y con interruptor en **Configuración → Apariencia** (`Portada animada (estilo Canvas)`).

## [9.5.0] — 2026-12-29 (versionCode 950)
### Gesto de cierre desde arriba con efecto de encaje en el minireproductor
- **Deslizar hacia abajo desde arriba:** restaurado el cierre deslizando desde el borde superior, el encabezado y la portada del reproductor expandido (y desde la barra superior o portada en modo horizontal), manteniendo intacto el aislamiento táctil en zonas vacías y el salto lateral de pista.
- **Animación de encaje progresivo al minireproductor:** al deslizar hacia abajo, el reproductor expandido se contrae suavemente en tamaño y esquinas redondeadas, cruza a vista compacta y se acopla exactamente sobre el minireproductor inferior sin saltos visuales.

## [9.4.0] — 2026-12-29 (versionCode 940)
### Corrección crítica de rendimiento (ANR / congelamiento en VIBEMINT)
- **Apertura instantánea y fluida de VIBEMINT 2.0:**
  - Eliminado el bloqueo del hilo principal que congelaba la app al abrir VIBEMINT con historiales grandes: el cálculo de `ReplaySummary` y la agrupación de álbumes verificados ahora se ejecutan de forma asíncrona en `Dispatchers.Default`.
  - Reducida la complejidad de `ReplayStats.summarize()` mediante expresiones regulares precompiladas, reutilización de `Calendar`, análisis en una sola pasada y búsquedas `O(1)` de descubrimientos y artistas recurrentes.
  - Aisladas las animaciones de progreso (`ReplayStoryProgressBars`) y orbes de fondo (`ReplayAnimatedOrbs`) dentro de `DrawScope` para evitar recomposiciones de pantalla completa a 60–120 FPS, y agrupadas las consultas de metadatos sin reiniciarse con el contador de reproducción.

## [9.3.0] — 2026-12-29 (versionCode 930)
### Novedades, optimizaciones y correcciones críticas
- **Motor de fundido cruzado (Crossfade) 0–12 s dentro y fuera de la app:**
  - Curva **equal-power** (`cos`/`sin`) real en ambos motores (audio local y streaming de YouTube) impulsada por tiempo monotónico (`SystemClock.elapsedRealtime()`).
  - Latido autónomo en `EssntPlaybackService` (`PARTIAL_WAKE_LOCK` + `WIFI_MODE_FULL_LOW_LATENCY`) para ejecutar transiciones con la app minimizada, en otra aplicación o con pantalla bloqueada.
  - Rango completo de `0` a `12` segundos en Ajustes y control seguro ante pausa/reanudación, cambio manual de volumen, salto manual y cancelación limpia.
- **VIBEMINT 2.0 (14 capítulos con analítica 100 % real y tarjetas PNG):**
  - Nuevas métricas reales sin datos inventados: tiempo activo de reproducción, horas totales, días activos, canción inicial del año, artistas recién descubiertos vs. recurrentes, evolución sonora temprana vs. tardía, obsesiones, rachas y récords personales.
  - Gráficos en `Canvas` para actividad mensual y distribución Top 5 de géneros, junto a Top 10 canciones, artistas y álbumes verificados.
  - Arquetipo de personalidad dinámico basado en hábitos reales de escucha y exportador nativo de **6 tipos de tarjetas PNG (`1080×1920`)** compartibles mediante `FileProvider`.
- **Motor avanzado de búsqueda y descubrimiento en YouTube:**
  - Búsqueda progresiva multiconsulta sin forzar `"official audio"` en el primer intento, conservando versiones *indie*, *Topic*, *live*, *remix* y acústicas.
  - Normalización sin tildes, puntuación por relevancia musical, filtrado de videos eliminados/privados o ruido y deduplicación canónica manteniendo variantes distintas.
- **Aislamiento táctil en el reproductor expandido:**
  - Corregido el bug donde tocar zonas vacías del reproductor grande seleccionaba canciones de la lista subyacente (`blockBackgroundTouches()` + `zIndex` en la superposición del reproductor).

## [9.2.0] — 2026-12-29 (versionCode 920)
### Estabilidad de reproducción y cola
- Corregido el doble salto automático de canciones (`A → B → C`), orden de acoplamiento de WebView (`attach`), recarga de respaldo `nocookie`, recuperación de audio en `sendCmd` y bloqueo de pausas fantasma al iniciar pista.

## [9.0.0] — 2026-12-29 (versionCode 900)
### Salto generacional: Rebranding a VIBEATS y EXTREME MODE
- **Nueva identidad VIBEATS:** nuevo nombre oficial en plataforma, launcher y experiencia de bienvenida renovada para primeros usuarios.
- **EXTREME MODE:** procesamiento DSP real con activación independiente, medidor visual de potencia, compresión dinámica y control seguro de distorsión.
- **VIBEMINT anual y multilingüe:** cuenta regresiva del 1 de diciembre al 1 de enero, selector ampliado de idiomas (Español, Latinoamericano/Argentino, Catalán, Gallego, Inglés, Portugués, Chino, Japonés, Coreano y más) y **Traducción inteligente** de letras en tiempo real.
- Corregido el parpadeo negro momentáneo al presionar Play.

## [8.0.0] — 2026-12-29 (versionCode 800)
### Novedades principales de la versión 8.0.0 (Salto generacional)
- **Versión Horizontal (Landscape) completa**:
  - Nueva experiencia adaptativa al girar el celular en horizontal: barra lateral flotante *Liquid Glass* (`NavigationRail`) y mini-reproductor compacto en toda la app, además de un reproductor horizontal de **dos paneles** (portada/video en vivo a la izquierda; controles, letras y cola a la derecha).
- **Buscador mejorado con Artistas y Mejor Resultado destacado**:
  - Ahora puedes buscar artistas directamente (catálogo y perfiles en vivo de YouTube) con su propia pestaña y carrusel horizontal.
  - Cuando buscas una canción en concreto, el primer resultado aparece en una tarjeta **Mejor resultado** más grande con acceso rápido a **Reproducir**, **Estrella de favoritos** y menú de **3 puntos (`⋮`)**.
- **Botón `+` en Biblioteca (Crear, Importar YouTube/YT Music/Spotify y COLAB)**:
  - Crea nuevas playlists, importa listas desde enlaces de **YouTube / YouTube Music** (`list=...`), importa desde enlaces de **Spotify** o crea una playlist **COLAB** con amigos directamente desde el botón `+` de Biblioteca.
- **Nueva pantalla de Experiencia y Tops en Biblioteca (separada de Replay)**:
  - Carrusel horizontal ampliado en Biblioteca (**Experiencia**, **Artistas**, **Canciones**, **Álbumes**, **Playlists** y **Porcentajes**).
  - Al tocar cualquiera de esas tarjetas se abre una nueva pantalla con fondos degradados, **Top 5** de artistas, canciones (reproducibles), álbumes, géneros, playlists destacadas y **5 porcentajes clave** de tu escucha. **Replay** ahora se abre exclusivamente desde su botón **Replay**.
- **Batería real de dispositivos Bluetooth (TWS I/D + estuche y parlantes)**:
  - El panel de dispositivos conectados ahora lee el nivel de batería real de tus auriculares inalámbricos (mostrando **Izquierdo**, **Derecho** y **Estuche** cuando el dispositivo los reporta) o la batería general si es un parlante/auricular único, además de permitir conectar dispositivos emparejados sin salir de la app.
- **Fluidez máxima (todos los Hz de tu pantalla)**:
  - Solicita automáticamente la tasa de refresco más alta disponible en el dispositivo (90/120/144 Hz+) mediante `DisplayManager`.
- **Control y experiencia del reproductor refinados**:
  - Seleccionar una canción ya no abre automáticamente el reproductor grande (se abre solo al tocar el mini-reproductor o la portada en vivo).
  - Eliminado el texto `YouTube Oficial · ULTRA ?/?` sobre el botón de Play en el reproductor.
  - Nuevos permisos necesarios solicitados al inicio (`BLUETOOTH_SCAN`, `BLUETOOTH_ADMIN`, `MODIFY_AUDIO_SETTINGS`, `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE`).

### Audio extremo y correcciones críticas
- **Fundido cruzado (Crossfade) reparado con curva de igual potencia**:
  - Transición suave real con curvas `cos`/`sin` entre los dos reproductores de YouTube y actualización directa sin depender de la suspensión de frames de Compose.
- **Salto y controles en segundo plano garantizados fuera de la app**:
  - Nuevo controlador directo `YouTubeDeckController` para cambiar canción, pausar, reanudar y ajustar volumen inmediatamente desde notificaciones, pantalla de bloqueo o auriculares Bluetooth incluso con la app cerrada o en segundo plano.
- **Refuerzo de volumen extremo (+120 dB / +200 dB)**:
  - Niveles máximos ampliados (`Rompe oido +120 dB`, `Destroza tímpanos +200 dB`) combinando `LoudnessEnhancer`, ecualizador y `GainNode` en WebAudio (sujetos siempre al límite físico del altavoz/DAC del dispositivo).

## [7.0.0] — 2026-12-28 (versionCode 700)
### Novedades principales de la versión 7.0.0
- **Video en vivo en cabecera de playlists (Live Video Hero Cover)**:
  - Al escuchar música mientras navegas por una playlist (o álbum), la portada superior reproduce automáticamente el videoclip oficial de la canción que estás escuchando, en bucle cinematográfico silenciado con fundido suave al color de la lista y badge dinámico de ecualizador en vivo. Al pausar o cambiar de canción, la portada original se preserva íntegramente como respaldo visual ("sin borrar nada").
- **Nuevo logo oficial v7.0.0**:
  - Incorporado el nuevo logotipo e isotipo oficial en alta resolución en todas las pantallas de la aplicación (Inicio, Perfil, Reproductor, Biblioteca, Replay, Ajustes y Pantalla de inicio) así como en los iconos de la app (launcher adaptive y legacy).
- **Avance continuo garantizado en segundo plano**:
  - Solucionado el problema donde la música no pasaba automáticamente a la siguiente pista al estar en segundo plano o con la pantalla apagada. El reloj maestro del servicio en primer plano ahora contabiliza de manera autónoma el progreso y ejecuta la transición fluida a la siguiente canción sin necesidad de abrir la aplicación.

## [6.2.0] — 2026-12-28 (versionCode 620)
### Novedades principales de la versión 6.2.0
- **Importación completa de playlists masivas de YouTube (hasta 1000+ canciones)**:
  - Ampliado el límite de paginación de elementos de playlist de YouTube de 250 a 1,250 canciones, asegurando que tus listas grandes se importen íntegras.
- **Botón `+` en Biblioteca (Crear, Importar enlace YouTube/Spotify y Listas Colab)**:
  - Añadido un botón de acción rápido en la cabecera de la Biblioteca para crear playlists, importar listas mediante enlace externo de YouTube o Spotify, o crear **Colab Playlists** compartidas.
- **Fundido cruzado exacto y transiciones de color mejoradas**:
  - Ajuste preciso del temporizador restante para un fundido cruzado (crossfade) de doble pista más suave y natural, junto a transiciones cromáticas fluidas en el fondo del reproductor.
- **Letras en vivo: persistencia de respiración y separación por vocalistas (Duet Split)**:
  - La animación de respiración en las letras activas se mantiene constante hasta pasar al siguiente fragmento. En duetos o colaboraciones (con *feat.* o *&*), las líneas se distribuyen visualmente entre el cantante principal (original) y el invitado.
- **Volumen ultra agresivo y gestión Bluetooth integrada**:
  - Ganancia máxima amplificada en el motor de audio (`LoudnessEnhancer` y DSP) para un sonido extremadamente potente, y menú de dispositivos conectados mejorado para emparejar y cambiar de salida Bluetooth sin salir de la app.

## [6.1.1] — 2026-12-28 (versionCode 611)
### Corrección crítica y mejoras en segundo plano
- **Controladores y auriculares inalámbricos en segundo plano**:
  - Implementado receptor global `MediaButtonReceiver` e inicialización robusta de `MediaSession` en `EssntPlaybackService`. Los botones de pausa, siguiente, anterior y los gestos táctiles de auriculares Bluetooth o de cable ahora funcionan instantáneamente incluso cuando la app está en segundo plano o cerrada.

## [6.0.0] — 2026-12-28 (versionCode 600)
### Novedades principales de la versión 6.0.0
- **Tarjetas interactivas con clips de video épicos en silencio**:
  - Las tarjetas destacadas ahora reproducen el video del clip correspondiente en bucle con el **audio silenciado (`mute=1`)**, permitiendo disfrutar de previews visuales inmersivos en tiempo real.
- **Trivia interactiva en Replay (Preguntas y respuestas con feedback)**:
  - Entre las pantallas del Replay se incorporan desafíos interactivos (como *¿Quién fue el cantante que más escuchaste?* o *¿Cuál fue tu himno?*) con opciones múltiples para ordenar y responder. La app evalúa tu selección al instante, marcando en **verde** aciertos y en **rojo** desaciertos.
- **Barra inferior de dos botones al hacer scroll y restauración fluida**:
  - Al deslizar hacia abajo, el mini-reproductor queda en el centro flanqueado por **dos botones**: el buscador en un extremo y el botón circular `+` en Liquid Glass en el otro. Al deslizar hacia arriba o tocar `+`, la barra se expande a la normalidad con una animación de resorte fluida y natural.

## [5.3.0] — 2026-12-28 (versionCode 530)
### Novedades y mejoras visuales
- **Barra de navegación e inferior inteligente al hacer scroll**:
  - Al deslizar hacia abajo en las vistas principales, el mini-reproductor se compacta en una píldora más pequeña alineada abajo junto a un botón circular `+` de Liquid Glass (que reemplaza la barra de pestañas). Al volver hacia arriba o tocar `+`, ambos regresan suavemente a su tamaño completo.
- **Liquid Glass más translúcido y equilibrado**:
  - Refinado el cristal líquido de la barra de navegación y mini-reproductor (`navGlassFill`) para dejar pasar más el fondo y los colores sin perder nitidez ni contraste en iconos y botones.
- **Reproductor: portada fundida sin corte y letras inmersivas**:
  - Eliminada la línea de separación entre la portada superior y el fondo inferior en el modo **Portada**: la imagen ahora se desvanece progresivamente hacia el color desenfocado del fondo mediante máscara alfa continua.
  - Eliminado el punto (`•`) en las líneas de letras en vivo.
  - Después de **6 segundos** reproduciendo en el modo **Letras**, los controles superiores e inferiores se ocultan automáticamente para mostrar las letras a pantalla completa; deslizar hacia arriba sobre las letras vuelve a mostrar los controles al instante.
- **Menús Push del reproductor adaptados al color de la portada**:
  - Los menús flotantes abiertos desde el reproductor (menú de los **3 puntos `⋮`**, **Dispositivos conectados**, **Velocidad / ULTRA / Temporizador** y **Selector de playlists**) adaptan dinámicamente el tinte del cristal al color dominante de la portada actual.
- **Replay completamente renovado y automático**:
  - Reproducción automática tipo *Stories* con barras de progreso animadas y gestos de mantener presionado o tocar los laterales, eliminando los botones inferiores de navegación.
  - Nueva identidad musical (*Lo que te define*: arquetipo, rasgos y minutos estimados) con fondos degradados vibrantes animados.
  - **Top 5 Artistas** con fotos reales de perfil de cada cantante y estrictamente **1 artista principal por puesto**; **Top 5 Canciones** con estrictamente **1 canción individual por puesto** (sin agrupaciones); y **Top 5 Géneros** con **1 género único por puesto**.

- **Nivel de volumen extremo (8 niveles con amplificación 1000x)**:
  - Añadido nuevo selector en Calidad de audio y menú del reproductor con 8 niveles (*Indigencia*, *Aburrido*, *Bajo*, *Medio*, *Alto*, *Agresivo*, *Rompe oido*, *Destroza tímpanos*).
  - Multiplicación exponencial de potencia en los últimos 4 niveles (*Agresivo*, *Rompe oido*, *Destroza tímpanos*) con ganancia masiva de hasta 30,000 mB y factor de amplificación de hasta 5,000,000,000x.

### Corregido en motor de audio
- **Fundido cruzado (Crossfade) de doble reproductor en YouTube y audio local**:
  - Añadido soporte real de **doble pista simultánea** en el reproductor persistente de YouTube para solapar la canción saliente (fade-out) mientras entra la siguiente (fade-in), junto con cálculo de duración real como respaldo para pistas locales.
- **Salto automático entre canciones reparado**:
  - Corregido el autobloqueo de progreso al finalizar una canción (`lastAutoEndedVideoId` / `lastAutoAdvanceAtMs`), ampliado el umbral de detección de fin en WebView, añadido vigilante anti-bloqueo al final de pista y respaldo automático del catálogo cuando la cola se agota con reproducción automática activa.

## [5.2.3] — 2026-12-28 (versionCode 523)
### Auditoría total y corrección de errores críticos
- **Cierre inesperado corregido al abrir el menú Push de los 3 puntos (`⋮`) y diálogos flotantes**:
  - Detectada y eliminada la causa raíz (`IllegalStateException` por doble `verticalScroll` anidado dentro de `GlassBubbleDialog`) en los **5 diálogos afectados**: menú Push de canciones de YouTube, menú Push de canciones locales/catálogo, selector de playlists de YouTube, menú de velocidad/calidad ULTRA/temporizador del reproductor y editor de avatar.
  - Añadido soporte automático de márgenes para barras del sistema y teclado (`statusBarsPadding`, `navigationBarsPadding`, `imePadding`) en `GlassBubbleDialog`.
- **Navegación desde el Reproductor corregida**:
  - Tocar *Entrar al álbum*, *Entrar al artista*, *Nueva lista*, *Configuraciones*, *My Dashboard* o *Música local* desde el menú Push con el reproductor abierto ahora cierra el reproductor primero para mostrar la pantalla destino al frente.
- **Barra de progreso (`FluidBar`) y reproducción**:
  - Solucionado bloqueo de la barra si un arrastre se cancelaba fuera del control (`onDragCancel` ahora finaliza el seek limpio).
  - Conservada la pestaña **Cola** en el reproductor cuando avanza automáticamente a la siguiente canción de YouTube.
  - Sincronizado el estado `playing` y el servicio en primer plano al perder foco de audio (`AUDIOFOCUS_LOSS`) y limpieza explícita de notificación al detener `EssntPlaybackService`.
- **Consistencia de audio ULTRA, Home y Playlists**:
  - Unificada la lógica `isUltraAudioActive` entre `EssntStore`, `EssntApp`, `PlayerScreen` y `PersistentYouTubePlayerCard` (conservando modo ULTRA tras recargas de WebView).
  - Índices alineados con listas deduplicadas (`distinctHomeCharts`) en todas las tarjetas de Inicio y bloqueo anti-doble toque al añadir canciones a playlists de YouTube.

## [5.2.2] — 2026-12-28 (versionCode 522)
### Novedades añadidas a v5.2.2
- **Menú Push completo en los tres puntitos (`⋮`) de todas las canciones**:
  - Ahora tocar los **3 puntitos** en cualquier canción (YouTube o local, en Inicio, Explorar, Buscar, Biblioteca, Perfiles, Cola o Reproductor) abre el **Push Menu** completo sin depender de iniciar sesión: **Favoritos**, **Letra en vivo**, **Compartir**, **Añadir a lista o playlist** (listas de ESSNT + creación instantánea + playlists de YouTube), **Reproducir a continuación**, **Agregar a la cola**, **Entrar al álbum**, **Entrar al artista**, **Abrir en YouTube** y **Temporizador**.
- **Nueva sección `Gestos` en Configuración + deslizar canciones**:
  - Bloque 15 en Ajustes (`Gestos`) para activar o desactivar de forma independiente: deslizar a la derecha para **Reproducir a continuación**, deslizar a la izquierda para **Eliminar de playlist/cola o Añadir a lista**, deslizar portada en el reproductor y respuesta háptica (`SwipeTrackRow`).
- **Barra de progreso desbloqueada para adelantar o retroceder a cualquier punto**:
  - Al arrastrar o tocar cualquier punto de la barra (`FluidBar`), se previsualiza el segundo en vivo sin saltos ni rebotes y salta con precisión tanto en canciones locales como en streaming de YouTube.
- **Nuevo nivel de calidad de audio `ULTRA` y mejoras máximas**:
  - Nivel **ULTRA (24-bit Hi-Res)** añadido en Calidad Wi-Fi, Datos móviles, Descargas y selector rápido del reproductor, junto al nuevo **Motor ULTRA Hi-Res** (`ultraDsp` + `hd1080` + DSP en WebView + refuerzo `+24 dB`).
- **Nueva sección `My Dashboard` para conectar tus APIs**:
  - Acceso directo desde **Biblioteca** y **Configuración** para añadir APIs de **Spotify**, **Apple Music**, **YouTube Data API v3** o **APIs personalizadas**, con verificación automática en tiempo real por HTTPS.
  - La configuración interna preestablecida de la app (motor integrado de YouTube + LRCLIB) permanece protegida, fija y sin posibilidad de modificación.

### Corregido y mejorado
- **Estabilidad crítica (sin cierres inesperados)**:
  - Eliminado `LoudnessEnhancer(0)` sobre la mezcla global del sistema (causante de cierres nativos en Android 12–16) y reforzada la ganancia dentro del motor WebView con `DynamicsCompressorNode` + filtro seguro en `applyAudioEffects(sessionId)`.
  - Limitada la concurrencia (`Semaphore(2)`) y el tamaño de respuesta HTML en `MusicMetadataApi`, reemplazando las 12 descargas pesadas simultáneas de Inicio por miniaturas ligeras en `Artistas destacados`.
  - Muestreo seguro (`inSampleSize` + límite de bytes) al decodificar portadas en `RemoteArtwork` y `EssntPlaybackService`, y claves deduplicadas (`distinctBy { videoId }`) en las listas del Inicio.
- **Portadas originales de YouTube restauradas**:
  - Las canciones muestran nuevamente las portadas originales de los videos de YouTube en Inicio, reproductor, mini-reproductor, cola, Replay y notificaciones multimedia (conservando la carátula discográfica para los perfiles de artista).
- **Letras en vivo sincronizadas con respiro único por verso**:
  - Eliminado el bloqueo por `!ytReady` en el sondeo de `PersistentYouTubeHost`, añadido handshake `listening` periódico e interpolación de tiempo continua (`200 ms`) en `Store.startTicker()`, además de orden ascendente garantizado en `parseLrc`.
  - Animación renovada en `LyricsView`: al entrar el verso cantado realiza **una sola ola suave de respiración** (`0 -> 1 -> 0.28`) y pasa limpiamente al siguiente verso sin latidos continuos ni saltos erráticos.
- **Fondo desenfocado con colores de portada en el reproductor**:
  - Desde el título de la canción hacia abajo, el reproductor ahora proyecta los colores extraídos y desenfocados (`blur(66.dp)`) de la portada actual en todo el fondo inferior, integrando el arte de la portada con suavidad.
- **Sincronización de YouTube reparada y respaldo público `@usuario`**:
  - Eliminadas cabeceras `X-Android-*` innecesarias en llamadas OAuth Bearer, verificación explícita de scopes mediante `tokeninfo`, renovación silenciosa sin bloqueo estricto de cuenta e importación directa de playlists públicas vía `@usuario` / URL cuando `YouTube Data API v3` aún no está habilitada en Cloud.

## [5.2.1] — 2026-12-28 (versionCode 521)
### Novedades y correcciones agrupadas con v5.2.0
- **Cápsula unificada de 4 botones junto al título**: Favoritos, añadir a playlist de YouTube, letras en vivo y abrir en YouTube ahora viven dentro de **una sola cápsula Liquid Glass** elegante con separadores finos junto al título de la canción (y diseño equivalente para pistas locales).
- **Marco con efecto respiración en el video**: Borde y halo ambiental que "respiran" suavemente alrededor del reproductor de video cuando la canción está reproduciéndose (quedando en reposo sutil al pausar).
- **Sincronización de cuenta de YouTube reforzada**:
  - Limpieza automática del caché de tokens de Google Play Services (`ClearTokenRequest`) antes de renovar en segundo plano, evitando bucles con tokens vencidos (`401`/`403`).
  - Flujo directo dedicado (`connectYouTubeWithAccessToken`) para tokens nativos de `AuthorizationClient`, cabeceras `X-Android-Package` / `X-Android-Cert`, respaldo de host `youtube.googleapis.com` y botón **Copiar detalle del error** en la ventana de conexión.
  - Mensajes claros cuando `YouTube Data API v3` no está habilitada en el proyecto de Google Cloud `909743592597` (la música sigue funcionando gracias al buscador web de YouTube).

## [5.2.0] — 2026-12-28 (versionCode 520)
### Novedades y mejoras
- **Portadas oficiales de canciones y álbumes**:
  - Nuevo resolvedor `MusicMetadataApi.resolveTrackCoverUrl` (vía iTunes Search API, sin claves) que obtiene la carátula oficial cuadrada (`600×600`) del sencillo o álbum en lugar de la miniatura del video de YouTube.
  - Aplicado en Inicio, reproductor completo, mini-reproductor, cola, Replay y notificaciones multimedia (`EssntPlaybackService`). Si no hay coincidencia oficial, mantiene la miniatura de YouTube como respaldo.
- **Letras en vivo con efecto latido y salto sincronizado**:
  - Sondeo de progreso en `PersistentYouTubeHost` afinado de `350 ms` a `150 ms` con precisión decimal (`onProgressFloat`) y adelanto de `+0.14 s`.
  - Efecto continuo de latido (escala + punto luminoso pulsante) y animación elástica de salto vertical (`Spring.DampingRatioMediumBouncy`) en el verso activo.
- **Volumen mucho más potente**:
  - Nuevo nivel **Ultra (+24 dB)** además de **Normal**, **Potente (+10 dB)** y **Turbo (+18 dB)** (predeterminado), con selector rápido dentro del menú de velocidad/temporizador del reproductor.
  - `LoudnessEnhancer` + `BassBoost` en audio local, `LoudnessEnhancer(0)` seguro mientras YouTube reproduce activamente y mayor ganancia en WebView (`3.2×` en Ultra).
- **Fundido cruzado (crossfade) 100% funcional**:
  - Activado por defecto en `3 s` (`crossfade`).
  - Reproducción local con verdadero **solapamiento de doble reproductor** (fade-out del saliente + fade-in del entrante) y rampa suave de entrada/salida en YouTube (`ytCrossfadeFactor`).
- **Auto-avance reparado al finalizar canción**:
  - Eliminada la supresión del evento `ended` en WebView, añadido `emitEndedOnce()` y verificación de fin por duración en el sondeo (`c >= d - 0.45`).
  - Debounce de `1500 ms` en `next(auto = true)`, soporte de `RepeatMode.ONE` en YouTube y ampliación automática de la cola con éxitos/géneros/historial cuando `autoplay` está activo.
- **Inicio ampliado con más secciones al hacer scroll**:
  - Nuevas secciones reales: **Artistas destacados** (fotos circulares en vivo), **Tendencias globales** (Top 10 numerado), **Explora por género** (cuadrícula de tarjetas con degradado), **Más música para ti** y pie informativo.
- **Perfiles reales de artistas (`ArtistProfileScreen`)**:
  - Banner superior completo de borde a borde, foto circular superpuesta, suscriptores reales de YouTube, género, botón **Seguir / Siguiendo**, **Reproducir** y **Aleatorio**, canciones populares numeradas, discografía oficial (álbumes y sencillos reproducibles) y biografía del canal.

## [5.1.1] — 2026-12-28 (versionCode 511)
### Corregido
- **Sincronización real de cuenta de YouTube (playlists y favoritas)**:
  - Renovación automática y silenciosa del token OAuth mediante `AuthorizationClient` cuando caduca o YouTube responde `401` (ya que Google entrega tokens temporales de ~1 hora sin `refresh_token`), con reintento automático en sincronización, apertura de playlists y guardado de canciones.
  - Respaldo automático al ID `relatedPlaylists.likes` / `"LL"` cuando `myRating=like` no devuelve canciones favoritas.
  - Persistencia local de `ytAccountLiked` (hasta 200 canciones) para conservar tus favoritas de YouTube entre sesiones.
  - Eliminados los respaldos ficticios en `openYouTubePlaylist` (antes mostraba éxitos globales si fallaba la API) y el aviso falso de éxito en `addVideoToYouTubePlaylist`; ahora se muestran errores claros y reales (incluidos `401`, `403 accessNotConfigured`, `insufficientPermissions`, `quotaExceeded` y `404`).
  - Actualizada la tarjeta **Cuenta de YouTube** en Biblioteca y la ventana OAuth con conteo de playlists y favoritas, estado de sincronización, botón **Sincronizar ahora** y botón **Reconectar con Google**.

## [5.0.0] — 2026-12-28 (versionCode 500)
### Novedades principales
- **Dispositivos conectados y permiso Bluetooth**:
  - Declarados los permisos mínimos `BLUETOOTH_CONNECT` (Android 12+) y `BLUETOOTH` (hasta Android 11) en `AndroidManifest.xml`, solicitándolos al entrar a la app y desde el reproductor.
  - Nuevo administrador `AudioOutputManager` con detección en tiempo real (`AudioDeviceCallback`) de salidas de audio activas (Bluetooth A2DP/BLE, auriculares con cable, USB y altavoz del teléfono) y dispositivos Bluetooth vinculados (`BluetoothProfile.A2DP`).
  - Rediseñada la ventana **Dispositivos conectados** en el reproductor con acceso directo a los ajustes Bluetooth del sistema.
- **Letras en vivo sincronizadas (YouTube y música local)**:
  - Corregido el modo de letras en vivo dentro del reproductor (`PlayerMode.LYRICS`) para canciones de YouTube y locales: el botón de letra ahora abre las letras en vivo corriendo y auto-desplazándose en tiempo real según el segundo exacto de reproducción, con salto al tocar cualquier verso.
  - Mejorada la limpieza y búsqueda por etapas en `LyricsApi` (LRCLIB) para encontrar letras sincronizadas en títulos de YouTube.
  - Actualizado el sondeo de progreso de YouTube (`350 ms` + `infoDelivery` continuo) y la burbuja de letras de búsqueda con lista acotada y resaltado en vivo cuando coincide con la canción actual.
- **Portada real de la canción en notificaciones y cápsulas multimedia**:
  - `EssntPlaybackService` ahora descarga en segundo plano la portada de alta resolución de cada canción (YouTube o carátula incrustada local), la recorta cuadrada (hasta `512×512`) y la asigna a `setLargeIcon` y a `MediaMetadata` (`ALBUM_ART`, `ART`, `DISPLAY_ICON`, `ALBUM`, `DURATION`) junto al progreso real, reemplazando el logo de la app en pantalla de bloqueo, notificaciones y cápsulas tipo Honor/Android.
  - Nuevo icono monocromático de barra de estado `ic_stat_music`.
- **Límite ampliado de canciones de YouTube**:
  - `YouTubeApi` y `YouTubeAccountApi` ahora paginan mediante `nextPageToken` (API oficial hasta `50` resultados por página) y enriquecen búsquedas sin clave con consultas complementarias para devolver **35–50+ canciones reales** por inicio, exploración, género y búsqueda (y hasta **150 playlists / 250 canciones por playlist / 200 favoritas** en cuentas conectadas).
  - Ampliado el historial local de YouTube a 100 canciones y favoritas a 300.

## [4.1.2] — 2026-12-28 (versionCode 412)
### Corregido
- **Inicio de sesión con YouTube (Error 400 `Custom scheme URIs are not allowed for 'WEB' client type`)**:
  - Reemplazado el flujo de navegador con redirección de esquema personalizado (que Google bloquea para clientes OAuth de tipo `WEB`) por el flujo nativo oficial de Android **`AuthorizationClient`** (`com.google.android.gms:play-services-auth:21.3.0`) para el permiso `youtube.force-ssl`.
  - Usa automáticamente el cliente OAuth Android registrado en `google-services.json` (`com.aistudio.essntmusic.xqkwmr` + SHA-1 del APK), abriendo el selector nativo de cuentas de Google sin salir a Brave/Chrome ni mostrar `Error 400`.
  - Se conserva el campo opcional para pegar un token `ya29…` manualmente.

### Política de `lanzamientos/` en la rama
- A partir de esta versión, cada APK nuevo reemplaza a los anteriores en `lanzamientos/` dejando únicamente la versión más reciente.

## [4.1.1] — 2026-12-28 (versionCode 411)
### Novedades y mejoras
- **Reproducción en segundo plano**:
  - Nuevo servicio en primer plano `EssntPlaybackService` (`foregroundServiceType="mediaPlayback"`) con `MediaSession`, notificación persistente y controles (`Anterior`, `Play/Pausa`, `Siguiente`, `Detener`), `WakeLock` y `WifiLock`.
  - Solicitud de permiso `POST_NOTIFICATIONS` en Android 13+ al entrar a la app.
  - Reproductor de YouTube persistente a nivel raíz (`PersistentYouTubePlayerCard` + `BackgroundFriendlyWebView`): cerrar el reproductor o cambiar de pestaña ya no detiene la música.
- **Volumen más potente**:
  - Volumen inicial por defecto al **100%** (en lugar de 80%).
  - Nuevo ajuste **Refuerzo de potencia** (`Estándar 100%`, `Potente +6 dB`, `Máximo +12 dB`) conectado a `LoudnessEnhancer` en audio local y refuerzo best-effort en WebView.
- **Actualizador mejorado**:
  - Comparación semántica normalizada (`compareVersions`) para detectar siempre versiones del mismo número base (`4.0.0` → `4.0.1`, `4.1`, `4.1.0`, `4.1.1`).
  - Consulta ampliada (`per_page=30`) y filtro de videos no integrables en `Top Picks` junto al botón **Otra versión**.

## [4.0.0] — 2026-12-28 (versionCode 400)
### Novedades principales
- **Arquitectura modular (`EssntModules`)**: Registro interno aislado con dependencias, compatibilidad y estado (Activo / Desactivado / Incompatible) para `ESSNT Flow`, `Smart Library`, `Listening Stats`, `Lyrics`, `Discover` y `Backup`.
- **Actualizador mejorado**:
  - Canales separados **Estable** y **Beta** (el canal estable ignora `draft` y `prerelease`).
  - Verificación de integridad **SHA-256** (desde `digest` de GitHub API, archivo `.sha256` o notas del Release) y validación de cabecera APK (`PK\x03\x04`).
  - Detección de `versionCode` desde las notas del Release.
- **Motor de audio mejorado**:
  - `AudioManager` AudioFocus (pausa/reducción de volumen ante interrupciones).
  - `Equalizer` nativo de Android conectado en vivo a los ajustes (`Plano`, `Más graves`, `Voces`, `Acústico`, `Club`).
  - `LoudnessEnhancer` real conectado al ajuste **Normalizar volumen**.
  - Fundido suave (`crossfade`) de entrada en pistas locales y aplicación de `playbackSpeed` al iniciar.
  - Liberación completa de recursos en `onCleared()`.
- **Nuevas funciones**:
  - **ESSNT Flow**: Guardar, organizar y restaurar sesiones/colas inteligentes.
  - **ESSNT Smart Library**: Detección de duplicados, metadatos incompletos, filtros y limpieza local.
  - **ESSNT Listening Stats**: Estadísticas reales por período (`7 días`, `30 días`, `Todo`).
  - **ESSNT Backup**: Exportación/restauración JSON segura (excluye tokens, contraseñas y credenciales).
- **CI / GitHub Actions**:
  - Reemplazado `android-actions/setup-android@v3` (paquete obsoleto `tools`) por descarga directa oficial de Android Command Line Tools + `platforms;android-36` + `build-tools;36.0.0`.
  - Verificación automática de `applicationId`, `versionCode`, firma y checksum SHA-256.
  - Publicación en GitHub Releases únicamente mediante etiquetas `v*` o ejecución manual `workflow_dispatch` (sin sobrescribir la Release histórica `3.0.0`).

### Seguridad
- `.gitignore` actualizado para excluir `.env`, `.env.*`, `*.keystore` y `*.jks`.
- Avisos flotantes (toast) con superficie opaca de alto contraste.

## [3.7.0] — 2026-12-27 (versionCode 370)
- Eliminadas carpetas heredadas de lanzamientos en la rama (`releases/`, `lanzamientos/`, `lianzamientos/`).

## [3.6.0] — 2026-12-27 (versionCode 360)
- Mejora visual en contraste del aviso flotante (`EssntApp`).

## [3.5.0] — 2026-12-27 (versionCode 350)
- Flujo de bienvenida en 5 pantallas con isotipo de 3 líneas, Google Sign-In real (Credential Manager) y recuperación en Cloud Firestore.
- Eliminado perfil/correo preconfigurado; inicio limpio para usuarios nuevos.

## [3.0.0] — Release histórica publicada en GitHub Releases (versionCode 300)
- Versión pública base (`ESSNT-MUSIC-v3.0.0.apk`).

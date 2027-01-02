# Auditoría de Licencias y Cumplimiento GPL-3.0 — VIBEATS 29.0.0

Fecha: 2027-01-01

## 1. Relación con BitChord (GPL-3.0)
- **Código fuente de BitChord adjunto:** No disponible en este entorno. Solo se proporcionó la guía técnica de referencia (`VIBEATS_BitChord_Documentacion_Tecnica.txt`).
- **Código copiado de BitChord:** **Ninguno (0 archivos, 0 funciones).**
- **Binarios/modelos de terceros omitidos de BitChord:** **No incluidos.** No existen en este proyecto:
  - `onnxruntime-android-1.28.0-automix.aar`
  - `beat_this_final0_q8.onnx`
  - `vocals_umxhq_int8.onnx`
  - `libffmpegJNI.so` (arm64-v8a / armeabi-v7a / x86_64)
- **Arquitectura de VIBEATS Deep Evolution:** Implementaciones **100 % originales e independientes** en Kotlin (`VibeAudioIntelligence.kt`, `VibeHelloEngine.kt`, `SmartQueueEngine.kt`, `RealAudioVisualizerEngine.kt`, `DeepEvolutionGlass.kt`).

## 2. Inventario de Dependencias (verificado en `gradle/libs.versions.toml` y `app/build.gradle.kts`)
| Dependencia | Versión | Licencia | Compatible con VIBEATS |
|---|---|---|---|
| `androidx.core:core-ktx` | 1.17.0 | Apache-2.0 | Sí |
| `androidx.lifecycle:*` | 2.9.4 | Apache-2.0 | Sí |
| `androidx.activity:activity-compose` | 1.11.0 | Apache-2.0 | Sí |
| `androidx.compose:compose-bom` / UI / Material 3 | 2025.09.00 | Apache-2.0 | Sí |
| `androidx.compose.material:material-icons-extended` | 1.7.8 | Apache-2.0 | Sí |
| `androidx.navigation:navigation-compose` | 2.9.5 | Apache-2.0 | Sí |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | 1.9.0 | Apache-2.0 | Sí |
| `androidx.media:media` | 1.7.0 | Apache-2.0 | Sí |
| `androidx.credentials:*` | 1.5.0 | Apache-2.0 | Sí |
| `com.google.android.libraries.identity.googleid:googleid` | 1.1.1 | Apache-2.0 | Sí |
| `com.google.android.gms:play-services-auth` | 21.3.0 | Google APIs Terms / SDK | Sí |
| `com.google.firebase:firebase-bom` (`firestore`, `auth`, `ai`, `appcheck-*`) | 34.7.0 / 18.1.0 / 20.0.0 | Apache-2.0 | Sí |
| `junit:junit` (`testImplementation`) | 4.13.2 | EPL-1.0 | Sí (solo pruebas) |

## 3. Proveedores Externos de Letras y Metadatos
- **LRCLIB (`lrclib.net`):** API pública sin scraping ni extracción no autorizada. Proveedor primario detrás de `LyricsProvider` con caché LRU TTL (`24 h` aciertos / `30 min` vacíos).
- **LYRICS.OVH (`api.lyrics.ovh`):** Proveedor secundario público de fallback en `LyricsProviderRegistry` (`LyricsOvhProvider`), devuelve exclusivamente letra plana sin sincronizar (`synced = null`) cuando `LRCLIB` no tiene resultado o falla. Sin marcas temporales inventadas ni scraping.
- **YouTube / Google OAuth:** Reproducción mediante IFrame Player API / YouTube Data API v3 con credenciales gestionadas por el usuario; nunca se extrae ni redistribuye PCM sin autorización.

## 4. Conclusión
- **Sin dependencias GPL / AGPL / copyleft fuerte.**
- **Sin riesgo de obra derivada de BitChord.**
- **Sin binarios nativos o modelos ONNX sin licencia verificada.**

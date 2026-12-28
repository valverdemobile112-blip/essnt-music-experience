# Changelog — ESSNT MUSIC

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

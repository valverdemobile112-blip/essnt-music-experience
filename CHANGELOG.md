# Changelog — ESSNT MUSIC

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

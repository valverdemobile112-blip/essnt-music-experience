# ESSNT MUSIC 2.0 (Android)

Aplicación nativa de **ESSNT MUSIC 2.0** construida en **Kotlin + Jetpack Compose + Material 3**.

## Características principales

- **Identidad visual ESSNT**: Isotipo oficial de tres ondas inclinadas, tipografía local **Geist**, tema claro **blanco puro**, tema oscuro **negro profundo**, acentos configurables y superficies **Liquid Glass**.
- **Navegación flotante Liquid Glass (5 secciones)**: Inicio, Explorar, Radio, Biblioteca y Buscar.
- **Mini reproductor flotante**: Se muestra únicamente cuando hay una sesión activa y desaparece sin reservar espacio vacío al estar oculto.
- **Reproductor completo inmersivo**: Fondo dinámico basado en la portada, gestos horizontales para cambiar de canción, portada animada, scrubber interactivo, volumen, velocidad, temporizador de apagado, cola editable (reordenar/eliminar) y salida de audio.
- **Letras sincronizadas reales (LRCLIB)**: Cliente HTTPS integrado con caché en memoria, tiempos de espera y respaldo de letras de muestra.
- **Música local real**: Importación sin permisos amplios mediante el selector de documentos de Android (`OpenMultipleDocuments`) y reproducción nativa con `MediaPlayer`.
- **Perfil y selector de cuentas**: Gestión local de múltiples cuentas y persistencia con `SharedPreferences` + JSON.
- **ESSNT Replay 2026**: Experiencia audiovisual de 10 escenas animadas con las estadísticas reales del usuario y opción de compartir.
- **Configuración 2.0**: 14 bloques organizados con subsecciones y selectores de opciones, más la sección separada **Actualizador** (ESSNT Updater).

## Integraciones pendientes

- **Catálogo de streaming y búsqueda en YouTube**: La conexión anterior usaba un gateway privado de servidor con credenciales no presentes en el entorno Android standalone; se mantiene el catálogo de muestra sin audio licenciado hasta conectar un backend autorizado.
- **Actualizador remoto**: La pantalla oficial muestra versión/compilación reales (`2.0.0`, build `2`) y queda preparada para leer un manifiesto HTTPS oficial.
- **Google Cast / AirPlay / Android Auto**: Marcados claramente como disponibles cuando se integren sus SDK externos.

## Compilación

```sh
./gradlew assembleDebug
```

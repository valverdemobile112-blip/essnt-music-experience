# Auditoría VIBEATS 11.3.0

## Alcance y plan técnico
Base: `15b701c`. Referencia V8: `501a8a9` (versionName 8.0.0, versionCode 800). No se restaura V8. Ninguna API ni configuración de proveedor se cambia.

### Diagnóstico confirmado en código
1. Crítico: tres vías JS notifican estados (YT.Player, mensajes onStateChange, infoDelivery), además de polling. PLAY se envía por API y postMessage a la vez. Los eventos PAUSE se ignoran cuando desiredPlaying sigue true, y los watchdogs reanudan el vídeo cada 400 ms. Kotlin también ignora PAUSE y vuelve a emitir PLAY. Esto explica el conflicto bidireccional y puede provocar pausa/reanudación espontánea; no se ha reproducido en un teléfono.
2. Crítico: `playing` representa tanto orden como estado real. Seleccionar una canción y pulsar PLAY muestra reproducción antes de recibir PLAYING del proveedor.
3. Alto: el ticker Kotlin incrementa posición sin progreso confirmado y usa ese reloj para avanzar cola. JS y Kotlin también infieren finalización 0,30–0,35 s antes del final. Con buffering, pausa o seek puede avanzar prematuramente. Repetición ONE/ALL de una sola pista hace seek pero no manda PLAY real.
4. Alto: eventos de estado sin ID pueden aplicarse a otra canción. Hay ventanas temporales de 1,2/2,2/2,5 s que descartan finalizaciones legítimas de pistas cortas.
5. Alto: letras registran estado Compose en cada movimiento táctil, reiniciando LaunchedEffect; la burbuja trata cualquier scroll programático como manual. Auto-scroll puede competir con el gesto.
6. Rendimiento: cinco animaciones infinitas de portada se crean incluso con la opción apagada; este es el único sistema visual que se eliminará.

### Comparación con V8
V8 ya contenía comandos directos por deck, dos reproductores y polling: no todos los problemas nacieron en V9. Desde V8 hasta HEAD se añadieron watchdogs de reanudación, múltiples observaciones redundantes, interpolación de progreso y nuevos bloqueos temporales. Se conservarán arquitectura actual y funcionalidades. No se puede atribuir una caída medida de FPS a una versión sin perfiles de dispositivo.

### Reparación y riesgos
- `PersistentYouTubeHost.kt`: una vía oficial de eventos, identificadores de vídeo, estados reales, órdenes persistidas antes de ready, sin watchdog que anule PAUSE, finalización oficial una vez. Riesgo: restricciones externas de autoplay no se pueden eliminar con iconos o reintentos permanentes.
- `Store.kt` y navegación: intención separada de estado, repeat con comando real, sin reloj sintético de fin. Mantener crossfade sobre progreso confirmado.
- `PlayerScreen.kt` y `GlobalSheets.kt`: preservar animaciones de líneas y transiciones, dar prioridad al gesto manual y usar marca de tiempo no observable por frame.
- `SettingsSchema.kt`: retirar solo control de portadas Canvas; conservar fondos, imágenes y otros Canvas (VIBEMINT, avatar, onboarding, exportación).
- Pruebas: JS del HTML real con reproductor controlado para contratos/eventos; compilación y JUnit Android si las herramientas pueden instalarse. No son pruebas de audio real ni visuales nativas.

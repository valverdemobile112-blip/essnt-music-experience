# VIBEATS — vista previa y VIBE AI

- [x] Vista previa navegable de las pantallas reales (Inicio, Explorar, Radio, Biblioteca, Buscar, Reproductor, VIBE AI) en `scripts/android-preview.ts`.
- [x] Comprobada en navegador: título, cambio de pestañas, mini reproductor → reproductor a pantalla completa, sin errores de consola.
- [x] Causa raíz de VIBE AI confirmada por captura del usuario: `403 App attestation failed` en el intercambio de App Check.
- [x] `recaptcha_site_key` generado desde `firebase-applet-config.json` por la tarea Gradle `syncAppCheckSiteKey`.
- [x] `VibeAiAppCheckManager` usa reCAPTCHA Enterprise cuando existe clave válida (debug y release) y sigue usando el proveedor debug como alternativa.
- [ ] Compilación Android y pruebas unitarias: en ejecución.
- [ ] El usuario confirma que le salen los dos avisos: «Token debug no registrado» y «App Check sin configurar». Ambas rutas deben quedar explicadas en la app.
- [ ] Acción pendiente del usuario en Firebase Console: registrar el token debug de App Check o pegar la clave de reCAPTCHA Enterprise en `firebase-applet-config.json`.
- [ ] Verificación de VIBE AI en un teléfono real: requiere dispositivo Android.

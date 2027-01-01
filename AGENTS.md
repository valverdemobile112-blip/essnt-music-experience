# Project architecture

- Keep the native Kotlin/Compose Android application in `app/`; the user chose not to restore the Expo application.
- `scripts/android-preview.ts` serves a navigable visual preview of VIBEATS' real screens for Lovable's preview, deriving the version from Gradle; it must state that it is not the running app, and must never simulate playback or claim an APK was published.
- The Firebase App Check reCAPTCHA site key lives only in `firebase-applet-config.json`; the Gradle task `syncAppCheckSiteKey` generates the `recaptcha_site_key` string resource from it, so VIBE AI's security validation is never hardcoded in Kotlin.

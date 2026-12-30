# Project architecture

- Keep the native Kotlin/Compose Android application in `app/`; the user chose not to restore the Expo application.
- `scripts/android-preview.ts` only serves/builds an informational page for Lovable's preview, deriving the version from Gradle; it must never simulate playback or claim an APK was published.
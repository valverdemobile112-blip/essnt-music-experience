# ESSNT MUSIC

- The product is a phone app under `expo/` (Expo Router, NativeWind). Why: the user asked for an iPhone and Android app.
- All catalogue data is read through the helpers in `expo/lib/catalog.ts`, and all playback, library, session and settings state through `expo/lib/store.ts`. Why: a licensed catalogue and the backend replace those two files without touching screens.
- Settings screens render from the schema in `expo/lib/settings.ts`; add a setting there, not in a screen. Why: three levels of settings stay consistent.
- App-specific shared parts live in `expo/components/essnt/`; text uses `T` (Geist) and colours come from theme tokens, except surfaces on cover art, which use `onArt` from `ink.ts`. Why: one look in light and dark.

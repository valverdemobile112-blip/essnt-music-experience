// Gesture handler must load before navigation modules (Expo Router requirement).
import { GestureHandlerRootView } from "react-native-gesture-handler";
import "../global.css";
import { Geist_400Regular, Geist_500Medium, Geist_600SemiBold, Geist_700Bold, useFonts } from "@expo-google-fonts/geist";
import Constants from "expo-constants";
import { Stack, ThemeProvider } from "expo-router";
import { StatusBar } from "expo-status-bar";
import { colorScheme } from "nativewind";
import { useEffect, useLayoutEffect } from "react";
import { Platform } from "react-native";
import { SafeAreaProvider } from "react-native-safe-area-context";

import { LovablePreviewErrorReporter } from "../components/lovable-preview-error-reporter";
import { isEmbeddedWeb, LovablePreviewSafeArea } from "../components/lovable-preview-safe-area";
import { LovablePreviewTextSelection } from "../components/lovable-preview-text-selection";
import { LovableSimulatorGuard } from "../components/lovable-simulator-guard";
import { platformStackOptions } from "../components/native/stackOptions";
import { OSBridge } from "../components/os/OSBridge";
import { ExpandHost } from "../components/ui/ExpandCard";
import { ReduceMotionSync, useEntranceReady } from "../lib/motion";
import { navigationThemes, useAppColorScheme } from "../lib/theme";
import { ToastHost } from "../components/ui/Toast";
import { AccountSwitcherHost } from "@/components/essnt/AccountSwitcher";
import { PlaylistPickerHost, TrackMenuHost } from "../components/essnt/Menus";
import { UpdaterPromptHost } from "@/components/essnt/UpdaterPrompt";
import { hydrate, useStore } from "../lib/store";
import { useThemeColors } from "../lib/theme";

// Only Quick view has a document; the phone's type check has no DOM types.
declare const document: {
  documentElement: { classList: { toggle(token: string, force?: boolean): void } };
};

const userInterfaceStyle = Constants.expoConfig?.userInterfaceStyle ?? "light";

// A screen opened directly by a reload gets the home screen under it, so back works.
// Resolved from existing routes: an anchor naming a missing route throws on launch.
const homeRoutes =
  __DEV__ && isEmbeddedWeb
    ? require.context("./", true, /^\.\/(?:(?:\([^/]+\)\/)?index|\([^/]+\)\/_layout)\.[jt]sx?$/)
    : null;

/** Returns the route name of the app's home screen, or undefined when there is no single one. */
function findHomeRoute(routeFiles: string[]): string | undefined {
  const groups = routeFiles
    .filter((file) => /\/index\.[jt]sx?$/.test(file))
    .map((file) => /^\.\/(\([^/]+\))\//.exec(file)?.[1]);
  if (groups.includes(undefined)) return "index";
  if (groups.length !== 1) return undefined;
  // A group without its own _layout names its home route "(group)/index".
  const group = groups[0];
  // Expo Router splits an array group such as "(home,search)" into routes named per member.
  if (group?.includes(",")) return undefined;
  return routeFiles.some((file) => file.startsWith(`./${group}/_layout.`)) ? group : `${group}/index`;
}

export const unstable_settings = {
  get anchor() {
    return homeRoutes ? findHomeRoute(homeRoutes.keys()) : undefined;
  },
};

export default function RootLayout() {
  const scheme = useAppColorScheme();
  const entranceReady = useEntranceReady();
  const [fontsReady] = useFonts({ Geist_400Regular, Geist_500Medium, Geist_600SemiBold, Geist_700Bold });
  const stateReady = useStore((s) => s.ready);
  const c = useThemeColors();

  useEffect(() => {
    void hydrate();
  }, []);

  // Pushed screens with a title bar: settings subsections and plain lists.
  const bar = {
    headerShown: true,
    headerShadowVisible: false,
    headerTintColor: c.foreground,
    headerTitleStyle: { color: c.foreground, fontFamily: "Geist_600SemiBold" },
    headerBackButtonDisplayMode: "minimal",
    headerStyle: Platform.OS === "web" ? { backgroundColor: c.background } : undefined,
    contentStyle: { backgroundColor: c.background },
  } as const;
  const sheet = { presentation: "modal", animation: "slide_from_bottom" } as const;

  useLayoutEffect(() => {
    // Native applies app.json's userInterfaceStyle itself; on web nothing reads it, so seed NativeWind's store.
    if (Platform.OS !== "web") return;
    colorScheme.set(userInterfaceStyle === "automatic" ? "system" : userInterfaceStyle);
  }, []);

  useLayoutEffect(() => {
    // NativeWind's web store follows the OS while unpinned but only toggles <html>'s `dark` class from set().
    if (Platform.OS !== "web") return;
    document.documentElement.classList.toggle("dark", scheme === "dark");
  }, [scheme]);

  // A few milliseconds on Android and web, while storage answers which screens have had their entrance.
  if (!entranceReady || !fontsReady || !stateReady) return null;

  return (
    // Native gesture components need this root, and Expo Router does not provide it.
    <GestureHandlerRootView style={{ flex: 1 }}>
      <SafeAreaProvider>
        <LovablePreviewErrorReporter>
          <LovablePreviewSafeArea>
            <LovableSimulatorGuard>
              <ThemeProvider value={navigationThemes[scheme]}>
                <LovablePreviewTextSelection />
                <ReduceMotionSync />
                <OSBridge />
                <StatusBar style="auto" />
                <ExpandHost>
                  <Stack screenOptions={{ headerShown: false, ...platformStackOptions, contentStyle: { backgroundColor: c.background } }}>
                    <Stack.Screen name="(tabs)" />
                    <Stack.Screen name="player" options={sheet} />
                    <Stack.Screen name="login" options={sheet} />
                    <Stack.Screen name="playlist-edit" options={sheet} />
                    <Stack.Screen name="history" options={{ ...bar, title: "Historial" }} />
                    <Stack.Screen name="downloads" options={{ ...bar, title: "Descargas" }} />
                    <Stack.Screen name="replay" options={sheet} />
                    <Stack.Screen name="updater" options={{ ...bar, title: "Actualizador" }} />
                    <Stack.Screen name="genre/[id]" options={{ ...bar, title: "" }} />
                    <Stack.Screen name="settings/index" options={{ headerShown: false }} />
                    <Stack.Screen name="settings/[section]/index" options={{ ...bar, title: "" }} />
                    <Stack.Screen name="settings/[section]/[item]" options={{ ...bar, title: "" }} />
                  </Stack>
                  <TrackMenuHost />
                  <PlaylistPickerHost />
                  <AccountSwitcherHost />
                  <UpdaterPromptHost />
                </ExpandHost>
                <ToastHost />
              </ThemeProvider>
            </LovableSimulatorGuard>
          </LovablePreviewSafeArea>
        </LovablePreviewErrorReporter>
      </SafeAreaProvider>
    </GestureHandlerRootView>
  );
}

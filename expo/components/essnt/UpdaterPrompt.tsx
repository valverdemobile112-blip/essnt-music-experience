import { LinearGradient } from "expo-linear-gradient";
import { router } from "expo-router";
import { useEffect } from "react";
import { Modal, Pressable, StyleSheet, View } from "react-native";

import { dismissUpdateVersion, setUpdaterState, useStore } from "@/lib/store";
import { checkForUpdates, formatBytes } from "@/lib/updater";
import { useAppColorScheme } from "@/lib/theme";

import { onArt } from "./ink";
import { Logo } from "./Logo";
import { T } from "./T";

/** Checks official update manifest once on launch and opens a compact, elegant prompt if a newer version exists. */
export function UpdaterPromptHost() {
  const updater = useStore((s) => s.updater);
  const dark = useAppColorScheme() === "dark";

  useEffect(() => {
    let active = true;
    const run = async () => {
      const result = await checkForUpdates(false);
      if (!active) return;
      if (result.status === "available") {
        const alreadyDismissed =
          !result.manifest.mandatory && updater.dismissedVersion === result.manifest.version;
        setUpdaterState({
          status: "available",
          manifest: result.manifest,
          lastCheckedAt: result.checkedAt,
          compatible: result.compatible,
          errorMessage: null,
          promptOpen: !alreadyDismissed,
        });
      } else if (result.status === "up-to-date") {
        setUpdaterState({
          status: "up-to-date",
          manifest: result.manifest,
          lastCheckedAt: result.checkedAt,
          errorMessage: null,
          promptOpen: false,
        });
      } else {
        setUpdaterState({
          status: "error",
          lastCheckedAt: result.checkedAt,
          errorMessage: result.message,
          promptOpen: false,
        });
      }
    };
    const timer = setTimeout(() => {
      void run();
    }, 1800);
    return () => {
      active = false;
      clearTimeout(timer);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const manifest = updater.manifest;
  if (!updater.promptOpen || !manifest) return null;

  const later = () => {
    if (manifest.mandatory) return;
    dismissUpdateVersion(manifest.version);
  };

  const installNow = () => {
    setUpdaterState({ promptOpen: false });
    router.push("/updater");
  };

  return (
    <Modal visible transparent animationType="fade" onRequestClose={later} statusBarTranslucent>
      <View style={{ flex: 1, justifyContent: "center", alignItems: "center", paddingHorizontal: 20 }}>
        <Pressable onPress={later} style={[StyleSheet.absoluteFill, { backgroundColor: onArt.scrim }]} />
        <View
          style={{
            width: "100%",
            maxWidth: 390,
            borderRadius: 30,
            overflow: "hidden",
            borderWidth: 1,
            borderColor: dark ? "rgba(255,255,255,0.16)" : "rgba(0,0,0,0.08)",
            backgroundColor: dark ? "#141418" : "#ffffff",
          }}
        >
          <LinearGradient colors={["#1c2ed9", "#4f1fc4", "#0c0c12"]} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={{ padding: 22, gap: 10 }}>
            <View className="flex-row items-center justify-between">
              <View className="rounded-full px-[12px] py-[4px]" style={{ backgroundColor: "rgba(255,255,255,0.18)" }}>
                <T w="b" className="text-[11px]" style={{ color: "#ffffff", letterSpacing: 1.2 }}>
                  {manifest.mandatory ? "ACTUALIZACIÓN OBLIGATORIA" : "ACTUALIZACIÓN DISPONIBLE"}
                </T>
              </View>
              <Logo size={20} color="#ffffff" />
            </View>
            <T w="b" className="text-[26px] leading-[32px]" style={{ color: "#ffffff" }}>
              ESSNT MUSIC {manifest.version}
            </T>
            <T className="text-[14px] leading-[19px]" style={{ color: "rgba(255,255,255,0.82)" }}>
              {manifest.releaseDate} · {manifest.sizeBytes ? formatBytes(manifest.sizeBytes) : manifest.updateType === "ota" ? "Actualización OTA" : "Actualización oficial"}
            </T>
          </LinearGradient>
          <View style={{ padding: 20, gap: 14 }}>
            <T className="text-[15px] leading-[21px] text-muted-foreground">{manifest.summary}</T>
            {manifest.changelog.slice(0, 3).map((line) => (
              <View key={line} className="flex-row items-start gap-stack">
                <View style={{ width: 6, height: 6, borderRadius: 3, backgroundColor: dark ? "#f6f6f8" : "#08080a", marginTop: 7 }} />
                <T className="flex-1 text-[14px] leading-[20px]">{line}</T>
              </View>
            ))}
            <View className="gap-stack pt-stack">
              <Pressable accessibilityRole="button" onPress={installNow} className="min-h-[50px] items-center justify-center rounded-full bg-primary active:opacity-80">
                <T w="s" className="text-[16px] text-primary-foreground">Instalar ahora</T>
              </Pressable>
              {manifest.mandatory ? null : (
                <Pressable accessibilityRole="button" onPress={later} className="min-h-[44px] items-center justify-center rounded-full bg-secondary active:opacity-70">
                  <T w="m" className="text-[15px]">Más tarde</T>
                </Pressable>
              )}
            </View>
          </View>
        </View>
      </View>
    </Modal>
  );
}

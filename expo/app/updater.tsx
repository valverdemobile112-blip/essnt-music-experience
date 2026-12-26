import { LinearGradient } from "expo-linear-gradient";
import { Stack } from "expo-router";
import { useState } from "react";
import { ActivityIndicator, Linking, Pressable, ScrollView, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { Icon } from "@/components/essnt/Icon";
import { Logo } from "@/components/essnt/Logo";
import { T } from "@/components/essnt/T";
import { useToast } from "@/components/ui/Toast";
import { impact, tick } from "@/lib/haptics";
import { dismissUpdateVersion, setUpdaterState, useStore } from "@/lib/store";
import { checkForUpdates, formatBytes, getInstalledBuild } from "@/lib/updater";
import { useThemeColors } from "@/lib/theme";

export default function UpdaterScreen() {
  const insets = useSafeAreaInsets();
  const c = useThemeColors();
  const toast = useToast();
  const updater = useStore((s) => s.updater);
  const [checking, setChecking] = useState(false);
  const installed = getInstalledBuild();

  const runCheck = async () => {
    tick();
    setChecking(true);
    setUpdaterState({ status: "checking", errorMessage: null });
    const res = await checkForUpdates(true);
    setChecking(false);
    if (res.status === "available") {
      setUpdaterState({
        status: "available",
        manifest: res.manifest,
        lastCheckedAt: res.checkedAt,
        compatible: res.compatible,
        errorMessage: null,
      });
      toast.show({ message: `Nueva versión ${res.manifest.version} disponible` });
    } else if (res.status === "up-to-date") {
      setUpdaterState({
        status: "up-to-date",
        manifest: res.manifest,
        lastCheckedAt: res.checkedAt,
        errorMessage: null,
      });
      toast.show({ message: "Estás utilizando la última versión" });
    } else {
      setUpdaterState({
        status: "error",
        lastCheckedAt: res.checkedAt,
        errorMessage: res.message,
      });
    }
  };

  const manifest = updater.manifest;
  const hasUpdate = updater.status === "available" && manifest;
  const lastCheckLabel = updater.lastCheckedAt
    ? new Date(updater.lastCheckedAt).toLocaleString("es-UY", {
        day: "2-digit",
        month: "2-digit",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit",
      })
    : "Nunca";

  const installUpdate = async () => {
    impact();
    if (!manifest) return;
    if (manifest.updateType === "native-apk" && manifest.apkUrl) {
      if (!manifest.apkUrl.startsWith("https://")) {
        toast.show({ message: "La URL del paquete no usa HTTPS seguro." });
        return;
      }
      await Linking.openURL(manifest.apkUrl);
      toast.show({ message: "Abriendo descarga oficial para el instalador de Android." });
      return;
    }
    toast.show({
      message:
        manifest.updateType === "ota"
          ? "Conecta EAS Update en la compilación nativa para descargar paquetes OTA."
          : "No hay un paquete descargable publicado para esta versión todavía.",
    });
  };

  return (
    <ScrollView
      className="flex-1 bg-background"
      contentInsetAdjustmentBehavior="automatic"
      contentContainerStyle={{ paddingBottom: insets.bottom + 40, paddingTop: 12, paddingHorizontal: 16, gap: 16 }}
    >
      <Stack.Screen options={{ title: "Actualizador" }} />

      {/* Header Card */}
      <View className="items-center gap-item rounded-hero border border-border bg-card p-margin">
        <Logo size={42} />
        <View className="items-center gap-[4px]">
          <T w="b" className="text-[24px] leading-[30px]">ESSNT Updater</T>
          <T className="text-[14px] text-muted-foreground">Centro oficial de actualizaciones</T>
        </View>

        <View className="w-full gap-stack rounded-card bg-secondary p-inset">
          {[
            { label: "Versión instalada", value: installed.version },
            { label: "Número de compilación", value: installed.buildNumber },
            { label: "Canal de actualización", value: installed.channel.toUpperCase() },
            { label: "RuntimeVersion", value: installed.runtimeVersion },
            { label: "Última actualización", value: installed.lastUpdatedDate },
            { label: "Última comprobación", value: lastCheckLabel },
          ].map((row, i, all) => (
            <View
              key={row.label}
              className={`min-h-[30px] flex-row items-center justify-between ${i === all.length - 1 ? "" : "border-b-hairline border-border pb-stack"}`}
            >
              <T className="text-[14px] text-muted-foreground">{row.label}</T>
              <T w="m" className="text-[14px]" style={{ fontVariant: ["tabular-nums"] }}>{row.value}</T>
            </View>
          ))}
        </View>

        <Pressable
          accessibilityRole="button"
          disabled={checking}
          onPress={() => void runCheck()}
          className="min-h-[50px] w-full flex-row items-center justify-center gap-stack rounded-full bg-primary active:opacity-80"
        >
          {checking ? (
            <ActivityIndicator color={c.primaryForeground} />
          ) : (
            <Icon name="arrow.triangle.2.circlepath" size={18} color={c.primaryForeground} />
          )}
          <T w="s" className="text-[16px] text-primary-foreground">
            {checking ? "Buscando actualizaciones…" : "Buscar actualizaciones"}
          </T>
        </Pressable>
      </View>

      {/* Update Available Banner */}
      {hasUpdate ? (
        <View className="overflow-hidden rounded-hero border border-border bg-card">
          <LinearGradient colors={["#1c2ed9", "#4f1fc4", "#090910"]} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={{ padding: 20, gap: 8 }}>
            <View className="self-start rounded-full px-[10px] py-[4px]" style={{ backgroundColor: "rgba(255,255,255,0.2)" }}>
              <T w="b" className="text-[11px]" style={{ color: "#ffffff", letterSpacing: 1.2 }}>
                ACTUALIZACIÓN DISPONIBLE
              </T>
            </View>
            <T w="b" className="text-[28px] leading-[34px]" style={{ color: "#ffffff" }}>
              {manifest.title}
            </T>
            <T className="text-[14px]" style={{ color: "rgba(255,255,255,0.82)" }}>
              {installed.version} → {manifest.version} · {manifest.releaseDate} · {formatBytes(manifest.sizeBytes)}
            </T>
          </LinearGradient>
          <View className="gap-item p-margin">
            <T className="text-[15px] leading-[21px]">{manifest.summary}</T>
            {manifest.sha256 ? (
              <T className="text-[12px] text-muted-foreground">SHA-256: {manifest.sha256.slice(0, 20)}…</T>
            ) : null}
            {manifest.changelog.length > 0 ? (
              <View className="gap-stack">
                <T w="s" className="text-[14px]">Novedades</T>
                {manifest.changelog.map((line) => (
                  <T key={line} className="text-[14px] leading-[20px] text-muted-foreground">• {line}</T>
                ))}
              </View>
            ) : null}
            {manifest.improvements.length > 0 ? (
              <View className="gap-stack">
                <T w="s" className="text-[14px]">Mejoras</T>
                {manifest.improvements.map((line) => (
                  <T key={line} className="text-[14px] leading-[20px] text-muted-foreground">• {line}</T>
                ))}
              </View>
            ) : null}
            {manifest.fixes.length > 0 ? (
              <View className="gap-stack">
                <T w="s" className="text-[14px]">Correcciones</T>
                {manifest.fixes.map((line) => (
                  <T key={line} className="text-[14px] leading-[20px] text-muted-foreground">• {line}</T>
                ))}
              </View>
            ) : null}
            <View className="gap-stack pt-stack">
              <Pressable accessibilityRole="button" onPress={() => void installUpdate()} className="min-h-[50px] items-center justify-center rounded-full bg-primary active:opacity-80">
                <T w="s" className="text-[16px] text-primary-foreground">Instalar ahora</T>
              </Pressable>
              {manifest.mandatory ? null : (
                <Pressable
                  accessibilityRole="button"
                  onPress={() => {
                    dismissUpdateVersion(manifest.version);
                    toast.show({ message: "Te lo recordaremos en la próxima versión." });
                  }}
                  className="min-h-[44px] items-center justify-center rounded-full bg-secondary active:opacity-75"
                >
                  <T w="m" className="text-[15px]">Más tarde</T>
                </Pressable>
              )}
            </View>
          </View>
        </View>
      ) : updater.status === "error" ? (
        <View className="gap-stack rounded-card border border-border bg-card p-inset">
          <View className="flex-row items-center gap-stack">
            <Icon name="exclamationmark.triangle" size={20} color={c.mutedForeground} />
            <T w="s" className="text-[16px]">No se pudo comprobar</T>
          </View>
          <T className="text-[14px] leading-[20px] text-muted-foreground">{updater.errorMessage}</T>
        </View>
      ) : (
        <View className="items-center gap-stack rounded-card border border-border bg-card p-margin">
          <Icon name="checkmark.seal" size={32} color={c.foreground} />
          <T w="s" className="text-center text-[18px]">Estás utilizando la última versión</T>
          <T className="text-center text-[14px] text-muted-foreground">
            ESSNT MUSIC {installed.version} (Build {installed.buildNumber}) está al día.
          </T>
          <T className="text-center text-[12px] text-muted-foreground">Comprobado: {lastCheckLabel}</T>
        </View>
      )}

      {/* Honest technical architecture note */}
      <View className="gap-stack rounded-card bg-secondary p-inset">
        <T w="s" className="text-[13px]">Arquitectura técnica</T>
        <T className="text-[12px] leading-[18px] text-muted-foreground">
          • OTA (JS y recursos): compatible con EAS Update usando runtimeVersion y canal estable.
        </T>
        <T className="text-[12px] leading-[18px] text-muted-foreground">
          • Actualizaciones nativas: descarga de APK firmado vía HTTPS y apertura del instalador oficial de Android (nunca instalación silenciosa).
        </T>
        <T className="text-[12px] leading-[18px] text-muted-foreground">
          • Manifiesto oficial: `/api/public/updater/manifest` configurable mediante `ESSNT_UPDATE_MANIFEST_JSON`.
        </T>
      </View>
    </ScrollView>
  );
}

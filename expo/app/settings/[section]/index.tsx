import { router, Stack, useLocalSearchParams } from "expo-router";
import * as WebBrowser from "expo-web-browser";
import { useEffect, useState } from "react";
import { Pressable, ScrollView, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { Icon } from "@/components/essnt/Icon";
import { Empty } from "@/components/essnt/parts";
import { T } from "@/components/essnt/T";
import { Toggle } from "@/components/native";
import { useToast } from "@/components/ui/Toast";
import { tick } from "@/lib/haptics";
import {
  clearApiCache,
  disconnectYoutubeSafe,
  estimateApiCacheBytes,
  getYoutubeAccountSafe,
  startYoutubeConnectSafe,
} from "@/lib/music-api";
import { getSection, type SettingItem } from "@/lib/settings";
import {
  clearHistory,
  clearSample,
  getSetting,
  getState,
  restore,
  setAccountSwitcherOpen,
  setSetting,
  setYoutubeStatus,
  signOut,
  useStore,
} from "@/lib/store";
import { formatBytes } from "@/lib/updater";
import { useThemeColors } from "@/lib/theme";

export default function SectionScreen() {
  const { section: sectionId } = useLocalSearchParams<{ section: string }>();
  const insets = useSafeAreaInsets();
  const c = useThemeColors();
  const toast = useToast();
  const settings = useStore((s) => s.settings);
  const user = useStore((s) => s.user);
  const youtubeConnected = useStore((s) => s.youtubeConnected);
  const youtubeChannel = useStore((s) => s.youtubeChannel);
  const [confirming, setConfirming] = useState(false);
  const [cacheBytes, setCacheBytes] = useState<number | null>(null);
  const section = getSection(sectionId);

  useEffect(() => {
    if (section?.id === "almacenamiento") {
      estimateApiCacheBytes().then(setCacheBytes);
    }
    if (section?.id === "cuenta" && user) {
      getYoutubeAccountSafe().then((res) => {
        if (res.ok) setYoutubeStatus(res.data);
      });
    }
  }, [section?.id, user]);

  if (!section) {
    return (
      <View className="flex-1 justify-center bg-background">
        <Empty icon="gearshape" title="Sección no encontrada" body="Vuelve a Configuración y elige otra." action="Volver" onAction={() => router.back()} />
      </View>
    );
  }

  const act = async (item: Extract<SettingItem, { type: "action" }>) => {
    const s = getState();
    if (item.action === "clearHistory") {
      const before = s.history;
      clearHistory();
      toast.show({ message: "Historial borrado", action: { label: "Deshacer", onPress: () => restore({ history: before }) } });
    } else if (item.action === "clearSample") {
      const before = { liked: s.liked, savedAlbums: s.savedAlbums, followed: s.followed, playlists: s.playlists, history: s.history, seconds: s.seconds, sample: s.sample };
      clearSample();
      toast.show({ message: "Datos de ejemplo borrados", action: { label: "Deshacer", onPress: () => restore(before) } });
    } else if (item.action === "clearCache") {
      const removed = await clearApiCache();
      setCacheBytes(0);
      toast.show({ message: `Caché limpia (${removed} elementos eliminados)` });
    } else if (item.action === "openAccountSwitcher") {
      setAccountSwitcherOpen(true);
    } else if (item.action === "scanLocal") {
      toast.show({ message: "Escaneo local disponible al conceder permisos de audio en el dispositivo Android." });
    } else if (item.action === "connectYoutube") {
      if (!user) {
        toast.show({ message: "Inicia sesión primero para conectar YouTube." });
        return;
      }
      const res = await startYoutubeConnectSafe("p036f5f20fcfc4903877cbde6d0deedea://youtube-connected");
      if (!res.ok) {
        toast.show({ message: res.message });
        return;
      }
      await WebBrowser.openAuthSessionAsync(res.data.url, "p036f5f20fcfc4903877cbde6d0deedea://youtube-connected");
      const status = await getYoutubeAccountSafe(true);
      if (status.ok) {
        setYoutubeStatus(status.data);
        toast.show({ message: status.data.connected ? "YouTube conectado" : "No se completó la conexión con YouTube" });
      }
    } else if (item.action === "disconnectYoutube") {
      const res = await disconnectYoutubeSafe();
      if (res.ok) {
        setYoutubeStatus({ connected: false, channelTitle: null });
        toast.show({ message: "Cuenta de YouTube desconectada" });
      } else {
        toast.show({ message: res.message });
      }
    } else if (!user) {
      toast.show({ message: "No has iniciado sesión" });
    } else if (item.action === "signOut") {
      signOut();
      toast.show({ message: "Sesión cerrada" });
    } else if (!confirming) {
      setConfirming(true);
    } else {
      setConfirming(false);
      signOut();
      clearSample();
      toast.show({ message: "Cuenta eliminada de este teléfono" });
    }
  };

  const resolveInfoValue = (item: Extract<SettingItem, { type: "info" }>) => {
    if (item.key === "plan" && user) return user.provider === "supabase" ? "ESSNT Cloud" : "ESSNT Local";
    if (item.key === "correo") return user?.email ?? "No iniciado";
    if (item.key === "ytEstado") return youtubeConnected ? `Conectado${youtubeChannel ? ` · ${youtubeChannel}` : ""}` : "Sin conectar";
    if (item.key === "cacheInfo") return cacheBytes === null ? "Calculando…" : cacheBytes === 0 ? "0 KB" : formatBytes(cacheBytes);
    return item.value;
  };

  const row = (item: SettingItem, last: boolean) => {
    const line = last ? "" : "border-b-hairline border-border";
    if (item.type === "toggle") {
      return (
        <View key={item.key} className={`ml-inset py-stack pr-inset ${line}`}>
          <Toggle
            label={item.label}
            detail={item.detail}
            value={getSetting(section.id, item.key, settings) === true}
            onChange={(v) => {
              tick();
              setSetting(section.id, item.key, v);
            }}
            tint={c.foreground}
          />
        </View>
      );
    }
    if (item.type === "choice") {
      const current = item.options.find((o) => o.value === getSetting(section.id, item.key, settings));
      return (
        <Pressable
          key={item.key}
          accessibilityRole="button"
          onPress={() => router.push({ pathname: "/settings/[section]/[item]", params: { section: section.id, item: item.key } })}
          className="pl-inset active:bg-secondary"
        >
          <View className={`min-h-[56px] flex-row items-center gap-item pr-inset ${line}`}>
            <T className="flex-1 text-[16px] leading-[22px]">{item.label}</T>
            <T className="text-[15px] text-muted-foreground">{current?.label}</T>
            <Icon name="chevron.right" size={16} color={c.mutedForeground} />
          </View>
        </Pressable>
      );
    }
    if (item.type === "info") {
      return (
        <View key={item.key} className={`ml-inset min-h-[56px] flex-row items-center gap-item pr-inset ${line}`}>
          <T className="flex-1 text-[16px] leading-[22px]">{item.label}</T>
          <T className="text-[15px] text-muted-foreground">{resolveInfoValue(item)}</T>
        </View>
      );
    }
    if (item.type === "pending") {
      return (
        <View key={item.key} className={`ml-inset min-h-[64px] justify-center py-stack pr-inset ${line}`}>
          <T className="text-[16px] leading-[21px] text-muted-foreground">{item.label}</T>
          <T className="text-[13px] leading-[18px] text-muted-foreground">{item.detail}</T>
        </View>
      );
    }
    if (item.type === "link") {
      return (
        <Pressable
          key={item.key}
          accessibilityRole="button"
          onPress={() => router.push(item.href as "/downloads")}
          className="pl-inset active:bg-secondary"
        >
          <View className={`min-h-[56px] flex-row items-center gap-item pr-inset ${line}`}>
            <View className="flex-1 py-stack">
              <T className="text-[16px] leading-[21px]">{item.label}</T>
              {item.detail ? <T className="text-[13px] text-muted-foreground">{item.detail}</T> : null}
            </View>
            <Icon name="chevron.right" size={16} color={c.mutedForeground} />
          </View>
        </Pressable>
      );
    }
    const label = item.action === "deleteAccount" && confirming ? "Toca otra vez para confirmar" : item.label;
    return (
      <Pressable key={item.key} accessibilityRole="button" onPress={() => void act(item)} className="pl-inset active:bg-secondary">
        <View className={`min-h-[56px] justify-center pr-inset ${line}`}>
          <T className={`text-[16px] leading-[22px] ${item.destructive ? "text-destructive" : ""}`}>{label}</T>
        </View>
      </Pressable>
    );
  };

  return (
    <ScrollView className="flex-1 bg-background" contentInsetAdjustmentBehavior="automatic" contentContainerStyle={{ paddingBottom: insets.bottom + 36, paddingTop: 8 }}>
      <Stack.Screen options={{ title: section.title }} />
      <T className="px-margin pb-margin text-[14px] leading-[20px] text-muted-foreground">{section.description}</T>
      {section.groups.map((group, g) => (
        <View key={g} className="pb-margin">
          {group.title ? (
            <T w="m" className="px-margin pb-stack text-[12px] leading-[16px] text-muted-foreground" style={{ letterSpacing: 0.8 }}>
              {group.title.toUpperCase()}
            </T>
          ) : null}
          {group.items.length ? (
            <View className="mx-inset overflow-hidden rounded-card bg-card">
              {group.items.map((item, i) => row(item, i === group.items.length - 1))}
            </View>
          ) : null}
          {group.footer ? <T className="px-margin pt-stack text-[13px] leading-[18px] text-muted-foreground">{group.footer}</T> : null}
        </View>
      ))}
    </ScrollView>
  );
}

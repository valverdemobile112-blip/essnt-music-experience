import { router } from "expo-router";
import { useState } from "react";
import { Pressable, ScrollView, TextInput, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { Cover } from "@/components/essnt/Cover";
import { Glass } from "@/components/essnt/Glass";
import { Icon } from "@/components/essnt/Icon";
import { font } from "@/components/essnt/ink";
import { Logo } from "@/components/essnt/Logo";
import { T } from "@/components/essnt/T";
import { avatar } from "@/lib/catalog";
import { sections } from "@/lib/settings";
import { setAccountSwitcherOpen, useStore } from "@/lib/store";
import { getInstalledBuild } from "@/lib/updater";
import { useThemeColors } from "@/lib/theme";

export default function SettingsScreen() {
  const insets = useSafeAreaInsets();
  const c = useThemeColors();
  const user = useStore((s) => s.user);
  const updater = useStore((s) => s.updater);
  const [query, setQuery] = useState("");
  const installed = getInstalledBuild();

  const q = query.trim().toLowerCase();
  const filtered = q
    ? sections.filter(
        (s) =>
          s.title.toLowerCase().includes(q) ||
          s.summary.toLowerCase().includes(q) ||
          s.description.toLowerCase().includes(q) ||
          s.groups.some((g) => g.items.some((it) => it.label.toLowerCase().includes(q))),
      )
    : sections;

  const groups: { title: string; items: typeof sections }[] = [
    { title: "AUDIO Y REPRODUCCIÓN", items: filtered.filter((s) => [2, 3].includes(s.block)) },
    { title: "EXPERIENCIA Y DISEÑO", items: filtered.filter((s) => [4, 5, 10, 11, 12].includes(s.block)) },
    { title: "PRIVACIDAD Y BIBLIOTECA", items: filtered.filter((s) => [6, 7, 8, 9].includes(s.block)) },
    { title: "DISPOSITIVOS Y SOPORTE", items: filtered.filter((s) => [13, 14].includes(s.block)) },
  ].filter((g) => g.items.length > 0);

  return (
    <ScrollView
      className="flex-1 bg-background"
      contentContainerStyle={{ paddingTop: insets.top + 8, paddingBottom: insets.bottom + 40 }}
      showsVerticalScrollIndicator={false}
    >
      {/* Back circular glass button matching screenshot xmywes.jpg */}
      <View className="px-margin pb-stack">
        <Pressable accessibilityRole="button" accessibilityLabel="Atrás" onPress={() => router.back()} className="self-start active:opacity-70">
          <Glass radius={22} style={{ width: 44, height: 44, alignItems: "center", justifyContent: "center" }}>
            <Icon name="chevron.left" size={20} />
          </Glass>
        </Pressable>
      </View>

      <T w="b" className="px-margin pb-item text-[38px] leading-[44px]">Ajustes</T>

      {/* Search settings bar matching screenshot */}
      <View className="mx-margin mb-margin min-h-[46px] flex-row items-center gap-stack rounded-full bg-secondary px-inset">
        <Icon name="magnifyingglass" size={18} color={c.mutedForeground} />
        <TextInput
          accessibilityLabel="Buscar ajustes"
          value={query}
          onChangeText={setQuery}
          placeholder="Buscar en ajustes"
          placeholderTextColor={c.mutedForeground}
          autoCorrect={false}
          className="min-h-[44px] flex-1 text-[16px] text-foreground"
          style={{ fontFamily: font.r }}
        />
        {query ? (
          <Pressable onPress={() => setQuery("")} hitSlop={8}>
            <Icon name="xmark.circle.fill" size={18} color={c.mutedForeground} />
          </Pressable>
        ) : null}
      </View>

      {/* Top Account & Switcher Block (Block 1) */}
      {!q || "cuenta e integraciones perfil youtube".includes(q) ? (
        <View className="mx-inset mb-margin overflow-hidden rounded-card bg-card">
          <Pressable
            accessibilityRole="button"
            onPress={() => router.push({ pathname: "/settings/[section]", params: { section: "cuenta" } })}
            className="min-h-[72px] flex-row items-center gap-item border-b-hairline border-border px-inset active:bg-secondary"
          >
            <Cover source={avatar} size={42} radius={21} />
            <View className="flex-1">
              <T w="m" className="text-[17px] leading-[22px]">Cuenta e integraciones</T>
              <T className="text-[14px] text-muted-foreground">
                {user ? `@${user.handle ?? user.name}` : "Iniciar sesión o gestionar cuentas"}
              </T>
            </View>
            <Icon name="chevron.right" size={16} color={c.mutedForeground} />
          </Pressable>
          <Pressable
            accessibilityRole="button"
            onPress={() => setAccountSwitcherOpen(true)}
            className="min-h-[62px] flex-row items-center gap-item px-inset active:bg-secondary"
          >
            <View className="h-[38px] w-[38px] items-center justify-center rounded-control bg-secondary">
              <Icon name="person.2" size={20} />
            </View>
            <View className="flex-1">
              <T w="m" className="text-[16px] leading-[21px]">Cambiar de cuenta</T>
              <T className="text-[13px] text-muted-foreground">Selector rápido Liquid Glass</T>
            </View>
            <Icon name="chevron.right" size={16} color={c.mutedForeground} />
          </Pressable>
        </View>
      ) : null}

      {/* Categorized 14 Blocks */}
      {groups.map((group) => (
        <View key={group.title} className="mb-margin">
          <T w="m" className="px-margin pb-stack text-[12px] text-muted-foreground" style={{ letterSpacing: 0.9 }}>
            {group.title}
          </T>
          <View className="mx-inset overflow-hidden rounded-card bg-card">
            {group.items.map((s, i) => (
              <Pressable
                key={s.id}
                accessibilityRole="button"
                onPress={() => router.push({ pathname: "/settings/[section]", params: { section: s.id } })}
                className="min-h-[64px] flex-row items-center gap-item pl-inset active:bg-secondary"
              >
                <View className="h-[38px] w-[38px] items-center justify-center rounded-control bg-secondary">
                  <Icon name={s.icon} size={20} />
                </View>
                <View
                  className={`min-h-[64px] flex-1 flex-row items-center gap-item pr-inset ${
                    i === group.items.length - 1 ? "" : "border-b-hairline border-border"
                  }`}
                >
                  <View className="flex-1 py-stack">
                    <T w="m" className="text-[16px] leading-[21px]">{s.title}</T>
                    <T numberOfLines={1} className="text-[13px] leading-[18px] text-muted-foreground">{s.summary}</T>
                  </View>
                  <Icon name="chevron.right" size={16} color={c.mutedForeground} />
                </View>
              </Pressable>
            ))}
          </View>
        </View>
      ))}

      {/* Standalone OFFICIAL UPDATER section — separated from all other blocks as requested */}
      <View className="mt-stack">
        <T w="m" className="px-margin pb-stack text-[12px] text-muted-foreground" style={{ letterSpacing: 0.9 }}>
          ACTUALIZADOR
        </T>
        <View className="mx-inset overflow-hidden rounded-card border border-border bg-card">
          <Pressable
            accessibilityRole="button"
            onPress={() => router.push("/updater")}
            className="min-h-[72px] flex-row items-center gap-item px-inset active:bg-secondary"
          >
            <View className="h-[42px] w-[42px] items-center justify-center rounded-control bg-primary">
              <Icon name="arrow.down.app" size={22} color={c.primaryForeground} />
            </View>
            <View className="flex-1">
              <View className="flex-row items-center gap-stack">
                <T w="s" className="text-[17px] leading-[22px]">ESSNT Updater</T>
                {updater.status === "available" ? (
                  <View className="rounded-full bg-primary px-[8px] py-[2px]">
                    <T w="b" className="text-[10px] text-primary-foreground">NUEVA</T>
                  </View>
                ) : null}
              </View>
              <T className="text-[13px] text-muted-foreground">
                {updater.status === "available" && updater.manifest
                  ? `Versión ${updater.manifest.version} disponible`
                  : `Versión ${installed.version} (Build ${installed.buildNumber}) · Canal ${installed.channel}`}
              </T>
            </View>
            <Icon name="chevron.right" size={16} color={c.mutedForeground} />
          </Pressable>
        </View>
      </View>

      <View className="items-center gap-stack pt-pause">
        <Logo size={26} color={c.mutedForeground} />
        <T className="text-[13px] text-muted-foreground">
          ESSNT MUSIC · versión {installed.version} ({installed.buildNumber})
        </T>
      </View>
    </ScrollView>
  );
}

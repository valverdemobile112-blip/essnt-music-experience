import { router } from "expo-router";
import { Pressable, ScrollView, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { Icon } from "@/components/essnt/Icon";
import { Logo } from "@/components/essnt/Logo";
import { T } from "@/components/essnt/T";
import { sections } from "@/lib/settings";
import { useThemeColors } from "@/lib/theme";

export default function SettingsScreen() {
  const insets = useSafeAreaInsets();
  const c = useThemeColors();
  return (
    <ScrollView className="flex-1 bg-background" contentInsetAdjustmentBehavior="automatic" contentContainerStyle={{ paddingBottom: insets.bottom + 32, paddingTop: 8 }}>
      <View className="mx-inset overflow-hidden rounded-card bg-card">
        {sections.map((s, i) => (
          <Pressable key={s.id} accessibilityRole="button" onPress={() => router.push({ pathname: "/settings/[section]", params: { section: s.id } })} className="min-h-[68px] flex-row items-center gap-item pl-inset active:bg-secondary">
            <View className="h-[40px] w-[40px] items-center justify-center rounded-control bg-secondary"><Icon name={s.icon} size={20} /></View>
            <View className={`min-h-[68px] flex-1 flex-row items-center gap-item pr-inset ${i === sections.length - 1 ? "" : "border-b-hairline border-border"}`}>
              <View className="flex-1 py-stack">
                <T w="m" className="text-[17px] leading-[22px]">{s.title}</T>
                <T className="text-[14px] leading-[18px] text-muted-foreground">{s.summary}</T>
              </View>
              <Icon name="chevron.right" size={16} color={c.mutedForeground} />
            </View>
          </Pressable>
        ))}
      </View>
      <View className="items-center gap-stack pt-pause">
        <Logo size={28} color={c.mutedForeground} />
        <T className="text-[13px] text-muted-foreground">ESSNT MUSIC · versión 1.0.0</T>
      </View>
    </ScrollView>
  );
}

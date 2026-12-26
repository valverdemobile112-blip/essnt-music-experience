import { router, Stack, useLocalSearchParams } from "expo-router";
import { Pressable, ScrollView, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { Icon } from "@/components/essnt/Icon";
import { Empty } from "@/components/essnt/parts";
import { T } from "@/components/essnt/T";
import { tick } from "@/lib/haptics";
import { getItem } from "@/lib/settings";
import { getSetting, setSetting, useStore } from "@/lib/store";

export default function ChoiceScreen() {
  const { section, item: key } = useLocalSearchParams<{ section: string; item: string }>();
  const insets = useSafeAreaInsets();
  const settings = useStore((s) => s.settings);
  const item = getItem(section, key);
  if (!item || item.type !== "choice") return <View className="flex-1 justify-center bg-background"><Empty icon="gearshape" title="Ajuste no encontrado" body="Vuelve atrás y elige otro." action="Volver" onAction={() => router.back()} /></View>;
  const value = getSetting(section, key, settings);
  return (
    <ScrollView className="flex-1 bg-background" contentInsetAdjustmentBehavior="automatic" contentContainerStyle={{ paddingBottom: insets.bottom + 32, paddingTop: 8 }}>
      <Stack.Screen options={{ title: item.label }} />
      <View className="mx-inset overflow-hidden rounded-card bg-card" accessibilityRole="radiogroup">
        {item.options.map((o, i) => (
          <Pressable key={o.value} accessibilityRole="radio" accessibilityState={{ selected: o.value === value }} onPress={() => { tick(); setSetting(section, key, o.value); }} className="pl-inset active:bg-secondary">
            <View className={`min-h-[56px] flex-row items-center gap-item py-stack pr-inset ${i === item.options.length - 1 ? "" : "border-b-hairline border-border"}`}>
              <View className="flex-1">
                <T w={o.value === value ? "s" : "r"} className="text-[17px] leading-[22px]">{o.label}</T>
                {o.detail ? <T className="text-[14px] leading-[18px] text-muted-foreground">{o.detail}</T> : null}
              </View>
              {o.value === value ? <Icon name="checkmark" size={20} /> : null}
            </View>
          </Pressable>
        ))}
      </View>
    </ScrollView>
  );
}

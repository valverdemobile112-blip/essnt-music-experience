import { isLiquidGlassAvailable } from "expo-glass-effect";
import { NativeTabs } from "expo-router/native-tabs";
import { Platform, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { MiniPlayer } from "@/components/essnt/MiniPlayer";
import { usePlatformTabsOptions } from "@/components/native";
import { useStore } from "@/lib/store";
import { tabs } from "@/lib/tabs";
import { useThemeColors } from "@/lib/theme";

const docks = Platform.OS === "ios" && isLiquidGlassAvailable();

export default function TabsLayout() {
  const options = usePlatformTabsOptions();
  const c = useThemeColors();
  const insets = useSafeAreaInsets();
  const hasSession = useStore((s) => s.sessionActive && s.queue.length > 0);
  return (
    <View style={{ flex: 1 }}>
      <NativeTabs {...options} tintColor={c.foreground} indicatorColor={c.secondary} labelVisibilityMode="labeled">
        {tabs.map((tab) => (
          <NativeTabs.Trigger key={tab.name} name={tab.name}>
            <NativeTabs.Trigger.Icon sf={tab.sf} md={tab.md} />
            <NativeTabs.Trigger.Label>{tab.title}</NativeTabs.Trigger.Label>
          </NativeTabs.Trigger>
        ))}
        {/* Keep profile route accessible via router.navigate("/profile") without occupying a tab slot */}
        <NativeTabs.Trigger name="profile" hidden />
        {docks && hasSession ? (
          <NativeTabs.BottomAccessory>
            <MiniPlayer />
          </NativeTabs.BottomAccessory>
        ) : null}
      </NativeTabs>
      {docks || !hasSession ? null : (
        <View
          pointerEvents="box-none"
          style={{
            position: "absolute",
            left: 14,
            right: 14,
            bottom: insets.bottom + (Platform.OS === "android" ? 84 : 58),
          }}
        >
          <MiniPlayer />
        </View>
      )}
    </View>
  );
}

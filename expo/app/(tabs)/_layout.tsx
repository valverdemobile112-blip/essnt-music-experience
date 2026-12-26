import { isLiquidGlassAvailable } from "expo-glass-effect";
import { NativeTabs } from "expo-router/native-tabs";
import { Platform, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { MiniPlayer } from "@/components/essnt/MiniPlayer";
import { usePlatformTabsOptions } from "@/components/native";
import { tabs } from "@/lib/tabs";
import { useThemeColors } from "@/lib/theme";

// iOS 26 docks the compact player on the tab bar itself; elsewhere it floats just above the bar.
const docks = Platform.OS === "ios" && isLiquidGlassAvailable();

export default function TabsLayout() {
  const options = usePlatformTabsOptions();
  const c = useThemeColors();
  const insets = useSafeAreaInsets();
  return (
    <View style={{ flex: 1 }}>
      <NativeTabs {...options} tintColor={c.foreground} indicatorColor={c.secondary} labelVisibilityMode="labeled">
        {tabs.map((tab) => (
          <NativeTabs.Trigger key={tab.name} name={tab.name}>
            <NativeTabs.Trigger.Icon sf={tab.sf} md={tab.md} />
            <NativeTabs.Trigger.Label>{tab.title}</NativeTabs.Trigger.Label>
          </NativeTabs.Trigger>
        ))}
        {docks ? (
          <NativeTabs.BottomAccessory>
            <MiniPlayer />
          </NativeTabs.BottomAccessory>
        ) : null}
      </NativeTabs>
      {docks ? null : (
        <View pointerEvents="box-none" style={{ position: "absolute", left: 12, right: 12, bottom: insets.bottom + (Platform.OS === "android" ? 88 : 58) }}>
          <MiniPlayer />
        </View>
      )}
    </View>
  );
}

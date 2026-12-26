import { Tabs } from "expo-router/js-tabs";
import { SymbolView } from "expo-symbols";
import { View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { MiniPlayer } from "@/components/essnt/MiniPlayer";
import { FloatingTabBar } from "@/components/floating-tab-bar";
import { tabs } from "@/lib/tabs";
import { useThemeColors } from "@/lib/theme";

export default function TabsLayout() {
  const c = useThemeColors();
  const insets = useSafeAreaInsets();
  return (
    <View style={{ flex: 1 }}>
      <Tabs screenOptions={{ headerShown: false, tabBarActiveTintColor: c.foreground }} tabBar={(props) => <FloatingTabBar {...props} />}>
        {tabs.map((tab) => (
          <Tabs.Screen
            key={tab.name}
            name={tab.name}
            options={{ title: tab.title, tabBarIcon: ({ color, size }) => <SymbolView name={{ web: tab.md }} tintColor={color} size={size} /> }}
          />
        ))}
      </Tabs>
      <View pointerEvents="box-none" style={{ position: "absolute", left: 20, right: 20, bottom: insets.bottom + 16 + 62 + 8 }}>
        <MiniPlayer />
      </View>
    </View>
  );
}

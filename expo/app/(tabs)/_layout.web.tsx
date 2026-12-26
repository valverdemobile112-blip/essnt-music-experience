import { Tabs } from "expo-router/js-tabs";
import { SymbolView } from "expo-symbols";
import { View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { MiniPlayer } from "@/components/essnt/MiniPlayer";
import { FloatingTabBar } from "@/components/floating-tab-bar";
import { useStore } from "@/lib/store";
import { tabs } from "@/lib/tabs";
import { useThemeColors } from "@/lib/theme";

export default function TabsLayout() {
  const c = useThemeColors();
  const insets = useSafeAreaInsets();
  const hasSession = useStore((s) => s.sessionActive && s.queue.length > 0);
  return (
    <View style={{ flex: 1 }}>
      <Tabs screenOptions={{ headerShown: false, tabBarActiveTintColor: c.foreground }} tabBar={(props) => <FloatingTabBar {...props} />}>
        {tabs.map((tab) => (
          <Tabs.Screen
            key={tab.name}
            name={tab.name}
            options={{
              title: tab.title,
              tabBarIcon: ({ color, size }) => <SymbolView name={{ web: tab.md }} tintColor={color} size={Math.min(size, 22)} />,
            }}
          />
        ))}
        <Tabs.Screen name="profile" options={{ href: null }} />
      </Tabs>
      {hasSession ? (
        <View
          pointerEvents="box-none"
          style={{ position: "absolute", left: 16, right: 16, bottom: insets.bottom + 14 + 62 + 8 }}
        >
          <MiniPlayer />
        </View>
      ) : null}
    </View>
  );
}

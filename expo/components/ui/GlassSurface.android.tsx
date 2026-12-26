import { BlurView } from "expo-blur";
import { View } from "react-native";

import { radius, useAppColorScheme } from "@/lib/theme";

import type { GlassSurfaceProps } from "./GlassSurface";

const shape = { alignSelf: "flex-start", borderRadius: radius.hero, padding: 8 } as const;

// Android Liquid Glass fallback: layered BlurView with subtle translucent tint and crisp specular rim.
export function GlassSurface({ style, children }: GlassSurfaceProps) {
  const dark = useAppColorScheme() === "dark";
  return (
    <View style={[shape, { overflow: "hidden", elevation: dark ? 4 : 6 }, style]}>
      <BlurView
        intensity={dark ? 42 : 52}
        tint={dark ? "dark" : "light"}
        style={{
          position: "absolute",
          top: 0,
          left: 0,
          right: 0,
          bottom: 0,
          backgroundColor: dark ? "rgba(22,22,26,0.72)" : "rgba(255,255,255,0.76)",
        }}
      />
      {children}
    </View>
  );
}

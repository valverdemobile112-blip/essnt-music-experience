import type { ReactNode } from "react";
import { View, type StyleProp, type ViewStyle } from "react-native";

import { GlassSurface } from "@/components/ui/GlassSurface";
import { useAppColorScheme } from "@/lib/theme";

/** A floating glass surface with the app's ring: Liquid Glass on iOS 26, blur elsewhere. */
export function Glass({ radius = 32, style, children }: { radius?: number; style?: StyleProp<ViewStyle>; children: ReactNode }) {
  const dark = useAppColorScheme() === "dark";
  const ring = dark ? "rgba(244,242,238,0.12)" : "rgba(10,10,11,0.07)";
  const shadow = dark ? undefined : ({ boxShadow: "0 6px 20px rgba(10,10,11,0.10)" } as ViewStyle);
  return (
    <View style={[{ borderRadius: radius }, shadow]}>
      <GlassSurface style={[{ alignSelf: "auto", padding: 0, borderRadius: radius, borderWidth: 1, borderColor: ring, overflow: "hidden" }, style]}>{children}</GlassSurface>
    </View>
  );
}

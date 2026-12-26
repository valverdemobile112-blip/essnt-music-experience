import type { ReactNode } from "react";
import { Platform, View, type StyleProp, type ViewStyle } from "react-native";

import { GlassSurface } from "@/components/ui/GlassSurface";
import { getSetting, useStore } from "@/lib/store";
import { useAppColorScheme } from "@/lib/theme";

/** Advanced Liquid Glass surface reacting to theme and user's glass blur/transparency settings. */
export function Glass({
  radius = 32,
  intensity,
  style,
  children,
}: {
  radius?: number;
  intensity?: "low" | "medium" | "high";
  style?: StyleProp<ViewStyle>;
  children: ReactNode;
}) {
  const dark = useAppColorScheme() === "dark";
  const prefBlur = useStore((s) => getSetting("apariencia", "desenfoque", s.settings));
  const prefOpacity = useStore((s) => getSetting("apariencia", "transparencia", s.settings));
  const blurLevel = intensity ?? (prefBlur === "low" || prefBlur === "medium" || prefBlur === "high" ? prefBlur : "high");
  const blurPx = blurLevel === "low" ? 12 : blurLevel === "medium" ? 20 : 28;

  const alpha =
    prefOpacity === "clear"
      ? dark
        ? 0.44
        : 0.56
      : prefOpacity === "frosted"
        ? dark
          ? 0.86
          : 0.92
        : dark
          ? 0.68
          : 0.78;

  const bg = dark ? `rgba(22,22,26,${alpha})` : `rgba(255,255,255,${alpha})`;
  const ring = dark ? "rgba(255,255,255,0.14)" : "rgba(0,0,0,0.07)";
  const highlight = dark ? "rgba(255,255,255,0.18)" : "rgba(255,255,255,0.92)";

  const shadow: ViewStyle | undefined =
    Platform.OS === "web"
      ? ({
          boxShadow: dark
            ? "0 10px 30px rgba(0,0,0,0.55), inset 0 1px 0 rgba(255,255,255,0.12)"
            : "0 10px 30px rgba(8,8,10,0.10), inset 0 1px 0 rgba(255,255,255,0.95)",
        } as ViewStyle)
      : dark
        ? undefined
        : ({
            shadowColor: "#08080a",
            shadowOpacity: 0.08,
            shadowRadius: 18,
            shadowOffset: { width: 0, height: 8 },
          } as ViewStyle);

  const webGlass =
    Platform.OS === "web"
      ? ({
          backdropFilter: `blur(${blurPx}px) saturate(180%)`,
          WebkitBackdropFilter: `blur(${blurPx}px) saturate(180%)`,
        } as ViewStyle)
      : undefined;

  return (
    <View style={[{ borderRadius: radius }, shadow]}>
      <GlassSurface
        style={[
          {
            alignSelf: "auto",
            padding: 0,
            borderRadius: radius,
            borderWidth: 1,
            borderColor: ring,
            borderTopColor: highlight,
            backgroundColor: bg,
            overflow: "hidden",
          },
          webGlass,
          style,
        ]}
      >
        {children}
      </GlassSurface>
    </View>
  );
}

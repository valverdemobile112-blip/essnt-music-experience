import { DarkTheme, DefaultTheme, type Theme } from "expo-router";
import { colorScheme, useColorScheme } from "nativewind";
import { type ColorValue, DynamicColorIOS, Platform, StyleSheet } from "react-native";

export { innerRadius, radius } from "./radius";

// Spacing steps in pt; the same names as the Tailwind spacing tokens.
export const space = { inline: 4, stack: 8, item: 12, inset: 16, margin: 20, group: 32, pause: 48, hero: 96 } as const;

// One device pixel: the width of every separator line (`border-hairline`, `h-hairline` in classes).
export const hairline = StyleSheet.hairlineWidth;

// Hex mirror of the RGB channels in global.css — pure white (light) and deep black (dark).
export const palette = {
  light: {
    background: "#ffffff",
    foreground: "#08080a",
    card: "#f3f3f6",
    cardForeground: "#08080a",
    primary: "#08080a",
    primaryForeground: "#ffffff",
    secondary: "#ececf0",
    secondaryForeground: "#08080a",
    muted: "#ececf0",
    mutedForeground: "#62626a",
    destructive: "#cd1a2a",
    destructiveForeground: "#ffffff",
    border: "#e2e2e8",
    input: "#f0f0f4",
  },
  dark: {
    background: "#000000",
    foreground: "#f6f6f8",
    card: "#141417",
    cardForeground: "#f6f6f8",
    primary: "#f6f6f8",
    primaryForeground: "#000000",
    secondary: "#1d1d21",
    secondaryForeground: "#f6f6f8",
    muted: "#1d1d21",
    mutedForeground: "#9e9ea6",
    destructive: "#ff5248",
    destructiveForeground: "#000000",
    border: "#2a2a30",
    input: "#1c1c20",
  },
} as const;

export const accents = {
  graphite: { light: "#08080a", dark: "#f6f6f8", replay: "#1c2ed9" },
  indigo: { light: "#2c33d6", dark: "#636bff", replay: "#2c33d6" },
  cobalt: { light: "#1546b8", dark: "#5688ff", replay: "#1546b8" },
  crimson: { light: "#c81e3b", dark: "#ff536d", replay: "#c81e3b" },
} as const;

export type AccentKey = keyof typeof accents;

export type ColorScheme = keyof typeof palette;
export type ThemeColors = (typeof palette)[ColorScheme];

// NativeWind's store is what `dark:` utilities read, so hook colors and utilities cannot disagree.
export function useAppColorScheme(): ColorScheme {
  return useColorScheme().colorScheme === "dark" ? "dark" : "light";
}

export function useThemeColors(): ThemeColors {
  return palette[useAppColorScheme()];
}

export function dynamicColor(light: string, dark: string): ColorValue {
  if (Platform.OS === "ios") return DynamicColorIOS({ light, dark });
  return colorScheme.get() === "dark" ? dark : light;
}

function navigationTheme(scheme: ColorScheme, base: Theme): Theme {
  const colors = palette[scheme];
  return {
    ...base,
    colors: {
      primary: colors.primary,
      background: colors.background,
      card: colors.card,
      text: colors.foreground,
      border: colors.border,
      notification: colors.destructive,
    },
  };
}

export const navigationThemes: Record<ColorScheme, Theme> = {
  light: navigationTheme("light", DefaultTheme),
  dark: navigationTheme("dark", DarkTheme),
};

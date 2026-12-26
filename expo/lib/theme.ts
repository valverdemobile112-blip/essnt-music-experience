import { DarkTheme, DefaultTheme, type Theme } from "expo-router";
import { colorScheme, useColorScheme } from "nativewind";
import { type ColorValue, DynamicColorIOS, Platform, StyleSheet } from "react-native";

export { innerRadius, radius } from "./radius";

// Spacing steps in pt; the same names as the Tailwind spacing tokens.
export const space = { inline: 4, stack: 8, item: 12, inset: 16, margin: 20, group: 32, pause: 48, hero: 96 } as const;

// One device pixel: the width of every separator line (`border-hairline`, `h-hairline` in classes).
export const hairline = StyleSheet.hairlineWidth;

// Hex mirror of the RGB channels in global.css — change a token in both places.
export const palette = {
  light: {
    background: "#fbfbfa",
    foreground: "#0a0a0b",
    card: "#f1f1f0",
    cardForeground: "#0a0a0b",
    primary: "#0a0a0b",
    primaryForeground: "#f4f2ee",
    secondary: "#eaeae9",
    secondaryForeground: "#0a0a0b",
    muted: "#eaeae9",
    mutedForeground: "#5e5e62",
    destructive: "#c81e28",
    destructiveForeground: "#ffffff",
    border: "#e2e2e1",
    input: "#ececeb",
  },
  dark: {
    background: "#050506",
    foreground: "#f4f2ee",
    card: "#151517",
    cardForeground: "#f4f2ee",
    primary: "#f4f2ee",
    primaryForeground: "#050506",
    secondary: "#1e1e21",
    secondaryForeground: "#f4f2ee",
    muted: "#1e1e21",
    mutedForeground: "#9a9a9f",
    destructive: "#ff5a50",
    destructiveForeground: "#050506",
    border: "#2a2a2d",
    input: "#1e1e21",
  },
} as const;

export type ColorScheme = keyof typeof palette;
export type ThemeColors = (typeof palette)[ColorScheme];

// NativeWind's store is what `dark:` utilities read, so hook colors and utilities cannot disagree.
export function useAppColorScheme(): ColorScheme {
  return useColorScheme().colorScheme === "dark" ? "dark" : "light";
}

export function useThemeColors(): ThemeColors {
  return palette[useAppColorScheme()];
}

/**
 * A color with a light and a dark value, for style props on every platform (`DynamicColorIOS` throws on Android).
 *
 * iOS swaps it natively when the appearance changes. Android and web return the value for the scheme at the time
 * of the call, so call it while rendering a component that re-renders on a scheme change (one using `useThemeColors`).
 */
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

import { Image } from "expo-image";
import { View } from "react-native";

import { albumOf, type Track } from "@/lib/catalog";
import { useAppColorScheme, useThemeColors } from "@/lib/theme";

import { Logo } from "./Logo";

/** Square artwork with the hairline edge that keeps it from bleeding into the ground. */
export function Cover({ source, size, radius = 8 }: { source: number; size: number | "100%"; radius?: number }) {
  const dark = useAppColorScheme() === "dark";
  return (
    <View style={{ width: size, aspectRatio: 1, borderRadius: radius, overflow: "hidden", borderWidth: 1, borderColor: dark ? "rgba(244,242,238,0.10)" : "rgba(10,10,11,0.10)" }}>
      <Image source={source} contentFit="cover" transition={200} style={{ flex: 1 }} />
    </View>
  );
}

/** A playlist's face: its first four records in a grid, one cover when it has fewer, the mark when empty. */
export function Mosaic({ tracks, size, radius = 14 }: { tracks: Track[]; size: number | "100%"; radius?: number }) {
  const c = useThemeColors();
  const covers = [...new Map(tracks.map((t) => [t.albumId, albumOf(t).cover])).values()].slice(0, 4);
  const first = covers[0];
  if (!first) {
    return (
      <View style={{ width: size, aspectRatio: 1, borderRadius: radius, backgroundColor: c.secondary, alignItems: "center", justifyContent: "center" }}>
        <Logo size={36} color={c.mutedForeground} />
      </View>
    );
  }
  if (covers.length < 4) return <Cover source={first} size={size} radius={radius} />;
  return (
    <View style={{ width: size, aspectRatio: 1, borderRadius: radius, overflow: "hidden", flexDirection: "row", flexWrap: "wrap" }}>
      {covers.map((cover, i) => (
        <Image key={i} source={cover} contentFit="cover" style={{ width: "50%", height: "50%" }} />
      ))}
    </View>
  );
}

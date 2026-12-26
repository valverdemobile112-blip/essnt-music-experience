import type { ReactNode } from "react";
import { Pressable, View } from "react-native";

import { albumOf, artistNames, formatTime, type Track } from "@/lib/catalog";
import { tick } from "@/lib/haptics";
import { openMenu, useStore } from "@/lib/store";
import { useThemeColors } from "@/lib/theme";

import { Cover } from "./Cover";
import { Icon } from "./Icon";
import { T } from "./T";

export function Explicit({ color }: { color?: string }) {
  const c = useThemeColors();
  return (
    <View accessibilityLabel="Explícito" style={{ width: 16, height: 16, borderRadius: 4, backgroundColor: color ?? c.mutedForeground, alignItems: "center", justifyContent: "center" }}>
      <T w="b" className="text-[10px] leading-[14px] text-background">E</T>
    </View>
  );
}

/** One song: cover, title, artists; a tap plays it and the trailing button opens its menu. */
export function TrackRow({ track, onPress, duration = false, rank, trailing, cover = 52 }: { track: Track; onPress: () => void; duration?: boolean; rank?: number; trailing?: ReactNode; cover?: number }) {
  const c = useThemeColors();
  const current = useStore((s) => s.queue[s.index] === track.id);
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={`${track.title}, ${artistNames(track)}`}
      onPress={() => {
        tick();
        onPress();
      }}
      className="min-h-[64px] flex-row items-center gap-item active:opacity-60"
    >
      {rank ? <T w="s" className="w-[22px] text-center text-[17px] text-muted-foreground">{rank}</T> : null}
      <Cover source={albumOf(track).cover} size={cover} />
      <View className="flex-1 gap-[2px]">
        <View className="flex-row items-center gap-[6px]">
          {track.explicit ? <Explicit /> : null}
          <T w={current ? "s" : "m"} numberOfLines={1} className="flex-1 text-[17px] leading-[22px]">{track.title}</T>
        </View>
        <T numberOfLines={1} className="text-[15px] leading-[20px] text-muted-foreground">{artistNames(track)}</T>
      </View>
      {duration ? <T className="text-[15px] text-muted-foreground" style={{ fontVariant: ["tabular-nums"] }}>{formatTime(track.duration)}</T> : null}
      {trailing ?? (
        <Pressable accessibilityRole="button" accessibilityLabel={`Más opciones de ${track.title}`} onPress={() => openMenu(track.id)} className="h-[44px] w-[36px] items-center justify-center active:opacity-50">
          <Icon name="ellipsis" size={20} color={c.mutedForeground} />
        </Pressable>
      )}
    </Pressable>
  );
}

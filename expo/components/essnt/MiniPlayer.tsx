import { router } from "expo-router";
import { Pressable, View } from "react-native";

import { albumOf, artistNames, getTrack } from "@/lib/catalog";
import { impact, tick } from "@/lib/haptics";
import { next, togglePlay, useStore } from "@/lib/store";
import { useThemeColors } from "@/lib/theme";

import { Cover } from "./Cover";
import { Glass } from "./Glass";
import { Icon } from "./Icon";
import { T } from "./T";
import { Explicit } from "./TrackRow";

export const MINI_HEIGHT = 64;

function Progress({ duration }: { duration: number }) {
  const c = useThemeColors();
  const position = useStore((s) => s.position);
  return (
    <View pointerEvents="none" style={{ position: "absolute", left: 30, right: 30, bottom: 0, height: 2, borderRadius: 1, overflow: "hidden" }}>
      <View style={{ width: `${Math.min(100, (position / duration) * 100)}%`, height: 2, backgroundColor: c.foreground, opacity: 0.55 }} />
    </View>
  );
}

/** The compact player: the current song in a glass capsule; a tap opens the full player. */
export function MiniPlayer() {
  const id = useStore((s) => s.queue[s.index]);
  const playing = useStore((s) => s.playing);
  const track = getTrack(id);
  if (!track) return null;
  return (
    <Pressable accessibilityRole="button" accessibilityLabel={`Abrir reproductor: ${track.title}`} onPress={() => router.push("/player")} className="active:opacity-90">
      <Glass radius={MINI_HEIGHT / 2} style={{ height: MINI_HEIGHT, flexDirection: "row", alignItems: "center", paddingLeft: 12, paddingRight: 6, gap: 10 }}>
        <Cover source={albumOf(track).cover} size={42} radius={10} />
        <View className="flex-1">
          <View className="flex-row items-center gap-[6px]">
            {track.explicit ? <Explicit /> : null}
            <T w="s" numberOfLines={1} className="flex-1 text-[16px] leading-[21px]">{track.title}</T>
          </View>
          <T numberOfLines={1} className="text-[14px] leading-[18px] text-muted-foreground">{artistNames(track)}</T>
        </View>
        <Pressable
          accessibilityRole="button"
          accessibilityLabel={playing ? "Pausar" : "Reproducir"}
          onPress={() => {
            impact();
            togglePlay();
          }}
          className="h-[48px] w-[44px] items-center justify-center active:opacity-50"
        >
          <Icon name={playing ? "pause.fill" : "play.fill"} size={28} />
        </Pressable>
        <Pressable
          accessibilityRole="button"
          accessibilityLabel="Siguiente"
          onPress={() => {
            tick();
            next();
          }}
          className="h-[48px] w-[48px] items-center justify-center active:opacity-50"
        >
          <Icon name="forward.fill" size={28} />
        </Pressable>
        <Progress duration={track.duration} />
      </Glass>
    </Pressable>
  );
}

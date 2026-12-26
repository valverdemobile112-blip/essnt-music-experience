import { router } from "expo-router";
import { useEffect } from "react";
import { Pressable, View } from "react-native";
import Animated, { useAnimatedStyle, useSharedValue, withSpring } from "react-native-reanimated";

import { albumOf, artistNames, getTrack } from "@/lib/catalog";
import { impact, tick } from "@/lib/haptics";
import { tempo } from "@/lib/motion";
import { clearSession, next, openMenu, togglePlay, useStore } from "@/lib/store";
import { useThemeColors } from "@/lib/theme";

import { Cover } from "./Cover";
import { Glass } from "./Glass";
import { Icon } from "./Icon";
import { T } from "./T";
import { Explicit } from "./TrackRow";

export const MINI_HEIGHT = 60;

function Progress({ duration }: { duration: number }) {
  const c = useThemeColors();
  const position = useStore((s) => s.position);
  const pct = duration > 0 ? Math.min(100, Math.max(0, (position / duration) * 100)) : 0;
  return (
    <View
      pointerEvents="none"
      style={{
        position: "absolute",
        left: 26,
        right: 26,
        bottom: 0,
        height: 2,
        borderRadius: 1,
        overflow: "hidden",
        backgroundColor: "rgba(128,128,136,0.16)",
      }}
    >
      <View style={{ width: `${pct}%`, height: 2, backgroundColor: c.foreground, opacity: 0.72 }} />
    </View>
  );
}

/** Compact floating Liquid Glass mini player. Completely hidden (no reserved space) when no session is active. */
export function MiniPlayer() {
  const sessionActive = useStore((s) => s.sessionActive);
  const id = useStore((s) => s.queue[s.index]);
  const playing = useStore((s) => s.playing);
  const track = getTrack(id);
  const lift = useSharedValue(0.96);

  useEffect(() => {
    if (sessionActive && track) {
      lift.value = withSpring(1, { dampingRatio: 0.82, duration: tempo.press });
    }
  }, [sessionActive, track, id, lift]);

  const anim = useAnimatedStyle(() => ({
    transform: [{ scale: lift.value }],
  }));

  if (!sessionActive || !track) return null;

  return (
    <Animated.View style={anim}>
      <Pressable
        accessibilityRole="button"
        accessibilityLabel={`Abrir reproductor: ${track.title}`}
        onPress={() => router.push("/player")}
        onLongPress={() => {
          tick();
          openMenu(track.id);
        }}
        className="active:opacity-90"
      >
        <Glass
          radius={MINI_HEIGHT / 2}
          style={{
            height: MINI_HEIGHT,
            flexDirection: "row",
            alignItems: "center",
            paddingLeft: 10,
            paddingRight: 4,
            gap: 10,
          }}
        >
          <Cover source={albumOf(track).cover} size={42} radius={11} />
          <View className="flex-1">
            <View className="flex-row items-center gap-[5px]">
              {track.explicit ? <Explicit /> : null}
              <T w="s" numberOfLines={1} className="flex-1 text-[15px] leading-[19px]">
                {track.title}
              </T>
            </View>
            <T numberOfLines={1} className="text-[13px] leading-[17px] text-muted-foreground">
              {artistNames(track)}
            </T>
          </View>
          <Pressable
            accessibilityRole="button"
            accessibilityLabel={playing ? "Pausar" : "Reproducir"}
            hitSlop={6}
            onPress={() => {
              impact();
              togglePlay();
            }}
            className="h-[44px] w-[40px] items-center justify-center active:opacity-50"
          >
            <Icon name={playing ? "pause.fill" : "play.fill"} size={24} />
          </Pressable>
          <Pressable
            accessibilityRole="button"
            accessibilityLabel="Siguiente"
            hitSlop={6}
            onPress={() => {
              tick();
              next();
            }}
            className="h-[44px] w-[38px] items-center justify-center active:opacity-50"
          >
            <Icon name="forward.fill" size={24} />
          </Pressable>
          <Pressable
            accessibilityRole="button"
            accessibilityLabel="Cerrar reproductor"
            hitSlop={6}
            onPress={() => {
              tick();
              clearSession();
            }}
            className="h-[36px] w-[28px] items-center justify-center pr-[2px] opacity-45 active:opacity-90"
          >
            <Icon name="xmark" size={14} />
          </Pressable>
          <Progress duration={track.duration} />
        </Glass>
      </Pressable>
    </Animated.View>
  );
}

import { LinearGradient } from "expo-linear-gradient";
import { router } from "expo-router";
import type { ReactNode } from "react";
import { FlatList, Pressable, useWindowDimensions, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { mix, totalLabel, type Track } from "@/lib/catalog";
import { impact } from "@/lib/haptics";
import { playTracks, shufflePlay } from "@/lib/store";
import { useAppColorScheme, useThemeColors } from "@/lib/theme";

import { Icon } from "./Icon";
import { DockedMini, Empty, GlassIcon, useStackClearance } from "./parts";
import { T } from "./T";
import { TrackRow } from "./TrackRow";

type Action = { icon: string; label: string; onPress: () => void };

/** A playlist or an album: artwork to the edges, fading into a ground that takes the record's colour. */
export function Collection({ title, byline, onByline, kind, tint, hero, tracks, source, top, side, emptyBody }: {
  title: string; byline: string; onByline?: () => void; kind: string; tint: string; hero: ReactNode; tracks: Track[]; source: string; top?: Action; side?: Action; emptyBody: string;
}) {
  const insets = useSafeAreaInsets();
  const { width } = useWindowDimensions();
  const c = useThemeColors();
  const dark = useAppColorScheme() === "dark";
  const bottom = useStackClearance();
  const ground = dark ? mix(tint, "#060607", 0.78) : mix(tint, "#ffffff", 0.86);
  const clear = `${ground}00`;
  const ids = tracks.map((x) => x.id);
  const heroSize = Math.min(width, 640);
  const circle = { width: 56, height: 56, borderRadius: 28, alignItems: "center", justifyContent: "center", borderWidth: 1, borderColor: dark ? "rgba(244,242,238,0.14)" : "rgba(10,10,11,0.08)", backgroundColor: dark ? "rgba(244,242,238,0.08)" : "rgba(255,255,255,0.7)" } as const;

  const header = (
    <View>
      <View style={{ width: heroSize, height: heroSize * 0.88, alignSelf: "center", overflow: "hidden" }}>
        {hero}
        <LinearGradient colors={[clear, ground]} style={{ position: "absolute", left: 0, right: 0, bottom: 0, height: "46%" }} />
      </View>
      <View className="items-center px-margin" style={{ marginTop: -28 }}>
        <T w="s" className="text-center text-[28px] leading-[34px]">{title}</T>
        <Pressable accessibilityRole={onByline ? "button" : "text"} disabled={!onByline} onPress={onByline} className="min-h-[32px] justify-center active:opacity-50">
          <T className="text-center text-[20px] leading-[26px] text-muted-foreground">{byline}</T>
        </Pressable>
        <T w="m" className="text-center text-[14px] leading-[18px] text-muted-foreground">{kind} · {tracks.length} {tracks.length === 1 ? "pista" : "pistas"}{tracks.length ? ` · ${totalLabel(ids)}` : ""}</T>
      </View>
      <View className="flex-row items-center justify-center gap-inset px-margin pb-inset pt-margin">
        <Pressable accessibilityRole="button" accessibilityLabel="Reproducir en aleatorio" disabled={!ids.length} onPress={() => { impact(); shufflePlay(ids, source); }} className="active:opacity-60" style={circle}>
          <Icon name="shuffle" size={22} />
        </Pressable>
        <Pressable accessibilityRole="button" disabled={!ids.length} onPress={() => { impact(); playTracks(ids, 0, source); }} className="min-h-[56px] flex-1 flex-row items-center justify-center gap-stack rounded-full bg-primary active:opacity-80" style={{ maxWidth: 240, opacity: ids.length ? 1 : 0.4 }}>
          <Icon name="play.fill" size={20} color={c.primaryForeground} />
          <T w="s" className="text-[18px] text-primary-foreground">Reproducir</T>
        </Pressable>
        {side ? (
          <Pressable accessibilityRole="button" accessibilityLabel={side.label} onPress={() => { impact(); side.onPress(); }} className="active:opacity-60" style={circle}>
            <Icon name={side.icon} size={22} />
          </Pressable>
        ) : <View style={{ width: 56 }} />}
      </View>
    </View>
  );

  return (
    <View style={{ flex: 1, backgroundColor: ground }}>
      <FlatList
        data={tracks}
        keyExtractor={(x) => x.id}
        showsVerticalScrollIndicator={false}
        ListHeaderComponent={header}
        ListEmptyComponent={<Empty icon="music.note" title="Lista vacía" body={emptyBody} action="Explorar música" onAction={() => router.navigate("/explore")} />}
        ItemSeparatorComponent={() => <View className="h-hairline bg-border" style={{ marginLeft: 84, opacity: 0.7 }} />}
        contentContainerStyle={{ paddingBottom: bottom }}
        renderItem={({ item, index }) => (
          <View className="px-margin"><TrackRow track={item} duration onPress={() => playTracks(ids, index, source)} /></View>
        )}
      />
      <View pointerEvents="box-none" style={{ position: "absolute", top: insets.top + 8, left: 16, right: 16, flexDirection: "row", justifyContent: "space-between" }}>
        <GlassIcon name="chevron.left" label="Atrás" onPress={() => router.back()} />
        {top ? <GlassIcon name={top.icon} label={top.label} onPress={top.onPress} /> : null}
      </View>
      <DockedMini />
    </View>
  );
}

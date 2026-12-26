import { LinearGradient } from "expo-linear-gradient";
import { router } from "expo-router";
import { ScrollView, View } from "react-native";

import { Cover } from "@/components/essnt/Cover";
import { onArt } from "@/components/essnt/ink";
import { Logo } from "@/components/essnt/Logo";
import { DockedMini, Empty, SectionTitle, useStackClearance } from "@/components/essnt/parts";
import { T } from "@/components/essnt/T";
import { TrackRow } from "@/components/essnt/TrackRow";
import { artists, getAlbum, getGenre, getTrack, miles } from "@/lib/catalog";
import { playTracks, useStore } from "@/lib/store";
import { useThemeColors } from "@/lib/theme";

const week = [{ d: "L", m: 42 }, { d: "M", m: 65 }, { d: "X", m: 30 }, { d: "J", m: 88 }, { d: "V", m: 54 }, { d: "S", m: 96 }, { d: "D", m: 71 }];

export default function ReplayScreen() {
  const c = useThemeColors();
  const bottom = useStackClearance();
  const seconds = useStore((s) => s.seconds);
  const history = useStore((s) => s.history);
  const followed = useStore((s) => s.followed);
  const sample = useStore((s) => s.sample);
  if (!history.length && !followed.length) {
    return <View className="flex-1 justify-center bg-background"><Empty icon="chart.bar" title="Tu Replay está por empezar" body="Escucha música y aquí verás tus minutos, artistas y canciones del año." action="Explorar música" onAction={() => router.navigate("/explore")} /></View>;
  }
  // Each artist's share: how many of the recent plays are theirs, followed artists first.
  const plays = (id: string) => history.filter((h) => getTrack(h.id)?.artistIds.includes(id)).length;
  const ranked = [...artists].sort((a, b) => plays(b.id) - plays(a.id) || Number(followed.includes(b.id)) - Number(followed.includes(a.id))).slice(0, 5);
  const most = Math.max(1, ...ranked.map((a) => plays(a.id)));
  const songs = history.slice(0, 5).map((h) => getTrack(h.id)).filter((x) => x !== undefined);
  const genre = getGenre(ranked[0]?.genre);
  const peak = Math.max(...week.map((w) => w.m));
  return (
    <View className="flex-1 bg-background">
      <ScrollView contentInsetAdjustmentBehavior="automatic" showsVerticalScrollIndicator={false} contentContainerStyle={{ paddingBottom: bottom }}>
        <LinearGradient colors={["#34343a", "#17171a", "#060607"]} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={{ marginHorizontal: 20, marginTop: 8, borderRadius: 28, padding: 20, gap: 32 }}>
          <View className="flex-row items-start justify-between">
            <T w="m" className="text-[13px]" style={{ color: onArt.dim, letterSpacing: 1.6 }}>REPLAY 2026</T>
            <Logo size={24} color={onArt.fg} />
          </View>
          <View>
            <T w="b" className="text-[64px] leading-[74px]" style={{ color: onArt.fg, fontVariant: ["tabular-nums"] }}>{miles(seconds / 60)}</T>
            <T w="m" className="text-[15px]" style={{ color: onArt.dim }}>minutos de música este año</T>
          </View>
          <View className="flex-row items-end gap-stack" style={{ height: 96 }}>
            {week.map((w) => (
              <View key={w.d} className="flex-1 items-center gap-inline" accessibilityLabel={`${w.d}: ${w.m} minutos`}>
                <View style={{ width: "100%", height: (w.m / peak) * 72, borderRadius: 6, backgroundColor: w.m === peak ? onArt.fg : onArt.faint }} />
                <T className="text-[12px] leading-[16px]" style={{ color: onArt.dim }}>{w.d}</T>
              </View>
            ))}
          </View>
        </LinearGradient>
        {sample ? <T className="px-margin pt-stack text-[13px] text-muted-foreground">Resumen con datos de ejemplo.</T> : null}

        <SectionTitle title="Tus artistas" />
        <View className="gap-item px-margin">
          {ranked.map((a, i) => (
            <View key={a.id} className="flex-row items-center gap-item">
              <T w="s" className="w-[20px] text-center text-muted-foreground">{i + 1}</T>
              <Cover source={getAlbum(a.albumId)?.cover ?? 0} size={48} radius={24} />
              <View className="flex-1 gap-[6px]">
                <T w="m" className="text-[17px] leading-[22px]">{a.name}</T>
                <View className="h-[6px] overflow-hidden rounded-full bg-secondary">
                  <View style={{ width: `${Math.max(8, (plays(a.id) / most) * 100)}%`, height: 6, backgroundColor: c.foreground }} />
                </View>
              </View>
            </View>
          ))}
        </View>

        {genre ? (
          <>
            <SectionTitle title="Tu género" />
            <View className="mx-margin justify-end rounded-hero p-margin" style={{ height: 120, backgroundColor: genre.tint }}>
              <T className="text-[14px]" style={{ color: onArt.dim }}>Lo que más sonó</T>
              <T w="b" className="text-[34px] leading-[40px]" style={{ color: onArt.fg }}>{genre.name}</T>
            </View>
          </>
        ) : null}

        {songs.length ? (
          <>
            <SectionTitle title="Tus canciones" />
            <View className="px-margin">
              {songs.map((track, i) => <TrackRow key={track.id} track={track} rank={i + 1} onPress={() => playTracks(songs.map((x) => x.id), i, "Replay")} />)}
            </View>
          </>
        ) : null}
      </ScrollView>
      <DockedMini />
    </View>
  );
}

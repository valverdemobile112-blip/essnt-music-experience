import { Image } from "expo-image";
import { LinearGradient } from "expo-linear-gradient";
import { router } from "expo-router";
import { StatusBar } from "expo-status-bar";
import { useEffect, useState } from "react";
import { Pressable, Share, StyleSheet, View } from "react-native";
import Animated, { FadeInDown, ZoomIn } from "react-native-reanimated";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { Cover } from "@/components/essnt/Cover";
import { Icon } from "@/components/essnt/Icon";
import { onArt } from "@/components/essnt/ink";
import { Logo } from "@/components/essnt/Logo";
import { Empty } from "@/components/essnt/parts";
import { T } from "@/components/essnt/T";
import { albumOf, albums, artistNames, artists, getAlbum, getGenre, getTrack, miles } from "@/lib/catalog";
import { impact, tick } from "@/lib/haptics";
import { playTracks, useStore } from "@/lib/store";

const week = [
  { d: "L", m: 42 },
  { d: "M", m: 65 },
  { d: "X", m: 30 },
  { d: "J", m: 88 },
  { d: "V", m: 54 },
  { d: "S", m: 96 },
  { d: "D", m: 71 },
];

const STORY_MS = 5500;

function isReplaySeason(): boolean {
  const now = new Date();
  const m = now.getMonth();
  const d = now.getDate();
  return m === 11 || (m === 0 && d === 1);
}

export default function ReplayScreen() {
  const insets = useSafeAreaInsets();
  const seconds = useStore((s) => s.seconds);
  const history = useStore((s) => s.history);
  const followed = useStore((s) => s.followed);
  const user = useStore((s) => s.user);
  const sample = useStore((s) => s.sample);

  const [slide, setSlide] = useState(0);
  const [paused, setPaused] = useState(false);

  const season = isReplaySeason();
  const year = season ? 2026 : 2025;
  const totalSlides = 10;

  useEffect(() => {
    if (paused || (!history.length && !followed.length)) return;
    const timer = setTimeout(() => {
      setSlide((s) => (s + 1 < totalSlides ? s + 1 : s));
    }, STORY_MS);
    return () => clearTimeout(timer);
  }, [slide, paused, history.length, followed.length]);

  if (!history.length && !followed.length) {
    return (
      <View className="flex-1 justify-center bg-background">
        <Empty
          icon="chart.bar"
          title="Tu Replay está por empezar"
          body="Escucha música y aquí verás tus escenas cinematográficas con tus minutos, artistas y canciones del año."
          action="Explorar música"
          onAction={() => router.navigate("/explore")}
        />
      </View>
    );
  }

  const plays = (id: string) => history.filter((h) => getTrack(h.id)?.artistIds.includes(id)).length;
  const rankedArtists = [...artists]
    .sort((a, b) => plays(b.id) - plays(a.id) || Number(followed.includes(b.id)) - Number(followed.includes(a.id)))
    .slice(0, 5);
  const songs = history.slice(0, 5).map((h) => getTrack(h.id)).filter((x) => x !== undefined);
  const topSong = songs[0];
  const topArtist = rankedArtists[0];
  const topAlbum = topSong ? albumOf(topSong) : albums[0];
  const topGenre = topArtist ? getGenre(topArtist.genre) : undefined;
  const minutes = Math.round(seconds / 60);
  const peak = Math.max(...week.map((w) => w.m));

  const gradients: readonly (readonly [string, string, string])[] = [
    ["#121d9c", "#3a1596", "#05050a"],
    ["#1a0d47", "#4f1fc4", "#06050c"],
    [topSong ? albumOf(topSong).tint : "#7a1c4d", "#1e1233", "#050508"],
    ["#0c2a42", "#1c3f80", "#05060a"],
    ["#3b1236", "#7a1c4d", "#07050a"],
    [topAlbum.tint, "#181822", "#060609"],
    [topGenre?.tint ?? "#1b4650", "#111827", "#050507"],
    ["#144240", "#1b4650", "#06090a"],
    ["#2a174f", "#141028", "#050508"],
    ["#1c2ed9", "#2a0e6b", "#050509"],
  ];

  const shareSummary = () => {
    impact();
    void Share.share({
      message: `Mi ESSNT REPLAY’${String(year).slice(-2)}: ${miles(minutes)} minutos escuchados. Top canción: ${topSong?.title ?? "—"}. Top artista: ${topArtist?.name ?? "—"}.`,
    }).catch(() => {});
  };

  const renderScene = () => {
    switch (slide) {
      case 0:
        return (
          <Animated.View key="s0" entering={FadeInDown.duration(500)} className="flex-1 items-center justify-center gap-item px-group">
            <Logo size={64} color="#ffffff" />
            <T w="m" className="text-[13px]" style={{ color: "rgba(255,255,255,0.72)", letterSpacing: 3 }}>
              {season ? `EDICIÓN OFICIAL · ${year}` : `ARCHIVO REPLAY ${year}`}
            </T>
            <T w="b" className="text-center text-[46px] leading-[52px]" style={{ color: "#ffffff" }}>
              REPLAY’{String(year).slice(-2)}
            </T>
            <T className="text-center text-[17px] leading-[24px]" style={{ color: "rgba(255,255,255,0.8)" }}>
              {season
                ? `${user?.name ?? "Tu año musical"}, en una experiencia audiovisual.`
                : "La nueva edición anual se abre el 1 de diciembre. Aquí tienes tu resumen anterior."}
            </T>
          </Animated.View>
        );
      case 1:
        return (
          <Animated.View key="s1" entering={ZoomIn.duration(420)} className="flex-1 items-center justify-center gap-stack px-group">
            <T w="m" className="text-[14px]" style={{ color: onArt.dim, letterSpacing: 2 }}>MINUTOS ESCUCHADOS</T>
            <T w="b" className="text-[76px] leading-[84px]" style={{ color: "#ffffff", fontVariant: ["tabular-nums"] }}>
              {miles(minutes)}
            </T>
            <T className="text-center text-[17px]" style={{ color: "rgba(255,255,255,0.82)" }}>
              {Math.round(minutes / 60)} horas de música en tu historia real de ESSNT.
            </T>
          </Animated.View>
        );
      case 2:
        return (
          <Animated.View key="s2" entering={FadeInDown.duration(480)} className="flex-1 items-center justify-center gap-inset px-group">
            <T w="m" className="text-[13px]" style={{ color: onArt.dim, letterSpacing: 2 }}>TU CANCIÓN #1</T>
            {topSong ? (
              <>
                <Cover source={albumOf(topSong).cover} size={220} radius={26} />
                <View className="items-center gap-[4px]">
                  <T w="b" className="text-center text-[32px] leading-[38px]" style={{ color: "#ffffff" }}>{topSong.title}</T>
                  <T className="text-center text-[18px]" style={{ color: onArt.dim }}>{artistNames(topSong)}</T>
                </View>
              </>
            ) : null}
          </Animated.View>
        );
      case 3:
        return (
          <Animated.View key="s3" entering={FadeInDown.duration(420)} className="flex-1 justify-center gap-item px-margin">
            <T w="b" className="pb-stack text-[32px] leading-[38px]" style={{ color: "#ffffff" }}>Canciones más escuchadas</T>
            {songs.map((track, i) => (
              <View key={track.id} className="flex-row items-center gap-item rounded-card p-item" style={{ backgroundColor: "rgba(255,255,255,0.1)" }}>
                <T w="b" className="w-[24px] text-center text-[20px]" style={{ color: "#ffffff" }}>{i + 1}</T>
                <Cover source={albumOf(track).cover} size={48} radius={10} />
                <View className="flex-1">
                  <T w="s" numberOfLines={1} className="text-[16px]" style={{ color: "#ffffff" }}>{track.title}</T>
                  <T numberOfLines={1} className="text-[13px]" style={{ color: onArt.dim }}>{artistNames(track)}</T>
                </View>
              </View>
            ))}
          </Animated.View>
        );
      case 4:
        return (
          <Animated.View key="s4" entering={FadeInDown.duration(420)} className="flex-1 justify-center gap-item px-margin">
            <T w="b" className="pb-stack text-[32px] leading-[38px]" style={{ color: "#ffffff" }}>Tus artistas favoritos</T>
            {rankedArtists.map((a, i) => (
              <View key={a.id} className="flex-row items-center gap-item">
                <T w="b" className="w-[22px] text-center text-[18px]" style={{ color: onArt.dim }}>{i + 1}</T>
                <Cover source={getAlbum(a.albumId)?.cover ?? 0} size={50} radius={25} />
                <View className="flex-1">
                  <T w="s" className="text-[18px]" style={{ color: "#ffffff" }}>{a.name}</T>
                  <T className="text-[13px]" style={{ color: onArt.dim }}>{plays(a.id)} reproducciones recientes</T>
                </View>
              </View>
            ))}
          </Animated.View>
        );
      case 5:
        return (
          <Animated.View key="s5" entering={ZoomIn.duration(440)} className="flex-1 items-center justify-center gap-inset px-group">
            <T w="m" className="text-[13px]" style={{ color: onArt.dim, letterSpacing: 2 }}>ÁLBUM DESTACADO</T>
            <Cover source={topAlbum.cover} size={230} radius={24} />
            <T w="b" className="text-center text-[32px] leading-[38px]" style={{ color: "#ffffff" }}>{topAlbum.title}</T>
            <T className="text-center text-[16px]" style={{ color: onArt.dim }}>{topAlbum.kind} · {topAlbum.year}</T>
          </Animated.View>
        );
      case 6:
        return (
          <Animated.View key="s6" entering={FadeInDown.duration(440)} className="flex-1 items-center justify-center gap-item px-group">
            <T w="m" className="text-[13px]" style={{ color: onArt.dim, letterSpacing: 2 }}>GÉNERO PREDOMINANTE</T>
            <T w="b" className="text-center text-[54px] leading-[62px]" style={{ color: "#ffffff" }}>
              {topGenre?.name ?? "Urbano"}
            </T>
            <T className="text-center text-[17px]" style={{ color: "rgba(255,255,255,0.78)" }}>
              El sonido que marcó tu año musical.
            </T>
          </Animated.View>
        );
      case 7:
        return (
          <Animated.View key="s7" entering={FadeInDown.duration(440)} className="flex-1 items-center justify-center gap-item px-group">
            <Icon name="sparkles" size={44} color="#ffffff" />
            <T w="b" className="text-center text-[36px] leading-[42px]" style={{ color: "#ffffff" }}>
              Descubrimientos del año
            </T>
            <T className="text-center text-[17px] leading-[25px]" style={{ color: "rgba(255,255,255,0.82)" }}>
              Exploraste {new Set(history.map((h) => h.id)).size} pistas distintas y seguiste a {followed.length} artistas.
            </T>
          </Animated.View>
        );
      case 8:
        return (
          <Animated.View key="s8" entering={FadeInDown.duration(440)} className="flex-1 justify-center gap-group px-margin">
            <View>
              <T w="m" className="text-[13px]" style={{ color: onArt.dim, letterSpacing: 2 }}>MOMENTOS MUSICALES</T>
              <T w="b" className="pt-stack text-[34px] leading-[40px]" style={{ color: "#ffffff" }}>Tu ritmo semanal</T>
            </View>
            <View className="flex-row items-end gap-stack" style={{ height: 180 }}>
              {week.map((w) => (
                <View key={w.d} className="flex-1 items-center gap-stack">
                  <View
                    style={{
                      width: "100%",
                      height: (w.m / peak) * 145,
                      borderRadius: 10,
                      backgroundColor: w.m === peak ? "#ffffff" : "rgba(255,255,255,0.28)",
                    }}
                  />
                  <T w="s" className="text-[14px]" style={{ color: "#ffffff" }}>{w.d}</T>
                </View>
              ))}
            </View>
          </Animated.View>
        );
      default:
        return (
          <Animated.View key="s9" entering={FadeInDown.duration(480)} className="flex-1 justify-center gap-margin px-margin">
            <View className="rounded-hero p-margin" style={{ backgroundColor: "rgba(255,255,255,0.12)", borderWidth: 1, borderColor: "rgba(255,255,255,0.2)", gap: 20 }}>
              <View className="flex-row items-center justify-between">
                <T w="b" className="text-[14px]" style={{ color: "#ffffff", letterSpacing: 1.6 }}>ESSNT REPLAY’{String(year).slice(-2)}</T>
                <Logo size={22} color="#ffffff" />
              </View>
              <View className="flex-row items-center gap-item">
                {topSong ? <Cover source={albumOf(topSong).cover} size={68} radius={14} /> : null}
                <View className="flex-1">
                  <T w="b" className="text-[32px] leading-[36px]" style={{ color: "#ffffff", fontVariant: ["tabular-nums"] }}>{miles(minutes)} min</T>
                  <T className="text-[15px]" style={{ color: onArt.dim }}>Top: {topArtist?.name ?? "—"} · {topGenre?.name ?? "—"}</T>
                </View>
              </View>
              {sample ? <T className="text-[12px]" style={{ color: onArt.dim }}>Resumen con registros locales actuales.</T> : null}
            </View>
            <View className="gap-item">
              <Pressable accessibilityRole="button" onPress={shareSummary} className="min-h-[52px] flex-row items-center justify-center gap-stack rounded-full bg-white active:opacity-80">
                <Icon name="square.and.arrow.up" size={20} color="#08080a" />
                <T w="s" className="text-[16px]" style={{ color: "#08080a" }}>Compartir resumen</T>
              </Pressable>
              <Pressable
                accessibilityRole="button"
                onPress={() => {
                  if (songs.length) playTracks(songs.map((x) => x.id), 0, `Replay ${year}`);
                  router.push("/player");
                }}
                className="min-h-[48px] items-center justify-center rounded-full active:opacity-75"
                style={{ backgroundColor: "rgba(255,255,255,0.16)" }}
              >
                <T w="s" className="text-[15px]" style={{ color: "#ffffff" }}>Reproducir mi Replay</T>
              </Pressable>
              <Pressable accessibilityRole="button" onPress={() => setSlide(0)} className="min-h-[40px] items-center justify-center active:opacity-60">
                <T w="m" className="text-[14px]" style={{ color: onArt.dim }}>Volver a ver desde el inicio</T>
              </Pressable>
            </View>
          </Animated.View>
        );
    }
  };

  return (
    <View style={{ flex: 1, backgroundColor: "#050509" }}>
      <StatusBar style="light" />
      <LinearGradient colors={gradients[slide] ?? gradients[0]} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={StyleSheet.absoluteFill} />
      {slide === 2 && topSong ? (
        <Image source={albumOf(topSong).cover} blurRadius={40} style={[StyleSheet.absoluteFill, { opacity: 0.32 }]} />
      ) : null}

      <View style={{ flex: 1, paddingTop: insets.top + 10, paddingBottom: insets.bottom + 18 }}>
        {/* Story Progress Bars */}
        <View className="flex-row gap-[4px] px-margin pb-item">
          {Array.from({ length: totalSlides }).map((_, i) => (
            <View key={i} className="h-[3px] flex-1 overflow-hidden rounded-full" style={{ backgroundColor: "rgba(255,255,255,0.24)" }}>
              <View style={{ width: i <= slide ? "100%" : "0%", height: 3, backgroundColor: "#ffffff" }} />
            </View>
          ))}
        </View>

        {/* Top Bar */}
        <View className="flex-row items-center justify-between px-margin">
          <T w="b" className="text-[13px]" style={{ color: "rgba(255,255,255,0.8)", letterSpacing: 1.5 }}>
            {slide + 1} / {totalSlides}
          </T>
          <View className="flex-row items-center gap-stack">
            <Pressable
              accessibilityRole="button"
              accessibilityLabel={paused ? "Reanudar" : "Pausar"}
              onPress={() => {
                tick();
                setPaused((p) => !p);
              }}
              className="h-[38px] w-[38px] items-center justify-center rounded-full"
              style={{ backgroundColor: "rgba(255,255,255,0.16)" }}
            >
              <Icon name={paused ? "play.fill" : "pause.fill"} size={16} color="#ffffff" />
            </Pressable>
            <Pressable
              accessibilityRole="button"
              accessibilityLabel="Cerrar Replay"
              onPress={() => router.back()}
              className="h-[38px] w-[38px] items-center justify-center rounded-full"
              style={{ backgroundColor: "rgba(255,255,255,0.16)" }}
            >
              <Icon name="xmark" size={16} color="#ffffff" />
            </Pressable>
          </View>
        </View>

        {/* Interactive Scene */}
        <View className="flex-1">{renderScene()}</View>

        {/* Bottom prev/next controls */}
        <View className="flex-row items-center justify-between px-margin">
          <Pressable
            accessibilityRole="button"
            disabled={slide === 0}
            onPress={() => {
              tick();
              setSlide((s) => Math.max(0, s - 1));
            }}
            style={{ opacity: slide === 0 ? 0.3 : 1 }}
            className="min-h-[44px] flex-row items-center gap-inline rounded-full px-inset active:opacity-70"
          >
            <Icon name="chevron.left" size={18} color="#ffffff" />
            <T w="m" className="text-[15px]" style={{ color: "#ffffff" }}>Anterior</T>
          </Pressable>
          <Pressable
            accessibilityRole="button"
            onPress={() => {
              tick();
              if (slide + 1 < totalSlides) setSlide((s) => s + 1);
              else router.back();
            }}
            className="min-h-[44px] flex-row items-center gap-inline rounded-full px-inset active:opacity-70"
            style={{ backgroundColor: "rgba(255,255,255,0.16)" }}
          >
            <T w="s" className="text-[15px]" style={{ color: "#ffffff" }}>
              {slide + 1 < totalSlides ? "Siguiente" : "Finalizar"}
            </T>
            <Icon name="chevron.right" size={18} color="#ffffff" />
          </Pressable>
        </View>
      </View>
    </View>
  );
}

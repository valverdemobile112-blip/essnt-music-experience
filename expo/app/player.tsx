import { Image } from "expo-image";
import { LinearGradient } from "expo-linear-gradient";
import { router } from "expo-router";
import { StatusBar } from "expo-status-bar";
import { useEffect, useRef, useState } from "react";
import {
  ActivityIndicator,
  FlatList,
  Pressable,
  ScrollView,
  StyleSheet,
  useWindowDimensions,
  View,
  type GestureResponderEvent,
  type ScrollViewInstance,
} from "react-native";
import Animated, { useAnimatedStyle, useSharedValue, withSequence, withSpring } from "react-native-reanimated";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { Bar } from "@/components/essnt/Bar";
import { Cover } from "@/components/essnt/Cover";
import { Icon } from "@/components/essnt/Icon";
import { onArt } from "@/components/essnt/ink";
import { Sheet } from "@/components/essnt/Sheet";
import { T } from "@/components/essnt/T";
import {
  albumOf,
  artistNames,
  formatTime,
  getTrack,
  lyricsFor,
  mix,
  type LyricLine,
  type Track,
} from "@/lib/catalog";
import { impact, tick } from "@/lib/haptics";
import { tempo } from "@/lib/motion";
import { getLyricsCached } from "@/lib/music-api";
import {
  cycleRepeat,
  getSetting,
  jumpTo,
  moveQueueItem,
  next,
  openMenu,
  previous,
  removeFromQueue,
  seek,
  setPlaybackRate,
  setSleep,
  setVolume,
  toggleAutoplay,
  toggleLike,
  togglePlay,
  toggleShuffle,
  useStore,
} from "@/lib/store";
import { useThemeColors } from "@/lib/theme";

type Mode = "cover" | "lyrics" | "queue";
type LyricsSource = { synced: LyricLine[] | null; plain: string | null; origin: "api" | "sample" | "none" };

const SPEEDS = [0.75, 1, 1.25, 1.5, 2] as const;
const SLEEP_STEPS = [null, 15, 30, 45, 60] as const;

function Badge() {
  return (
    <View
      accessibilityLabel="Explícito"
      style={{
        width: 17,
        height: 17,
        borderRadius: 4,
        backgroundColor: onArt.faint,
        alignItems: "center",
        justifyContent: "center",
      }}
    >
      <T w="b" className="text-[10px] leading-[14px]" style={{ color: onArt.deep }}>E</T>
    </View>
  );
}

function Round({ name, label, onPress, active = false }: { name: string; label: string; onPress: () => void; active?: boolean }) {
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={label}
      accessibilityState={{ selected: active }}
      onPress={onPress}
      className="active:opacity-60"
      style={{
        width: 44,
        height: 44,
        borderRadius: 22,
        backgroundColor: active ? onArt.faint : "rgba(255,255,255,0.14)",
        borderWidth: 1,
        borderColor: "rgba(255,255,255,0.18)",
        alignItems: "center",
        justifyContent: "center",
      }}
    >
      <Icon name={name} size={20} color={onArt.fg} />
    </Pressable>
  );
}

function Star({ id }: { id: string }) {
  const liked = useStore((s) => s.liked.includes(id));
  const scale = useSharedValue(1);
  const style = useAnimatedStyle(() => ({ transform: [{ scale: scale.value }] }));
  return (
    <Animated.View style={style}>
      <Round
        name={liked ? "star.fill" : "star"}
        label={liked ? "Quitar de favoritas" : "Guardar en favoritas"}
        active={liked}
        onPress={() => {
          impact();
          scale.value = withSequence(
            withSpring(1.26, { dampingRatio: 0.55, duration: 150 }),
            withSpring(1, { dampingRatio: 0.72, duration: tempo.press }),
          );
          toggleLike(id);
        }}
      />
    </Animated.View>
  );
}

function Scrubber({ duration }: { duration: number }) {
  const position = useStore((s) => s.position);
  return (
    <View>
      <Bar
        label="Progreso de la canción"
        value={duration > 0 ? position / duration : 0}
        onChange={(v) => seek(v * duration)}
        fill={onArt.fg}
        track="rgba(255,255,255,0.22)"
      />
      <View className="flex-row justify-between">
        <T className="text-[12px] leading-[16px]" style={{ color: onArt.dim, fontVariant: ["tabular-nums"] }}>
          {formatTime(position)}
        </T>
        <T className="text-[12px] leading-[16px]" style={{ color: onArt.dim, fontVariant: ["tabular-nums"] }}>
          -{formatTime(Math.max(0, duration - position))}
        </T>
      </View>
    </View>
  );
}

function useLiveLyrics(track: Track | undefined) {
  const [data, setData] = useState<LyricsSource>({ synced: null, plain: null, origin: "none" });
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!track) {
      setData({ synced: null, plain: null, origin: "none" });
      return;
    }
    let alive = true;
    const sample = lyricsFor(track.id);
    if (sample) {
      setData({ synced: sample, plain: null, origin: "sample" });
    } else {
      setData({ synced: null, plain: null, origin: "none" });
    }
    setLoading(true);
    const artist = artistNames(track).split(",")[0]?.trim() ?? "";
    getLyricsCached(track.title, artist).then((res) => {
      if (!alive) return;
      setLoading(false);
      if (res.ok && (res.data.synced?.length || res.data.plain)) {
        setData({
          synced: res.data.synced?.length ? res.data.synced : null,
          plain: res.data.plain,
          origin: "api",
        });
      }
    });
    return () => {
      alive = false;
    };
  }, [track?.id, track?.title]);

  return { ...data, loading };
}

function LyricsView({ data }: { data: LyricsSource & { loading: boolean } }) {
  const position = useStore((s) => s.position);
  const size = useStore((s) => getSetting("accesibilidad", "tamanoLetra", s.settings));
  const scroller = useRef<ScrollViewInstance>(null);
  const offsets = useRef<number[]>([]);
  const lines = data.synced;
  const active = lines ? lines.reduce((found, line, i) => (line.at <= position ? i : found), -1) : -1;
  const fontSize = size === "s" ? 23 : size === "l" ? 34 : 28;

  useEffect(() => {
    const y = offsets.current[active];
    if (y !== undefined) scroller.current?.scrollTo({ y: Math.max(0, y - 36), animated: true });
  }, [active]);

  if (data.loading && !lines && !data.plain) {
    return (
      <View className="flex-1 items-center justify-center gap-item">
        <ActivityIndicator color={onArt.fg} />
        <T className="text-[15px]" style={{ color: onArt.dim }}>Buscando letras sincronizadas…</T>
      </View>
    );
  }

  if (!lines && data.plain) {
    return (
      <ScrollView showsVerticalScrollIndicator={false} contentContainerStyle={{ paddingTop: 12, paddingBottom: 100 }}>
        <T w="s" style={{ fontSize: fontSize - 6, lineHeight: (fontSize - 6) * 1.45, color: onArt.fg }}>
          {data.plain}
        </T>
        <T className="pt-inset text-[12px]" style={{ color: onArt.dim }}>Letras desde lrclib.net (sin sincronización)</T>
      </ScrollView>
    );
  }

  if (!lines) {
    return (
      <View className="flex-1 items-center justify-center gap-item px-group">
        <Icon name="quote.bubble" size={34} color={onArt.dim} />
        <T w="s" className="text-center text-[22px] leading-[28px]" style={{ color: onArt.fg }}>Letra no disponible</T>
        <T className="text-center text-[15px] leading-[21px]" style={{ color: onArt.dim }}>
          No encontramos letras en lrclib para esta pista todavía.
        </T>
      </View>
    );
  }

  return (
    <ScrollView ref={scroller} showsVerticalScrollIndicator={false} contentContainerStyle={{ paddingTop: 12, paddingBottom: 110 }}>
      {lines.map((line, i) => {
        const isCurrent = i === active;
        return (
          <Pressable
            key={`${line.at}-${i}`}
            accessibilityRole="button"
            accessibilityLabel={line.text}
            onLayout={(e) => (offsets.current[i] = e.nativeEvent.layout.y)}
            onPress={() => seek(line.at)}
            className="py-stack active:opacity-75"
          >
            <T
              w="b"
              style={{
                fontSize,
                lineHeight: fontSize * 1.24,
                color: isCurrent ? "#ffffff" : "rgba(255,255,255,0.34)",
              }}
            >
              {line.text}
            </T>
          </Pressable>
        );
      })}
      <T className="pt-inset text-[12px]" style={{ color: onArt.dim }}>
        {data.origin === "api" ? "Letras sincronizadas · lrclib.net" : "Letra sincronizada de muestra · ESSNT MUSIC"}
      </T>
    </ScrollView>
  );
}

function QueueView() {
  const queue = useStore((s) => s.queue);
  const index = useStore((s) => s.index);
  const source = useStore((s) => s.source);
  const autoplay = useStore((s) => s.autoplay);
  const [editing, setEditing] = useState(false);
  const upcoming = queue.slice(index + 1);
  return (
    <View className="flex-1">
      <View className="min-h-[44px] flex-row items-center justify-between">
        <T w="s" className="text-[22px] leading-[28px]" style={{ color: onArt.fg }}>Cola inteligente</T>
        {upcoming.length ? (
          <Pressable accessibilityRole="button" onPress={() => setEditing(!editing)} className="min-h-[40px] justify-center active:opacity-60">
            <T w="m" className="text-[16px]" style={{ color: onArt.dim }}>{editing ? "Listo" : "Editar"}</T>
          </Pressable>
        ) : null}
      </View>
      <T className="pb-stack text-[14px] leading-[19px]" style={{ color: onArt.dim }}>A continuación de: {source}</T>
      <FlatList
        data={upcoming}
        keyExtractor={(id, i) => `${id}-${i}`}
        showsVerticalScrollIndicator={false}
        ListEmptyComponent={
          <T className="pt-inset text-[15px] leading-[21px]" style={{ color: onArt.dim }}>
            {autoplay ? "Al terminar seguirá con música parecida." : "No hay más canciones en la cola."}
          </T>
        }
        renderItem={({ item, index: i }) => {
          const track = getTrack(item);
          if (!track) return null;
          const realIndex = index + 1 + i;
          return (
            <Pressable
              accessibilityRole="button"
              onPress={() => (editing ? undefined : jumpTo(realIndex))}
              className="min-h-[58px] flex-row items-center gap-item active:opacity-65"
            >
              <Cover source={albumOf(track).cover} size={44} radius={8} />
              <View className="flex-1">
                <View className="flex-row items-center gap-[5px]">
                  {track.explicit ? <Badge /> : null}
                  <T w="m" numberOfLines={1} className="flex-1 text-[16px] leading-[21px]" style={{ color: onArt.fg }}>
                    {track.title}
                  </T>
                </View>
                <T numberOfLines={1} className="text-[13px] leading-[18px]" style={{ color: onArt.dim }}>
                  {artistNames(track)}
                </T>
              </View>
              {editing ? (
                <View className="flex-row items-center gap-[2px]">
                  <Pressable
                    accessibilityRole="button"
                    accessibilityLabel="Subir"
                    disabled={i === 0}
                    onPress={() => {
                      tick();
                      moveQueueItem(realIndex, realIndex - 1);
                    }}
                    style={{ opacity: i === 0 ? 0.3 : 1 }}
                    className="h-[36px] w-[32px] items-center justify-center"
                  >
                    <Icon name="chevron.up" size={18} color={onArt.fg} />
                  </Pressable>
                  <Pressable
                    accessibilityRole="button"
                    accessibilityLabel="Bajar"
                    disabled={i === upcoming.length - 1}
                    onPress={() => {
                      tick();
                      moveQueueItem(realIndex, realIndex + 1);
                    }}
                    style={{ opacity: i === upcoming.length - 1 ? 0.3 : 1 }}
                    className="h-[36px] w-[32px] items-center justify-center"
                  >
                    <Icon name="chevron.down" size={18} color={onArt.fg} />
                  </Pressable>
                  <Pressable
                    accessibilityRole="button"
                    accessibilityLabel={`Quitar ${track.title}`}
                    onPress={() => {
                      tick();
                      removeFromQueue(realIndex);
                    }}
                    className="h-[36px] w-[34px] items-center justify-center"
                  >
                    <Icon name="minus.circle.fill" size={20} color={onArt.fg} />
                  </Pressable>
                </View>
              ) : null}
            </Pressable>
          );
        }}
      />
    </View>
  );
}

export default function Player() {
  const insets = useSafeAreaInsets();
  const { height } = useWindowDimensions();
  const c = useThemeColors();
  const id = useStore((s) => s.queue[s.index]);
  const playing = useStore((s) => s.playing);
  const position = useStore((s) => s.position);
  const source = useStore((s) => s.source);
  const volume = useStore((s) => s.volume);
  const shuffle = useStore((s) => s.shuffle);
  const repeat = useStore((s) => s.repeat);
  const autoplay = useStore((s) => s.autoplay);
  const playbackRate = useStore((s) => s.playbackRate);
  const sleepAt = useStore((s) => s.sleepAt);
  const tinted = useStore((s) => getSetting("apariencia", "fondo", s.settings)) !== false;
  const breathes = useStore((s) => getSetting("apariencia", "portadaAnimada", s.settings)) !== false;
  const wifi = useStore((s) => getSetting("calidad", "wifi", s.settings));

  const [mode, setMode] = useState<Mode>("cover");
  const [output, setOutput] = useState(false);
  const swipeStart = useRef<number | null>(null);

  const track = getTrack(id);
  const lyricsData = useLiveLyrics(track);
  const scale = useSharedValue(playing ? 1 : 0.94);

  useEffect(() => {
    scale.value = withSpring(playing || !breathes ? 1 : 0.94, { dampingRatio: 0.85, duration: tempo.card });
  }, [playing, breathes, scale]);

  const coverAnim = useAnimatedStyle(() => ({ transform: [{ scale: scale.value }] }));

  if (!track) {
    return (
      <View className="flex-1 items-center justify-center bg-background px-group">
        <T w="s" className="text-center text-[22px]">Nada en reproducción</T>
        <Pressable accessibilityRole="button" onPress={() => router.back()} className="mt-inset min-h-[48px] justify-center active:opacity-50">
          <T w="m">Cerrar</T>
        </Pressable>
      </View>
    );
  }

  const album = albumOf(track);
  const tint = tinted ? album.tint : "#26262b";
  const currentLyric = lyricsData.synced
    ? lyricsData.synced.reduce<LyricLine | undefined>((best, line) => (line.at <= position ? line : best), undefined)
    : undefined;

  const pick = (m: Mode) => {
    tick();
    setMode(mode === m ? "cover" : m);
  };

  const cycleSpeed = () => {
    tick();
    const cur = SPEEDS.indexOf(playbackRate as (typeof SPEEDS)[number]);
    const nextRate = SPEEDS[(cur + 1) % SPEEDS.length] ?? 1;
    setPlaybackRate(nextRate);
  };

  const cycleSleep = () => {
    tick();
    if (!sleepAt) return setSleep(SLEEP_STEPS[1]);
    const minsLeft = Math.round((sleepAt - Date.now()) / 60000);
    const nextStep = SLEEP_STEPS.find((s) => s !== null && s > minsLeft + 2) ?? null;
    setSleep(nextStep);
  };

  const onArtTouchStart = (e: GestureResponderEvent) => {
    swipeStart.current = e.nativeEvent.pageX;
  };
  const onArtTouchEnd = (e: GestureResponderEvent) => {
    if (swipeStart.current === null) return;
    const dx = e.nativeEvent.pageX - swipeStart.current;
    swipeStart.current = null;
    if (dx < -60) {
      tick();
      next();
    } else if (dx > 60) {
      tick();
      previous();
    }
  };

  const qualityLabel =
    wifi === "lossless" ? "Sin pérdida" : wifi === "high" ? "Alta" : wifi === "low" ? "Baja" : wifi === "normal" ? "Normal" : "Automática";

  return (
    <View style={{ flex: 1, backgroundColor: "#060608" }}>
      <StatusBar style="light" />

      {/* Full-bleed atmospheric artwork background matching screenshots 013ihu.jpg & nyq6ig.jpg */}
      {mode === "cover" ? (
        <Animated.View
          onTouchStart={onArtTouchStart}
          onTouchEnd={onArtTouchEnd}
          style={[
            {
              position: "absolute",
              top: 0,
              left: 0,
              right: 0,
              height: Math.min(height * 0.68, 560),
            },
            coverAnim,
          ]}
        >
          <Image source={album.cover} contentFit="cover" transition={350} style={{ width: "100%", height: "100%" }} />
          <LinearGradient
            colors={["rgba(0,0,0,0.28)", "rgba(0,0,0,0.05)", mix(tint, "#060608", 0.72), "#060608"]}
            locations={[0, 0.35, 0.8, 1]}
            style={StyleSheet.absoluteFill}
          />
        </Animated.View>
      ) : (
        <LinearGradient
          colors={[mix(tint, "#ffffff", 0.08), tint, mix(tint, "#060608", 0.75), "#060608"]}
          locations={[0, 0.3, 0.75, 1]}
          style={StyleSheet.absoluteFill}
        />
      )}

      {/* Lower ambient wash */}
      {mode === "cover" ? (
        <LinearGradient
          pointerEvents="none"
          colors={["transparent", mix(tint, "#060608", 0.82), "#060608"]}
          locations={[0, 0.48, 1]}
          style={{ position: "absolute", left: 0, right: 0, bottom: 0, height: height * 0.52 }}
        />
      ) : null}

      <View style={{ flex: 1, paddingTop: insets.top + 8, paddingBottom: insets.bottom + 10, paddingHorizontal: 22 }}>
        {/* Drag handle & Playing from */}
        <Pressable
          accessibilityRole="button"
          accessibilityLabel="Cerrar reproductor"
          onPress={() => router.back()}
          className="h-[28px] items-center justify-center active:opacity-60"
        >
          <View style={{ width: 40, height: 5, borderRadius: 3, backgroundColor: "rgba(255,255,255,0.45)" }} />
        </Pressable>

        {mode === "cover" ? (
          <>
            <T w="m" className="text-center text-[13px] leading-[18px]" style={{ color: "rgba(255,255,255,0.88)" }}>
              Reproduciendo desde {source}
            </T>

            <View style={{ flex: 1, justifyContent: "flex-end", alignItems: "center", paddingBottom: 18 }}>
              <Pressable
                accessibilityRole="button"
                onPress={() => seek(Math.round(track.duration * 0.36))}
                className="flex-row items-center gap-[6px] rounded-full px-[14px] py-[7px] active:opacity-75"
                style={{
                  backgroundColor: "rgba(20,20,24,0.48)",
                  borderWidth: 1,
                  borderColor: "rgba(255,255,255,0.18)",
                }}
              >
                <Icon name="music.note" size={14} color="#ffffff" />
                <T w="m" className="text-[13px]" style={{ color: "#ffffff" }}>Mejor parte</T>
              </Pressable>
            </View>

            {/* Title, Artist, Favorite Star & Options */}
            <View className="flex-row items-center gap-item pb-stack">
              <View className="flex-1">
                <View className="flex-row items-center gap-[6px]">
                  {track.explicit ? <Badge /> : null}
                  <Pressable onPress={() => { router.back(); router.push({ pathname: "/album/[id]", params: { id: album.id } }); }} className="flex-1">
                    <T w="b" numberOfLines={1} className="text-[23px] leading-[29px]" style={{ color: "#ffffff" }}>
                      {track.title}
                    </T>
                  </Pressable>
                </View>
                <Pressable onPress={() => { router.back(); router.push({ pathname: "/artist/[id]", params: { id: track.artistIds[0] ?? "" } }); }}>
                  <T numberOfLines={1} className="text-[18px] leading-[24px]" style={{ color: "rgba(255,255,255,0.72)" }}>
                    {artistNames(track)}
                  </T>
                </Pressable>
              </View>
              <View className="flex-row gap-stack">
                <Star id={track.id} />
                <Round name="ellipsis" label="Más opciones" onPress={() => openMenu(track.id)} />
              </View>
            </View>

            {/* Live lyric preview row matching screenshots 013ihu.jpg & nyq6ig.jpg */}
            <Pressable
              accessibilityRole="button"
              accessibilityLabel="Abrir letras"
              onPress={() => pick("lyrics")}
              className="mb-[4px] min-h-[34px] flex-row items-center gap-[8px] active:opacity-70"
            >
              <Icon name="music.note" size={15} color="rgba(255,255,255,0.75)" />
              <T w="m" numberOfLines={1} className="flex-1 text-[15px]" style={{ color: "rgba(255,255,255,0.78)" }}>
                {currentLyric?.text ?? (lyricsData.synced?.[0]?.text ?? "Ver letras sincronizadas")}
              </T>
              <Icon name="chevron.right" size={13} color="rgba(255,255,255,0.55)" />
            </Pressable>
          </>
        ) : (
          <>
            <View className="flex-row items-center gap-item pb-stack pt-stack">
              <Pressable accessibilityRole="button" onPress={() => setMode("cover")} className="active:opacity-75">
                <Cover source={album.cover} size={52} radius={10} />
              </Pressable>
              <View className="flex-1">
                <T w="s" numberOfLines={1} className="text-[17px] leading-[22px]" style={{ color: "#ffffff" }}>
                  {track.title}
                </T>
                <T numberOfLines={1} className="text-[14px]" style={{ color: onArt.dim }}>
                  {artistNames(track)}
                </T>
              </View>
              <View className="flex-row gap-stack">
                <Star id={track.id} />
                <Round name="ellipsis" label="Más opciones" onPress={() => openMenu(track.id)} />
              </View>
            </View>
            <View className="flex-1">
              {mode === "lyrics" ? <LyricsView data={lyricsData} /> : <QueueView />}
            </View>
          </>
        )}

        {/* Scrubber */}
        <Scrubber duration={track.duration} />

        {/* Big Playback Controls */}
        <View className="flex-row items-center justify-between px-inset py-stack">
          <Pressable
            accessibilityRole="button"
            accessibilityLabel="Anterior"
            onPress={() => {
              tick();
              previous();
            }}
            className="h-[68px] w-[68px] items-center justify-center active:opacity-50"
          >
            <Icon name="backward.fill" size={44} color="#ffffff" />
          </Pressable>
          <Pressable
            accessibilityRole="button"
            accessibilityLabel={playing ? "Pausar" : "Reproducir"}
            onPress={() => {
              impact();
              togglePlay();
            }}
            className="h-[78px] w-[78px] items-center justify-center active:opacity-55"
          >
            <Icon name={playing ? "pause.fill" : "play.fill"} size={60} color="#ffffff" />
          </Pressable>
          <Pressable
            accessibilityRole="button"
            accessibilityLabel="Siguiente"
            onPress={() => {
              tick();
              next();
            }}
            className="h-[68px] w-[68px] items-center justify-center active:opacity-50"
          >
            <Icon name="forward.fill" size={44} color="#ffffff" />
          </Pressable>
        </View>

        {/* Volume Slider */}
        <View className="flex-row items-center gap-item">
          <Icon name="speaker.fill" size={15} color={onArt.dim} />
          <View className="flex-1">
            <Bar label="Volumen" value={volume} onChange={setVolume} fill="rgba(255,255,255,0.88)" track="rgba(255,255,255,0.2)" height={6} />
          </View>
          <Icon name="speaker.wave.3.fill" size={15} color={onArt.dim} />
        </View>

        {/* Secondary Controls Pill Row */}
        <View className="flex-row items-center justify-between gap-stack pt-stack">
          <Pressable
            accessibilityRole="button"
            onPress={() => {
              tick();
              toggleShuffle();
            }}
            className="min-h-[34px] flex-1 items-center justify-center rounded-full"
            style={{ backgroundColor: shuffle ? "rgba(255,255,255,0.24)" : "rgba(255,255,255,0.08)" }}
          >
            <Icon name="shuffle" size={17} color={shuffle ? "#ffffff" : onArt.dim} />
          </Pressable>
          <Pressable
            accessibilityRole="button"
            onPress={() => {
              tick();
              cycleRepeat();
            }}
            className="min-h-[34px] flex-1 items-center justify-center rounded-full"
            style={{ backgroundColor: repeat !== "off" ? "rgba(255,255,255,0.24)" : "rgba(255,255,255,0.08)" }}
          >
            <Icon name={repeat === "one" ? "repeat.1" : "repeat"} size={17} color={repeat !== "off" ? "#ffffff" : onArt.dim} />
          </Pressable>
          <Pressable
            accessibilityRole="button"
            onPress={cycleSpeed}
            className="min-h-[34px] flex-1 items-center justify-center rounded-full"
            style={{ backgroundColor: playbackRate !== 1 ? "rgba(255,255,255,0.24)" : "rgba(255,255,255,0.08)" }}
          >
            <T w="s" className="text-[12px]" style={{ color: playbackRate !== 1 ? "#ffffff" : onArt.dim }}>
              {playbackRate}x
            </T>
          </Pressable>
          <Pressable
            accessibilityRole="button"
            onPress={cycleSleep}
            className="min-h-[34px] flex-1 items-center justify-center rounded-full"
            style={{ backgroundColor: sleepAt ? "rgba(255,255,255,0.24)" : "rgba(255,255,255,0.08)" }}
          >
            <T w="s" className="text-[12px]" style={{ color: sleepAt ? "#ffffff" : onArt.dim }}>
              {sleepAt ? `${Math.max(1, Math.round((sleepAt - Date.now()) / 60000))}m` : "Timer"}
            </T>
          </Pressable>
          <Pressable
            accessibilityRole="button"
            onPress={() => {
              tick();
              toggleAutoplay();
            }}
            className="min-h-[34px] flex-1 items-center justify-center rounded-full"
            style={{ backgroundColor: autoplay ? "rgba(255,255,255,0.24)" : "rgba(255,255,255,0.08)" }}
          >
            <Icon name="infinity" size={17} color={autoplay ? "#ffffff" : onArt.dim} />
          </Pressable>
        </View>

        {/* Bottom Mode Bar */}
        <View className="flex-row items-center justify-between pt-stack">
          <Pressable
            accessibilityRole="button"
            accessibilityLabel="Letra"
            accessibilityState={{ selected: mode === "lyrics" }}
            onPress={() => pick("lyrics")}
            style={{
              width: 46,
              height: 44,
              borderRadius: 12,
              alignItems: "center",
              justifyContent: "center",
              backgroundColor: mode === "lyrics" ? "rgba(255,255,255,0.22)" : "transparent",
            }}
          >
            <Icon name="quote.bubble" size={23} color="#ffffff" />
          </Pressable>
          <Pressable
            accessibilityRole="button"
            accessibilityLabel="Dispositivos de reproducción"
            onPress={() => setOutput(true)}
            className="h-[44px] w-[60px] items-center justify-center active:opacity-65"
          >
            <Icon name="airplayaudio" size={23} color={onArt.dim} />
          </Pressable>
          <Pressable
            accessibilityRole="button"
            accessibilityLabel="Cola de reproducción"
            accessibilityState={{ selected: mode === "queue" }}
            onPress={() => pick("queue")}
            style={{
              width: 46,
              height: 44,
              borderRadius: 12,
              alignItems: "center",
              justifyContent: "center",
              backgroundColor: mode === "queue" ? "rgba(255,255,255,0.22)" : "transparent",
            }}
          >
            <Icon name="list.bullet" size={23} color="#ffffff" />
          </Pressable>
        </View>
        <T className="pt-[2px] text-center text-[12px]" style={{ color: "rgba(255,255,255,0.58)" }}>
          Este teléfono · Calidad {qualityLabel}
        </T>
      </View>

      {/* Output Device Sheet */}
      <Sheet open={output} onClose={() => setOutput(false)}>
        <View className="items-center pt-item">
          <View className="h-[5px] w-[40px] rounded-full bg-border" />
        </View>
        <T w="s" className="px-margin pb-item pt-inset text-[22px] leading-[28px]">Salida de audio</T>
        <View className="gap-item px-inset">
          <View className="min-h-[70px] flex-row items-center gap-item rounded-card bg-secondary px-inset">
            <View className="h-[44px] w-[44px] items-center justify-center rounded-full bg-background">
              <Icon name="iphone" size={22} />
            </View>
            <View className="flex-1">
              <T w="m" className="text-[17px]">Este teléfono</T>
              <T className="text-[13px] text-muted-foreground">Salida activa</T>
            </View>
            <Icon name="checkmark" size={20} />
          </View>
          <View className="min-h-[70px] flex-row items-center gap-item rounded-card bg-secondary px-inset" style={{ opacity: 0.55 }}>
            <View className="h-[44px] w-[44px] items-center justify-center rounded-full bg-background">
              <Icon name="airplayaudio" size={22} />
            </View>
            <View className="flex-1">
              <T w="m" className="text-[17px]">AirPlay y Google Cast</T>
              <T className="text-[13px] text-muted-foreground">Requiere integración nativa</T>
            </View>
          </View>
          <View className="min-h-[60px] flex-row items-center gap-item rounded-card bg-secondary px-inset">
            <Icon name="speaker.wave.3.fill" size={18} color={c.mutedForeground} />
            <View className="flex-1">
              <Bar label="Volumen" value={volume} onChange={setVolume} fill={c.foreground} track={c.border} />
            </View>
          </View>
          <Pressable
            accessibilityRole="button"
            onPress={() => {
              setOutput(false);
              router.push("/settings/calidad");
            }}
            className="min-h-[66px] flex-row items-center gap-item rounded-card bg-secondary px-inset active:opacity-75"
          >
            <View className="h-[42px] w-[42px] items-center justify-center rounded-full bg-background">
              <Icon name="waveform" size={21} />
            </View>
            <View className="flex-1">
              <T w="m" className="text-[16px]">Calidad de audio</T>
              <T className="text-[13px] text-muted-foreground">Con Wi-Fi: {qualityLabel}</T>
            </View>
            <Icon name="chevron.right" size={16} color={c.mutedForeground} />
          </Pressable>
        </View>
      </Sheet>
    </View>
  );
}

import { LinearGradient } from "expo-linear-gradient";
import { router } from "expo-router";
import { StatusBar } from "expo-status-bar";
import { useEffect, useRef, useState } from "react";
import { FlatList, Pressable, ScrollView, StyleSheet, useWindowDimensions, View, type ScrollViewInstance } from "react-native";
import Animated, { useAnimatedStyle, useSharedValue, withSequence, withSpring } from "react-native-reanimated";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { Bar } from "@/components/essnt/Bar";
import { Cover } from "@/components/essnt/Cover";
import { Icon } from "@/components/essnt/Icon";
import { onArt } from "@/components/essnt/ink";
import { Sheet } from "@/components/essnt/Sheet";
import { T } from "@/components/essnt/T";
import { albumOf, artistNames, formatTime, getTrack, lyricsFor, mix, type Track } from "@/lib/catalog";
import { impact, tick } from "@/lib/haptics";
import { tempo } from "@/lib/motion";
import { cycleRepeat, getSetting, jumpTo, next, openMenu, previous, removeFromQueue, seek, setVolume, toggleAutoplay, toggleLike, togglePlay, toggleShuffle, useStore } from "@/lib/store";
import { useThemeColors } from "@/lib/theme";

type Mode = "cover" | "lyrics" | "queue";

function Badge() {
  return (
    <View accessibilityLabel="Explícito" style={{ width: 17, height: 17, borderRadius: 4, backgroundColor: onArt.faint, alignItems: "center", justifyContent: "center" }}>
      <T w="b" className="text-[10px] leading-[14px]" style={{ color: onArt.deep }}>E</T>
    </View>
  );
}

function Round({ name, label, onPress, active = false }: { name: string; label: string; onPress: () => void; active?: boolean }) {
  return (
    <Pressable accessibilityRole="button" accessibilityLabel={label} accessibilityState={{ selected: active }} onPress={onPress} className="active:opacity-60" style={{ width: 46, height: 46, borderRadius: 23, backgroundColor: active ? onArt.faint : onArt.fill, borderWidth: 1, borderColor: onArt.line, alignItems: "center", justifyContent: "center" }}>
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
          scale.value = withSequence(withSpring(1.25, { dampingRatio: 0.6, duration: 160 }), withSpring(1, { dampingRatio: 0.7, duration: tempo.press }));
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
      <Bar label="Progreso de la canción" value={position / duration} onChange={(v) => seek(v * duration)} fill={onArt.fg} track={onArt.fill} />
      <View className="flex-row justify-between">
        <T className="text-[13px] leading-[18px]" style={{ color: onArt.dim, fontVariant: ["tabular-nums"] }}>{formatTime(position)}</T>
        <T className="text-[13px] leading-[18px]" style={{ color: onArt.dim, fontVariant: ["tabular-nums"] }}>-{formatTime(duration - position)}</T>
      </View>
    </View>
  );
}

function Lyrics({ track }: { track: Track }) {
  const position = useStore((s) => s.position);
  const size = useStore((s) => getSetting("accesibilidad", "tamanoLetra", s.settings));
  const lines = lyricsFor(track.id);
  const scroller = useRef<ScrollViewInstance>(null);
  const offsets = useRef<number[]>([]);
  const active = lines ? lines.reduce((found, line, i) => (line.at <= position ? i : found), -1) : -1;
  const fontSize = size === "s" ? 24 : size === "l" ? 36 : 30;
  useEffect(() => {
    const y = offsets.current[active];
    if (y !== undefined) scroller.current?.scrollTo({ y: Math.max(0, y - 24), animated: true });
  }, [active]);
  if (!lines) {
    return (
      <View className="flex-1 items-center justify-center gap-item px-group">
        <Icon name="quote.bubble" size={34} color={onArt.dim} />
        <T w="s" className="text-center text-[22px] leading-[28px]" style={{ color: onArt.fg }}>Letra no disponible</T>
        <T className="text-center text-[15px] leading-[21px]" style={{ color: onArt.dim }}>Aparecerá aquí, sincronizada, cuando una fuente autorizada la tenga.</T>
      </View>
    );
  }
  return (
    <ScrollView ref={scroller} showsVerticalScrollIndicator={false} contentContainerStyle={{ paddingTop: 16, paddingBottom: 120 }}>
      <View className="flex-row gap-[6px] pb-inset" style={{ opacity: active < 0 ? 1 : 0.3 }}>
        {[0, 1, 2].map((i) => <View key={i} style={{ width: 12, height: 12, borderRadius: 6, backgroundColor: i === 0 ? onArt.fg : onArt.faint }} />)}
      </View>
      {lines.map((line, i) => (
        <Pressable key={line.at} accessibilityRole="button" accessibilityLabel={line.text} onLayout={(e) => (offsets.current[i] = e.nativeEvent.layout.y)} onPress={() => seek(line.at)} className="py-stack active:opacity-70">
          <T w="b" style={{ fontSize, lineHeight: fontSize * 1.22, color: i === active ? onArt.fg : onArt.faint }}>{line.text}</T>
        </Pressable>
      ))}
      <T className="pt-inset text-[13px]" style={{ color: onArt.dim }}>Letra de ejemplo de ESSNT MUSIC</T>
    </ScrollView>
  );
}

function Queue() {
  const queue = useStore((s) => s.queue);
  const index = useStore((s) => s.index);
  const source = useStore((s) => s.source);
  const autoplay = useStore((s) => s.autoplay);
  const [editing, setEditing] = useState(false);
  const upcoming = queue.slice(index + 1);
  return (
    <View className="flex-1">
      <View className="min-h-[44px] flex-row items-center justify-between">
        <T w="s" className="text-[22px] leading-[28px]" style={{ color: onArt.fg }}>Cola</T>
        {upcoming.length ? (
          <Pressable accessibilityRole="button" onPress={() => setEditing(!editing)} className="min-h-[44px] justify-center active:opacity-50">
            <T w="m" className="text-[17px]" style={{ color: onArt.dim }}>{editing ? "Listo" : "Seleccionar"}</T>
          </Pressable>
        ) : null}
      </View>
      <T className="pb-stack pt-stack text-[16px] leading-[21px]" style={{ color: onArt.dim }}>A continuación de: {source}</T>
      <FlatList
        data={upcoming}
        keyExtractor={(id, i) => `${id}-${i}`}
        showsVerticalScrollIndicator={false}
        ListEmptyComponent={<T className="pt-inset text-[15px] leading-[21px]" style={{ color: onArt.dim }}>{autoplay ? "No hay más canciones en la cola. Al terminar seguirá con música parecida." : "No hay más canciones en la cola."}</T>}
        renderItem={({ item, index: i }) => {
          const track = getTrack(item);
          if (!track) return null;
          return (
            <Pressable accessibilityRole="button" accessibilityLabel={`${track.title}, ${artistNames(track)}`} onPress={() => (editing ? undefined : jumpTo(index + 1 + i))} className="min-h-[56px] flex-row items-center gap-item active:opacity-60">
              <Cover source={albumOf(track).cover} size={44} radius={6} />
              <View className="flex-1">
                <View className="flex-row items-center gap-[6px]">
                  {track.explicit ? <Badge /> : null}
                  <T w="m" numberOfLines={1} className="flex-1 text-[17px] leading-[22px]" style={{ color: onArt.fg }}>{track.title}</T>
                </View>
                <T numberOfLines={1} className="text-[14px] leading-[18px]" style={{ color: onArt.dim }}>{artistNames(track)}</T>
              </View>
              {editing ? (
                <Pressable accessibilityRole="button" accessibilityLabel={`Quitar ${track.title} de la cola`} onPress={() => removeFromQueue(index + 1 + i)} className="h-[44px] w-[44px] items-center justify-center active:opacity-50">
                  <Icon name="minus.circle.fill" size={22} color={onArt.fg} />
                </Pressable>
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
  const { width } = useWindowDimensions();
  const c = useThemeColors();
  const id = useStore((s) => s.queue[s.index]);
  const playing = useStore((s) => s.playing);
  const source = useStore((s) => s.source);
  const volume = useStore((s) => s.volume);
  const shuffle = useStore((s) => s.shuffle);
  const repeat = useStore((s) => s.repeat);
  const autoplay = useStore((s) => s.autoplay);
  const tinted = useStore((s) => getSetting("apariencia", "fondo", s.settings)) !== false;
  const breathes = useStore((s) => getSetting("apariencia", "portadaAnimada", s.settings)) !== false;
  const wifi = useStore((s) => getSetting("calidad", "wifi", s.settings));
  const [mode, setMode] = useState<Mode>("cover");
  const [output, setOutput] = useState(false);
  const [area, setArea] = useState(0);
  const track = getTrack(id);
  const scale = useSharedValue(playing ? 1 : 0.86);
  useEffect(() => {
    scale.value = withSpring(playing || !breathes ? 1 : 0.86, { dampingRatio: 0.85, duration: tempo.card });
  }, [playing, breathes, scale]);
  const coverStyle = useAnimatedStyle(() => ({ transform: [{ scale: scale.value }] }));

  if (!track) {
    return (
      <View className="flex-1 items-center justify-center bg-background px-group">
        <T w="s" className="text-center text-[22px]">Nada en reproducción</T>
        <Pressable accessibilityRole="button" onPress={() => router.back()} className="mt-inset min-h-[48px] justify-center active:opacity-50"><T w="m">Cerrar</T></Pressable>
      </View>
    );
  }
  const album = albumOf(track);
  const tint = tinted ? album.tint : "#2a2a2e";
  const coverSize = Math.max(120, Math.min(width - 48, area - 8, 420));
  const lines = lyricsFor(track.id);
  const pick = (m: Mode) => {
    tick();
    setMode(mode === m ? "cover" : m);
  };
  const title = (
    <View className="flex-1">
      <View className="flex-row items-center gap-[6px]">
        {track.explicit ? <Badge /> : null}
        <T w="s" numberOfLines={1} className={`flex-1 ${mode === "cover" ? "text-[22px] leading-[28px]" : "text-[17px] leading-[22px]"}`} style={{ color: onArt.fg }}>{track.title}</T>
      </View>
      <T numberOfLines={1} className={mode === "cover" ? "text-[19px] leading-[25px]" : "text-[16px] leading-[21px]"} style={{ color: onArt.dim }}>{artistNames(track)}</T>
    </View>
  );
  const actions = (
    <View className="flex-row gap-stack">
      <Star id={track.id} />
      <Round name="ellipsis" label="Más opciones" onPress={() => openMenu(track.id)} />
    </View>
  );
  const seg = (name: string, label: string, on: boolean, onPress: () => void) => (
    <Pressable key={label} accessibilityRole="button" accessibilityLabel={label} accessibilityState={{ selected: on }} onPress={() => { tick(); onPress(); }} className="active:opacity-60" style={{ flex: 1, height: 48, alignItems: "center", justifyContent: "center", backgroundColor: on ? onArt.faint : onArt.clear }}>
      <Icon name={name} size={22} color={onArt.fg} />
    </Pressable>
  );

  return (
    <View style={{ flex: 1, backgroundColor: onArt.deep }}>
      <StatusBar style="light" />
      <LinearGradient colors={[mix(tint, "#ffffff", 0.1), tint, mix(tint, "#060607", 0.72), "#060607"]} locations={[0, 0.3, 0.72, 1]} style={StyleSheet.absoluteFill} />
      <View style={{ flex: 1, paddingTop: insets.top + 8, paddingBottom: insets.bottom + 10, paddingHorizontal: 24 }}>
        <Pressable accessibilityRole="button" accessibilityLabel="Cerrar reproductor" onPress={() => router.back()} className="h-[32px] items-center justify-center active:opacity-50">
          <View style={{ width: 40, height: 5, borderRadius: 3, backgroundColor: onArt.faint }} />
        </Pressable>

        {mode === "cover" ? (
          <>
            <T className="text-center text-[13px] leading-[18px]" style={{ color: onArt.dim }}>Reproduciendo desde {source}</T>
            <View className="flex-1 items-center justify-center" onLayout={(e) => setArea(e.nativeEvent.layout.height)}>
              {area > 0 ? (
                <Animated.View style={[{ borderRadius: 18, boxShadow: "0 18px 40px rgba(0,0,0,0.45)" }, coverStyle]}>
                  <Cover source={album.cover} size={coverSize} radius={18} />
                </Animated.View>
              ) : null}
            </View>
            <View className="flex-row items-center gap-item pb-stack">{title}{actions}</View>
          </>
        ) : (
          <>
            <View className="flex-row items-center gap-item pb-stack pt-stack">
              <Pressable accessibilityRole="button" accessibilityLabel="Ver portada" onPress={() => setMode("cover")} className="active:opacity-70"><Cover source={album.cover} size={54} radius={10} /></Pressable>
              {title}{actions}
            </View>
            <View className="flex-1">{mode === "lyrics" ? <Lyrics track={track} /> : <Queue />}</View>
            {mode === "queue" ? (
              <Pressable accessibilityRole="button" accessibilityLabel="Ver letra" onPress={() => setMode("lyrics")} className="min-h-[44px] flex-row items-center gap-stack active:opacity-60">
                <Icon name="music.note" size={18} color={onArt.fg} />
                <T w="m" numberOfLines={1} className="flex-1 text-[17px]" style={{ color: onArt.dim }}>{lines ? "Ver la letra sincronizada" : "Letra no disponible"}</T>
                <Icon name="chevron.right" size={14} color={onArt.dim} />
              </Pressable>
            ) : null}
          </>
        )}

        <Scrubber duration={track.duration} />

        <View className="flex-row items-center justify-between px-inset py-stack">
          <Pressable accessibilityRole="button" accessibilityLabel="Anterior" onPress={() => { tick(); previous(); }} className="h-[72px] w-[72px] items-center justify-center active:opacity-50"><Icon name="backward.fill" size={46} color={onArt.fg} /></Pressable>
          <Pressable accessibilityRole="button" accessibilityLabel={playing ? "Pausar" : "Reproducir"} onPress={() => { impact(); togglePlay(); }} className="h-[80px] w-[80px] items-center justify-center active:opacity-50"><Icon name={playing ? "pause.fill" : "play.fill"} size={62} color={onArt.fg} /></Pressable>
          <Pressable accessibilityRole="button" accessibilityLabel="Siguiente" onPress={() => { tick(); next(); }} className="h-[72px] w-[72px] items-center justify-center active:opacity-50"><Icon name="forward.fill" size={46} color={onArt.fg} /></Pressable>
        </View>

        <View className="flex-row items-center gap-item">
          <Icon name="speaker.fill" size={16} color={onArt.dim} />
          <View className="flex-1"><Bar label="Volumen" value={volume} onChange={setVolume} fill={onArt.dim} track={onArt.fill} /></View>
          <Icon name="speaker.wave.3.fill" size={16} color={onArt.dim} />
        </View>

        <View className="flex-row items-center justify-between gap-item pt-stack">
          <Pressable accessibilityRole="button" accessibilityLabel="Letra" accessibilityState={{ selected: mode === "lyrics" }} onPress={() => pick("lyrics")} className="active:opacity-60" style={{ width: 48, height: 48, borderRadius: 12, alignItems: "center", justifyContent: "center", backgroundColor: mode === "lyrics" ? onArt.faint : onArt.clear }}>
            <Icon name="quote.bubble" size={24} color={onArt.fg} />
          </Pressable>
          {mode === "queue" ? (
            <View style={{ flex: 1, maxWidth: 220, flexDirection: "row", borderRadius: 24, overflow: "hidden", backgroundColor: onArt.fill, borderWidth: 1, borderColor: onArt.line }}>
              {seg("shuffle", "Aleatorio", shuffle, toggleShuffle)}
              {seg(repeat === "one" ? "repeat.1" : "repeat", repeat === "off" ? "Repetir" : repeat === "all" ? "Repitiendo la cola" : "Repitiendo la canción", repeat !== "off", cycleRepeat)}
              {seg("infinity", "Reproducción continua", autoplay, toggleAutoplay)}
            </View>
          ) : (
            <Pressable accessibilityRole="button" accessibilityLabel="Salida de audio" onPress={() => setOutput(true)} className="h-[48px] w-[64px] items-center justify-center active:opacity-60">
              <Icon name="airplayaudio" size={24} color={onArt.dim} />
            </Pressable>
          )}
          <Pressable accessibilityRole="button" accessibilityLabel="Cola de reproducción" accessibilityState={{ selected: mode === "queue" }} onPress={() => pick("queue")} className="active:opacity-60" style={{ width: 48, height: 48, borderRadius: 12, alignItems: "center", justifyContent: "center", backgroundColor: mode === "queue" ? onArt.faint : onArt.clear }}>
            <Icon name="list.bullet" size={24} color={onArt.fg} />
          </Pressable>
        </View>
        <T className="pt-stack text-center text-[13px] leading-[18px]" style={{ color: onArt.dim }}>Este teléfono · demo sin audio</T>
      </View>

      <Sheet open={output} onClose={() => setOutput(false)}>
        <View className="items-center pt-item"><View className="h-[5px] w-[40px] rounded-full bg-border" /></View>
        <T w="s" className="px-margin pb-item pt-inset text-[22px] leading-[28px]">Salida de audio</T>
        <View className="gap-item px-inset">
          <View className="min-h-[72px] flex-row items-center gap-item rounded-card bg-secondary px-inset">
            <View className="h-[44px] w-[44px] items-center justify-center rounded-full bg-background"><Icon name="iphone" size={22} /></View>
            <View className="flex-1"><T w="m" className="text-[17px] leading-[22px]">Este teléfono</T><T className="text-[14px] leading-[18px] text-muted-foreground">Reproduciendo aquí</T></View>
            <Icon name="checkmark" size={20} />
          </View>
          <View className="min-h-[72px] flex-row items-center gap-item rounded-card bg-secondary px-inset" style={{ opacity: 0.55 }}>
            <View className="h-[44px] w-[44px] items-center justify-center rounded-full bg-background"><Icon name="airplayaudio" size={22} /></View>
            <View className="flex-1"><T w="m" className="text-[17px] leading-[22px]">AirPlay y Cast</T><T className="text-[14px] leading-[18px] text-muted-foreground">Aún no disponible</T></View>
          </View>
          <View className="min-h-[64px] flex-row items-center gap-item rounded-card bg-secondary px-inset">
            <Icon name="speaker.wave.3.fill" size={18} color={c.mutedForeground} />
            <View className="flex-1"><Bar label="Volumen" value={volume} onChange={setVolume} fill={c.foreground} track={c.border} /></View>
          </View>
          <Pressable accessibilityRole="button" onPress={() => { setOutput(false); router.push({ pathname: "/settings/[section]", params: { section: "calidad" } }); }} className="min-h-[72px] flex-row items-center gap-item rounded-card bg-secondary px-inset active:opacity-70">
            <View className="h-[44px] w-[44px] items-center justify-center rounded-full bg-background"><Icon name="waveform" size={22} /></View>
            <View className="flex-1"><T w="m" className="text-[17px] leading-[22px]">Calidad de audio</T><T className="text-[14px] leading-[18px] text-muted-foreground">Con Wi-Fi: {wifi === "lossless" ? "Sin pérdida" : wifi === "high" ? "Alta" : wifi === "low" ? "Baja" : wifi === "normal" ? "Normal" : "Automática"}</T></View>
            <Icon name="chevron.right" size={16} color={c.mutedForeground} />
          </Pressable>
        </View>
      </Sheet>
    </View>
  );
}

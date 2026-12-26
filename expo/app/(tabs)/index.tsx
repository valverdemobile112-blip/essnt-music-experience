import { Image } from "expo-image";
import { LinearGradient } from "expo-linear-gradient";
import { router } from "expo-router";
import { Pressable, useWindowDimensions, View } from "react-native";

import { Cover, Mosaic } from "@/components/essnt/Cover";
import { Glass } from "@/components/essnt/Glass";
import { Icon } from "@/components/essnt/Icon";
import { onArt } from "@/components/essnt/ink";
import { Logo } from "@/components/essnt/Logo";
import { AlbumTile, Empty, PlaylistTile, Row, SectionTitle, TabScroll } from "@/components/essnt/parts";
import { T } from "@/components/essnt/T";
import { TrackRow } from "@/components/essnt/TrackRow";
import {
  albumOf,
  albums,
  artistNames,
  artistTracks,
  avatar,
  editorial,
  formatTime,
  getAlbum,
  getArtist,
  getTrack,
  tracks,
} from "@/lib/catalog";
import { impact } from "@/lib/haptics";
import { playTracks, startRadio, togglePlay, useStore } from "@/lib/store";
import { accents, useAppColorScheme, useThemeColors, type AccentKey } from "@/lib/theme";
import { getSetting } from "@/lib/store";

type PickCard = {
  key: string;
  eyebrow: string;
  title: string;
  meta: string;
  href: () => void;
  albumId?: string;
  playlistId?: string;
};

function isReplaySeason(): boolean {
  const now = new Date();
  const m = now.getMonth(); // 11 = Dec, 0 = Jan
  const d = now.getDate();
  return m === 11 || (m === 0 && d === 1);
}

export default function Home() {
  const c = useThemeColors();
  const dark = useAppColorScheme() === "dark";
  const { width } = useWindowDimensions();
  const history = useStore((s) => s.history);
  const followed = useStore((s) => s.followed);
  const playlists = useStore((s) => s.playlists);
  const queue = useStore((s) => s.queue);
  const index = useStore((s) => s.index);
  const playing = useStore((s) => s.playing);
  const position = useStore((s) => s.position);
  const sessionActive = useStore((s) => s.sessionActive);
  const accentPref = useStore((s) => getSetting("apariencia", "acento", s.settings));
  const replayColor = accents[(accentPref as AccentKey) in accents ? (accentPref as AccentKey) : "graphite"].replay;

  const cardWidth = Math.min(width * 0.64, 300);
  const recent = history.slice(0, 4).map((h) => getTrack(h.id)).filter((x) => x !== undefined);
  const heard = new Set(history.map((h) => h.id));
  const discover = tracks.filter((x) => !heard.has(x.id)).slice(0, 8);
  const mixes = tracks.slice(0, 4);
  const releases = albums.filter((a) => a.year === 2026);
  const because = getArtist(followed[0]);
  const mine = playlists[0];
  const currentTrack = getTrack(queue[index]);
  const season = isReplaySeason();
  const replayLabel = season ? "REPLAY’26" : "REPLAY’25";

  const openAlbum = (id: string) => () => router.push({ pathname: "/album/[id]", params: { id } });
  const picks: PickCard[] = [
    { key: "neon", eyebrow: "Nuevo de KAIRO", title: "Neón Sur", meta: "Sencillo · 2026", href: openAlbum("neon"), albumId: "neon" },
    ...(mine
      ? [
          {
            key: mine.id,
            eyebrow: "Hecho para ti",
            title: mine.title,
            meta: `${mine.trackIds.length} pistas · Playlist`,
            href: () => router.push({ pathname: "/playlist/[id]", params: { id: mine.id } }),
            playlistId: mine.id,
          },
        ]
      : []),
    { key: "vidrio", eyebrow: "Sigues a NOVA K", title: "Vidrio", meta: "Álbum · 2026", href: openAlbum("vidrio"), albumId: "vidrio" },
    { key: "rojo", eyebrow: "Para esta noche", title: "Rojo Lento", meta: "EP · 2026", href: openAlbum("rojo"), albumId: "rojo" },
  ];

  return (
    <TabScroll>
      {/* Editorial Top Header matching screenshot */}
      <View className="flex-row items-center gap-item px-margin pb-stack pt-stack">
        <Logo size={30} />
        <Pressable
          accessibilityRole="button"
          accessibilityLabel={`Abrir tu ${replayLabel}`}
          onPress={() => {
            impact();
            router.push("/replay");
          }}
          className="min-h-[40px] justify-center active:opacity-80"
        >
          <View
            className="flex-row items-center gap-[6px] rounded-full px-[14px] py-[6px]"
            style={{ backgroundColor: replayColor }}
          >
            <T w="b" className="text-[12px] leading-[16px]" style={{ color: "#ffffff", letterSpacing: 0.6 }}>
              {replayLabel}
            </T>
            <Icon name="play.fill" size={10} color="#ffffff" />
          </View>
        </Pressable>
        <View className="flex-1" />
        <Pressable
          accessibilityRole="button"
          accessibilityLabel="Tu perfil"
          onPress={() => router.navigate("/profile")}
          className="active:opacity-75"
        >
          <View
            style={{
              padding: 2,
              borderRadius: 24,
              borderWidth: 1,
              borderColor: dark ? "rgba(255,255,255,0.16)" : "rgba(0,0,0,0.08)",
            }}
          >
            <Cover source={avatar} size={38} radius={19} />
          </View>
        </Pressable>
      </View>

      {/* Top Picks for You */}
      <SectionTitle title="Top Picks for You" />
      <Row>
        {picks.map((p) => {
          const album = getAlbum(p.albumId);
          const list = playlists.find((x) => x.id === p.playlistId);
          return (
            <Pressable
              key={p.key}
              accessibilityRole="button"
              accessibilityLabel={`${p.eyebrow}: ${p.title}`}
              onPress={() => {
                impact();
                p.href();
              }}
              className="active:opacity-90"
              style={{
                width: cardWidth,
                height: cardWidth * 1.32,
                borderRadius: 24,
                overflow: "hidden",
                backgroundColor: onArt.deep,
              }}
            >
              {album ? <Image source={album.cover} contentFit="cover" transition={220} style={{ flex: 1 }} /> : null}
              {list ? <Mosaic tracks={list.trackIds.map(getTrack).filter((x) => x !== undefined)} size="100%" radius={0} /> : null}
              <LinearGradient
                colors={[onArt.clear, "rgba(0,0,0,0.45)", "rgba(0,0,0,0.92)"]}
                locations={[0, 0.55, 1]}
                style={{ position: "absolute", left: 0, right: 0, bottom: 0, height: "62%" }}
              />
              <View style={{ position: "absolute", left: 16, right: 16, bottom: 16 }}>
                <T w="m" className="text-[13px] leading-[18px]" style={{ color: "rgba(255,255,255,0.78)" }}>
                  {p.eyebrow}
                </T>
                <T w="b" className="text-[22px] leading-[27px]" style={{ color: "#ffffff" }}>
                  {p.title}
                </T>
                <T className="text-[13px] leading-[18px]" style={{ color: "rgba(255,255,255,0.72)" }}>
                  {p.meta}
                </T>
              </View>
            </Pressable>
          );
        })}
      </Row>

      {/* Continue Listening Glass Banner */}
      {sessionActive && currentTrack ? (
        <View className="px-margin pt-margin">
          <Pressable
            accessibilityRole="button"
            onPress={() => router.push("/player")}
            className="active:opacity-85"
          >
            <Glass radius={20} style={{ flexDirection: "row", alignItems: "center", padding: 12, gap: 12 }}>
              <Cover source={albumOf(currentTrack).cover} size={46} radius={10} />
              <View className="flex-1">
                <T w="m" className="text-[11px] text-muted-foreground" style={{ letterSpacing: 0.9 }}>
                  {playing ? "REPRODUCIENDO AHORA" : "CONTINUAR ESCUCHANDO"}
                </T>
                <T w="s" numberOfLines={1} className="text-[15px] leading-[20px]">
                  {currentTrack.title}
                </T>
                <T numberOfLines={1} className="text-[12px] text-muted-foreground">
                  {artistNames(currentTrack)} · {formatTime(position)} / {formatTime(currentTrack.duration)}
                </T>
              </View>
              <Pressable
                accessibilityRole="button"
                accessibilityLabel={playing ? "Pausar" : "Continuar"}
                onPress={(e) => {
                  e.stopPropagation();
                  impact();
                  togglePlay();
                }}
                className="h-[40px] w-[40px] items-center justify-center rounded-full bg-primary active:opacity-80"
              >
                <Icon name={playing ? "pause.fill" : "play.fill"} size={18} color={c.primaryForeground} />
              </Pressable>
            </Glass>
          </Pressable>
        </View>
      ) : null}

      {/* Recientes */}
      <SectionTitle title="Recientes" action={recent.length ? "Historial" : undefined} onAction={() => router.push("/history")} />
      {recent.length ? (
        <View className="px-margin">
          {recent.map((track, i) => (
            <TrackRow key={track.id} track={track} onPress={() => playTracks(recent.map((x) => x.id), i, "Recientes")} />
          ))}
        </View>
      ) : (
        <Empty
          icon="clock"
          title="Aún no escuchaste nada"
          body="Lo que reproduzcas aparecerá aquí para volver rápido."
          action="Explorar música"
          onAction={() => router.navigate("/explore")}
        />
      )}

      {/* Mixes de canciones */}
      <SectionTitle title="Mixes de canciones" action="Radio" onAction={() => router.navigate("/radio")} />
      <View className="px-margin">
        {mixes.map((track) => (
          <TrackRow key={`mix-${track.id}`} track={track} onPress={() => startRadio(track.id)} />
        ))}
      </View>

      {/* Descubrimiento diario */}
      <SectionTitle title="Descubrimiento diario" />
      <Row>
        {discover.map((track) => (
          <Pressable
            key={track.id}
            accessibilityRole="button"
            accessibilityLabel={`Reproducir ${track.title}`}
            onPress={() => startRadio(track.id)}
            style={{ width: 150 }}
            className="gap-stack active:opacity-75"
          >
            <Cover source={albumOf(track).cover} size={150} radius={16} />
            <View>
              <T w="m" numberOfLines={1} className="text-[15px] leading-[20px]">
                {track.title}
              </T>
              <T numberOfLines={1} className="text-[13px] leading-[18px] text-muted-foreground">
                {artistNames(track)}
              </T>
            </View>
          </Pressable>
        ))}
      </Row>

      {/* Nuevos lanzamientos */}
      <SectionTitle title="Nuevos lanzamientos" action="Explorar" onAction={() => router.navigate("/explore")} />
      <Row>{releases.map((a) => <AlbumTile key={a.id} album={a} />)}</Row>

      {/* Playlists destacadas */}
      <SectionTitle title="Playlists destacadas" />
      <Row>{editorial.map((p) => <PlaylistTile key={p.id} playlist={p} />)}</Row>

      {/* Personalized artist recommendation */}
      {because ? (
        <>
          <SectionTitle
            title={`Porque sigues a ${because.name}`}
            action="Ver artista"
            onAction={() => router.push({ pathname: "/artist/[id]", params: { id: because.id } })}
          />
          <View className="px-margin">
            {artistTracks(because.id).slice(0, 3).map((track, i, all) => (
              <TrackRow key={track.id} track={track} onPress={() => playTracks(all.map((x) => x.id), i, because.name)} />
            ))}
          </View>
        </>
      ) : null}

      <T className="px-margin pt-group text-[12px] leading-[17px] text-muted-foreground">
        Búsqueda y letras conectadas en tiempo real desde la API de ESSNT. La reproducción usa el catálogo de muestra hasta conectar una fuente de audio con licencia.
      </T>
    </TabScroll>
  );
}

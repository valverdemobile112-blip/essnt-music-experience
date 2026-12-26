import { Image } from "expo-image";
import { LinearGradient } from "expo-linear-gradient";
import { router } from "expo-router";
import { Pressable, useWindowDimensions, View } from "react-native";

import { Cover, Mosaic } from "@/components/essnt/Cover";
import { Icon } from "@/components/essnt/Icon";
import { onArt } from "@/components/essnt/ink";
import { Logo } from "@/components/essnt/Logo";
import { AlbumTile, Empty, PlaylistTile, Row, SectionTitle, TabScroll } from "@/components/essnt/parts";
import { T } from "@/components/essnt/T";
import { TrackRow } from "@/components/essnt/TrackRow";
import { albums, artistNames, artistTracks, avatar, albumOf, editorial, getAlbum, getArtist, getTrack, tracks } from "@/lib/catalog";
import { playTracks, startRadio, useStore } from "@/lib/store";
import { useThemeColors } from "@/lib/theme";

type Pick = { key: string; eyebrow: string; title: string; meta: string; href: () => void; albumId?: string; playlistId?: string };

export default function Home() {
  const c = useThemeColors();
  const { width } = useWindowDimensions();
  const history = useStore((s) => s.history);
  const followed = useStore((s) => s.followed);
  const playlists = useStore((s) => s.playlists);
  const cardWidth = Math.min(width * 0.62, 320);
  const recent = history.slice(0, 4).map((h) => getTrack(h.id)).filter((x) => x !== undefined);
  const heard = new Set(history.map((h) => h.id));
  const discover = tracks.filter((x) => !heard.has(x.id)).slice(0, 8);
  const releases = albums.filter((a) => a.year === 2026);
  const because = getArtist(followed[0]);
  const mine = playlists[0];
  const openAlbum = (id: string) => () => router.push({ pathname: "/album/[id]", params: { id } });
  const picks: Pick[] = [
    { key: "neon", eyebrow: "Nuevo de KAIRO", title: "Neón Sur", meta: "Sencillo · 2026", href: openAlbum("neon"), albumId: "neon" },
    ...(mine ? [{ key: mine.id, eyebrow: "Hecho para ti", title: mine.title, meta: `${mine.trackIds.length} pistas`, href: () => router.push({ pathname: "/playlist/[id]", params: { id: mine.id } }), playlistId: mine.id }] : []),
    { key: "vidrio", eyebrow: "Sigues a NOVA K", title: "Vidrio", meta: "Álbum · 2026", href: openAlbum("vidrio"), albumId: "vidrio" },
    { key: "rojo", eyebrow: "Para esta noche", title: "Rojo Lento", meta: "EP · 2026", href: openAlbum("rojo"), albumId: "rojo" },
  ];

  return (
    <TabScroll>
      <View className="flex-row items-center gap-item px-margin pb-stack pt-stack">
        <Logo size={36} />
        <Pressable accessibilityRole="button" accessibilityLabel="Abrir tu Replay 2026" onPress={() => router.push("/replay")} className="min-h-[44px] justify-center active:opacity-70">
          <View className="flex-row items-center gap-[6px] rounded-full bg-primary px-[14px] py-[6px]">
            <T w="b" className="text-[14px] leading-[18px] text-primary-foreground">REPLAY’26</T>
            <Icon name="play.fill" size={12} color={c.primaryForeground} />
          </View>
        </Pressable>
        <View className="flex-1" />
        <Pressable accessibilityRole="button" accessibilityLabel="Tu perfil" onPress={() => router.navigate("/profile")} className="active:opacity-70">
          <Cover source={avatar} size={44} radius={22} />
        </Pressable>
      </View>

      <SectionTitle title="Selección para ti" />
      <Row>
        {picks.map((p) => {
          const album = getAlbum(p.albumId);
          const list = playlists.find((x) => x.id === p.playlistId);
          return (
            <Pressable key={p.key} accessibilityRole="button" accessibilityLabel={`${p.eyebrow}: ${p.title}`} onPress={p.href} className="active:opacity-90" style={{ width: cardWidth, height: cardWidth * 1.34, borderRadius: 22, overflow: "hidden", backgroundColor: onArt.deep }}>
              {album ? <Image source={album.cover} contentFit="cover" transition={200} style={{ flex: 1 }} /> : null}
              {list ? <Mosaic tracks={list.trackIds.map(getTrack).filter((x) => x !== undefined)} size="100%" radius={0} /> : null}
              <LinearGradient colors={[onArt.clear, "rgba(6,6,7,0.92)"]} style={{ position: "absolute", left: 0, right: 0, bottom: 0, height: "58%" }} />
              <View style={{ position: "absolute", left: 16, right: 16, bottom: 16 }}>
                <T className="text-[14px] leading-[18px]" style={{ color: onArt.dim }}>{p.eyebrow}</T>
                <T w="s" className="text-[22px] leading-[27px]" style={{ color: onArt.fg }}>{p.title}</T>
                <T className="text-[14px] leading-[18px]" style={{ color: onArt.dim }}>{p.meta}</T>
              </View>
            </Pressable>
          );
        })}
      </Row>

      <SectionTitle title="Recientes" action={recent.length ? "Historial" : undefined} onAction={() => router.push("/history")} />
      {recent.length ? (
        <View className="px-margin">
          {recent.map((track, i) => (
            <TrackRow key={track.id} track={track} onPress={() => playTracks(recent.map((x) => x.id), i, "Recientes")} />
          ))}
        </View>
      ) : (
        <Empty icon="clock" title="Aún no escuchaste nada" body="Lo que reproduzcas aparecerá aquí para volver rápido." action="Explorar música" onAction={() => router.navigate("/explore")} />
      )}

      <SectionTitle title="Descubrimiento diario" />
      <Row>
        {discover.map((track) => (
          <Pressable key={track.id} accessibilityRole="button" accessibilityLabel={`Reproducir ${track.title}`} onPress={() => startRadio(track.id)} style={{ width: 148 }} className="gap-stack active:opacity-70">
            <Cover source={albumOf(track).cover} size={148} radius={14} />
            <View>
              <T w="m" numberOfLines={1} className="text-[15px] leading-[20px]">{track.title}</T>
              <T numberOfLines={1} className="text-[13px] leading-[18px] text-muted-foreground">{artistNames(track)}</T>
            </View>
          </Pressable>
        ))}
      </Row>

      <SectionTitle title="Lanzamientos recientes" />
      <Row>{releases.map((a) => <AlbumTile key={a.id} album={a} />)}</Row>

      <SectionTitle title="Playlists destacadas" />
      <Row>{editorial.map((p) => <PlaylistTile key={p.id} playlist={p} />)}</Row>

      {because ? (
        <>
          <SectionTitle title={`Porque sigues a ${because.name}`} action="Ver artista" onAction={() => router.push({ pathname: "/artist/[id]", params: { id: because.id } })} />
          <View className="px-margin">
            {artistTracks(because.id).slice(0, 3).map((track, i, all) => (
              <TrackRow key={track.id} track={track} onPress={() => playTracks(all.map((x) => x.id), i, because.name)} />
            ))}
          </View>
        </>
      ) : null}

      <T className="px-margin pt-group text-[13px] leading-[18px] text-muted-foreground">Catálogo de muestra sin audio. La música real llegará al conectar un catálogo con licencia.</T>
    </TabScroll>
  );
}

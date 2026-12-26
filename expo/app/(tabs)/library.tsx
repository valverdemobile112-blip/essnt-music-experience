import { LinearGradient } from "expo-linear-gradient";
import { router } from "expo-router";
import { Pressable, useWindowDimensions, View } from "react-native";

import { Cover } from "@/components/essnt/Cover";
import { Icon } from "@/components/essnt/Icon";
import { onArt } from "@/components/essnt/ink";
import { Logo } from "@/components/essnt/Logo";
import { AlbumTile, ArtistTile, GlassIcon, NavRow, PlaylistTile, Row, SectionTitle, TabScroll } from "@/components/essnt/parts";
import { T } from "@/components/essnt/T";
import { avatar, getAlbum, getArtist, miles } from "@/lib/catalog";
import { useStore } from "@/lib/store";

const graphite = ["#34343a", "#17171a", "#060607"] as const;

export default function Library() {
  const { width } = useWindowDimensions();
  const liked = useStore((s) => s.liked);
  const playlists = useStore((s) => s.playlists);
  const savedAlbums = useStore((s) => s.savedAlbums);
  const followed = useStore((s) => s.followed);
  const history = useStore((s) => s.history);
  const seconds = useStore((s) => s.seconds);
  const user = useStore((s) => s.user);
  const card = Math.min(width, 640) - 56;
  const name = (user?.name ?? "nico.h").toUpperCase();
  const top = getArtist(followed[0]);
  const stats = [
    { label: "TU EXPERIENCIA MUSICAL", value: miles(seconds / 60), unit: "MINUTOS ESCUCHADOS", foot: `${history.length} canciones recientes · Todo el tiempo` },
    { label: "TU ARTISTA DEL MOMENTO", value: top?.name ?? "—", unit: top ? `${top.listeners} OYENTES` : "SIGUE A UN ARTISTA", foot: `${followed.length} artistas seguidos` },
  ];

  return (
    <TabScroll>
      <View className="flex-row items-center justify-end gap-item px-margin pt-stack">
        <GlassIcon name="clock.arrow.circlepath" label="Historial de reproducción" onPress={() => router.push("/history")} />
        <Pressable accessibilityRole="button" accessibilityLabel="Tu perfil" onPress={() => router.navigate("/profile")} className="active:opacity-70">
          <Cover source={avatar} size={48} radius={24} />
        </Pressable>
      </View>
      <T w="b" className="px-margin pb-item pt-inset text-[40px] leading-[46px]">Biblioteca</T>

      <Row>
        {stats.map((s) => (
          <Pressable key={s.label} accessibilityRole="button" accessibilityLabel={`${s.label}: ${s.value}. Abrir Replay`} onPress={() => router.push("/replay")} className="active:opacity-90" style={{ width: card, height: 190, borderRadius: 28, overflow: "hidden" }}>
            <LinearGradient colors={graphite} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={{ flex: 1, padding: 20, justifyContent: "space-between" }}>
              <View className="flex-row items-start justify-between">
                <T w="m" className="text-[13px] leading-[18px]" style={{ color: onArt.dim, letterSpacing: 1.6 }}>{s.label}</T>
                <Logo size={22} color={onArt.fg} />
              </View>
              <View>
                <T w="b" className="text-[38px] leading-[44px]" style={{ color: onArt.fg, fontVariant: ["tabular-nums"] }}>{s.value}</T>
                <T w="m" className="text-[13px] leading-[18px]" style={{ color: onArt.dim, letterSpacing: 1.6 }}>{s.unit}</T>
              </View>
              <View>
                <T w="s" className="text-[15px] leading-[20px]" style={{ color: onArt.fg, letterSpacing: 1.4 }}>{name}</T>
                <T className="text-[13px] leading-[18px]" style={{ color: onArt.dim }}>{s.foot}</T>
              </View>
            </LinearGradient>
          </Pressable>
        ))}
      </Row>

      <View className="mt-inset">
        <NavRow icon="star.fill" label="Canciones favoritas" value={String(liked.length)} onPress={() => router.push({ pathname: "/playlist/[id]", params: { id: "liked" } })} />
        <NavRow icon="arrow.down.to.line" label="Descargas" onPress={() => router.push("/downloads")} />
        <NavRow icon="folder.fill" label="Música local" onPress={() => router.push({ pathname: "/downloads", params: { kind: "local" } })} last />
      </View>

      <SectionTitle title="Listas de reproducción" action="Nueva lista" onAction={() => router.push("/playlist-edit")} />
      <Row>
        <Pressable accessibilityRole="button" accessibilityLabel="Canciones favoritas" onPress={() => router.push({ pathname: "/playlist/[id]", params: { id: "liked" } })} style={{ width: 148 }} className="gap-stack active:opacity-70">
          <LinearGradient colors={graphite} style={{ width: 148, height: 148, borderRadius: 14, alignItems: "center", justifyContent: "center" }}>
            <Icon name="star.fill" size={56} color={onArt.fg} />
          </LinearGradient>
          <View>
            <T w="m" numberOfLines={1} className="text-[15px] leading-[20px]">Canciones favoritas</T>
            <T className="text-[13px] leading-[18px] text-muted-foreground">{liked.length} pistas</T>
          </View>
        </Pressable>
        {playlists.map((p) => <PlaylistTile key={p.id} playlist={p} />)}
      </Row>

      <SectionTitle title="Álbumes guardados" />
      {savedAlbums.length ? (
        <Row>{savedAlbums.map(getAlbum).filter((x) => x !== undefined).map((a) => <AlbumTile key={a.id} album={a} />)}</Row>
      ) : (
        <T className="px-margin text-[15px] leading-[21px] text-muted-foreground">Guarda un álbum con el botón + de su página y quedará aquí.</T>
      )}

      <SectionTitle title="Artistas seguidos" />
      {followed.length ? (
        <Row>{followed.map(getArtist).filter((x) => x !== undefined).map((a) => <ArtistTile key={a.id} artist={a} />)}</Row>
      ) : (
        <T className="px-margin text-[15px] leading-[21px] text-muted-foreground">Sigue a un artista desde su perfil para tener sus lanzamientos a mano.</T>
      )}
    </TabScroll>
  );
}

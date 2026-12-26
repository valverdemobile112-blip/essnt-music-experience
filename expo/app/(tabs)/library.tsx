import { LinearGradient } from "expo-linear-gradient";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { Pressable, useWindowDimensions, View } from "react-native";

import { Cover } from "@/components/essnt/Cover";
import { Glass } from "@/components/essnt/Glass";
import { Icon } from "@/components/essnt/Icon";
import { onArt } from "@/components/essnt/ink";
import { Logo } from "@/components/essnt/Logo";
import { AlbumTile, ArtistTile, NavRow, PlaylistTile, Row, SectionTitle, TabScroll } from "@/components/essnt/parts";
import { T } from "@/components/essnt/T";
import { avatar, getAlbum, getArtist, getGenre, getTrack, miles } from "@/lib/catalog";
import { tick } from "@/lib/haptics";
import { listYoutubePlaylistsSafe, type YoutubePlaylistSummary } from "@/lib/music-api";
import { useStore } from "@/lib/store";
import { useThemeColors } from "@/lib/theme";

const violetCard = ["#2e1294", "#1b0754", "#08021a"] as const;
const likeGrad = ["#9c86ff", "#6e52e8", "#4f37c2"] as const;

export default function Library() {
  const { width } = useWindowDimensions();
  const c = useThemeColors();
  const liked = useStore((s) => s.liked);
  const playlists = useStore((s) => s.playlists);
  const savedAlbums = useStore((s) => s.savedAlbums);
  const followed = useStore((s) => s.followed);
  const history = useStore((s) => s.history);
  const seconds = useStore((s) => s.seconds);
  const memberSince = useStore((s) => s.memberSince);
  const user = useStore((s) => s.user);
  const youtubeConnected = useStore((s) => s.youtubeConnected);
  const [sortBy, setSortBy] = useState<"reciente" | "az">("reciente");
  const [ytPlaylists, setYtPlaylists] = useState<YoutubePlaylistSummary[]>([]);

  useEffect(() => {
    if (!youtubeConnected) {
      setYtPlaylists([]);
      return;
    }
    listYoutubePlaylistsSafe().then((res) => {
      if (res.ok) setYtPlaylists(res.data.playlists);
    });
  }, [youtubeConnected]);

  const card = Math.min(width - 48, 360);
  const name = (user?.handle ?? user?.name ?? "07.nykolas_").toUpperCase();
  const topArtist = getArtist(followed[0]);
  const topGenre = topArtist ? getGenre(topArtist.genre) : undefined;

  const stats = [
    {
      label: "TU EXPERIENCIA MUSICAL",
      value: miles(seconds / 60),
      unit: "MINUTOS ESCUCHADOS",
      foot: `${history.length} reproducciones recientes · Todo el tiempo`,
      rightTop: "MIEMBRO DESDE",
      rightBottom: memberSince,
    },
    {
      label: "TU ARTISTA PRINCIPAL",
      value: topArtist?.name ?? "—",
      unit: topArtist ? `${topArtist.listeners} OYENTES` : "SIGUE A UN ARTISTA",
      foot: `${followed.length} artistas seguidos · ${topGenre?.name ?? "Sin género"}`,
      rightTop: "FAVORITAS",
      rightBottom: `${liked.length}`,
    },
  ];

  const sortedPlaylists = [...playlists].sort((a, b) =>
    sortBy === "az" ? a.title.localeCompare(b.title) : 0,
  );

  return (
    <TabScroll>
      {/* Floating glass pill top-right with history + avatar matching screenshot */}
      <View className="flex-row items-center justify-end px-margin pt-stack">
        <Glass radius={26} style={{ flexDirection: "row", alignItems: "center", padding: 4, gap: 6 }}>
          <Pressable
            accessibilityRole="button"
            accessibilityLabel="Historial de reproducción"
            onPress={() => router.push("/history")}
            className="h-[40px] w-[40px] items-center justify-center rounded-full active:opacity-60"
          >
            <Icon name="clock.arrow.circlepath" size={20} />
          </Pressable>
          <Pressable accessibilityRole="button" accessibilityLabel="Tu perfil" onPress={() => router.navigate("/profile")} className="active:opacity-75">
            <Cover source={avatar} size={40} radius={20} />
          </Pressable>
        </Glass>
      </View>

      <T w="b" className="px-margin pb-item pt-stack text-[40px] leading-[46px]">Biblioteca</T>

      {/* Vibrant purple stats cards matching screenshot */}
      <Row>
        {stats.map((s) => (
          <Pressable
            key={s.label}
            accessibilityRole="button"
            accessibilityLabel={`${s.label}: ${s.value}. Abrir Replay`}
            onPress={() => router.push("/replay")}
            className="active:opacity-90"
            style={{ width: card, height: 196, borderRadius: 28, overflow: "hidden" }}
          >
            <LinearGradient colors={violetCard} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={{ flex: 1, padding: 20, justifyContent: "space-between" }}>
              <View className="flex-row items-start justify-between">
                <T w="m" className="text-[12px] leading-[16px]" style={{ color: "rgba(255,255,255,0.72)", letterSpacing: 1.4 }}>
                  {s.label}
                </T>
                <Logo size={20} color="#ffffff" />
              </View>
              <View>
                <T w="b" className="text-[38px] leading-[44px]" style={{ color: "#ffffff", fontVariant: ["tabular-nums"] }}>
                  {s.value}
                </T>
                <T w="m" className="text-[12px] leading-[16px]" style={{ color: "rgba(255,255,255,0.76)", letterSpacing: 1.4 }}>
                  {s.unit}
                </T>
              </View>
              <View className="flex-row items-end justify-between">
                <View className="flex-1 pr-stack">
                  <T w="s" numberOfLines={1} className="text-[14px] leading-[19px]" style={{ color: "#ffffff", letterSpacing: 1.1 }}>
                    {name}
                  </T>
                  <T numberOfLines={1} className="text-[12px] leading-[16px]" style={{ color: onArt.dim }}>
                    {s.foot}
                  </T>
                </View>
                <View className="items-end">
                  <T className="text-[10px]" style={{ color: "rgba(255,255,255,0.68)", letterSpacing: 1 }}>
                    {s.rightTop}
                  </T>
                  <T w="s" className="text-[15px]" style={{ color: "#ffffff", fontVariant: ["tabular-nums"] }}>
                    {s.rightBottom}
                  </T>
                </View>
              </View>
            </LinearGradient>
          </Pressable>
        ))}
      </Row>

      <View className="mt-inset">
        <NavRow icon="arrow.down.to.line" label="Descargas" onPress={() => router.push("/downloads")} />
        <NavRow icon="folder.fill" label="Música local" onPress={() => router.push({ pathname: "/downloads", params: { kind: "local" } })} />
        <NavRow icon="clock" label="Historial" value={`${history.length}`} onPress={() => router.push("/history")} last />
      </View>

      <SectionTitle
        title="Listas de reproducción"
        action={sortBy === "reciente" ? "Ordenar A-Z" : "Reciente"}
        onAction={() => {
          tick();
          setSortBy(sortBy === "reciente" ? "az" : "reciente");
        }}
      />
      <Row>
        <Pressable
          accessibilityRole="button"
          accessibilityLabel="Canciones favoritas"
          onPress={() => router.push({ pathname: "/playlist/[id]", params: { id: "liked" } })}
          style={{ width: 152 }}
          className="gap-stack active:opacity-75"
        >
          <LinearGradient colors={likeGrad} style={{ width: 152, height: 152, borderRadius: 16, alignItems: "center", justifyContent: "center" }}>
            <Icon name="hand.thumbsup.fill" size={58} color="#ffffff" />
          </LinearGradient>
          <View>
            <T w="m" numberOfLines={1} className="text-[15px] leading-[20px]">Música que me gusta</T>
            <T className="text-[13px] leading-[18px] text-muted-foreground">{liked.length} pistas</T>
          </View>
        </Pressable>
        {sortedPlaylists.map((p) => (
          <PlaylistTile key={p.id} playlist={p} width={152} />
        ))}
        <Pressable
          accessibilityRole="button"
          accessibilityLabel="Nueva lista"
          onPress={() => router.push("/playlist-edit")}
          style={{ width: 152 }}
          className="gap-stack active:opacity-75"
        >
          <View className="items-center justify-center rounded-card border border-border bg-secondary" style={{ width: 152, height: 152 }}>
            <Icon name="plus" size={38} color={c.mutedForeground} />
          </View>
          <T w="m" className="text-[15px] leading-[20px] text-muted-foreground">Nueva lista</T>
        </Pressable>
      </Row>

      {ytPlaylists.length > 0 ? (
        <>
          <SectionTitle title="Tus playlists de YouTube" />
          <View className="mx-margin overflow-hidden rounded-card bg-card">
            {ytPlaylists.map((pl, i) => (
              <Pressable
                key={pl.id}
                accessibilityRole="button"
                onPress={() => router.navigate("/search")}
                className={`min-h-[60px] flex-row items-center gap-item px-inset active:bg-secondary ${i === ytPlaylists.length - 1 ? "" : "border-b-hairline border-border"}`}
              >
                <Icon name="play.circle" size={24} />
                <View className="flex-1">
                  <T w="m" numberOfLines={1} className="text-[16px]">{pl.title}</T>
                  <T className="text-[13px] text-muted-foreground">{pl.count} canciones en YouTube</T>
                </View>
                <Icon name="chevron.right" size={16} color={c.mutedForeground} />
              </Pressable>
            ))}
          </View>
        </>
      ) : null}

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

      {getTrack(history[0]?.id) ? <View className="h-[12px]" /> : null}
    </TabScroll>
  );
}

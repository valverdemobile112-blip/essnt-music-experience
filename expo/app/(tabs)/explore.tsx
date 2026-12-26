import { LinearGradient } from "expo-linear-gradient";
import { router } from "expo-router";
import { useState } from "react";
import { Pressable, ScrollView, useWindowDimensions, View } from "react-native";

import { Cover, Mosaic } from "@/components/essnt/Cover";
import { Glass } from "@/components/essnt/Glass";
import { Icon } from "@/components/essnt/Icon";
import { onArt } from "@/components/essnt/ink";
import { AlbumTile, ArtistTile, PlaylistTile, Row, SectionTitle, TabScroll } from "@/components/essnt/parts";
import { T } from "@/components/essnt/T";
import { TrackRow } from "@/components/essnt/TrackRow";
import { albums, artists, editorial, genres, getTrack } from "@/lib/catalog";
import { tick } from "@/lib/haptics";
import { playTracks } from "@/lib/store";
import { useThemeColors } from "@/lib/theme";

const trending = ["neon-1", "calle-1", "vidrio-2", "rojo-1", "marea-1"].map(getTrack).filter((x) => x !== undefined);
const filters = [
  { id: "todo", label: "Todo" },
  { id: "tendencias", label: "Tendencias" },
  { id: "lanzamientos", label: "Nuevos" },
  { id: "generos", label: "Géneros" },
  { id: "editoriales", label: "Editoriales" },
] as const;

type FilterId = (typeof filters)[number]["id"];

export default function Explore() {
  const c = useThemeColors();
  const { width } = useWindowDimensions();
  const [filter, setFilter] = useState<FilterId>("todo");
  const tile = (Math.min(width, 640) - 40 - 12) / 2;

  const show = (section: FilterId) => filter === "todo" || filter === section;

  return (
    <TabScroll>
      <View className="flex-row items-center justify-between px-margin pb-stack pt-inset">
        <T w="b" className="text-[36px] leading-[42px]">Explorar</T>
        <Pressable accessibilityRole="button" accessibilityLabel="Ir a Buscar" onPress={() => router.navigate("/search")} className="active:opacity-75">
          <Glass radius={22} style={{ width: 44, height: 44, alignItems: "center", justifyContent: "center" }}>
            <Icon name="magnifyingglass" size={20} />
          </Glass>
        </Pressable>
      </View>

      {/* Category Filter Pills */}
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ paddingHorizontal: 20, gap: 8, paddingVertical: 8 }}>
        {filters.map((f) => {
          const active = filter === f.id;
          return (
            <Pressable
              key={f.id}
              accessibilityRole="button"
              accessibilityState={{ selected: active }}
              onPress={() => {
                tick();
                setFilter(f.id);
              }}
              className={`min-h-[38px] items-center justify-center rounded-full px-inset active:opacity-75 ${active ? "bg-primary" : "bg-secondary"}`}
            >
              <T w={active ? "s" : "m"} className={`text-[14px] ${active ? "text-primary-foreground" : "text-foreground"}`}>
                {f.label}
              </T>
            </Pressable>
          );
        })}
      </ScrollView>

      {show("lanzamientos") ? (
        <>
          <SectionTitle title="Álbumes destacados" />
          <Row>
            {albums.filter((a) => a.year === 2026).map((a) => (
              <AlbumTile key={a.id} album={a} width={172} />
            ))}
          </Row>
        </>
      ) : null}

      {show("tendencias") ? (
        <>
          <SectionTitle title="Tendencias y rankings" action="Reproducir" onAction={() => playTracks(trending.map((x) => x.id), 0, "Tendencias")} />
          <View className="px-margin">
            {trending.map((track, i) => (
              <TrackRow key={track.id} track={track} rank={i + 1} onPress={() => playTracks(trending.map((x) => x.id), i, "Tendencias")} />
            ))}
          </View>
        </>
      ) : null}

      {show("generos") ? (
        <>
          <SectionTitle title="Categorías y géneros" />
          <View className="flex-row flex-wrap gap-item px-margin">
            {genres.map((g) => (
              <Pressable
                key={g.id}
                accessibilityRole="button"
                accessibilityLabel={`Género ${g.name}`}
                onPress={() => router.push({ pathname: "/genre/[id]", params: { id: g.id } })}
                className="active:opacity-80"
                style={{ width: tile, height: 86, borderRadius: 20, overflow: "hidden" }}
              >
                <LinearGradient
                  colors={[g.tint, "rgba(8,8,12,0.88)"]}
                  start={{ x: 0, y: 0 }}
                  end={{ x: 1, y: 1 }}
                  style={{ flex: 1, padding: 14, justifyContent: "flex-end" }}
                >
                  <T w="s" className="text-[17px] leading-[22px]" style={{ color: onArt.fg }}>
                    {g.name}
                  </T>
                </LinearGradient>
              </Pressable>
            ))}
          </View>
        </>
      ) : null}

      {show("todo") ? (
        <>
          <SectionTitle title="Artistas emergentes" />
          <Row>{artists.map((a) => <ArtistTile key={a.id} artist={a} />)}</Row>

          <SectionTitle title="Clásicos recientes" />
          <Row>{albums.filter((a) => a.year !== 2026).map((a) => <AlbumTile key={a.id} album={a} />)}</Row>
        </>
      ) : null}

      {show("editoriales") ? (
        <>
          <SectionTitle title="Playlists editoriales" />
          <Row>{editorial.map((p) => <PlaylistTile key={p.id} playlist={p} width={160} />)}</Row>
          <View className="pt-item">
            {editorial.map((p) => (
              <Pressable
                key={`row-${p.id}`}
                accessibilityRole="button"
                onPress={() => router.push({ pathname: "/playlist/[id]", params: { id: p.id } })}
                className="min-h-[78px] flex-row items-center gap-item px-margin active:bg-secondary"
              >
                <Mosaic tracks={p.trackIds.map(getTrack).filter((x) => x !== undefined)} size={60} radius={12} />
                <View className="flex-1">
                  <T w="m" className="text-[17px] leading-[22px]">{p.title}</T>
                  <T className="text-[14px] leading-[19px] text-muted-foreground">{p.description}</T>
                </View>
                <Icon name="chevron.right" size={16} color={c.mutedForeground} />
              </Pressable>
            ))}
          </View>
        </>
      ) : null}

      {/* Quick shortcut to real search */}
      <View className="px-margin pt-group">
        <Pressable accessibilityRole="button" onPress={() => router.navigate("/search")} className="active:opacity-80">
          <Glass radius={22} style={{ padding: 16, flexDirection: "row", alignItems: "center", gap: 12 }}>
            <Cover source={albums[0].cover} size={46} radius={10} />
            <View className="flex-1">
              <T w="s" className="text-[16px]">Buscar en YouTube y biblioteca</T>
              <T className="text-[13px] text-muted-foreground">Abre la experiencia Buscar 2.0 con resultados reales</T>
            </View>
            <Icon name="arrow.right" size={18} color={c.mutedForeground} />
          </Glass>
        </Pressable>
      </View>
    </TabScroll>
  );
}

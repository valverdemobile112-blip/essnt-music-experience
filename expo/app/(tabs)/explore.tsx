import { router } from "expo-router";
import { useState } from "react";
import { KeyboardAvoidingView, Platform, Pressable, TextInput, useWindowDimensions, View } from "react-native";

import { Mosaic } from "@/components/essnt/Cover";
import { Icon } from "@/components/essnt/Icon";
import { font, onArt } from "@/components/essnt/ink";
import { AlbumTile, ArtistTile, Empty, PlaylistTile, Row, SectionTitle, TabScroll } from "@/components/essnt/parts";
import { T } from "@/components/essnt/T";
import { TrackRow } from "@/components/essnt/TrackRow";
import { albums, artists, editorial, genres, getTrack, search } from "@/lib/catalog";
import { keyboardScrollProps } from "@/lib/motion";
import { playTracks } from "@/lib/store";
import { useThemeColors } from "@/lib/theme";

const trending = ["neon-1", "calle-1", "vidrio-2", "rojo-1", "marea-1"].map(getTrack).filter((x) => x !== undefined);

export default function Explore() {
  const c = useThemeColors();
  const { width } = useWindowDimensions();
  const [query, setQuery] = useState("");
  const found = query.trim() ? search(query) : null;
  const none = found && !found.tracks.length && !found.albums.length && !found.artists.length && !found.playlists.length;
  const tile = (Math.min(width, 640) - 40 - 12) / 2;

  return (
    <KeyboardAvoidingView style={{ flex: 1 }} behavior={Platform.OS === "ios" ? "padding" : "height"}>
      <TabScroll {...keyboardScrollProps}>
        <T w="b" className="px-margin pt-inset text-[34px] leading-[41px]">Explorar</T>
        <View className="mx-margin mt-item min-h-[48px] flex-row items-center gap-stack rounded-full bg-secondary px-inset">
          <Icon name="magnifyingglass" size={20} color={c.mutedForeground} />
          <TextInput
            accessibilityLabel="Buscar"
            value={query}
            onChangeText={setQuery}
            placeholder="Canciones, artistas, álbumes"
            placeholderTextColor={c.mutedForeground}
            returnKeyType="search"
            autoCorrect={false}
            className="min-h-[48px] flex-1 text-[17px] text-foreground"
            style={{ fontFamily: font.r }}
          />
          {query ? (
            <Pressable accessibilityRole="button" accessibilityLabel="Borrar búsqueda" onPress={() => setQuery("")} hitSlop={10} className="active:opacity-50">
              <Icon name="xmark.circle.fill" size={20} color={c.mutedForeground} />
            </Pressable>
          ) : null}
        </View>

        {found ? (
          none ? (
            <Empty icon="magnifyingglass" title="Sin resultados" body={`No encontramos nada para “${query.trim()}” en el catálogo de muestra.`} />
          ) : (
            <>
              {found.tracks.length ? (
                <>
                  <SectionTitle title="Canciones" />
                  <View className="px-margin">
                    {found.tracks.slice(0, 6).map((track, i, all) => (
                      <TrackRow key={track.id} track={track} onPress={() => playTracks(all.map((x) => x.id), i, "Búsqueda")} />
                    ))}
                  </View>
                </>
              ) : null}
              {found.artists.length ? (<><SectionTitle title="Artistas" /><Row>{found.artists.map((a) => <ArtistTile key={a.id} artist={a} />)}</Row></>) : null}
              {found.albums.length ? (<><SectionTitle title="Álbumes" /><Row>{found.albums.map((a) => <AlbumTile key={a.id} album={a} />)}</Row></>) : null}
              {found.playlists.length ? (<><SectionTitle title="Playlists" /><Row>{found.playlists.map((p) => <PlaylistTile key={p.id} playlist={p} />)}</Row></>) : null}
            </>
          )
        ) : (
          <>
            <SectionTitle title="Géneros" />
            <View className="flex-row flex-wrap gap-item px-margin">
              {genres.map((g) => (
                <Pressable key={g.id} accessibilityRole="button" accessibilityLabel={`Género ${g.name}`} onPress={() => router.push({ pathname: "/genre/[id]", params: { id: g.id } })} className="active:opacity-80" style={{ width: tile, height: 84, borderRadius: 18, backgroundColor: g.tint, padding: 14, justifyContent: "flex-end" }}>
                  <T w="s" className="text-[19px] leading-[24px]" style={{ color: onArt.fg }}>{g.name}</T>
                </Pressable>
              ))}
            </View>

            <SectionTitle title="Tendencias" />
            <View className="px-margin">
              {trending.map((track, i) => (
                <TrackRow key={track.id} track={track} rank={i + 1} onPress={() => playTracks(trending.map((x) => x.id), i, "Tendencias")} />
              ))}
            </View>

            <SectionTitle title="Artistas" />
            <Row>{artists.map((a) => <ArtistTile key={a.id} artist={a} />)}</Row>

            <SectionTitle title="Nuevos lanzamientos" />
            <Row>{albums.filter((a) => a.year === 2026).map((a) => <AlbumTile key={a.id} album={a} />)}</Row>

            <SectionTitle title="Álbumes" />
            <Row>{albums.filter((a) => a.year !== 2026).map((a) => <AlbumTile key={a.id} album={a} />)}</Row>

            <SectionTitle title="Colecciones editoriales" />
            <View>
              {editorial.map((p) => (
                <Pressable key={p.id} accessibilityRole="button" onPress={() => router.push({ pathname: "/playlist/[id]", params: { id: p.id } })} className="min-h-[80px] flex-row items-center gap-item px-margin active:bg-secondary">
                  <Mosaic tracks={p.trackIds.map(getTrack).filter((x) => x !== undefined)} size={64} radius={12} />
                  <View className="flex-1">
                    <T w="m" className="text-[17px] leading-[22px]">{p.title}</T>
                    <T className="text-[15px] leading-[20px] text-muted-foreground">{p.description}</T>
                  </View>
                  <Icon name="chevron.right" size={16} color={c.mutedForeground} />
                </Pressable>
              ))}
            </View>
          </>
        )}
      </TabScroll>
    </KeyboardAvoidingView>
  );
}

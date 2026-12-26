import { Image } from "expo-image";
import { router } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { KeyboardAvoidingView, Platform, Pressable, ScrollView, TextInput, View } from "react-native";

import { Cover } from "@/components/essnt/Cover";
import { Glass } from "@/components/essnt/Glass";
import { Icon } from "@/components/essnt/Icon";
import { font } from "@/components/essnt/ink";
import { AlbumTile, ArtistTile, Empty, PlaylistTile, Row, SectionTitle, TabScroll } from "@/components/essnt/parts";
import { TrackListSkeleton } from "@/components/essnt/Skeleton";
import { T } from "@/components/essnt/T";
import { TrackRow } from "@/components/essnt/TrackRow";
import { useToast } from "@/components/ui/Toast";
import { albumOf, avatar, genres, search as localSearch, tracks } from "@/lib/catalog";
import { keyboardScrollProps } from "@/lib/motion";
import { searchSongsCached, type ExternalSong } from "@/lib/music-api";
import { tick } from "@/lib/haptics";
import { addSearch, clearSearchHistory, playTracks, removeSearch, useStore } from "@/lib/store";
import { useThemeColors } from "@/lib/theme";

type SourceTab = "youtube" | "biblioteca" | "todo";

export default function SearchScreen() {
  const c = useThemeColors();
  const toast = useToast();
  const searchHistory = useStore((s) => s.searchHistory);
  const [query, setQuery] = useState("");
  const [tab, setTab] = useState<SourceTab>("youtube");
  const [loading, setLoading] = useState(false);
  const [apiError, setApiError] = useState<string | null>(null);
  const [ytResults, setYtResults] = useState<ExternalSong[]>([]);

  const trimmed = query.trim();
  const local = trimmed ? localSearch(trimmed) : null;
  const genreHits = trimmed ? genres.filter((g) => g.name.toLowerCase().includes(trimmed.toLowerCase())) : [];

  const runYoutubeSearch = useCallback(async (q: string, force = false) => {
    if (q.trim().length < 2) {
      setYtResults([]);
      setApiError(null);
      return;
    }
    setLoading(true);
    setApiError(null);
    const res = await searchSongsCached(q, force);
    setLoading(false);
    if (res.ok) {
      setYtResults(res.data.songs);
    } else {
      setYtResults([]);
      setApiError(res.message);
    }
  }, []);

  useEffect(() => {
    if (!trimmed) {
      setYtResults([]);
      setApiError(null);
      setLoading(false);
      return;
    }
    if (tab === "biblioteca") return;
    const timer = setTimeout(() => {
      void runYoutubeSearch(trimmed);
    }, 360);
    return () => clearTimeout(timer);
  }, [trimmed, tab, runYoutubeSearch]);

  const submit = () => {
    if (trimmed) {
      addSearch(trimmed);
      if (tab !== "biblioteca") void runYoutubeSearch(trimmed, true);
    }
  };

  const applySuggestion = (term: string) => {
    tick();
    setQuery(term);
    addSearch(term);
  };

  const localEmpty =
    local &&
    !local.tracks.length &&
    !local.albums.length &&
    !local.artists.length &&
    !local.playlists.length &&
    !genreHits.length;

  return (
    <KeyboardAvoidingView style={{ flex: 1 }} behavior={Platform.OS === "ios" ? "padding" : "height"}>
      <TabScroll {...keyboardScrollProps}>
        {/* Floating Liquid Glass search bar + Avatar matching screenshot */}
        <View className="flex-row items-center gap-item px-margin pt-stack">
          <View className="flex-1">
            <Glass radius={26} style={{ minHeight: 50, flexDirection: "row", alignItems: "center", paddingHorizontal: 14, gap: 8 }}>
              <Icon name="magnifyingglass" size={19} color={c.mutedForeground} />
              <TextInput
                accessibilityLabel="Buscar canciones, artistas, letras y más"
                value={query}
                onChangeText={setQuery}
                onSubmitEditing={submit}
                placeholder="Artistas, canciones, letras y m..."
                placeholderTextColor={c.mutedForeground}
                returnKeyType="search"
                autoCorrect={false}
                className="min-h-[46px] flex-1 text-[16px] text-foreground"
                style={{ fontFamily: font.r }}
              />
              {query ? (
                <Pressable accessibilityRole="button" accessibilityLabel="Limpiar búsqueda" onPress={() => setQuery("")} hitSlop={8} className="active:opacity-50">
                  <Icon name="xmark.circle.fill" size={19} color={c.mutedForeground} />
                </Pressable>
              ) : null}
            </Glass>
          </View>
          <Pressable accessibilityRole="button" accessibilityLabel="Tu perfil" onPress={() => router.navigate("/profile")} className="active:opacity-75">
            <Cover source={avatar} size={42} radius={21} />
          </Pressable>
        </View>

        {/* Segmented pill tabs matching screenshot */}
        <View className="mx-margin mt-item flex-row rounded-full bg-secondary p-[4px]">
          {([
            { id: "youtube", label: "YouTube" },
            { id: "biblioteca", label: "Biblioteca" },
            { id: "todo", label: "Todo" },
          ] as const).map((item) => {
            const active = tab === item.id;
            return (
              <Pressable
                key={item.id}
                accessibilityRole="tab"
                accessibilityState={{ selected: active }}
                onPress={() => {
                  tick();
                  setTab(item.id);
                }}
                className={`min-h-[38px] flex-1 items-center justify-center rounded-full ${active ? "bg-background" : ""}`}
                style={active ? { shadowColor: "#000", shadowOpacity: 0.08, shadowRadius: 6, shadowOffset: { width: 0, height: 2 } } : undefined}
              >
                <T w={active ? "s" : "m"} className={`text-[14px] ${active ? "text-foreground" : "text-muted-foreground"}`}>
                  {item.label}
                </T>
              </Pressable>
            );
          })}
        </View>

        {!trimmed ? (
          <>
            {/* Recent Searches matching screenshot */}
            <View className="flex-row items-center justify-between px-margin pb-stack pt-margin">
              <T w="b" className="text-[20px] leading-[26px]">Búsquedas recientes</T>
              {searchHistory.length ? (
                <Pressable accessibilityRole="button" onPress={clearSearchHistory} className="min-h-[36px] justify-center active:opacity-50">
                  <T w="m" className="text-[15px] text-foreground">Borrar</T>
                </Pressable>
              ) : null}
            </View>

            {searchHistory.length ? (
              <View className="px-margin">
                {searchHistory.map((term, i) => {
                  const matchedTrack = tracks.find(
                    (t) =>
                      t.title.toLowerCase().includes(term.toLowerCase()) ||
                      term.toLowerCase().includes(t.title.toLowerCase()),
                  ) ?? tracks[i % tracks.length];
                  return (
                    <View key={term} className="min-h-[62px] flex-row items-center gap-item">
                      <Pressable
                        accessibilityRole="button"
                        onPress={() => applySuggestion(term)}
                        className="flex-1 flex-row items-center gap-item active:opacity-70"
                      >
                        <Cover source={albumOf(matchedTrack).cover} size={46} radius={10} />
                        <View className="flex-1">
                          <T w="m" numberOfLines={1} className="text-[16px] leading-[21px]">{term}</T>
                          <T numberOfLines={1} className="text-[13px] text-muted-foreground">Búsqueda reciente</T>
                        </View>
                      </Pressable>
                      <Pressable
                        accessibilityRole="button"
                        accessibilityLabel={`Quitar ${term}`}
                        onPress={() => {
                          tick();
                          removeSearch(term);
                        }}
                        className="h-[40px] w-[36px] items-center justify-center active:opacity-50"
                      >
                        <Icon name="xmark" size={16} color={c.mutedForeground} />
                      </Pressable>
                    </View>
                  );
                })}
              </View>
            ) : (
              <Empty
                icon="magnifyingglass"
                title="Explora todo el catálogo"
                body="Busca canciones, artistas, álbumes o géneros en YouTube y en tu biblioteca."
              />
            )}

            <SectionTitle title="Sugerencias rápidas" />
            <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ paddingHorizontal: 20, gap: 8 }}>
              {["KAIRO", "Marea Baja", "Trap", "Electrónica", "NOVA K", "Pop", "R&B"].map((chip) => (
                <Pressable
                  key={chip}
                  accessibilityRole="button"
                  onPress={() => applySuggestion(chip)}
                  className="min-h-[38px] items-center justify-center rounded-full border border-border bg-card px-inset active:opacity-75"
                >
                  <T w="m" className="text-[14px]">{chip}</T>
                </Pressable>
              ))}
            </ScrollView>
          </>
        ) : (
          <>
            {/* YouTube API Results */}
            {tab !== "biblioteca" ? (
              <View className="pt-item">
                <SectionTitle
                  title="Resultados de YouTube"
                  action={apiError ? "Reintentar" : undefined}
                  onAction={() => void runYoutubeSearch(trimmed, true)}
                />
                {loading ? (
                  <TrackListSkeleton rows={4} />
                ) : apiError ? (
                  <View className="mx-margin gap-stack rounded-card border border-border bg-card p-inset">
                    <View className="flex-row items-center gap-stack">
                      <Icon name="exclamationmark.triangle" size={18} color={c.mutedForeground} />
                      <T w="s" className="text-[15px]">API no disponible temporalmente</T>
                    </View>
                    <T className="text-[14px] leading-[19px] text-muted-foreground">{apiError}</T>
                    <T className="text-[12px] text-muted-foreground">Mostrando resultados de tu biblioteca local abajo.</T>
                  </View>
                ) : ytResults.length > 0 ? (
                  <View className="px-margin">
                    {ytResults.map((song) => (
                      <Pressable
                        key={song.videoId}
                        accessibilityRole="button"
                        onPress={() => {
                          addSearch(trimmed);
                          toast.show({
                            message: `Encontrado en YouTube: ${song.title}. La reproducción directa requiere audio con licencia.`,
                          });
                        }}
                        className="min-h-[64px] flex-row items-center gap-item active:opacity-70"
                      >
                        <Image
                          source={{ uri: song.thumbnail }}
                          contentFit="cover"
                          style={{ width: 52, height: 52, borderRadius: 10, backgroundColor: c.secondary }}
                        />
                        <View className="flex-1">
                          <T w="m" numberOfLines={1} className="text-[16px] leading-[21px]">{song.title}</T>
                          <T numberOfLines={1} className="text-[13px] text-muted-foreground">
                            {song.artist} · {song.channel}
                          </T>
                        </View>
                        <Icon name="play.circle" size={24} color={c.mutedForeground} />
                      </Pressable>
                    ))}
                  </View>
                ) : (
                  <T className="px-margin text-[14px] text-muted-foreground">
                    Sin resultados en YouTube para “{trimmed}”.
                  </T>
                )}
              </View>
            ) : null}

            {/* Local / Library results */}
            {local ? (
              localEmpty && (tab === "biblioteca" || apiError) ? (
                <Empty
                  icon="magnifyingglass"
                  title="Sin resultados"
                  body={`No encontramos nada para “${trimmed}” en tu biblioteca.`}
                />
              ) : (
                <>
                  {local.tracks.length ? (
                    <>
                      <SectionTitle title="Canciones en tu biblioteca" />
                      <View className="px-margin">
                        {local.tracks.slice(0, 8).map((track, i, all) => (
                          <TrackRow
                            key={track.id}
                            track={track}
                            onPress={() => {
                              addSearch(trimmed);
                              playTracks(all.map((x) => x.id), i, "Búsqueda");
                            }}
                          />
                        ))}
                      </View>
                    </>
                  ) : null}
                  {local.artists.length ? (
                    <>
                      <SectionTitle title="Artistas" />
                      <Row>{local.artists.map((a) => <ArtistTile key={a.id} artist={a} />)}</Row>
                    </>
                  ) : null}
                  {local.albums.length ? (
                    <>
                      <SectionTitle title="Álbumes" />
                      <Row>{local.albums.map((a) => <AlbumTile key={a.id} album={a} />)}</Row>
                    </>
                  ) : null}
                  {local.playlists.length ? (
                    <>
                      <SectionTitle title="Playlists" />
                      <Row>{local.playlists.map((p) => <PlaylistTile key={p.id} playlist={p} />)}</Row>
                    </>
                  ) : null}
                  {genreHits.length ? (
                    <>
                      <SectionTitle title="Géneros" />
                      <Row>
                        {genreHits.map((g) => (
                          <Pressable
                            key={g.id}
                            accessibilityRole="button"
                            onPress={() => router.push({ pathname: "/genre/[id]", params: { id: g.id } })}
                            className="min-h-[48px] items-center justify-center rounded-full px-margin active:opacity-80"
                            style={{ backgroundColor: g.tint }}
                          >
                            <T w="s" className="text-[15px]" style={{ color: "#ffffff" }}>{g.name}</T>
                          </Pressable>
                        ))}
                      </Row>
                    </>
                  ) : null}
                </>
              )
            ) : null}
          </>
        )}
      </TabScroll>
    </KeyboardAvoidingView>
  );
}

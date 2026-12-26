import { Image } from "expo-image";
import { LinearGradient } from "expo-linear-gradient";
import { router, useLocalSearchParams } from "expo-router";
import { Pressable, ScrollView, useWindowDimensions, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { Icon } from "@/components/essnt/Icon";
import { AlbumTile, DockedMini, Empty, GlassIcon, Row, SectionTitle, useStackClearance } from "@/components/essnt/parts";
import { T } from "@/components/essnt/T";
import { TrackRow } from "@/components/essnt/TrackRow";
import { artistAlbums, artistTracks, getAlbum, getArtist, getGenre } from "@/lib/catalog";
import { impact } from "@/lib/haptics";
import { playTracks, toggleFollow, useStore } from "@/lib/store";
import { useThemeColors } from "@/lib/theme";

export default function ArtistScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const insets = useSafeAreaInsets();
  const { width } = useWindowDimensions();
  const c = useThemeColors();
  const bottom = useStackClearance();
  const following = useStore((s) => s.followed.includes(id));
  const artist = getArtist(id);
  if (!artist) {
    return <View className="flex-1 justify-center bg-background"><Empty icon="person" title="Artista no encontrado" body="No está en el catálogo de muestra." action="Volver" onAction={() => router.back()} /></View>;
  }
  const songs = artistTracks(artist.id);
  const ids = songs.map((x) => x.id);
  const size = Math.min(width, 640);
  return (
    <View className="flex-1 bg-background">
      <ScrollView showsVerticalScrollIndicator={false} contentContainerStyle={{ paddingBottom: bottom }}>
        <View style={{ width: size, height: size * 0.92, alignSelf: "center" }}>
          <Image source={getAlbum(artist.albumId)?.cover} contentFit="cover" transition={200} style={{ flex: 1 }} />
          <LinearGradient colors={[`${c.background}00`, c.background]} style={{ position: "absolute", left: 0, right: 0, bottom: 0, height: "55%" }} />
          <View style={{ position: "absolute", left: 20, right: 20, bottom: 0 }}>
            <T w="b" className="text-[40px] leading-[46px]">{artist.name}</T>
            <T className="text-[15px] leading-[20px] text-muted-foreground">{getGenre(artist.genre)?.name} · {artist.listeners} oyentes mensuales</T>
          </View>
        </View>
        <View className="flex-row items-center gap-item px-margin pt-inset">
          <Pressable accessibilityRole="button" accessibilityState={{ selected: following }} onPress={() => { impact(); toggleFollow(artist.id); }} className={`min-h-[48px] items-center justify-center rounded-full px-group active:opacity-70 ${following ? "bg-secondary" : "border border-foreground"}`}>
            <T w="s" className="text-[16px]">{following ? "Siguiendo" : "Seguir"}</T>
          </Pressable>
          <View className="flex-1" />
          <Pressable accessibilityRole="button" accessibilityLabel={`Reproducir a ${artist.name}`} onPress={() => { impact(); playTracks(ids, 0, artist.name); }} className="h-[56px] w-[56px] items-center justify-center rounded-full bg-primary active:opacity-80">
            <Icon name="play.fill" size={24} color={c.primaryForeground} />
          </Pressable>
        </View>

        <SectionTitle title="Populares" />
        <View className="px-margin">
          {songs.slice(0, 5).map((track, i) => <TrackRow key={track.id} track={track} rank={i + 1} duration onPress={() => playTracks(ids, i, artist.name)} />)}
        </View>

        <SectionTitle title="Discografía" />
        <Row>{artistAlbums(artist.id).map((a) => <AlbumTile key={a.id} album={a} />)}</Row>

        <SectionTitle title="Acerca de" />
        <T className="px-margin text-[17px] leading-[24px] text-muted-foreground">{artist.bio}</T>
      </ScrollView>
      <View style={{ position: "absolute", top: insets.top + 8, left: 16 }}>
        <GlassIcon name="chevron.left" label="Atrás" onPress={() => router.back()} />
      </View>
      <DockedMini />
    </View>
  );
}

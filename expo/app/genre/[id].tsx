import { Stack, useLocalSearchParams } from "expo-router";
import { FlatList, View } from "react-native";

import { ArtistTile, DockedMini, Empty, Row, SectionTitle, useStackClearance } from "@/components/essnt/parts";
import { T } from "@/components/essnt/T";
import { TrackRow } from "@/components/essnt/TrackRow";
import { artists, genreTracks, getGenre } from "@/lib/catalog";
import { playTracks } from "@/lib/store";

export default function GenreScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const bottom = useStackClearance();
  const genre = getGenre(id);
  const songs = genreTracks(id);
  const ids = songs.map((x) => x.id);
  const name = genre?.name ?? "Género";
  return (
    <View className="flex-1 bg-background">
      <Stack.Screen options={{ title: name }} />
      <FlatList
        data={songs}
        keyExtractor={(x) => x.id}
        contentInsetAdjustmentBehavior="automatic"
        contentContainerStyle={{ paddingBottom: bottom }}
        ListHeaderComponent={
          <View>
            <View className="mx-margin mt-stack justify-end rounded-hero p-margin" style={{ height: 132, backgroundColor: genre?.tint }}>
              <T w="b" className="text-[34px] leading-[40px]" style={{ color: "#F4F2EE" }}>{name}</T>
            </View>
            <SectionTitle title="Artistas" />
            <Row>{artists.filter((a) => a.genre === id).map((a) => <ArtistTile key={a.id} artist={a} />)}</Row>
            <SectionTitle title="Canciones" />
          </View>
        }
        ListEmptyComponent={<Empty icon="music.note" title="Sin canciones" body="Este género aún no tiene música en el catálogo de muestra." />}
        renderItem={({ item, index }) => <View className="px-margin"><TrackRow track={item} duration onPress={() => playTracks(ids, index, name)} /></View>}
      />
      <DockedMini />
    </View>
  );
}

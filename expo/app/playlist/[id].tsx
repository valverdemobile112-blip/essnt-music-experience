import { router, useLocalSearchParams } from "expo-router";
import { View } from "react-native";

import { Collection } from "@/components/essnt/Collection";
import { Mosaic } from "@/components/essnt/Cover";
import { Empty } from "@/components/essnt/parts";
import { useToast } from "@/components/ui/Toast";
import { albumOf, getTrack } from "@/lib/catalog";
import { addToPlaylist, findPlaylist, savePlaylist, useStore } from "@/lib/store";

export default function PlaylistScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const playlists = useStore((s) => s.playlists);
  const liked = useStore((s) => s.liked);
  const toast = useToast();
  const playlist = findPlaylist({ playlists, liked }, id);
  if (!playlist) {
    return <View className="flex-1 justify-center bg-background"><Empty icon="music.note" title="Esta lista ya no existe" body="Puede que la hayas eliminado." action="Volver" onAction={() => router.back()} /></View>;
  }
  const tracks = playlist.trackIds.map(getTrack).filter((x) => x !== undefined);
  const mine = playlists.some((p) => p.id === playlist.id);
  const first = tracks[0];
  return (
    <Collection
      title={playlist.title}
      byline={playlist.owner}
      kind="Playlist"
      tint={first ? albumOf(first).tint : "#4b4b50"}
      hero={<Mosaic tracks={tracks} size="100%" radius={0} />}
      tracks={tracks}
      source={playlist.title}
      emptyBody={playlist.id === "liked" ? "Marca canciones con la estrella y aparecerán aquí." : "Añade canciones desde el menú de cualquier canción."}
      top={mine ? { icon: "pencil", label: "Editar lista", onPress: () => router.push({ pathname: "/playlist-edit", params: { id: playlist.id } }) } : undefined}
      side={
        mine
          ? { icon: "plus", label: "Buscar canciones para añadir", onPress: () => router.navigate("/explore") }
          : playlist.editorial
            ? {
                icon: "plus",
                label: "Guardar una copia en tu biblioteca",
                onPress: () => {
                  const copy = savePlaylist(null, playlist.title, playlist.description);
                  playlist.trackIds.forEach((t) => addToPlaylist(copy, t));
                  toast.show({ message: "Copia guardada en tu biblioteca" });
                },
              }
            : undefined
      }
    />
  );
}

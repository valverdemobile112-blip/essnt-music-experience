import { Image } from "expo-image";
import { router, useLocalSearchParams } from "expo-router";
import { View } from "react-native";

import { Collection } from "@/components/essnt/Collection";
import { Empty } from "@/components/essnt/parts";
import { useToast } from "@/components/ui/Toast";
import { albumTracks, getAlbum, getArtist } from "@/lib/catalog";
import { toggleAlbum, useStore } from "@/lib/store";

export default function AlbumScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const saved = useStore((s) => s.savedAlbums.includes(id));
  const toast = useToast();
  const album = getAlbum(id);
  if (!album) {
    return <View className="flex-1 justify-center bg-background"><Empty icon="square.stack" title="Álbum no encontrado" body="No está en el catálogo de muestra." action="Volver" onAction={() => router.back()} /></View>;
  }
  const artist = getArtist(album.artistId);
  return (
    <Collection
      title={album.title}
      byline={artist?.name ?? ""}
      onByline={() => router.push({ pathname: "/artist/[id]", params: { id: album.artistId } })}
      kind={`${album.kind} · ${album.year}`}
      tint={album.tint}
      hero={<Image source={album.cover} contentFit="cover" transition={200} style={{ flex: 1 }} />}
      tracks={albumTracks(album.id)}
      source={album.title}
      emptyBody="Este álbum todavía no tiene canciones."
      side={{
        icon: saved ? "checkmark" : "plus",
        label: saved ? "Quitar de tu biblioteca" : "Guardar en tu biblioteca",
        onPress: () => {
          toggleAlbum(album.id);
          toast.show({ message: saved ? "Álbum quitado de tu biblioteca" : "Álbum guardado en tu biblioteca" });
        },
      }}
    />
  );
}

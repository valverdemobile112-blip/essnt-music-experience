import { router } from "expo-router";
import { Pressable, View } from "react-native";

import { Cover } from "@/components/essnt/Cover";
import { ArtistTile, GlassIcon, NavRow, PlaylistTile, Row, SectionTitle, TabScroll } from "@/components/essnt/parts";
import { T } from "@/components/essnt/T";
import { TrackRow } from "@/components/essnt/TrackRow";
import { useToast } from "@/components/ui/Toast";
import { avatar, getArtist, getTrack, miles } from "@/lib/catalog";
import { clearSample, getState, playTracks, restore, setAccountSwitcherOpen, signOut, useStore } from "@/lib/store";
import { ago } from "@/lib/when";

export default function Profile() {
  const user = useStore((s) => s.user);
  const playlists = useStore((s) => s.playlists);
  const followed = useStore((s) => s.followed);
  const history = useStore((s) => s.history);
  const seconds = useStore((s) => s.seconds);
  const sample = useStore((s) => s.sample);
  const toast = useToast();
  const name = user?.name ?? "Nico Herrera";
  const figures = [
    { value: String(playlists.length), label: "listas" },
    { value: String(followed.length), label: "siguiendo" },
    { value: miles(seconds / 60), label: "minutos" },
  ];
  const activity = history.slice(0, 5);

  return (
    <TabScroll>
      <View className="flex-row items-center justify-between px-margin pt-stack">
        <GlassIcon name="chevron.left" label="Volver" onPress={() => router.back()} />
        <View className="flex-row gap-stack">
          <GlassIcon name="person.2" label="Cambiar de cuenta" onPress={() => setAccountSwitcherOpen(true)} />
          <GlassIcon name="gearshape" label="Configuración" onPress={() => router.push("/settings")} />
        </View>
      </View>

      <View className="items-center gap-item px-margin pt-stack">
        <Cover source={avatar} size={112} radius={56} />
        <View className="items-center">
          <T w="b" className="text-center text-[28px] leading-[34px]">{name}</T>
          <T className="text-[15px] leading-[20px] text-muted-foreground">
            {user ? `@${user.handle ?? user.name} · ${user.email}` : "@07.nykolas_ · modo invitado"}
          </T>
        </View>
      </View>

      <View className="mt-group flex-row px-margin">
        {figures.map((f) => (
          <View key={f.label} className="flex-1 items-center">
            <T w="s" className="text-[22px] leading-[28px]" style={{ fontVariant: ["tabular-nums"] }}>{f.value}</T>
            <T className="text-[13px] leading-[18px] text-muted-foreground">{f.label}</T>
          </View>
        ))}
      </View>

      <View className="mx-margin mt-margin flex-row gap-item">
        <Pressable
          accessibilityRole="button"
          onPress={() => setAccountSwitcherOpen(true)}
          className="min-h-[48px] flex-1 items-center justify-center rounded-full bg-secondary active:opacity-75"
        >
          <T w="s" className="text-[15px]">Cambiar cuenta</T>
        </Pressable>
        {user ? null : (
          <Pressable
            accessibilityRole="button"
            onPress={() => router.push("/login")}
            className="min-h-[48px] flex-1 items-center justify-center rounded-full bg-primary active:opacity-80"
          >
            <T w="s" className="text-[15px] text-primary-foreground">Iniciar sesión</T>
          </Pressable>
        )}
      </View>

      <SectionTitle title="Playlists públicas" action="Nueva lista" onAction={() => router.push("/playlist-edit")} />
      {playlists.length ? (
        <Row>{playlists.map((p) => <PlaylistTile key={p.id} playlist={p} />)}</Row>
      ) : (
        <T className="px-margin text-[15px] leading-[21px] text-muted-foreground">Crea tu primera lista y aparecerá en tu perfil.</T>
      )}

      <SectionTitle title="Artistas favoritos" />
      {followed.length ? (
        <Row>{followed.map(getArtist).filter((x) => x !== undefined).map((a) => <ArtistTile key={a.id} artist={a} />)}</Row>
      ) : (
        <T className="px-margin text-[15px] leading-[21px] text-muted-foreground">Todavía no sigues a ningún artista.</T>
      )}

      <SectionTitle title="Actividad musical" action={activity.length ? "Ver todo" : undefined} onAction={() => router.push("/history")} />
      {activity.length ? (
        <View className="px-margin">
          {activity.map((h, i) => {
            const track = getTrack(h.id);
            return track ? (
              <TrackRow
                key={h.id}
                track={track}
                onPress={() => playTracks(activity.map((x) => x.id), i, "Actividad")}
                trailing={<T className="text-[13px] text-muted-foreground">{ago(h.at)}</T>}
              />
            ) : null;
          })}
        </View>
      ) : (
        <T className="px-margin text-[15px] leading-[21px] text-muted-foreground">Tu actividad aparecerá cuando escuches algo.</T>
      )}

      <View className="mt-group">
        <NavRow icon="chart.bar.xaxis" label="Estadísticas y Replay" onPress={() => router.push("/replay")} />
        <NavRow icon="arrow.down.app" label="Actualizador ESSNT" onPress={() => router.push("/updater")} />
        <NavRow icon="gearshape" label="Configuración" onPress={() => router.push("/settings")} last={!user} />
        {user ? (
          <NavRow
            icon="rectangle.portrait.and.arrow.right"
            label="Cerrar sesión"
            last
            onPress={() => {
              signOut();
              toast.show({ message: "Sesión cerrada" });
            }}
          />
        ) : null}
      </View>

      {sample ? (
        <View className="mt-group flex-row items-center gap-item px-margin">
          <T className="flex-1 text-[13px] leading-[18px] text-muted-foreground">Estás viendo datos de ejemplo.</T>
          <Pressable
            accessibilityRole="button"
            onPress={() => {
              const s = getState();
              const before = { liked: s.liked, savedAlbums: s.savedAlbums, followed: s.followed, playlists: s.playlists, history: s.history, seconds: s.seconds, sample: true };
              clearSample();
              toast.show({ message: "Datos de ejemplo borrados", action: { label: "Deshacer", onPress: () => restore(before) } });
            }}
            className="min-h-[44px] justify-center active:opacity-50"
          >
            <T w="s" className="text-[15px]">Borrar</T>
          </Pressable>
        </View>
      ) : null}
    </TabScroll>
  );
}

import { router } from "expo-router";
import { useState } from "react";
import { Pressable, ScrollView, Share, View } from "react-native";

import { useToast } from "@/components/ui/Toast";
import { albumOf, artistNames, formatTime, getArtist, getTrack } from "@/lib/catalog";
import { tick } from "@/lib/haptics";
import { addToPlaylist, addToQueue, clearSession, getState, next, openMenu, openPicker, playNext, setSleep, startRadio, toggleLike, useStore } from "@/lib/store";
import { useThemeColors } from "@/lib/theme";

import { Mosaic } from "./Cover";
import { Icon } from "./Icon";
import { Sheet } from "./Sheet";
import { T } from "./T";

function Line() {
  return <View className="mx-margin my-stack h-hairline bg-border" />;
}

function Item({ icon, label, detail, onPress }: { icon: string; label: string; detail?: string; onPress: () => void }) {
  return (
    <Pressable accessibilityRole="button" onPress={onPress} className="min-h-[48px] flex-row items-center gap-inset px-margin active:bg-secondary">
      <View className="w-[28px] items-center"><Icon name={icon} size={22} /></View>
      <View className="flex-1 py-[6px]">
        <T className="text-[17px] leading-[22px]">{label}</T>
        {detail ? <T className="text-[14px] leading-[18px] text-muted-foreground">{detail}</T> : null}
      </View>
    </Pressable>
  );
}

const sleepSteps = [null, 15, 30, 60] as const;

/** The menu of a song, opened from any row or from the player. Mounted once in the root layout. */
export function TrackMenuHost() {
  const id = useStore((s) => s.menuTrack);
  const liked = useStore((s) => (id ? s.liked.includes(id) : false));
  const sleepAt = useStore((s) => s.sleepAt);
  const toast = useToast();
  const [info, setInfo] = useState(false);
  const [step, setStep] = useState(0);
  const track = getTrack(id ?? undefined);
  const close = () => {
    setInfo(false);
    openMenu(null);
  };
  if (!track) return null;
  const album = albumOf(track);
  const run = (fn: () => void, message?: string) => () => {
    tick();
    close();
    fn();
    if (message) toast.show({ message });
  };
  const top = [
    { icon: liked ? "star.fill" : "star", label: liked ? "Te gusta" : "Me gusta", onPress: run(() => toggleLike(track.id), liked ? "Quitada de favoritas" : "Guardada en favoritas") },
    {
      icon: "heart.slash",
      label: "No me gusta",
      onPress: run(() => {
        if (getState().queue[getState().index] === track.id) next();
      }, "Verás menos canciones como esta"),
    },
    { icon: "square.and.arrow.up", label: "Compartir", onPress: run(() => void Share.share({ message: `${track.title} — ${artistNames(track)} en ESSNT MUSIC` }).catch(() => {})) },
  ];
  return (
    <Sheet open onClose={close} side>
      <ScrollView showsVerticalScrollIndicator={false} contentContainerStyle={{ paddingVertical: 12 }}>
        <View className="flex-row px-stack">
          {top.map((a) => (
            <Pressable key={a.label} accessibilityRole="button" onPress={a.onPress} className="min-h-[72px] flex-1 items-center justify-center gap-inline rounded-control active:bg-secondary">
              <Icon name={a.icon} size={24} />
              <T className="text-[13px] leading-[17px]">{a.label}</T>
            </Pressable>
          ))}
        </View>
        <Line />
        <Item icon="text.badge.plus" label="Añadir a la lista" onPress={run(() => openPicker(track.id))} />
        <Line />
        <Item icon="dot.radiowaves.left.and.right" label="Iniciar radio" onPress={run(() => startRadio(track.id), "Radio iniciada")} />
        <Item icon="text.insert" label="Reproducir después" onPress={run(() => playNext(track.id), "Sonará a continuación")} />
        <Item icon="text.append" label="Agregar a la cola" onPress={run(() => addToQueue(track.id), "Agregada a la cola")} />
        <Item icon="arrow.down.circle" label="Descargar" detail="Disponible al conectar el catálogo" onPress={run(() => {}, "Las descargas aún no están disponibles")} />
        <Line />
        <Item icon="square.stack" label="Abrir álbum" detail={album.title} onPress={run(() => router.push({ pathname: "/album/[id]", params: { id: album.id } }))} />
        <Item icon="music.mic" label="Abrir artista" detail={artistNames(track)} onPress={run(() => router.push({ pathname: "/artist/[id]", params: { id: track.artistIds[0] ?? "" } }))} />
        <Item icon="info.circle" label="Información de la canción" detail={info ? `${album.kind} · ${album.year} · ${formatTime(track.duration)} · ${getArtist(album.artistId)?.name}` : undefined} onPress={() => setInfo(!info)} />
        <Line />
        <Item
          icon="moon.zzz"
          label="Temporizador"
          detail={sleepAt ? `Se pausa en ${Math.max(1, Math.round((sleepAt - Date.now()) / 60000))} min` : "Apagado"}
          onPress={() => {
            tick();
            const n = (step + 1) % sleepSteps.length;
            setStep(n);
            setSleep(sleepSteps[n] ?? null);
          }}
        />
        <Item icon="xmark.circle" label="Cerrar reproductor" detail="Oculta el mini reproductor" onPress={run(() => clearSession(), "Reproductor oculto")} />
      </ScrollView>
    </Sheet>
  );
}

/** Picks one of the person's playlists for a song. Mounted once in the root layout. */
export function PlaylistPickerHost() {
  const id = useStore((s) => s.pickerTrack);
  const playlists = useStore((s) => s.playlists);
  const toast = useToast();
  const c = useThemeColors();
  const track = getTrack(id ?? undefined);
  if (!track) return null;
  const close = () => openPicker(null);
  return (
    <Sheet open onClose={close}>
      <View className="items-center pt-item"><View className="h-[5px] w-[40px] rounded-full bg-border" /></View>
      <T w="s" className="px-margin pb-stack pt-inset text-[22px] leading-[28px]">Añadir a una lista</T>
      <ScrollView contentContainerStyle={{ paddingBottom: 8 }}>
        <Pressable
          accessibilityRole="button"
          onPress={() => {
            close();
            router.push({ pathname: "/playlist-edit", params: { add: track.id } });
          }}
          className="min-h-[64px] flex-row items-center gap-item px-margin active:bg-secondary"
        >
          <View className="h-[48px] w-[48px] items-center justify-center rounded-control bg-secondary"><Icon name="plus" size={22} /></View>
          <T w="m" className="text-[17px]">Nueva lista</T>
        </Pressable>
        {playlists.map((p) => {
          const has = p.trackIds.includes(track.id);
          return (
            <Pressable
              key={p.id}
              accessibilityRole="button"
              onPress={() => {
                tick();
                close();
                const added = addToPlaylist(p.id, track.id);
                toast.show({ message: added ? `Añadida a ${p.title}` : `Ya estaba en ${p.title}` });
              }}
              className="min-h-[64px] flex-row items-center gap-item px-margin active:bg-secondary"
            >
              <Mosaic tracks={p.trackIds.map(getTrack).filter((x) => x !== undefined)} size={48} radius={10} />
              <View className="flex-1">
                <T w="m" className="text-[17px] leading-[22px]">{p.title}</T>
                <T className="text-[14px] leading-[18px] text-muted-foreground">{p.trackIds.length} pistas</T>
              </View>
              {has ? <Icon name="checkmark" size={18} color={c.mutedForeground} /> : null}
            </Pressable>
          );
        })}
      </ScrollView>
    </Sheet>
  );
}

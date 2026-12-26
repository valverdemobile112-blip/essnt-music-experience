import { router, useLocalSearchParams } from "expo-router";
import { useState } from "react";
import { KeyboardAvoidingView, Platform, Pressable, ScrollView, TextInput, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { Cover } from "@/components/essnt/Cover";
import { Icon } from "@/components/essnt/Icon";
import { font } from "@/components/essnt/ink";
import { T } from "@/components/essnt/T";
import { useToast } from "@/components/ui/Toast";
import { albumOf, artistNames, getTrack } from "@/lib/catalog";
import { success } from "@/lib/haptics";
import { keyboardScrollProps } from "@/lib/motion";
import { addToPlaylist, deletePlaylist, getState, removeFromPlaylist, restore, savePlaylist, useStore } from "@/lib/store";
import { useThemeColors } from "@/lib/theme";

export default function PlaylistEdit() {
  const { id, add } = useLocalSearchParams<{ id?: string; add?: string }>();
  const insets = useSafeAreaInsets();
  const c = useThemeColors();
  const toast = useToast();
  const existing = useStore((s) => s.playlists.find((p) => p.id === id));
  const [title, setTitle] = useState(existing?.title ?? "");
  const [description, setDescription] = useState(existing?.description ?? "");
  const [error, setError] = useState("");
  const field = "min-h-[54px] rounded-control bg-secondary px-inset text-[17px] text-foreground";

  const save = () => {
    if (!title.trim()) return setError("Ponle un nombre a tu lista.");
    const saved = savePlaylist(existing?.id ?? null, title.trim(), description.trim());
    if (add) addToPlaylist(saved, add);
    success();
    router.back();
    toast.show({ message: existing ? "Lista actualizada" : add ? `Lista creada con 1 canción` : "Lista creada" });
  };
  const remove = () => {
    if (!existing) return;
    const before = getState().playlists;
    deletePlaylist(existing.id);
    router.dismissTo("/library");
    toast.show({ message: `“${existing.title}” eliminada`, action: { label: "Deshacer", onPress: () => restore({ playlists: before }) } });
  };

  return (
    <KeyboardAvoidingView style={{ flex: 1 }} behavior={Platform.OS === "ios" ? "padding" : "height"}>
      <ScrollView className="flex-1 bg-background" {...keyboardScrollProps} contentContainerStyle={{ paddingTop: insets.top + 12, paddingBottom: insets.bottom + 32, paddingHorizontal: 20 }}>
        <View className="min-h-[44px] flex-row items-center justify-between">
          <Pressable accessibilityRole="button" onPress={() => router.back()} className="min-h-[44px] justify-center active:opacity-50"><T className="text-[17px] text-muted-foreground">Cancelar</T></Pressable>
          <Pressable accessibilityRole="button" onPress={save} className="min-h-[44px] justify-center active:opacity-50"><T w="s" className="text-[17px]">Guardar</T></Pressable>
        </View>
        <T w="b" className="pb-inset pt-inset text-[34px] leading-[41px]">{existing ? "Editar lista" : "Nueva lista"}</T>
        <View className="gap-item">
          <TextInput accessibilityLabel="Nombre de la lista" autoFocus={!existing} value={title} onChangeText={(v) => { setTitle(v); setError(""); }} placeholder="Nombre" placeholderTextColor={c.mutedForeground} returnKeyType="done" className={field} style={{ fontFamily: font.m }} />
          <TextInput accessibilityLabel="Descripción" value={description} onChangeText={setDescription} placeholder="Descripción (opcional)" placeholderTextColor={c.mutedForeground} className={field} style={{ fontFamily: font.r }} />
          {error ? <T className="text-[15px] text-destructive">{error}</T> : null}
        </View>

        {existing ? (
          <>
            <T w="s" className="pb-stack pt-group text-[22px] leading-[28px]">Canciones</T>
            {existing.trackIds.length === 0 ? <T className="text-[15px] leading-[21px] text-muted-foreground">Aún no tiene canciones. Añádelas desde el menú de cualquier canción.</T> : null}
            {existing.trackIds.map((trackId) => {
              const track = getTrack(trackId);
              if (!track) return null;
              return (
                <View key={trackId} className="min-h-[60px] flex-row items-center gap-item">
                  <Cover source={albumOf(track).cover} size={44} radius={6} />
                  <View className="flex-1">
                    <T w="m" numberOfLines={1} className="text-[17px] leading-[22px]">{track.title}</T>
                    <T numberOfLines={1} className="text-[14px] leading-[18px] text-muted-foreground">{artistNames(track)}</T>
                  </View>
                  <Pressable accessibilityRole="button" accessibilityLabel={`Quitar ${track.title}`} onPress={() => removeFromPlaylist(existing.id, trackId)} className="h-[44px] w-[44px] items-center justify-center active:opacity-50">
                    <Icon name="minus.circle.fill" size={22} color={c.mutedForeground} />
                  </Pressable>
                </View>
              );
            })}
            <Pressable accessibilityRole="button" onPress={remove} className="mt-pause min-h-[52px] items-center justify-center rounded-full bg-secondary active:opacity-70">
              <T w="s" className="text-[17px] text-destructive">Eliminar lista</T>
            </Pressable>
          </>
        ) : null}
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

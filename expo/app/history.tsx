import { router } from "expo-router";
import { FlatList, Pressable, View } from "react-native";

import { DockedMini, Empty, useStackClearance } from "@/components/essnt/parts";
import { T } from "@/components/essnt/T";
import { TrackRow } from "@/components/essnt/TrackRow";
import { useToast } from "@/components/ui/Toast";
import { getTrack } from "@/lib/catalog";
import { clearHistory, playTracks, restore, useStore } from "@/lib/store";
import { ago } from "@/lib/when";

export default function HistoryScreen() {
  const history = useStore((s) => s.history);
  const bottom = useStackClearance();
  const toast = useToast();
  const ids = history.map((h) => h.id);
  return (
    <View className="flex-1 bg-background">
      <FlatList
        data={history}
        keyExtractor={(h) => h.id}
        contentInsetAdjustmentBehavior="automatic"
        contentContainerStyle={{ paddingBottom: bottom, paddingHorizontal: 20 }}
        ListHeaderComponent={
          history.length ? (
            <View className="min-h-[44px] flex-row items-center justify-between">
              <T className="text-[15px] text-muted-foreground">{history.length} canciones escuchadas</T>
              <Pressable
                accessibilityRole="button"
                onPress={() => {
                  const before = history;
                  clearHistory();
                  toast.show({ message: "Historial borrado", action: { label: "Deshacer", onPress: () => restore({ history: before }) } });
                }}
                className="min-h-[44px] justify-center active:opacity-50"
              >
                <T w="s" className="text-[15px]">Borrar</T>
              </Pressable>
            </View>
          ) : undefined
        }
        ListEmptyComponent={<Empty icon="clock" title="Historial vacío" body="Las canciones que escuches quedarán aquí, de la más reciente a la más antigua." action="Explorar música" onAction={() => router.navigate("/explore")} />}
        renderItem={({ item, index }) => {
          const track = getTrack(item.id);
          return track ? <TrackRow track={track} onPress={() => playTracks(ids, index, "Historial")} trailing={<T className="text-[13px] text-muted-foreground">{ago(item.at)}</T>} /> : null;
        }}
      />
      <DockedMini />
    </View>
  );
}

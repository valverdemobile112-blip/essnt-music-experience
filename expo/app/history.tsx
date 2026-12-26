import { router } from "expo-router";
import { Pressable, SectionList, View } from "react-native";

import { DockedMini, Empty, useStackClearance } from "@/components/essnt/parts";
import { T } from "@/components/essnt/T";
import { TrackRow } from "@/components/essnt/TrackRow";
import { useToast } from "@/components/ui/Toast";
import { getTrack } from "@/lib/catalog";
import { clearHistory, playTracks, restore, useStore, type HistoryEntry } from "@/lib/store";
import { ago } from "@/lib/when";

function bucketLabel(at: number): string {
  const diffHours = (Date.now() - at) / 3600_000;
  if (diffHours < 24) return "Hoy";
  if (diffHours < 48) return "Ayer";
  if (diffHours < 24 * 7) return "Esta semana";
  return "Anteriores";
}

export default function HistoryScreen() {
  const history = useStore((s) => s.history);
  const bottom = useStackClearance();
  const toast = useToast();
  const ids = history.map((h) => h.id);

  const grouped: { title: string; data: { entry: HistoryEntry; flatIndex: number }[] }[] = [];
  history.forEach((entry, flatIndex) => {
    const title = bucketLabel(entry.at);
    const existing = grouped.find((g) => g.title === title);
    if (existing) existing.data.push({ entry, flatIndex });
    else grouped.push({ title, data: [{ entry, flatIndex }] });
  });

  return (
    <View className="flex-1 bg-background">
      <SectionList
        sections={grouped}
        keyExtractor={(item) => `${item.entry.id}-${item.entry.at}`}
        stickySectionHeadersEnabled={false}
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
                  toast.show({
                    message: "Historial borrado",
                    action: { label: "Deshacer", onPress: () => restore({ history: before }) },
                  });
                }}
                className="min-h-[44px] justify-center active:opacity-50"
              >
                <T w="s" className="text-[15px]">Borrar</T>
              </Pressable>
            </View>
          ) : undefined
        }
        ListEmptyComponent={
          <Empty
            icon="clock"
            title="Historial vacío"
            body="Las canciones que escuches quedarán aquí, organizadas por fecha."
            action="Explorar música"
            onAction={() => router.navigate("/explore")}
          />
        }
        renderSectionHeader={({ section: { title } }) => (
          <T w="b" className="pb-stack pt-margin text-[18px] leading-[24px]">{title}</T>
        )}
        renderItem={({ item }) => {
          const track = getTrack(item.entry.id);
          return track ? (
            <TrackRow
              track={track}
              onPress={() => playTracks(ids, item.flatIndex, "Historial")}
              trailing={<T className="text-[13px] text-muted-foreground">{ago(item.entry.at)}</T>}
            />
          ) : null;
        }}
      />
      <DockedMini />
    </View>
  );
}

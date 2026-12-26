import { router, Stack, useLocalSearchParams } from "expo-router";
import { View } from "react-native";

import { DockedMini, Empty } from "@/components/essnt/parts";

export default function DownloadsScreen() {
  const { kind } = useLocalSearchParams<{ kind?: string }>();
  const local = kind === "local";
  return (
    <View className="flex-1 justify-center bg-background">
      <Stack.Screen options={{ title: local ? "Música local" : "Descargas" }} />
      {local ? (
        <Empty icon="folder" title="Música local aún no disponible" body="Cuando esté lista, aquí verás los archivos de audio guardados en tu teléfono." action="Volver a la biblioteca" onAction={() => router.back()} />
      ) : (
        <Empty icon="arrow.down.circle" title="Sin descargas todavía" body="Escuchar sin conexión se activará al conectar un catálogo con licencia. Tus preferencias de descarga ya se guardan." action="Ajustes de descargas" onAction={() => router.push({ pathname: "/settings/[section]", params: { section: "descargas" } })} />
      )}
      <DockedMini />
    </View>
  );
}

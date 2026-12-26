import type { ReactNode } from "react";
import { Modal, Pressable, StyleSheet, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { useAppColorScheme } from "@/lib/theme";

import { onArt } from "./ink";

/** A panel that rises from the bottom over a scrim; a tap outside closes it. `side` hugs the trailing edge like a menu. */
export function Sheet({ open, onClose, side = false, children }: { open: boolean; onClose: () => void; side?: boolean; children: ReactNode }) {
  const insets = useSafeAreaInsets();
  const dark = useAppColorScheme() === "dark";
  const panel = {
    backgroundColor: dark ? "rgba(34,34,38,0.97)" : "rgba(244,244,246,0.97)",
    borderWidth: 1,
    borderColor: dark ? "rgba(244,242,238,0.10)" : "rgba(10,10,11,0.06)",
    backdropFilter: "blur(30px)",
  } as object;
  return (
    <Modal visible={open} transparent animationType="slide" onRequestClose={onClose} statusBarTranslucent>
      <View style={{ flex: 1, justifyContent: "flex-end", alignItems: side ? "flex-end" : "stretch" }}>
        <Pressable accessibilityLabel="Cerrar" onPress={onClose} style={[StyleSheet.absoluteFill, { backgroundColor: onArt.scrim }]} />
        <View
          style={[
            panel,
            side
              ? { width: 312, maxWidth: "92%", maxHeight: "86%", marginRight: 16, marginBottom: insets.bottom + 16, borderRadius: 34, overflow: "hidden" }
              : { borderTopLeftRadius: 34, borderTopRightRadius: 34, paddingBottom: insets.bottom + 16, maxHeight: "88%", overflow: "hidden" },
          ]}
        >
          {children}
        </View>
      </View>
    </Modal>
  );
}

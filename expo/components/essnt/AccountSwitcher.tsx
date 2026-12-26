import { router } from "expo-router";
import { Pressable, ScrollView, View } from "react-native";

import { useToast } from "@/components/ui/Toast";
import { avatar } from "@/lib/catalog";
import { tick } from "@/lib/haptics";
import { removeAccount, setAccountSwitcherOpen, signOut, switchAccount, useStore } from "@/lib/store";
import { useThemeColors } from "@/lib/theme";

import { Cover } from "./Cover";
import { Icon } from "./Icon";
import { Sheet } from "./Sheet";
import { T } from "./T";

/** Liquid Glass account switcher modal inspired by Apple Music / ESSNT 2.0 spec. */
export function AccountSwitcherHost() {
  const open = useStore((s) => s.accountSwitcherOpen);
  const user = useStore((s) => s.user);
  const accounts = useStore((s) => s.accounts);
  const c = useThemeColors();
  const toast = useToast();
  if (!open) return null;

  const close = () => setAccountSwitcherOpen(false);
  const others = accounts.filter((a) => a.email.toLowerCase() !== (user?.email ?? "").toLowerCase());

  return (
    <Sheet open={open} onClose={close}>
      <View className="items-center pt-item">
        <View className="h-[5px] w-[40px] rounded-full bg-border" />
      </View>
      <View className="flex-row items-center justify-between px-margin pb-item pt-inset">
        <T w="b" className="text-[24px] leading-[30px]">Cuentas</T>
        <Pressable accessibilityRole="button" accessibilityLabel="Cerrar" onPress={close} className="h-[36px] w-[36px] items-center justify-center rounded-full bg-secondary active:opacity-60">
          <Icon name="xmark" size={16} />
        </Pressable>
      </View>

      <ScrollView showsVerticalScrollIndicator={false} contentContainerStyle={{ paddingHorizontal: 16, gap: 12, paddingBottom: 8 }}>
        {/* Active Account */}
        <View className="rounded-card border border-border bg-card p-inset">
          <View className="flex-row items-center gap-item">
            <Cover source={avatar} size={52} radius={26} />
            <View className="flex-1">
              <T w="s" className="text-[18px] leading-[23px]">{user?.name ?? "Invitado · Nico Herrera"}</T>
              <T className="text-[14px] leading-[19px] text-muted-foreground">
                {user ? user.email : "Sin sesión en la nube"}
              </T>
              <T w="m" className="mt-[2px] text-[12px] text-muted-foreground">
                {user ? (user.provider === "supabase" ? "CUENTA ACTIVA · SUPABASE" : "CUENTA ACTIVA · LOCAL") : "MODO INVITADO"}
              </T>
            </View>
            <Icon name="checkmark.circle.fill" size={22} color={c.foreground} />
          </View>
        </View>

        {/* Other saved accounts */}
        {others.length > 0 ? (
          <View className="overflow-hidden rounded-card border border-border bg-card">
            <T w="m" className="px-inset pt-item text-[12px] text-muted-foreground" style={{ letterSpacing: 1 }}>
              OTRAS CUENTAS
            </T>
            {others.map((acc, i) => (
              <View key={acc.email} className={`flex-row items-center gap-item px-inset py-item ${i === others.length - 1 ? "" : "border-b-hairline border-border"}`}>
                <Pressable
                  accessibilityRole="button"
                  onPress={() => {
                    tick();
                    switchAccount(acc.email);
                    toast.show({ message: `Cambiado a ${acc.name}` });
                  }}
                  className="flex-1 flex-row items-center gap-item active:opacity-70"
                >
                  <View className="h-[40px] w-[40px] items-center justify-center rounded-full bg-secondary">
                    <T w="s" className="text-[16px]">{acc.name.slice(0, 1).toUpperCase()}</T>
                  </View>
                  <View className="flex-1">
                    <T w="m" className="text-[16px] leading-[21px]">{acc.name}</T>
                    <T className="text-[13px] text-muted-foreground">{acc.email}</T>
                  </View>
                </Pressable>
                <Pressable
                  accessibilityRole="button"
                  accessibilityLabel={`Quitar ${acc.name}`}
                  onPress={() => {
                    tick();
                    removeAccount(acc.email);
                  }}
                  className="h-[36px] w-[36px] items-center justify-center rounded-full active:bg-secondary"
                >
                  <Icon name="xmark" size={16} color={c.mutedForeground} />
                </Pressable>
              </View>
            ))}
          </View>
        ) : null}

        {/* Actions */}
        <View className="overflow-hidden rounded-card border border-border bg-card">
          <Pressable
            accessibilityRole="button"
            onPress={() => {
              close();
              router.push("/login");
            }}
            className="min-h-[54px] flex-row items-center gap-item border-b-hairline border-border px-inset active:bg-secondary"
          >
            <Icon name="person.badge.plus" size={22} />
            <T w="m" className="flex-1 text-[16px]">{user ? "Agregar otra cuenta" : "Iniciar sesión o crear cuenta"}</T>
            <Icon name="chevron.right" size={15} color={c.mutedForeground} />
          </Pressable>
          <Pressable
            accessibilityRole="button"
            onPress={() => {
              close();
              router.push("/settings/cuenta");
            }}
            className="min-h-[54px] flex-row items-center gap-item border-b-hairline border-border px-inset active:bg-secondary"
          >
            <Icon name="person.circle" size={22} />
            <T w="m" className="flex-1 text-[16px]">Administrar cuentas e integraciones</T>
            <Icon name="chevron.right" size={15} color={c.mutedForeground} />
          </Pressable>
          <Pressable
            accessibilityRole="button"
            onPress={() => {
              close();
              router.push("/settings");
            }}
            className="min-h-[54px] flex-row items-center gap-item px-inset active:bg-secondary"
          >
            <Icon name="gearshape" size={22} />
            <T w="m" className="flex-1 text-[16px]">Ajustes de ESSNT MUSIC</T>
            <Icon name="chevron.right" size={15} color={c.mutedForeground} />
          </Pressable>
        </View>

        {user ? (
          <Pressable
            accessibilityRole="button"
            onPress={() => {
              signOut();
              close();
              toast.show({ message: "Sesión cerrada" });
            }}
            className="min-h-[50px] items-center justify-center rounded-full bg-secondary active:opacity-70"
          >
            <T w="s" className="text-[16px] text-destructive">Cerrar sesión</T>
          </Pressable>
        ) : null}
      </ScrollView>
    </Sheet>
  );
}

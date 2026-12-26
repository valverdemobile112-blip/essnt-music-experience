import { router } from "expo-router";
import { useRef, useState } from "react";
import { ActivityIndicator, KeyboardAvoidingView, Platform, Pressable, ScrollView, TextInput, View, type TextInputInstance } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { Icon } from "@/components/essnt/Icon";
import { font } from "@/components/essnt/ink";
import { Logo } from "@/components/essnt/Logo";
import { T } from "@/components/essnt/T";
import { useToast } from "@/components/ui/Toast";
import { success } from "@/lib/haptics";
import { keyboardScrollProps } from "@/lib/motion";
import { signIn as localSignIn } from "@/lib/store";
import { signIn as supabaseSignIn, signUp as supabaseSignUp } from "@/lib/supabase-auth";
import { useThemeColors } from "@/lib/theme";

const hasSupabase = Boolean(
  process.env.EXPO_PUBLIC_SUPABASE_URL && process.env.EXPO_PUBLIC_SUPABASE_PUBLISHABLE_KEY,
);

export default function LoginScreen() {
  const insets = useSafeAreaInsets();
  const c = useThemeColors();
  const toast = useToast();
  const [register, setRegister] = useState(false);
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPass, setShowPass] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const emailRef = useRef<TextInputInstance>(null);
  const passwordRef = useRef<TextInputInstance>(null);
  const field = "min-h-[54px] rounded-control bg-secondary px-inset text-[17px] text-foreground";

  const submit = async () => {
    const mail = email.trim().toLowerCase();
    if (!/^\S+@\S+\.\S+$/.test(mail)) return setError("Escribe un correo válido, por ejemplo nombre@correo.com.");
    if (password.length < 6) return setError("La contraseña necesita al menos 6 caracteres.");
    if (register && !name.trim()) return setError("Dinos cómo quieres que te llamemos.");
    setError("");
    setBusy(true);
    try {
      if (hasSupabase) {
        if (register) await supabaseSignUp(mail, password);
        else await supabaseSignIn(mail, password);
        localSignIn({
          name: register ? name.trim() : (mail.split("@")[0] ?? mail),
          email: mail,
          provider: "supabase",
        });
        success();
        router.back();
        toast.show({ message: register ? "Cuenta creada en ESSNT" : "Sesión iniciada" });
      } else {
        localSignIn({
          name: register ? name.trim() : (mail.split("@")[0] ?? mail),
          email: mail,
          provider: "local",
        });
        success();
        router.back();
        toast.show({ message: register ? "Cuenta guardada en este teléfono" : "Sesión local iniciada" });
      }
    } catch (e) {
      const msg = e instanceof Error ? e.message : "No pudimos iniciar sesión.";
      setError(msg);
    } finally {
      setBusy(false);
    }
  };

  return (
    <KeyboardAvoidingView style={{ flex: 1 }} behavior={Platform.OS === "ios" ? "padding" : "height"}>
      <ScrollView
        className="flex-1 bg-background"
        {...keyboardScrollProps}
        contentContainerStyle={{ flexGrow: 1, paddingTop: insets.top + 12, paddingBottom: insets.bottom + 24, paddingHorizontal: 24 }}
      >
        <Pressable accessibilityRole="button" onPress={() => router.back()} className="min-h-[44px] self-end justify-center active:opacity-50">
          <T w="m" className="text-[17px] text-muted-foreground">Ahora no</T>
        </Pressable>
        <View className="items-center gap-inset pb-group pt-group">
          <Logo size={60} />
          <T w="b" className="text-center text-[28px] leading-[34px]" style={{ letterSpacing: 6 }}>ESSNT MUSIC</T>
          <T className="text-center text-[15px] leading-[21px] text-muted-foreground">
            {register ? "Crea tu cuenta para sincronizar tu música." : "Entra para seguir donde lo dejaste."}
          </T>
        </View>

        <View className="flex-row rounded-full bg-secondary p-inline">
          {[{ label: "Iniciar sesión", on: !register }, { label: "Crear cuenta", on: register }].map((tab) => (
            <Pressable
              key={tab.label}
              accessibilityRole="button"
              accessibilityState={{ selected: tab.on }}
              onPress={() => {
                setRegister(tab.label === "Crear cuenta");
                setError("");
              }}
              className={`min-h-[44px] flex-1 items-center justify-center rounded-full ${tab.on ? "bg-background" : ""}`}
            >
              <T w={tab.on ? "s" : "m"} className={`text-[15px] ${tab.on ? "" : "text-muted-foreground"}`}>{tab.label}</T>
            </Pressable>
          ))}
        </View>

        <View className="gap-item pt-margin">
          {register ? (
            <TextInput
              accessibilityLabel="Nombre"
              value={name}
              onChangeText={setName}
              placeholder="Nombre"
              placeholderTextColor={c.mutedForeground}
              textContentType="name"
              autoComplete="name"
              returnKeyType="next"
              onSubmitEditing={() => emailRef.current?.focus()}
              className={field}
              style={{ fontFamily: font.r }}
            />
          ) : null}
          <TextInput
            ref={emailRef}
            accessibilityLabel="Correo electrónico"
            value={email}
            onChangeText={setEmail}
            placeholder="Correo electrónico"
            placeholderTextColor={c.mutedForeground}
            keyboardType="email-address"
            textContentType="emailAddress"
            autoComplete="email"
            autoCapitalize="none"
            autoCorrect={false}
            returnKeyType="next"
            onSubmitEditing={() => passwordRef.current?.focus()}
            className={field}
            style={{ fontFamily: font.r }}
          />
          <View className="flex-row items-center rounded-control bg-secondary pr-stack">
            <TextInput
              ref={passwordRef}
              accessibilityLabel="Contraseña"
              value={password}
              onChangeText={setPassword}
              placeholder="Contraseña"
              placeholderTextColor={c.mutedForeground}
              secureTextEntry={!showPass}
              textContentType={register ? "newPassword" : "password"}
              autoComplete={register ? "new-password" : "current-password"}
              returnKeyType="done"
              onSubmitEditing={() => void submit()}
              className="min-h-[54px] flex-1 px-inset text-[17px] text-foreground"
              style={{ fontFamily: font.r }}
            />
            <Pressable
              accessibilityRole="button"
              accessibilityLabel={showPass ? "Ocultar contraseña" : "Mostrar contraseña"}
              onPress={() => setShowPass((v) => !v)}
              className="h-[44px] w-[44px] items-center justify-center"
            >
              <Icon name={showPass ? "eye.slash" : "eye"} size={20} color={c.mutedForeground} />
            </Pressable>
          </View>
          {error ? <T className="text-[14px] leading-[20px] text-destructive">{error}</T> : null}
        </View>

        <Pressable
          accessibilityRole="button"
          disabled={busy}
          onPress={() => void submit()}
          className="mt-margin min-h-[54px] items-center justify-center rounded-full bg-primary active:opacity-80"
        >
          {busy ? <ActivityIndicator color={c.primaryForeground} /> : <T w="s" className="text-[17px] text-primary-foreground">{register ? "Crear cuenta" : "Entrar"}</T>}
        </Pressable>
        <View className="flex-1" />
        <T className="pt-group text-center text-[12px] leading-[18px] text-muted-foreground">
          {hasSupabase
            ? "Autenticación segura conectada con Supabase Auth."
            : "Supabase no está configurado en esta vista previa: la cuenta se guardará localmente en el dispositivo."}
        </T>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

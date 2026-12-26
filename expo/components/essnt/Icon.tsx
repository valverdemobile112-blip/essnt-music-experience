import { SymbolView, type AndroidSymbol, type SFSymbol } from "expo-symbols";
import type { ColorValue } from "react-native";

import { symbolProps } from "@/lib/symbols";
import { useThemeColors } from "@/lib/theme";

// Material names for the SF Symbols this app uses that the shared table does not cover.
const extra: Record<string, string> = {
  forward: "fast_forward",
  backward: "fast_rewind",
  "repeat.1": "repeat_one",
  infinity: "all_inclusive",
  "quote.bubble": "lyrics",
  airplayaudio: "cast",
  speaker: "volume_mute",
  "speaker.wave.3": "volume_up",
  "text.badge.plus": "playlist_add",
  "arrow.down.circle": "download_for_offline",
  "arrow.down.to.line": "download",
  "square.stack": "library_music",
  "clock.arrow.circlepath": "history",
  "heart.slash": "heart_broken",
  "dot.radiowaves.left.and.right": "sensors",
  "text.insert": "playlist_play",
  "text.append": "queue_music",
  "circle.lefthalf.filled": "contrast",
  "square.stack.3d.up": "album",
  "music.mic": "mic",
  "rectangle.stack": "library_music",
  "chart.bar.xaxis": "bar_chart",
  "person.crop.circle": "account_circle",
  "arrow.down.app": "system_update",
  "arrow.down.doc": "download",
  "internaldrive": "storage",
  "wifi": "wifi",
  "antenna.radiowaves.left.and.right": "radio",
  "waveform.path.ecg": "graphic_eq",
  "checkmark.seal": "verified",
  "arrow.up.circle": "arrow_circle_up",
  "chevron.up": "keyboard_arrow_up",
  "chevron.down": "keyboard_arrow_down",
  "person.badge.plus": "person_add",
  "play.circle": "play_circle",
  "pause.circle": "pause_circle",
  "shuffle": "shuffle",
  "repeat": "repeat",
  "slider.vertical.3": "equalizer",
  "sparkles": "auto_awesome",
  "eye": "visibility",
  "eye.slash": "visibility_off",
  "externaldrive": "storage",
  "headphones": "headphones",
  "music.note.list": "queue_music",
  "clock.badge.checkmark": "history",
  "arrow.triangle.2.circlepath": "sync",
};

/** One SF Symbol name, drawn as its Material twin on Android and in Quick view. */
export function Icon({ name, size = 22, color }: { name: string; size?: number; color?: ColorValue }) {
  const c = useThemeColors();
  const md = extra[name.replace(/\.fill$/, "")] as AndroidSymbol | undefined;
  return <SymbolView {...symbolProps(name as SFSymbol, md ? { android: md } : {})} size={size} tintColor={color ?? c.foreground} />;
}

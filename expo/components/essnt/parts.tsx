import { router } from "expo-router";
import type { ReactNode } from "react";
import { Platform, Pressable, ScrollView, View, type ScrollViewProps } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { useTabBarClearance } from "@/components/floating-tab-bar";
import { albumOf, getArtist, getTrack, type Album, type Artist, type Playlist } from "@/lib/catalog";
import { useStore } from "@/lib/store";
import { useThemeColors } from "@/lib/theme";

import { Cover, Mosaic } from "./Cover";
import { Glass } from "./Glass";
import { Icon } from "./Icon";
import { MINI_HEIGHT, MiniPlayer } from "./MiniPlayer";
import { T } from "./T";

/** Room a tab screen keeps under its last row for the tab bar and the compact player. */
export function useTabClearance(): number {
  const bar = useTabBarClearance();
  const active = useStore((s) => s.sessionActive && s.queue.length > 0);
  return bar + (active ? MINI_HEIGHT + 12 : 0) + 24;
}

/** Room a pushed screen keeps under its last row for the compact player. */
export function useStackClearance(): number {
  const insets = useSafeAreaInsets();
  const active = useStore((s) => s.sessionActive && s.queue.length > 0);
  return insets.bottom + (active ? MINI_HEIGHT + 28 : 24);
}

/** A tab's scroll view: clears the status bar, the tab bar and the compact player. */
export function TabScroll({ children, ...props }: ScrollViewProps) {
  const insets = useSafeAreaInsets();
  const bottom = useTabClearance();
  return (
    <ScrollView
      className="flex-1 bg-background"
      contentInsetAdjustmentBehavior="automatic"
      showsVerticalScrollIndicator={false}
      contentContainerStyle={{ paddingTop: (Platform.OS === "ios" ? 0 : insets.top) + 8, paddingBottom: bottom }}
      {...props}
    >
      {children}
    </ScrollView>
  );
}

/** The compact player for pushed screens, floating above the home indicator. */
export function DockedMini() {
  const insets = useSafeAreaInsets();
  return (
    <View pointerEvents="box-none" style={{ position: "absolute", left: 16, right: 16, bottom: insets.bottom + 12 }}>
      <MiniPlayer />
    </View>
  );
}

export function SectionTitle({ title, action, onAction }: { title: string; action?: string; onAction?: () => void }) {
  return (
    <View className="mb-item mt-group min-h-[44px] flex-row items-end justify-between px-margin">
      <T w="s" className="flex-1 text-[22px] leading-[28px]">{title}</T>
      {action && onAction ? (
        <Pressable accessibilityRole="button" onPress={onAction} className="min-h-[44px] justify-end active:opacity-50">
          <T w="m" className="text-[15px] leading-[28px] text-muted-foreground">{action}</T>
        </Pressable>
      ) : null}
    </View>
  );
}

/** A horizontal row of tiles that runs off the trailing edge. */
export function Row({ children }: { children: ReactNode }) {
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ paddingHorizontal: 20, gap: 14 }}>
      {children}
    </ScrollView>
  );
}

export function AlbumTile({ album, width = 148 }: { album: Album; width?: number }) {
  return (
    <Pressable accessibilityRole="button" accessibilityLabel={`${album.title}, ${getArtist(album.artistId)?.name}`} onPress={() => router.push({ pathname: "/album/[id]", params: { id: album.id } })} style={{ width }} className="gap-stack active:opacity-70">
      <Cover source={album.cover} size={width} radius={14} />
      <View>
        <T w="m" numberOfLines={1} className="text-[15px] leading-[20px]">{album.title}</T>
        <T numberOfLines={1} className="text-[13px] leading-[18px] text-muted-foreground">{getArtist(album.artistId)?.name} · {album.year}</T>
      </View>
    </Pressable>
  );
}

export function PlaylistTile({ playlist, width = 148 }: { playlist: Playlist; width?: number }) {
  const list = playlist.trackIds.map(getTrack).filter((x) => x !== undefined);
  return (
    <Pressable accessibilityRole="button" accessibilityLabel={`Lista ${playlist.title}`} onPress={() => router.push({ pathname: "/playlist/[id]", params: { id: playlist.id } })} style={{ width }} className="gap-stack active:opacity-70">
      <Mosaic tracks={list} size={width} />
      <View>
        <T w="m" numberOfLines={1} className="text-[15px] leading-[20px]">{playlist.title}</T>
        <T numberOfLines={1} className="text-[13px] leading-[18px] text-muted-foreground">{playlist.owner} · {list.length} {list.length === 1 ? "pista" : "pistas"}</T>
      </View>
    </Pressable>
  );
}

export function ArtistTile({ artist, width = 108 }: { artist: Artist; width?: number }) {
  const cover = albumOf({ id: "", title: "", artistIds: [], albumId: artist.albumId, duration: 0 }).cover;
  return (
    <Pressable accessibilityRole="button" accessibilityLabel={`Artista ${artist.name}`} onPress={() => router.push({ pathname: "/artist/[id]", params: { id: artist.id } })} style={{ width }} className="items-center gap-stack active:opacity-70">
      <Cover source={cover} size={width} radius={width / 2} />
      <T w="m" numberOfLines={1} className="text-center text-[15px] leading-[20px]">{artist.name}</T>
    </Pressable>
  );
}

/** A round glass button for the top of full-bleed screens. */
export function GlassIcon({ name, label, onPress }: { name: string; label: string; onPress: () => void }) {
  return (
    <Pressable accessibilityRole="button" accessibilityLabel={label} onPress={onPress} className="active:opacity-70">
      <Glass radius={24} style={{ width: 48, height: 48, alignItems: "center", justifyContent: "center" }}>
        <Icon name={name} size={22} />
      </Glass>
    </Pressable>
  );
}

/** A list row that leads somewhere: symbol, label, optional value, chevron. */
export function NavRow({ icon, label, value, onPress, last = false }: { icon?: string; label: string; value?: string; onPress: () => void; last?: boolean }) {
  const c = useThemeColors();
  return (
    <Pressable accessibilityRole="button" onPress={onPress} className="min-h-[56px] flex-row items-center gap-inset pl-margin active:bg-secondary">
      {icon ? <View className="w-[28px] items-center"><Icon name={icon} size={24} /></View> : null}
      <View className={`min-h-[56px] flex-1 flex-row items-center gap-item pr-margin ${last ? "" : "border-b-hairline border-border"}`}>
        <T className="flex-1 text-[17px] leading-[22px]">{label}</T>
        {value ? <T className="text-[15px] text-muted-foreground">{value}</T> : null}
        <Icon name="chevron.right" size={16} color={c.mutedForeground} />
      </View>
    </Pressable>
  );
}

/** What a screen shows when it has nothing yet: the reason and the one way forward. */
export function Empty({ icon, title, body, action, onAction }: { icon: string; title: string; body: string; action?: string; onAction?: () => void }) {
  const c = useThemeColors();
  return (
    <View className="items-center gap-item px-group py-pause">
      <View className="h-[72px] w-[72px] items-center justify-center rounded-full bg-secondary">
        <Icon name={icon} size={30} color={c.mutedForeground} />
      </View>
      <T w="s" className="text-center text-[22px] leading-[28px]">{title}</T>
      <T className="text-center text-[15px] leading-[21px] text-muted-foreground">{body}</T>
      {action && onAction ? (
        <Pressable accessibilityRole="button" onPress={onAction} className="mt-stack min-h-[48px] items-center justify-center rounded-full bg-primary px-group active:opacity-80">
          <T w="s" className="text-[16px] text-primary-foreground">{action}</T>
        </Pressable>
      ) : null}
    </View>
  );
}

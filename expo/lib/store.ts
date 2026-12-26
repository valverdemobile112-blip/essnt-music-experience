// App state: playback, library, session, search history, accounts, radio, updater and preferences.
// Persists cleanly on device (backward-compatible with essnt.state.v1).
import AsyncStorage from "@react-native-async-storage/async-storage";
import { colorScheme } from "nativewind";
import { useSyncExternalStore } from "react";

import type { GetUpdateManifestOutput } from "./api.gen";
import { albumOf, editorial, getTrack, tracks, type Playlist } from "./catalog";
import { getItem, sections, settingId } from "./settings";

export type Repeat = "off" | "all" | "one";
export type HistoryEntry = { id: string; at: number };
export type User = { name: string; email: string; handle?: string; provider?: "supabase" | "local" };
export type RadioHistoryEntry = { stationId: string; at: number };
export type UpdaterState = {
  lastCheckedAt: number | null;
  status: "idle" | "checking" | "up-to-date" | "available" | "error";
  manifest: GetUpdateManifestOutput | null;
  errorMessage: string | null;
  dismissedVersion: string | null;
  promptOpen: boolean;
  compatible: boolean;
};

export type State = {
  ready: boolean;
  queue: string[];
  index: number;
  playing: boolean;
  sessionActive: boolean;
  position: number;
  playbackRate: number;
  shuffle: boolean;
  repeat: Repeat;
  autoplay: boolean;
  volume: number;
  source: string;
  sleepAt: number | null;
  liked: string[];
  savedAlbums: string[];
  followed: string[];
  playlists: Playlist[];
  history: HistoryEntry[];
  searchHistory: string[];
  radioHistory: RadioHistoryEntry[];
  sample: boolean;
  seconds: number;
  memberSince: string;
  settings: Record<string, string | boolean>;
  user: User | null;
  accounts: User[];
  accountSwitcherOpen: boolean;
  youtubeConnected: boolean;
  youtubeChannel: string | null;
  youtubeConfigured: boolean | null;
  updater: UpdaterState;
  menuTrack: string | null;
  pickerTrack: string | null;
};

const hour = 3600_000;
const sampleState = () => ({
  liked: ["neon-1", "marea-1", "vidrio-2", "calle-1", "rojo-1", "ambar-2", "grafito-3"],
  savedAlbums: ["marea", "vidrio", "calle"],
  followed: ["kairo", "lia", "novak", "mila"],
  playlists: [
    { id: "pl-gustos", title: "Mis gustos", description: "Lo que más repito.", owner: "nico.h", trackIds: ["neon-2", "calle-2", "rojo-2", "vidrio-1", "marea-3", "ambar-1", "tierra-1", "grafito-1", "neon-3", "calle-3"] },
    { id: "pl-ruta", title: "Ruta nocturna", description: "Para manejar de noche.", owner: "nico.h", trackIds: ["vidrio-3", "marea-1", "rojo-3", "calle-1", "neon-1"] },
  ] as Playlist[],
  history: [
    { id: "neon-1", at: Date.now() - 0.4 * hour },
    { id: "calle-2", at: Date.now() - 1.1 * hour },
    { id: "marea-1", at: Date.now() - 3 * hour },
    { id: "vidrio-2", at: Date.now() - 5 * hour },
    { id: "rojo-1", at: Date.now() - 22 * hour },
    { id: "ambar-1", at: Date.now() - 26 * hour },
    { id: "grafito-1", at: Date.now() - 49 * hour },
    { id: "tierra-3", at: Date.now() - 74 * hour },
  ] as HistoryEntry[],
  searchHistory: ["Neón Sur", "KAIRO", "Marea Baja", "NOVA K", "Lía Morán"],
  radioHistory: [{ stationId: "rad-essnt-1", at: Date.now() - 4 * hour }] as RadioHistoryEntry[],
  sample: true,
  seconds: 1429 * 60,
});

const defaultUpdater: UpdaterState = {
  lastCheckedAt: null,
  status: "idle",
  manifest: null,
  errorMessage: null,
  dismissedVersion: null,
  promptOpen: false,
  compatible: true,
};

let state: State = {
  ready: false,
  queue: ["neon-1", "calle-2", "marea-1", "vidrio-2", "rojo-1", "ambar-1"],
  index: 0,
  playing: false,
  sessionActive: true,
  position: 42,
  playbackRate: 1,
  shuffle: false,
  repeat: "off",
  autoplay: true,
  volume: 0.8,
  source: "Mis gustos",
  sleepAt: null,
  ...sampleState(),
  memberSince: "11/26",
  settings: {},
  user: null,
  accounts: [],
  accountSwitcherOpen: false,
  youtubeConnected: false,
  youtubeChannel: null,
  youtubeConfigured: null,
  updater: defaultUpdater,
  menuTrack: null,
  pickerTrack: null,
};

const listeners = new Set<() => void>();
const KEY = "essnt.state.v1";
const saved: (keyof State)[] = [
  "queue",
  "index",
  "sessionActive",
  "position",
  "playbackRate",
  "shuffle",
  "repeat",
  "autoplay",
  "volume",
  "source",
  "liked",
  "savedAlbums",
  "followed",
  "playlists",
  "history",
  "searchHistory",
  "radioHistory",
  "sample",
  "seconds",
  "memberSince",
  "settings",
  "user",
  "accounts",
];
const DISMISSED_UPDATE_KEY = "essnt.updater.dismissed.v1";
let saveTimer: ReturnType<typeof setTimeout> | undefined;
let tickerStarted = false;

function set(patch: Partial<State>) {
  state = { ...state, ...patch };
  listeners.forEach((l) => l());
  if (!state.ready) return;
  if (saveTimer) clearTimeout(saveTimer);
  saveTimer = setTimeout(() => {
    const out: Record<string, unknown> = {};
    for (const k of saved) out[k] = state[k];
    AsyncStorage.setItem(KEY, JSON.stringify(out)).catch(() => {});
  }, 400);
}

export function useStore<T>(select: (s: State) => T): T {
  return useSyncExternalStore(
    (l) => {
      listeners.add(l);
      return () => listeners.delete(l);
    },
    () => select(state),
    () => select(state),
  );
}
export const getState = () => state;

function applyTheme() {
  const mode = getSetting("apariencia", "tema");
  colorScheme.set(mode === "light" || mode === "dark" ? mode : "system");
}

let started = false;
export async function hydrate() {
  if (started) return;
  started = true;
  let dismissedVersion: string | null = null;
  try {
    const [raw, dismissed] = await Promise.all([
      AsyncStorage.getItem(KEY),
      AsyncStorage.getItem(DISMISSED_UPDATE_KEY),
    ]);
    dismissedVersion = dismissed;
    if (raw) {
      const parsed = JSON.parse(raw) as Partial<State>;
      state = {
        ...state,
        ...parsed,
        playing: false,
        sessionActive: parsed.sessionActive ?? (Array.isArray(parsed.queue) && parsed.queue.length > 0),
        searchHistory: Array.isArray(parsed.searchHistory) ? parsed.searchHistory : state.searchHistory,
        radioHistory: Array.isArray(parsed.radioHistory) ? parsed.radioHistory : state.radioHistory,
        accounts: Array.isArray(parsed.accounts) ? parsed.accounts : state.accounts,
      };
    }
  } catch {}
  state = {
    ...state,
    updater: { ...state.updater, dismissedVersion },
  };
  set({ ready: true });
  if (state.settings[settingId("apariencia", "tema")]) applyTheme();
  if (!tickerStarted) {
    tickerStarted = true;
    setInterval(tick, 1000);
  }
}

function tick() {
  if (!state.playing || !state.sessionActive) return;
  if (state.sleepAt && Date.now() >= state.sleepAt) return set({ playing: false, sleepAt: null });
  const track = getTrack(state.queue[state.index]);
  if (!track) return set({ playing: false });
  const step = state.playbackRate || 1;
  if (state.position + step >= track.duration) return next(true);
  set({ position: Math.min(track.duration, state.position + step), seconds: state.seconds + 1 });
}

function remember(id: string) {
  if (getSetting("privacidad", "privada") === true) return state.history;
  if (getSetting("reproduccion", "guardarHistorial") === false) return state.history;
  return [{ id, at: Date.now() }, ...state.history.filter((h) => h.id !== id)].slice(0, 80);
}

// Playback
export function playTracks(ids: string[], start = 0, source = "tu biblioteca") {
  const first = ids[start];
  if (!first) return;
  set({ queue: ids, index: start, position: 0, playing: true, sessionActive: true, source, history: remember(first) });
}
export function shufflePlay(ids: string[], source: string) {
  const mixed = [...ids].sort(() => Math.random() - 0.5);
  playTracks(mixed, 0, source);
  set({ shuffle: true });
}
export const togglePlay = () => {
  if (!state.queue[state.index]) return;
  set({ playing: !state.playing, sessionActive: true });
};
export const seek = (seconds: number) => set({ position: Math.max(0, Math.round(seconds)) });
export const setVolume = (volume: number) => set({ volume: Math.min(1, Math.max(0, volume)) });
export const setPlaybackRate = (playbackRate: number) => set({ playbackRate });
export const toggleShuffle = () => set({ shuffle: !state.shuffle });
export const cycleRepeat = () => set({ repeat: state.repeat === "off" ? "all" : state.repeat === "all" ? "one" : "off" });
export const toggleAutoplay = () => set({ autoplay: !state.autoplay });
export const clearSession = () => set({ playing: false, sessionActive: false, sleepAt: null });

export function jumpTo(index: number) {
  const id = state.queue[index];
  if (id) set({ index, position: 0, playing: true, sessionActive: true, history: remember(id) });
}
export function next(auto = false) {
  if (auto && state.repeat === "one") return set({ position: 0 });
  if (!state.queue.length) return set({ playing: false, sessionActive: false });
  let index = state.shuffle && state.queue.length > 2 ? Math.floor(Math.random() * state.queue.length) : state.index + 1;
  if (index === state.index) index = (index + 1) % state.queue.length;
  if (index >= state.queue.length) {
    if (state.repeat === "all") index = 0;
    else if (state.autoplay && getSetting("reproduccion", "continua") !== false && getSetting("audio", "continua") !== false) {
      const more = tracks.map((x) => x.id).filter((id) => !state.queue.includes(id)).slice(0, 5);
      if (more.length === 0) return set({ playing: false, position: 0 });
      set({ queue: [...state.queue, ...more] });
    } else return set({ playing: false, position: 0 });
  }
  jumpTo(index);
}
export function previous() {
  if (state.position > 3 || state.index === 0) return set({ position: 0 });
  jumpTo(state.index - 1);
}
export function playNext(id: string) {
  const rest = state.queue.filter((x, i) => x !== id || i === state.index);
  const at = rest.indexOf(state.queue[state.index] ?? "") + 1;
  set({ queue: [...rest.slice(0, at), id, ...rest.slice(at)], sessionActive: true });
}
export const addToQueue = (id: string) => set({ queue: [...state.queue.filter((x, i) => x !== id || i === state.index), id], sessionActive: true });
export function removeFromQueue(index: number) {
  if (index === state.index) return;
  set({ queue: state.queue.filter((_, i) => i !== index), index: index < state.index ? state.index - 1 : state.index });
}
export function moveQueueItem(from: number, to: number) {
  if (from === to || from < 0 || to < 0 || from >= state.queue.length || to >= state.queue.length) return;
  if (from <= state.index || to <= state.index) return;
  const copy = [...state.queue];
  const [moved] = copy.splice(from, 1);
  if (!moved) return;
  copy.splice(to, 0, moved);
  set({ queue: copy });
}
export function startRadio(id: string) {
  const seed = getTrack(id);
  if (!seed) return;
  const tint = albumOf(seed).tint;
  const others = tracks
    .filter((x) => x.id !== id)
    .sort((a, b) => Number(albumOf(b).tint === tint) - Number(albumOf(a).tint === tint) || (a.id < b.id ? -1 : 1));
  playTracks([id, ...others.slice(0, 12).map((x) => x.id)], 0, `Radio de ${seed.title}`);
}
export function recordRadio(stationId: string) {
  set({ radioHistory: [{ stationId, at: Date.now() }, ...state.radioHistory.filter((r) => r.stationId !== stationId)].slice(0, 20) });
}
export const setSleep = (minutes: number | null) => set({ sleepAt: minutes ? Date.now() + minutes * 60_000 : null });

// Search history
export function addSearch(term: string) {
  const clean = term.trim();
  if (!clean) return;
  set({ searchHistory: [clean, ...state.searchHistory.filter((q) => q.toLowerCase() !== clean.toLowerCase())].slice(0, 20) });
}
export const removeSearch = (term: string) => set({ searchHistory: state.searchHistory.filter((q) => q !== term) });
export const clearSearchHistory = () => set({ searchHistory: [] });

// Library
const toggle = (list: string[], id: string) => (list.includes(id) ? list.filter((x) => x !== id) : [id, ...list]);
export const toggleLike = (id: string) => set({ liked: toggle(state.liked, id) });
export const toggleAlbum = (id: string) => set({ savedAlbums: toggle(state.savedAlbums, id) });
export const toggleFollow = (id: string) => set({ followed: toggle(state.followed, id) });
export const clearHistory = () => set({ history: [] });
export const restore = (patch: Partial<State>) => set(patch);
export function clearSample() {
  set({ liked: [], savedAlbums: [], followed: [], playlists: [], history: [], seconds: 0, sample: false });
}

export function savePlaylist(id: string | null, title: string, description: string): string {
  if (id) {
    set({ playlists: state.playlists.map((p) => (p.id === id ? { ...p, title, description } : p)) });
    return id;
  }
  const created: Playlist = { id: `pl-${Date.now()}`, title, description, owner: state.user?.name ?? "nico.h", trackIds: [] };
  set({ playlists: [created, ...state.playlists] });
  return created.id;
}
export const deletePlaylist = (id: string) => set({ playlists: state.playlists.filter((p) => p.id !== id) });
export function addToPlaylist(playlistId: string, trackId: string): boolean {
  const target = state.playlists.find((p) => p.id === playlistId);
  if (!target || target.trackIds.includes(trackId)) return false;
  set({ playlists: state.playlists.map((p) => (p.id === playlistId ? { ...p, trackIds: [...p.trackIds, trackId] } : p)) });
  return true;
}
export const removeFromPlaylist = (playlistId: string, trackId: string) =>
  set({ playlists: state.playlists.map((p) => (p.id === playlistId ? { ...p, trackIds: p.trackIds.filter((x) => x !== trackId) } : p)) });

/** A playlist by id: the person's own, an editorial one, or the built-in favourites list. */
export function findPlaylist(s: Pick<State, "playlists" | "liked">, id: string | undefined): Playlist | undefined {
  if (id === "liked") return { id: "liked", title: "Canciones favoritas", description: "Todo lo que marcaste con estrella.", owner: "Tú", trackIds: s.liked };
  return s.playlists.find((p) => p.id === id) ?? editorial.find((p) => p.id === id);
}

// Session & Multi-account switcher
export function signIn(user: User) {
  const withHandle: User = { ...user, handle: user.handle ?? user.email.split("@")[0] ?? user.name.toLowerCase() };
  const others = state.accounts.filter((a) => a.email.toLowerCase() !== withHandle.email.toLowerCase());
  set({ user: withHandle, accounts: [withHandle, ...others] });
}
export function switchAccount(email: string) {
  const target = state.accounts.find((a) => a.email.toLowerCase() === email.toLowerCase());
  if (target) set({ user: target, accountSwitcherOpen: false });
}
export function removeAccount(email: string) {
  const remaining = state.accounts.filter((a) => a.email.toLowerCase() !== email.toLowerCase());
  const nextUser = state.user?.email.toLowerCase() === email.toLowerCase() ? remaining[0] ?? null : state.user;
  set({ accounts: remaining, user: nextUser });
}
export const signOut = () => set({ user: null, youtubeConnected: false, youtubeChannel: null });
export const setAccountSwitcherOpen = (open: boolean) => set({ accountSwitcherOpen: open });

// YouTube integration state
export function setYoutubeStatus(patch: { configured?: boolean | null; connected?: boolean; channelTitle?: string | null }) {
  set({
    youtubeConfigured: patch.configured !== undefined ? patch.configured : state.youtubeConfigured,
    youtubeConnected: patch.connected !== undefined ? patch.connected : state.youtubeConnected,
    youtubeChannel: patch.channelTitle !== undefined ? patch.channelTitle : state.youtubeChannel,
  });
}

// Updater state
export function setUpdaterState(patch: Partial<UpdaterState>) {
  set({ updater: { ...state.updater, ...patch } });
}
export function dismissUpdateVersion(version: string) {
  AsyncStorage.setItem(DISMISSED_UPDATE_KEY, version).catch(() => {});
  set({ updater: { ...state.updater, dismissedVersion: version, promptOpen: false } });
}

// Settings
export function getSetting(sectionId: string, key: string, from: State["settings"] = state.settings): string | boolean | undefined {
  const stored = from[settingId(sectionId, key)];
  if (stored !== undefined) return stored;
  const item = getItem(sectionId, key);
  return item && (item.type === "toggle" || item.type === "choice") ? item.default : undefined;
}
export function setSetting(sectionId: string, key: string, value: string | boolean) {
  set({ settings: { ...state.settings, [settingId(sectionId, key)]: value } });
  if (sectionId === "apariencia" && key === "tema") applyTheme();
}
export const sectionCount = sections.length;

// Sheets
export const openMenu = (trackId: string | null) => set({ menuTrack: trackId });
export const openPicker = (trackId: string | null) => set({ pickerTrack: trackId });

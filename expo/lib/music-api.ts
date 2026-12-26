// Resilient API wrapper over generated api.gen.ts: deduplication, TTL cache, timeouts, and user-safe error mapping.
import AsyncStorage from "@react-native-async-storage/async-storage";

import {
  ApiError,
  disconnectYoutube,
  getLyrics,
  getUpdateManifest,
  getYoutubeAccount,
  listYoutubePlaylists,
  listYoutubePlaylistSongs,
  searchSongs,
  startYoutubeConnect,
  type GetLyricsOutput,
  type GetUpdateManifestOutput,
  type GetYoutubeAccountOutput,
  type ListYoutubePlaylistsOutput,
  type SearchSongsOutput,
} from "./api.gen";
import { BackendUnavailableError, isBackendAvailable, UpdateRequiredError } from "./lovable-api";

export type ApiErrorKind = "backend_unset" | "offline" | "timeout" | "unauthorized" | "not_configured" | "update_required" | "server";

export type ApiResult<T> =
  | { ok: true; data: T; fromCache?: boolean }
  | { ok: false; kind: ApiErrorKind; message: string };

type CacheEntry<T> = { at: number; value: T };

const memoryCache = new Map<string, CacheEntry<unknown>>();
const inflight = new Map<string, Promise<ApiResult<unknown>>>();
const STORAGE_PREFIX = "essnt.cache.v1:";
const TIMEOUT_MS = 9000;

export const CACHE_TTL = {
  search: 5 * 60_000,
  lyrics: 24 * 60 * 60_000,
  playlists: 2 * 60_000,
  account: 60_000,
  manifest: 10 * 60_000,
} as const;

function withTimeout<T>(promise: Promise<T>, ms = TIMEOUT_MS): Promise<T> {
  return new Promise<T>((resolve, reject) => {
    const timer = setTimeout(() => reject(new Error("__TIMEOUT__")), ms);
    promise.then(
      (v) => {
        clearTimeout(timer);
        resolve(v);
      },
      (e) => {
        clearTimeout(timer);
        reject(e);
      },
    );
  });
}

function classifyError(error: unknown): { kind: ApiErrorKind; message: string } {
  if (error instanceof BackendUnavailableError) {
    return { kind: "backend_unset", message: "Servidor no conectado en esta vista previa." };
  }
  if (error instanceof UpdateRequiredError) {
    return { kind: "update_required", message: "Esta versión requiere actualizarse para seguir conectando." };
  }
  if (error instanceof Error && error.message === "__TIMEOUT__") {
    return { kind: "timeout", message: "La solicitud tardó demasiado. Intenta nuevamente." };
  }
  if (error instanceof ApiError) {
    if (error.status === 401) return { kind: "unauthorized", message: "Inicia sesión para usar esta función." };
    if (error.status === 409 || error.status === 503) {
      return { kind: "not_configured", message: "Este servicio externo aún no está configurado en el servidor." };
    }
    if (error.status === 504) return { kind: "timeout", message: "El servicio tardó demasiado en responder." };
    return { kind: "server", message: "El servicio no está disponible en este momento." };
  }
  return { kind: "offline", message: "Sin conexión o error de red. Revisa tu internet." };
}

async function readPersistent<T>(key: string, ttl: number): Promise<T | null> {
  const mem = memoryCache.get(key) as CacheEntry<T> | undefined;
  if (mem && Date.now() - mem.at < ttl) return mem.value;
  try {
    const raw = await AsyncStorage.getItem(STORAGE_PREFIX + key);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as CacheEntry<T>;
    if (Date.now() - parsed.at < ttl) {
      memoryCache.set(key, parsed);
      return parsed.value;
    }
  } catch {}
  return null;
}

async function writePersistent<T>(key: string, value: T, persist: boolean): Promise<void> {
  const entry: CacheEntry<T> = { at: Date.now(), value };
  memoryCache.set(key, entry);
  if (!persist) return;
  try {
    await AsyncStorage.setItem(STORAGE_PREFIX + key, JSON.stringify(entry));
  } catch {}
}

async function cachedCall<T>(
  key: string,
  ttl: number,
  fn: () => Promise<T>,
  options: { persist?: boolean; force?: boolean } = {},
): Promise<ApiResult<T>> {
  if (!isBackendAvailable()) {
    return { ok: false, kind: "backend_unset", message: "Servidor no conectado en esta vista previa." };
  }
  if (!options.force) {
    const hit = await readPersistent<T>(key, ttl);
    if (hit !== null) return { ok: true, data: hit, fromCache: true };
  }
  const existing = inflight.get(key) as Promise<ApiResult<T>> | undefined;
  if (existing) return existing;

  const task = (async (): Promise<ApiResult<T>> => {
    try {
      const data = await withTimeout(fn());
      await writePersistent(key, data, options.persist ?? false);
      return { ok: true, data, fromCache: false };
    } catch (error) {
      const info = classifyError(error);
      return { ok: false, ...info };
    } finally {
      inflight.delete(key);
    }
  })();

  inflight.set(key, task as Promise<ApiResult<unknown>>);
  return task;
}

export async function clearApiCache(): Promise<number> {
  const count = memoryCache.size;
  memoryCache.clear();
  try {
    const keys = await AsyncStorage.getAllKeys();
    const cacheKeys = keys.filter((k) => k.startsWith(STORAGE_PREFIX));
    if (cacheKeys.length) await AsyncStorage.multiRemove(cacheKeys);
    return count + cacheKeys.length;
  } catch {
    return count;
  }
}

export async function estimateApiCacheBytes(): Promise<number> {
  let total = 0;
  try {
    const keys = await AsyncStorage.getAllKeys();
    const cacheKeys = keys.filter((k) => k.startsWith(STORAGE_PREFIX));
    if (!cacheKeys.length) return 0;
    const entries = await AsyncStorage.multiGet(cacheKeys);
    for (const [, val] of entries) {
      if (val) total += val.length;
    }
  } catch {}
  return total;
}

export function isApiConfigured(): boolean {
  return isBackendAvailable();
}

export type ExternalSong = SearchSongsOutput["songs"][number];
export type YoutubePlaylistSummary = ListYoutubePlaylistsOutput["playlists"][number];

export function searchSongsCached(q: string, force = false): Promise<ApiResult<SearchSongsOutput>> {
  const trimmed = q.trim();
  if (trimmed.length < 2) return Promise.resolve({ ok: true, data: { songs: [] }, fromCache: true });
  return cachedCall(`search:${trimmed.toLowerCase()}`, CACHE_TTL.search, () => searchSongs({ q: trimmed }), { persist: true, force });
}

export function getLyricsCached(title: string, artist: string, force = false): Promise<ApiResult<GetLyricsOutput>> {
  const key = `lyrics:${title.trim().toLowerCase()}|${artist.trim().toLowerCase()}`;
  return cachedCall(key, CACHE_TTL.lyrics, () => getLyrics({ title: title.trim(), artist: artist.trim() }), { persist: true, force });
}

export function getYoutubeAccountSafe(force = false): Promise<ApiResult<GetYoutubeAccountOutput>> {
  return cachedCall("yt:account", CACHE_TTL.account, () => getYoutubeAccount(), { persist: false, force });
}

export async function startYoutubeConnectSafe(returnTo: string): Promise<ApiResult<{ url: string }>> {
  if (!isBackendAvailable()) {
    return { ok: false, kind: "backend_unset", message: "Servidor no conectado en esta vista previa." };
  }
  try {
    const data = await withTimeout(startYoutubeConnect({ returnTo }));
    return { ok: true, data };
  } catch (error) {
    return { ok: false, ...classifyError(error) };
  }
}

export async function disconnectYoutubeSafe(): Promise<ApiResult<{ ok: boolean }>> {
  if (!isBackendAvailable()) {
    return { ok: false, kind: "backend_unset", message: "Servidor no conectado en esta vista previa." };
  }
  try {
    const data = await withTimeout(disconnectYoutube());
    memoryCache.delete("yt:account");
    memoryCache.delete("yt:playlists");
    return { ok: true, data };
  } catch (error) {
    return { ok: false, ...classifyError(error) };
  }
}

export function listYoutubePlaylistsSafe(force = false): Promise<ApiResult<ListYoutubePlaylistsOutput>> {
  return cachedCall("yt:playlists", CACHE_TTL.playlists, () => listYoutubePlaylists(), { persist: true, force });
}

export function listYoutubePlaylistSongsSafe(id: string, force = false): Promise<ApiResult<{ songs: ExternalSong[] }>> {
  return cachedCall(`yt:pl:${id}`, CACHE_TTL.playlists, () => listYoutubePlaylistSongs({ id }), { persist: true, force });
}

export function fetchUpdateManifest(
  input: { channel?: "stable" | "beta" | "canary"; currentVersion?: string; platform?: string } = {},
  force = false,
): Promise<ApiResult<GetUpdateManifestOutput>> {
  return cachedCall(
    `updater:${input.channel ?? "stable"}`,
    CACHE_TTL.manifest,
    () => getUpdateManifest(input),
    { persist: true, force },
  );
}

// lovable-skill: expo-backend-api@14. Generated from src/routes/api/public/ by `bun run gen:api`; do not edit.
import { api, setTokenProvider } from "./lovable-api";
import { getAccessToken } from "./api-auth";

export { ApiError } from "./lovable-api";

setTokenProvider(getAccessToken);

// An enum value in a response that this build was not generated with reaches screens as this literal.
export const UNKNOWN_ENUM_VALUE = "__unknown__";

interface EnumShape {
  enum?: unknown[];
  props?: Record<string, EnumShape>;
  items?: EnumShape;
  anyOf?: Record<string, EnumShape>;
}

function _knownEnums(value: unknown, shape: EnumShape): unknown {
  if (shape.enum) return shape.enum.includes(value) ? value : UNKNOWN_ENUM_VALUE;
  if (shape.anyOf) {
    const branch = shape.anyOf[value === null ? "null" : Array.isArray(value) ? "array" : typeof value];
    return branch ? _knownEnums(value, branch) : value;
  }
  if (Array.isArray(value)) {
    const items = shape.items;
    return items ? value.map((item) => _knownEnums(item, items)) : value;
  }
  if (value !== null && typeof value === "object" && shape.props) {
    const record = value as Record<string, unknown>;
    for (const [key, prop] of Object.entries(shape.props)) {
      if (Object.prototype.hasOwnProperty.call(record, key)) record[key] = _knownEnums(record[key], prop);
    }
  }
  return value;
}

export interface DisconnectYoutubeOutput {
  ok: boolean;
}
export function disconnectYoutube(): Promise<DisconnectYoutubeOutput> {
  return api.delete<DisconnectYoutubeOutput>(`/api/public/youtube/account`);
}

export interface GetLyricsInput {
  title: string;
  artist: string;
}
export interface GetLyricsOutput {
  synced:
    | {
        at: number;
        text: string;
      }[]
    | null;
  plain: string | null;
}
export function getLyrics(input: GetLyricsInput): Promise<GetLyricsOutput> {
  return api.get<GetLyricsOutput>(`/api/public/lyrics` + "?input=" + encodeURIComponent(JSON.stringify(input)));
}

export interface GetUpdateManifestInput {
  channel?: "stable" | "beta" | "canary";
  currentVersion?: string;
  platform?: string;
}
export interface GetUpdateManifestOutput {
  version: string;
  versionCode: number;
  runtimeVersion: string;
  releaseChannel: "stable" | "beta" | "canary" | "__unknown__";
  releaseDate: string;
  title: string;
  summary: string;
  changelog: string[];
  improvements: string[];
  fixes: string[];
  bannerUrl: string | null;
  apkUrl: string | null;
  sha256: string | null;
  sizeBytes: number | null;
  updateType: "ota" | "native-apk" | "none" | "__unknown__";
  mandatory: boolean;
  minSupportedVersion: string;
  notes: string | null;
}
export function getUpdateManifest(input: GetUpdateManifestInput = {}): Promise<GetUpdateManifestOutput> {
  return api.get<GetUpdateManifestOutput>(`/api/public/updater/manifest` + "?input=" + encodeURIComponent(JSON.stringify(input))).then((data) => _knownEnums(data, {"props":{"releaseChannel":{"enum":["stable","beta","canary"]},"updateType":{"enum":["ota","native-apk","none"]}}}) as GetUpdateManifestOutput);
}

export interface GetYoutubeAccountOutput {
  configured: boolean;
  connected: boolean;
  channelTitle: string | null;
}
export function getYoutubeAccount(): Promise<GetYoutubeAccountOutput> {
  return api.get<GetYoutubeAccountOutput>(`/api/public/youtube/account`);
}

export interface ListYoutubePlaylistsOutput {
  playlists: {
    id: string;
    title: string;
    count: number;
    thumbnail: string;
  }[];
}
export function listYoutubePlaylists(): Promise<ListYoutubePlaylistsOutput> {
  return api.get<ListYoutubePlaylistsOutput>(`/api/public/youtube/playlists`);
}

export interface ListYoutubePlaylistSongsInput {
  id: string;
}
export interface ListYoutubePlaylistSongsOutput {
  songs: {
    videoId: string;
    title: string;
    artist: string;
    channel: string;
    thumbnail: string;
  }[];
}
export function listYoutubePlaylistSongs(input: ListYoutubePlaylistSongsInput): Promise<ListYoutubePlaylistSongsOutput> {
  const { id, ...rest } = input;
  return api.get<ListYoutubePlaylistSongsOutput>(`/api/public/youtube/playlists/${encodeURIComponent(String(id))}` + "?input=" + encodeURIComponent(JSON.stringify(rest)));
}

export interface SearchSongsInput {
  q: string;
}
export interface SearchSongsOutput {
  songs: {
    videoId: string;
    title: string;
    artist: string;
    channel: string;
    thumbnail: string;
  }[];
}
export function searchSongs(input: SearchSongsInput): Promise<SearchSongsOutput> {
  return api.get<SearchSongsOutput>(`/api/public/songs/search` + "?input=" + encodeURIComponent(JSON.stringify(input)));
}

export interface StartYoutubeConnectInput {
  returnTo: string;
}
export interface StartYoutubeConnectOutput {
  url: string;
}
export function startYoutubeConnect(input: StartYoutubeConnectInput): Promise<StartYoutubeConnectOutput> {
  return api.post<StartYoutubeConnectOutput>(`/api/public/youtube/account`, input);
}

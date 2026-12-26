// lovable-skill: expo-backend-api@14. Generated from src/routes/api/public/ by `bun run gen:api`; do not edit.
import { api, setTokenProvider } from "./lovable-api";
import { getAccessToken } from "./api-auth";

export { ApiError } from "./lovable-api";

setTokenProvider(getAccessToken);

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

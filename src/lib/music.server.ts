// YouTube search (through the linked YouTube Data API connection) and lyrics from lrclib.net.
const GATEWAY = "https://connector-gateway.lovable.dev/udc_youtube_data_api";

export type SongResult = { videoId: string; title: string; artist: string; channel: string; thumbnail: string };
export type LyricsResult = { synced: { at: number; text: string }[] | null; plain: string | null };

const entities: Record<string, string> = { "&amp;": "&", "&quot;": '"', "&#39;": "'", "&lt;": "<", "&gt;": ">" };
const decode = (s: string) => s.replace(/&amp;|&quot;|&#39;|&lt;|&gt;/g, (m) => entities[m] ?? m);

/** Splits "Artist - Song (Official Video)" into its parts; falls back to the channel name as the artist. */
export function splitTitle(raw: string, channel: string): { title: string; artist: string } {
  const clean = decode(raw).replace(/\s*[([][^)\]]*[)\]]/g, "").replace(/\s+/g, " ").trim();
  const at = clean.indexOf(" - ");
  const fromChannel = channel.replace(/\s*-\s*Topic$/i, "").replace(/VEVO$/i, "").trim();
  if (at > 0) return { artist: clean.slice(0, at).trim(), title: clean.slice(at + 3).trim() || clean };
  return { artist: fromChannel, title: clean || decode(raw) };
}

type SearchItem = { id?: { videoId?: string }; snippet?: { title?: string; channelTitle?: string; thumbnails?: Record<string, { url?: string } | undefined> } };

const REQUEST_TIMEOUT_MS = 8000;

async function fetchWithTimeout(url: string, init: RequestInit = {}, timeoutMs = REQUEST_TIMEOUT_MS): Promise<Response> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    return await fetch(url, { ...init, signal: controller.signal });
  } catch (error) {
    if (error instanceof Error && error.name === "AbortError") {
      throw new Error("Upstream request timed out");
    }
    throw error;
  } finally {
    clearTimeout(timer);
  }
}

export async function searchYoutube(query: string): Promise<SongResult[]> {
  const lovableKey = process.env["LOVABLE_API_KEY"];
  const connectionKey = process.env["UDC_YOUTUBE_DATA_API_API_KEY"];
  if (!lovableKey || !connectionKey) throw new Error("YouTube connection is not configured");
  const params = new URLSearchParams({ part: "snippet", type: "video", videoCategoryId: "10", maxResults: "15", q: `${query} official audio` });
  const response = await fetchWithTimeout(`${GATEWAY}/search?${params.toString()}`, {
    headers: { Authorization: `Bearer ${lovableKey}`, "X-Connection-Api-Key": connectionKey },
  });
  if (!response.ok) {
    const body = await response.text();
    console.error(`YouTube search failed [${response.status}]: ${body}`);
    throw new Error(`YouTube search failed [${response.status}]`);
  }
  const data = (await response.json()) as { items?: SearchItem[] };
  const songs: SongResult[] = [];
  for (const item of data.items ?? []) {
    const videoId = item.id?.videoId;
    const snippet = item.snippet;
    if (!videoId || !snippet?.title) continue;
    const channel = decode(snippet.channelTitle ?? "");
    const thumbs = snippet.thumbnails ?? {};
    const thumbnail = thumbs["high"]?.url ?? thumbs["medium"]?.url ?? thumbs["default"]?.url ?? "";
    songs.push({ videoId, channel, thumbnail, ...splitTitle(snippet.title, channel) });
  }
  return songs;
}

/** Turns LRC text ("[01:02.50] line") into timed lines, in seconds. */
export function parseLrc(lrc: string): { at: number; text: string }[] {
  const lines: { at: number; text: string }[] = [];
  for (const row of lrc.split("\n")) {
    const match = /^\[(\d+):(\d+(?:\.\d+)?)\]\s*(.*)$/.exec(row.trim());
    if (!match) continue;
    const text = (match[3] ?? "").trim();
    if (text) lines.push({ at: Number(match[1]) * 60 + Number(match[2]), text });
  }
  return lines;
}

type LrcRecord = { syncedLyrics?: string | null; plainLyrics?: string | null };

export async function fetchLyrics(title: string, artist: string): Promise<LyricsResult> {
  const headers = { "User-Agent": "ESSNT-MUSIC/2.0 (https://lovable.dev)" };
  const params = new URLSearchParams({ track_name: title, artist_name: artist });
  let record: LrcRecord | undefined;
  const exact = await fetchWithTimeout(`https://lrclib.net/api/get?${params.toString()}`, { headers });
  if (exact.ok) {
    record = (await exact.json()) as LrcRecord;
  } else if (exact.status === 404) {
    const loose = await fetchWithTimeout(`https://lrclib.net/api/search?${params.toString()}`, { headers });
    if (loose.ok) {
      const list = (await loose.json()) as LrcRecord[];
      record = list.find((x) => x.syncedLyrics) ?? list.find((x) => x.plainLyrics);
    }
  } else {
    console.error(`lrclib failed [${exact.status}]`);
    throw new Error("Lyrics source failed");
  }
  const synced = record?.syncedLyrics ? parseLrc(record.syncedLyrics) : [];
  return { synced: synced.length ? synced : null, plain: record?.plainLyrics?.trim() || null };
}

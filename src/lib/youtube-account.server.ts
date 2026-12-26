// Each person's own YouTube account: Google OAuth with the builder's Google client, refresh tokens kept
// server-side only (tables without client policies), read-only access to their playlists.
import { splitTitle, type SongResult } from "./music.server";

const PROJECT_ID = "036f5f20-fcfc-4903-877c-bde6d0deedea";
const APP_SCHEME = "p036f5f20fcfc4903877cbde6d0deedea";
const SCOPE = "https://www.googleapis.com/auth/youtube.readonly";
const API = "https://www.googleapis.com/youtube/v3";
const STATE_TTL_MS = 10 * 60_000;

export class YoutubeNotConnected extends Error {}

function credentials() {
  const id = process.env["GOOGLE_YOUTUBE_CLIENT_ID"];
  const secret = process.env["GOOGLE_YOUTUBE_CLIENT_SECRET"];
  return id && secret ? { id, secret } : null;
}
export const youtubeConfigured = () => credentials() !== null;

async function admin() {
  const { supabaseAdmin } = await import("@/integrations/supabase/client.server");
  return supabaseAdmin;
}

/** The callback URL Google returns to: the stable project host the request arrived on, else the preview host. */
export function callbackUrl(request: Request): string {
  const host = new URL(request.url).hostname;
  const origin = /^project--[0-9a-f-]+(-dev)?\.lovable\.app$/.test(host) ? `https://${host}` : `https://project--${PROJECT_ID}-dev.lovable.app`;
  return `${origin}/api/public/youtube/callback`;
}

/** Only the app itself (its link scheme, its previews, a local Quick view) may be the place Google sign-in returns to. */
export function isAllowedReturn(url: string): boolean {
  return (
    new RegExp(`^(exp\\+)?${APP_SCHEME}://`).test(url) ||
    /^https:\/\/[a-z0-9-]+\.lovable\.app(\/|$)/.test(url) ||
    /^http:\/\/localhost(:\d+)?(\/|$)/.test(url)
  );
}

export async function startConnect(userId: string, request: Request, returnTo: string): Promise<string> {
  const creds = credentials();
  if (!creds) throw new Error("Google client is not configured");
  const bytes = new Uint8Array(32);
  crypto.getRandomValues(bytes);
  const state = Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
  const redirectUri = callbackUrl(request);
  const db = await admin();
  await db.from("youtube_oauth_states").delete().eq("user_id", userId);
  const { error } = await db.from("youtube_oauth_states").insert({ state, user_id: userId, redirect_uri: redirectUri, return_to: returnTo });
  if (error) throw error;
  const params = new URLSearchParams({ client_id: creds.id, redirect_uri: redirectUri, response_type: "code", scope: SCOPE, access_type: "offline", prompt: "consent", include_granted_scopes: "true", state });
  return `https://accounts.google.com/o/oauth2/v2/auth?${params.toString()}`;
}

async function tokenRequest(body: Record<string, string>): Promise<{ access_token?: string; refresh_token?: string }> {
  const response = await fetch("https://oauth2.googleapis.com/token", { method: "POST", headers: { "Content-Type": "application/x-www-form-urlencoded" }, body: new URLSearchParams(body).toString() });
  if (!response.ok) {
    console.error(`Google token request failed [${response.status}]: ${await response.text()}`);
    throw new Error("Google token request failed");
  }
  return (await response.json()) as { access_token?: string; refresh_token?: string };
}

async function youtubeGet<T>(accessToken: string, path: string, params: Record<string, string>): Promise<T> {
  const response = await fetch(`${API}/${path}?${new URLSearchParams(params).toString()}`, { headers: { Authorization: `Bearer ${accessToken}` } });
  if (!response.ok) {
    console.error(`YouTube ${path} failed [${response.status}]: ${await response.text()}`);
    throw new Error(`YouTube ${path} failed`);
  }
  return (await response.json()) as T;
}

/** Finishes Google sign-in; returns where to send the browser back to, with the outcome. */
export async function finishConnect(code: string | null, state: string | null): Promise<string | null> {
  if (!state) return null;
  const db = await admin();
  const { data: row } = await db.from("youtube_oauth_states").delete().eq("state", state).select("user_id, redirect_uri, return_to, created_at").maybeSingle();
  if (!row) return null;
  const back = (status: string) => `${row.return_to}${row.return_to.includes("?") ? "&" : "?"}status=${status}`;
  const creds = credentials();
  if (!code || !creds || Date.now() - new Date(row.created_at).getTime() > STATE_TTL_MS) return back("error");
  try {
    const tokens = await tokenRequest({ code, client_id: creds.id, client_secret: creds.secret, redirect_uri: row.redirect_uri, grant_type: "authorization_code" });
    if (!tokens.refresh_token || !tokens.access_token) return back("error");
    const channels = await youtubeGet<{ items?: { snippet?: { title?: string } }[] }>(tokens.access_token, "channels", { part: "snippet", mine: "true" });
    const { error } = await db.from("youtube_connections").upsert({ user_id: row.user_id, refresh_token: tokens.refresh_token, channel_title: channels.items?.[0]?.snippet?.title ?? null, updated_at: new Date().toISOString() });
    if (error) throw error;
    return back("ok");
  } catch (e) {
    console.error("YouTube connect failed", e);
    return back("error");
  }
}

export async function getAccount(userId: string): Promise<{ connected: boolean; channelTitle: string | null }> {
  const db = await admin();
  const { data } = await db.from("youtube_connections").select("channel_title").eq("user_id", userId).maybeSingle();
  return { connected: !!data, channelTitle: data?.channel_title ?? null };
}

export async function disconnect(userId: string): Promise<void> {
  const db = await admin();
  const { data } = await db.from("youtube_connections").delete().eq("user_id", userId).select("refresh_token").maybeSingle();
  if (data?.refresh_token) await fetch(`https://oauth2.googleapis.com/revoke?token=${encodeURIComponent(data.refresh_token)}`, { method: "POST" }).catch(() => undefined);
}

async function accessTokenFor(userId: string): Promise<string> {
  const creds = credentials();
  const db = await admin();
  const { data } = await db.from("youtube_connections").select("refresh_token").eq("user_id", userId).maybeSingle();
  if (!creds || !data) throw new YoutubeNotConnected();
  const tokens = await tokenRequest({ client_id: creds.id, client_secret: creds.secret, refresh_token: data.refresh_token, grant_type: "refresh_token" });
  if (!tokens.access_token) throw new YoutubeNotConnected();
  return tokens.access_token;
}

type Thumbs = Record<string, { url?: string } | undefined> | undefined;
const thumb = (t: Thumbs) => t?.["high"]?.url ?? t?.["medium"]?.url ?? t?.["default"]?.url ?? "";

export async function listPlaylists(userId: string) {
  const token = await accessTokenFor(userId);
  const data = await youtubeGet<{ items?: { id?: string; snippet?: { title?: string; thumbnails?: Thumbs }; contentDetails?: { itemCount?: number } }[] }>(token, "playlists", { part: "snippet,contentDetails", mine: "true", maxResults: "50" });
  return (data.items ?? []).flatMap((p) => (p.id ? [{ id: p.id, title: p.snippet?.title ?? "", count: p.contentDetails?.itemCount ?? 0, thumbnail: thumb(p.snippet?.thumbnails) }] : []));
}

export async function listPlaylistSongs(userId: string, playlistId: string): Promise<SongResult[]> {
  const token = await accessTokenFor(userId);
  const data = await youtubeGet<{ items?: { snippet?: { title?: string; videoOwnerChannelTitle?: string; thumbnails?: Thumbs; resourceId?: { videoId?: string } } }[] }>(token, "playlistItems", { part: "snippet", playlistId, maxResults: "50" });
  return (data.items ?? []).flatMap((item) => {
    const s = item.snippet;
    const videoId = s?.resourceId?.videoId;
    if (!videoId || !s?.title || !s.videoOwnerChannelTitle) return [];
    return [{ videoId, channel: s.videoOwnerChannelTitle, thumbnail: thumb(s.thumbnails), ...splitTitle(s.title, s.videoOwnerChannelTitle) }];
  });
}

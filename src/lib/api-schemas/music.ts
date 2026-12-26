import { z } from "zod/v4";

export const Song = z.object({
  videoId: z.string(),
  title: z.string(),
  artist: z.string(),
  channel: z.string(),
  thumbnail: z.string(),
});

export const LyricLine = z.object({ at: z.number(), text: z.string() });
export const Lyrics = z.object({ synced: z.array(LyricLine).nullable(), plain: z.string().nullable() });

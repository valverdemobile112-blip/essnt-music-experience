import { z } from "zod/v4";

export const YoutubeAccount = z.object({ configured: z.boolean(), connected: z.boolean(), channelTitle: z.string().nullable() });
export const YoutubePlaylist = z.object({ id: z.string(), title: z.string(), count: z.number(), thumbnail: z.string() });

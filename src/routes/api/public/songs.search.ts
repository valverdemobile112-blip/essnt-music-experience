import { createFileRoute } from "@tanstack/react-router";
import { z } from "zod/v4";

import { apiError, apiGet, apiHandlers } from "@/lib/api-route";
import { Song } from "@/lib/api-schemas/music";
import { searchYoutube } from "@/lib/music.server";

export const Route = createFileRoute("/api/public/songs/search")({
  server: {
    handlers: apiHandlers(
      apiGet({
        name: "searchSongs",
        input: z.object({ q: z.string().trim().min(2).max(100) }),
        output: z.object({ songs: z.array(Song) }),
        handler: async ({ input }) => {
          try {
            return { songs: await searchYoutube(input.q) };
          } catch {
            throw apiError(502, "Song search is unavailable");
          }
        },
      }),
    ),
  },
});

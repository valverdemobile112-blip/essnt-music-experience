import { createFileRoute } from "@tanstack/react-router";
import { z } from "zod/v4";

import { apiError, apiGet, apiHandlers } from "@/lib/api-route";
import { Lyrics } from "@/lib/api-schemas/music";
import { fetchLyrics } from "@/lib/music.server";

export const Route = createFileRoute("/api/public/lyrics")({
  server: {
    handlers: apiHandlers(
      apiGet({
        name: "getLyrics",
        input: z.object({ title: z.string().trim().min(1).max(200), artist: z.string().trim().max(200) }),
        output: Lyrics,
        handler: async ({ input }) => {
          try {
            return await fetchLyrics(input.title, input.artist);
          } catch {
            throw apiError(502, "Lyrics are unavailable");
          }
        },
      }),
    ),
  },
});

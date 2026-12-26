import { createFileRoute } from "@tanstack/react-router";
import { z } from "zod/v4";

import { apiError, apiGet, apiHandlers } from "@/lib/api-route";
import { Song } from "@/lib/api-schemas/music";
import { listPlaylistSongs, YoutubeNotConnected } from "@/lib/youtube-account.server";

export const Route = createFileRoute("/api/public/youtube/playlists/$id")({
  server: {
    handlers: apiHandlers(
      apiGet({
        name: "listYoutubePlaylistSongs",
        input: z.object({ id: z.string().min(1).max(100) }),
        output: z.object({ songs: z.array(Song) }),
        handler: async ({ input, userId }) => {
          try {
            return { songs: await listPlaylistSongs(userId, input.id) };
          } catch (e) {
            throw e instanceof YoutubeNotConnected ? apiError(409, "YouTube is not connected") : apiError(502, "YouTube is unavailable");
          }
        },
      }),
    ),
  },
});

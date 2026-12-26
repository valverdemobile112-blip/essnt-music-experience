import { createFileRoute } from "@tanstack/react-router";
import { z } from "zod/v4";

import { apiError, apiGet, apiHandlers } from "@/lib/api-route";
import { YoutubePlaylist } from "@/lib/api-schemas/youtube";
import { listPlaylists, YoutubeNotConnected } from "@/lib/youtube-account.server";

export const Route = createFileRoute("/api/public/youtube/playlists")({
  server: {
    handlers: apiHandlers(
      apiGet({
        name: "listYoutubePlaylists",
        output: z.object({ playlists: z.array(YoutubePlaylist) }),
        handler: async ({ userId }) => {
          try {
            return { playlists: await listPlaylists(userId) };
          } catch (e) {
            throw e instanceof YoutubeNotConnected ? apiError(409, "YouTube is not connected") : apiError(502, "YouTube is unavailable");
          }
        },
      }),
    ),
  },
});

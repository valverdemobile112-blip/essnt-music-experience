import { createFileRoute } from "@tanstack/react-router";
import { z } from "zod/v4";

import { apiDelete, apiError, apiGet, apiHandlers, apiPost } from "@/lib/api-route";
import { YoutubeAccount } from "@/lib/api-schemas/youtube";
import { disconnect, getAccount, isAllowedReturn, startConnect, youtubeConfigured } from "@/lib/youtube-account.server";

export const Route = createFileRoute("/api/public/youtube/account")({
  server: {
    handlers: apiHandlers(
      apiGet({
        name: "getYoutubeAccount",
        output: YoutubeAccount,
        handler: async ({ userId }) => ({ configured: youtubeConfigured(), ...(await getAccount(userId)) }),
      }),
      apiPost({
        name: "startYoutubeConnect",
        input: z.object({ returnTo: z.string().max(300) }),
        output: z.object({ url: z.string() }),
        handler: async ({ input, userId, request }) => {
          if (!youtubeConfigured()) throw apiError(409, "YouTube sign-in is not configured");
          if (!isAllowedReturn(input.returnTo)) throw apiError(400, "Invalid return address");
          return { url: await startConnect(userId, request, input.returnTo) };
        },
      }),
      apiDelete({
        name: "disconnectYoutube",
        output: z.object({ ok: z.boolean() }),
        handler: async ({ userId }) => {
          await disconnect(userId);
          return { ok: true };
        },
      }),
    ),
  },
});

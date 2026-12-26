import { createFileRoute } from "@tanstack/react-router";

import { finishConnect } from "@/lib/youtube-account.server";

// Google returns here after a person authorises their YouTube account. The caller is verified by the
// one-time state created for a signed-in person; nothing private is returned, only a redirect to the app.
export const Route = createFileRoute("/api/public/youtube/callback")({
  server: {
    handlers: {
      GET: async ({ request }) => {
        const url = new URL(request.url);
        const target = await finishConnect(url.searchParams.get("error") ? null : url.searchParams.get("code"), url.searchParams.get("state"));
        if (!target) return new Response("Este enlace ya no es válido. Vuelve a ESSNT MUSIC e inténtalo de nuevo.", { status: 400, headers: { "Content-Type": "text/plain; charset=utf-8" } });
        return new Response(null, { status: 302, headers: { Location: target } });
      },
    },
  },
});

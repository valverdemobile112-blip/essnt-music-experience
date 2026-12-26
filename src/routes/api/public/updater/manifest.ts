import { createFileRoute } from "@tanstack/react-router";
import { z } from "zod/v4";

import { apiGet, apiHandlers } from "@/lib/api-route";
import { UpdateManifest, type UpdateManifestDTO } from "@/lib/api-schemas/updater";

const DEFAULT_MANIFEST: UpdateManifestDTO = {
  version: "2.0.0",
  versionCode: 2,
  runtimeVersion: "2.0.0",
  releaseChannel: "stable",
  releaseDate: "2026-12-26",
  title: "ESSNT MUSIC 2.0",
  summary: "Liquid Glass, navegación flotante de 5 secciones, reproductor inmersivo, Replay audiovisual, Configuración en 14 bloques y actualizador oficial.",
  changelog: [
    "Nuevo sistema visual Liquid Glass con tema blanco puro y negro profundo.",
    "Barra de navegación flotante con Inicio, Explorar, Radio, Biblioteca y Buscar.",
    "Mini reproductor compacto que se oculta automáticamente al cerrar la sesión.",
    "Reproductor completo con portada inmersiva, letras en vivo desde lrclib, cola reordenable y control de velocidad.",
    "ESSNT Replay audiovisual interactivo disponible del 1 de diciembre al 1 de enero.",
    "Configuración reorganizada en 14 bloques más sección independiente de Actualizador.",
  ],
  improvements: [
    "Cliente API con caché, deduplicación de solicitudes y tiempos de espera.",
    "Búsqueda en YouTube y letras habilitadas tanto para invitados como para cuentas iniciadas.",
    "Compatibilidad edge-to-edge mejorada en Android.",
  ],
  fixes: [
    "Corregidos errores 401 al buscar canciones o cargar letras sin sesión iniciada.",
    "Actualizado el contrato de API para exponer la integración con playlists de YouTube.",
  ],
  bannerUrl: null,
  apkUrl: null,
  sha256: null,
  sizeBytes: null,
  updateType: "none",
  mandatory: false,
  minSupportedVersion: "1.0.0",
  notes: "Publica nuevas versiones configurando ESSNT_UPDATE_MANIFEST_JSON o ESSNT_UPDATE_MANIFEST_URL en el servidor.",
};

function loadConfiguredManifest(): UpdateManifestDTO {
  const raw = process.env["ESSNT_UPDATE_MANIFEST_JSON"];
  if (!raw) return DEFAULT_MANIFEST;
  try {
    const parsed = UpdateManifest.safeParse(JSON.parse(raw));
    if (parsed.success) return parsed.data;
    console.error("Invalid ESSNT_UPDATE_MANIFEST_JSON:", parsed.error.issues);
  } catch (error) {
    console.error("Failed to parse ESSNT_UPDATE_MANIFEST_JSON:", error);
  }
  return DEFAULT_MANIFEST;
}

export const Route = createFileRoute("/api/public/updater/manifest")({
  server: {
    handlers: apiHandlers(
      apiGet({
        name: "getUpdateManifest",
        public: true,
        input: z.object({
          channel: z.enum(["stable", "beta", "canary"]).optional(),
          currentVersion: z.string().max(40).optional(),
          platform: z.string().max(20).optional(),
        }),
        output: UpdateManifest,
        handler: async ({ input }) => {
          const manifest = loadConfiguredManifest();
          if (input.channel && manifest.releaseChannel !== input.channel) {
            return { ...manifest, releaseChannel: input.channel };
          }
          return manifest;
        },
      }),
    ),
  },
});

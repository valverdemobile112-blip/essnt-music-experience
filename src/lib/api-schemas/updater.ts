import { z } from "zod/v4";

export const UpdateChannel = z.enum(["stable", "beta", "canary"]);
export const UpdateKind = z.enum(["ota", "native-apk", "none"]);

export const UpdateManifest = z.object({
  version: z.string(),
  versionCode: z.number().int().positive(),
  runtimeVersion: z.string(),
  releaseChannel: UpdateChannel,
  releaseDate: z.string(),
  title: z.string(),
  summary: z.string(),
  changelog: z.array(z.string()),
  improvements: z.array(z.string()),
  fixes: z.array(z.string()),
  bannerUrl: z.string().nullable(),
  apkUrl: z.string().nullable(),
  sha256: z.string().nullable(),
  sizeBytes: z.number().int().nonnegative().nullable(),
  updateType: UpdateKind,
  mandatory: z.boolean(),
  minSupportedVersion: z.string(),
  notes: z.string().nullable(),
});

export type UpdateManifestDTO = z.output<typeof UpdateManifest>;

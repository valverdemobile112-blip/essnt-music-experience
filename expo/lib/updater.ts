// ESSNT Official Updater: checks release manifest, tracks snoozed versions, compares semver safely.
import Constants from "expo-constants";
import { Platform } from "react-native";

import type { GetUpdateManifestOutput } from "./api.gen";
import { fetchUpdateManifest } from "./music-api";

export type InstalledBuild = {
  version: string;
  buildNumber: string;
  runtimeVersion: string;
  channel: "stable" | "beta" | "canary";
  platform: string;
  lastUpdatedDate: string;
};

export function getInstalledBuild(): InstalledBuild {
  const version = Constants.expoConfig?.version ?? "2.0.0";
  const runtimeRaw = Constants.expoConfig?.runtimeVersion;
  const runtimeVersion = typeof runtimeRaw === "string" ? runtimeRaw : version;
  const buildNumber =
    Platform.OS === "ios"
      ? String(Constants.platform?.ios?.buildNumber ?? Constants.expoConfig?.ios?.buildNumber ?? "2")
      : Platform.OS === "android"
        ? String(Constants.platform?.android?.versionCode ?? Constants.expoConfig?.android?.versionCode ?? "2")
        : "2";
  return {
    version,
    buildNumber,
    runtimeVersion,
    channel: "stable",
    platform: Platform.OS,
    lastUpdatedDate: "2026-12-26",
  };
}

export function compareVersions(a: string, b: string): number {
  const clean = (v: string) =>
    v
      .split(/[+-]/)[0]
      ?.split(".")
      .map((n) => parseInt(n, 10) || 0) ?? [0, 0, 0];
  const pa = clean(a);
  const pb = clean(b);
  for (let i = 0; i < 3; i++) {
    const x = pa[i] ?? 0;
    const y = pb[i] ?? 0;
    if (x !== y) return x > y ? 1 : -1;
  }
  return 0;
}

export type UpdateCheckResult =
  | { status: "up-to-date"; manifest: GetUpdateManifestOutput | null; checkedAt: number; message: string }
  | { status: "available"; manifest: GetUpdateManifestOutput; checkedAt: number; compatible: boolean }
  | { status: "error"; manifest: null; checkedAt: number; message: string };

export async function checkForUpdates(force = false): Promise<UpdateCheckResult> {
  const installed = getInstalledBuild();
  const checkedAt = Date.now();
  const res = await fetchUpdateManifest(
    { channel: installed.channel, currentVersion: installed.version, platform: installed.platform },
    force,
  );
  if (!res.ok) {
    return {
      status: "error",
      manifest: null,
      checkedAt,
      message: res.kind === "backend_unset"
        ? "Conecta el servidor de ESSNT para comprobar actualizaciones oficiales en tiempo real."
        : res.message,
    };
  }
  const manifest = res.data;
  const newerByVersion = compareVersions(manifest.version, installed.version) > 0;
  const newerByBuild =
    compareVersions(manifest.version, installed.version) === 0 &&
    manifest.versionCode > (parseInt(installed.buildNumber, 10) || 0);
  if (newerByVersion || newerByBuild) {
    const compatible =
      manifest.updateType !== "ota" || manifest.runtimeVersion === installed.runtimeVersion;
    return { status: "available", manifest, checkedAt, compatible };
  }
  return {
    status: "up-to-date",
    manifest,
    checkedAt,
    message: "Estás utilizando la última versión.",
  };
}

export function formatBytes(bytes: number | null): string {
  if (bytes == null || bytes <= 0) return "No especificado";
  const mb = bytes / (1024 * 1024);
  if (mb >= 1) return `${mb.toFixed(1)} MB`;
  return `${Math.max(1, Math.round(bytes / 1024))} KB`;
}

import { describe, expect, it } from "vitest";

import { parseLrc, splitTitle } from "@/lib/music.server";

describe("splitTitle", () => {
  it("separates artist and song and drops the video tag", () => {
    expect(splitTitle("Cris MJ - SI NO ES CONTIGO (Video Oficial)", "Cris MJ")).toEqual({ artist: "Cris MJ", title: "SI NO ES CONTIGO" });
  });
  it("uses the channel as the artist when the title has no dash", () => {
    expect(splitTitle("Si No Es Contigo", "Cris MJ - Topic")).toEqual({ artist: "Cris MJ", title: "Si No Es Contigo" });
  });
});

describe("parseLrc", () => {
  it("reads timed lines in seconds and skips empty ones", () => {
    expect(parseLrc("[00:12.50] Si no es contigo, amor\n[00:15.00]\n[01:02.00] Yo no quiero a nadie más")).toEqual([
      { at: 12.5, text: "Si no es contigo, amor" },
      { at: 62, text: "Yo no quiero a nadie más" },
    ]);
  });
});

describe("isAllowedReturn", () => {
  it("accepts only the app's own addresses", async () => {
    const { isAllowedReturn } = await import("@/lib/youtube-account.server");
    expect(isAllowedReturn("p036f5f20fcfc4903877cbde6d0deedea://youtube-connected")).toBe(true);
    expect(isAllowedReturn("https://id-preview--036f5f20-fcfc-4903-877c-bde6d0deedea.lovable.app/youtube-connected")).toBe(true);
    expect(isAllowedReturn("https://evil.example.com/steal")).toBe(false);
    expect(isAllowedReturn("https://lovable.app.evil.com/")).toBe(false);
  });
});

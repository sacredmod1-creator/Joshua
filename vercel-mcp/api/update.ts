import type { VercelRequest, VercelResponse } from "@vercel/node";
import { CONFIG } from "../lib/config.js";
import { applyCorsHeaders } from "../lib/store.js";

export default function handler(req: VercelRequest, res: VercelResponse): void {
  applyCorsHeaders(req, res, "GET, OPTIONS");
  if (req.method === "OPTIONS") {
    res.status(204).end();
    return;
  }
  if (req.method !== "GET") {
    res.status(405).json({ ok: false, error: "Method not allowed. Use GET." });
    return;
  }

  const currentCodeRaw = Array.isArray(req.query.currentVersionCode)
    ? req.query.currentVersionCode[0]
    : req.query.currentVersionCode;
  const currentCode = Number.parseInt(String(currentCodeRaw ?? "0"), 10);
  const validCurrent = Number.isFinite(currentCode) && currentCode > 0 ? currentCode : 0;

  const { app, server } = CONFIG;
  const updateAvailable = validCurrent > 0 ? app.latestVersionCode > validCurrent : false;
  const forceUpdate =
    validCurrent > 0 &&
    ((app.forceUpdate && app.latestVersionCode > validCurrent) ||
      validCurrent < app.minSupportedVersionCode);

  res.status(200).json({
    ok: true,
    appName: app.name,
    latestVersionCode: app.latestVersionCode,
    latestVersionName: app.latestVersionName,
    minSupportedVersionCode: app.minSupportedVersionCode,
    mandatory: app.forceUpdate,
    releaseNotes: app.releaseNotes,
    downloadUrl: app.downloadUrl,
    publishedAt: app.releaseDate,
    currentVersionCode: validCurrent || null,
    updateAvailable,
    forceUpdate,
    server: server.domain,
  });
}

import type { VercelRequest, VercelResponse } from "@vercel/node";
import { CONFIG } from "../lib/config.js";
import { applyCorsHeaders, isAuthRequired, isPersistentStoreConfigured } from "../lib/store.js";
import { MCP_TOOLS } from "../lib/mcp-tools.js";

export default function handler(req: VercelRequest, res: VercelResponse): void {
  applyCorsHeaders(req, res, "GET, OPTIONS");
  if (req.method === "OPTIONS") {
    res.status(204).end();
    return;
  }

  res.status(200).json({
    ok: true,
    service: CONFIG.server.service,
    name: CONFIG.server.name,
    version: CONFIG.server.version,
    domain: CONFIG.server.domain,
    endpoints: CONFIG.server.endpoints,
    latestAppVersion: CONFIG.app.latestVersionName,
    latestAppVersionCode: CONFIG.app.latestVersionCode,
    protocol: "MCP JSON-RPC 2.0 (Streamable HTTP)",
    toolCount: MCP_TOOLS.length,
    authRequired: isAuthRequired(),
    persistentStore: isPersistentStoreConfigured(),
    configSource: "config.json",
    timestampMs: Date.now(),
  });
}

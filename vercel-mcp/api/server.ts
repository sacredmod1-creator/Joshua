import type { VercelRequest, VercelResponse } from "@vercel/node";
import { handleHealth } from "../lib/handlers/health.js";
import { handleIndex } from "../lib/handlers/index.js";
import { handleMcp } from "../lib/handlers/mcp.js";
import { handleTunnel } from "../lib/handlers/tunnel.js";
import { handleUpdate } from "../lib/handlers/update.js";

function resolveRoute(req: VercelRequest): string {
  const queryRoute = Array.isArray(req.query.__route) ? req.query.__route[0] : req.query.__route;
  if (typeof queryRoute === "string" && queryRoute.trim()) {
    return queryRoute.trim().toLowerCase();
  }
  const rawUrl = req.url ?? "/";
  const pathname = rawUrl.split("?")[0].replace(/\/+$/, "") || "/";
  switch (pathname) {
    case "/api/mcp":
    case "/mcp":
      return "mcp";
    case "/api/tunnel":
    case "/tunnel":
      return "tunnel";
    case "/api/health":
    case "/health":
      return "health";
    case "/api/update":
    case "/update":
      return "update";
    case "/":
    case "/api":
    case "/api/index":
      return "index";
    default:
      return "not_found";
  }
}

/**
 * Single Vercel serverless entry point so /api/tunnel and /api/mcp share the
 * same warm Node.js memory space even when Redis is not configured.
 */
export default async function handler(req: VercelRequest, res: VercelResponse): Promise<void> {
  const route = resolveRoute(req);
  switch (route) {
    case "mcp":
      await handleMcp(req, res);
      return;
    case "tunnel":
      await handleTunnel(req, res);
      return;
    case "health":
      handleHealth(req, res);
      return;
    case "update":
      handleUpdate(req, res);
      return;
    case "index":
      handleIndex(req, res);
      return;
    default:
      res.status(404).json({ ok: false, error: "Endpoint not found." });
  }
}

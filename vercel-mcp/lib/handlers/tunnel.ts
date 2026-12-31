import type { VercelRequest, VercelResponse } from "@vercel/node";
import {
  applyCorsHeaders,
  CommandResult,
  getSessionIdFromRequest,
  getStorageMode,
  isRecord,
  loadSession,
  readBodyObject,
  sanitizeProjectSnapshot,
  saveSession,
  verifyRequestAuth,
} from "../store.js";
import { buildTunnelStatusSummary } from "../mcp-tools.js";

export async function handleTunnel(req: VercelRequest, res: VercelResponse): Promise<void> {
  applyCorsHeaders(req, res, "GET, POST, OPTIONS");
  if (req.method === "OPTIONS") {
    res.status(204).end();
    return;
  }

  const auth = verifyRequestAuth(req);
  if (!auth.ok) {
    res.status(401).json({ ok: false, error: auth.error });
    return;
  }

  if (req.method === "GET") {
    const sessionId = getSessionIdFromRequest(req);
    if (!sessionId) {
      res.status(400).json({ ok: false, error: "Invalid session ID. Use 3-64 letters, digits, '-' or '_'." });
      return;
    }
    const session = await loadSession(sessionId);
    res.status(200).json({ ok: true, ...buildTunnelStatusSummary(session) });
    return;
  }

  if (req.method !== "POST") {
    res.status(405).json({ ok: false, error: "Method not allowed. Use GET or POST." });
    return;
  }

  const body = readBodyObject(req);
  const sessionId = getSessionIdFromRequest(req, body.sessionId ?? body.session);
  if (!sessionId) {
    res.status(400).json({ ok: false, error: "Invalid session ID. Use 3-64 letters, digits, '-' or '_'." });
    return;
  }

  const action = typeof body.action === "string" ? body.action.trim() : "poll";

  try {
    const session = await loadSession(sessionId);
    session.lastHeartbeatMs = Date.now();
    if (typeof body.clientLabel === "string" && body.clientLabel.trim()) {
      session.clientLabel = body.clientLabel.trim().slice(0, 48);
    }

    switch (action) {
      case "push_state": {
        const snapshot = sanitizeProjectSnapshot(body.project);
        if (!snapshot) {
          res.status(400).json({ ok: false, error: "Missing or invalid project snapshot object." });
          return;
        }
        session.project = snapshot;
        await saveSession(session);
        res.status(200).json({
          ok: true,
          action: "push_state",
          sessionId,
          deviceOnline: true,
          hasProjectSnapshot: true,
          projectTitle: snapshot.title,
          layerCount: snapshot.layers.length,
          pendingCommands: session.queue.length,
          storageMode: getStorageMode(),
          syncedAtMs: snapshot.updatedAtMs,
        });
        return;
      }

      case "poll": {
        const commands = session.queue.splice(0, 20);
        if (body.project) {
          const snapshot = sanitizeProjectSnapshot(body.project);
          if (snapshot) session.project = snapshot;
        }
        await saveSession(session);
        res.status(200).json({
          ok: true,
          action: "poll",
          sessionId,
          deviceOnline: true,
          hasProjectSnapshot: session.project !== null,
          commands,
          remainingQueue: session.queue.length,
          storageMode: getStorageMode(),
          serverTimeMs: Date.now(),
        });
        return;
      }

      case "ack": {
        const rawResults = Array.isArray(body.results) ? body.results : [];
        const accepted: CommandResult[] = [];
        for (const item of rawResults.slice(0, 20)) {
          if (!isRecord(item)) continue;
          const id = typeof item.id === "string" ? item.id.slice(0, 64) : "";
          if (!id) continue;
          accepted.push({
            id,
            tool: typeof item.tool === "string" ? item.tool.slice(0, 64) : "unknown",
            ok: Boolean(item.ok),
            message: typeof item.message === "string" ? item.message.slice(0, 240) : "",
            finishedAtMs: Date.now(),
          });
        }
        session.results.push(...accepted);
        await saveSession(session);
        res.status(200).json({ ok: true, action: "ack", acknowledged: accepted.length });
        return;
      }

      default:
        res.status(400).json({ ok: false, error: `Unsupported action: ${action}` });
    }
  } catch (err) {
    const message = err instanceof Error ? err.message : "Tunnel operation failed.";
    res.status(400).json({ ok: false, error: message });
  }
}

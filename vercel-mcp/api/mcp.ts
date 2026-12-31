import type { VercelRequest, VercelResponse } from "@vercel/node";
import { CONFIG } from "../lib/config.js";
import {
  applyCorsHeaders,
  getSessionIdFromRequest,
  isRecord,
  loadSession,
  readBodyObject,
  verifyRequestAuth,
} from "../lib/store.js";
import { executeMcpTool, MCP_TOOLS } from "../lib/mcp-tools.js";

interface JsonRpcRequest {
  jsonrpc?: string;
  id?: string | number | null;
  method?: string;
  params?: Record<string, unknown>;
}

function rpcResult(id: string | number | null, result: unknown) {
  return { jsonrpc: "2.0", id, result };
}

function rpcError(id: string | number | null, code: number, message: string) {
  return { jsonrpc: "2.0", id, error: { code, message } };
}

export default async function handler(req: VercelRequest, res: VercelResponse): Promise<void> {
  applyCorsHeaders(req, res, "GET, POST, OPTIONS");
  if (req.method === "OPTIONS") {
    res.status(204).end();
    return;
  }

  if (req.method === "GET") {
    res.status(200).json({
      name: CONFIG.server.service,
      version: CONFIG.server.version,
      transport: "streamable-http",
      endpoint: `https://${CONFIG.server.domain}${CONFIG.server.endpoints.mcp}`,
      instructions: "Send MCP JSON-RPC 2.0 requests via HTTP POST to this endpoint.",
      tools: MCP_TOOLS.map((t) => t.name),
    });
    return;
  }

  if (req.method !== "POST") {
    res.status(405).json(rpcError(null, -32600, "Method not allowed. Use POST for MCP JSON-RPC."));
    return;
  }

  const auth = verifyRequestAuth(req);
  if (!auth.ok) {
    res.status(401).json(rpcError(null, -32001, auth.error ?? "Unauthorized"));
    return;
  }

  const body = readBodyObject(req) as JsonRpcRequest;
  const id = body.id !== undefined ? body.id : null;
  const method = typeof body.method === "string" ? body.method : "";
  const params = isRecord(body.params) ? body.params : {};
  const sessionId = getSessionIdFromRequest(req, params.sessionId);

  if (!sessionId) {
    res.status(400).json(rpcError(id, -32602, "Invalid session ID."));
    return;
  }

  // Notifications have no id and expect HTTP 202 with no body per MCP spec
  if (method.startsWith("notifications/")) {
    res.status(202).end();
    return;
  }

  switch (method) {
    case "initialize": {
      const requestedVersion =
        typeof params.protocolVersion === "string" ? params.protocolVersion : "2025-03-26";
      res.setHeader("Mcp-Session-Id", sessionId);
      res.status(200).json(
        rpcResult(id, {
          protocolVersion: requestedVersion,
          capabilities: {
            tools: { listChanged: false },
            resources: { subscribe: false, listChanged: false },
          },
          serverInfo: {
            name: CONFIG.server.name,
            version: CONFIG.server.version,
          },
          instructions:
            `Use these tools to inspect and animate the active ${CONFIG.app.name} project on a connected Android device via ${CONFIG.server.domain}.`,
        })
      );
      return;
    }

    case "ping": {
      res.status(200).json(rpcResult(id, {}));
      return;
    }

    case "tools/list": {
      res.status(200).json(rpcResult(id, { tools: MCP_TOOLS }));
      return;
    }

    case "tools/call": {
      const toolName = typeof params.name === "string" ? params.name : "";
      if (!toolName) {
        res.status(400).json(rpcError(id, -32602, "Missing tool name in params.name."));
        return;
      }
      const toolArgs = isRecord(params.arguments) ? params.arguments : {};
      const outcome = await executeMcpTool(sessionId, toolName, toolArgs);
      res.status(200).json(rpcResult(id, outcome));
      return;
    }

    case "resources/list": {
      res.status(200).json(
        rpcResult(id, {
          resources: [
            {
              uri: "emomotion://project/active",
              name: "Active EmoMotion Project",
              description: "Latest project snapshot synced from the connected Android app.",
              mimeType: "application/json",
            },
          ],
        })
      );
      return;
    }

    case "resources/read": {
      const uri = typeof params.uri === "string" ? params.uri : "";
      if (uri !== "emomotion://project/active") {
        res.status(404).json(rpcError(id, -32002, `Resource not found: ${uri}`));
        return;
      }
      const session = await loadSession(sessionId);
      res.status(200).json(
        rpcResult(id, {
          contents: [
            {
              uri,
              mimeType: "application/json",
              text: JSON.stringify(session.project ?? { connected: false }, null, 2),
            },
          ],
        })
      );
      return;
    }

    default:
      res.status(400).json(rpcError(id, -32601, `Method not found: ${method}`));
  }
}

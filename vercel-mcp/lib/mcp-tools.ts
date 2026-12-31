import { CONFIG } from "./config.js";
import { enqueueCommand, getStorageMode, loadSession, TunnelSessionState } from "./store.js";

export interface McpToolDef {
  name: string;
  description: string;
  inputSchema: {
    type: "object";
    properties: Record<string, unknown>;
    required?: string[];
  };
}

export const MCP_TOOLS: McpToolDef[] = [
  {
    name: "get_tunnel_status",
    description: "Check whether the EmoMotion Android app is connected to this MCP tunnel session and inspect queue depth.",
    inputSchema: {
      type: "object",
      properties: {},
    },
  },
  {
    name: "check_app_update",
    description: "Fetch the latest EmoMotion release manifest served by emomotion-rho.vercel.app/api/update.",
    inputSchema: {
      type: "object",
      properties: {
        currentVersionCode: { type: "number", description: "Optional currently installed Android versionCode." },
      },
    },
  },
  {
    name: "get_project_state",
    description: "Get the active EmoMotion project snapshot synced from the Android device.",
    inputSchema: {
      type: "object",
      properties: {},
    },
  },
  {
    name: "list_layers",
    description: "List all layers currently in the active EmoMotion project.",
    inputSchema: {
      type: "object",
      properties: {},
    },
  },
  {
    name: "add_shape_layer",
    description: "Add a normalized shape layer to the active EmoMotion project on the connected device.",
    inputSchema: {
      type: "object",
      properties: {
        shape: { type: "string", description: "Shape name such as Circle, Rectangle, Rounded Rectangle, Star, Triangle, Heart, Hexagon." },
        name: { type: "string", description: "Optional custom layer name." },
        colorHex: { type: "string", description: "Hex color like #00F2A9." },
        x: { type: "number", description: "Normalized X position (0.0 to 1.0)." },
        y: { type: "number", description: "Normalized Y position (0.0 to 1.0)." },
        scaleX: { type: "number", description: "Normalized width scale (0.02 to 4.0)." },
        scaleY: { type: "number", description: "Normalized height scale (0.02 to 4.0)." },
      },
      required: ["shape"],
    },
  },
  {
    name: "add_text_layer",
    description: "Add a text layer to the active EmoMotion project on the connected device.",
    inputSchema: {
      type: "object",
      properties: {
        text: { type: "string", description: "Text content to display." },
        name: { type: "string", description: "Optional custom layer name." },
        colorHex: { type: "string", description: "Hex text color like #FFFFFF." },
        textSize: { type: "number", description: "Text size in editor units (12 to 160)." },
        x: { type: "number", description: "Normalized X position (0.0 to 1.0)." },
        y: { type: "number", description: "Normalized Y position (0.0 to 1.0)." },
      },
      required: ["text"],
    },
  },
  {
    name: "update_layer_transform",
    description: "Update position, scale, rotation, opacity, or color on a layer by ID.",
    inputSchema: {
      type: "object",
      properties: {
        layerId: { type: "string", description: "Target layer ID from list_layers." },
        x: { type: "number" },
        y: { type: "number" },
        scaleX: { type: "number" },
        scaleY: { type: "number" },
        rotation: { type: "number", description: "Degrees." },
        opacity: { type: "number", description: "0.0 to 1.0." },
        colorHex: { type: "string" },
      },
      required: ["layerId"],
    },
  },
  {
    name: "add_keyframe",
    description: "Add or update a transform keyframe on a layer at a specific timestamp.",
    inputSchema: {
      type: "object",
      properties: {
        layerId: { type: "string" },
        timeSec: { type: "number", description: "Timestamp in seconds." },
        x: { type: "number" },
        y: { type: "number" },
        scaleX: { type: "number" },
        scaleY: { type: "number" },
        rotation: { type: "number" },
        easing: {
          type: "string",
          enum: ["Linear", "EaseIn", "EaseOut", "EaseInOut", "Bounce", "Elastic", "Step"],
        },
      },
      required: ["layerId", "timeSec"],
    },
  },
  {
    name: "add_effect",
    description: "Attach a bundled EmoMotion effect (e.g. glow, rgbsplit, scanlines, pixelate, vignette, invert, blink) to a layer.",
    inputSchema: {
      type: "object",
      properties: {
        layerId: { type: "string" },
        effectType: { type: "string", description: "Effect type key or display name." },
        strength: { type: "number", description: "Effect strength (0.0 to 2.0)." },
      },
      required: ["layerId", "effectType"],
    },
  },
  {
    name: "delete_layer",
    description: "Delete a layer from the active project by layerId.",
    inputSchema: {
      type: "object",
      properties: {
        layerId: { type: "string" },
      },
      required: ["layerId"],
    },
  },
  {
    name: "set_playhead",
    description: "Move the editor playhead to a specific time in seconds.",
    inputSchema: {
      type: "object",
      properties: {
        seconds: { type: "number" },
      },
      required: ["seconds"],
    },
  },
  {
    name: "set_playback",
    description: "Play or pause the EmoMotion timeline on the connected Android device.",
    inputSchema: {
      type: "object",
      properties: {
        playing: { type: "boolean" },
      },
      required: ["playing"],
    },
  },
  {
    name: "toggle_marker",
    description: "Add or remove a timeline beat marker at the specified time in seconds.",
    inputSchema: {
      type: "object",
      properties: {
        seconds: { type: "number" },
      },
      required: ["seconds"],
    },
  },
];

const HEX_COLOR_RE = /^#?[0-9a-fA-F]{6}([0-9a-fA-F]{2})?$/;

function cleanString(value: unknown, maxLen = 120): string | undefined {
  if (typeof value !== "string") return undefined;
  const trimmed = value.trim();
  return trimmed ? trimmed.slice(0, maxLen) : undefined;
}

function cleanNumber(value: unknown, min: number, max: number): number | undefined {
  if (typeof value !== "number" || !Number.isFinite(value)) return undefined;
  return Math.min(max, Math.max(min, value));
}

function cleanHex(value: unknown): string | undefined {
  if (typeof value !== "string") return undefined;
  const trimmed = value.trim();
  return HEX_COLOR_RE.test(trimmed) ? (trimmed.startsWith("#") ? trimmed : `#${trimmed}`) : undefined;
}

function jsonText(payload: unknown): { content: Array<{ type: "text"; text: string }>; isError?: boolean } {
  return {
    content: [{ type: "text", text: JSON.stringify(payload, null, 2) }],
  };
}

function errorResult(message: string): { content: Array<{ type: "text"; text: string }>; isError: true } {
  return {
    content: [{ type: "text", text: message }],
    isError: true,
  };
}

export function buildTunnelStatusSummary(session: TunnelSessionState) {
  const now = Date.now();
  const ageMs = session.lastHeartbeatMs > 0 ? now - session.lastHeartbeatMs : null;
  const projectAgeMs = session.project?.updatedAtMs ? now - session.project.updatedAtMs : null;
  // 60s window prevents false offline flips when users briefly switch to an AI app on Android
  const online = ageMs !== null && ageMs < 60_000;
  const storageMode = getStorageMode();
  return {
    sessionId: session.sessionId,
    deviceOnline: online,
    lastHeartbeatAgeSec: ageMs === null ? null : Math.round(ageMs / 1000),
    clientLabel: session.clientLabel,
    hasProjectSnapshot: session.project !== null,
    activeProjectTitle: session.project?.title ?? null,
    activeLayerCount: session.project?.layers.length ?? 0,
    lastProjectSyncAgeSec: projectAgeMs === null ? null : Math.round(projectAgeMs / 1000),
    pendingCommands: session.queue.length,
    storageMode,
    warning: storageMode === "shared-memory" && !online
      ? "Running in single-instance shared memory (no Redis configured). If Vercel cold-started or scaled across instances, reconnect EmoMotion and tap Sync Project."
      : null,
    recentResults: session.results.slice(-10),
  };
}

export async function executeMcpTool(
  sessionId: string,
  name: string,
  rawArgs: Record<string, unknown>
): Promise<{ content: Array<{ type: "text"; text: string }>; isError?: boolean }> {
  switch (name) {
    case "get_tunnel_status": {
      const session = await loadSession(sessionId);
      return jsonText(buildTunnelStatusSummary(session));
    }

    case "check_app_update": {
      const currentCode = cleanNumber(rawArgs.currentVersionCode, 1, 999999) ?? 0;
      return jsonText({
        appName: CONFIG.app.name,
        latestVersionCode: CONFIG.app.latestVersionCode,
        latestVersionName: CONFIG.app.latestVersionName,
        currentVersionCode: currentCode || null,
        updateAvailable: currentCode > 0 && CONFIG.app.latestVersionCode > currentCode,
        forceUpdate: currentCode > 0 && (
          (CONFIG.app.forceUpdate && CONFIG.app.latestVersionCode > currentCode) ||
          currentCode < CONFIG.app.minSupportedVersionCode
        ),
        releaseNotes: CONFIG.app.releaseNotes,
        downloadUrl: CONFIG.app.downloadUrl,
        updateEndpoint: `https://${CONFIG.server.domain}${CONFIG.server.endpoints.update}`,
      });
    }

    case "get_project_state": {
      const session = await loadSession(sessionId);
      if (!session.project) {
        return jsonText({
          sessionId,
          connected: false,
          message: "No project snapshot synced yet. Open EmoMotion on Android, connect the MCP tunnel, and tap Sync Project.",
        });
      }
      return jsonText(session.project);
    }

    case "list_layers": {
      const session = await loadSession(sessionId);
      if (!session.project) {
        return jsonText({ sessionId, layers: [], message: "No project synced yet." });
      }
      return jsonText({
        projectTitle: session.project.title,
        layerCount: session.project.layers.length,
        layers: session.project.layers,
      });
    }

    case "add_shape_layer": {
      const shape = cleanString(rawArgs.shape, 48);
      if (!shape) return errorResult("Missing required string parameter: shape");
      const args: Record<string, unknown> = { shape };
      const layerName = cleanString(rawArgs.name, 64);
      const colorHex = cleanHex(rawArgs.colorHex);
      if (layerName) args.name = layerName;
      if (colorHex) args.colorHex = colorHex;
      for (const [key, min, max] of [
        ["x", 0, 1],
        ["y", 0, 1],
        ["scaleX", 0.02, 4],
        ["scaleY", 0.02, 4],
      ] as const) {
        const n = cleanNumber(rawArgs[key], min, max);
        if (n !== undefined) args[key] = n;
      }
      const cmd = await enqueueCommand(sessionId, name, args);
      return jsonText({ queued: true, commandId: cmd.id, tool: name, args });
    }

    case "add_text_layer": {
      const text = cleanString(rawArgs.text, 240);
      if (!text) return errorResult("Missing required string parameter: text");
      const args: Record<string, unknown> = { text };
      const layerName = cleanString(rawArgs.name, 64);
      const colorHex = cleanHex(rawArgs.colorHex);
      if (layerName) args.name = layerName;
      if (colorHex) args.colorHex = colorHex;
      const textSize = cleanNumber(rawArgs.textSize, 12, 160);
      const x = cleanNumber(rawArgs.x, 0, 1);
      const y = cleanNumber(rawArgs.y, 0, 1);
      if (textSize !== undefined) args.textSize = textSize;
      if (x !== undefined) args.x = x;
      if (y !== undefined) args.y = y;
      const cmd = await enqueueCommand(sessionId, name, args);
      return jsonText({ queued: true, commandId: cmd.id, tool: name, args });
    }

    case "update_layer_transform": {
      const layerId = cleanString(rawArgs.layerId, 64);
      if (!layerId) return errorResult("Missing required string parameter: layerId");
      const args: Record<string, unknown> = { layerId };
      for (const [key, min, max] of [
        ["x", -1, 2],
        ["y", -1, 2],
        ["scaleX", 0.02, 4],
        ["scaleY", 0.02, 4],
        ["rotation", -3600, 3600],
        ["opacity", 0, 1],
      ] as const) {
        const n = cleanNumber(rawArgs[key], min, max);
        if (n !== undefined) args[key] = n;
      }
      const colorHex = cleanHex(rawArgs.colorHex);
      if (colorHex) args.colorHex = colorHex;
      const cmd = await enqueueCommand(sessionId, name, args);
      return jsonText({ queued: true, commandId: cmd.id, tool: name, args });
    }

    case "add_keyframe": {
      const layerId = cleanString(rawArgs.layerId, 64);
      const timeSec = cleanNumber(rawArgs.timeSec, 0, 120);
      if (!layerId || timeSec === undefined) {
        return errorResult("Missing required parameters: layerId, timeSec");
      }
      const args: Record<string, unknown> = { layerId, timeSec };
      for (const [key, min, max] of [
        ["x", -1, 2],
        ["y", -1, 2],
        ["scaleX", 0.02, 4],
        ["scaleY", 0.02, 4],
        ["rotation", -3600, 3600],
      ] as const) {
        const n = cleanNumber(rawArgs[key], min, max);
        if (n !== undefined) args[key] = n;
      }
      const allowedEasings = new Set(["Linear", "EaseIn", "EaseOut", "EaseInOut", "Bounce", "Elastic", "Step"]);
      if (typeof rawArgs.easing === "string" && allowedEasings.has(rawArgs.easing)) {
        args.easing = rawArgs.easing;
      }
      const cmd = await enqueueCommand(sessionId, name, args);
      return jsonText({ queued: true, commandId: cmd.id, tool: name, args });
    }

    case "add_effect": {
      const layerId = cleanString(rawArgs.layerId, 64);
      const effectType = cleanString(rawArgs.effectType, 64);
      if (!layerId || !effectType) {
        return errorResult("Missing required parameters: layerId, effectType");
      }
      const args: Record<string, unknown> = { layerId, effectType };
      const strength = cleanNumber(rawArgs.strength, 0, 2);
      if (strength !== undefined) args.strength = strength;
      const cmd = await enqueueCommand(sessionId, name, args);
      return jsonText({ queued: true, commandId: cmd.id, tool: name, args });
    }

    case "delete_layer": {
      const layerId = cleanString(rawArgs.layerId, 64);
      if (!layerId) return errorResult("Missing required string parameter: layerId");
      const cmd = await enqueueCommand(sessionId, name, { layerId });
      return jsonText({ queued: true, commandId: cmd.id, tool: name, args: { layerId } });
    }

    case "set_playhead": {
      const seconds = cleanNumber(rawArgs.seconds, 0, 120);
      if (seconds === undefined) return errorResult("Missing required numeric parameter: seconds");
      const cmd = await enqueueCommand(sessionId, name, { seconds });
      return jsonText({ queued: true, commandId: cmd.id, tool: name, args: { seconds } });
    }

    case "set_playback": {
      if (typeof rawArgs.playing !== "boolean") {
        return errorResult("Missing required boolean parameter: playing");
      }
      const cmd = await enqueueCommand(sessionId, name, { playing: rawArgs.playing });
      return jsonText({ queued: true, commandId: cmd.id, tool: name, args: { playing: rawArgs.playing } });
    }

    case "toggle_marker": {
      const seconds = cleanNumber(rawArgs.seconds, 0, 120);
      if (seconds === undefined) return errorResult("Missing required numeric parameter: seconds");
      const cmd = await enqueueCommand(sessionId, name, { seconds });
      return jsonText({ queued: true, commandId: cmd.id, tool: name, args: { seconds } });
    }

    default:
      return errorResult(`Unknown MCP tool: ${name}`);
  }
}

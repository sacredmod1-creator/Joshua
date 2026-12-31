import crypto from "node:crypto";
import type { VercelRequest, VercelResponse } from "@vercel/node";
import { CONFIG } from "./config.js";

export interface TunnelCommand {
  id: string;
  tool: string;
  args: Record<string, unknown>;
  createdAtMs: number;
}

export interface CommandResult {
  id: string;
  tool: string;
  ok: boolean;
  message: string;
  finishedAtMs: number;
}

export interface ProjectSnapshot {
  id: string;
  title: string;
  width: number;
  height: number;
  fps: number;
  durationSec: number;
  playheadSec: number;
  playing: boolean;
  selectedLayerId: string | null;
  layers: Array<Record<string, unknown>>;
  markers: number[];
  updatedAtMs: number;
}

export interface TunnelSessionState {
  sessionId: string;
  lastHeartbeatMs: number;
  clientLabel: string;
  project: ProjectSnapshot | null;
  queue: TunnelCommand[];
  results: CommandResult[];
}

const MAX_QUEUE_SIZE = CONFIG.tunnel.maxQueueSize;
const MAX_RESULTS_SIZE = CONFIG.tunnel.maxResultsSize;
const MAX_PROJECT_BYTES = CONFIG.tunnel.maxProjectBytes;
const SESSION_TTL_SECONDS = CONFIG.tunnel.sessionTtlSeconds;

const SESSION_ID_RE = /^[A-Za-z0-9_-]{3,64}$/;

const globalStore = globalThis as unknown as {
  __emoMotionSessions?: Map<string, TunnelSessionState>;
};

function memorySessions(): Map<string, TunnelSessionState> {
  if (!globalStore.__emoMotionSessions) {
    globalStore.__emoMotionSessions = new Map<string, TunnelSessionState>();
  }
  return globalStore.__emoMotionSessions;
}

function emptySession(sessionId: string): TunnelSessionState {
  return {
    sessionId,
    lastHeartbeatMs: 0,
    clientLabel: "android",
    project: null,
    queue: [],
    results: [],
  };
}

export function normalizeSessionId(raw: unknown): string | null {
  if (raw === undefined || raw === null || raw === "") {
    return CONFIG.tunnel.defaultSessionId;
  }
  if (typeof raw !== "string") return null;
  const trimmed = raw.trim();
  if (!trimmed) return CONFIG.tunnel.defaultSessionId;
  return SESSION_ID_RE.test(trimmed) ? trimmed : null;
}

export function getSessionIdFromRequest(req: VercelRequest, bodySession?: unknown): string | null {
  const fromHeader = req.headers["x-emomotion-session"];
  const headerVal = Array.isArray(fromHeader) ? fromHeader[0] : fromHeader;
  const queryVal = Array.isArray(req.query.session) ? req.query.session[0] : req.query.session;
  return normalizeSessionId(bodySession ?? queryVal ?? headerVal ?? CONFIG.tunnel.defaultSessionId);
}

export function isAuthRequired(): boolean {
  return Boolean(process.env.EMOMOTION_TUNNEL_TOKEN && process.env.EMOMOTION_TUNNEL_TOKEN.trim().length > 0);
}

export function verifyRequestAuth(req: VercelRequest): { ok: boolean; error?: string } {
  const expected = process.env.EMOMOTION_TUNNEL_TOKEN?.trim();
  if (!expected) {
    return { ok: true };
  }

  const authHeader = req.headers.authorization;
  const customHeader = req.headers["x-tunnel-token"];
  let provided = "";

  if (typeof authHeader === "string" && authHeader.toLowerCase().startsWith("bearer ")) {
    provided = authHeader.slice(7).trim();
  } else if (typeof customHeader === "string") {
    provided = customHeader.trim();
  }

  if (!provided) {
    return { ok: false, error: "Missing Bearer token. Set Authorization: Bearer <EMOMOTION_TUNNEL_TOKEN>." };
  }

  const expectedBuf = Buffer.from(expected, "utf8");
  const providedBuf = Buffer.from(provided, "utf8");
  if (expectedBuf.length !== providedBuf.length || !crypto.timingSafeEqual(expectedBuf, providedBuf)) {
    return { ok: false, error: "Invalid tunnel token." };
  }

  return { ok: true };
}

export function applyCorsHeaders(req: VercelRequest, res: VercelResponse, methods: string): void {
  const origin = req.headers.origin;
  if (!isAuthRequired()) {
    res.setHeader("Access-Control-Allow-Origin", "*");
  } else if (typeof origin === "string" && isAllowedOrigin(origin)) {
    res.setHeader("Access-Control-Allow-Origin", origin);
    res.setHeader("Vary", "Origin");
  }
  res.setHeader("Access-Control-Allow-Methods", methods);
  res.setHeader(
    "Access-Control-Allow-Headers",
    "Content-Type, Authorization, X-Tunnel-Token, X-EmoMotion-Session, Mcp-Session-Id"
  );
}

function isAllowedOrigin(origin: string): boolean {
  try {
    const parsed = new URL(origin);
    return parsed.protocol === "https:" && (
      parsed.hostname === CONFIG.server.domain ||
      parsed.hostname.endsWith(".vercel.app")
    );
  } catch {
    return false;
  }
}

function redisConfig(): { url: string; token: string } | null {
  const url = (process.env.UPSTASH_REDIS_REST_URL ?? process.env.KV_REST_API_URL)?.trim();
  const token = (process.env.UPSTASH_REDIS_REST_TOKEN ?? process.env.KV_REST_API_TOKEN)?.trim();
  if (!url || !token) return null;
  return { url: url.replace(/\/+$/, ""), token };
}

function redisKey(sessionId: string): string {
  return `emomotion:tunnel:${sessionId}`;
}

export function isPersistentStoreConfigured(): boolean {
  return redisConfig() !== null;
}

export function getStorageMode(): "redis" | "shared-memory" {
  return redisConfig() ? "redis" : "shared-memory";
}

export async function loadSession(sessionId: string): Promise<TunnelSessionState> {
  const redis = redisConfig();
  if (redis) {
    try {
      const resp = await fetch(`${redis.url}/get/${encodeURIComponent(redisKey(sessionId))}`, {
        headers: { Authorization: `Bearer ${redis.token}` },
      });
      if (resp.ok) {
        const data = (await resp.json()) as { result?: string | null };
        if (typeof data.result === "string" && data.result.length > 0) {
          const parsed = JSON.parse(data.result) as TunnelSessionState;
          memorySessions().set(sessionId, parsed);
          return parsed;
        }
        return emptySession(sessionId);
      }
      console.error(`[store] Redis GET failed: HTTP ${resp.status}`);
    } catch (err) {
      console.error("[store] Redis GET error:", err instanceof Error ? err.message : String(err));
    }
  }
  return memorySessions().get(sessionId) ?? emptySession(sessionId);
}

export async function saveSession(state: TunnelSessionState): Promise<void> {
  const trimmed: TunnelSessionState = {
    ...state,
    queue: state.queue.slice(-MAX_QUEUE_SIZE),
    results: state.results.slice(-MAX_RESULTS_SIZE),
  };
  const serialized = JSON.stringify(trimmed);
  if (Buffer.byteLength(serialized, "utf8") > MAX_PROJECT_BYTES * 2) {
    throw new Error("Session payload exceeds maximum allowed size.");
  }

  memorySessions().set(state.sessionId, trimmed);

  const redis = redisConfig();
  if (redis) {
    try {
      const resp = await fetch(
        `${redis.url}/setex/${encodeURIComponent(redisKey(state.sessionId))}/${SESSION_TTL_SECONDS}`,
        {
          method: "POST",
          headers: {
            Authorization: `Bearer ${redis.token}`,
            "Content-Type": "text/plain",
          },
          body: serialized,
        }
      );
      if (!resp.ok) {
        console.error(`[store] Redis SETEX failed: HTTP ${resp.status}`);
      }
    } catch (err) {
      console.error("[store] Redis SETEX error:", err instanceof Error ? err.message : String(err));
    }
  }
}

export async function enqueueCommand(
  sessionId: string,
  tool: string,
  args: Record<string, unknown>
): Promise<TunnelCommand> {
  const session = await loadSession(sessionId);
  const cmd: TunnelCommand = {
    id: `cmd_${crypto.randomBytes(6).toString("hex")}`,
    tool,
    args,
    createdAtMs: Date.now(),
  };
  session.queue.push(cmd);
  await saveSession(session);
  return cmd;
}

export function sanitizeProjectSnapshot(raw: unknown): ProjectSnapshot | null {
  if (!raw || typeof raw !== "object" || Array.isArray(raw)) return null;
  const serialized = JSON.stringify(raw);
  if (Buffer.byteLength(serialized, "utf8") > MAX_PROJECT_BYTES) {
    throw new Error("Project snapshot is too large (max 512 KB).");
  }
  const obj = raw as Record<string, unknown>;
  const layers = Array.isArray(obj.layers)
    ? obj.layers.filter((l): l is Record<string, unknown> => Boolean(l && typeof l === "object")).slice(0, 120)
    : [];
  const markers = Array.isArray(obj.markers)
    ? obj.markers.filter((m): m is number => typeof m === "number" && Number.isFinite(m)).slice(0, 200)
    : [];

  return {
    id: typeof obj.id === "string" ? obj.id.slice(0, 64) : "unknown",
    title: typeof obj.title === "string" ? obj.title.slice(0, 120) : "Untitled Project",
    width: typeof obj.width === "number" && Number.isFinite(obj.width) ? Math.round(obj.width) : 1080,
    height: typeof obj.height === "number" && Number.isFinite(obj.height) ? Math.round(obj.height) : 1920,
    fps: typeof obj.fps === "number" && Number.isFinite(obj.fps) ? Math.round(obj.fps) : 30,
    durationSec: typeof obj.durationSec === "number" && Number.isFinite(obj.durationSec) ? obj.durationSec : 4,
    playheadSec: typeof obj.playheadSec === "number" && Number.isFinite(obj.playheadSec) ? obj.playheadSec : 0,
    playing: Boolean(obj.playing),
    selectedLayerId: typeof obj.selectedLayerId === "string" ? obj.selectedLayerId.slice(0, 64) : null,
    layers,
    markers,
    updatedAtMs: Date.now(),
  };
}

export function isRecord(value: unknown): value is Record<string, unknown> {
  return Boolean(value && typeof value === "object" && !Array.isArray(value));
}

export function readBodyObject(req: VercelRequest): Record<string, unknown> {
  if (typeof req.body === "string") {
    try {
      const parsed: unknown = JSON.parse(req.body);
      return isRecord(parsed) ? parsed : {};
    } catch {
      return {};
    }
  }
  return isRecord(req.body) ? req.body : {};
}

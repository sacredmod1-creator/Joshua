import fs from "node:fs";
import path from "node:path";

export interface EmoMotionServerConfig {
  server: {
    name: string;
    service: string;
    domain: string;
    version: string;
    endpoints: {
      mcp: string;
      tunnel: string;
      update: string;
      health: string;
    };
  };
  app: {
    name: string;
    facebookUrl: string;
    latestVersionCode: number;
    latestVersionName: string;
    minSupportedVersionCode: number;
    forceUpdate: boolean;
    downloadUrl: string;
    releaseDate: string;
    releaseNotes: string[];
  };
  tunnel: {
    defaultSessionId: string;
    maxQueueSize: number;
    maxResultsSize: number;
    maxProjectBytes: number;
    sessionTtlSeconds: number;
  };
}

const DEFAULT_CONFIG: EmoMotionServerConfig = {
  server: {
    name: "EmoMotion MCP Server",
    service: "emomotion-mcp-server",
    domain: "emomotion-rho.vercel.app",
    version: "1.0.0",
    endpoints: {
      mcp: "/api/mcp",
      tunnel: "/api/tunnel",
      update: "/api/update",
      health: "/api/health",
    },
  },
  app: {
    name: "EmoMotion",
    facebookUrl: "https://www.facebook.com/share/1CdhZpRXpw/",
    latestVersionCode: 20,
    latestVersionName: "1.1.6",
    minSupportedVersionCode: 1,
    forceUpdate: false,
    downloadUrl: "https://emomotion-rho.vercel.app/",
    releaseDate: "2026-12-30",
    releaseNotes: [],
  },
  tunnel: {
    defaultSessionId: "default",
    maxQueueSize: 60,
    maxResultsSize: 40,
    maxProjectBytes: 524288,
    sessionTtlSeconds: 86400,
  },
};

function safeHttpsUrl(raw: unknown, fallback: string): string {
  if (typeof raw !== "string") return fallback;
  const trimmed = raw.trim();
  if (!trimmed) return fallback;
  try {
    const parsed = new URL(trimmed);
    if (parsed.protocol === "https:") return parsed.toString();
  } catch {
    // keep fallback
  }
  return fallback;
}

function loadConfigFromDisk(): EmoMotionServerConfig {
  try {
    const configPath = path.resolve(process.cwd(), "config.json");
    const raw = JSON.parse(fs.readFileSync(configPath, "utf8")) as Partial<EmoMotionServerConfig>;
    const srv = raw.server ?? ({} as Partial<EmoMotionServerConfig["server"]>);
    const ep = srv.endpoints ?? ({} as Partial<EmoMotionServerConfig["server"]["endpoints"]>);
    const app = raw.app ?? ({} as Partial<EmoMotionServerConfig["app"]>);
    const tun = raw.tunnel ?? ({} as Partial<EmoMotionServerConfig["tunnel"]>);

    return {
      server: {
        name: srv.name || DEFAULT_CONFIG.server.name,
        service: srv.service || DEFAULT_CONFIG.server.service,
        domain: srv.domain || DEFAULT_CONFIG.server.domain,
        version: srv.version || DEFAULT_CONFIG.server.version,
        endpoints: {
          mcp: ep.mcp || DEFAULT_CONFIG.server.endpoints.mcp,
          tunnel: ep.tunnel || DEFAULT_CONFIG.server.endpoints.tunnel,
          update: ep.update || DEFAULT_CONFIG.server.endpoints.update,
          health: ep.health || DEFAULT_CONFIG.server.endpoints.health,
        },
      },
      app: {
        name: app.name || DEFAULT_CONFIG.app.name,
        facebookUrl: safeHttpsUrl(app.facebookUrl, DEFAULT_CONFIG.app.facebookUrl),
        latestVersionCode:
          typeof app.latestVersionCode === "number" && app.latestVersionCode > 0
            ? Math.round(app.latestVersionCode)
            : DEFAULT_CONFIG.app.latestVersionCode,
        latestVersionName: app.latestVersionName || DEFAULT_CONFIG.app.latestVersionName,
        minSupportedVersionCode:
          typeof app.minSupportedVersionCode === "number" && app.minSupportedVersionCode > 0
            ? Math.round(app.minSupportedVersionCode)
            : DEFAULT_CONFIG.app.minSupportedVersionCode,
        forceUpdate: Boolean(app.forceUpdate),
        downloadUrl: safeHttpsUrl(app.downloadUrl, DEFAULT_CONFIG.app.downloadUrl),
        releaseDate: app.releaseDate || DEFAULT_CONFIG.app.releaseDate,
        releaseNotes: Array.isArray(app.releaseNotes)
          ? app.releaseNotes.filter((n): n is string => typeof n === "string" && n.trim().length > 0).slice(0, 20)
          : DEFAULT_CONFIG.app.releaseNotes,
      },
      tunnel: {
        defaultSessionId: tun.defaultSessionId || DEFAULT_CONFIG.tunnel.defaultSessionId,
        maxQueueSize:
          typeof tun.maxQueueSize === "number" && tun.maxQueueSize > 0
            ? Math.round(tun.maxQueueSize)
            : DEFAULT_CONFIG.tunnel.maxQueueSize,
        maxResultsSize:
          typeof tun.maxResultsSize === "number" && tun.maxResultsSize > 0
            ? Math.round(tun.maxResultsSize)
            : DEFAULT_CONFIG.tunnel.maxResultsSize,
        maxProjectBytes:
          typeof tun.maxProjectBytes === "number" && tun.maxProjectBytes >= 16384
            ? Math.round(tun.maxProjectBytes)
            : DEFAULT_CONFIG.tunnel.maxProjectBytes,
        sessionTtlSeconds:
          typeof tun.sessionTtlSeconds === "number" && tun.sessionTtlSeconds >= 60
            ? Math.round(tun.sessionTtlSeconds)
            : DEFAULT_CONFIG.tunnel.sessionTtlSeconds,
      },
    };
  } catch {
    return DEFAULT_CONFIG;
  }
}

export const CONFIG: EmoMotionServerConfig = loadConfigFromDisk();

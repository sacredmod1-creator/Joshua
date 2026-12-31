import type { VercelRequest, VercelResponse } from "@vercel/node";
import { CONFIG } from "../lib/config.js";
import { isAuthRequired, isPersistentStoreConfigured } from "../lib/store.js";
import { MCP_TOOLS } from "../lib/mcp-tools.js";

function escapeHtml(value: string): string {
  return value
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

export default function handler(_req: VercelRequest, res: VercelResponse): void {
  const authLabel = isAuthRequired() ? "Token required" : "Open preview mode";
  const storeLabel = isPersistentStoreConfigured() ? "Upstash Redis" : "In-memory (ephemeral)";
  const serverName = escapeHtml(CONFIG.server.name);
  const appName = escapeHtml(CONFIG.app.name);
  const domain = escapeHtml(CONFIG.server.domain);
  const latestVer = escapeHtml(`${CONFIG.app.latestVersionName} (${CONFIG.app.latestVersionCode})`);
  const mcpPath = escapeHtml(CONFIG.server.endpoints.mcp);
  const tunnelPath = escapeHtml(CONFIG.server.endpoints.tunnel);
  const updatePath = escapeHtml(CONFIG.server.endpoints.update);
  const defaultSession = escapeHtml(CONFIG.tunnel.defaultSessionId);
  const fbUrl = escapeHtml(CONFIG.app.facebookUrl);

  const html = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>${serverName}</title>
  <style>
    :root { color-scheme: dark; }
    body {
      margin: 0;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
      background: #110f1a;
      color: #f4f1fa;
      display: flex;
      justify-content: center;
      padding: 40px 20px;
    }
    main {
      width: 100%;
      max-width: 720px;
      background: #1a1826;
      border: 1px solid #322d46;
      border-radius: 16px;
      padding: 28px;
    }
    .badge {
      display: inline-block;
      background: rgba(255, 107, 138, 0.16);
      color: #ff6b8a;
      border: 1px solid rgba(255, 107, 138, 0.45);
      padding: 4px 10px;
      border-radius: 999px;
      font-size: 12px;
      font-weight: 600;
    }
    h1 { margin: 12px 0 6px; font-size: 28px; }
    p { color: #9e96b4; line-height: 1.5; }
    a { color: #a78bfa; text-decoration: none; }
    .grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
      gap: 12px;
      margin: 20px 0;
    }
    .card {
      background: #12101c;
      border: 1px solid #322d46;
      border-radius: 10px;
      padding: 12px 14px;
    }
    .label { font-size: 11px; color: #9e96b4; text-transform: uppercase; letter-spacing: 0.06em; }
    .value { font-size: 14px; font-weight: 600; margin-top: 4px; color: #f4f1fa; }
    pre {
      background: #0d0b14;
      border: 1px solid #322d46;
      border-radius: 10px;
      padding: 14px;
      overflow-x: auto;
      font-size: 12px;
      color: #a78bfa;
    }
    ul { color: #dcd6ea; line-height: 1.7; padding-left: 18px; }
    code { color: #ff6b8a; }
  </style>
</head>
<body>
  <main>
    <span class="badge">LIVE · MCP JSON-RPC 2.0</span>
    <h1>${serverName}</h1>
    <p>Hosted tunnel relay &amp; update server for the <strong>${appName}</strong> Android motion editor · <a href="${fbUrl}" target="_blank" rel="noopener noreferrer">Facebook</a></p>
    <div class="grid">
      <div class="card"><div class="label">MCP Endpoint</div><div class="value">${mcpPath}</div></div>
      <div class="card"><div class="label">Device Tunnel</div><div class="value">${tunnelPath}</div></div>
      <div class="card"><div class="label">App Updates</div><div class="value">${updatePath}</div></div>
      <div class="card"><div class="label">Latest App</div><div class="value">v${latestVer}</div></div>
      <div class="card"><div class="label">Auth Mode</div><div class="value">${authLabel}</div></div>
      <div class="card"><div class="label">Session Store</div><div class="value">${storeLabel}</div></div>
    </div>
    <h3>Client configuration (mcp.json)</h3>
    <pre>{
  "mcpServers": {
    "emomotion": {
      "url": "https://${domain}${mcpPath}?session=${defaultSession}"
    }
  }
}</pre>
    <h3>Available Tools (${MCP_TOOLS.length})</h3>
    <ul>
      ${MCP_TOOLS.map((t) => `<li><code>${escapeHtml(t.name)}</code> — ${escapeHtml(t.description)}</li>`).join("\n      ")}
    </ul>
  </main>
</body>
</html>`;

  res.setHeader("Content-Type", "text/html; charset=utf-8");
  res.status(200).send(html);
}

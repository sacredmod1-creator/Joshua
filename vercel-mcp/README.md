# EmoMotion Vercel MCP Server

Deployable serverless **MCP (Model Context Protocol)** server, Android device tunnel relay, and app update server designed for **`https://emomotion-rho.vercel.app`**.

All non-secret configuration lives in **`config.json`** — no `.env` file is needed to deploy or publish app updates.

## Endpoints

| Route | Method | Purpose |
| :--- | :--- | :--- |
| `/` | `GET` | Status dashboard, latest version & `mcp.json` snippet |
| `/api/health` | `GET` | Health check & server capabilities |
| `/api/mcp` | `GET`, `POST` | MCP JSON-RPC 2.0 Streamable HTTP endpoint |
| `/api/tunnel` | `GET`, `POST` | Android app sync, command polling & acknowledgments |
| `/api/update` | `GET` | App update manifest read from `config.json` |

## Configure via `config.json`

Edit `vercel-mcp/config.json` to change:
- **App updates**: `app.latestVersionCode`, `app.latestVersionName`, `app.minSupportedVersionCode`, `app.forceUpdate`, `app.downloadUrl` (HTTPS only), `app.releaseDate`, and `app.releaseNotes`.
- **Server & links**: `server.name`, `server.domain`, `server.version`, `server.endpoints`, and `app.facebookUrl`.
- **Tunnel limits**: `tunnel.defaultSessionId`, `tunnel.maxQueueSize`, `tunnel.maxResultsSize`, `tunnel.maxProjectBytes`, and `tunnel.sessionTtlSeconds`.

## Deploy to `emomotion-rho.vercel.app`

```bash
cd vercel-mcp
npm install
npx vercel --prod
```

In **Vercel Dashboard → Project Settings → Domains**, bind `emomotion-rho.vercel.app` (or name the project `emomotion-rho`).

## Optional Private Secrets (Vercel Environment Variables)

Keep private secrets out of `config.json`. Only if you want to lock down the tunnel or persist sessions across cold starts, set these in **Vercel → Settings → Environment Variables**:
- `EMOMOTION_TUNNEL_TOKEN` — shared Bearer token for `/api/mcp` and `/api/tunnel`.
- `UPSTASH_REDIS_REST_URL` & `UPSTASH_REDIS_REST_TOKEN` — optional Upstash Redis database for persistent sessions.

## MCP Client Config (`mcp.json`)

```json
{
  "mcpServers": {
    "emomotion": {
      "url": "https://emomotion-rho.vercel.app/api/mcp?session=default"
    }
  }
}
```

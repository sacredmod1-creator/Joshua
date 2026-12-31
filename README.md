# EmoMotion (Android + Vercel MCP Server)

A native Android motion editor built with **Kotlin** and **Jetpack Compose (Material 3)** featuring animated layers, keyframes, easing curves, bundled visual effects, and a **Vercel-hosted MCP Server Tunnel** (`emomotion-rho.vercel.app`).

## Core Features

- **Home & Onboarding**: Official EmoMotion MCP Server quick-launch card (`emomotion-rho.vercel.app`), kinetic EmoMotion hero card, animated motion wave previews, 8-step guided tutorial flow, and on-demand sample project launcher (`First motion`).
- **Tutorials Library**: Interactive tutorial carousel and lesson cards opening the step-by-step modal walkthrough.
- **Projects & Templates**: Searchable local project library (`filesDir/projects/*.json`), Trash & Restore workflow with multi-select batch actions, template flagging, Create/Edit Project sheet, and JSON import/export via Android document picker and share sheet.
- **Motion Editor Workspace**:
  - Live interactive **Stage Viewport** (`Canvas`) evaluating layers, shapes, text, freehand drawing strokes, and Android Photo Picker images at the current playhead.
  - Direct touch drag to reposition layers and live preview overlays for Glow, RGB Split, Scanlines, Pixelate, Vignette, Invert, and Blink effects.
  - **7-slot Transport Bar** with Undo/Redo, marker navigation, 60 fps playback loop, layer actions menu, and loop toggle.
  - **Scrubbable Time Ruler** with tappable timecode badge to toggle beat markers and color-coded draggable layer tracks with keyframe diamond indicators.
  - **Inspector Panels**: Add Layer (24+ normalized shapes, Text, Null, Camera, Group, Photo Picker, Drawing), Move & Transform with keyframe diamond toggle and **interactive Bezier Curve Editor**, Color & Fill, Border & Shadow, Blending & Opacity, Edit Shape / Text, Speed, Freehand Drawing tools, and **Effect Browser** with 250+ bundled effects.
- **Vercel MCP Server Tunnel (`vercel-mcp/`)**:
  - Ready-to-deploy Vercel serverless MCP JSON-RPC 2.0 server designed for **`https://emomotion-rho.vercel.app`**.
  - Android app connects directly via `TunnelClient` to sync the active project, poll remote MCP tool commands (`add_shape_layer`, `add_text_layer`, `update_layer_transform`, `add_keyframe`, `add_effect`, `delete_layer`, `set_playhead`, `set_playback`, `toggle_marker`), and send execution acknowledgments back.
  - Optional shared Bearer token auth (`EMOMOTION_TUNNEL_TOKEN`) and optional Upstash Redis persistence for multi-region serverless cold starts.
  - See `vercel-mcp/README.md` for deployment steps.

## GitHub Actions Workflows (`.github/workflows/`)

- **`android-build.yml`**: Builds the EmoMotion debug APK on pushes/PRs and uploads it as an artifact.
- **`vercel-mcp.yml`**: Validates `vercel-mcp/config.json`, runs TypeScript typecheck, and deploys to `emomotion-rho.vercel.app` when `VERCEL_TOKEN`, `VERCEL_ORG_ID`, and `VERCEL_PROJECT_ID` secrets are set.
- **`release.yml`**: On `v*` tag push (or manual run), builds Debug & Release APKs with `SHA256SUMS.txt`, creates a GitHub Release, and deploys the updated Vercel MCP & update server.

## Notes

- **Video/GIF Export & Audio**: Native MP4/GIF hardware encoding and audio track mixing are not yet implemented; project sharing exports portable JSON.
- **Effect Shaders**: All 250+ effect JSON descriptors are bundled and editable with live preview approximations for key effects.

## License

MIT License — see `LICENSE`. Bundled font licenses are preserved in `app/src/main/assets/licenses/`.

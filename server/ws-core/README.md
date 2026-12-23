# Omega WS Core (no-VPS data plane)

Zero-dependency Node.js VLESS-over-WebSocket core designed for Render Web Services.
Render terminates public HTTPS/WSS on 443 and forwards WebSocket traffic to this service;
no raw TCP/REALITY listener and no Linux VPS are required.

## Endpoints

- `GET /health` -> `{ "status": "ok", "service": "omega-ws-core" }`
- `POST /api/mint` (Bearer `WS_ADMIN_TOKEN`) -> creates a stateless, expiring VLESS UUID and share URI.
- WebSocket upgrade on `/vless?ed=2048` -> VLESS proxy stream.

## Environment

- `CORE_MASTER` (required in production): HMAC secret for stateless UUID tags. If unset, an ephemeral master is generated and minted UUIDs die on restart.
- `WS_ADMIN_TOKEN` (required to mint): Bearer token for `/api/mint`.
- `WS_PUBLIC_HOST` (optional): default public host used in minted URIs.
- `PORT`: provided by Render.

## Client shape

`vless://<uuid>@<host>:443?encryption=none&security=tls&sni=<host>&fp=chrome&type=ws&host=<host>&path=%2Fvless%3Fed%3D2048#Omega%20WS`

## Honest limits

- This is VLESS + WS + TLS, not REALITY. REALITY still needs a raw TCP endpoint (VPS).
- Egress IP is Render datacenter egress and is not a static/residential guarantee.

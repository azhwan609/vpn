# Omega Xray-core Server (Linux VPS)

Production VLESS server for the Omega/Shiwa Android client. **A real Linux VPS is required** —
Render Web Services cannot terminate raw REALITY/TCP VPN traffic, so the Xray node must run here,
while the Go control-plane API (`server/backend`) runs on Render.

## Endpoints produced

| Endpoint | Transport | Security | Flow | Use |
|---|---|---|---|---|
| `:443` | TCP | REALITY (`www.google.com` dest) | `xtls-rprx-vision` | Primary, fastest, no domain/cert needed |
| `:8443` (optional) | WebSocket | TLS via Caddy | — | CDN-friendly fallback, needs a domain |

## 1. Generate secrets (never commit the outputs)

```bash
# REALITY keypair (x25519)
docker run --rm ghcr.io/xtls/xray-core x25519
# -> Private key: <PRIVATE>   Public key: <PUBLIC>  (client needs the PUBLIC key)

# Client UUID
docker run --rm ghcr.io/xtls/xray-core uuid

# Short ID (8-16 hex chars), e.g.:
openssl rand -hex 8
```

Keep the **private key on the server only**. The Android client needs: server IP/host, port `443`,
UUID, REALITY **public** key, short ID, SNI `www.google.com`, fingerprint `chrome`, flow `xtls-rprx-vision`.

## 2. Render the config and start

```bash
cd server/xray
sed -e 's/__UUID__/<YOUR_UUID>/' \
    -e 's/__REALITY_PRIVATE_KEY__/<YOUR_PRIVATE_KEY>/' \
    -e 's/__SHORT_ID__/<YOUR_SHORT_ID>/' \
    -e 's/__WS_HOST__/cdn.example.com/' \
    config.json.template > config.json

docker compose -f docker-compose.xray.yml up -d
# Optional WS+TLS endpoint as well:
docker compose -f docker-compose.xray.yml --profile ws up -d
```

Validate any config before shipping it:

```bash
docker run --rm -v "$PWD/config.json:/c.json" ghcr.io/xtls/xray-core run -test -config /c.json
```

## 3. REALITY dest (SNI) choice

`www.google.com` is the default dest/serverName: it is TLS 1.3 + H2 capable and reachable from most
networks. Good alternatives: `www.apple.com`, `www.amazon.com`, `www.cloudflare.com`.
The dest **must** be reachable from the VPS and support TLS 1.3; if handshakes get rejected
(`REALITY: processed invalid connection`), try another dest first — some networks/ISPs tamper
with specific high-profile domains. Whatever you choose, server `serverNames`, client `sni`,
and the dest host must all match.

## 4. Firewall (host)

```bash
ufw allow 22/tcp
ufw allow 443/tcp          # REALITY
ufw allow 8443/tcp         # only if the WS profile is enabled
ufw enable
```

Never expose: `5432` (Postgres), `6379` (Redis), `8080` (control-plane internal),
`10000` (WS inbound — compose-network only), `10808/10809` (client-local only).

## 5. Static / dedicated egress IP (honest note)

Your egress IP is whatever the VPS provider assigns. A **static/dedicated** IP is a provider
feature: buy/attach a dedicated or reserved IP from your VPS provider and verify it with
`curl https://api.ipify.org` from the VPS. This project does **not** provide residential IPs
and makes no claim of bypassing platform checks; the app only *verifies* that the observed
egress IP equals the expected static IP you configured (`expected_static_ip` on a node).

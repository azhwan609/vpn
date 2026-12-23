# OMEGA TITAN — Server Deployment & Architecture Guide

This directory contains production-ready templates for deploying your own **OMEGA TITAN** backend control plane, WireGuard server, OpenVPN server, and authenticated SOCKS5 proxy on a Linux VPS.

## 1. Honest Boundary: In-App vs. External Infrastructure
- **Runs directly in the Android app**:
  - Real `VpnService` foreground lifecycle, TUN interface setup (`10.88.0.2/32`, DNS pinning, optional IPv6 `::/0` block, kill-switch blocking mode, per-app routing, Wi-Fi/Mobile handoff observer).
  - Real TCP/DNS latency, jitter, packet loss, `TrafficStats` upload/download throughput, IPv6 exposure check, and live public egress IP verification (`https://api.ipify.org?format=json`).
  - Real **3X-UI / X-UI** and **Marzban** REST API client to fetch inbounds and create real VLESS/Trojan users.
  - Android Keystore AES-256-GCM encrypted credential vault.
  - Standard VLESS/Trojan URI + Xray JSON + WireGuard `.conf` + OpenVPN `.ovpn` generation.
- **Requires your own VPS / Server deployment**:
  - Dedicated static egress IP allocation (must be purchased/verified directly from your VPS/ISP provider).
  - Running WireGuard, OpenVPN, Xray (3X-UI / Marzban), SOCKS5, PostgreSQL, Redis, and the Go control API behind HTTPS (e.g. Caddy or Nginx TLS reverse proxy).
- **Requires bundling verified native libraries (not dynamically downloaded)**:
  - Full kernel/userspace WireGuard or OpenVPN packet framing inside the Android app requires statically bundling the official verified native library (dynamic code loading of `.so` binaries is prohibited). Until bundled, import generated WireGuard/OpenVPN/VLESS/Trojan configs into their official clients (WireGuard, OpenVPN Connect, v2rayNG, Hiddify).

## 2. Quick VPS Deployment

```bash
cd server
cp .env.example .env
# Edit .env with strong unique passwords and your ADMIN_API_TOKEN
docker compose up -d --build
```

Put the Go control API (`127.0.0.1:8080`) behind a TLS reverse proxy (Caddy/Nginx) so the Android app communicates exclusively over HTTPS.

## 3. Firewall Ports
- `443/tcp`: HTTPS reverse proxy for Control API & 3X-UI/Marzban / VLESS / Trojan
- `51820/udp`: WireGuard
- `1194/udp`: OpenVPN (if deployed)
- Keep PostgreSQL (`5432`), Redis (`6379`), Go API (`8080`), and un-tunneled SOCKS5 (`1080`) bound to localhost/private network only.

## 4. Security Notes
- Never commit `.env`, private keys, or `ca.key` to Git.
- Rotate `ADMIN_API_TOKEN`, `PROXY_PASSWORD`, and database credentials periodically.
- No server IP is labeled "residential" or "dedicated" unless verified by your provider.
- The `Instagram Stable` profile locks egress checks and disables automatic rotation during an active session; it never guarantees account acceptance or bypasses platform security checks.

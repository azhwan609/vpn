# Turbo — VPN + MTProxy, one button, one page

Branch: `feature/turbo-single-screen` (base: `main` @ 60d3684)

## What the user asked

Keep only the preserved dashboard page (globe/session clock, Standby, Download/Upload/Ping,
power button, Location: Render), remove every other section, and make the single power
button turn on the deadly combo that the user runs manually today:
MyIPHide-style encrypted proxy + Telegram MTProxy, at the same time.

## What was found in the old app

- 11 navigation sections (AI Chat, Threads, Content Studio, ...) unrelated to a VPN.
- `VPN_PROXY_CHAIN / Mode B` never chained anything: the proxy was only probed for an
  egress-IP check in `ShiwaViewModel`; TUN traffic never went through it.
- No MTProto/MTProxy code existed anywhere.
- The bundled Xray binary (`app/libs/libv2ray.aar`, `jni/arm64-v8a/libgojni.so`)
  contains **zero** occurrences of `mtproto`. An Xray `mtproto` outbound would have made
  the core refuse to start, killing the whole tunnel. Verified, not guessed.

## How Turbo works (the honest Android way)

Android allows exactly one `VpnService` TUN, and MTProto is implemented natively only
by Telegram clients. So the combo is built in layers, all switched by the one power button:

1. **Layer 1 — encrypted egress (MyIPHide-like).** Existing, proven path: TUN -> Xray ->
   VLESS/Trojan (REALITY/WS/gRPC) -> internet. `OmegaVpnService` + `XrayCoreController`
   are untouched.
2. **Layer 2 — Telegram Turbo route.** `XrayConfigBuilder.Options.enableTelegramTurbo`
   (default `true`) adds a `tg-turbo` outbound: a clone of the VPN outbound with
   **mux forced OFF** (mux stalls Telegram media and long-lived MTProto sessions) and
   `sockopt.tcpFastOpen=true`, `tcpKeepAliveInterval=15` (both verified present in the
   bundled core). Routing sends `geosite:telegram` + Telegram DC IPv4 ranges
   (`TelegramDcRanges`: 91.108.4.0/22, .8/22, .12/22, .20/22, .56/22, 149.154.160.0/20,
   185.76.151.0/24) to `tg-turbo`, everything else to `proxy`, private ranges `direct`,
   global IPv6 `block`.
3. **Layer 3 — real MTProxy.** The user pastes a `tg://proxy?...` / `t.me/proxy?...`
   link once (Location card -> Turbo Setup). It is validated by `MtProxyLink`, stored,
   and after the tunnel connects the page shows **Activate MTProxy in Telegram**:
   one tap opens the native Telegram proxy confirmation. From then on Telegram's own
   MTProxy connection is carried **inside** this VPN TUN (Telegram is not excluded from
   the TUN), i.e. VPN + MTProxy are literally on together — exactly the manual two-app
   combination, without a second VPN slot. Activation is asked once per distinct link
   (fingerprint in SharedPreferences).

Why it feels fast: path specialization, not double-encryption magic. Web traffic uses
the encrypted egress; Telegram gets a dedicated non-muxed route and its own MTProxy
session to Telegram DCs, instead of sharing a muxed general-purpose tunnel.

## The single page

`OmegaDashboardScreen` is now only: status banner (on failure), globe + session clock,
Download/Upload/Ping, the power button (`Connect · Turbo`), MTProxy activation button
(when pending), and the Location card which opens Turbo Setup as a dialog on the same
page (paste `vless://`/`trojan://` + MTProxy link). `MainActivity` has no drawer, no
bottom navigation, no other screens. Legacy screens/ViewModel logic remain in the repo
but are unreachable from the UI, so this change is reviewable and reversible.

## Render (already connected to this repo, auto-deploy on `main` only)

- omega-titan-control — https://omega-titan-control.onrender.com (srv-dclr00bl550s73bmt0dg, Frankfurt)
- omega-ws-core — https://omega-ws-core.onrender.com (srv-dclr00flot8c7389fvkg, Frankfurt)

This branch does not touch `server/`, `render.yaml` or Render settings, and Render
services deploy from `main`, so merging is required before any Render redeploy.

## Use it

1. Build/install the APK from this branch (CI `build-apk.yml`).
2. Tap the Location card -> paste your VPN config and your MTProxy link -> Save Turbo.
3. Tap **Connect · Turbo**. When the **Activate MTProxy in Telegram** button appears,
   tap it once and confirm in Telegram. Done — both layers are on.

## Tests

- `XrayConfigBuilderTest.turboRoutesTelegramThroughDedicatedNonMuxedOutbound`
- `XrayConfigBuilderTest.withoutTurboThereIsNoTelegramOutbound` (opt-out still clean)
- `MtProxyLinkTest` (t.me / tg:// / bare server:port:secret, rejects garbage)

Not yet verified on a physical device: Telegram MTProxy activation and live throughput
must be confirmed on-device after CI builds the APK.

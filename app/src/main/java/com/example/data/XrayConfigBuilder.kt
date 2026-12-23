package com.example.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

/**
 * Builds a complete, runnable Xray-core JSON config (log + dns + inbounds + outbounds + routing)
 * on top of [ProxyConfigEngine.buildXrayOutboundJson], which stays the single source of truth
 * for the proxy outbound (VLESS / Trojan over TCP / WS / gRPC / HTTPUpgrade / XHTTP with
 * TLS / REALITY and XTLS-Vision).
 *
 * The generated config is consumed by the bundled libv2ray core (AndroidLibXrayLite) inside
 * OmegaVpnService: TUN traffic is forwarded to the local SOCKS inbound, so 100% of routed
 * device traffic flows through the VLESS/Trojan outbound.
 */
object XrayConfigBuilder {

    data class Options(
        val socksPort: Int = 10808,
        val httpPort: Int = 10809,
        /** Plain DNS IP (turned into a DoH endpoint) or a full DoH URL. */
        val dnsServer: String = "1.1.1.1",
        val blockIpv6: Boolean = true,
        val logLevel: String = "warning",
        val freedomDomainStrategy: String = "UseIPv4",
        /** Turbo: route Telegram via a dedicated non-muxed clone of the VPN outbound. */
        val enableTelegramTurbo: Boolean = false
    )

    private val moshi: Moshi = Moshi.Builder().build()
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )

    fun buildFullConfig(draft: ProxyConfigDraft, options: Options = Options()): String {
        val outbound = parseObject(ProxyConfigEngine.buildXrayOutboundJson(draft))
        outbound["tag"] = "proxy"
        val outbounds = mutableListOf<Map<String, Any?>>(outbound)
        if (options.enableTelegramTurbo) {
            outbounds += buildTelegramTurboOutbound(draft)
        }
        outbounds += mapOf(
            "tag" to "direct",
            "protocol" to "freedom",
            "settings" to mapOf("domainStrategy" to options.freedomDomainStrategy)
        )
        outbounds += mapOf(
            "tag" to "block",
            "protocol" to "blackhole",
            "settings" to emptyMap<String, Any>()
        )

        val root = linkedMapOf<String, Any?>(
            "log" to mapOf("loglevel" to options.logLevel),
            "dns" to buildDns(options),
            "inbounds" to listOf(
                inbound("socks-in", "socks", options.socksPort, mapOf("auth" to "noauth", "udp" to true)),
                inbound("http-in", "http", options.httpPort, emptyMap())
            ),
            "outbounds" to outbounds,
            "routing" to buildRouting(options)
        )
        return mapAdapter.toJson(root.mapValues { (_, value) -> normalizeNumbers(value) })
    }

    fun buildFullConfigFromUri(uri: String, options: Options = Options()): Result<String> =
        ProxyConfigEngine.parseShareUri(uri).map { buildFullConfig(it, options) }

    private fun inbound(
        tag: String,
        protocol: String,
        port: Int,
        settings: Map<String, Any?>
    ): Map<String, Any?> = mapOf(
        "tag" to tag,
        "listen" to "127.0.0.1",
        "port" to port,
        "protocol" to protocol,
        "settings" to settings,
        "sniffing" to mapOf(
            "enabled" to true,
            "destOverride" to listOf("http", "tls", "quic")
        )
    )

    private fun buildDns(options: Options): Map<String, Any?> {
        val doh = if (options.dnsServer.startsWith("http")) {
            options.dnsServer
        } else {
            "https://${options.dnsServer.trim()}/dns-query"
        }
        return mapOf(
            "servers" to listOf(doh, "localhost"),
            "queryStrategy" to if (options.blockIpv6) "UseIPv4" else "UseIP"
        )
    }

    private fun buildRouting(options: Options): Map<String, Any?> {
        val rules = mutableListOf<Map<String, Any?>>()
        // DNS lookups stay inside the tunnel (no ISP DNS leak).
        rules += mapOf("type" to "field", "port" to "53", "outboundTag" to "proxy")
        // Private / LAN ranges never leave the device. This is geoip:private expanded to
        // CIDRs so the rule also works without an external geoip database lookup.
        rules += mapOf(
            "type" to "field",
            "ip" to listOf(
                "10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16", "127.0.0.0/8",
                "169.254.0.0/16", "100.64.0.0/10", "::1/128", "fc00::/7", "fe80::/10"
            ),
            "outboundTag" to "direct"
        )
        if (options.enableTelegramTurbo) {
            // Telegram first: dedicated outbound, never muxed (mux stalls Telegram media /
            // long-lived MTProto sessions). Its traffic still leaves via the same VPN server;
            // when the user activates an MTProxy in Telegram, that MTProxy connection is
            // carried inside this TUN, so VPN + MTProxy are on together with one button.
            rules += mapOf(
                "type" to "field",
                "domain" to TelegramDcRanges.DOMAINS,
                "outboundTag" to "tg-turbo"
            )
            rules += mapOf(
                "type" to "field",
                "ip" to TelegramDcRanges.IPV4_CIDRS,
                "outboundTag" to "tg-turbo"
            )
        }
        if (options.blockIpv6) {
            // Global IPv6 is blackholed (TUN also drops IPv6 routes when leak protection is on).
            rules += mapOf("type" to "field", "ip" to listOf("2000::/3"), "outboundTag" to "block")
        }
        return mapOf("domainStrategy" to "IPIfNonMatch", "rules" to rules)
    }

    /**
     * Clone of the main VPN outbound for Telegram: same server/credentials, but mux OFF and
     * TCP Fast Open on. Cloning (instead of a second hand-written protocol block) guarantees
     * VLESS/Trojan + REALITY/WS/gRPC settings can never drift from the web path.
     */
    private fun buildTelegramTurboOutbound(draft: ProxyConfigDraft): Map<String, Any?> {
        val tg = parseObject(ProxyConfigEngine.buildXrayOutboundJson(draft))
        tg["tag"] = "tg-turbo"
        tg["mux"] = mapOf("enabled" to false, "concurrency" to -1)
        @Suppress("UNCHECKED_CAST")
        val stream = (tg["streamSettings"] as? Map<String, Any?>)?.toMutableMap() ?: mutableMapOf()
        @Suppress("UNCHECKED_CAST")
        val sockopt = (stream["sockopt"] as? Map<String, Any?>)?.toMutableMap() ?: mutableMapOf()
        sockopt["tcpFastOpen"] = true
        sockopt["tcpKeepAliveInterval"] = 15
        stream["sockopt"] = sockopt
        tg["streamSettings"] = stream
        return tg
    }

    private fun parseObject(json: String): MutableMap<String, Any?> {
        val parsed = mapAdapter.fromJson(json) ?: error("Empty outbound JSON")
        @Suppress("UNCHECKED_CAST")
        return (normalizeNumbers(parsed) as Map<String, Any?>).toMutableMap()
    }

    /** Moshi reads JSON numbers as Double; Xray expects integers for ports and timeouts. */
    private fun normalizeNumbers(value: Any?): Any? = when (value) {
        is Map<*, *> -> value.entries.associate { (k, v) -> k.toString() to normalizeNumbers(v) }
        is List<*> -> value.map { normalizeNumbers(it) }
        is Double -> if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 9.0e15) value.toLong() else value
        else -> value
    }
}

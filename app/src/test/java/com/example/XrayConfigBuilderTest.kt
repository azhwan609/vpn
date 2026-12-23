package com.example

import com.example.data.ProxyConfigDraft
import com.example.data.ProxyProtocol
import com.example.data.SecurityType
import com.example.data.TelegramDcRanges
import com.example.data.TransportType
import com.example.data.XrayConfigBuilder
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XrayConfigBuilderTest {

    private val moshi = Moshi.Builder().build()
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )

    @Suppress("UNCHECKED_CAST")
    private fun parse(json: String): Map<String, Any?> = mapAdapter.fromJson(json)!!

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.dig(vararg path: String): Any? {
        var cur: Any? = this
        for (p in path) {
            cur = when (cur) {
                is Map<*, *> -> (cur as Map<String, Any?>)[p]
                is List<*> -> cur.getOrNull(p.toIntOrNull() ?: -1)
                else -> null
            }
        }
        return cur
    }

    private fun proxyOutbound(json: String): Map<String, Any?> {
        val outbounds = parse(json)["outbounds"] as List<Map<String, Any?>>
        return outbounds.first { it["tag"] == "proxy" }
    }

    @Test
    fun realityVisionConfigIsValid() {
        val draft = ProxyConfigDraft(
            protocol = ProxyProtocol.VLESS, address = "203.0.113.10", port = "443",
            uuid = "11111111-2222-3333-4444-555555555555", flow = "xtls-rprx-vision",
            transport = TransportType.TCP, security = SecurityType.REALITY,
            sni = "www.google.com", fingerprint = "chrome",
            realityPublicKey = "TEST_PUBLIC_KEY", realityShortId = "ab12cd34"
        )
        val json = XrayConfigBuilder.buildFullConfig(draft)
        val outbound = proxyOutbound(json)
        assertEquals("vless", outbound["protocol"])
        assertEquals("reality", outbound.dig("streamSettings", "security"))
        assertEquals("TEST_PUBLIC_KEY", outbound.dig("streamSettings", "realitySettings", "publicKey"))
        assertEquals("ab12cd34", outbound.dig("streamSettings", "realitySettings", "shortId"))
        assertEquals("www.google.com", outbound.dig("streamSettings", "realitySettings", "serverName"))
        assertEquals("xtls-rprx-vision", outbound.dig("settings", "vnext", "0", "users", "0", "flow"))
        assertFalse(json.contains("privateKey"))
    }

    @Test
    fun wsTlsConfigIsValid() {
        val draft = ProxyConfigDraft(
            protocol = ProxyProtocol.VLESS, address = "cdn.example.com", port = "443",
            uuid = "11111111-2222-3333-4444-555555555555", transport = TransportType.WS,
            wsPath = "/omega-ws", wsHost = "cdn.example.com", security = SecurityType.TLS, sni = "cdn.example.com"
        )
        val outbound = proxyOutbound(XrayConfigBuilder.buildFullConfig(draft))
        assertEquals("ws", outbound.dig("streamSettings", "network"))
        assertEquals("tls", outbound.dig("streamSettings", "security"))
        assertEquals("/omega-ws", outbound.dig("streamSettings", "wsSettings", "path"))
        assertEquals("cdn.example.com", outbound.dig("streamSettings", "tlsSettings", "serverName"))
    }

    @Test
    fun grpcTlsConfigIsValid() {
        val draft = ProxyConfigDraft(
            protocol = ProxyProtocol.VLESS, address = "grpc.example.com", port = "443",
            uuid = "11111111-2222-3333-4444-555555555555", transport = TransportType.GRPC,
            grpcServiceName = "mysvc", grpcMode = "gun", security = SecurityType.TLS, sni = "grpc.example.com"
        )
        val outbound = proxyOutbound(XrayConfigBuilder.buildFullConfig(draft))
        assertEquals("grpc", outbound.dig("streamSettings", "network"))
        assertEquals("mysvc", outbound.dig("streamSettings", "grpcSettings", "serviceName"))
        assertEquals(false, outbound.dig("streamSettings", "grpcSettings", "multiMode"))
    }

    @Test
    fun trojanTlsConfigIsValid() {
        val draft = ProxyConfigDraft(
            protocol = ProxyProtocol.TROJAN, address = "tr.example.com", port = "443",
            trojanPassword = "s3cret-password", transport = TransportType.TCP,
            security = SecurityType.TLS, sni = "tr.example.com"
        )
        val outbound = proxyOutbound(XrayConfigBuilder.buildFullConfig(draft))
        assertEquals("trojan", outbound["protocol"])
        assertEquals("s3cret-password", outbound.dig("settings", "servers", "0", "password"))
        assertEquals("tls", outbound.dig("streamSettings", "security"))
    }

    @Test
    fun fullStructureHasInboundsDnsRoutingAndTags() {
        val json = XrayConfigBuilder.buildFullConfig(
            ProxyConfigDraft(), XrayConfigBuilder.Options(enableTelegramTurbo = false)
        )
        val root = parse(json)
        val inbounds = root["inbounds"] as List<Map<String, Any?>>
        assertEquals(2, inbounds.size)
        assertEquals("socks", inbounds[0]["protocol"])
        assertEquals(10808.0, (inbounds[0]["port"] as Number).toDouble(), 0.0)
        assertEquals("http", inbounds[1]["protocol"])
        assertEquals(10809.0, (inbounds[1]["port"] as Number).toDouble(), 0.0)
        assertEquals(true, inbounds[0].dig("sniffing", "enabled"))
        val dnsServers = root.dig("dns", "servers") as List<*>
        assertTrue(dnsServers.any { it.toString().contains("dns-query") })
        val tags = (root["outbounds"] as List<Map<String, Any?>>).map { it["tag"] }.toSet()
        assertEquals(setOf("proxy", "direct", "block"), tags)
        val rules = root.dig("routing", "rules") as List<Map<String, Any?>>
        val privateRule = rules.firstOrNull { it["outboundTag"] == "direct" }
        assertTrue(privateRule != null)
        val ips = privateRule!!["ip"] as List<*>
        assertTrue(ips.contains("192.168.0.0/16"))
        assertTrue(ips.contains("10.0.0.0/8"))
        assertEquals("IPIfNonMatch", root.dig("routing", "domainStrategy"))
    }

    @Test
    fun uriRoundTripBuildsConfig() {
        val uri = "vless://11111111-2222-3333-4444-555555555555@203.0.113.10:443" +
            "?security=reality&sni=www.google.com&fp=chrome&pbk=TEST_PUBLIC_KEY&sid=ab12" +
            "&flow=xtls-rprx-vision&type=tcp#TestNode"
        val result = XrayConfigBuilder.buildFullConfigFromUri(uri)
        assertTrue(result.isSuccess)
        val outbound = proxyOutbound(result.getOrThrow())
        assertEquals("reality", outbound.dig("streamSettings", "security"))
    }

    @Test
    fun turboRoutesTelegramThroughDedicatedNonMuxedOutbound() {
        val draft = ProxyConfigDraft(
            protocol = ProxyProtocol.VLESS, address = "203.0.113.10", port = "443",
            uuid = "11111111-2222-3333-4444-555555555555", transport = TransportType.WS,
            wsPath = "/omega-ws", security = SecurityType.TLS, sni = "cdn.example.com",
            muxEnabled = true, muxConcurrency = 8
        )
        val json = XrayConfigBuilder.buildFullConfig(draft, XrayConfigBuilder.Options(enableTelegramTurbo = true))
        val root = parse(json)
        val outbounds = root["outbounds"] as List<Map<String, Any?>>
        assertTrue(outbounds.map { it["tag"] }.toSet().containsAll(setOf("proxy", "tg-turbo", "direct", "block")))
        val tg = outbounds.first { it["tag"] == "tg-turbo" }
        assertEquals("vless", tg["protocol"])
        assertEquals(false, tg.dig("mux", "enabled"))
        assertEquals(true, tg.dig("streamSettings", "sockopt", "tcpFastOpen"))
        val rules = root.dig("routing", "rules") as List<Map<String, Any?>>
        val tgRules = rules.filter { it["outboundTag"] == "tg-turbo" }
        assertEquals(2, tgRules.size)
        val ips = tgRules.first { it.containsKey("ip") }["ip"] as List<*>
        assertTrue(ips.containsAll(TelegramDcRanges.IPV4_CIDRS))
        assertTrue((tgRules.first { it.containsKey("domain") }["domain"] as List<*>).contains("geosite:telegram"))
    }

    @Test
    fun withoutTurboThereIsNoTelegramOutbound() {
        val root = parse(XrayConfigBuilder.buildFullConfig(ProxyConfigDraft(), XrayConfigBuilder.Options(enableTelegramTurbo = false)))
        val tags = (root["outbounds"] as List<Map<String, Any?>>).map { it["tag"] }.toSet()
        assertEquals(setOf("proxy", "direct", "block"), tags)
    }
}

package com.example.omega

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.util.UUID

enum class OperatingMode(val label: String, val shortLabel: String, val description: String) {
    VPN_ONLY(
        label = "Mode A · VPN Only",
        shortLabel = "VPN Only",
        description = "Routes device or selected app traffic directly through the verified VPN tunnel."
    ),
    VPN_PROXY_CHAIN(
        label = "Mode B · VPN + Proxy Chain",
        shortLabel = "Dual Chain",
        description = "App traffic routes through your SOCKS5/HTTP proxy transported over the VPN tunnel with loop protection."
    ),
    PROXY_ONLY(
        label = "Proxy Only (SOCKS5 / HTTP)",
        shortLabel = "Proxy",
        description = "Direct independent SOCKS5 or HTTP CONNECT proxy verification and egress check without TUN."
    )
}

enum class VpnProtocolType(val label: String) {
    WIREGUARD("WireGuard"),
    OPENVPN("OpenVPN"),
    VLESS("VLESS"),
    TROJAN("Trojan")
}

enum class ProxyProtocolType(val label: String, val scheme: String) {
    SOCKS5("SOCKS5", "socks5"),
    HTTP_CONNECT("HTTP CONNECT", "http"),
    SHADOWSOCKS("Shadowsocks", "ss")
}

enum class ProfileId(val code: String, val title: String, val subtitle: String) {
    GENERAL_WEB("01", "General Web", "Low-latency browsing & DNS"),
    AI_DEVELOPER("02", "AI & Developer", "APIs, GitHub & dev endpoints"),
    INSTAGRAM_STABLE("03", "Instagram Stable", "Persistent static egress IP"),
    DUAL_ENGINE("04", "Dual Engine", "Simultaneous VPN + Proxy"),
    MAX_PRIVACY("05", "Maximum Privacy", "Kill switch & strict DNS")
}

@JsonClass(generateAdapter = true)
data class OmegaProfile(
    @param:Json(name = "id") val id: String,
    @param:Json(name = "code") val code: String,
    @param:Json(name = "title") val title: String,
    @param:Json(name = "subtitle") val subtitle: String,
    @param:Json(name = "mode") val mode: String,
    @param:Json(name = "preferred_protocol") val preferredProtocol: String,
    @param:Json(name = "kill_switch") val killSwitch: Boolean,
    @param:Json(name = "dns_server") val dnsServer: String,
    @param:Json(name = "block_ipv6_leaks") val blockIpv6Leaks: Boolean,
    @param:Json(name = "lock_static_ip") val lockStaticIp: Boolean,
    @param:Json(name = "per_app_packages") val perAppPackages: String = "",
    @param:Json(name = "split_mode_include") val splitModeInclude: Boolean = false
)

@JsonClass(generateAdapter = true)
data class OmegaServerNode(
    @param:Json(name = "id") val id: String = UUID.randomUUID().toString(),
    @param:Json(name = "name") val name: String,
    @param:Json(name = "country_code") val countryCode: String,
    @param:Json(name = "city") val city: String = "",
    @param:Json(name = "host") val host: String,
    @param:Json(name = "port") val port: Int,
    @param:Json(name = "vpn_protocol") val vpnProtocol: String = VpnProtocolType.WIREGUARD.name,
    @param:Json(name = "proxy_type") val proxyType: String = ProxyProtocolType.SOCKS5.name,
    @param:Json(name = "proxy_host") val proxyHost: String = "",
    @param:Json(name = "proxy_port") val proxyPort: Int = 1080,
    @param:Json(name = "dns_server") val dnsServer: String = "1.1.1.1",
    @param:Json(name = "expected_static_ip") val expectedStaticIp: String = "",
    @param:Json(name = "provider_name") val providerName: String = "",
    @param:Json(name = "static_verified_by_provider") val staticVerifiedByProvider: Boolean = false,
    @param:Json(name = "wg_public_key") val wgPublicKey: String = "",
    @param:Json(name = "wg_client_address") val wgClientAddress: String = "10.8.0.2/32",
    @param:Json(name = "wg_allowed_ips") val wgAllowedIps: String = "0.0.0.0/0",
    @param:Json(name = "share_uri") val shareUri: String = ""
)

enum class PanelType(val label: String) {
    THREE_X_UI("3X-UI / X-UI"),
    MARZBAN("Marzban")
}

@JsonClass(generateAdapter = true)
data class ServerPanelProfile(
    @param:Json(name = "base_url") val baseUrl: String = "",
    @param:Json(name = "panel_type") val panelType: String = PanelType.THREE_X_UI.name,
    @param:Json(name = "username") val username: String = "",
    @param:Json(name = "allow_insecure_tls") val allowInsecureTls: Boolean = false
)

data class PanelInboundSummary(
    val id: Int,
    val remark: String,
    val protocol: String,
    val port: Int,
    val network: String,
    val security: String,
    val sni: String = "",
    val publicKey: String = "",
    val shortId: String = "",
    val path: String = ""
)

sealed class OmegaConnectionState {
    data object Disconnected : OmegaConnectionState()
    data class Preparing(val message: String) : OmegaConnectionState()
    data class Connecting(val step: String) : OmegaConnectionState()
    data object Verifying : OmegaConnectionState()
    data class Connected(
        val verifiedEgressIp: String,
        val activeMode: OperatingMode,
        val serverLabel: String,
        val connectedAtEpochMs: Long,
        val tunnelEstablished: Boolean,
        val proxyVerified: Boolean,
        val verificationNote: String
    ) : OmegaConnectionState()
    data class Failed(val reason: String) : OmegaConnectionState()
}

data class TelemetrySnapshot(
    val pingMs: Long? = null,
    val jitterMs: Long? = null,
    val packetLossPct: Double? = null,
    val dnsMs: Long? = null,
    val uploadBytesPerSec: Long = 0L,
    val downloadBytesPerSec: Long = 0L,
    val totalTxBytes: Long = 0L,
    val totalRxBytes: Long = 0L,
    val observedEgressIp: String? = null,
    val egressIpMatchesExpected: Boolean? = null,
    val unexpectedIpChangeAlert: String? = null,
    val ipv6GlobalAddressDetected: Boolean = false,
    val lastUpdatedMs: Long = 0L,
    val lastNetworkType: String = "Checking…"
)

data class ValidationCheckItem(
    val title: String,
    val status: CheckStatus,
    val detail: String
)

enum class CheckStatus {
    PASS, WARN, FAIL, PENDING
}

data class OmegaSecuritySettings(
    val killSwitchEnabled: Boolean = true,
    val dnsLeakProtection: Boolean = true,
    val ipv6LeakProtection: Boolean = true,
    val autoReconnect: Boolean = true,
    val smartFailover: Boolean = true,
    val dnsServer: String = "1.1.1.1",
    val perAppPackages: String = "",
    val includeOnlySelectedApps: Boolean = false
)

object OmegaDefaults {
    fun profiles(): List<OmegaProfile> = listOf(
        OmegaProfile(
            id = ProfileId.GENERAL_WEB.name,
            code = ProfileId.GENERAL_WEB.code,
            title = ProfileId.GENERAL_WEB.title,
            subtitle = ProfileId.GENERAL_WEB.subtitle,
            mode = OperatingMode.VPN_ONLY.name,
            preferredProtocol = VpnProtocolType.WIREGUARD.name,
            killSwitch = false,
            dnsServer = "1.1.1.1",
            blockIpv6Leaks = true,
            lockStaticIp = false
        ),
        OmegaProfile(
            id = ProfileId.AI_DEVELOPER.name,
            code = ProfileId.AI_DEVELOPER.code,
            title = ProfileId.AI_DEVELOPER.title,
            subtitle = ProfileId.AI_DEVELOPER.subtitle,
            mode = OperatingMode.VPN_ONLY.name,
            preferredProtocol = VpnProtocolType.WIREGUARD.name,
            killSwitch = true,
            dnsServer = "1.1.1.1",
            blockIpv6Leaks = true,
            lockStaticIp = false
        ),
        OmegaProfile(
            id = ProfileId.INSTAGRAM_STABLE.name,
            code = ProfileId.INSTAGRAM_STABLE.code,
            title = ProfileId.INSTAGRAM_STABLE.title,
            subtitle = ProfileId.INSTAGRAM_STABLE.subtitle,
            mode = OperatingMode.VPN_PROXY_CHAIN.name,
            preferredProtocol = VpnProtocolType.WIREGUARD.name,
            killSwitch = true,
            dnsServer = "9.9.9.9",
            blockIpv6Leaks = true,
            lockStaticIp = true,
            perAppPackages = "com.instagram.android",
            splitModeInclude = true
        ),
        OmegaProfile(
            id = ProfileId.DUAL_ENGINE.name,
            code = ProfileId.DUAL_ENGINE.code,
            title = ProfileId.DUAL_ENGINE.title,
            subtitle = ProfileId.DUAL_ENGINE.subtitle,
            mode = OperatingMode.VPN_PROXY_CHAIN.name,
            preferredProtocol = VpnProtocolType.VLESS.name,
            killSwitch = true,
            dnsServer = "1.1.1.1",
            blockIpv6Leaks = true,
            lockStaticIp = false
        ),
        OmegaProfile(
            id = ProfileId.MAX_PRIVACY.name,
            code = ProfileId.MAX_PRIVACY.code,
            title = ProfileId.MAX_PRIVACY.title,
            subtitle = ProfileId.MAX_PRIVACY.subtitle,
            mode = OperatingMode.VPN_ONLY.name,
            preferredProtocol = VpnProtocolType.OPENVPN.name,
            killSwitch = true,
            dnsServer = "9.9.9.9",
            blockIpv6Leaks = true,
            lockStaticIp = true
        )
    )
}

package com.example.data

import java.net.URLDecoder
import java.net.URLEncoder

/**
 * A Telegram MTProxy endpoint, as shared via tg://proxy or https://t.me/proxy links.
 *
 * IMPORTANT (verified against the bundled core): the AndroidLibXrayLite / Xray binary in
 * app/libs contains no "mtproto" protocol at all, so an Xray "mtproto" outbound would make
 * the whole tunnel fail to start. MTProto is implemented natively only by Telegram clients.
 * Turbo mode therefore (1) carries Telegram's own MTProxy connection inside the VPN TUN and
 * (2) routes Telegram traffic over a dedicated, non-muxed VPN outbound (see XrayConfigBuilder),
 * and (3) hands this link to Telegram with one tap so both layers turn on together.
 */
data class MtProxyConfig(
    val server: String,
    val port: Int,
    val secret: String
) {
    fun toTelegramDeepLink(): String {
        fun enc(v: String) = URLEncoder.encode(v, "UTF-8")
        return "https://t.me/proxy?server=${enc(server)}&port=$port&secret=${enc(secret)}"
    }

    /** Stable fingerprint used to ask for Telegram activation only once per distinct link. */
    fun fingerprint(): String = "$server|$port|$secret"
}

object MtProxyLink {
    fun parse(raw: String): Result<MtProxyConfig> {
        val input = raw.trim()
        if (input.isBlank()) return Result.failure(IllegalArgumentException("MTProxy link is empty"))
        return try {
            val params = extractQueryParams(input)
            val server = (params["server"] ?: params["host"]).orEmpty().trim()
            val port = (params["port"] ?: "").trim().toIntOrNull()
            val secret = (params["secret"] ?: "").trim()
            when {
                server.isBlank() -> Result.failure(IllegalArgumentException("MTProxy server is missing"))
                port == null || port !in 1..65535 ->
                    Result.failure(IllegalArgumentException("MTProxy port must be 1..65535"))
                secret.length < 16 || secret.any { it.isWhitespace() } ->
                    Result.failure(IllegalArgumentException("MTProxy secret looks invalid"))
                else -> Result.success(MtProxyConfig(server, port, secret))
            }
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid MTProxy link: ${e.message}"))
        }
    }

    private fun extractQueryParams(input: String): Map<String, String> {
        val query = when {
            input.contains('?') -> input.substringAfter('?').substringBefore('#')
            input.contains('&') && input.contains('=') -> input
            else -> {
                // Bare "server:port:secret" form
                val parts = input.split(":")
                require(parts.size >= 3) { "Expected tg://proxy, t.me/proxy or server:port:secret" }
                return mapOf(
                    "server" to parts[0],
                    "port" to parts[1],
                    "secret" to parts.drop(2).joinToString(":")
                )
            }
        }
        return query.split('&').mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) null else decode(pair.substring(0, idx)).lowercase() to decode(pair.substring(idx + 1))
        }.toMap()
    }

    private fun decode(v: String): String = try {
        URLDecoder.decode(v, "UTF-8")
    } catch (_: Exception) { v }
}

/** Telegram data-center ranges (IPv4). Routed to the dedicated Telegram Turbo outbound. */
object TelegramDcRanges {
    val IPV4_CIDRS: List<String> = listOf(
        "91.108.4.0/22",
        "91.108.8.0/22",
        "91.108.12.0/22",
        "91.108.20.0/22",
        "91.108.56.0/22",
        "149.154.160.0/20",
        "185.76.151.0/24"
    )
    val DOMAINS: List<String> = listOf(
        "geosite:telegram"
    )
}

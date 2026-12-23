package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.UUID

enum class ProxyProtocol(val label: String, val scheme: String) {
    VLESS("VLESS", "vless"),
    TROJAN("Trojan", "trojan")
}

enum class TransportType(val wireValue: String, val label: String) {
    TCP("tcp", "TCP"),
    WS("ws", "WebSocket"),
    GRPC("grpc", "gRPC"),
    HTTP_UPGRADE("httpupgrade", "HTTPUpgrade"),
    XHTTP("xhttp", "XHTTP");

    companion object {
        fun fromWire(value: String?): TransportType {
            return entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: TCP
        }
    }
}

enum class SecurityType(val wireValue: String, val label: String) {
    TLS("tls", "TLS"),
    REALITY("reality", "Reality"),
    NONE("none", "None");

    companion object {
        fun fromWire(value: String?): SecurityType {
            return entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: NONE
        }
    }
}

data class ProxyConfigDraft(
    val id: String = UUID.randomUUID().toString(),
    val protocol: ProxyProtocol = ProxyProtocol.VLESS,
    val remark: String = "SHIWA-Node-01",
    val address: String = "cdn.example.com",
    val port: String = "443",
    val uuid: String = UUID.randomUUID().toString(),
    val trojanPassword: String = ProxyConfigEngine.generatePassword(18),
    val flow: String = "none",
    val transport: TransportType = TransportType.WS,
    val wsPath: String = "/ws",
    val wsHost: String = "",
    val grpcServiceName: String = "grpc",
    val grpcMode: String = "gun",
    val security: SecurityType = SecurityType.TLS,
    val sni: String = "cdn.example.com",
    val fingerprint: String = "chrome",
    val alpn: String = "h2,http/1.1",
    val allowInsecure: Boolean = false,
    val realityPublicKey: String = "",
    val realityShortId: String = "",
    val realitySpiderX: String = "/",
    val muxEnabled: Boolean = false,
    val muxConcurrency: Int = 8,
    val fragmentEnabled: Boolean = false,
    val fragmentLength: String = "10-20",
    val fragmentInterval: String = "10-20"
)

@JsonClass(generateAdapter = true)
data class SavedProxyConfig(
    @param:Json(name = "id") val id: String,
    @param:Json(name = "protocol") val protocol: String,
    @param:Json(name = "remark") val remark: String,
    @param:Json(name = "address") val address: String,
    @param:Json(name = "port") val port: String,
    @param:Json(name = "summary") val summary: String,
    @param:Json(name = "uri") val uri: String,
    @param:Json(name = "json_config") val jsonConfig: String,
    @param:Json(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

data class ProxyValidationResult(
    val isValid: Boolean,
    val issues: List<String> = emptyList()
)

object ProxyConfigEngine {
    private val secureRandom = SecureRandom()
    private val passwordChars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%^&*"
    private val hexChars = "0123456789abcdef"

    fun generateUuid(): String = UUID.randomUUID().toString()

    fun generatePassword(length: Int = 20): String {
        return (1..length)
            .map { passwordChars[secureRandom.nextInt(passwordChars.length)] }
            .joinToString("")
    }

    fun generateShortId(length: Int = 8): String {
        return (1..length)
            .map { hexChars[secureRandom.nextInt(hexChars.length)] }
            .joinToString("")
    }

    fun validate(draft: ProxyConfigDraft): ProxyValidationResult {
        val issues = mutableListOf<String>()
        if (draft.address.isBlank()) {
            issues.add("Server address (Host/IP) is required")
        }
        val parsedPort = draft.port.trim().toIntOrNull()
        if (parsedPort == null || parsedPort !in 1..65535) {
            issues.add("Port must be between 1 and 65535")
        }
        if (draft.protocol == ProxyProtocol.VLESS) {
            if (draft.uuid.isBlank()) {
                issues.add("UUID is required for VLESS")
            }
        } else {
            if (draft.trojanPassword.isBlank()) {
                issues.add("Password is required for Trojan")
            }
        }
        if (draft.security == SecurityType.REALITY && draft.realityPublicKey.isBlank()) {
            issues.add("Reality Public Key (pbk) is recommended for Reality security")
        }
        return ProxyValidationResult(isValid = issues.isEmpty(), issues = issues)
    }

    fun buildShareUri(draft: ProxyConfigDraft): String {
        val host = formatHostForUri(draft.address.trim().ifBlank { "example.com" })
        val port = draft.port.trim().toIntOrNull()?.coerceIn(1, 65535) ?: 443
        val params = linkedMapOf<String, String>()

        if (draft.protocol == ProxyProtocol.VLESS) {
            params["encryption"] = "none"
        }

        val effectiveSecurity = if (draft.protocol == ProxyProtocol.TROJAN && draft.security == SecurityType.REALITY) {
            SecurityType.TLS
        } else {
            draft.security
        }

        params["security"] = effectiveSecurity.wireValue
        params["type"] = draft.transport.wireValue

        if (draft.protocol == ProxyProtocol.VLESS &&
            draft.flow != "none" &&
            draft.flow.isNotBlank() &&
            draft.transport == TransportType.TCP
        ) {
            params["flow"] = draft.flow
        }

        when (draft.transport) {
            TransportType.WS, TransportType.HTTP_UPGRADE, TransportType.XHTTP -> {
                if (draft.wsPath.isNotBlank()) params["path"] = draft.wsPath.trim()
                if (draft.wsHost.isNotBlank()) params["host"] = draft.wsHost.trim()
            }
            TransportType.GRPC -> {
                if (draft.grpcServiceName.isNotBlank()) params["serviceName"] = draft.grpcServiceName.trim()
                if (draft.grpcMode.isNotBlank()) params["mode"] = draft.grpcMode.trim()
            }
            TransportType.TCP -> Unit
        }

        when (effectiveSecurity) {
            SecurityType.TLS -> {
                if (draft.sni.isNotBlank()) params["sni"] = draft.sni.trim()
                if (draft.fingerprint.isNotBlank() && draft.fingerprint != "none") {
                    params["fp"] = draft.fingerprint
                }
                if (draft.alpn.isNotBlank() && draft.alpn != "none") {
                    params["alpn"] = draft.alpn
                }
                if (draft.allowInsecure) {
                    params["allowInsecure"] = "1"
                }
            }
            SecurityType.REALITY -> {
                if (draft.sni.isNotBlank()) params["sni"] = draft.sni.trim()
                if (draft.fingerprint.isNotBlank() && draft.fingerprint != "none") {
                    params["fp"] = draft.fingerprint
                }
                if (draft.realityPublicKey.isNotBlank()) {
                    params["pbk"] = draft.realityPublicKey.trim()
                }
                if (draft.realityShortId.isNotBlank()) {
                    params["sid"] = draft.realityShortId.trim()
                }
                if (draft.realitySpiderX.isNotBlank()) {
                    params["spx"] = draft.realitySpiderX.trim()
                }
            }
            SecurityType.NONE -> Unit
        }

        val queryString = params.entries.joinToString("&") { (k, v) ->
            "${urlEncode(k)}=${urlEncode(v)}"
        }

        val userPart = if (draft.protocol == ProxyProtocol.VLESS) {
            draft.uuid.trim().ifBlank { UUID.randomUUID().toString() }
        } else {
            urlEncode(draft.trojanPassword.trim().ifBlank { "password" })
        }

        val remarkPart = urlEncode(draft.remark.trim().ifBlank { "${draft.protocol.label}-Config" })
            .replace("+", "%20")

        return "${draft.protocol.scheme}://$userPart@$host:$port?$queryString#$remarkPart"
    }

    fun buildXrayOutboundJson(draft: ProxyConfigDraft): String {
        val host = draft.address.trim().ifBlank { "example.com" }
        val port = draft.port.trim().toIntOrNull()?.coerceIn(1, 65535) ?: 443
        val effectiveSecurity = if (draft.protocol == ProxyProtocol.TROJAN && draft.security == SecurityType.REALITY) {
            SecurityType.TLS
        } else {
            draft.security
        }

        val sb = StringBuilder()
        sb.appendLine("{")
        sb.appendLine("  \"tag\": \"proxy\",")
        sb.appendLine("  \"protocol\": \"${draft.protocol.scheme}\",")
        sb.appendLine("  \"settings\": {")
        sb.appendLine("    \"servers\": [")
        if (draft.protocol == ProxyProtocol.VLESS) {
            // Standard Xray VLESS vnext block
            sb.clear()
            sb.appendLine("{")
            sb.appendLine("  \"tag\": \"proxy\",")
            sb.appendLine("  \"protocol\": \"vless\",")
            sb.appendLine("  \"settings\": {")
            sb.appendLine("    \"vnext\": [")
            sb.appendLine("      {")
            sb.appendLine("        \"address\": \"${escapeJson(host)}\",")
            sb.appendLine("        \"port\": $port,")
            sb.appendLine("        \"users\": [")
            sb.appendLine("          {")
            sb.appendLine("            \"id\": \"${escapeJson(draft.uuid.trim())}\",")
            if (draft.flow != "none" && draft.transport == TransportType.TCP) {
                sb.appendLine("            \"flow\": \"${escapeJson(draft.flow)}\",")
            }
            sb.appendLine("            \"encryption\": \"none\"")
            sb.appendLine("          }")
            sb.appendLine("        ]")
            sb.appendLine("      }")
            sb.appendLine("    ]")
            sb.appendLine("  },")
        } else {
            sb.appendLine("      {")
            sb.appendLine("        \"address\": \"${escapeJson(host)}\",")
            sb.appendLine("        \"port\": $port,")
            sb.appendLine("        \"password\": \"${escapeJson(draft.trojanPassword.trim())}\"")
            sb.appendLine("      }")
            sb.appendLine("    ]")
            sb.appendLine("  },")
        }

        sb.appendLine("  \"streamSettings\": {")
        sb.appendLine("    \"network\": \"${draft.transport.wireValue}\",")
        sb.appendLine("    \"security\": \"${effectiveSecurity.wireValue}\",")

        when (effectiveSecurity) {
            SecurityType.TLS -> {
                sb.appendLine("    \"tlsSettings\": {")
                if (draft.sni.isNotBlank()) {
                    sb.appendLine("      \"serverName\": \"${escapeJson(draft.sni.trim())}\",")
                }
                if (draft.alpn.isNotBlank() && draft.alpn != "none") {
                    val alpnArray = draft.alpn.split(",").joinToString(", ") { "\"${escapeJson(it.trim())}\"" }
                    sb.appendLine("      \"alpn\": [$alpnArray],")
                }
                if (draft.fingerprint.isNotBlank() && draft.fingerprint != "none") {
                    sb.appendLine("      \"fingerprint\": \"${escapeJson(draft.fingerprint)}\",")
                }
                sb.appendLine("      \"allowInsecure\": ${draft.allowInsecure}")
                sb.appendLine("    },")
            }
            SecurityType.REALITY -> {
                sb.appendLine("    \"realitySettings\": {")
                if (draft.sni.isNotBlank()) {
                    sb.appendLine("      \"serverName\": \"${escapeJson(draft.sni.trim())}\",")
                }
                if (draft.fingerprint.isNotBlank() && draft.fingerprint != "none") {
                    sb.appendLine("      \"fingerprint\": \"${escapeJson(draft.fingerprint)}\",")
                }
                sb.appendLine("      \"publicKey\": \"${escapeJson(draft.realityPublicKey.trim())}\",")
                sb.appendLine("      \"shortId\": \"${escapeJson(draft.realityShortId.trim())}\",")
                sb.appendLine("      \"spiderX\": \"${escapeJson(draft.realitySpiderX.ifBlank { "/" })}\"")
                sb.appendLine("    },")
            }
            SecurityType.NONE -> Unit
        }

        when (draft.transport) {
            TransportType.WS -> {
                sb.appendLine("    \"wsSettings\": {")
                sb.appendLine("      \"path\": \"${escapeJson(draft.wsPath.ifBlank { "/" })}\"${if (draft.wsHost.isNotBlank()) "," else ""}")
                if (draft.wsHost.isNotBlank()) {
                    sb.appendLine("      \"headers\": { \"Host\": \"${escapeJson(draft.wsHost.trim())}\" }")
                }
                sb.appendLine("    }${if (draft.fragmentEnabled) "," else ""}")
            }
            TransportType.GRPC -> {
                sb.appendLine("    \"grpcSettings\": {")
                sb.appendLine("      \"serviceName\": \"${escapeJson(draft.grpcServiceName.ifBlank { "grpc" })}\",")
                sb.appendLine("      \"multiMode\": ${draft.grpcMode == "multi"}")
                sb.appendLine("    }${if (draft.fragmentEnabled) "," else ""}")
            }
            TransportType.HTTP_UPGRADE -> {
                sb.appendLine("    \"httpupgradeSettings\": {")
                sb.appendLine("      \"path\": \"${escapeJson(draft.wsPath.ifBlank { "/" })}\"${if (draft.wsHost.isNotBlank()) "," else ""}")
                if (draft.wsHost.isNotBlank()) {
                    sb.appendLine("      \"host\": \"${escapeJson(draft.wsHost.trim())}\"")
                }
                sb.appendLine("    }${if (draft.fragmentEnabled) "," else ""}")
            }
            TransportType.XHTTP -> {
                sb.appendLine("    \"xhttpSettings\": {")
                sb.appendLine("      \"path\": \"${escapeJson(draft.wsPath.ifBlank { "/" })}\"${if (draft.wsHost.isNotBlank()) "," else ""}")
                if (draft.wsHost.isNotBlank()) {
                    sb.appendLine("      \"host\": \"${escapeJson(draft.wsHost.trim())}\"")
                }
                sb.appendLine("    }${if (draft.fragmentEnabled) "," else ""}")
            }
            TransportType.TCP -> {
                sb.appendLine("    \"tcpSettings\": {}${if (draft.fragmentEnabled) "," else ""}")
            }
        }

        if (draft.fragmentEnabled) {
            sb.appendLine("    \"sockopt\": {")
            sb.appendLine("      \"dialerProxy\": \"fragment\"")
            sb.appendLine("    }")
        }
        sb.appendLine("  },")
        sb.appendLine("  \"mux\": {")
        sb.appendLine("    \"enabled\": ${draft.muxEnabled},")
        sb.appendLine("    \"concurrency\": ${if (draft.muxEnabled) draft.muxConcurrency else -1}")
        sb.appendLine("  }")
        sb.append("}")
        return sb.toString()
    }

    fun parseShareUri(rawUri: String): Result<ProxyConfigDraft> {
        val trimmed = rawUri.trim()
        val protocol = when {
            trimmed.startsWith("vless://", ignoreCase = true) -> ProxyProtocol.VLESS
            trimmed.startsWith("trojan://", ignoreCase = true) -> ProxyProtocol.TROJAN
            else -> return Result.failure(IllegalArgumentException("URI must start with vless:// or trojan://"))
        }

        return try {
            val withoutScheme = trimmed.substringAfter("://")
            val hashIdx = withoutScheme.indexOf('#')
            val remark = if (hashIdx >= 0) {
                urlDecode(withoutScheme.substring(hashIdx + 1))
            } else {
                "${protocol.label}-Imported"
            }
            val beforeHash = if (hashIdx >= 0) withoutScheme.substring(0, hashIdx) else withoutScheme

            val queryIdx = beforeHash.indexOf('?')
            val queryStr = if (queryIdx >= 0) beforeHash.substring(queryIdx + 1) else ""
            val authority = if (queryIdx >= 0) beforeHash.substring(0, queryIdx) else beforeHash

            val atIdx = authority.lastIndexOf('@')
            if (atIdx <= 0) {
                return Result.failure(IllegalArgumentException("Missing user credential (@) in URI"))
            }
            val userPart = urlDecode(authority.substring(0, atIdx))
            val hostPort = authority.substring(atIdx + 1)

            val (host, port) = if (hostPort.startsWith("[")) {
                val closeBracket = hostPort.indexOf(']')
                val ipv6Host = if (closeBracket > 0) hostPort.substring(1, closeBracket) else hostPort
                val afterBracket = if (closeBracket > 0) hostPort.substring(closeBracket + 1) else ""
                val p = afterBracket.removePrefix(":").ifBlank { "443" }
                ipv6Host to p
            } else {
                val colonIdx = hostPort.lastIndexOf(':')
                if (colonIdx > 0) {
                    hostPort.substring(0, colonIdx) to hostPort.substring(colonIdx + 1).ifBlank { "443" }
                } else {
                    hostPort to "443"
                }
            }

            val params = queryStr.split("&")
                .mapNotNull { pair ->
                    val eqIdx = pair.indexOf('=')
                    if (eqIdx > 0) {
                        urlDecode(pair.substring(0, eqIdx)) to urlDecode(pair.substring(eqIdx + 1))
                    } else null
                }
                .toMap()

            val transport = TransportType.fromWire(params["type"])
            val security = SecurityType.fromWire(params["security"])

            Result.success(
                ProxyConfigDraft(
                    protocol = protocol,
                    remark = remark.ifBlank { "${protocol.label}-Node" },
                    address = host,
                    port = port,
                    uuid = if (protocol == ProxyProtocol.VLESS) userPart else generateUuid(),
                    trojanPassword = if (protocol == ProxyProtocol.TROJAN) userPart else generatePassword(18),
                    flow = params["flow"] ?: "none",
                    transport = transport,
                    wsPath = params["path"] ?: "/ws",
                    wsHost = params["host"] ?: "",
                    grpcServiceName = params["serviceName"] ?: "grpc",
                    grpcMode = params["mode"] ?: "gun",
                    security = security,
                    sni = params["sni"] ?: host,
                    fingerprint = params["fp"] ?: "chrome",
                    alpn = params["alpn"] ?: "h2,http/1.1",
                    allowInsecure = params["allowInsecure"] == "1" || params["allowInsecure"] == "true",
                    realityPublicKey = params["pbk"] ?: "",
                    realityShortId = params["sid"] ?: "",
                    realitySpiderX = params["spx"] ?: "/"
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid URI format: ${e.message}"))
        }
    }

    private fun formatHostForUri(host: String): String {
        return if (host.contains(":") && !host.startsWith("[")) "[$host]" else host
    }

    private fun urlEncode(value: String): String {
        return URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    }

    private fun urlDecode(value: String): String {
        return try {
            URLDecoder.decode(value, "UTF-8")
        } catch (_: Exception) {
            value
        }
    }

    private fun escapeJson(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
    }
}

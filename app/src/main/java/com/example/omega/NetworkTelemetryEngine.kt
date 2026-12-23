package com.example.omega

import android.net.TrafficStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Proxy
import java.net.Socket
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToLong

data class LatencyProbeResult(
    val avgMs: Long?,
    val jitterMs: Long?,
    val packetLossPct: Double,
    val dnsMs: Long?,
    val error: String? = null
)

data class EgressProbeResult(
    val ip: String?,
    val viaProxy: Boolean,
    val elapsedMs: Long,
    val error: String? = null
)

object NetworkTelemetryEngine {

    suspend fun measureTcpLatency(
        host: String,
        port: Int,
        samples: Int = 3,
        timeoutMs: Int = 2500
    ): LatencyProbeResult = withContext(Dispatchers.IO) {
        val cleanHost = host.trim()
        if (cleanHost.isEmpty() || port !in 1..65535) {
            return@withContext LatencyProbeResult(null, null, 100.0, null, "Invalid host or port")
        }

        // Measure DNS resolution separately
        val dnsStart = System.nanoTime()
        val resolvedAddress: InetAddress? = try {
            InetAddress.getByName(cleanHost)
        } catch (e: Exception) {
            return@withContext LatencyProbeResult(null, null, 100.0, null, "DNS failed: ${e.message}")
        }
        val dnsMs = ((System.nanoTime() - dnsStart) / 1_000_000.0).roundToLong().coerceAtLeast(1L)

        val rtts = mutableListOf<Long>()
        var failures = 0
        val count = samples.coerceIn(1, 5)

        repeat(count) {
            val socket = Socket()
            try {
                val start = System.nanoTime()
                socket.connect(InetSocketAddress(resolvedAddress, port), timeoutMs)
                val elapsed = ((System.nanoTime() - start) / 1_000_000.0).roundToLong().coerceAtLeast(1L)
                rtts.add(elapsed)
            } catch (_: Exception) {
                failures++
            } finally {
                try {
                    socket.close()
                } catch (_: Exception) {
                }
            }
        }

        val lossPct = (failures.toDouble() / count.toDouble()) * 100.0
        if (rtts.isEmpty()) {
            return@withContext LatencyProbeResult(null, null, lossPct, dnsMs, "Host unreachable")
        }

        val avg = rtts.average().roundToLong()
        val jitter = if (rtts.size > 1) {
            rtts.zipWithNext { a, b -> abs(b - a) }.average().roundToLong()
        } else {
            0L
        }

        LatencyProbeResult(
            avgMs = avg,
            jitterMs = jitter,
            packetLossPct = lossPct,
            dnsMs = dnsMs
        )
    }

    suspend fun verifyPublicEgressIp(
        proxyHost: String? = null,
        proxyPort: Int? = null,
        proxyType: ProxyProtocolType = ProxyProtocolType.SOCKS5
    ): EgressProbeResult = withContext(Dispatchers.IO) {
        val useProxy = !proxyHost.isNullOrBlank() && proxyPort != null && proxyPort in 1..65535
        val builder = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)

        if (useProxy) {
            val javaProxyType = when (proxyType) {
                ProxyProtocolType.SOCKS5 -> Proxy.Type.SOCKS
                ProxyProtocolType.HTTP_CONNECT, ProxyProtocolType.SHADOWSOCKS -> Proxy.Type.HTTP
            }
            builder.proxy(Proxy(javaProxyType, InetSocketAddress(proxyHost!!.trim(), proxyPort!!)))
        }

        val client = builder.build()
        val start = System.nanoTime()
        try {
            val request = Request.Builder()
                .url("https://api.ipify.org?format=json")
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                val elapsed = ((System.nanoTime() - start) / 1_000_000.0).roundToLong()
                if (!response.isSuccessful) {
                    return@withContext EgressProbeResult(
                        ip = null,
                        viaProxy = useProxy,
                        elapsedMs = elapsed,
                        error = "IP check returned HTTP ${response.code}"
                    )
                }
                val body = response.body?.string().orEmpty()
                val ip = JSONObject(body).optString("ip").takeIf { it.isNotBlank() }
                if (ip == null) {
                    EgressProbeResult(null, useProxy, elapsed, "Empty IP response")
                } else {
                    EgressProbeResult(ip, useProxy, elapsed)
                }
            }
        } catch (e: Exception) {
            val elapsed = ((System.nanoTime() - start) / 1_000_000.0).roundToLong()
            EgressProbeResult(
                ip = null,
                viaProxy = useProxy,
                elapsedMs = elapsed,
                error = e.message ?: "Egress IP check failed"
            )
        }
    }

    fun hasGlobalIpv6Address(): Boolean {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return false
            for (nif in interfaces) {
                if (!nif.isUp || nif.isLoopback) continue
                for (addr in nif.inetAddresses) {
                    if (addr is Inet6Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress && !addr.isSiteLocalAddress) {
                        return true
                    }
                }
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    fun buildWireGuardTemplate(node: OmegaServerNode, privateKeyPlaceholder: String = "<YOUR_PRIVATE_KEY>"): String {
        val pubKey = node.wgPublicKey.ifBlank { "<SERVER_PUBLIC_KEY>" }
        val endpoint = "${node.host.ifBlank { "<SERVER_HOST>" }}:${node.port}"
        return """[Interface]
PrivateKey = $privateKeyPlaceholder
Address = ${node.wgClientAddress.ifBlank { "10.8.0.2/32" }}
DNS = ${node.dnsServer.ifBlank { "1.1.1.1" }}
MTU = 1420

[Peer]
PublicKey = $pubKey
AllowedIPs = ${node.wgAllowedIps.ifBlank { "0.0.0.0/0" }}
Endpoint = $endpoint
PersistentKeepalive = 25""".trimIndent()
    }

    fun buildOpenVpnTemplate(node: OmegaServerNode): String {
        return """client
dev tun
proto udp
remote ${node.host.ifBlank { "<SERVER_HOST>" }} ${node.port}
resolv-retry infinite
nobind
persist-key
persist-tun
remote-cert-tls server
cipher AES-256-GCM
auth SHA256
dhcp-option DNS ${node.dnsServer.ifBlank { "1.1.1.1" }}
verb 3
<ca>
# Paste your server CA certificate here
</ca>""".trimIndent()
    }
}

class DeviceTrafficMonitor {
    private var lastTx: Long = readTotalTx()
    private var lastRx: Long = readTotalRx()
    private var lastTimeMs: Long = System.currentTimeMillis()
    private var baselineTx: Long = lastTx
    private var baselineRx: Long = lastRx

    fun resetSessionBaseline() {
        baselineTx = readTotalTx()
        baselineRx = readTotalRx()
        lastTx = baselineTx
        lastRx = baselineRx
        lastTimeMs = System.currentTimeMillis()
    }

    fun sample(): Triple<Long, Long, Pair<Long, Long>> {
        val now = System.currentTimeMillis()
        val curTx = readTotalTx()
        val curRx = readTotalRx()
        val dtSec = ((now - lastTimeMs).coerceAtLeast(250L)) / 1000.0
        val upRate = if (curTx >= lastTx) ((curTx - lastTx) / dtSec).roundToLong() else 0L
        val downRate = if (curRx >= lastRx) ((curRx - lastRx) / dtSec).roundToLong() else 0L
        lastTx = curTx
        lastRx = curRx
        lastTimeMs = now
        val sessionTx = (curTx - baselineTx).coerceAtLeast(0L)
        val sessionRx = (curRx - baselineRx).coerceAtLeast(0L)
        return Triple(upRate, downRate, sessionTx to sessionRx)
    }

    private fun readTotalTx(): Long {
        val v = TrafficStats.getTotalTxBytes()
        return if (v == TrafficStats.UNSUPPORTED.toLong()) 0L else v
    }

    private fun readTotalRx(): Long {
        val v = TrafficStats.getTotalRxBytes()
        return if (v == TrafficStats.UNSUPPORTED.toLong()) 0L else v
    }
}

fun formatBytesPerSec(bytesPerSec: Long): String {
    return when {
        bytesPerSec >= 1_048_576L -> String.format("%.1f MB/s", bytesPerSec / 1_048_576.0)
        bytesPerSec >= 1_024L -> String.format("%.0f KB/s", bytesPerSec / 1_024.0)
        else -> "$bytesPerSec B/s"
    }
}

fun formatTotalBytes(bytes: Long): String {
    return when {
        bytes >= 1_073_741_824L -> String.format("%.2f GB", bytes / 1_073_741_824.0)
        bytes >= 1_048_576L -> String.format("%.1f MB", bytes / 1_048_576.0)
        bytes >= 1_024L -> String.format("%.0f KB", bytes / 1_024.0)
        else -> "$bytes B"
    }
}

fun formatDurationClock(totalSeconds: Long): String {
    val s = totalSeconds.coerceAtLeast(0L)
    val h = s / 3600L
    val m = (s % 3600L) / 60L
    val sec = s % 60L
    return String.format("%02d:%02d:%02d", h, m, sec)
}

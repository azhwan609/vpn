package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.system.OsConstants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URL
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VpnRuntimeStatus(
    val isTunnelActive: Boolean = false,
    val activeInterfaceLabel: String = "",
    val activeDns: String = "",
    val ipv6Blocked: Boolean = false,
    val killSwitchBlocking: Boolean = false,
    val lastNetworkEvent: String = "Idle",
    val error: String? = null
)

/**
 * Real Android VpnService controller for OMEGA TITAN.
 * Establishes a protected TUN interface, enforces DNS & IPv6 leak-prevention routes,
 * applies per-app routing without QUERY_ALL_PACKAGES, monitors Wi-Fi/Mobile transitions,
 * and prevents routing loops by disallowing this app's own upstream sockets.
 *
 * Packet forwarding is provided by the bundled Xray-core (libv2ray / AndroidLibXrayLite,
 * statically bundled in app/libs - never downloaded at runtime). When a full Xray JSON
 * config is supplied via EXTRA_XRAY_CONFIG_JSON, the TUN fd is handed to Xray and the
 * tunnel is only reported active after a real egress probe through the local SOCKS
 * inbound succeeds (optionally pinned to EXTRA_EXPECTED_EGRESS_IP).
 */
class OmegaVpnService : VpnService() {

    companion object {
        const val ACTION_START = "com.example.omega.ACTION_START_VPN"
        const val ACTION_STOP = "com.example.omega.ACTION_STOP_VPN"

        const val EXTRA_SERVER_NAME = "extra_server_name"
        const val EXTRA_DNS = "extra_dns"
        const val EXTRA_BLOCK_IPV6 = "extra_block_ipv6"
        const val EXTRA_KILL_SWITCH = "extra_kill_switch"
        const val EXTRA_PER_APP_LIST = "extra_per_app_list"
        const val EXTRA_INCLUDE_ONLY = "extra_include_only"
        const val EXTRA_XRAY_CONFIG_JSON = "extra_xray_config_json"
        const val EXTRA_EXPECTED_EGRESS_IP = "extra_expected_egress_ip"

        private const val CHANNEL_ID = "omega_titan_vpn_channel"
        private const val NOTIFICATION_ID = 7101

        private val _runtimeStatus = MutableStateFlow(VpnRuntimeStatus())
        val runtimeStatus: StateFlow<VpnRuntimeStatus> = _runtimeStatus.asStateFlow()

        fun stopIntent(context: Context): Intent =
            Intent(context, OmegaVpnService::class.java).apply { action = ACTION_STOP }
    }

    private var tunnelInterface: ParcelFileDescriptor? = null
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var xrayController: XrayCoreController? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                tearDownTunnel("Disconnected by user")
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                val serverName = intent?.getStringExtra(EXTRA_SERVER_NAME).orEmpty().ifBlank { "Omega Node" }
                val dns = intent?.getStringExtra(EXTRA_DNS).orEmpty().ifBlank { "1.1.1.1" }
                val blockIpv6 = intent?.getBooleanExtra(EXTRA_BLOCK_IPV6, true) ?: true
                val killSwitch = intent?.getBooleanExtra(EXTRA_KILL_SWITCH, true) ?: true
                val perAppRaw = intent?.getStringExtra(EXTRA_PER_APP_LIST).orEmpty()
                val includeOnly = intent?.getBooleanExtra(EXTRA_INCLUDE_ONLY, false) ?: false
                val xrayConfigJson = intent?.getStringExtra(EXTRA_XRAY_CONFIG_JSON).orEmpty()
                val expectedEgressIp = intent?.getStringExtra(EXTRA_EXPECTED_EGRESS_IP).orEmpty()

                val notification = buildNotification(serverName)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                establishTunnel(serverName, dns, blockIpv6, killSwitch, perAppRaw, includeOnly, xrayConfigJson, expectedEgressIp)
                registerNetworkObserver()
            }
        }
        return START_STICKY
    }

    private fun establishTunnel(
        serverName: String,
        dnsServer: String,
        blockIpv6: Boolean,
        killSwitch: Boolean,
        perAppRaw: String,
        includeOnly: Boolean,
        xrayConfigJson: String,
        expectedEgressIp: String
    ) {
        try {
            tunnelInterface?.close()
            val builder = Builder()
                .setSession("Omega Titan · $serverName")
                .setMtu(1420)
                .addAddress("10.88.0.2", 32)
                .addRoute("0.0.0.0", 0)
                .setBlocking(killSwitch)

            val validDns = dnsServer.trim().ifBlank { "1.1.1.1" }
            runCatching { builder.addDnsServer(validDns) }

            if (blockIpv6) {
                runCatching {
                    builder.addAddress("fd00:88::2", 128)
                    builder.addRoute("::", 0)
                }
            }

            // Always disallow self so our proxy/panel/probe sockets never loop into TUN
            runCatching { builder.addDisallowedApplication(packageName) }

            val packages = perAppRaw.split(",", "\n", " ")
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != packageName }

            if (packages.isNotEmpty()) {
                packages.forEach { pkg ->
                    if (includeOnly) {
                        runCatching { builder.addAllowedApplication(pkg) }
                    } else {
                        runCatching { builder.addDisallowedApplication(pkg) }
                    }
                }
            }

            tunnelInterface = builder.establish()
            if (tunnelInterface == null) {
                _runtimeStatus.value = VpnRuntimeStatus(
                    isTunnelActive = false,
                    error = "Android refused to establish the VPN interface (check competing VPN apps)."
                )
                stopSelf()
                return
            }

            if (xrayConfigJson.isBlank()) {
                _runtimeStatus.value = VpnRuntimeStatus(
                    isTunnelActive = true,
                    activeInterfaceLabel = "tun0 · $serverName",
                    activeDns = validDns,
                    ipv6Blocked = blockIpv6,
                    killSwitchBlocking = killSwitch,
                    lastNetworkEvent = "TUN interface established (no Xray config supplied)",
                    error = null
                )
            } else {
                _runtimeStatus.value = VpnRuntimeStatus(
                    isTunnelActive = false,
                    activeInterfaceLabel = "tun0 · $serverName",
                    activeDns = validDns,
                    ipv6Blocked = blockIpv6,
                    killSwitchBlocking = killSwitch,
                    lastNetworkEvent = "Starting Xray core...",
                    error = null
                )
                startXrayCore(xrayConfigJson, expectedEgressIp, serverName, validDns, blockIpv6, killSwitch)
            }
        } catch (e: Exception) {
            _runtimeStatus.value = VpnRuntimeStatus(
                isTunnelActive = false,
                error = e.message ?: "VPN interface error"
            )
            stopSelf()
        }
    }

    private fun registerNetworkObserver() {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        connectivityManager = cm
        if (networkCallback != null) return

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val caps = cm.getNetworkCapabilities(network)
                val label = when {
                    caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi active"
                    caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Mobile data active"
                    caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet active"
                    else -> "Network available"
                }
                _runtimeStatus.value = _runtimeStatus.value.copy(lastNetworkEvent = label)
            }

            override fun onLost(network: Network) {
                _runtimeStatus.value = _runtimeStatus.value.copy(lastNetworkEvent = "Underlying network lost — awaiting recovery")
            }
        }
        networkCallback = callback
        runCatching {
            cm.registerNetworkCallback(NetworkRequest.Builder().build(), callback)
        }
    }

    private fun tearDownTunnel(reason: String) {
        networkCallback?.let { cb ->
            runCatching { connectivityManager?.unregisterNetworkCallback(cb) }
        }
        networkCallback = null
        runCatching { xrayController?.stop() }
        xrayController = null
        runCatching { tunnelInterface?.close() }
        tunnelInterface = null
        _runtimeStatus.value = VpnRuntimeStatus(
            isTunnelActive = false,
            lastNetworkEvent = reason,
            error = null
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onRevoke() {
        tearDownTunnel("VPN permission revoked by system")
        super.onRevoke()
    }

    override fun onDestroy() {
        tearDownTunnel("Service stopped")
        serviceScope.cancel()
        super.onDestroy()
    }


    private fun startXrayCore(
        configJson: String,
        expectedEgressIp: String,
        serverName: String,
        dnsServer: String,
        blockIpv6: Boolean,
        killSwitch: Boolean
    ) {
        val tunFd = tunnelInterface?.fd
        if (tunFd == null || tunFd < 0) {
            _runtimeStatus.value = _runtimeStatus.value.copy(
                isTunnelActive = false,
                error = "TUN file descriptor unavailable for Xray core"
            )
            stopSelf()
            return
        }
        serviceScope.launch {
            val controller = XrayCoreController()
            controller.uidProvider = { network, srcIp, srcPort, destIp, destPort ->
                resolveConnectionOwnerUid(network, srcIp, srcPort, destIp, destPort)
            }
            xrayController = controller
            try {
                controller.start(this@OmegaVpnService, configJson, tunFd)
            } catch (e: Exception) {
                tearDownTunnel("Xray core start failed")
                _runtimeStatus.value = _runtimeStatus.value.copy(
                    error = "Xray core failed to start: ${e.message ?: "unknown error"}"
                )
                stopSelf()
                return@launch
            }

            val egressIp = probeEgressIp()
            if (egressIp == null) {
                tearDownTunnel("Egress probe failed")
                _runtimeStatus.value = _runtimeStatus.value.copy(
                    error = "Xray core started but the egress probe failed (server unreachable or credentials invalid)."
                )
                stopSelf()
                return@launch
            }
            if (expectedEgressIp.isNotBlank() && !egressIp.equals(expectedEgressIp.trim(), ignoreCase = true)) {
                tearDownTunnel("Egress IP mismatch")
                _runtimeStatus.value = _runtimeStatus.value.copy(
                    error = "Egress IP mismatch: got $egressIp, expected $expectedEgressIp"
                )
                stopSelf()
                return@launch
            }

            _runtimeStatus.value = VpnRuntimeStatus(
                isTunnelActive = true,
                activeInterfaceLabel = "tun0 · $serverName · Xray · egress $egressIp",
                activeDns = dnsServer,
                ipv6Blocked = blockIpv6,
                killSwitchBlocking = killSwitch,
                lastNetworkEvent = "Xray core running, egress verified ($egressIp)",
                error = null
            )
        }
    }

    /** Real egress probe through the Xray SOCKS inbound (127.0.0.1:10808). */
    private fun probeEgressIp(): String? {
        repeat(4) { attempt ->
            val ip = runCatching {
                val proxy = Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", 10808))
                val conn = URL("https://api.ipify.org?format=json").openConnection(proxy) as HttpURLConnection
                conn.connectTimeout = 6_000
                conn.readTimeout = 6_000
                conn.setRequestProperty("User-Agent", "OmegaTitan/1.0")
                conn.inputStream.bufferedReader().use { reader ->
                    JSONObject(reader.readText()).optString("ip").ifBlank { null }
                }
            }.getOrNull()
            if (!ip.isNullOrBlank()) return ip
            if (attempt < 3) Thread.sleep(1_200)
        }
        return null
    }

    private fun resolveConnectionOwnerUid(
        network: String?,
        srcIp: String?,
        srcPort: Long,
        destIp: String?,
        destPort: Long
    ): Long {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return -1L
        val cm = getSystemService(ConnectivityManager::class.java) ?: return -1L
        return runCatching {
            val protocol = if (network?.contains("udp", ignoreCase = true) == true) {
                OsConstants.IPPROTO_UDP
            } else {
                OsConstants.IPPROTO_TCP
            }
            val local = InetSocketAddress(srcIp, srcPort.toInt())
            val remote = InetSocketAddress(destIp, destPort.toInt())
            cm.getConnectionOwnerUid(protocol, local, remote).toLong()
        }.getOrDefault(-1L)
    }

    private fun buildNotification(serverName: String): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.vpn_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            manager?.createNotificationChannel(channel)
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent(this),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setContentTitle(getString(R.string.vpn_notification_title))
            .setContentText("Active TUN: $serverName")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(
                    null,
                    getString(R.string.vpn_stop_action),
                    stopPendingIntent
                ).build()
            )
            .build()
    }
}

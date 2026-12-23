package com.example.vpn

import android.content.Context
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController
import libv2ray.Libv2ray
import libv2ray.ProcessFinder
import java.io.File

/**
 * Thin, lifecycle-safe wrapper around the bundled libv2ray (AndroidLibXrayLite v26.12.11)
 * Xray-core. The AAR is bundled statically in app/libs (verified SHA-256, see app/libs/README.md);
 * no native code or config is ever downloaded at runtime.
 *
 * Loop prevention: OmegaVpnService always calls addDisallowedApplication(packageName), so
 * sockets owned by this app (including Xray's own upstream dials) never re-enter the TUN
 * interface. The registered [ProcessFinder] additionally lets the core resolve the owning
 * UID per connection (used by the Android routing rules inside Xray).
 */
class XrayCoreController {

    private var controller: CoreController? = null

    @Volatile
    var lastCoreStatus: String = ""
        private set

    /** Set by the VPN service: resolves (network, srcIP, srcPort, destIP, destPort) -> UID or -1. */
    var uidProvider: ((String?, String?, Long, String?, Long) -> Long)? = null

    private val callback = object : CoreCallbackHandler {
        override fun startup(): Long = 0L
        override fun shutdown(): Long = 0L
        override fun onEmitStatus(code: Long, msg: String?): Long {
            if (!msg.isNullOrBlank()) lastCoreStatus = msg
            return 0L
        }
    }

    private val processFinder = object : ProcessFinder {
        override fun findProcessByConnection(
            network: String?,
            srcIP: String?,
            srcPort: Long,
            destIP: String?,
            destPort: Long
        ): Long = uidProvider?.invoke(network, srcIP, srcPort, destIP, destPort) ?: -1L
    }

    @Synchronized
    fun start(context: Context, configJson: String, tunFd: Int) {
        stop()
        val envDir = File(context.filesDir, "xray-env").apply { mkdirs() }
        copyGeoAssets(context, envDir)
        synchronized(envLock) {
            if (!envReady) {
                Libv2ray.initCoreEnv(envDir.absolutePath, "")
                envReady = true
            }
        }
        val core = Libv2ray.newCoreController(callback)
        core.registerProcessFinder(processFinder)
        controller = core
        core.startLoop(configJson, tunFd)
    }

    @Synchronized
    fun stop() {
        runCatching { controller?.stopLoop() }
        controller = null
    }

    fun isRunning(): Boolean =
        runCatching { controller?.isRunning == true }.getOrDefault(false)

    /** Real RTT probe through the running core (SOCKS path), -1 on failure. */
    fun measureDelay(url: String = "https://www.gstatic.com/generate_204"): Long =
        runCatching { controller?.measureDelay(url) ?: -1L }.getOrDefault(-1L)

    private fun copyGeoAssets(context: Context, envDir: File) {
        for (name in listOf("geoip.dat", "geosite.dat")) {
            val out = File(envDir, name)
            if (!out.exists() || out.length() == 0L) {
                runCatching {
                    context.assets.open(name).use { input ->
                        out.outputStream().use { output -> input.copyTo(output) }
                    }
                }
            }
        }
    }

    companion object {
        private val envLock = Any()
        @Volatile
        private var envReady = false
    }
}

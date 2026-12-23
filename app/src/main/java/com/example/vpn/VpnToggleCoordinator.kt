package com.example.vpn

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.ProxyConfigEngine
import com.example.data.XrayConfigBuilder
import com.example.omega.OmegaServerNode
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Shared one-tap VPN toggle used by the floating accessibility ball.
 *
 * It reuses the exact same persisted nodes (`shiwa_prefs` / `omega_server_nodes`)
 * and the exact same Xray config builder + [OmegaVpnService] that the in-app
 * power button uses, so the floating ball can never drift from the app UI:
 * first saved node = active node, same defaults (DNS 1.1.1.1 fallback,
 * IPv6 leak block, kill switch) unless the node itself carries a DNS server.
 */
object VpnToggleCoordinator {

    private const val PREFS_NAME = "shiwa_prefs"
    private const val NODES_KEY = "omega_server_nodes"

    sealed interface StartResult {
        data class Started(val nodeName: String) : StartResult
        data object NoNode : StartResult
        data object InvalidNode : StartResult
        data class Failed(val message: String) : StartResult
    }

    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val nodeListType = Types.newParameterizedType(List::class.java, OmegaServerNode::class.java)
    private val nodeListAdapter = moshi.adapter<List<OmegaServerNode>>(nodeListType)

    fun isTunnelActive(): Boolean = OmegaVpnService.runtimeStatus.value.isTunnelActive

    fun loadNodes(context: Context): List<OmegaServerNode> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(NODES_KEY, null)
            ?: return emptyList()
        return try {
            nodeListAdapter.fromJson(raw) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Same selection rule as the dashboard after a fresh app start: first saved node. */
    fun activeNode(context: Context): OmegaServerNode? = loadNodes(context).firstOrNull()

    fun needsVpnPermission(context: Context): Boolean =
        VpnService.prepare(context.applicationContext) != null

    fun start(context: Context): StartResult {
        val appContext = context.applicationContext
        val node = activeNode(appContext) ?: return StartResult.NoNode
        val draft = node.shareUri.takeIf { it.isNotBlank() }
            ?.let { uri -> ProxyConfigEngine.parseShareUri(uri).getOrNull() }
            ?: return StartResult.InvalidNode

        val xrayJson = runCatching {
            XrayConfigBuilder.buildFullConfig(
                draft = draft,
                options = XrayConfigBuilder.Options(
                    dnsServer = node.dnsServer.ifBlank { "1.1.1.1" },
                    blockIpv6 = true
                )
            )
        }.getOrElse { error ->
            return StartResult.Failed(error.message ?: "Could not build Xray config")
        }

        val startIntent = Intent(appContext, OmegaVpnService::class.java).apply {
            action = OmegaVpnService.ACTION_START
            putExtra(OmegaVpnService.EXTRA_SERVER_NAME, node.name)
            putExtra(OmegaVpnService.EXTRA_DNS, node.dnsServer.ifBlank { "1.1.1.1" })
            putExtra(OmegaVpnService.EXTRA_BLOCK_IPV6, true)
            putExtra(OmegaVpnService.EXTRA_KILL_SWITCH, true)
            putExtra(OmegaVpnService.EXTRA_PER_APP_LIST, "")
            putExtra(OmegaVpnService.EXTRA_INCLUDE_ONLY, false)
            putExtra(OmegaVpnService.EXTRA_XRAY_CONFIG_JSON, xrayJson)
            putExtra(OmegaVpnService.EXTRA_EXPECTED_EGRESS_IP, node.expectedStaticIp)
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(appContext, startIntent)
            } else {
                appContext.startService(startIntent)
            }
            StartResult.Started(node.name)
        } catch (e: Exception) {
            StartResult.Failed(e.message ?: "Could not start VPN service")
        }
    }

    fun stop(context: Context) {
        runCatching {
            context.applicationContext.startService(OmegaVpnService.stopIntent(context.applicationContext))
        }
    }
}

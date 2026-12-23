package com.example.accessibility

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.example.vpn.VpnToggleCoordinator

/**
 * Transparent trampoline used ONLY for the two cases a background service cannot do:
 * Android's one-time VPN consent dialog, and a foreground-service start rejected by
 * Android 12+ background limits. It never opens the main VPN page: in every path it
 * either starts/stops the tunnel or shows a short Toast and finishes.
 */
class VpnToggleActivity : ComponentActivity() {

    private val vpnPrepareLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            startVpn()
        } else {
            Toast.makeText(this, "VPN permission denied", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        when {
            VpnToggleCoordinator.isTunnelActive() -> {
                VpnToggleCoordinator.stop(this)
                Toast.makeText(this, "Omega VPN disconnected", Toast.LENGTH_SHORT).show()
                finish()
            }
            VpnToggleCoordinator.activeNode(this) == null -> {
                // Never open the VPN page from the ball: just explain and disappear.
                Toast.makeText(
                    this,
                    "Open Shiwa VPN once and save your Turbo config, then the ball works alone",
                    Toast.LENGTH_LONG
                ).show()
                finish()
            }
            else -> {
                val prepareIntent = VpnService.prepare(this)
                if (prepareIntent != null) {
                    vpnPrepareLauncher.launch(prepareIntent)
                } else {
                    startVpn()
                }
            }
        }
    }

    private fun startVpn() {
        when (val result = VpnToggleCoordinator.start(this)) {
            is VpnToggleCoordinator.StartResult.Started ->
                Toast.makeText(this, "Connecting: ${result.nodeName}", Toast.LENGTH_SHORT).show()
            VpnToggleCoordinator.StartResult.NoNode ->
                Toast.makeText(this, "No VPN node saved yet", Toast.LENGTH_SHORT).show()
            VpnToggleCoordinator.StartResult.InvalidNode ->
                Toast.makeText(
                    this,
                    "Saved node has no valid VLESS/Trojan link. Open the app and save Turbo again",
                    Toast.LENGTH_LONG
                ).show()
            is VpnToggleCoordinator.StartResult.Failed ->
                Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
        }
        finish()
    }
}

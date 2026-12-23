package com.example.accessibility

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.example.MainActivity
import com.example.vpn.VpnToggleCoordinator

/**
 * Transparent trampoline used by the floating ball.
 *
 * - VPN already on  -> disconnects and finishes.
 * - VPN off + consent already granted -> starts the tunnel and finishes.
 * - VPN off + consent missing -> shows Android's system VPN consent dialog
 *   (only an Activity can do this); on approval it starts, on denial it exits.
 * - No node saved yet -> opens the main app so the user can sync/pull nodes first.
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
                Toast.makeText(
                    this,
                    "Open Omega Titan and Pull nodes first, then the ball can connect you",
                    Toast.LENGTH_LONG
                ).show()
                startActivity(
                    Intent(this, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                )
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
                    "Saved node has no valid VLESS/Trojan link. Open the app and Pull again",
                    Toast.LENGTH_LONG
                ).show()
            is VpnToggleCoordinator.StartResult.Failed ->
                Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
        }
        finish()
    }
}

package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.omega.OmegaConnectionState
import com.example.omega.OperatingMode
import com.example.ui.omega.OmegaAmbientBackground
import com.example.ui.omega.OmegaDashboardScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.ShiwaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MyApplicationTheme { ShiwaApp() } }
    }
}

/**
 * Single-page Turbo app. There is deliberately no drawer, no bottom navigation and no
 * second screen: the preserved dashboard is the whole app. Server/MTProxy setup lives in
 * a dialog on that same page.
 */
@Composable
fun ShiwaApp(viewModel: ShiwaViewModel = viewModel()) {
    val context = LocalContext.current
    val operatingMode by viewModel.operatingMode.collectAsStateWithLifecycle()
    val serverNodes by viewModel.serverNodes.collectAsStateWithLifecycle()
    val activeNodeId by viewModel.activeNodeId.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val mtProxyLink by viewModel.mtProxyLink.collectAsStateWithLifecycle()
    val mtProxyActivationPending by viewModel.mtProxyActivationPending.collectAsStateWithLifecycle()
    val activeNode = remember(serverNodes, activeNodeId) {
        serverNodes.firstOrNull { it.id == activeNodeId } ?: serverNodes.firstOrNull()
    }
    val vpnPrepareLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) viewModel.startVerifiedConnection(context)
        else Toast.makeText(context, "VPN permission denied", Toast.LENGTH_SHORT).show()
    }
    val launchVpnFlow: () -> Unit = {
        if (operatingMode == OperatingMode.PROXY_ONLY) {
            viewModel.startVerifiedConnection(context)
        } else {
            val prepareIntent = VpnService.prepare(context)
            if (prepareIntent != null) vpnPrepareLauncher.launch(prepareIntent)
            else viewModel.startVerifiedConnection(context)
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { launchVpnFlow() }
    val onPowerToggle: () -> Unit = {
        when (connectionState) {
            is OmegaConnectionState.Connected,
            is OmegaConnectionState.Preparing,
            is OmegaConnectionState.Connecting,
            is OmegaConnectionState.Verifying -> viewModel.disconnect(context)
            OmegaConnectionState.Disconnected,
            is OmegaConnectionState.Failed -> {
                if (activeNode == null) {
                    Toast.makeText(context, "Setup Turbo first: tap Location and paste your VPN config", Toast.LENGTH_LONG).show()
                } else if (operatingMode != OperatingMode.PROXY_ONLY &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else launchVpnFlow()
            }
        }
    }
    val onActivateMtProxy: () -> Unit = {
        val cfg = viewModel.parsedMtProxy()
        if (cfg == null) {
            Toast.makeText(context, "Set a valid MTProxy link first (tap Location)", Toast.LENGTH_SHORT).show()
        } else {
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cfg.toTelegramDeepLink())).apply { setPackage("org.telegram.messenger") }
                context.startActivity(intent)
                viewModel.markMtProxyActivated()
            }.onFailure {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(cfg.toTelegramDeepLink())))
                    viewModel.markMtProxyActivated()
                }.onFailure {
                    Toast.makeText(context, "Telegram not found: open ${cfg.toTelegramDeepLink()}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    OmegaAmbientBackground {
        Scaffold(containerColor = Color.Transparent) { innerPadding ->
            Box(Modifier.fillMaxSize().padding(innerPadding)) {
                OmegaDashboardScreen(
                    connectionState = connectionState,
                    operatingMode = operatingMode,
                    activeNode = activeNode,
                    telemetry = telemetry,
                    mtProxyLink = mtProxyLink,
                    mtProxyActivationPending = mtProxyActivationPending,
                    onPowerToggle = onPowerToggle,
                    onRunProbe = { viewModel.probeNode(activeNode) },
                    onApplyTurboSetup = { vpnUri, mtLink -> viewModel.applyTurboSetup(vpnUri, mtLink) },
                    onActivateMtProxy = onActivateMtProxy,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

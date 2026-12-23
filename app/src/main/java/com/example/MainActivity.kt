package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.provider.Settings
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.MtProxyLink
import com.example.data.ProxyConfigEngine
import com.example.data.RenderWsMint
import com.example.omega.OmegaConnectionState
import com.example.omega.OmegaServerNode
import com.example.omega.OperatingMode
import com.example.omega.SecureCredentialStore
import com.example.ui.omega.OmegaAmbientBackground
import com.example.ui.omega.OmegaDashboardScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.ShiwaViewModel
import com.example.vpn.OmegaVpnService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MyApplicationTheme { ShiwaApp() } }
    }
}

/**
 * Single-page Turbo app. The page mirrors the REAL tunnel state
 * (OmegaVpnService.runtimeStatus), including tunnels started by the floating ball.
 */
@Composable
fun ShiwaApp(viewModel: ShiwaViewModel = viewModel()) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("shiwa_prefs", Context.MODE_PRIVATE) }
    var mtProxyLink by remember { mutableStateOf(prefs.getString("turbo_mtproxy_link", "") ?: "") }
    var mtActivatedFp by remember { mutableStateOf(prefs.getString("turbo_mtproxy_activated_fp", "") ?: "") }
    val mtCfg = remember(mtProxyLink) { MtProxyLink.parse(mtProxyLink).getOrNull() }
    val mtActivationPending = mtCfg != null && mtActivatedFp != mtCfg.fingerprint()
    var floatingBallEnabled by remember { mutableStateOf(isFloatingBallEnabled(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) floatingBallEnabled = isFloatingBallEnabled(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val operatingMode by viewModel.operatingMode.collectAsStateWithLifecycle()
    val serverNodes by viewModel.serverNodes.collectAsStateWithLifecycle()
    val activeNodeId by viewModel.activeNodeId.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val vpnRuntime by OmegaVpnService.runtimeStatus.collectAsStateWithLifecycle()
    val activeNode = remember(serverNodes, activeNodeId) {
        serverNodes.firstOrNull { it.id == activeNodeId } ?: serverNodes.firstOrNull()
    }
    LaunchedEffect(Unit) { viewModel.setOperatingMode(OperatingMode.VPN_PROXY_CHAIN) }
    val vpnPrepareLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) viewModel.startVerifiedConnection(context)
        else Toast.makeText(context, "VPN permission denied", Toast.LENGTH_SHORT).show()
    }
    val launchVpnFlow: () -> Unit = {
        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) vpnPrepareLauncher.launch(prepareIntent)
        else viewModel.startVerifiedConnection(context)
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { launchVpnFlow() }
    val onMintRenderNode: suspend (String) -> Result<String> = { tokenInput ->
        val vault = SecureCredentialStore(context.applicationContext)
        val token = tokenInput.trim().ifBlank { vault.getSecret("ws_admin_token") }
        if (tokenInput.trim().isNotBlank()) vault.putSecret("ws_admin_token", token)
        RenderWsMint.mint(token)
    }
    val onPowerToggle: () -> Unit = {
        if (vpnRuntime.isTunnelActive) {
            viewModel.disconnect(context)
        } else {
            when (connectionState) {
                is OmegaConnectionState.Connected,
                is OmegaConnectionState.Preparing,
                is OmegaConnectionState.Connecting,
                is OmegaConnectionState.Verifying -> viewModel.disconnect(context)
                OmegaConnectionState.Disconnected,
                is OmegaConnectionState.Failed -> {
                    if (activeNode == null) {
                        Toast.makeText(context, "Setup Turbo first: tap Location and paste your VPN config", Toast.LENGTH_LONG).show()
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else launchVpnFlow()
                }
            }
        }
    }
    val onApplyTurboSetup: (String, String) -> Result<Unit> = { vpnUri, mtRaw ->
        runCatching {
            if (vpnUri.isNotBlank()) {
                val draft = ProxyConfigEngine.parseShareUri(vpnUri.trim()).getOrThrow()
                viewModel.importProxyUri(vpnUri.trim())
                viewModel.addServerNode(
                    OmegaServerNode(
                        name = draft.remark.ifBlank { "Turbo Node" },
                        countryCode = "XX", city = "", host = draft.address,
                        port = draft.port.toIntOrNull() ?: 443,
                        vpnProtocol = draft.protocol.name, shareUri = vpnUri.trim()
                    )
                )
            }
            if (mtRaw.isNotBlank()) {
                val cfg = MtProxyLink.parse(mtRaw.trim()).getOrThrow()
                prefs.edit().putString("turbo_mtproxy_link", cfg.toTelegramDeepLink()).apply()
                mtProxyLink = cfg.toTelegramDeepLink()
            }
            viewModel.setOperatingMode(OperatingMode.VPN_PROXY_CHAIN)
        }
    }
    val onActivateMtProxy: () -> Unit = {
        if (mtCfg == null) {
            Toast.makeText(context, "Set a valid MTProxy link first (tap Location)", Toast.LENGTH_SHORT).show()
        } else {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mtCfg.toTelegramDeepLink())).apply { setPackage("org.telegram.messenger") })
            }.recoverCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mtCfg.toTelegramDeepLink())))
            }.onSuccess {
                prefs.edit().putString("turbo_mtproxy_activated_fp", mtCfg.fingerprint()).apply()
                mtActivatedFp = mtCfg.fingerprint()
            }.onFailure {
                Toast.makeText(context, "Telegram not found: open " + mtCfg.toTelegramDeepLink(), Toast.LENGTH_LONG).show()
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
                    mtProxyActivationPending = mtActivationPending,
                    onPowerToggle = onPowerToggle,
                    onRunProbe = { viewModel.probeNode(activeNode) },
                    onApplyTurboSetup = onApplyTurboSetup,
                    onActivateMtProxy = onActivateMtProxy,
                    floatingBallEnabled = floatingBallEnabled,
                    onOpenFloatingBallSettings = {
                        runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                    },
                    tunnelActive = vpnRuntime.isTunnelActive,
                    onMintRenderNode = onMintRenderNode,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/** True when Settings > Accessibility > Installed apps > Omega VPN floating ball is on. */
private fun isFloatingBallEnabled(context: Context): Boolean {
    val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
    return enabled.split(':').any { it.contains(context.packageName) && it.contains("OmegaAccessibilityService") }
}

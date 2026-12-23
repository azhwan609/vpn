package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.NavSection
import com.example.data.ProxyConfigEngine
import com.example.omega.OmegaConnectionState
import com.example.omega.OperatingMode
import com.example.ui.components.SettingsDialog
import com.example.ui.components.ShiwaDrawer
import com.example.ui.omega.OmegaAmbientBackground
import com.example.ui.omega.OmegaSideRail
import com.example.ui.omega.OmegaTopHeaderBar
import com.example.ui.omega.OmegaDashboardScreen
import com.example.ui.omega.OmegaServersScreen
import com.example.ui.omega.OmegaValidationScreen
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.AiVipScreen
import com.example.ui.screens.CommandConsoleScreen
import com.example.ui.screens.ContentStudioScreen
import com.example.ui.screens.ConvertToLinkScreen
import com.example.ui.screens.CreatorDashboardScreen
import com.example.ui.screens.ProxyConfigPanelScreen
import com.example.ui.screens.ThreadsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.OmegaGlassCardSoft
import com.example.ui.theme.OmegaLavenderGlow
import com.example.ui.theme.OmegaTextMuted
import com.example.ui.theme.OmegaTextPrimary
import com.example.ui.theme.OmegaViolet
import com.example.ui.theme.OmegaVioletBright
import com.example.viewmodel.ShiwaViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                ShiwaApp()
            }
        }
    }
}

@Composable
fun ShiwaApp(viewModel: ShiwaViewModel = viewModel()) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val currentSection by viewModel.currentSection.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val openRouterApiKey by viewModel.openRouterApiKey.collectAsStateWithLifecycle()
    val openRouterModel by viewModel.openRouterModel.collectAsStateWithLifecycle()
    val threadsCurrentUrl by viewModel.threadsCurrentUrl.collectAsStateWithLifecycle()
    val draftForThreads by viewModel.draftForThreads.collectAsStateWithLifecycle()
    val isAccountConnected by viewModel.isAccountConnected.collectAsStateWithLifecycle()
    val connectedUsername by viewModel.connectedUsername.collectAsStateWithLifecycle()
    val showSettingsDialog by viewModel.showSettingsDialog.collectAsStateWithLifecycle()

    val prInput by viewModel.githubPrInput.collectAsStateWithLifecycle()
    val prSummary by viewModel.githubPrSummary.collectAsStateWithLifecycle()
    val isPrLoading by viewModel.isPrLoading.collectAsStateWithLifecycle()

    val proxyConfigDraft by viewModel.proxyConfigDraft.collectAsStateWithLifecycle()
    val savedProxyConfigs by viewModel.savedProxyConfigs.collectAsStateWithLifecycle()

    // OMEGA TITAN state flows
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val operatingMode by viewModel.operatingMode.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val serverNodes by viewModel.serverNodes.collectAsStateWithLifecycle()
    val activeNodeId by viewModel.activeNodeId.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val securitySettings by viewModel.securitySettings.collectAsStateWithLifecycle()
    val validationChecks by viewModel.validationChecks.collectAsStateWithLifecycle()
    val isValidating by viewModel.isValidating.collectAsStateWithLifecycle()
    val panelProfile by viewModel.panelProfile.collectAsStateWithLifecycle()
    val panelPassword by viewModel.panelPassword.collectAsStateWithLifecycle()
    val panelInbounds by viewModel.panelInbounds.collectAsStateWithLifecycle()
    val isPanelBusy by viewModel.isPanelBusy.collectAsStateWithLifecycle()
    val panelStatusMessage by viewModel.panelStatusMessage.collectAsStateWithLifecycle()
    val lastCreatedClient by viewModel.lastCreatedClient.collectAsStateWithLifecycle()

    val activeNode = remember(serverNodes, activeNodeId) {
        serverNodes.firstOrNull { it.id == activeNodeId } ?: serverNodes.firstOrNull()
    }

    val shareUriPreview = remember(activeNode, proxyConfigDraft) {
        activeNode?.shareUri?.takeIf { it.isNotBlank() }
            ?: ProxyConfigEngine.buildShareUri(proxyConfigDraft)
    }

    // Live header session timer badge
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val connectedAt = (connectionState as? OmegaConnectionState.Connected)?.connectedAtEpochMs
    LaunchedEffect(connectedAt) {
        while (connectedAt != null) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val sessionBadgeLabel = remember(connectedAt, nowMs) {
        if (connectedAt == null) {
            "0m"
        } else {
            val mins = ((nowMs - connectedAt) / 60_000L).coerceAtLeast(0L)
            if (mins >= 60L) "${mins / 60L}h ${mins % 60L}m" else "${mins}min"
        }
    }

    // VPN consent & Android 13+ notification launchers
    val vpnPrepareLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.startVerifiedConnection(context)
        } else {
            Toast.makeText(context, "VPN permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    val launchVpnFlow: () -> Unit = {
        if (operatingMode == OperatingMode.PROXY_ONLY) {
            viewModel.startVerifiedConnection(context)
        } else {
            val prepareIntent = VpnService.prepare(context)
            if (prepareIntent != null) {
                vpnPrepareLauncher.launch(prepareIntent)
            } else {
                viewModel.startVerifiedConnection(context)
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        launchVpnFlow()
    }

    val onPowerToggle: () -> Unit = {
        when (connectionState) {
            is OmegaConnectionState.Connected,
            is OmegaConnectionState.Preparing,
            is OmegaConnectionState.Connecting,
            is OmegaConnectionState.Verifying -> {
                viewModel.disconnect(context)
            }
            OmegaConnectionState.Disconnected,
            is OmegaConnectionState.Failed -> {
                if (activeNode == null) {
                    Toast.makeText(
                        context,
                        "Add a real server in Servers & Profiles or connect Panel API first",
                        Toast.LENGTH_SHORT
                    ).show()
                    viewModel.setSection(NavSection.OMEGA_SERVERS)
                } else if (
                    operatingMode != OperatingMode.PROXY_ONLY &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    launchVpnFlow()
                }
            }
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }

    BackHandler(enabled = !drawerState.isOpen && currentSection != NavSection.OMEGA_DASHBOARD) {
        viewModel.setSection(NavSection.OMEGA_DASHBOARD)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color(0xFF0A061C)
            ) {
                ShiwaDrawer(
                    currentSection = currentSection,
                    isAccountConnected = isAccountConnected,
                    connectedUsername = connectedUsername,
                    onSelectSection = { section ->
                        viewModel.setSection(section)
                        coroutineScope.launch { drawerState.close() }
                    },
                    onCloseDrawer = {
                        coroutineScope.launch { drawerState.close() }
                    },
                    onClearChat = {
                        viewModel.clearChatHistory()
                        Toast.makeText(context, "Chat history cleared", Toast.LENGTH_SHORT).show()
                    },
                    onToggleAccount = {
                        viewModel.toggleAccountConnection()
                        val state = if (!isAccountConnected) "Connected to $connectedUsername" else "Disconnected from workspace"
                        Toast.makeText(context, state, Toast.LENGTH_SHORT).show()
                    },
                    onOpenSettings = {
                        coroutineScope.launch { drawerState.close() }
                        viewModel.openSettingsDialog()
                    }
                )
            }
        }
    ) {
        OmegaAmbientBackground {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 760.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (!isWide) {
                            NavigationBar(
                                containerColor = OmegaGlassCardSoft.copy(alpha = 0.94f),
                                contentColor = OmegaTextPrimary
                            ) {
                                val navColors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = OmegaLavenderGlow,
                                    indicatorColor = OmegaViolet,
                                    unselectedIconColor = OmegaTextMuted,
                                    unselectedTextColor = OmegaTextMuted
                                )
                                NavigationBarItem(
                                    selected = currentSection == NavSection.OMEGA_DASHBOARD,
                                    onClick = { viewModel.setSection(NavSection.OMEGA_DASHBOARD) },
                                    icon = { Icon(Icons.Rounded.GridView, contentDescription = "Omega Titan") },
                                    label = { Text("Titan", fontSize = 10.sp) },
                                    colors = navColors,
                                    modifier = Modifier.testTag("bottom_nav_omega_dashboard")
                                )
                                NavigationBarItem(
                                    selected = currentSection == NavSection.OMEGA_SERVERS,
                                    onClick = { viewModel.setSection(NavSection.OMEGA_SERVERS) },
                                    icon = { Icon(Icons.Rounded.Public, contentDescription = "Servers") },
                                    label = { Text("Servers", fontSize = 10.sp) },
                                    colors = navColors,
                                    modifier = Modifier.testTag("bottom_nav_servers")
                                )
                                NavigationBarItem(
                                    selected = currentSection == NavSection.PROXY_CONFIG,
                                    onClick = { viewModel.setSection(NavSection.PROXY_CONFIG) },
                                    icon = { Icon(Icons.Rounded.Shield, contentDescription = "VLESS / Trojan Builder") },
                                    label = { Text("Builder", fontSize = 10.sp) },
                                    colors = navColors,
                                    modifier = Modifier.testTag("bottom_nav_proxy")
                                )
                                NavigationBarItem(
                                    selected = currentSection == NavSection.OMEGA_SECURITY_PANEL,
                                    onClick = { viewModel.setSection(NavSection.OMEGA_SECURITY_PANEL) },
                                    icon = { Icon(Icons.Rounded.Hub, contentDescription = "Panel API") },
                                    label = { Text("Panel", fontSize = 10.sp) },
                                    colors = navColors,
                                    modifier = Modifier.testTag("bottom_nav_panel_api")
                                )
                                NavigationBarItem(
                                    selected = currentSection == NavSection.AI_CHAT,
                                    onClick = { viewModel.setSection(NavSection.AI_CHAT) },
                                    icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI Chat") },
                                    label = { Text("AI Chat", fontSize = 10.sp) },
                                    colors = navColors,
                                    modifier = Modifier.testTag("bottom_nav_chat")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isWide) {
                            OmegaSideRail(
                                currentSection = currentSection,
                                onSelectSection = { section -> viewModel.setSection(section) },
                                onOpenSettings = { viewModel.openSettingsDialog() },
                                onDisconnect = {
                                    viewModel.disconnect(context)
                                    Toast.makeText(context, "Disconnected", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars)
                            )
                        }

                        Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                            OmegaTopHeaderBar(
                                isCompact = !isWide,
                                sessionLabel = sessionBadgeLabel,
                                searchQuery = searchQuery,
                                isConnected = connectionState is OmegaConnectionState.Connected,
                                onSearchChange = { q -> viewModel.updateSearchQuery(q) },
                                onOpenMenu = {
                                    coroutineScope.launch {
                                        if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                    }
                                },
                                onOpenPanelApi = { viewModel.setSection(NavSection.OMEGA_SECURITY_PANEL) },
                                onRunQuickProbe = {
                                    viewModel.probeNode(activeNode)
                                    Toast.makeText(context, "Probing live latency & egress IP…", Toast.LENGTH_SHORT).show()
                                },
                                onToggleDualMode = {
                                    viewModel.toggleDualMode()
                                    val label = if (viewModel.operatingMode.value == OperatingMode.VPN_PROXY_CHAIN) {
                                        "Mode B: VPN + Proxy Chain enabled"
                                    } else {
                                        "Mode A: VPN Only enabled"
                                    }
                                    Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
                                }
                            )

                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                when (currentSection) {
                                    NavSection.OMEGA_DASHBOARD -> {
                                        OmegaDashboardScreen(
                                            connectionState = connectionState,
                                            operatingMode = operatingMode,
                                            activeNode = activeNode,
                                            serverNodes = serverNodes,
                                            activeProfile = activeProfile,
                                            profiles = profiles,
                                            telemetry = telemetry,
                                            shareUriPreview = shareUriPreview,
                                            isProxyChainActive = operatingMode == OperatingMode.VPN_PROXY_CHAIN,
                                            searchQuery = searchQuery,
                                            onPowerToggle = onPowerToggle,
                                            onSelectNode = { node -> viewModel.selectServerNode(node) },
                                            onSelectProfile = { profile -> viewModel.selectProfile(profile) },
                                            onToggleProxyChain = { viewModel.toggleDualMode() },
                                            onRunProbe = { viewModel.probeNode(activeNode) },
                                            onOpenServers = { viewModel.setSection(NavSection.OMEGA_SERVERS) },
                                            onOpenConfigBuilder = { viewModel.setSection(NavSection.PROXY_CONFIG) },
                                            onOpenPanelApi = { viewModel.setSection(NavSection.OMEGA_SECURITY_PANEL) }
                                        )
                                    }

                                    NavSection.OMEGA_SERVERS -> {
                                        OmegaServersScreen(
                                            nodes = serverNodes,
                                            activeNodeId = activeNodeId,
                                            operatingMode = operatingMode,
                                            profiles = profiles,
                                            activeProfile = activeProfile,
                                            securitySettings = securitySettings,
                                            onSelectNode = { node -> viewModel.selectServerNode(node) },
                                            onAddNode = { node -> viewModel.addServerNode(node) },
                                            onDeleteNode = { id -> viewModel.deleteServerNode(id) },
                                            onSelectMode = { mode -> viewModel.setOperatingMode(mode) },
                                            onSelectProfile = { profile -> viewModel.selectProfile(profile) },
                                            onUpdateSecurity = { transform -> viewModel.updateSecuritySettings(transform) },
                                            onProbeNode = { node ->
                                                viewModel.probeNode(node)
                                                Toast.makeText(context, "Probing ${node.host}:${node.port}…", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }

                                    NavSection.OMEGA_SECURITY_PANEL -> {
                                        OmegaValidationScreen(
                                            securitySettings = securitySettings,
                                            validationChecks = validationChecks,
                                            isValidating = isValidating,
                                            panelProfile = panelProfile,
                                            panelPassword = panelPassword,
                                            panelInbounds = panelInbounds,
                                            isPanelBusy = isPanelBusy,
                                            panelStatusMessage = panelStatusMessage,
                                            lastCreatedClient = lastCreatedClient,
                                            onUpdateSecurity = { transform -> viewModel.updateSecuritySettings(transform) },
                                            onRunValidationSuite = { viewModel.runValidationSuite() },
                                            onSavePanelCredentials = { profile, pass ->
                                                viewModel.savePanelCredentials(profile, pass)
                                            },
                                            onFetch3xUiInbounds = { profile, pass ->
                                                viewModel.fetch3xUiInbounds(profile, pass)
                                            },
                                            onCreate3xUiClient = { profile, pass, inbound, label, gb, days ->
                                                viewModel.create3xUiClient(profile, pass, inbound, label, gb, days)
                                            },
                                            onCreateMarzbanUser = { profile, pass, newUser, proto, gb, days ->
                                                viewModel.createMarzbanUser(profile, pass, newUser, proto, gb, days)
                                            },
                                            onImportCreatedUri = { uri ->
                                                viewModel.importUriIntoBuilderAndNavigate(uri)
                                            },
                                            controlPlaneNodes = serverNodes,
                                            onImportControlPlaneNodes = { nodes ->
                                                viewModel.importControlPlaneNodes(nodes)
                                            }
                                        )
                                    }

                                    NavSection.AI_CHAT -> {
                                        AiChatScreen(
                                            messages = chatMessages,
                                            isLoading = isLoading,
                                            currentModel = openRouterModel,
                                            apiKeyConfigured = openRouterApiKey.isNotBlank(),
                                            presets = viewModel.quickPresets,
                                            onSendMessage = { text -> viewModel.sendMessage(text) },
                                            onClearChat = { viewModel.clearChatHistory() },
                                            onOpenSettings = { viewModel.openSettingsDialog() },
                                            onSendToThreads = { draft ->
                                                viewModel.openThreadsWithDraft(draft)
                                            },
                                            onSendToContentStudio = { _ ->
                                                viewModel.setSection(NavSection.CONTENT_STUDIO)
                                            }
                                        )
                                    }

                                    NavSection.THREADS -> {
                                        ThreadsScreen(
                                            initialUrl = threadsCurrentUrl,
                                            draftText = draftForThreads,
                                            onClearDraft = { viewModel.clearDraftForThreads() }
                                        )
                                    }

                                    NavSection.CREATOR_DASHBOARD -> {
                                        CreatorDashboardScreen(
                                            onNavigateSection = { section -> viewModel.setSection(section) },
                                            onRunAiStrategy = { prompt ->
                                                viewModel.sendMessage(prompt)
                                            }
                                        )
                                    }

                                    NavSection.AI_VIP -> {
                                        AiVipScreen(
                                            onRunVipPrompt = { prompt ->
                                                viewModel.sendMessage(prompt)
                                            },
                                            onNavigateChat = {
                                                viewModel.setSection(NavSection.AI_CHAT)
                                            }
                                        )
                                    }

                                    NavSection.CONVERT_TO_LINK -> {
                                        ConvertToLinkScreen(
                                            onOpenThreads = { url ->
                                                viewModel.openThreadsWithUrl(url)
                                            }
                                        )
                                    }

                                    NavSection.COMMAND_CONSOLE -> {
                                        CommandConsoleScreen(
                                            currentModel = openRouterModel,
                                            prInput = prInput,
                                            prSummary = prSummary,
                                            isPrLoading = isPrLoading,
                                            onSummarizePrs = { input ->
                                                viewModel.summarizePullRequests(input)
                                            }
                                        )
                                    }

                                    NavSection.CONTENT_STUDIO -> {
                                        ContentStudioScreen(
                                            onGenerateWithKimi = { prompt ->
                                                viewModel.sendMessage(prompt)
                                                viewModel.setSection(NavSection.AI_CHAT)
                                            },
                                            onOpenDraftInThreads = { draft ->
                                                viewModel.openThreadsWithDraft(draft)
                                            }
                                        )
                                    }

                                    NavSection.PROXY_CONFIG -> {
                                        ProxyConfigPanelScreen(
                                            draft = proxyConfigDraft,
                                            savedConfigs = savedProxyConfigs,
                                            onUpdateDraft = { transform -> viewModel.updateProxyDraft(transform) },
                                            onApplyPreset = { presetId -> viewModel.applyProxyPreset(presetId) },
                                            onSaveConfig = { viewModel.saveCurrentProxyConfig() },
                                            onLoadSavedConfig = { item -> viewModel.loadSavedConfigIntoEditor(item) },
                                            onDeleteSavedConfig = { id -> viewModel.deleteSavedProxyConfig(id) },
                                            onImportUri = { uri -> viewModel.importProxyUri(uri) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            initialApiKey = openRouterApiKey,
            initialModel = openRouterModel,
            onSave = { key, model ->
                viewModel.saveSettings(key, model)
                Toast.makeText(context, "Settings saved for $model", Toast.LENGTH_SHORT).show()
            },
            onDismiss = {
                viewModel.closeSettingsDialog()
            }
        )
    }
}

package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.content.Intent
import com.example.data.ChatMessage
import com.example.data.MessageRole
import com.example.data.NavSection
import com.example.data.OpenRouterService
import com.example.data.ProxyConfigDraft
import com.example.data.ProxyConfigEngine
import com.example.data.XrayConfigBuilder
import com.example.data.ProxyProtocol
import com.example.data.QuickPreset
import com.example.data.SavedProxyConfig
import com.example.data.SecurityType
import com.example.data.TransportType
import com.example.omega.CheckStatus
import com.example.omega.CreatedServerClient
import com.example.omega.DeviceTrafficMonitor
import com.example.omega.NetworkTelemetryEngine
import com.example.omega.OmegaConnectionState
import com.example.omega.OmegaDefaults
import com.example.omega.OmegaProfile
import com.example.omega.OmegaSecuritySettings
import com.example.omega.OmegaServerNode
import com.example.omega.OperatingMode
import com.example.omega.PanelInboundSummary
import com.example.omega.ProxyProtocolType
import com.example.omega.SecureCredentialStore
import com.example.omega.ServerPanelApiClient
import com.example.omega.ServerPanelProfile
import com.example.omega.TelemetrySnapshot
import com.example.omega.ValidationCheckItem
import com.example.vpn.OmegaVpnService
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ShiwaViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("shiwa_prefs", Context.MODE_PRIVATE)
    private val vault = SecureCredentialStore(application)
    private val openRouterService = OpenRouterService()
    private val panelApiClient = ServerPanelApiClient()
    private val trafficMonitor = DeviceTrafficMonitor()
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val savedConfigListType = Types.newParameterizedType(List::class.java, SavedProxyConfig::class.java)
    private val savedConfigAdapter = moshi.adapter<List<SavedProxyConfig>>(savedConfigListType)
    private val nodeListType = Types.newParameterizedType(List::class.java, OmegaServerNode::class.java)
    private val nodeListAdapter = moshi.adapter<List<OmegaServerNode>>(nodeListType)
    private val panelProfileAdapter = moshi.adapter(ServerPanelProfile::class.java)
    private var telemetryJob: Job? = null

    private val _currentSection = MutableStateFlow(NavSection.OMEGA_DASHBOARD)
    val currentSection: StateFlow<NavSection> = _currentSection.asStateFlow()

    // --- OMEGA TITAN State ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _operatingMode = MutableStateFlow(OperatingMode.VPN_ONLY)
    val operatingMode: StateFlow<OperatingMode> = _operatingMode.asStateFlow()

    private val _profiles = MutableStateFlow(OmegaDefaults.profiles())
    val profiles: StateFlow<List<OmegaProfile>> = _profiles.asStateFlow()

    private val _activeProfile = MutableStateFlow(OmegaDefaults.profiles().first())
    val activeProfile: StateFlow<OmegaProfile> = _activeProfile.asStateFlow()

    private val _serverNodes = MutableStateFlow<List<OmegaServerNode>>(loadServerNodes())
    val serverNodes: StateFlow<List<OmegaServerNode>> = _serverNodes.asStateFlow()

    private val _activeNodeId = MutableStateFlow<String?>(loadServerNodes().firstOrNull()?.id)
    val activeNodeId: StateFlow<String?> = _activeNodeId.asStateFlow()

    private val _connectionState = MutableStateFlow<OmegaConnectionState>(OmegaConnectionState.Disconnected)
    val connectionState: StateFlow<OmegaConnectionState> = _connectionState.asStateFlow()

    private val _telemetry = MutableStateFlow(TelemetrySnapshot())
    val telemetry: StateFlow<TelemetrySnapshot> = _telemetry.asStateFlow()

    private val _securitySettings = MutableStateFlow(OmegaSecuritySettings())
    val securitySettings: StateFlow<OmegaSecuritySettings> = _securitySettings.asStateFlow()

    private val _validationChecks = MutableStateFlow(defaultPendingChecks())
    val validationChecks: StateFlow<List<ValidationCheckItem>> = _validationChecks.asStateFlow()

    private val _isValidating = MutableStateFlow(false)
    val isValidating: StateFlow<Boolean> = _isValidating.asStateFlow()

    private val _panelProfile = MutableStateFlow(loadPanelProfile())
    val panelProfile: StateFlow<ServerPanelProfile> = _panelProfile.asStateFlow()

    private val _panelPassword = MutableStateFlow(vault.getSecret("panel_admin_password"))
    val panelPassword: StateFlow<String> = _panelPassword.asStateFlow()

    private val _panelInbounds = MutableStateFlow<List<PanelInboundSummary>>(emptyList())
    val panelInbounds: StateFlow<List<PanelInboundSummary>> = _panelInbounds.asStateFlow()

    private val _isPanelBusy = MutableStateFlow(false)
    val isPanelBusy: StateFlow<Boolean> = _isPanelBusy.asStateFlow()

    private val _panelStatusMessage = MutableStateFlow<String?>(null)
    val panelStatusMessage: StateFlow<String?> = _panelStatusMessage.asStateFlow()

    private val _lastCreatedClient = MutableStateFlow<CreatedServerClient?>(null)
    val lastCreatedClient: StateFlow<CreatedServerClient?> = _lastCreatedClient.asStateFlow()

    private val _isDrawerOpen = MutableStateFlow(false)
    val isDrawerOpen: StateFlow<Boolean> = _isDrawerOpen.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _openRouterApiKey = MutableStateFlow(getInitialApiKey())
    val openRouterApiKey: StateFlow<String> = _openRouterApiKey.asStateFlow()

    private val _openRouterModel = MutableStateFlow(getInitialModel())
    val openRouterModel: StateFlow<String> = _openRouterModel.asStateFlow()

    private val _threadsCurrentUrl = MutableStateFlow("https://www.threads.net")
    val threadsCurrentUrl: StateFlow<String> = _threadsCurrentUrl.asStateFlow()

    private val _draftForThreads = MutableStateFlow("")
    val draftForThreads: StateFlow<String> = _draftForThreads.asStateFlow()

    private val _isAccountConnected = MutableStateFlow(prefs.getBoolean("account_connected", false))
    val isAccountConnected: StateFlow<Boolean> = _isAccountConnected.asStateFlow()

    private val _connectedUsername = MutableStateFlow(prefs.getString("account_username", "@shiwa.creator") ?: "@shiwa.creator")
    val connectedUsername: StateFlow<String> = _connectedUsername.asStateFlow()

    private val _showSettingsDialog = MutableStateFlow(false)
    val showSettingsDialog: StateFlow<Boolean> = _showSettingsDialog.asStateFlow()

    // GitHub PR summarizer state
    private val _githubPrInput = MutableStateFlow("")
    val githubPrInput: StateFlow<String> = _githubPrInput.asStateFlow()

    private val _githubPrSummary = MutableStateFlow("")
    val githubPrSummary: StateFlow<String> = _githubPrSummary.asStateFlow()

    private val _isPrLoading = MutableStateFlow(false)
    val isPrLoading: StateFlow<Boolean> = _isPrLoading.asStateFlow()

    // VLESS & Trojan Config Panel state
    private val _proxyConfigDraft = MutableStateFlow(ProxyConfigDraft())
    val proxyConfigDraft: StateFlow<ProxyConfigDraft> = _proxyConfigDraft.asStateFlow()

    private val _savedProxyConfigs = MutableStateFlow<List<SavedProxyConfig>>(loadSavedProxyConfigs())
    val savedProxyConfigs: StateFlow<List<SavedProxyConfig>> = _savedProxyConfigs.asStateFlow()

    val quickPresets = listOf(
        QuickPreset(
            title = "Instagram Viral Hook",
            prompt = "Generate 3 high-retention viral hook formulas for an Instagram Reel about AI growth hacks with caption and CTA.",
            iconName = "instagram",
            tag = "REELS"
        ),
        QuickPreset(
            title = "@Threads Viral Post",
            prompt = "Write an engaging, high-repost Threads conversation starter about modern creator tools, with a poll question and follow-up reply.",
            iconName = "threads",
            tag = "THREADS"
        ),
        QuickPreset(
            title = "Summarize GitHub PRs",
            prompt = "Summarize the recently opened pull requests, explaining what each PR changes, breaking risks, and deployment checklist.",
            iconName = "github",
            tag = "DEV"
        ),
        QuickPreset(
            title = "VIP Algorithm Strategy",
            prompt = "Provide a deep VIP audit on how to trigger the Explore feed algorithm on Instagram & Threads this week with exact posting schedule.",
            iconName = "vip",
            tag = "VIP"
        ),
        QuickPreset(
            title = "Convert To Bio Link",
            prompt = "Create high-converting copy and call-to-actions for my Instagram bio link and pinned Threads post.",
            iconName = "link",
            tag = "BIO"
        )
    )

    init {
        // Initial welcome message
        _chatMessages.value = listOf(
            ChatMessage(
                role = MessageRole.ASSISTANT,
                content = """Welcome to OMEGA TITAN & SHIWA AI Control Center.
Primary AI engine: **Kimi (moonshotai/kimi-k2 via OpenRouter)**.
Connected modules:
• OMEGA TITAN Dual VPN + Proxy Control Center
• Real 3X-UI / X-UI & Marzban Server Panel API
• VLESS & Trojan Config Builder (URI + Xray JSON)
• Instagram & Threads AI Strategy & @Threads Workspace

How can I assist your workflow today?"""
            )
        )
        startTrafficTelemetryLoop()
        viewModelScope.launch {
            OmegaVpnService.runtimeStatus.collect { vpnStatus ->
                if (!vpnStatus.isTunnelActive && _connectionState.value is OmegaConnectionState.Connected &&
                    _operatingMode.value != OperatingMode.PROXY_ONLY
                ) {
                    _connectionState.value = if (vpnStatus.error != null) {
                        OmegaConnectionState.Failed(vpnStatus.error)
                    } else {
                        OmegaConnectionState.Disconnected
                    }
                }
            }
        }
    }

    private fun getInitialApiKey(): String {
        val vaulted = vault.getSecret("openrouter_api_key")
        if (vaulted.isNotBlank()) return vaulted
        val saved = prefs.getString("openrouter_api_key", null)
        if (!saved.isNullOrBlank()) return saved
        return try {
            val field = com.example.BuildConfig::class.java.getField("OPENROUTER_API_KEY")
            (field.get(null) as? String)?.takeIf { it.isNotBlank() } ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    private fun getInitialModel(): String {
        val saved = prefs.getString("openrouter_model", null)
        if (!saved.isNullOrBlank()) return saved
        return try {
            val field = com.example.BuildConfig::class.java.getField("OPENROUTER_MODEL")
            (field.get(null) as? String)?.takeIf { it.isNotBlank() } ?: OpenRouterService.DEFAULT_MODEL
        } catch (_: Exception) {
            OpenRouterService.DEFAULT_MODEL
        }
    }

    fun setSection(section: NavSection) {
        _currentSection.value = section
        _isDrawerOpen.value = false
    }

    fun openThreadsWithUrl(url: String = "https://www.threads.net") {
        _threadsCurrentUrl.value = url
        _currentSection.value = NavSection.THREADS
        _isDrawerOpen.value = false
    }

    fun openThreadsWithDraft(text: String) {
        _draftForThreads.value = text
        _threadsCurrentUrl.value = "https://www.threads.net"
        _currentSection.value = NavSection.THREADS
        _isDrawerOpen.value = false
    }

    fun clearDraftForThreads() {
        _draftForThreads.value = ""
    }

    fun toggleDrawer() {
        _isDrawerOpen.value = !_isDrawerOpen.value
    }

    fun closeDrawer() {
        _isDrawerOpen.value = false
    }

    fun openSettingsDialog() {
        _showSettingsDialog.value = true
    }

    fun closeSettingsDialog() {
        _showSettingsDialog.value = false
    }

    fun saveSettings(apiKey: String, model: String) {
        val cleanKey = apiKey.trim()
        val cleanModel = if (model.isNotBlank()) model.trim() else OpenRouterService.DEFAULT_MODEL
        _openRouterApiKey.value = cleanKey
        _openRouterModel.value = cleanModel
        vault.putSecret("openrouter_api_key", cleanKey)
        prefs.edit()
            .remove("openrouter_api_key")
            .putString("openrouter_model", cleanModel)
            .apply()
        _showSettingsDialog.value = false
    }

    fun toggleAccountConnection() {
        val newState = !_isAccountConnected.value
        _isAccountConnected.value = newState
        prefs.edit().putBoolean("account_connected", newState).apply()
    }

    fun clearChatHistory() {
        _chatMessages.value = listOf(
            ChatMessage(
                role = MessageRole.ASSISTANT,
                content = "Chat history cleared. How can SHIWA AI (Kimi) assist you next?"
            )
        )
    }

    fun sendMessage(userText: String) {
        val text = userText.trim()
        if (text.isEmpty() || _isLoading.value) return

        val userMessage = ChatMessage(role = MessageRole.USER, content = text)
        val currentList = _chatMessages.value.toMutableList().apply { add(userMessage) }
        _chatMessages.value = currentList
        _isLoading.value = true

        val currentKey = _openRouterApiKey.value
        val currentModel = _openRouterModel.value

        if (currentKey.isBlank()) {
            _isLoading.value = false
            _chatMessages.value = currentList + ChatMessage(
                role = MessageRole.ASSISTANT,
                content = """⚠️ **OpenRouter API Key Missing**
Please configure your `OPENROUTER_API_KEY` to connect the **Kimi ($currentModel)** AI model.

Tap **Settings (⚙️)** in the top bar or sidebar to enter your OpenRouter API key, or define it in your `.env` configuration.""",
                isError = true
            )
            return
        }

        viewModelScope.launch {
            val result = openRouterService.sendChatCompletion(
                apiKey = currentKey,
                model = currentModel,
                conversation = currentList
            )

            _isLoading.value = false
            result.fold(
                onSuccess = { reply ->
                    _chatMessages.value = _chatMessages.value + ChatMessage(
                        role = MessageRole.ASSISTANT,
                        content = reply
                    )
                },
                onFailure = { error ->
                    _chatMessages.value = _chatMessages.value + ChatMessage(
                        role = MessageRole.ASSISTANT,
                        content = """❌ **AI Connection Error (${currentModel})**
${error.localizedMessage ?: error.message ?: "Unknown network error"}

Please check your OpenRouter API key, model permissions, or network connectivity.""",
                        isError = true
                    )
                }
            )
        }
    }

    fun setGithubPrInput(input: String) {
        _githubPrInput.value = input
    }

    fun summarizePullRequests(input: String) {
        val content = if (input.isNotBlank()) input.trim() else _githubPrInput.value.trim()
        if (content.isBlank() || _isPrLoading.value) return

        _isPrLoading.value = true
        _githubPrSummary.value = ""

        val prompt = """Please summarize the recently opened pull requests, explaining what each PR changes:
$content

Format the response clearly with:
1. 📋 Summary of Changes for each PR
2. ⚠️ Potential Breaking Changes & Impact
3. 🧪 Testing & Deployment Recommendations"""

        val promptMessage = ChatMessage(role = MessageRole.USER, content = prompt)

        val currentKey = _openRouterApiKey.value
        val currentModel = _openRouterModel.value

        if (currentKey.isBlank()) {
            _isPrLoading.value = false
            _githubPrSummary.value = "⚠️ OpenRouter API Key required. Open Settings to set OPENROUTER_API_KEY."
            return
        }

        viewModelScope.launch {
            val result = openRouterService.sendChatCompletion(
                apiKey = currentKey,
                model = currentModel,
                conversation = listOf(promptMessage)
            )

            _isPrLoading.value = false
            result.fold(
                onSuccess = { summary ->
                    _githubPrSummary.value = summary
                },
                onFailure = { err ->
                    _githubPrSummary.value = "❌ Error analyzing PRs: ${err.message}"
                }
            )
        }
    }

    // --- VLESS & Trojan Config Panel Actions ---

    private fun loadSavedProxyConfigs(): List<SavedProxyConfig> {
        val raw = prefs.getString("saved_proxy_configs", null) ?: return emptyList()
        return try {
            savedConfigAdapter.fromJson(raw) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistSavedProxyConfigs(list: List<SavedProxyConfig>) {
        prefs.edit().putString("saved_proxy_configs", savedConfigAdapter.toJson(list)).apply()
    }

    fun updateProxyDraft(transform: (ProxyConfigDraft) -> ProxyConfigDraft) {
        _proxyConfigDraft.value = transform(_proxyConfigDraft.value)
    }

    fun applyProxyPreset(presetId: String) {
        val current = _proxyConfigDraft.value
        val host = current.address.ifBlank { "cdn.example.com" }
        _proxyConfigDraft.value = when (presetId) {
            "vless_reality" -> current.copy(
                protocol = ProxyProtocol.VLESS,
                remark = "VLESS-Reality-Vision",
                port = "443",
                flow = "xtls-rprx-vision",
                transport = TransportType.TCP,
                security = SecurityType.REALITY,
                sni = "www.microsoft.com",
                fingerprint = "chrome",
                realityShortId = current.realityShortId.ifBlank { ProxyConfigEngine.generateShortId() },
                realitySpiderX = "/"
            )
            "vless_ws_tls" -> current.copy(
                protocol = ProxyProtocol.VLESS,
                remark = "VLESS-WS-CDN",
                port = "443",
                flow = "none",
                transport = TransportType.WS,
                wsPath = "/ws",
                wsHost = host,
                security = SecurityType.TLS,
                sni = host,
                fingerprint = "chrome",
                alpn = "h2,http/1.1"
            )
            "trojan_ws_tls" -> current.copy(
                protocol = ProxyProtocol.TROJAN,
                remark = "Trojan-WS-TLS",
                port = "443",
                transport = TransportType.WS,
                wsPath = "/trojan",
                wsHost = host,
                security = SecurityType.TLS,
                sni = host,
                fingerprint = "chrome",
                alpn = "h2,http/1.1"
            )
            "trojan_tcp_tls" -> current.copy(
                protocol = ProxyProtocol.TROJAN,
                remark = "Trojan-TCP-TLS",
                port = "443",
                transport = TransportType.TCP,
                security = SecurityType.TLS,
                sni = host,
                fingerprint = "chrome",
                alpn = "h2,http/1.1"
            )
            else -> current
        }
    }

    fun saveCurrentProxyConfig(): SavedProxyConfig {
        val draft = _proxyConfigDraft.value
        val uri = ProxyConfigEngine.buildShareUri(draft)
        val json = ProxyConfigEngine.buildXrayOutboundJson(draft)
        val summary = "${draft.address.ifBlank { "example.com" }}:${draft.port.ifBlank { "443" }} · ${draft.transport.label} · ${draft.security.label}"
        val item = SavedProxyConfig(
            id = java.util.UUID.randomUUID().toString(),
            protocol = draft.protocol.label,
            remark = draft.remark.ifBlank { "${draft.protocol.label}-Node" },
            address = draft.address.ifBlank { "example.com" },
            port = draft.port.ifBlank { "443" },
            summary = summary,
            uri = uri,
            jsonConfig = json
        )
        val updated = listOf(item) + _savedProxyConfigs.value
        _savedProxyConfigs.value = updated
        persistSavedProxyConfigs(updated)
        return item
    }

    fun loadSavedConfigIntoEditor(item: SavedProxyConfig) {
        ProxyConfigEngine.parseShareUri(item.uri).onSuccess { parsed ->
            _proxyConfigDraft.value = parsed
        }
    }

    fun deleteSavedProxyConfig(id: String) {
        val updated = _savedProxyConfigs.value.filterNot { it.id == id }
        _savedProxyConfigs.value = updated
        persistSavedProxyConfigs(updated)
    }

    fun importProxyUri(uri: String): Result<Unit> {
        return ProxyConfigEngine.parseShareUri(uri).map { parsed ->
            _proxyConfigDraft.value = parsed
        }
    }

    // --- OMEGA TITAN Dual VPN / Proxy & Panel API Actions ---

    private fun defaultPendingChecks(): List<ValidationCheckItem> = listOf(
        ValidationCheckItem("VPN TUN Establishment", CheckStatus.PENDING, "Not tested yet"),
        ValidationCheckItem("Server TCP & DNS Reachability", CheckStatus.PENDING, "Configure a server node to probe"),
        ValidationCheckItem("Public Egress IP Verification", CheckStatus.PENDING, "Tap Run Checks to verify"),
        ValidationCheckItem("Static IP Consistency Check", CheckStatus.PENDING, "No expected static IP configured"),
        ValidationCheckItem("IPv6 Exposure Check", CheckStatus.PENDING, "Not checked yet"),
        ValidationCheckItem("Proxy Chain Connectivity", CheckStatus.PENDING, "Optional SOCKS5 / HTTP proxy")
    )

    private fun loadServerNodes(): List<OmegaServerNode> {
        val raw = prefs.getString("omega_server_nodes", null) ?: return emptyList()
        return try {
            nodeListAdapter.fromJson(raw) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistServerNodes(list: List<OmegaServerNode>) {
        prefs.edit().putString("omega_server_nodes", nodeListAdapter.toJson(list)).apply()
    }

    private fun loadPanelProfile(): ServerPanelProfile {
        val raw = prefs.getString("omega_panel_profile", null) ?: return ServerPanelProfile()
        return try {
            panelProfileAdapter.fromJson(raw) ?: ServerPanelProfile()
        } catch (_: Exception) {
            ServerPanelProfile()
        }
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setOperatingMode(mode: OperatingMode) {
        _operatingMode.value = mode
    }

    fun toggleDualMode() {
        _operatingMode.value = if (_operatingMode.value == OperatingMode.VPN_PROXY_CHAIN) {
            OperatingMode.VPN_ONLY
        } else {
            OperatingMode.VPN_PROXY_CHAIN
        }
    }

    fun selectServerNode(node: OmegaServerNode) {
        _activeNodeId.value = node.id
        probeNode(node)
    }

    fun addServerNode(node: OmegaServerNode) {
        val updated = listOf(node) + _serverNodes.value
        _serverNodes.value = updated
        _activeNodeId.value = node.id
        persistServerNodes(updated)
        probeNode(node)
    }

    fun deleteServerNode(id: String) {
        val updated = _serverNodes.value.filterNot { it.id == id }
        _serverNodes.value = updated
        if (_activeNodeId.value == id) {
            _activeNodeId.value = updated.firstOrNull()?.id
        }
        persistServerNodes(updated)
    }

    fun selectProfile(profile: OmegaProfile) {
        _activeProfile.value = profile
        runCatching { OperatingMode.valueOf(profile.mode) }.onSuccess { _operatingMode.value = it }
        _securitySettings.value = _securitySettings.value.copy(
            killSwitchEnabled = profile.killSwitch,
            dnsServer = profile.dnsServer,
            ipv6LeakProtection = profile.blockIpv6Leaks,
            perAppPackages = if (profile.perAppPackages.isNotBlank()) profile.perAppPackages else _securitySettings.value.perAppPackages,
            includeOnlySelectedApps = profile.splitModeInclude
        )
    }

    fun updateSecuritySettings(transform: (OmegaSecuritySettings) -> OmegaSecuritySettings) {
        _securitySettings.value = transform(_securitySettings.value)
    }

    fun activeNode(): OmegaServerNode? =
        _serverNodes.value.firstOrNull { it.id == _activeNodeId.value } ?: _serverNodes.value.firstOrNull()

    /** Merge nodes pulled from the Render control plane (dedupe by id, remote first). */
    fun importControlPlaneNodes(remote: List<OmegaServerNode>) {
        if (remote.isEmpty()) return
        val merged = (remote + _serverNodes.value).distinctBy { it.id }
        _serverNodes.value = merged
        if (_activeNodeId.value == null) _activeNodeId.value = merged.firstOrNull()?.id
        persistServerNodes(merged)
    }

    private fun startTrafficTelemetryLoop() {
        telemetryJob?.cancel()
        telemetryJob = viewModelScope.launch {
            while (isActive) {
                val (up, down, totals) = trafficMonitor.sample()
                _telemetry.value = _telemetry.value.copy(
                    uploadBytesPerSec = up,
                    downloadBytesPerSec = down,
                    totalTxBytes = totals.first,
                    totalRxBytes = totals.second,
                    lastUpdatedMs = System.currentTimeMillis()
                )
                delay(1500L)
            }
        }
    }

    fun probeNode(node: OmegaServerNode? = activeNode()) {
        if (node == null) {
            viewModelScope.launch {
                val egress = NetworkTelemetryEngine.verifyPublicEgressIp()
                _telemetry.value = _telemetry.value.copy(
                    observedEgressIp = egress.ip,
                    ipv6GlobalAddressDetected = NetworkTelemetryEngine.hasGlobalIpv6Address(),
                    lastUpdatedMs = System.currentTimeMillis()
                )
            }
            return
        }
        viewModelScope.launch {
            val latency = NetworkTelemetryEngine.measureTcpLatency(node.host, node.port)
            val useProxy = _operatingMode.value != OperatingMode.VPN_ONLY && node.proxyHost.isNotBlank()
            val pType = runCatching { ProxyProtocolType.valueOf(node.proxyType) }.getOrDefault(ProxyProtocolType.SOCKS5)
            val egress = NetworkTelemetryEngine.verifyPublicEgressIp(
                proxyHost = if (useProxy) node.proxyHost else null,
                proxyPort = if (useProxy) node.proxyPort else null,
                proxyType = pType
            )
            val matchesExpected = if (node.expectedStaticIp.isNotBlank() && egress.ip != null) {
                egress.ip == node.expectedStaticIp.trim()
            } else {
                null
            }
            val alert = if (matchesExpected == false) {
                "Unexpected egress IP change: got ${egress.ip}, expected ${node.expectedStaticIp}"
            } else {
                null
            }
            _telemetry.value = _telemetry.value.copy(
                pingMs = latency.avgMs,
                jitterMs = latency.jitterMs,
                packetLossPct = latency.packetLossPct,
                dnsMs = latency.dnsMs,
                observedEgressIp = egress.ip,
                egressIpMatchesExpected = matchesExpected,
                unexpectedIpChangeAlert = alert,
                ipv6GlobalAddressDetected = NetworkTelemetryEngine.hasGlobalIpv6Address(),
                lastUpdatedMs = System.currentTimeMillis()
            )
        }
    }

    fun startVerifiedConnection(context: Context) {
        val node = activeNode()
        if (node == null) {
            _connectionState.value = OmegaConnectionState.Failed(
                "No server node configured. Add a real server in Servers & Profiles or connect 3X-UI / Marzban."
            )
            return
        }

        val mode = _operatingMode.value
        val sec = _securitySettings.value

        viewModelScope.launch {
            _connectionState.value = OmegaConnectionState.Connecting("Probing ${node.host}:${node.port}…")
            val latency = NetworkTelemetryEngine.measureTcpLatency(node.host, node.port, samples = 2)
            _telemetry.value = _telemetry.value.copy(
                pingMs = latency.avgMs,
                jitterMs = latency.jitterMs,
                packetLossPct = latency.packetLossPct,
                dnsMs = latency.dnsMs
            )

            var tunnelOk = false
            if (mode == OperatingMode.VPN_ONLY || mode == OperatingMode.VPN_PROXY_CHAIN) {
                _connectionState.value = OmegaConnectionState.Connecting("Establishing TUN interface…")
                val nodeDraft = node.shareUri.takeIf { it.isNotBlank() }?.let { uri ->
                    ProxyConfigEngine.parseShareUri(uri).getOrNull()
                }
                if (nodeDraft != null) {
                    _proxyConfigDraft.value = nodeDraft
                }
                val effectiveDraft = nodeDraft ?: _proxyConfigDraft.value
                val xrayJson = runCatching {
                    XrayConfigBuilder.buildFullConfig(
                        draft = effectiveDraft,
                        options = XrayConfigBuilder.Options(
                            dnsServer = sec.dnsServer.ifBlank { "1.1.1.1" },
                            blockIpv6 = sec.ipv6LeakProtection
                        )
                    )
                }.getOrNull()
                val startIntent = Intent(context, OmegaVpnService::class.java).apply {
                    action = OmegaVpnService.ACTION_START
                    putExtra(OmegaVpnService.EXTRA_SERVER_NAME, node.name)
                    putExtra(OmegaVpnService.EXTRA_DNS, sec.dnsServer)
                    putExtra(OmegaVpnService.EXTRA_BLOCK_IPV6, sec.ipv6LeakProtection)
                    putExtra(OmegaVpnService.EXTRA_KILL_SWITCH, sec.killSwitchEnabled)
                    putExtra(OmegaVpnService.EXTRA_PER_APP_LIST, sec.perAppPackages)
                    putExtra(OmegaVpnService.EXTRA_INCLUDE_ONLY, sec.includeOnlySelectedApps)
                    if (xrayJson != null) {
                        putExtra(OmegaVpnService.EXTRA_XRAY_CONFIG_JSON, xrayJson)
                        putExtra(OmegaVpnService.EXTRA_EXPECTED_EGRESS_IP, node.expectedStaticIp)
                    }
                }
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    context.startForegroundService(startIntent)
                } else {
                    context.startService(startIntent)
                }
                delay(650L)
                tunnelOk = OmegaVpnService.runtimeStatus.value.isTunnelActive
                if (!tunnelOk) {
                    val err = OmegaVpnService.runtimeStatus.value.error
                        ?: "Android VPN interface did not become active."
                    _connectionState.value = OmegaConnectionState.Failed(err)
                    return@launch
                }
            }

            _connectionState.value = OmegaConnectionState.Verifying
            val useProxy = mode == OperatingMode.PROXY_ONLY ||
                (mode == OperatingMode.VPN_PROXY_CHAIN && node.proxyHost.isNotBlank())
            val pType = runCatching { ProxyProtocolType.valueOf(node.proxyType) }.getOrDefault(ProxyProtocolType.SOCKS5)
            val egress = NetworkTelemetryEngine.verifyPublicEgressIp(
                proxyHost = if (useProxy) node.proxyHost else null,
                proxyPort = if (useProxy) node.proxyPort else null,
                proxyType = pType
            )

            if (useProxy && egress.ip == null) {
                disconnect(context)
                _connectionState.value = OmegaConnectionState.Failed(
                    "Proxy verification failed (${node.proxyHost}:${node.proxyPort}): ${egress.error ?: "unreachable"}"
                )
                return@launch
            }

            if (egress.ip == null && latency.avgMs == null) {
                disconnect(context)
                _connectionState.value = OmegaConnectionState.Failed(
                    "Endpoint unreachable and public egress IP check failed."
                )
                return@launch
            }

            val ipLabel = egress.ip ?: "Unavailable"
            val staticMismatch = node.expectedStaticIp.isNotBlank() && egress.ip != null && egress.ip != node.expectedStaticIp.trim()
            if (staticMismatch && _activeProfile.value.lockStaticIp) {
                disconnect(context)
                _connectionState.value = OmegaConnectionState.Failed(
                    "Static IP mismatch: got $ipLabel, expected ${node.expectedStaticIp}"
                )
                return@launch
            }

            trafficMonitor.resetSessionBaseline()
            _telemetry.value = _telemetry.value.copy(
                observedEgressIp = egress.ip,
                egressIpMatchesExpected = if (node.expectedStaticIp.isNotBlank() && egress.ip != null) !staticMismatch else null,
                unexpectedIpChangeAlert = if (staticMismatch) "Egress IP changed: $ipLabel" else null,
                ipv6GlobalAddressDetected = NetworkTelemetryEngine.hasGlobalIpv6Address()
            )
            _connectionState.value = OmegaConnectionState.Connected(
                verifiedEgressIp = ipLabel,
                activeMode = mode,
                serverLabel = node.name,
                connectedAtEpochMs = System.currentTimeMillis(),
                tunnelEstablished = tunnelOk,
                proxyVerified = useProxy && egress.ip != null,
                verificationNote = if (tunnelOk) "Android TUN + live egress check completed" else "Proxy egress verified"
            )
        }
    }

    fun disconnect(context: Context) {
        runCatching {
            context.startService(OmegaVpnService.stopIntent(context))
        }
        _connectionState.value = OmegaConnectionState.Disconnected
    }

    fun runValidationSuite() {
        if (_isValidating.value) return
        viewModelScope.launch {
            _isValidating.value = true
            val checks = mutableListOf<ValidationCheckItem>()
            val node = activeNode()
            val vpnState = OmegaVpnService.runtimeStatus.value

            checks.add(
                if (vpnState.isTunnelActive) {
                    ValidationCheckItem("VPN TUN Establishment", CheckStatus.PASS, "Active: ${vpnState.activeInterfaceLabel}")
                } else {
                    ValidationCheckItem("VPN TUN Establishment", CheckStatus.WARN, vpnState.error ?: "TUN is currently disconnected")
                }
            )

            if (node != null) {
                val lat = NetworkTelemetryEngine.measureTcpLatency(node.host, node.port, samples = 3)
                if (lat.avgMs != null) {
                    checks.add(
                        ValidationCheckItem(
                            "Server TCP & DNS Reachability",
                            if (lat.packetLossPct > 0) CheckStatus.WARN else CheckStatus.PASS,
                            "RTT ${lat.avgMs} ms · Jitter ${lat.jitterMs ?: 0} ms · Loss ${lat.packetLossPct.toInt()}% · DNS ${lat.dnsMs ?: 0} ms"
                        )
                    )
                } else {
                    checks.add(
                        ValidationCheckItem("Server TCP & DNS Reachability", CheckStatus.FAIL, lat.error ?: "Host unreachable")
                    )
                }
            } else {
                checks.add(ValidationCheckItem("Server TCP & DNS Reachability", CheckStatus.WARN, "No server node configured"))
            }

            val directEgress = NetworkTelemetryEngine.verifyPublicEgressIp()
            checks.add(
                if (directEgress.ip != null) {
                    ValidationCheckItem("Public Egress IP Verification", CheckStatus.PASS, "Observed: ${directEgress.ip} (${directEgress.elapsedMs} ms)")
                } else {
                    ValidationCheckItem("Public Egress IP Verification", CheckStatus.FAIL, directEgress.error ?: "Lookup failed")
                }
            )

            if (node != null && node.expectedStaticIp.isNotBlank()) {
                val ok = directEgress.ip == node.expectedStaticIp.trim()
                checks.add(
                    ValidationCheckItem(
                        "Static IP Consistency Check",
                        if (ok) CheckStatus.PASS else CheckStatus.FAIL,
                        if (ok) "Matches expected ${node.expectedStaticIp}" else "Got ${directEgress.ip ?: "none"}, expected ${node.expectedStaticIp}"
                    )
                )
            } else {
                checks.add(ValidationCheckItem("Static IP Consistency Check", CheckStatus.PENDING, "Set Expected Static IP on a node"))
            }

            val hasGlobalV6 = NetworkTelemetryEngine.hasGlobalIpv6Address()
            checks.add(
                ValidationCheckItem(
                    "IPv6 Exposure Check",
                    if (!hasGlobalV6 || vpnState.ipv6Blocked) CheckStatus.PASS else CheckStatus.WARN,
                    when {
                        !hasGlobalV6 -> "No global IPv6 interface detected"
                        vpnState.ipv6Blocked -> "Global IPv6 present; TUN ::/0 block active"
                        else -> "Global IPv6 active without TUN ::/0 route"
                    }
                )
            )

            if (node != null && node.proxyHost.isNotBlank()) {
                val pType = runCatching { ProxyProtocolType.valueOf(node.proxyType) }.getOrDefault(ProxyProtocolType.SOCKS5)
                val proxied = NetworkTelemetryEngine.verifyPublicEgressIp(node.proxyHost, node.proxyPort, pType)
                checks.add(
                    if (proxied.ip != null) {
                        ValidationCheckItem("Proxy Chain Connectivity", CheckStatus.PASS, "${pType.label} egress: ${proxied.ip}")
                    } else {
                        ValidationCheckItem("Proxy Chain Connectivity", CheckStatus.FAIL, proxied.error ?: "Proxy unreachable")
                    }
                )
            } else {
                checks.add(ValidationCheckItem("Proxy Chain Connectivity", CheckStatus.PENDING, "No chained proxy configured on active node"))
            }

            _telemetry.value = _telemetry.value.copy(
                observedEgressIp = directEgress.ip,
                ipv6GlobalAddressDetected = hasGlobalV6,
                lastUpdatedMs = System.currentTimeMillis()
            )
            _validationChecks.value = checks
            _isValidating.value = false
        }
    }

    fun savePanelCredentials(profile: ServerPanelProfile, password: String) {
        _panelProfile.value = profile
        _panelPassword.value = password
        prefs.edit().putString("omega_panel_profile", panelProfileAdapter.toJson(profile)).apply()
        vault.putSecret("panel_admin_password", password)
    }

    fun fetch3xUiInbounds(profile: ServerPanelProfile, password: String) {
        if (_isPanelBusy.value) return
        savePanelCredentials(profile, password)
        _isPanelBusy.value = true
        _panelStatusMessage.value = "Connecting to 3X-UI panel…"
        viewModelScope.launch {
            val result = panelApiClient.fetch3xUiInbounds(
                baseUrl = profile.baseUrl,
                username = profile.username,
                password = password,
                allowInsecureTls = profile.allowInsecureTls
            )
            _isPanelBusy.value = false
            result.fold(
                onSuccess = { list ->
                    _panelInbounds.value = list
                    _panelStatusMessage.value = "Connected: ${list.size} inbound(s) retrieved from server."
                },
                onFailure = { err ->
                    _panelInbounds.value = emptyList()
                    _panelStatusMessage.value = "Error: ${err.message}"
                }
            )
        }
    }

    fun create3xUiClient(
        profile: ServerPanelProfile,
        password: String,
        inbound: PanelInboundSummary,
        clientLabel: String,
        totalGb: Int,
        expiryDays: Int
    ) {
        if (_isPanelBusy.value) return
        _isPanelBusy.value = true
        _panelStatusMessage.value = "Creating client on inbound #${inbound.id}…"
        viewModelScope.launch {
            val result = panelApiClient.create3xUiClient(
                baseUrl = profile.baseUrl,
                username = profile.username,
                password = password,
                allowInsecureTls = profile.allowInsecureTls,
                inbound = inbound,
                clientLabel = clientLabel,
                totalGb = totalGb,
                expiryDays = expiryDays
            )
            _isPanelBusy.value = false
            result.fold(
                onSuccess = { created ->
                    _lastCreatedClient.value = created
                    _panelStatusMessage.value = "Created real ${created.protocol} client '${created.emailOrUsername}' on port ${created.inboundPort}."
                },
                onFailure = { err ->
                    _panelStatusMessage.value = "Error: ${err.message}"
                }
            )
        }
    }

    fun createMarzbanUser(
        profile: ServerPanelProfile,
        password: String,
        newUsername: String,
        protocol: ProxyProtocol,
        dataLimitGb: Int,
        expiryDays: Int
    ) {
        if (_isPanelBusy.value) return
        savePanelCredentials(profile, password)
        _isPanelBusy.value = true
        _panelStatusMessage.value = "Creating user on Marzban…"
        viewModelScope.launch {
            val result = panelApiClient.createMarzbanUser(
                baseUrl = profile.baseUrl,
                adminUsername = profile.username,
                adminPassword = password,
                allowInsecureTls = profile.allowInsecureTls,
                newUsername = newUsername,
                protocol = protocol,
                dataLimitGb = dataLimitGb,
                expiryDays = expiryDays
            )
            _isPanelBusy.value = false
            result.fold(
                onSuccess = { created ->
                    _lastCreatedClient.value = created
                    _panelStatusMessage.value = "Created real Marzban ${created.protocol} user '${created.emailOrUsername}'."
                },
                onFailure = { err ->
                    _panelStatusMessage.value = "Error: ${err.message}"
                }
            )
        }
    }

    fun importUriIntoBuilderAndNavigate(uri: String) {
        importProxyUri(uri).onSuccess {
            _currentSection.value = NavSection.PROXY_CONFIG
        }
    }
}

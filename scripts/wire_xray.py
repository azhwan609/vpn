import pathlib

def patch(path, reps, replace_all=None):
    p = pathlib.Path(path)
    t = p.read_text(encoding="utf-8")
    for a, b in reps:
        assert t.count(a) == 1, f"{path} anchor not unique: {a[:60]!r} x{t.count(a)}"
        t = t.replace(a, b, 1)
    for a, b, n in (replace_all or []):
        assert t.count(a) == n, f"{path} replace-all anchor: {a[:50]!r} x{t.count(a)} != {n}"
        t = t.replace(a, b)
    p.write_text(t, encoding="utf-8")
    print("patched", path)

# 1) Gradle: bundle AAR + ABI filters
patch("app/build.gradle.kts", [
    ("    testInstrumentationRunner = \"androidx.test.runner.AndroidJUnitRunner\"",
     "    testInstrumentationRunner = \"androidx.test.runner.AndroidJUnitRunner\"\n\n    // libv2ray.aar ships 4 ABIs; the app only needs the two real device ABIs.\n    ndk {\n      abiFilters += listOf(\"arm64-v8a\", \"armeabi-v7a\")\n    }"),
    ("  implementation(libs.okhttp)",
     "  implementation(libs.okhttp)\n  // Bundled Xray-core (AndroidLibXrayLite v26.12.11, statically bundled - no runtime downloads)\n  implementation(files(\"libs/libv2ray.aar\"))"),
])

# 2) ControlPlaneApiClient: URL-only save (do not wipe token)
patch("app/src/main/java/com/example/omega/ControlPlaneApiClient.kt", [
    ("    fun savedBaseUrl(): String = store.getSecret(KEY_BASE_URL).orEmpty()",
     "    fun saveBaseUrl(baseUrl: String) {\n        store.putSecret(KEY_BASE_URL, baseUrl.trim().trimEnd('/'))\n    }\n\n    fun savedBaseUrl(): String = store.getSecret(KEY_BASE_URL).orEmpty()"),
])

# 3) ControlPlaneSyncCard: do not erase token when field left blank
patch("app/src/main/java/com/example/ui/omega/ControlPlaneSyncCard.kt", [
    ('''                    onClick = {
                        client.saveCredentials(baseUrl, token.ifBlank { client.savedBaseUrl().let { "" } })
                        if (token.isNotBlank()) client.saveCredentials(baseUrl, token)
                        status = "Credentials saved to vault"
                    }''',
     '''                    onClick = {
                        if (token.isNotBlank()) {
                            client.saveCredentials(baseUrl, token)
                        } else {
                            client.saveBaseUrl(baseUrl)
                        }
                        status = "Credentials saved to vault"
                    }'''),
], replace_all=[
    ("\n                        client.saveCredentials(baseUrl, token)",
     "\n                        if (token.isNotBlank()) client.saveCredentials(baseUrl, token) else client.saveBaseUrl(baseUrl)", 3),
])

# 4) ShiwaViewModel: pass full Xray config + expected IP to the service; node import for sync
patch("app/src/main/java/com/example/viewmodel/ShiwaViewModel.kt", [
    ("import com.example.data.ProxyConfigEngine",
     "import com.example.data.ProxyConfigEngine\nimport com.example.data.XrayConfigBuilder"),
    ("val startIntent = Intent(context, OmegaVpnService::class.java).apply {",
     """val xrayJson = runCatching {
                    XrayConfigBuilder.buildFullConfig(
                        draft = _proxyConfigDraft.value,
                        options = XrayConfigBuilder.Options(
                            dnsServer = sec.dnsServer.ifBlank { "1.1.1.1" },
                            blockIpv6 = sec.ipv6LeakProtection
                        )
                    )
                }.getOrNull()
                val startIntent = Intent(context, OmegaVpnService::class.java).apply {"""),
    ("putExtra(OmegaVpnService.EXTRA_INCLUDE_ONLY, sec.includeOnlySelectedApps)",
     """putExtra(OmegaVpnService.EXTRA_INCLUDE_ONLY, sec.includeOnlySelectedApps)
                    if (xrayJson != null) {
                        putExtra(OmegaVpnService.EXTRA_XRAY_CONFIG_JSON, xrayJson)
                        putExtra(OmegaVpnService.EXTRA_EXPECTED_EGRESS_IP, node.expectedStaticIp)
                    }"""),
    ("""    fun activeNode(): OmegaServerNode? =
        _serverNodes.value.firstOrNull { it.id == _activeNodeId.value } ?: _serverNodes.value.firstOrNull()""",
     """    fun activeNode(): OmegaServerNode? =
        _serverNodes.value.firstOrNull { it.id == _activeNodeId.value } ?: _serverNodes.value.firstOrNull()

    /** Merge nodes pulled from the Render control plane (dedupe by id, remote first). */
    fun importControlPlaneNodes(remote: List<OmegaServerNode>) {
        if (remote.isEmpty()) return
        val merged = (remote + _serverNodes.value).distinctBy { it.id }
        _serverNodes.value = merged
        if (_activeNodeId.value == null) _activeNodeId.value = merged.firstOrNull()?.id
        persistServerNodes(merged)
    }"""),
])

# 5) OmegaValidationScreen: sync card section (new params have defaults, call site stays valid)
patch("app/src/main/java/com/example/ui/omega/OmegaValidationScreen.kt", [
    ("import com.example.omega.OmegaSecuritySettings",
     "import com.example.omega.OmegaSecuritySettings\nimport com.example.omega.OmegaServerNode"),
    ("""    onImportCreatedUri: (String) -> Unit,
    modifier: Modifier = Modifier""",
     """    onImportCreatedUri: (String) -> Unit,
    controlPlaneNodes: List<OmegaServerNode> = emptyList(),
    onImportControlPlaneNodes: (List<OmegaServerNode>) -> Unit = {},
    modifier: Modifier = Modifier"""),
    ("            // 1. REAL 3X-UI / X-UI & MARZBAN API CONNECTOR",
     """            // CONTROL PLANE SYNC (RENDER GO API)
            ControlPlaneSyncCard(
                localNodes = controlPlaneNodes,
                onRemoteNodes = onImportControlPlaneNodes,
                modifier = Modifier.fillMaxWidth()
            )

            // 1. REAL 3X-UI / X-UI & MARZBAN API CONNECTOR"""),
])

# 6) MainActivity: wire the sync card to the ViewModel
patch("app/src/main/java/com/example/MainActivity.kt", [
    ("""viewModel.importUriIntoBuilderAndNavigate(uri)
                                            }""",
     """viewModel.importUriIntoBuilderAndNavigate(uri)
                                            },
                                            controlPlaneNodes = serverNodes,
                                            onImportControlPlaneNodes = { nodes ->
                                                viewModel.importControlPlaneNodes(nodes)
                                            }"""),
])


# 7) ControlPlaneApiClient: match the real Go API contract ({"nodes":[...]} and {"egress_ip": ...})
patch("app/src/main/java/com/example/omega/ControlPlaneApiClient.kt", [
    ('private data class EgressDto(@param:Json(name = "ip") val ip: String = "")',
     '''private data class EgressDto(@param:Json(name = "egress_ip") val ip: String = "")

@JsonClass(generateAdapter = true)
private data class NodesResponseDto(
    @param:Json(name = "nodes") val nodes: List<ControlPlaneNodeDto> = emptyList()
)'''),
    ("""    private val nodeListAdapter = moshi.adapter<List<ControlPlaneNodeDto>>(
        Types.newParameterizedType(List::class.java, ControlPlaneNodeDto::class.java)
    )""",
     "    private val nodeListAdapter = moshi.adapter(NodesResponseDto::class.java)"),
    ("nodeListAdapter.fromJson(body).orEmpty()",
     "nodeListAdapter.fromJson(body)?.nodes.orEmpty()"),
])

print("wire_xray: all patches applied")

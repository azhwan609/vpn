import pathlib

def patch(path, reps):
    p = pathlib.Path(path)
    t = p.read_text(encoding='utf-8')
    for a, b in reps:
        assert t.count(a) == 1, f'{path}: anchor not unique x{t.count(a)}: {a[:70]!r}'
        t = t.replace(a, b, 1)
    p.write_text(t, encoding='utf-8')
    print('patched', path)

# --- CI: fix Android SDK setup + Xray geo assets ---
patch('.github/workflows/ci.yml', [
    ('      - uses: android-actions/setup-android@v3\n',
     '      - uses: android-actions/setup-android@v3\n        with:\n          packages: platform-tools\n'),
    ('        run: sdkmanager "platforms;android-36" "build-tools;36.0.0"',
     '        run: sdkmanager "platforms;android-36.1" "platforms;android-36" "build-tools;36.0.0"'),
    ('          unzip -o -q /tmp/xray.zip -d /tmp xray',
     '          unzip -o -q /tmp/xray.zip -d /tmp'),
])

# --- Control plane: persist share_uri (full VLESS/Trojan URI) per node ---
patch('server/backend/main.go', [
    ('\tProtocol                 string `json:"protocol"`\n',
     '\tProtocol                 string `json:"protocol"`\n\tShareURI                 string `json:"share_uri"`\n'),
    ('    protocol TEXT NOT NULL,\n',
     '    protocol TEXT NOT NULL,\n    share_uri TEXT NOT NULL DEFAULT \'\',\n'),
    ('\t_, err := db.Exec(ddl)\n\treturn err\n',
     '\tif _, err := db.Exec(ddl); err != nil {\n\t\treturn err\n\t}\n\t_, err = db.Exec(`ALTER TABLE omega_nodes ADD COLUMN IF NOT EXISTS share_uri TEXT NOT NULL DEFAULT \'\'`)\n\treturn err\n'),
    ('SELECT id, name, country_code, city, host, port, protocol, expected_static_ip, provider_name, static_verified_by_provider, created_at',
     'SELECT id, name, country_code, city, host, port, protocol, share_uri, expected_static_ip, provider_name, static_verified_by_provider, created_at'),
    ('&n.Protocol, &n.ExpectedStaticIP,', '&n.Protocol, &n.ShareURI, &n.ExpectedStaticIP,'),
    ('INSERT INTO omega_nodes (id, name, country_code, city, host, port, protocol, expected_static_ip, provider_name, static_verified_by_provider)\nVALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10)',
     'INSERT INTO omega_nodes (id, name, country_code, city, host, port, protocol, share_uri, expected_static_ip, provider_name, static_verified_by_provider)\nVALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11)'),
    ('  protocol = EXCLUDED.protocol,\n', '  protocol = EXCLUDED.protocol,\n  share_uri = EXCLUDED.share_uri,\n'),
    ('in.Protocol, in.ExpectedStaticIP, in.ProviderName, in.StaticVerifiedByProvider,',
     'in.Protocol, in.ShareURI, in.ExpectedStaticIP, in.ProviderName, in.StaticVerifiedByProvider,'),
    ('''\tif n.Port < 1 || n.Port > 65535 {
\t\treturn errors.New("port must be between 1 and 65535")
\t}
''',
     '''\tif n.Port < 1 || n.Port > 65535 {
\t\treturn errors.New("port must be between 1 and 65535")
\t}
\tif len(n.ShareURI) > 4096 {
\t\treturn errors.New("share_uri is too long")
\t}
\tif n.ShareURI != "" && !strings.HasPrefix(n.ShareURI, "vless://") && !strings.HasPrefix(n.ShareURI, "trojan://") {
\t\treturn errors.New("share_uri must be a vless:// or trojan:// URI")
\t}
'''),
])

# --- Android: carry share_uri through the control-plane DTO ---
patch('app/src/main/java/com/example/omega/ControlPlaneApiClient.kt', [
    ('    @param:Json(name = "protocol") val protocol: String = "",\n',
     '    @param:Json(name = "protocol") val protocol: String = "",\n    @param:Json(name = "share_uri") val shareUri: String = "",\n'),
    ('        port = dto.port,\n        expectedStaticIp = dto.expectedStaticIp,',
     '        port = dto.port,\n        shareUri = dto.shareUri,\n        expectedStaticIp = dto.expectedStaticIp,'),
    ('        protocol = node.vpnProtocol.lowercase(),\n',
     '        protocol = node.vpnProtocol.lowercase(),\n        shareUri = node.shareUri,\n'),
])

# --- Android: when connecting, prefer the active node's own share URI ---
patch('app/src/main/java/com/example/viewmodel/ShiwaViewModel.kt', [
    ('                val xrayJson = runCatching {',
     '''                val nodeDraft = node.shareUri.takeIf { it.isNotBlank() }?.let { uri ->
                    ProxyConfigEngine.parseShareUri(uri).getOrNull()
                }
                if (nodeDraft != null) {
                    _proxyConfigDraft.value = nodeDraft
                }
                val effectiveDraft = nodeDraft ?: _proxyConfigDraft.value
                val xrayJson = runCatching {'''),
    ('                        draft = _proxyConfigDraft.value,', '                        draft = effectiveDraft,'),
])

# --- Render Blueprint: add the no-VPS WS data plane ---
patch('render.yaml', [
    ('      - key: PORT\n        value: "8080"\n',
     '''      - key: PORT
        value: "8080"

  - type: web
    name: omega-ws-core
    runtime: docker
    plan: free
    rootDir: server/ws-core
    dockerfilePath: ./Dockerfile
    dockerContext: .
    healthCheckPath: /health
    envVars:
      - key: CORE_MASTER
        generateValue: true
      - key: WS_ADMIN_TOKEN
        generateValue: true
'''),
])
print('WS trick patch applied ok')

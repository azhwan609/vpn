package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.ProxyConfigDraft
import com.example.data.ProxyConfigEngine
import com.example.data.ProxyProtocol
import com.example.data.SavedProxyConfig
import com.example.data.SecurityType
import com.example.data.TransportType
import com.example.ui.theme.ShiwaBorderDark
import com.example.ui.theme.ShiwaCyan
import com.example.ui.theme.ShiwaError
import com.example.ui.theme.ShiwaSuccess
import com.example.ui.theme.ShiwaSurfaceDark
import com.example.ui.theme.ShiwaSurfaceElevated
import com.example.ui.theme.ShiwaTeal
import com.example.ui.theme.ShiwaTextMuted
import com.example.ui.theme.ShiwaTextPrimary
import com.example.ui.theme.ShiwaTextSecondary
import com.example.ui.theme.ShiwaVipGold

@Composable
fun ProxyConfigPanelScreen(
    draft: ProxyConfigDraft,
    savedConfigs: List<SavedProxyConfig>,
    onUpdateDraft: ((ProxyConfigDraft) -> ProxyConfigDraft) -> Unit,
    onApplyPreset: (String) -> Unit,
    onSaveConfig: () -> SavedProxyConfig,
    onLoadSavedConfig: (SavedProxyConfig) -> Unit,
    onDeleteSavedConfig: (String) -> Unit,
    onImportUri: (String) -> Result<Unit>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var outputTab by remember { mutableIntStateOf(0) } // 0 = Share URI, 1 = Xray JSON
    var showAdvanced by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    val shareUri by remember(draft) {
        derivedStateOf { ProxyConfigEngine.buildShareUri(draft) }
    }
    val xrayJson by remember(draft) {
        derivedStateOf { ProxyConfigEngine.buildXrayOutboundJson(draft) }
    }
    val validation by remember(draft) {
        derivedStateOf { ProxyConfigEngine.validate(draft) }
    }

    val activeAccent = if (draft.protocol == ProxyProtocol.VLESS) ShiwaCyan else ShiwaTeal

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070C13))
            .testTag("proxy_config_panel_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Formal Panel Header & Import Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "Protocol Panel",
                            tint = activeAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PROTOCOL CONFIG STUDIO",
                            color = activeAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        )
                    }
                    Text(
                        text = "VLESS & Trojan Panel",
                        color = ShiwaTextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Xray / Sing-box URI & Outbound Builder",
                        color = ShiwaTextSecondary,
                        fontSize = 12.sp
                    )
                }

                OutlinedButton(
                    onClick = { showImportDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ShiwaCyan),
                    modifier = Modifier.testTag("import_uri_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "Import URI",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import URI", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // 2. Protocol Segmented Switcher (VLESS vs Trojan)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ShiwaSurfaceDark)
                    .border(1.dp, ShiwaBorderDark, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ProxyProtocol.entries.forEach { protocol ->
                    val selected = draft.protocol == protocol
                    val pillAccent = if (protocol == ProxyProtocol.VLESS) ShiwaCyan else ShiwaTeal
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) {
                                    Brush.horizontalGradient(
                                        listOf(pillAccent.copy(alpha = 0.22f), pillAccent.copy(alpha = 0.08f))
                                    )
                                } else {
                                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                }
                            )
                            .border(
                                width = if (selected) 1.2.dp else 0.dp,
                                color = if (selected) pillAccent else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                onUpdateDraft { current ->
                                    val nextSecurity = if (protocol == ProxyProtocol.TROJAN && current.security == SecurityType.REALITY) {
                                        SecurityType.TLS
                                    } else {
                                        current.security
                                    }
                                    current.copy(protocol = protocol, security = nextSecurity)
                                }
                            }
                            .padding(vertical = 12.dp)
                            .testTag("protocol_tab_${protocol.scheme}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) pillAccent else ShiwaTextMuted)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = protocol.label,
                                color = if (selected) pillAccent else ShiwaTextSecondary,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // 3. Quick One-Tap Presets Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PresetPill("VLESS Reality", ShiwaCyan) { onApplyPreset("vless_reality") }
                PresetPill("VLESS WS + TLS", ShiwaCyan) { onApplyPreset("vless_ws_tls") }
                PresetPill("Trojan WS + TLS", ShiwaTeal) { onApplyPreset("trojan_ws_tls") }
                PresetPill("Trojan TCP + TLS", ShiwaTeal) { onApplyPreset("trojan_tcp_tls") }
            }

            // 4. Live Output Preview Card (URI & JSON)
            PanelCard(
                title = "GENERATED OUTPUT",
                accent = activeAccent,
                trailingContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (validation.isValid) Color(0xFF0A2A1E) else Color(0xFF2B1C09)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (validation.isValid) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = "Validation Status",
                            tint = if (validation.isValid) ShiwaSuccess else ShiwaVipGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (validation.isValid) "Ready" else "Check Fields",
                            color = if (validation.isValid) ShiwaSuccess else ShiwaVipGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            ) {
                // Tab Selector: Share URI vs Xray JSON
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SelectableChip(
                        label = "Share URI (${draft.protocol.scheme}://)",
                        selected = outputTab == 0,
                        accent = activeAccent,
                        onClick = { outputTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    SelectableChip(
                        label = "Xray JSON Outbound",
                        selected = outputTab == 1,
                        accent = activeAccent,
                        onClick = { outputTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val displayedOutput = if (outputTab == 0) shareUri else xrayJson

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF060B11))
                        .border(1.dp, ShiwaBorderDark, RoundedCornerShape(10.dp))
                        .padding(12.dp)
                        .testTag("generated_output_box")
                ) {
                    Text(
                        text = displayedOutput,
                        color = activeAccent.copy(alpha = 0.95f),
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = if (outputTab == 0) 4 else 12,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!validation.isValid) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• " + validation.issues.first(),
                        color = ShiwaVipGold,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Action Buttons Row (Copy, Share, Save)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            copyToClipboard(context, displayedOutput, if (outputTab == 0) "Config URI copied" else "Xray JSON copied")
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = activeAccent,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).testTag("copy_config_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            shareText(context, displayedOutput, "${draft.protocol.label} Config: ${draft.remark}")
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ShiwaTextPrimary),
                        modifier = Modifier.weight(1f).testTag("share_config_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = {
                            val saved = onSaveConfig()
                            Toast.makeText(context, "Saved '${saved.remark}'", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF132A3C),
                            contentColor = activeAccent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).testTag("save_config_button")
                    ) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = "Save", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 5. Section 1: Endpoint & Credentials
            PanelCard(
                title = "1. ENDPOINT & CREDENTIALS",
                accent = activeAccent
            ) {
                PanelTextField(
                    label = "Remark / Profile Name",
                    value = draft.remark,
                    onValueChange = { v -> onUpdateDraft { it.copy(remark = v) } },
                    placeholder = "e.g. Germany-CDN-01",
                    accent = activeAccent
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PanelTextField(
                        label = "Server Address (Domain / IP)",
                        value = draft.address,
                        onValueChange = { v -> onUpdateDraft { it.copy(address = v) } },
                        placeholder = "cdn.example.com",
                        accent = activeAccent,
                        modifier = Modifier.weight(2f)
                    )

                    PanelTextField(
                        label = "Port",
                        value = draft.port,
                        onValueChange = { v ->
                            if (v.length <= 5 && v.all { it.isDigit() }) {
                                onUpdateDraft { it.copy(port = v) }
                            }
                        },
                        placeholder = "443",
                        accent = activeAccent,
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quick Port Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("443", "8443", "2053", "80", "8080").forEach { p ->
                        SelectableChip(
                            label = p,
                            selected = draft.port == p,
                            accent = activeAccent,
                            onClick = { onUpdateDraft { it.copy(port = p) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (draft.protocol == ProxyProtocol.VLESS) {
                    PanelTextField(
                        label = "UUID (User ID)",
                        value = draft.uuid,
                        onValueChange = { v -> onUpdateDraft { it.copy(uuid = v) } },
                        placeholder = "xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx",
                        accent = activeAccent,
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    onUpdateDraft { it.copy(uuid = ProxyConfigEngine.generateUuid()) }
                                }
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Generate UUID",
                                    tint = activeAccent
                                )
                            }
                        }
                    )

                    if (draft.transport == TransportType.TCP) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FieldLabel("Flow Control")
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("none", "xtls-rprx-vision", "xtls-rprx-vision-udp443").forEach { flowOpt ->
                                SelectableChip(
                                    label = flowOpt,
                                    selected = draft.flow == flowOpt,
                                    accent = activeAccent,
                                    onClick = { onUpdateDraft { it.copy(flow = flowOpt) } }
                                )
                            }
                        }
                    }
                } else {
                    PanelTextField(
                        label = "Trojan Password",
                        value = draft.trojanPassword,
                        onValueChange = { v -> onUpdateDraft { it.copy(trojanPassword = v) } },
                        placeholder = "Strong password",
                        accent = activeAccent,
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    onUpdateDraft { it.copy(trojanPassword = ProxyConfigEngine.generatePassword(20)) }
                                }
                            ) {
                                Icon(
                                    Icons.Default.VpnKey,
                                    contentDescription = "Generate Password",
                                    tint = activeAccent
                                )
                            }
                        }
                    )
                }
            }

            // 6. Section 2: Network / Transport
            PanelCard(
                title = "2. TRANSPORT LAYER",
                accent = activeAccent
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TransportType.entries.forEach { t ->
                        SelectableChip(
                            label = t.label,
                            selected = draft.transport == t,
                            accent = activeAccent,
                            onClick = { onUpdateDraft { it.copy(transport = t) } }
                        )
                    }
                }

                AnimatedVisibility(
                    visible = draft.transport in listOf(TransportType.WS, TransportType.HTTP_UPGRADE, TransportType.XHTTP)
                ) {
                    Column(modifier = Modifier.padding(top = 12.dp)) {
                        PanelTextField(
                            label = "Path",
                            value = draft.wsPath,
                            onValueChange = { v -> onUpdateDraft { it.copy(wsPath = v) } },
                            placeholder = "/ws",
                            accent = activeAccent
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        PanelTextField(
                            label = "Host Header (Optional)",
                            value = draft.wsHost,
                            onValueChange = { v -> onUpdateDraft { it.copy(wsHost = v) } },
                            placeholder = "cdn.example.com",
                            accent = activeAccent
                        )
                    }
                }

                AnimatedVisibility(visible = draft.transport == TransportType.GRPC) {
                    Column(modifier = Modifier.padding(top = 12.dp)) {
                        PanelTextField(
                            label = "gRPC Service Name",
                            value = draft.grpcServiceName,
                            onValueChange = { v -> onUpdateDraft { it.copy(grpcServiceName = v) } },
                            placeholder = "grpc",
                            accent = activeAccent
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FieldLabel("gRPC Mode")
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("gun", "multi").forEach { mode ->
                                SelectableChip(
                                    label = mode,
                                    selected = draft.grpcMode == mode,
                                    accent = activeAccent,
                                    onClick = { onUpdateDraft { it.copy(grpcMode = mode) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 7. Section 3: Security (TLS / Reality / None)
            PanelCard(
                title = "3. SECURITY & ENCRYPTION",
                accent = activeAccent
            ) {
                val securityOptions = if (draft.protocol == ProxyProtocol.VLESS) {
                    listOf(SecurityType.TLS, SecurityType.REALITY, SecurityType.NONE)
                } else {
                    listOf(SecurityType.TLS, SecurityType.NONE)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    securityOptions.forEach { sec ->
                        SelectableChip(
                            label = sec.label,
                            selected = draft.security == sec,
                            accent = activeAccent,
                            onClick = { onUpdateDraft { it.copy(security = sec) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                AnimatedVisibility(visible = draft.security != SecurityType.NONE) {
                    Column(modifier = Modifier.padding(top = 12.dp)) {
                        PanelTextField(
                            label = "SNI (Server Name Indication)",
                            value = draft.sni,
                            onValueChange = { v -> onUpdateDraft { it.copy(sni = v) } },
                            placeholder = "cdn.example.com",
                            accent = activeAccent
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        FieldLabel("uTLS Fingerprint")
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("chrome", "firefox", "safari", "ios", "android", "random", "none").forEach { fp ->
                                SelectableChip(
                                    label = fp,
                                    selected = draft.fingerprint == fp,
                                    accent = activeAccent,
                                    onClick = { onUpdateDraft { it.copy(fingerprint = fp) } }
                                )
                            }
                        }

                        if (draft.security == SecurityType.TLS) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FieldLabel("ALPN")
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("h2,http/1.1", "h2", "http/1.1", "none").forEach { alpnOpt ->
                                    SelectableChip(
                                        label = alpnOpt,
                                        selected = draft.alpn == alpnOpt,
                                        accent = activeAccent,
                                        onClick = { onUpdateDraft { it.copy(alpn = alpnOpt) } }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Allow Insecure Certificates",
                                        color = ShiwaTextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Only enable for self-signed test servers",
                                        color = ShiwaTextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                Switch(
                                    checked = draft.allowInsecure,
                                    onCheckedChange = { checked ->
                                        onUpdateDraft { it.copy(allowInsecure = checked) }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.Black,
                                        checkedTrackColor = activeAccent
                                    )
                                )
                            }
                        }

                        if (draft.security == SecurityType.REALITY) {
                            Spacer(modifier = Modifier.height(12.dp))
                            PanelTextField(
                                label = "Reality Public Key (pbk)",
                                value = draft.realityPublicKey,
                                onValueChange = { v -> onUpdateDraft { it.copy(realityPublicKey = v) } },
                                placeholder = "Paste X25519 public key",
                                accent = activeAccent
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PanelTextField(
                                    label = "Short ID (sid)",
                                    value = draft.realityShortId,
                                    onValueChange = { v -> onUpdateDraft { it.copy(realityShortId = v) } },
                                    placeholder = "a1b2c3d4",
                                    accent = activeAccent,
                                    modifier = Modifier.weight(1f),
                                    trailingIcon = {
                                        IconButton(
                                            onClick = {
                                                onUpdateDraft { it.copy(realityShortId = ProxyConfigEngine.generateShortId()) }
                                            }
                                        ) {
                                            Icon(
                                                Icons.Default.Refresh,
                                                contentDescription = "Generate Short ID",
                                                tint = activeAccent
                                            )
                                        }
                                    }
                                )

                                PanelTextField(
                                    label = "SpiderX (spx)",
                                    value = draft.realitySpiderX,
                                    onValueChange = { v -> onUpdateDraft { it.copy(realitySpiderX = v) } },
                                    placeholder = "/",
                                    accent = activeAccent,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 8. Section 4: Advanced Settings (Collapsible)
            PanelCard(
                title = "4. ADVANCED TUNING (MUX & FRAGMENT)",
                accent = activeAccent,
                trailingContent = {
                    IconButton(
                        onClick = { showAdvanced = !showAdvanced },
                        modifier = Modifier.testTag("toggle_advanced_button")
                    ) {
                        Icon(
                            imageVector = if (showAdvanced) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (showAdvanced) "Collapse Advanced" else "Expand Advanced",
                            tint = activeAccent
                        )
                    }
                }
            ) {
                if (!showAdvanced) {
                    Text(
                        text = "Mux: ${if (draft.muxEnabled) "ON (${draft.muxConcurrency})" else "OFF"}  ·  Fragment: ${if (draft.fragmentEnabled) "ON" else "OFF"}",
                        color = ShiwaTextSecondary,
                        fontSize = 12.sp
                    )
                }

                AnimatedVisibility(visible = showAdvanced) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Enable Mux", color = ShiwaTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text("Multiplex TCP connections in Xray JSON", color = ShiwaTextMuted, fontSize = 11.sp)
                            }
                            Switch(
                                checked = draft.muxEnabled,
                                onCheckedChange = { checked -> onUpdateDraft { it.copy(muxEnabled = checked) } },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = activeAccent)
                            )
                        }

                        if (draft.muxEnabled) {
                            FieldLabel("Mux Concurrency")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(4, 8, 16, 32).forEach { count ->
                                    SelectableChip(
                                        label = "$count",
                                        selected = draft.muxConcurrency == count,
                                        accent = activeAccent,
                                        onClick = { onUpdateDraft { it.copy(muxConcurrency = count) } },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = ShiwaBorderDark)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("TLS Fragment Dialer", color = ShiwaTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text("Reference fragment sockopt in Xray JSON", color = ShiwaTextMuted, fontSize = 11.sp)
                            }
                            Switch(
                                checked = draft.fragmentEnabled,
                                onCheckedChange = { checked -> onUpdateDraft { it.copy(fragmentEnabled = checked) } },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = activeAccent)
                            )
                        }
                    }
                }
            }

            // 9. Saved Configurations Vault
            PanelCard(
                title = "SAVED CONFIGS (${savedConfigs.size})",
                accent = activeAccent
            ) {
                if (savedConfigs.isEmpty()) {
                    Text(
                        text = "No saved profiles yet. Configure parameters above and tap Save.",
                        color = ShiwaTextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        savedConfigs.forEach { item ->
                            SavedConfigRow(
                                item = item,
                                onLoad = {
                                    onLoadSavedConfig(item)
                                    Toast.makeText(context, "Loaded '${item.remark}'", Toast.LENGTH_SHORT).show()
                                },
                                onCopy = {
                                    copyToClipboard(context, item.uri, "URI copied")
                                },
                                onShare = {
                                    shareText(context, item.uri, "${item.protocol} Config: ${item.remark}")
                                },
                                onDelete = {
                                    onDeleteSavedConfig(item.id)
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }

    if (showImportDialog) {
        ImportUriDialog(
            onImport = { uri ->
                val result = onImportUri(uri)
                result.fold(
                    onSuccess = {
                        showImportDialog = false
                        Toast.makeText(context, "Config imported into editor", Toast.LENGTH_SHORT).show()
                    },
                    onFailure = { err ->
                        Toast.makeText(context, err.message ?: "Invalid URI", Toast.LENGTH_LONG).show()
                    }
                )
            },
            onDismiss = { showImportDialog = false }
        )
    }
}

@Composable
private fun PanelCard(
    title: String,
    accent: Color,
    trailingContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0C1420))
            .border(1.dp, ShiwaBorderDark, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp
            )
            trailingContent?.invoke()
        }
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        color = ShiwaTextSecondary,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun PanelTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    accent: Color,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    Column(modifier = modifier) {
        FieldLabel(label)
        Spacer(modifier = Modifier.height(5.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = ShiwaTextMuted, fontSize = 13.sp) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            trailingIcon = trailingIcon,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ShiwaTextPrimary,
                unfocusedTextColor = ShiwaTextPrimary,
                focusedBorderColor = accent,
                unfocusedBorderColor = ShiwaBorderDark,
                focusedContainerColor = Color(0xFF08101A),
                unfocusedContainerColor = Color(0xFF08101A)
            ),
            shape = RoundedCornerShape(11.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SelectableChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else Color(0xFF08101A))
            .border(
                width = 1.dp,
                color = if (selected) accent else ShiwaBorderDark,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) accent else ShiwaTextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PresetPill(
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0E1A28))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = ShiwaTextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SavedConfigRow(
    item: SavedProxyConfig,
    onLoad: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val badgeColor = if (item.protocol.equals("VLESS", ignoreCase = true)) ShiwaCyan else ShiwaTeal
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF08101A))
            .border(1.dp, ShiwaBorderDark, RoundedCornerShape(12.dp))
            .clickable { onLoad() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(badgeColor.copy(alpha = 0.16f))
                        .border(0.6.dp, badgeColor.copy(alpha = 0.6f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.protocol.uppercase(),
                        color = badgeColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.remark,
                    color = ShiwaTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.summary,
                color = ShiwaTextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCopy) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Config", tint = ShiwaCyan, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Default.Share, contentDescription = "Share Config", tint = ShiwaTextSecondary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete Config", tint = ShiwaError, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ImportUriDialog(
    onImport: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var uriText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ShiwaSurfaceDark,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ShiwaCyan.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "IMPORT CONFIG URI",
                    color = ShiwaCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Paste vless:// or trojan:// link",
                    color = ShiwaTextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )

                OutlinedTextField(
                    value = uriText,
                    onValueChange = { uriText = it },
                    placeholder = {
                        Text("vless://... or trojan://...", color = ShiwaTextMuted, fontSize = 12.sp)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = ShiwaTextPrimary,
                        unfocusedTextColor = ShiwaTextPrimary,
                        focusedBorderColor = ShiwaCyan,
                        unfocusedBorderColor = ShiwaBorderDark,
                        focusedContainerColor = ShiwaSurfaceElevated,
                        unfocusedContainerColor = ShiwaSurfaceElevated
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    maxLines = 5
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ShiwaTextSecondary)
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { onImport(uriText) },
                        enabled = uriText.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ShiwaCyan, contentColor = Color.Black)
                    ) {
                        Text("Parse & Load", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String, toastMessage: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Proxy Config", text))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}

private fun shareText(context: Context, text: String, subject: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share Config"))
}

package com.example.ui.omega

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.omega.NetworkTelemetryEngine
import com.example.omega.OmegaProfile
import com.example.omega.OmegaSecuritySettings
import com.example.omega.OmegaServerNode
import com.example.omega.OperatingMode
import com.example.omega.ProxyProtocolType
import com.example.omega.VpnProtocolType
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OmegaError
import com.example.ui.theme.OmegaGlassBorder
import com.example.ui.theme.OmegaGlassBorderViolet
import com.example.ui.theme.OmegaGlassCard
import com.example.ui.theme.OmegaGlassInset
import com.example.ui.theme.OmegaLavenderGlow
import com.example.ui.theme.OmegaSuccess
import com.example.ui.theme.OmegaTextMuted
import com.example.ui.theme.OmegaTextPrimary
import com.example.ui.theme.OmegaTextSecondary
import com.example.ui.theme.OmegaViolet
import com.example.ui.theme.OmegaVioletBright
import com.example.ui.theme.OmegaWarning
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun OmegaServersScreen(
    nodes: List<OmegaServerNode>,
    activeNodeId: String?,
    operatingMode: OperatingMode,
    profiles: List<OmegaProfile>,
    activeProfile: OmegaProfile,
    securitySettings: OmegaSecuritySettings,
    onSelectNode: (OmegaServerNode) -> Unit,
    onAddNode: (OmegaServerNode) -> Unit,
    onDeleteNode: (String) -> Unit,
    onSelectMode: (OperatingMode) -> Unit,
    onSelectProfile: (OmegaProfile) -> Unit,
    onUpdateSecurity: ((OmegaSecuritySettings) -> OmegaSecuritySettings) -> Unit,
    onProbeNode: (OmegaServerNode) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var templateNode by remember { mutableStateOf<OmegaServerNode?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("omega_servers_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SERVERS, PROFILES & STATIC IP",
                        color = OmegaLavenderGlow,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Network Endpoints",
                        color = OmegaTextPrimary,
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OmegaViolet),
                    modifier = Modifier.testTag("add_server_node_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Server", fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold)
                }
            }

            // Operating Mode Card
            OmegaGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "OPERATING MODE",
                        color = OmegaLavenderGlow,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OperatingMode.entries.forEach { mode ->
                            val selected = mode == operatingMode
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) OmegaViolet else OmegaGlassInset)
                                    .border(
                                        1.dp,
                                        if (selected) OmegaLavenderGlow else OmegaGlassBorder,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectMode(mode) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.shortLabel,
                                    color = Color.White,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                    Text(
                        text = operatingMode.description,
                        color = OmegaTextSecondary,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp
                    )
                }
            }

            // Real Server Nodes List
            OmegaGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CONFIGURED SERVER NODES (${nodes.size})",
                            color = OmegaLavenderGlow,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "No mock nodes bundled",
                            color = OmegaTextMuted,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.sp
                        )
                    }

                    if (nodes.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(OmegaGlassInset)
                                .border(1.dp, OmegaGlassBorder, RoundedCornerShape(16.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = OmegaVioletBright,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No real servers configured yet",
                                color = OmegaTextPrimary,
                                fontFamily = SpaceGroteskFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Add your own WireGuard, OpenVPN, VLESS, Trojan, or SOCKS5/HTTP endpoint, or import directly from 3X-UI / Marzban in Panel API.",
                                color = OmegaTextSecondary,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        nodes.forEach { node ->
                            val isSelected = node.id == activeNodeId
                            ServerNodeCard(
                                node = node,
                                selected = isSelected,
                                onSelect = { onSelectNode(node) },
                                onProbe = { onProbeNode(node) },
                                onTemplates = { templateNode = node },
                                onDelete = { onDeleteNode(node.id) }
                            )
                        }
                    }
                }
            }

            // 5 Specialized Network Profiles
            OmegaGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "SPECIALIZED NETWORK PROFILES (01–05)",
                        color = OmegaLavenderGlow,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )

                    profiles.forEach { profile ->
                        val selected = profile.id == activeProfile.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) Brush.horizontalGradient(
                                        listOf(OmegaViolet.copy(alpha = 0.36f), Color(0xFF211748))
                                    ) else Brush.horizontalGradient(listOf(OmegaGlassInset, OmegaGlassInset))
                                )
                                .border(
                                    1.dp,
                                    if (selected) OmegaVioletBright else OmegaGlassBorder,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable { onSelectProfile(profile) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) OmegaViolet else Color(0xFF282047)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = profile.code,
                                    color = Color.White,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.title,
                                    color = OmegaTextPrimary,
                                    fontFamily = SpaceGroteskFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${profile.subtitle} · DNS ${profile.dnsServer}",
                                    color = OmegaTextSecondary,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (profile.lockStaticIp) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = "Static IP lock",
                                    tint = OmegaWarning,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (selected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Active profile",
                                    tint = OmegaSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "Note: Instagram Stable locks egress IP checks and disables rotation during active sessions. It never claims to bypass platform security checks or guarantee account acceptance.",
                        color = OmegaTextMuted,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp
                    )
                }
            }

            // Per-App Routing (zero QUERY_ALL_PACKAGES!)
            OmegaGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "PER-APP ROUTING",
                        color = OmegaLavenderGlow,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (securitySettings.includeOnlySelectedApps) "Include only listed apps" else "Exclude listed apps (bypass VPN)",
                                color = OmegaTextPrimary,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Comma-separated package IDs (e.g. com.instagram.android)",
                                color = OmegaTextMuted,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = securitySettings.includeOnlySelectedApps,
                            onCheckedChange = { checked ->
                                onUpdateSecurity { it.copy(includeOnlySelectedApps = checked) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = OmegaViolet
                            )
                        )
                    }

                    OutlinedTextField(
                        value = securitySettings.perAppPackages,
                        onValueChange = { v -> onUpdateSecurity { it.copy(perAppPackages = v) } },
                        placeholder = { Text("com.instagram.android, com.android.chrome", color = OmegaTextMuted, fontSize = 12.sp) },
                        colors = omegaFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showAddDialog) {
        AddServerNodeDialog(
            onSave = { node ->
                onAddNode(node)
                showAddDialog = false
                Toast.makeText(context, "Saved node '${node.name}'", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showAddDialog = false }
        )
    }

    templateNode?.let { node ->
        ConfigTemplateDialog(
            node = node,
            onCopy = { label, text ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText(label, text))
                Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { templateNode = null }
        )
    }
}

@Composable
private fun ServerNodeCard(
    node: OmegaServerNode,
    selected: Boolean,
    onSelect: () -> Unit,
    onProbe: () -> Unit,
    onTemplates: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Color(0xFF281C58) else OmegaGlassInset)
            .border(
                1.dp,
                if (selected) OmegaVioletBright else OmegaGlassBorder,
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OmegaFlagBadge(countryCode = node.countryCode, size = 38.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = node.name,
                    color = OmegaTextPrimary,
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (node.staticVerifiedByProvider) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "STATIC",
                        color = OmegaSuccess,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = "${node.host}:${node.port} · ${node.vpnProtocol}" +
                    if (node.proxyHost.isNotBlank()) " + ${node.proxyType}" else "",
                color = OmegaTextSecondary,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onProbe) {
            Icon(Icons.Rounded.NetworkCheck, contentDescription = "Probe node latency", tint = OmegaLavenderGlow, modifier = Modifier.size(19.dp))
        }
        IconButton(onClick = onTemplates) {
            Icon(Icons.Rounded.Shield, contentDescription = "View WireGuard/OpenVPN config", tint = OmegaTextSecondary, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.Delete, contentDescription = "Delete node", tint = OmegaError, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun AddServerNodeDialog(
    onSave: (OmegaServerNode) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("DE") }
    var city by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("51820") }
    var protocol by remember { mutableStateOf(VpnProtocolType.WIREGUARD) }
    var proxyHost by remember { mutableStateOf("") }
    var proxyPort by remember { mutableStateOf("1080") }
    var proxyType by remember { mutableStateOf(ProxyProtocolType.SOCKS5) }
    var expectedStaticIp by remember { mutableStateOf("") }
    var providerName by remember { mutableStateOf("") }
    var staticVerified by remember { mutableStateOf(false) }
    var wgPubKey by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = OmegaGlassCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, OmegaGlassBorderViolet, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("ADD REAL SERVER NODE", color = OmegaLavenderGlow, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Node Label") },
                    placeholder = { Text("e.g. Frankfurt-WG-01") },
                    singleLine = true,
                    colors = omegaFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = country,
                        onValueChange = { if (it.length <= 2) country = it.uppercase() },
                        label = { Text("ISO") },
                        singleLine = true,
                        colors = omegaFieldColors(),
                        modifier = Modifier.weight(0.7f)
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City / Region") },
                        singleLine = true,
                        colors = omegaFieldColors(),
                        modifier = Modifier.weight(1.3f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("Host / Domain") },
                        singleLine = true,
                        colors = omegaFieldColors(),
                        modifier = Modifier.weight(1.6f)
                    )
                    OutlinedTextField(
                        value = port,
                        onValueChange = { if (it.length <= 5 && it.all(Char::isDigit)) port = it },
                        label = { Text("Port") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = omegaFieldColors(),
                        modifier = Modifier.weight(0.9f)
                    )
                }

                // Protocol chips
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VpnProtocolType.entries.forEach { p ->
                        val selected = protocol == p
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) OmegaViolet else OmegaGlassInset)
                                .border(1.dp, if (selected) OmegaLavenderGlow else OmegaGlassBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    protocol = p
                                    port = when (p) {
                                        VpnProtocolType.WIREGUARD -> "51820"
                                        VpnProtocolType.OPENVPN -> "1194"
                                        else -> "443"
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(p.label, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (protocol == VpnProtocolType.WIREGUARD) {
                    OutlinedTextField(
                        value = wgPubKey,
                        onValueChange = { wgPubKey = it },
                        label = { Text("WireGuard Server Public Key (Optional)") },
                        singleLine = true,
                        colors = omegaFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = proxyHost,
                        onValueChange = { proxyHost = it },
                        label = { Text("Chained Proxy Host") },
                        singleLine = true,
                        colors = omegaFieldColors(),
                        modifier = Modifier.weight(1.5f)
                    )
                    OutlinedTextField(
                        value = proxyPort,
                        onValueChange = { if (it.length <= 5 && it.all(Char::isDigit)) proxyPort = it },
                        label = { Text("Port") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = omegaFieldColors(),
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProxyProtocolType.entries.forEach { pt ->
                        val sel = proxyType == pt
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) OmegaViolet.copy(alpha = 0.7f) else OmegaGlassInset)
                                .clickable { proxyType = pt }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(pt.label, color = Color.White, fontSize = 10.5.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = expectedStaticIp,
                    onValueChange = { expectedStaticIp = it },
                    label = { Text("Expected Static Egress IP (Optional)") },
                    singleLine = true,
                    colors = omegaFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = providerName,
                    onValueChange = { providerName = it },
                    label = { Text("Provider Name (Optional)") },
                    singleLine = true,
                    colors = omegaFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Static IP verified by provider",
                        color = OmegaTextSecondary,
                        fontSize = 12.sp
                    )
                    Switch(
                        checked = staticVerified,
                        onCheckedChange = { staticVerified = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = OmegaViolet)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = onDismiss) { Text("Cancel", color = OmegaTextSecondary) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = host.isNotBlank() && port.toIntOrNull() in 1..65535,
                        onClick = {
                            onSave(
                                OmegaServerNode(
                                    name = name.trim().ifBlank { "${country.ifBlank { "XX" }}-Node" },
                                    countryCode = country.trim().ifBlank { "XX" },
                                    city = city.trim(),
                                    host = host.trim(),
                                    port = port.toIntOrNull() ?: 443,
                                    vpnProtocol = protocol.name,
                                    proxyType = proxyType.name,
                                    proxyHost = proxyHost.trim(),
                                    proxyPort = proxyPort.toIntOrNull() ?: 1080,
                                    expectedStaticIp = expectedStaticIp.trim(),
                                    providerName = providerName.trim(),
                                    staticVerifiedByProvider = staticVerified,
                                    wgPublicKey = wgPubKey.trim()
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = OmegaViolet)
                    ) {
                        Text("Save Node", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfigTemplateDialog(
    node: OmegaServerNode,
    onCopy: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val wgText = remember(node) { NetworkTelemetryEngine.buildWireGuardTemplate(node) }
    val ovpnText = remember(node) { NetworkTelemetryEngine.buildOpenVpnTemplate(node) }
    var tab by remember { mutableStateOf(0) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = OmegaGlassCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, OmegaGlassBorderViolet, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("CLIENT CONFIG TEMPLATES", color = OmegaLavenderGlow, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("WireGuard .conf", "OpenVPN .ovpn").forEachIndexed { idx, label ->
                        val sel = tab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) OmegaViolet else OmegaGlassInset)
                                .clickable { tab = idx }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                val content = if (tab == 0) wgText else ovpnText
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(OmegaGlassInset)
                        .border(1.dp, OmegaGlassBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = content,
                        color = OmegaLavenderGlow,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = onDismiss) { Text("Close", color = OmegaTextSecondary) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onCopy(if (tab == 0) "WireGuard .conf" else "OpenVPN .ovpn", content) },
                        colors = ButtonDefaults.buttonColors(containerColor = OmegaViolet)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Template")
                    }
                }
            }
        }
    }
}

@Composable
fun omegaFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = OmegaTextPrimary,
    unfocusedTextColor = OmegaTextPrimary,
    focusedBorderColor = OmegaVioletBright,
    unfocusedBorderColor = OmegaGlassBorder,
    focusedContainerColor = OmegaGlassInset,
    unfocusedContainerColor = OmegaGlassInset,
    focusedLabelColor = OmegaLavenderGlow,
    unfocusedLabelColor = OmegaTextMuted
)

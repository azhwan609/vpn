package com.example.ui.omega

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ProxyProtocol
import com.example.omega.CheckStatus
import com.example.omega.CreatedServerClient
import com.example.omega.OmegaSecuritySettings
import com.example.omega.OmegaServerNode
import com.example.omega.PanelInboundSummary
import com.example.omega.PanelType
import com.example.omega.ServerPanelProfile
import com.example.omega.ValidationCheckItem
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OmegaError
import com.example.ui.theme.OmegaGlassBorder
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
fun OmegaValidationScreen(
    securitySettings: OmegaSecuritySettings,
    validationChecks: List<ValidationCheckItem>,
    isValidating: Boolean,
    panelProfile: ServerPanelProfile,
    panelPassword: String,
    panelInbounds: List<PanelInboundSummary>,
    isPanelBusy: Boolean,
    panelStatusMessage: String?,
    lastCreatedClient: CreatedServerClient?,
    onUpdateSecurity: ((OmegaSecuritySettings) -> OmegaSecuritySettings) -> Unit,
    onRunValidationSuite: () -> Unit,
    onSavePanelCredentials: (ServerPanelProfile, String) -> Unit,
    onFetch3xUiInbounds: (ServerPanelProfile, String) -> Unit,
    onCreate3xUiClient: (ServerPanelProfile, String, PanelInboundSummary, String, Int, Int) -> Unit,
    onCreateMarzbanUser: (ServerPanelProfile, String, String, ProxyProtocol, Int, Int) -> Unit,
    onImportCreatedUri: (String) -> Unit,
    controlPlaneNodes: List<OmegaServerNode> = emptyList(),
    onImportControlPlaneNodes: (List<OmegaServerNode>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var baseUrl by remember(panelProfile.baseUrl) { mutableStateOf(panelProfile.baseUrl) }
    var panelType by remember(panelProfile.panelType) {
        mutableStateOf(runCatching { PanelType.valueOf(panelProfile.panelType) }.getOrDefault(PanelType.THREE_X_UI))
    }
    var username by remember(panelProfile.username) { mutableStateOf(panelProfile.username) }
    var password by remember(panelPassword) { mutableStateOf(panelPassword) }
    var allowInsecureTls by remember(panelProfile.allowInsecureTls) { mutableStateOf(panelProfile.allowInsecureTls) }
    var showPassword by remember { mutableStateOf(false) }

    var clientLabel by remember { mutableStateOf("omega-client-01") }
    var dataLimitGb by remember { mutableStateOf("50") }
    var expiryDays by remember { mutableStateOf("30") }
    var marzbanProtocol by remember { mutableStateOf(ProxyProtocol.VLESS) }

    val currentProfile = ServerPanelProfile(
        baseUrl = baseUrl.trim(),
        panelType = panelType.name,
        username = username.trim(),
        allowInsecureTls = allowInsecureTls
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("omega_security_panel_screen"),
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
            Column {
                Text(
                    text = "LIVE SERVER API & VERIFICATION",
                    color = OmegaLavenderGlow,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Security & Panel API",
                    color = OmegaTextPrimary,
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // CONTROL PLANE SYNC (RENDER GO API)
            ControlPlaneSyncCard(
                localNodes = controlPlaneNodes,
                onRemoteNodes = onImportControlPlaneNodes,
                modifier = Modifier.fillMaxWidth()
            )

            // 1. REAL 3X-UI / X-UI & MARZBAN API CONNECTOR
            OmegaGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Hub, contentDescription = null, tint = OmegaVioletBright, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SERVER PANEL API (3X-UI / MARZBAN)",
                            color = OmegaLavenderGlow,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Connect directly to your own VPS panel to create real VLESS / Trojan clients. Credentials are encrypted with Android Keystore AES-256-GCM.",
                        color = OmegaTextSecondary,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PanelType.entries.forEach { pt ->
                            val selected = panelType == pt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) OmegaViolet else OmegaGlassInset)
                                    .border(1.dp, if (selected) OmegaLavenderGlow else OmegaGlassBorder, RoundedCornerShape(14.dp))
                                    .clickable { panelType = pt }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(pt.label, color = Color.White, fontFamily = SpaceGroteskFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("Panel Base URL (HTTPS recommended)") },
                        placeholder = { Text("https://panel.yourdomain.com:2053") },
                        singleLine = true,
                        colors = omegaFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("panel_url_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Admin Username") },
                            singleLine = true,
                            colors = omegaFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            singleLine = true,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Toggle password visibility",
                                        tint = OmegaTextSecondary
                                    )
                                }
                            },
                            colors = omegaFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.2f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allow Self-Signed TLS / HTTP", color = OmegaTextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                            Text("Enable only for your own private test VPS", color = OmegaWarning, fontSize = 10.5.sp)
                        }
                        Switch(
                            checked = allowInsecureTls,
                            onCheckedChange = { allowInsecureTls = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = OmegaWarning)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onSavePanelCredentials(currentProfile, password)
                                Toast.makeText(context, "Panel credentials encrypted & saved", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save Vault", color = OmegaLavenderGlow, fontSize = 12.sp)
                        }
                        Button(
                            enabled = !isPanelBusy && baseUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank(),
                            onClick = {
                                if (panelType == PanelType.THREE_X_UI) {
                                    onFetch3xUiInbounds(currentProfile, password)
                                } else {
                                    onCreateMarzbanUser(
                                        currentProfile,
                                        password,
                                        clientLabel,
                                        marzbanProtocol,
                                        dataLimitGb.toIntOrNull() ?: 50,
                                        expiryDays.toIntOrNull() ?: 30
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OmegaViolet),
                            modifier = Modifier.weight(1.3f).testTag("panel_connect_button")
                        ) {
                            if (isPanelBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Working…", fontSize = 12.sp)
                            } else {
                                Text(
                                    if (panelType == PanelType.THREE_X_UI) "Fetch Inbounds" else "Create Real User",
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    // New client parameters
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = clientLabel,
                            onValueChange = { clientLabel = it },
                            label = { Text("Client Label") },
                            singleLine = true,
                            colors = omegaFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = dataLimitGb,
                            onValueChange = { if (it.all(Char::isDigit)) dataLimitGb = it },
                            label = { Text("GB") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = omegaFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.7f)
                        )
                        OutlinedTextField(
                            value = expiryDays,
                            onValueChange = { if (it.all(Char::isDigit)) expiryDays = it },
                            label = { Text("Days") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = omegaFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.7f)
                        )
                    }

                    if (panelType == PanelType.MARZBAN) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ProxyProtocol.entries.forEach { proto ->
                                val sel = marzbanProtocol == proto
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (sel) OmegaViolet.copy(alpha = 0.65f) else OmegaGlassInset)
                                        .clickable { marzbanProtocol = proto }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(proto.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    if (!panelStatusMessage.isNullOrBlank()) {
                        Text(
                            text = panelStatusMessage,
                            color = if (panelStatusMessage.startsWith("Error")) OmegaError else OmegaSuccess,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp
                        )
                    }

                    // 3X-UI Fetched Inbounds -> Create Real Client Button
                    if (panelInbounds.isNotEmpty() && panelType == PanelType.THREE_X_UI) {
                        panelInbounds.forEach { inbound ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(OmegaGlassInset)
                                    .border(1.dp, OmegaGlassBorder, RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${inbound.remark} (${inbound.protocol.uppercase()})",
                                        color = OmegaTextPrimary,
                                        fontFamily = SpaceGroteskFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Port ${inbound.port} · ${inbound.network} · ${inbound.security}",
                                        color = OmegaTextSecondary,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.5.sp
                                    )
                                }
                                Button(
                                    enabled = !isPanelBusy,
                                    onClick = {
                                        onCreate3xUiClient(
                                            currentProfile,
                                            password,
                                            inbound,
                                            clientLabel,
                                            dataLimitGb.toIntOrNull() ?: 50,
                                            expiryDays.toIntOrNull() ?: 30
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = OmegaViolet),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Create Client", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Newly created real server URI output
                    lastCreatedClient?.let { created ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0C2621))
                                .border(1.dp, OmegaSuccess.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Created ${created.protocol} client: ${created.emailOrUsername}",
                                color = OmegaSuccess,
                                fontFamily = SpaceGroteskFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = created.shareUri,
                                color = OmegaTextPrimary,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.5.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Client URI", created.shareUri))
                                        Toast.makeText(context, "Real client URI copied", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = OmegaSuccess, contentColor = Color.Black),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy URI", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onImportCreatedUri(created.shareUri) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.AddLink, contentDescription = null, modifier = Modifier.size(15.dp), tint = OmegaLavenderGlow)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Open in Builder", color = OmegaLavenderGlow, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
            }

            // 2. SECURITY & LEAK PROTECTION CONTROLS
            OmegaGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "SECURITY & LEAK PROTECTION",
                        color = OmegaLavenderGlow,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )

                    SecuritySwitchRow(
                        title = "Kill Switch (TUN Blocking)",
                        subtitle = "Set blocking mode on Android VpnService builder",
                        checked = securitySettings.killSwitchEnabled,
                        onCheckedChange = { c -> onUpdateSecurity { it.copy(killSwitchEnabled = c) } }
                    )
                    SecuritySwitchRow(
                        title = "DNS Leak Protection",
                        subtitle = "Pin encrypted/custom DNS server on TUN interface",
                        checked = securitySettings.dnsLeakProtection,
                        onCheckedChange = { c -> onUpdateSecurity { it.copy(dnsLeakProtection = c) } }
                    )
                    SecuritySwitchRow(
                        title = "IPv6 Leak Protection",
                        subtitle = "Route ::/0 inside tunnel to prevent IPv6 leaks",
                        checked = securitySettings.ipv6LeakProtection,
                        onCheckedChange = { c -> onUpdateSecurity { it.copy(ipv6LeakProtection = c) } }
                    )
                    SecuritySwitchRow(
                        title = "Auto Reconnect & Smart Failover",
                        subtitle = "Recover tunnel state on Wi-Fi / Mobile handoff",
                        checked = securitySettings.autoReconnect,
                        onCheckedChange = { c -> onUpdateSecurity { it.copy(autoReconnect = c) } }
                    )

                    OutlinedTextField(
                        value = securitySettings.dnsServer,
                        onValueChange = { v -> onUpdateSecurity { it.copy(dnsServer = v) } },
                        label = { Text("Pinned DNS Server (e.g. 1.1.1.1 or 9.9.9.9)") },
                        singleLine = true,
                        colors = omegaFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 3. REAL-WORLD VALIDATION SUITE
            OmegaGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "REAL-WORLD VALIDATION SUITE",
                                color = OmegaLavenderGlow,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Every result is measured live — never simulated.",
                                color = OmegaTextMuted,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp
                            )
                        }
                        Button(
                            enabled = !isValidating,
                            onClick = onRunValidationSuite,
                            colors = ButtonDefaults.buttonColors(containerColor = OmegaViolet),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("run_validation_button")
                        ) {
                            if (isValidating) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Run Checks", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    validationChecks.forEach { check ->
                        val (color, icon) = when (check.status) {
                            CheckStatus.PASS -> OmegaSuccess to Icons.Rounded.CheckCircle
                            CheckStatus.WARN -> OmegaWarning to Icons.Rounded.WarningAmber
                            CheckStatus.FAIL -> OmegaError to Icons.Rounded.ErrorOutline
                            CheckStatus.PENDING -> OmegaTextMuted to Icons.Rounded.HourglassEmpty
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(OmegaGlassInset)
                                .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = check.status.name, tint = color, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = check.title,
                                    color = OmegaTextPrimary,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = check.detail,
                                    color = OmegaTextSecondary,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SecuritySwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = OmegaTextPrimary, fontFamily = PlusJakartaSansFamily, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = OmegaTextMuted, fontFamily = PlusJakartaSansFamily, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = OmegaViolet
            )
        )
    }
}

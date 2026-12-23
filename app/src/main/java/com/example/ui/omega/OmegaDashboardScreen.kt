package com.example.ui.omega

import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.MtProxyLink
import com.example.data.ProxyConfigEngine
import com.example.omega.OmegaConnectionState
import com.example.omega.OmegaServerNode
import com.example.omega.OperatingMode
import com.example.omega.TelemetrySnapshot
import com.example.omega.formatBytesPerSec
import com.example.omega.formatDurationClock
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OmegaError
import com.example.ui.theme.OmegaLavenderGlow
import com.example.ui.theme.OmegaSuccess
import com.example.ui.theme.OmegaTextMuted
import com.example.ui.theme.OmegaTextPrimary
import com.example.ui.theme.OmegaTextSecondary
import com.example.ui.theme.OmegaViolet
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.delay

/**
 * THE single Turbo page (the preserved reference screenshot, de-cluttered).
 * Kept: globe + session clock with the slowly pulsing brand, Standby/Connected status,
 * Download / Upload / Ping, the big power button, the Location card, and a one-line
 * Floating Ball entry (the only way Android allows enabling an accessibility service
 * is from system Settings, so this row deep-links there). Nothing else.
 */
@Composable
fun OmegaDashboardScreen(
    connectionState: OmegaConnectionState,
    operatingMode: OperatingMode,
    activeNode: OmegaServerNode?,
    telemetry: TelemetrySnapshot,
    mtProxyLink: String,
    mtProxyActivationPending: Boolean,
    onPowerToggle: () -> Unit,
    onRunProbe: () -> Unit,
    onApplyTurboSetup: (vpnUri: String, mtProxyLink: String) -> Result<Unit>,
    onActivateMtProxy: () -> Unit,
    floatingBallEnabled: Boolean,
    onOpenFloatingBallSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showSetup by remember { mutableStateOf(false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val connectedAt = (connectionState as? OmegaConnectionState.Connected)?.connectedAtEpochMs
    LaunchedEffect(connectedAt) {
        while (connectedAt != null) { nowMs = System.currentTimeMillis(); delay(1000L) }
    }
    val elapsedSeconds = if (connectedAt != null) ((nowMs - connectedAt) / 1000L).coerceAtLeast(0L) else 0L
    val isConnected = connectionState is OmegaConnectionState.Connected
    val isConnecting = connectionState is OmegaConnectionState.Preparing ||
        connectionState is OmegaConnectionState.Connecting ||
        connectionState is OmegaConnectionState.Verifying
    val statusText = when (connectionState) {
        is OmegaConnectionState.Connected -> "Connected"
        is OmegaConnectionState.Preparing -> "Preparing"
        is OmegaConnectionState.Connecting -> "Connecting"
        is OmegaConnectionState.Verifying -> "Verifying"
        is OmegaConnectionState.Failed -> "Failed"
        OmegaConnectionState.Disconnected -> if (activeNode == null) "No Server" else "Standby"
    }
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp).testTag("omega_dashboard_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (connectionState is OmegaConnectionState.Failed) {
            StatusBanner(connectionState.reason, OmegaError)
        } else if (telemetry.unexpectedIpChangeAlert != null) {
            StatusBanner(telemetry.unexpectedIpChangeAlert!!, Color(0xFFF5A623))
        }
        OmegaGlassCard(cornerRadius = 30.dp, modifier = Modifier.fillMaxWidth().height(250.dp)) {
            OmegaDottedGlobe(isActive = isConnected, modifier = Modifier.fillMaxWidth().fillMaxHeight(0.62f).align(Alignment.BottomCenter))
            Column(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(top = 24.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ShiwaPulseBrand()
                Spacer(Modifier.height(4.dp))
                Text(formatDurationClock(elapsedSeconds), color = OmegaTextPrimary, fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold, fontSize = 40.sp, maxLines = 1)
                Spacer(Modifier.height(8.dp))
                Text(if (isConnected) "Connected Time" else statusText, color = if (isConnected) OmegaSuccess else OmegaTextSecondary, fontFamily = PlusJakartaSansFamily, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    (connectionState as? OmegaConnectionState.Connected)?.verifiedEgressIp ?: telemetry.observedEgressIp ?: "Turbo \u00b7 VPN + MTProxy",
                    color = OmegaLavenderGlow.copy(alpha = 0.9f), fontFamily = JetBrainsMonoFamily, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatMiniCard("Download", if (telemetry.downloadBytesPerSec > 0) formatBytesPerSec(telemetry.downloadBytesPerSec) else "0 B/s", Icons.Rounded.ArrowDownward, onRunProbe, Modifier.weight(1f))
            StatMiniCard("Upload", if (telemetry.uploadBytesPerSec > 0) formatBytesPerSec(telemetry.uploadBytesPerSec) else "0 B/s", Icons.Rounded.ArrowUpward, onRunProbe, Modifier.weight(1f))
            StatMiniCard("Ping", telemetry.pingMs?.let { "$it ms" } ?: "\u2014", Icons.Rounded.Radar, onRunProbe, Modifier.weight(1f))
        }
        OmegaGlassCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth().height(168.dp).testTag("power_control_card")) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                OmegaPowerButton(isConnected = isConnected, isConnecting = isConnecting, hasError = connectionState is OmegaConnectionState.Failed, onClick = onPowerToggle, modifier = Modifier.padding(bottom = 26.dp).testTag("omega_power_button"))
                Text(
                    when (connectionState) {
                        is OmegaConnectionState.Connected -> "Disconnect"
                        is OmegaConnectionState.Preparing -> connectionState.message
                        is OmegaConnectionState.Connecting -> connectionState.step
                        is OmegaConnectionState.Verifying -> "Verifying egress\u2026"
                        is OmegaConnectionState.Failed -> "Retry Turbo"
                        OmegaConnectionState.Disconnected -> "Connect \u00b7 Turbo"
                    },
                    color = OmegaTextSecondary, fontFamily = PlusJakartaSansFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp, start = 16.dp, end = 16.dp)
                )
            }
        }
        if (isConnected && mtProxyActivationPending) {
            Button(onClick = onActivateMtProxy, colors = ButtonDefaults.buttonColors(containerColor = OmegaViolet), modifier = Modifier.fillMaxWidth().testTag("activate_mtproxy_button")) {
                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(8.dp))
                Text("Activate MTProxy in Telegram", fontWeight = FontWeight.Bold)
            }
        }
        OmegaGlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth().clickable { showSetup = true }) {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Location: ${activeNode?.name ?: "Render"}", color = OmegaTextPrimary, fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(activeNode?.let { "${it.host}:${it.port} \u00b7 ${it.vpnProtocol}" } ?: "Tap to paste your VPN config", color = OmegaTextMuted, fontFamily = JetBrainsMonoFamily, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (mtProxyLink.isBlank()) "MTProxy: not set (Telegram uses Turbo route only)" else "MTProxy: set \u00b7 rides inside the VPN tunnel", color = OmegaLavenderGlow, fontSize = 10.5.sp, maxLines = 1)
                }
                Icon(Icons.Rounded.Settings, contentDescription = "Turbo setup", tint = OmegaTextSecondary)
            }
        }
        OmegaGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth().clickable { onOpenFloatingBallSettings() }.testTag("floating_ball_settings")) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Accessibility, contentDescription = "Floating ball", tint = OmegaLavenderGlow, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Floating Ball", color = OmegaTextPrimary, fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
                Text(
                    if (floatingBallEnabled) "On - tap ball = VPN on/off" else "Tap to enable in Accessibility",
                    color = if (floatingBallEnabled) OmegaSuccess else OmegaLavenderGlow, fontSize = 10.5.sp, maxLines = 1
                )
            }
        }
        Text("Web \u2192 encrypted VPN \u00b7 Telegram \u2192 Turbo route + MTProxy in Telegram", color = OmegaTextMuted, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
    if (showSetup) {
        TurboSetupDialog(
            initialVpnUri = activeNode?.shareUri ?: "",
            initialMtLink = mtProxyLink,
            onDismiss = { showSetup = false },
            onApply = { vpnUri, mtLink ->
                onApplyTurboSetup(vpnUri, mtLink).onSuccess {
                    showSetup = false
                    Toast.makeText(context, "Turbo ready: VPN + MTProxy configured", Toast.LENGTH_SHORT).show()
                }.onFailure { Toast.makeText(context, it.message ?: "Invalid config", Toast.LENGTH_LONG).show() }
            }
        )
    }
}

/**
 * Brand exactly as specified, in the spot the red arrow marked at the top of the
 * VPN page (inside the globe hero, above the clock): a slow, gentle pulse.
 */
@Composable
private fun ShiwaPulseBrand(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shiwa_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.45f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 2400), repeatMode = RepeatMode.Reverse),
        label = "shiwa_alpha"
    )
    val pulseScale by transition.animateFloat(
        initialValue = 0.96f, targetValue = 1.04f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 2400), repeatMode = RepeatMode.Reverse),
        label = "shiwa_scale"
    )
    Text(
        text = "ѕнιwα vpɴ proхy",
        color = OmegaLavenderGlow,
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.5.sp,
        maxLines = 1,
        modifier = modifier
            .graphicsLayer { alpha = pulseAlpha; scaleX = pulseScale; scaleY = pulseScale }
            .testTag("shiwa_pulse_brand")
    )
}

@Composable
private fun StatusBanner(text: String, accent: Color) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(accent.copy(alpha = 0.14f)).border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(text, color = accent, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OmegaGlassCard(cornerRadius = 22.dp, modifier = modifier.height(104.dp).clickable(onClick = onClick)) {
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, contentDescription = label, tint = OmegaLavenderGlow, modifier = Modifier.size(18.dp))
            Column {
                Text(label, color = OmegaTextMuted, fontFamily = PlusJakartaSansFamily, fontSize = 11.sp)
                Text(value, color = OmegaTextPrimary, fontFamily = SpaceGroteskFamily, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun TurboSetupDialog(initialVpnUri: String, initialMtLink: String, onDismiss: () -> Unit, onApply: (String, String) -> Unit) {
    var vpnUri by remember { mutableStateOf(initialVpnUri) }
    var mtLink by remember { mutableStateOf(initialMtLink) }
    var error by remember { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFF17112E), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("TURBO SETUP", color = OmegaLavenderGlow, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("One button turns on both: VPN for everything, MTProxy for Telegram.", color = OmegaTextSecondary, fontSize = 11.5.sp)
                OutlinedTextField(value = vpnUri, onValueChange = { vpnUri = it }, label = { Text("VPN config (vless:// or trojan://)") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mtLink, onValueChange = { mtLink = it }, label = { Text("MTProxy link (tg://proxy?\u2026 or t.me/proxy?\u2026)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = OmegaError, fontSize = 11.sp) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)) { Text("Cancel", color = OmegaTextSecondary) }
                    Button(
                        onClick = {
                            error = when {
                                vpnUri.isNotBlank() && ProxyConfigEngine.parseShareUri(vpnUri.trim()).isFailure -> "VPN config is not a valid vless:// or trojan:// URI"
                                mtLink.isNotBlank() && MtProxyLink.parse(mtLink.trim()).isFailure -> "MTProxy link is invalid (need server, port, secret)"
                                else -> null
                            }
                            if (error == null) onApply(vpnUri.trim(), mtLink.trim())
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = OmegaViolet)
                    ) { Text("Save Turbo", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

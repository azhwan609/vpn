package com.example.ui.omega

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.omega.OmegaConnectionState
import com.example.omega.OmegaProfile
import com.example.omega.OmegaServerNode
import com.example.omega.OperatingMode
import com.example.omega.TelemetrySnapshot
import com.example.omega.formatBytesPerSec
import com.example.omega.formatDurationClock
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OmegaCrownGold
import com.example.ui.theme.OmegaCrownGoldLightBg
import com.example.ui.theme.OmegaError
import com.example.ui.theme.OmegaGlassBorder
import com.example.ui.theme.OmegaGlassBorderViolet
import com.example.ui.theme.OmegaGlassCardElevated
import com.example.ui.theme.OmegaGlassInset
import com.example.ui.theme.OmegaLavenderGlow
import com.example.ui.theme.OmegaObsidianText
import com.example.ui.theme.OmegaOrchidHighlight
import com.example.ui.theme.OmegaPearlMist
import com.example.ui.theme.OmegaPearlWhite
import com.example.ui.theme.OmegaSlateText
import com.example.ui.theme.OmegaSuccess
import com.example.ui.theme.OmegaTextMuted
import com.example.ui.theme.OmegaTextPrimary
import com.example.ui.theme.OmegaTextSecondary
import com.example.ui.theme.OmegaViolet
import com.example.ui.theme.OmegaVioletBright
import com.example.ui.theme.OmegaVioletDeep
import com.example.ui.theme.OmegaWarning
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.delay

/**
 * Authoritative OMEGA TITAN primary dashboard screen.
 * Faithfully reproduces the reference image's glassmorphism cards, tilted globe timer card,
 * 3 metric mini-cards, electric-violet glowing power button, vivid Location card with flag strip,
 * floating pearl-white Static IP/Plan card, and right Share/Dual-Proxy panel.
 *
 * Every displayed metric, IP, status, and timer comes strictly from real runtime telemetry.
 */
@Composable
fun OmegaDashboardScreen(
    connectionState: OmegaConnectionState,
    operatingMode: OperatingMode,
    activeNode: OmegaServerNode?,
    serverNodes: List<OmegaServerNode>,
    activeProfile: OmegaProfile,
    profiles: List<OmegaProfile>,
    telemetry: TelemetrySnapshot,
    shareUriPreview: String,
    isProxyChainActive: Boolean,
    searchQuery: String,
    onPowerToggle: () -> Unit,
    onSelectNode: (OmegaServerNode) -> Unit,
    onSelectProfile: (OmegaProfile) -> Unit,
    onToggleProxyChain: () -> Unit,
    onRunProbe: () -> Unit,
    onOpenServers: () -> Unit,
    onOpenConfigBuilder: () -> Unit,
    onOpenPanelApi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Real elapsed session duration ticker (00:00:00 when disconnected)
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val connectedAt = (connectionState as? OmegaConnectionState.Connected)?.connectedAtEpochMs
    LaunchedEffect(connectedAt) {
        while (connectedAt != null) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val elapsedSeconds = if (connectedAt != null) ((nowMs - connectedAt) / 1000L).coerceAtLeast(0L) else 0L
    val clockText = formatDurationClock(elapsedSeconds)

    val filteredNodes = remember(serverNodes, searchQuery) {
        if (searchQuery.isBlank()) serverNodes
        else serverNodes.filter {
            it.name.contains(searchQuery, true) ||
                it.countryCode.contains(searchQuery, true) ||
                it.city.contains(searchQuery, true) ||
                it.host.contains(searchQuery, true)
        }
    }

    val isConnected = connectionState is OmegaConnectionState.Connected
    val isConnecting = connectionState is OmegaConnectionState.Preparing ||
        connectionState is OmegaConnectionState.Connecting ||
        connectionState is OmegaConnectionState.Verifying
    val hasError = connectionState is OmegaConnectionState.Failed

    val statusBadgeText = when (connectionState) {
        is OmegaConnectionState.Connected -> "Verified"
        is OmegaConnectionState.Preparing -> "Preparing"
        is OmegaConnectionState.Connecting -> "Connecting"
        is OmegaConnectionState.Verifying -> "Verifying"
        is OmegaConnectionState.Failed -> "Failed"
        OmegaConnectionState.Disconnected -> if (activeNode == null) "No Server" else "Standby"
    }

    val pingText = telemetry.pingMs?.let { "$it ms" } ?: "—"
    val uploadText = if (telemetry.uploadBytesPerSec > 0L) formatBytesPerSec(telemetry.uploadBytesPerSec) else "0 B/s"
    val downloadText = if (telemetry.downloadBytesPerSec > 0L) formatBytesPerSec(telemetry.downloadBytesPerSec) else "0 B/s"

    val locationTitle = activeNode?.let {
        it.city.ifBlank { it.name }
    } ?: "Add Server"
    val activeFlagCode = activeNode?.countryCode ?: "XX"

    // Flag strip shows up to 3 quick-switch endpoints (or quick-add region slots when empty)
    val flagStripNodes = filteredNodes.take(3)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("omega_dashboard_screen")
    ) {
        val isWide = maxWidth >= 760.dp

        if (isWide) {
            // === EXPANDED / TABLET / LANDSCAPE: Exact 3-column bento composition from reference image ===
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // LEFT & CENTER AREA (weight 1.9f)
                Column(
                    modifier = Modifier.weight(1.9f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Tilted Globe + Duration Card inside subtle dashed outline box
                        GlobeDurationHeroCard(
                            clockText = clockText,
                            statusText = statusBadgeText,
                            isConnected = isConnected,
                            subtitle = (connectionState as? OmegaConnectionState.Connected)?.verifiedEgressIp
                                ?: telemetry.observedEgressIp
                                ?: activeProfile.title,
                            tiltDegrees = -3.2f,
                            showDashedFrame = true,
                            modifier = Modifier
                                .weight(1.08f)
                                .height(310.dp)
                        )

                        // Right Center Stack: 3 Stat Mini-Cards + Power Button Card
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatMiniCard(
                                    label = "Ping",
                                    value = pingText,
                                    icon = Icons.Rounded.Radar,
                                    onClick = onRunProbe,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniCard(
                                    label = "Upload",
                                    value = uploadText,
                                    icon = Icons.Rounded.ArrowUpward,
                                    onClick = onRunProbe,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniCard(
                                    label = "Download",
                                    value = downloadText,
                                    icon = Icons.Rounded.ArrowDownward,
                                    onClick = onRunProbe,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            PowerControlCard(
                                connectionState = connectionState,
                                operatingMode = operatingMode,
                                onPowerToggle = onPowerToggle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(176.dp)
                            )
                        }
                    }

                    // Bottom Row: Floating Pearl-White Card + Vivid Violet Location Card + Vertical Flag Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FloatingPearlCard(
                            title = "Static IP &\nDual Mode",
                            body = if (activeNode?.staticVerifiedByProvider == true) {
                                "Provider-verified static egress active on ${activeNode.name}."
                            } else {
                                "Connect a 3X-UI / Marzban server or assign a verified dedicated egress IP."
                            },
                            buttonLabel = "Configure Panel",
                            tiltDegrees = -4.2f,
                            onAction = onOpenPanelApi,
                            modifier = Modifier
                                .weight(1.02f)
                                .height(215.dp)
                        )

                        VioletLocationCard(
                            countryCode = activeFlagCode,
                            locationName = locationTitle,
                            statusLabel = statusBadgeText,
                            isConnected = isConnected,
                            providerSubtitle = activeNode?.providerName?.takeIf { it.isNotBlank() }
                                ?: operatingMode.shortLabel,
                            onClick = onOpenServers,
                            modifier = Modifier
                                .weight(1.08f)
                                .height(210.dp)
                        )

                        FlagSelectorStrip(
                            nodes = flagStripNodes,
                            activeNodeId = activeNode?.id,
                            vertical = true,
                            onSelectNode = onSelectNode,
                            onOpenServers = onOpenServers,
                            modifier = Modifier
                                .width(68.dp)
                                .height(210.dp)
                        )
                    }
                }

                // RIGHT AREA: Session / Share / Dual Proxy Chain Panel
                RightShareAndProfilesPanel(
                    operatingMode = operatingMode,
                    isProxyChainActive = isProxyChainActive,
                    shareUriPreview = shareUriPreview,
                    activeProfile = activeProfile,
                    profiles = profiles,
                    telemetry = telemetry,
                    onToggleProxyChain = onToggleProxyChain,
                    onOpenConfigBuilder = onOpenConfigBuilder,
                    onOpenPanelApi = onOpenPanelApi,
                    onRunProbe = onRunProbe,
                    onSelectProfile = onSelectProfile,
                    onCopyUri = {
                        copyText(context, shareUriPreview, "Config copied")
                    },
                    modifier = Modifier.weight(0.95f)
                )
            }
        } else {
            // === COMPACT / PHONE: Exquisite vertical bento preserving every visual element ===
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Status/Alert banner if error or unexpected IP change
                if (connectionState is OmegaConnectionState.Failed) {
                    InlineStatusBanner(
                        text = connectionState.reason,
                        accent = OmegaError
                    )
                } else if (telemetry.unexpectedIpChangeAlert != null) {
                    InlineStatusBanner(
                        text = telemetry.unexpectedIpChangeAlert,
                        accent = OmegaWarning
                    )
                }

                // 1. Hero Dotted Globe & Real Session Clock Card
                GlobeDurationHeroCard(
                    clockText = clockText,
                    statusText = statusBadgeText,
                    isConnected = isConnected,
                    subtitle = (connectionState as? OmegaConnectionState.Connected)?.verifiedEgressIp
                        ?: telemetry.observedEgressIp
                        ?: "Mode: ${operatingMode.shortLabel} · ${activeProfile.title}",
                    tiltDegrees = 0f,
                    showDashedFrame = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                )

                // 2. Ping / Upload / Download Stat Mini-Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMiniCard(
                        label = "Ping",
                        value = pingText,
                        icon = Icons.Rounded.Radar,
                        onClick = onRunProbe,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        label = "Upload",
                        value = uploadText,
                        icon = Icons.Rounded.ArrowUpward,
                        onClick = onRunProbe,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        label = "Download",
                        value = downloadText,
                        icon = Icons.Rounded.ArrowDownward,
                        onClick = onRunProbe,
                        modifier = Modifier.weight(1f)
                    )
                }

                // 3. Central Glowing Power Button Card
                PowerControlCard(
                    connectionState = connectionState,
                    operatingMode = operatingMode,
                    onPowerToggle = onPowerToggle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                )

                // 4. Vivid Electric-Violet Location Card + Vertical Flag Selector Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VioletLocationCard(
                        countryCode = activeFlagCode,
                        locationName = locationTitle,
                        statusLabel = statusBadgeText,
                        isConnected = isConnected,
                        providerSubtitle = activeNode?.providerName?.takeIf { it.isNotBlank() }
                            ?: operatingMode.shortLabel,
                        onClick = onOpenServers,
                        modifier = Modifier
                            .weight(1f)
                            .height(184.dp)
                    )

                    FlagSelectorStrip(
                        nodes = flagStripNodes,
                        activeNodeId = activeNode?.id,
                        vertical = true,
                        onSelectNode = onSelectNode,
                        onOpenServers = onOpenServers,
                        modifier = Modifier
                            .width(66.dp)
                            .height(184.dp)
                    )
                }

                // 5. Right Share / Proxy Chain / Profiles Panel
                RightShareAndProfilesPanel(
                    operatingMode = operatingMode,
                    isProxyChainActive = isProxyChainActive,
                    shareUriPreview = shareUriPreview,
                    activeProfile = activeProfile,
                    profiles = profiles,
                    telemetry = telemetry,
                    onToggleProxyChain = onToggleProxyChain,
                    onOpenConfigBuilder = onOpenConfigBuilder,
                    onOpenPanelApi = onOpenPanelApi,
                    onRunProbe = onRunProbe,
                    onSelectProfile = onSelectProfile,
                    onCopyUri = {
                        copyText(context, shareUriPreview, "Config copied")
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // 6. Floating Pearl-White Static IP / Server Panel Card
                FloatingPearlCard(
                    title = "Static IP & Server API",
                    body = if (activeNode?.staticVerifiedByProvider == true) {
                        "Provider-verified static egress is tagged on ${activeNode.name}. Tap to manage 3X-UI or Marzban."
                    } else {
                        "Connect your own 3X-UI / Marzban server to create real VLESS & Trojan clients and verify egress IP."
                    },
                    buttonLabel = "Open Panel API",
                    tiltDegrees = -1.2f,
                    onAction = onOpenPanelApi,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun GlobeDurationHeroCard(
    clockText: String,
    statusText: String,
    isConnected: Boolean,
    subtitle: String,
    tiltDegrees: Float,
    showDashedFrame: Boolean,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        if (showDashedFrame) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
            ) {
                drawRoundRect(
                    color = OmegaGlassBorder.copy(alpha = 0.25f),
                    cornerRadius = CornerRadius(32.dp.toPx(), 32.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                    )
                )
            }
        }

        OmegaGlassCard(
            cornerRadius = 30.dp,
            borderColor = if (isConnected) OmegaSuccess.copy(alpha = 0.55f) else OmegaGlassBorderViolet,
            modifier = Modifier
                .fillMaxSize()
                .rotate(tiltDegrees)
        ) {
            // Glowing Dotted Globe anchored at the bottom half
            OmegaDottedGlobe(
                isActive = isConnected,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.62f)
                    .align(Alignment.BottomCenter)
            )

            // Large tabular duration readout + status pill anchored at top
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = 26.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = clockText,
                    color = OmegaTextPrimary,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 42.sp,
                    letterSpacing = (-1).sp,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xB82B2349))
                        .border(
                            0.9.dp,
                            if (isConnected) OmegaSuccess.copy(alpha = 0.6f) else OmegaGlassBorder,
                            RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isConnected) "Connected Time" else statusText,
                        color = if (isConnected) OmegaSuccess else OmegaTextSecondary,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = subtitle,
                    color = OmegaLavenderGlow.copy(alpha = 0.85f),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OmegaGlassCard(
        cornerRadius = 22.dp,
        modifier = modifier
            .height(114.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF282047))
                    .border(0.8.dp, OmegaGlassBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = OmegaLavenderGlow,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column {
                Text(
                    text = label,
                    color = OmegaTextMuted,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.sp,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = value,
                    color = OmegaTextPrimary,
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PowerControlCard(
    connectionState: OmegaConnectionState,
    operatingMode: OperatingMode,
    onPowerToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isConnected = connectionState is OmegaConnectionState.Connected
    val isConnecting = connectionState is OmegaConnectionState.Preparing ||
        connectionState is OmegaConnectionState.Connecting ||
        connectionState is OmegaConnectionState.Verifying
    val hasError = connectionState is OmegaConnectionState.Failed

    val labelText = when (connectionState) {
        is OmegaConnectionState.Connected -> "Disconnect"
        is OmegaConnectionState.Preparing -> connectionState.message
        is OmegaConnectionState.Connecting -> connectionState.step
        is OmegaConnectionState.Verifying -> "Verifying egress…"
        is OmegaConnectionState.Failed -> "Retry Connection"
        OmegaConnectionState.Disconnected -> "Connect · ${operatingMode.shortLabel}"
    }

    OmegaGlassCard(
        cornerRadius = 28.dp,
        borderColor = when {
            isConnected -> OmegaSuccess.copy(alpha = 0.55f)
            hasError -> OmegaError.copy(alpha = 0.6f)
            else -> OmegaGlassBorderViolet
        },
        modifier = modifier.testTag("power_control_card")
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            OmegaPowerButton(
                isConnected = isConnected,
                isConnecting = isConnecting,
                hasError = hasError,
                onClick = onPowerToggle,
                modifier = Modifier
                    .padding(bottom = 20.dp)
                    .testTag("omega_power_button")
            )

            Text(
                text = labelText,
                color = when {
                    isConnected -> OmegaTextPrimary
                    hasError -> OmegaError
                    else -> OmegaTextSecondary
                },
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}

@Composable
private fun VioletLocationCard(
    countryCode: String,
    locationName: String,
    statusLabel: String,
    isConnected: Boolean,
    providerSubtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .shadow(20.dp, shape, spotColor = OmegaVioletBright.copy(alpha = 0.6f))
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF472AE2),
                        OmegaViolet,
                        Color(0xFF6B4DFF)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.38f), Color.Transparent)
                ),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(18.dp)
            .testTag("location_card")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OmegaFlagBadge(countryCode = countryCode, size = 46.dp)

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isConnected) OmegaSuccess else OmegaLavenderGlow)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = statusLabel,
                            color = Color.White,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            Column {
                Text(
                    text = "Location · $providerSubtitle",
                    color = Color.White.copy(alpha = 0.78f),
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = locationName,
                    color = Color.White,
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FlagSelectorStrip(
    nodes: List<OmegaServerNode>,
    activeNodeId: String?,
    vertical: Boolean,
    onSelectNode: (OmegaServerNode) -> Unit,
    onOpenServers: () -> Unit,
    modifier: Modifier = Modifier
) {
    OmegaGlassCard(
        cornerRadius = 30.dp,
        modifier = modifier
    ) {
        val displayCodes = if (nodes.isNotEmpty()) {
            nodes
        } else {
            emptyList()
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            if (displayCodes.isEmpty()) {
                // Honest placeholder region slots that route user to add real server nodes
                listOf("SG", "US", "JP").forEach { code ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onOpenServers)
                            .padding(2.dp)
                    ) {
                        OmegaFlagBadge(countryCode = code, size = 40.dp)
                    }
                }
            } else {
                displayCodes.forEach { node ->
                    val selected = node.id == activeNodeId
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .border(
                                width = if (selected) 2.dp else 0.dp,
                                color = if (selected) OmegaLavenderGlow else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { onSelectNode(node) }
                            .padding(3.dp)
                    ) {
                        OmegaFlagBadge(countryCode = node.countryCode, size = 38.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingPearlCard(
    title: String,
    body: String,
    buttonLabel: String,
    tiltDegrees: Float,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .rotate(tiltDegrees)
            .shadow(20.dp, shape, spotColor = OmegaVioletBright.copy(alpha = 0.55f))
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(OmegaPearlWhite, OmegaPearlMist)
                )
            )
            .border(1.dp, Color.White, shape)
            .padding(18.dp)
            .testTag("pearl_upgrade_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(OmegaCrownGoldLightBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = OmegaCrownGold,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    color = OmegaObsidianText,
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 18.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = body,
                color = OmegaSlateText,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(OmegaViolet, OmegaVioletBright, OmegaOrchidHighlight.copy(alpha = 0.9f))
                        )
                    )
                    .clickable(onClick = onAction)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = buttonLabel,
                    color = Color.White,
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun RightShareAndProfilesPanel(
    operatingMode: OperatingMode,
    isProxyChainActive: Boolean,
    shareUriPreview: String,
    activeProfile: OmegaProfile,
    profiles: List<OmegaProfile>,
    telemetry: TelemetrySnapshot,
    onToggleProxyChain: () -> Unit,
    onOpenConfigBuilder: () -> Unit,
    onOpenPanelApi: () -> Unit,
    onRunProbe: () -> Unit,
    onSelectProfile: (OmegaProfile) -> Unit,
    onCopyUri: () -> Unit,
    modifier: Modifier = Modifier
) {
    OmegaGlassCard(
        cornerRadius = 30.dp,
        modifier = modifier.padding(bottom = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenConfigBuilder),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit config",
                        tint = OmegaTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = operatingMode.shortLabel,
                color = OmegaTextPrimary,
                fontFamily = SpaceGroteskFamily,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Toggle Proxy Chain / Sharing Pill
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (isProxyChainActive) OmegaViolet.copy(alpha = 0.42f) else Color(0xFF282046))
                    .border(
                        1.dp,
                        if (isProxyChainActive) OmegaVioletBright else OmegaGlassBorder,
                        RoundedCornerShape(24.dp)
                    )
                    .clickable(onClick = onToggleProxyChain)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .testTag("toggle_proxy_chain_pill"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Podcasts,
                    contentDescription = null,
                    tint = if (isProxyChainActive) OmegaSuccess else OmegaTextPrimary,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isProxyChainActive) "Stop Dual Chain" else "Enable Dual Chain",
                    color = OmegaTextPrimary,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Copyable dark inset URI bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(OmegaGlassInset)
                    .border(1.dp, OmegaGlassBorder, RoundedCornerShape(16.dp))
                    .clickable(onClick = onCopyUri)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("share_uri_bar"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = shareUriPreview.ifBlank { "No config URI generated yet" },
                    color = OmegaTextSecondary,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy URI",
                    tint = OmegaTextPrimary,
                    modifier = Modifier.size(17.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Quick Action Circles (Probe IP + Glowing White Config/Dual button)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF211A3D))
                        .border(1.dp, OmegaGlassBorder, CircleShape)
                        .clickable(onClick = onRunProbe),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NetworkCheck,
                        contentDescription = "Verify latency & egress IP",
                        tint = OmegaLavenderGlow,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = telemetry.observedEgressIp?.let { "IP: $it" } ?: "IP Unverified",
                    color = OmegaTextSecondary,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .shadow(14.dp, CircleShape, spotColor = OmegaLavenderGlow)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onOpenPanelApi),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Hub,
                        contentDescription = "Open 3X-UI / Marzban API",
                        tint = OmegaViolet,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Two Floating Stacked Profile Cards matching the bottom-right reference cards
            val p1 = profiles.getOrNull(2) // Instagram Stable
            val p2 = profiles.getOrNull(3) // Dual Engine
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (p1 != null) {
                    MiniProfileCard(
                        profile = p1,
                        selected = activeProfile.id == p1.id,
                        tiltDegrees = 0f,
                        onClick = { onSelectProfile(p1) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (p2 != null) {
                    MiniProfileCard(
                        profile = p2,
                        selected = activeProfile.id == p2.id,
                        tiltDegrees = 3.2f,
                        onClick = { onSelectProfile(p2) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniProfileCard(
    profile: OmegaProfile,
    selected: Boolean,
    tiltDegrees: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OmegaGlassCard(
        cornerRadius = 20.dp,
        borderColor = if (selected) OmegaVioletBright else OmegaGlassBorder,
        backgroundBrush = Brush.verticalGradient(
            colors = if (selected) listOf(Color(0xF5312266), Color(0xEC1F1545))
            else listOf(Color(0xE8241C42), Color(0xE018122E))
        ),
        modifier = modifier
            .rotate(tiltDegrees)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (selected) OmegaViolet else Color(0xFF2D2450)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = profile.code,
                        color = Color.White,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = if (profile.lockStaticIp) Icons.Rounded.Shield else Icons.Rounded.Link,
                    contentDescription = null,
                    tint = if (selected) OmegaSuccess else OmegaLavenderGlow,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = profile.title,
                color = OmegaTextPrimary,
                fontFamily = SpaceGroteskFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = profile.subtitle,
                color = OmegaTextMuted,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InlineStatusBanner(
    text: String,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            color = OmegaTextPrimary,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 11.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun copyText(context: Context, value: String, toast: String) {
    if (value.isBlank()) {
        Toast.makeText(context, "Nothing to copy yet", Toast.LENGTH_SHORT).show()
        return
    }
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("Omega Titan", value))
    Toast.makeText(context, toast, Toast.LENGTH_SHORT).show()
}

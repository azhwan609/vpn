package com.example.ui.omega

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NavSection
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OmegaCrownGold
import com.example.ui.theme.OmegaError
import com.example.ui.theme.OmegaGlassBorder
import com.example.ui.theme.OmegaGlassCardSoft
import com.example.ui.theme.OmegaLavenderGlow
import com.example.ui.theme.OmegaOrchidHighlight
import com.example.ui.theme.OmegaSuccess
import com.example.ui.theme.OmegaTextMuted
import com.example.ui.theme.OmegaTextPrimary
import com.example.ui.theme.OmegaTextSecondary
import com.example.ui.theme.OmegaViolet
import com.example.ui.theme.OmegaVioletBright
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Floating vertical dark-glass sidebar rail faithfully reproducing the left icon rail
 * in the uploaded OMEGA TITAN reference image.
 */
@Composable
fun OmegaSideRail(
    currentSection: NavSection,
    onSelectSection: (NavSection) -> Unit,
    onOpenSettings: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(64.dp)
            .padding(vertical = 14.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Upper Navigation Capsule
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(28.dp))
                .background(OmegaGlassCardSoft)
                .border(1.dp, OmegaGlassBorder, RoundedCornerShape(28.dp))
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RailIconItem(
                icon = Icons.Rounded.GridView,
                description = "Dashboard",
                selected = currentSection == NavSection.OMEGA_DASHBOARD,
                onClick = { onSelectSection(NavSection.OMEGA_DASHBOARD) },
                testTag = "rail_dashboard"
            )
            RailIconItem(
                icon = Icons.Rounded.Public,
                description = "Servers & Profiles",
                selected = currentSection == NavSection.OMEGA_SERVERS,
                onClick = { onSelectSection(NavSection.OMEGA_SERVERS) },
                testTag = "rail_servers"
            )
            RailIconItem(
                icon = Icons.Rounded.Shield,
                description = "VLESS / Trojan Builder",
                selected = currentSection == NavSection.PROXY_CONFIG,
                onClick = { onSelectSection(NavSection.PROXY_CONFIG) },
                testTag = "rail_proxy_config"
            )
            RailIconItem(
                icon = Icons.Rounded.Security,
                description = "Validation & Panel API",
                selected = currentSection == NavSection.OMEGA_SECURITY_PANEL,
                onClick = { onSelectSection(NavSection.OMEGA_SECURITY_PANEL) },
                testTag = "rail_security"
            )
            RailIconItem(
                icon = Icons.Rounded.ChatBubbleOutline,
                description = "AI Chat",
                selected = currentSection == NavSection.AI_CHAT,
                onClick = { onSelectSection(NavSection.AI_CHAT) },
                testTag = "rail_chat"
            )
            RailIconItem(
                icon = Icons.Rounded.AlternateEmail,
                description = "@Threads",
                selected = currentSection == NavSection.THREADS,
                onClick = { onSelectSection(NavSection.THREADS) },
                testTag = "rail_threads"
            )
        }

        // Bottom Settings & Disconnect Capsule
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(28.dp))
                .background(OmegaGlassCardSoft)
                .border(1.dp, OmegaGlassBorder, RoundedCornerShape(28.dp))
                .padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RailIconItem(
                icon = Icons.Rounded.Settings,
                description = "AI & App Settings",
                selected = false,
                onClick = onOpenSettings,
                testTag = "rail_settings"
            )
            RailIconItem(
                icon = Icons.AutoMirrored.Rounded.Logout,
                description = "Disconnect",
                selected = false,
                onClick = onDisconnect,
                testTag = "rail_disconnect"
            )
        }
    }
}

@Composable
private fun RailIconItem(
    icon: ImageVector,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (selected) Color(0xFF141026) else OmegaTextSecondary,
            modifier = Modifier.size(21.dp)
        )
    }
}

/**
 * Top Header Bar faithfully matching the reference image:
 * White brand emblem, session timer pill, dark search input, circular utility icons,
 * and glossy glowing "Panel" / "Pro" pill button with crown icon.
 */
@Composable
fun OmegaTopHeaderBar(
    isCompact: Boolean,
    sessionLabel: String,
    searchQuery: String,
    isConnected: Boolean,
    onSearchChange: (String) -> Unit,
    onOpenMenu: () -> Unit,
    onOpenPanelApi: () -> Unit,
    onRunQuickProbe: () -> Unit,
    onToggleDualMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = if (isCompact) 14.dp else 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)
    ) {
        // Brand emblem / menu trigger on compact phones
        if (isCompact) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(OmegaGlassCardSoft)
                    .border(1.dp, OmegaGlassBorder, CircleShape)
                    .clickable(onClick = onOpenMenu)
                    .testTag("topbar_menu_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "Open navigation menu",
                    tint = OmegaTextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        OmegaBrandLogo(size = if (isCompact) 38.dp else 44.dp)

        // Session duration pill ("18min" equivalent — always real!)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(22.dp))
                .background(OmegaGlassCardSoft)
                .border(1.dp, OmegaGlassBorder, RoundedCornerShape(22.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = "Session time",
                tint = if (isConnected) OmegaSuccess else OmegaTextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = sessionLabel,
                color = OmegaTextPrimary,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }

        // Search pill (expanded screens)
        if (!isCompact) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(OmegaGlassCardSoft)
                    .border(1.dp, OmegaGlassBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = OmegaTextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search servers or profiles...",
                            color = OmegaTextMuted,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = OmegaTextPrimary,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp
                        ),
                        cursorBrush = SolidColor(OmegaVioletBright),
                        modifier = Modifier.fillMaxWidth().testTag("header_search_input")
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        // Utility circular icons (expanded or compact trimmed)
        if (!isCompact) {
            HeaderCircleButton(
                icon = Icons.Rounded.Speed,
                description = "Run live latency probe",
                hasBadge = false,
                onClick = onRunQuickProbe
            )
            HeaderCircleButton(
                icon = Icons.Rounded.Wifi,
                description = "Network & egress check",
                hasBadge = !isConnected,
                onClick = onOpenPanelApi
            )
            HeaderCircleButton(
                icon = Icons.Rounded.SyncAlt,
                description = "Toggle dual VPN + Proxy mode",
                hasBadge = false,
                onClick = onToggleDualMode
            )
        } else {
            HeaderCircleButton(
                icon = Icons.Rounded.Speed,
                description = "Run live latency probe",
                hasBadge = false,
                onClick = onRunQuickProbe
            )
        }

        // Glossy Crown Pill Button ("Go Pro" visual language -> opens Real Server Panel API)
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF1E173B),
                            Color(0xFF3E2991),
                            OmegaLavenderGlow.copy(alpha = 0.85f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(OmegaGlassBorder, OmegaOrchidHighlight.copy(alpha = 0.7f))
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
                .clickable(onClick = onOpenPanelApi)
                .padding(horizontal = if (isCompact) 12.dp else 16.dp, vertical = 9.dp)
                .testTag("topbar_panel_api_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = "Server Panel",
                    tint = OmegaCrownGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isCompact) "Panel" else "Panel API",
                    color = Color.White,
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HeaderCircleButton(
    icon: ImageVector,
    description: String,
    hasBadge: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .clip(CircleShape)
            .background(OmegaGlassCardSoft)
            .border(1.dp, OmegaGlassBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = OmegaTextPrimary,
            modifier = Modifier.size(18.dp)
        )
        if (hasBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(OmegaError)
            )
        }
    }
}

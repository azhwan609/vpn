package com.example.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Divider
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NavSection
import com.example.ui.theme.ShiwaBorderDark
import com.example.ui.theme.ShiwaBorderGlow
import com.example.ui.theme.ShiwaCardActive
import com.example.ui.theme.ShiwaCyan
import com.example.ui.theme.ShiwaSuccess
import com.example.ui.theme.ShiwaSurfaceDark
import com.example.ui.theme.ShiwaSurfaceElevated
import com.example.ui.theme.ShiwaTeal
import com.example.ui.theme.ShiwaTextMuted
import com.example.ui.theme.ShiwaTextPrimary
import com.example.ui.theme.ShiwaTextSecondary
import com.example.ui.theme.ShiwaVipBg
import com.example.ui.theme.ShiwaVipGold

@Composable
fun ShiwaDrawer(
    currentSection: NavSection,
    isAccountConnected: Boolean,
    connectedUsername: String,
    onSelectSection: (NavSection) -> Unit,
    onCloseDrawer: () -> Unit,
    onClearChat: () -> Unit,
    onToggleAccount: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(320.dp)
            .background(Color(0xFF080E17))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, ShiwaBorderDark.copy(alpha = 0.5f))
                ),
                shape = RoundedCornerShape(topEnd = 0.dp, bottomEnd = 0.dp)
            )
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .verticalScroll(scrollState)
            .testTag("shiwa_drawer")
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // S Logo badge
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(ShiwaCyan, ShiwaTeal)
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "S",
                        color = Color(0xFF061019),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = "SHIWA",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "INSTAGRAM AI",
                        color = ShiwaCyan.copy(alpha = 0.8f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "CONTROL CENTER",
                        color = ShiwaTextSecondary,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            IconButton(
                onClick = onCloseDrawer,
                modifier = Modifier.testTag("drawer_close_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close Drawer",
                    tint = ShiwaTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // OMEGA TITAN Primary Suite
        DrawerItem(
            label = "OMEGA TITAN",
            icon = Icons.Default.Shield,
            isSelected = currentSection == NavSection.OMEGA_DASHBOARD,
            badge = "LIVE",
            isCyanBadge = true,
            onClick = { onSelectSection(NavSection.OMEGA_DASHBOARD) }
        )

        Spacer(modifier = Modifier.height(10.dp))

        DrawerItem(
            label = "Servers & Profiles",
            icon = Icons.Default.Public,
            isSelected = currentSection == NavSection.OMEGA_SERVERS,
            onClick = { onSelectSection(NavSection.OMEGA_SERVERS) }
        )

        Spacer(modifier = Modifier.height(10.dp))

        DrawerItem(
            label = "Security & Panel API",
            icon = Icons.Default.Security,
            isSelected = currentSection == NavSection.OMEGA_SECURITY_PANEL,
            badge = "3X-UI",
            isVipBadge = true,
            onClick = { onSelectSection(NavSection.OMEGA_SECURITY_PANEL) }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Creator Dashboard Pill Button
        CreatorDashboardButton(
            isSelected = currentSection == NavSection.CREATOR_DASHBOARD,
            onClick = { onSelectSection(NavSection.CREATOR_DASHBOARD) }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Navigation Items
        DrawerItem(
            label = "AI Chat",
            icon = Icons.AutoMirrored.Filled.Chat,
            isSelected = currentSection == NavSection.AI_CHAT,
            hasChevron = true,
            onClick = { onSelectSection(NavSection.AI_CHAT) }
        )

        Spacer(modifier = Modifier.height(10.dp))

        DrawerItem(
            label = "AI VIP",
            icon = Icons.Default.AutoAwesome,
            isSelected = currentSection == NavSection.AI_VIP,
            badge = "VIP",
            isVipBadge = true,
            onClick = { onSelectSection(NavSection.AI_VIP) }
        )

        Spacer(modifier = Modifier.height(10.dp))

        DrawerItem(
            label = "Convert To Link",
            icon = Icons.Default.Link,
            isSelected = currentSection == NavSection.CONVERT_TO_LINK,
            onClick = { onSelectSection(NavSection.CONVERT_TO_LINK) }
        )

        Spacer(modifier = Modifier.height(10.dp))

        DrawerItem(
            label = "Command Console",
            icon = Icons.Default.Terminal,
            isSelected = currentSection == NavSection.COMMAND_CONSOLE,
            badge = "PR",
            onClick = { onSelectSection(NavSection.COMMAND_CONSOLE) }
        )

        Spacer(modifier = Modifier.height(10.dp))

        DrawerItem(
            label = "Content Studio",
            icon = Icons.Default.Edit,
            isSelected = currentSection == NavSection.CONTENT_STUDIO,
            onClick = { onSelectSection(NavSection.CONTENT_STUDIO) }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Threads Integration Item (Explicit user requirement)
        DrawerItem(
            label = "@Threads",
            icon = Icons.Default.AlternateEmail,
            isSelected = currentSection == NavSection.THREADS,
            badge = "IN-APP",
            isCyanBadge = true,
            onClick = { onSelectSection(NavSection.THREADS) }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // VLESS & Trojan Config Panel
        DrawerItem(
            label = "VLESS / Trojan",
            icon = Icons.Default.Shield,
            isSelected = currentSection == NavSection.PROXY_CONFIG,
            badge = "PANEL",
            isCyanBadge = true,
            onClick = { onSelectSection(NavSection.PROXY_CONFIG) }
        )

        Spacer(modifier = Modifier.height(28.dp))

        HorizontalDivider(
            thickness = 1.dp,
            color = ShiwaBorderDark
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Workspace Status Section
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ShiwaSurfaceElevated.copy(alpha = 0.5f))
                .clickable { onToggleAccount() }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (isAccountConnected) ShiwaSuccess else ShiwaCyan)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Local workspace",
                    color = ShiwaTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (isAccountConnected) "Session: $connectedUsername" else "No account session connected",
                    color = if (isAccountConnected) ShiwaTeal else ShiwaTextMuted,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Clear Chat History
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onClearChat() }
                .padding(vertical = 10.dp, horizontal = 8.dp)
                .testTag("clear_chat_button"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Clear Chat",
                tint = ShiwaTextSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Clear chat history",
                color = ShiwaTextSecondary,
                fontSize = 13.sp
            )
        }

        // Open AI Settings
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onOpenSettings() }
                .padding(vertical = 10.dp, horizontal = 8.dp)
                .testTag("open_settings_button"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Settings",
                tint = ShiwaCyan,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "AI Settings (Kimi / OpenRouter)",
                color = ShiwaCyan,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun CreatorDashboardButton(
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(if (isSelected) ShiwaCardActive else Color.Transparent)
            .border(
                width = 1.2.dp,
                color = if (isSelected) ShiwaBorderGlow else Color(0xFF1B3245),
                shape = RoundedCornerShape(26.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 13.dp)
            .testTag("creator_dashboard_nav"),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "Dashboard",
                tint = if (isSelected) ShiwaCyan else ShiwaTeal,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "CREATOR DASHBOARD",
                color = if (isSelected) ShiwaCyan else Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        }
    }
}

@Composable
private fun DrawerItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    badge: String? = null,
    isVipBadge: Boolean = false,
    isCyanBadge: Boolean = false,
    hasChevron: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    val backgroundModifier = if (isSelected) {
        Modifier.background(
            Brush.horizontalGradient(
                colors = listOf(Color(0xFF092A3D), Color(0xFF0E1A29))
            )
        )
    } else {
        Modifier.background(Color.Transparent)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(backgroundModifier)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) ShiwaBorderGlow else Color.Transparent,
                shape = shape
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("nav_item_${label.replace(" ", "_").lowercase()}"),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isSelected) ShiwaCyan else ShiwaTextSecondary,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                    text = label,
                    color = if (isSelected) ShiwaCyan else ShiwaTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (badge != null) {
                    val bg = if (isVipBadge) ShiwaVipBg else if (isCyanBadge) Color(0xFF0D2C3D) else ShiwaSurfaceElevated
                    val textColor = if (isVipBadge) ShiwaVipGold else if (isCyanBadge) ShiwaCyan else ShiwaTextSecondary
                    val borderColor = if (isVipBadge) ShiwaVipGold.copy(alpha = 0.5f) else if (isCyanBadge) ShiwaCyan.copy(alpha = 0.5f) else ShiwaBorderDark

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(bg)
                            .border(0.8.dp, borderColor, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badge,
                            color = textColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (hasChevron) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Go",
                        tint = if (isSelected) ShiwaCyan else ShiwaTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

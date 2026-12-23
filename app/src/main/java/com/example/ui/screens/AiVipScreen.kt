package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NavSection
import com.example.ui.theme.ShiwaBorderDark
import com.example.ui.theme.ShiwaBorderGlow
import com.example.ui.theme.ShiwaCyan
import com.example.ui.theme.ShiwaTextPrimary
import com.example.ui.theme.ShiwaTextSecondary
import com.example.ui.theme.ShiwaVipBg
import com.example.ui.theme.ShiwaVipGold

@Composable
fun AiVipScreen(
    onRunVipPrompt: (String) -> Unit,
    onNavigateChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070C13))
            .padding(16.dp)
            .verticalScroll(scrollState)
            .testTag("ai_vip_screen")
    ) {
        // VIP Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF261D09), Color(0xFF131006))
                    )
                )
                .border(1.dp, ShiwaVipGold.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "VIP",
                            tint = ShiwaVipGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SHIWA AI VIP SUITE",
                            color = ShiwaVipGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ShiwaVipGold)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "UNLOCKED",
                            color = Color.Black,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "High-Tier Algorithm Engineering",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Deep-level algorithms for dominating both the Instagram Explore graph and Threads Fediverse distribution using Kimi's deep reasoning.",
                    color = Color(0xFFD6C8A8),
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "EXCLUSIVE VIP FORMULAS",
            color = ShiwaTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        VipCard(
            title = "The 3-Second Retention Hook Formula",
            desc = "Reverse-engineered micro-retention scripts that force 80%+ 3-second completion on Reels.",
            tag = "RETENTION 92%",
            onClick = {
                onRunVipPrompt("Execute VIP Formula: Give me 5 extreme retention hook scripts for an educational tech Reel with visual cues and on-screen text overlays.")
                onNavigateChat()
            }
        )

        Spacer(modifier = Modifier.height(10.dp))

        VipCard(
            title = "Threads Viral Controversy Bridge",
            desc = "How to write conversation starters that generate 100+ quote replies without risking shadowbans.",
            tag = "REPOST BOOST",
            onClick = {
                onRunVipPrompt("Execute VIP Formula: Draft a polarized yet constructive tech/creator opinion post for @Threads designed for maximum quote reposts and comment debate.")
                onNavigateChat()
            }
        )

        Spacer(modifier = Modifier.height(10.dp))

        VipCard(
            title = "Full Channel Algorithm Audit",
            desc = "Complete audit of your posting cadence, hook timing, and hashtag semantic clustering.",
            tag = "DEEP AUDIT",
            onClick = {
                onRunVipPrompt("Execute VIP Formula: Perform a complete channel growth audit for a digital creator in 2026. Detail the top 3 algorithm ranking factors on IG and Threads today.")
                onNavigateChat()
            }
        )
    }
}

@Composable
private fun VipCard(
    title: String,
    desc: String,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0C1420))
            .border(1.dp, ShiwaBorderDark, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ShiwaVipBg)
                        .border(0.8.dp, ShiwaVipGold.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(text = tag, color = ShiwaVipGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = desc,
                color = ShiwaTextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.FlashOn,
                    contentDescription = "Execute",
                    tint = ShiwaCyan,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Execute with Kimi AI →",
                    color = ShiwaCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

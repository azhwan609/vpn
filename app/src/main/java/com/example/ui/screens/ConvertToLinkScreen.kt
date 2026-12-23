package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ShiwaBorderDark
import com.example.ui.theme.ShiwaCyan
import com.example.ui.theme.ShiwaSurfaceDark
import com.example.ui.theme.ShiwaSurfaceElevated
import com.example.ui.theme.ShiwaTeal
import com.example.ui.theme.ShiwaTextMuted
import com.example.ui.theme.ShiwaTextPrimary
import com.example.ui.theme.ShiwaTextSecondary

@Composable
fun ConvertToLinkScreen(
    onOpenThreads: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var originalUrl by remember { mutableStateOf("https://github.com/my-project") }
    var campaignSlug by remember { mutableStateOf("shiwa-ai") }
    var generatedLink by remember { mutableStateOf("https://shiwa.to/bio/shiwa-ai") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070C13))
            .padding(16.dp)
            .verticalScroll(scrollState)
            .testTag("convert_to_link_screen")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Link,
                contentDescription = "Links",
                tint = ShiwaCyan,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "CONVERT TO LINK",
                color = ShiwaCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
        Text(
            text = "Smart Bio & Threads Deep Link Generator",
            color = ShiwaTextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        // Form Fields
        Text(text = "DESTINATION URL", color = ShiwaTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = originalUrl,
            onValueChange = {
                originalUrl = it
                generatedLink = "https://shiwa.to/bio/${campaignSlug.ifBlank { "go" }}"
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ShiwaTextPrimary,
                unfocusedTextColor = ShiwaTextPrimary,
                focusedBorderColor = ShiwaCyan,
                unfocusedBorderColor = ShiwaBorderDark,
                focusedContainerColor = Color(0xFF0B1420),
                unfocusedContainerColor = Color(0xFF0B1420)
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(text = "CUSTOM CAMPAIGN SLUG", color = ShiwaTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = campaignSlug,
            onValueChange = {
                campaignSlug = it
                generatedLink = "https://shiwa.to/bio/${it.ifBlank { "go" }}"
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ShiwaTextPrimary,
                unfocusedTextColor = ShiwaTextPrimary,
                focusedBorderColor = ShiwaCyan,
                unfocusedBorderColor = ShiwaBorderDark,
                focusedContainerColor = Color(0xFF0B1420),
                unfocusedContainerColor = Color(0xFF0B1420)
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Generated Link Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0B1826))
                .border(1.dp, ShiwaCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                .padding(16.dp)
        ) {
            Column {
                Text(
                    text = "GENERATED SMART DEEP LINK",
                    color = ShiwaCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = generatedLink,
                    color = ShiwaTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Bio Link", generatedLink))
                            Toast.makeText(context, "Link copied to clipboard!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ShiwaCyan),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = Color.Black, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Link", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            onOpenThreads("https://www.threads.net")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF132F42)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AlternateEmail, contentDescription = "Threads", tint = ShiwaCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share to @Threads", color = ShiwaCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

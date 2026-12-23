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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
fun ContentStudioScreen(
    onGenerateWithKimi: (String) -> Unit,
    onOpenDraftInThreads: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var selectedFormat by remember { mutableStateOf("Threads Post") }
    var topicText by remember { mutableStateOf("Why 90% of developers will use open-source local LLMs in 2026") }
    var generatedDraft by remember {
        mutableStateOf(
            """Hot take for developers:
Local LLMs are reaching parity with closed APIs for 80% of daily coding tasks.

Here is what changes this year:
1. Zero API bills for dev iterations
2. No data leakage or compliance headaches
3. Fine-tuned models outperforming generic chatbots

Are you running local models yet or still relying on cloud APIs? Drop your setup below 👇
#developer #ai #threadsdev #techtrends"""
        )
    }

    val formats = listOf("Threads Post", "Instagram Reel", "Carousel Slide", "Viral Hook")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070C13))
            .padding(16.dp)
            .verticalScroll(scrollState)
            .testTag("content_studio_screen")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Studio",
                tint = ShiwaCyan,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "CONTENT STUDIO",
                color = ShiwaCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
        Text(
            text = "Cross-Platform AI Post Creator",
            color = ShiwaTextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
        )

        // Format selector
        Text(text = "POST FORMAT", color = ShiwaTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            formats.forEach { format ->
                val isSelected = selectedFormat == format
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) Color(0xFF0C2B3E) else Color(0xFF0A1420))
                        .border(1.dp, if (isSelected) ShiwaCyan else ShiwaBorderDark, RoundedCornerShape(10.dp))
                        .clickable { selectedFormat = format }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = format,
                        color = if (isSelected) ShiwaCyan else ShiwaTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Topic field
        Text(text = "CONTENT TOPIC / CORE IDEA", color = ShiwaTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))

        OutlinedTextField(
            value = topicText,
            onValueChange = { topicText = it },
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

        Button(
            onClick = {
                onGenerateWithKimi("Generate a viral $selectedFormat about: $topicText with hooks, formatting, hashtags and strong CTA.")
            },
            colors = ButtonDefaults.buttonColors(containerColor = ShiwaCyan),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(42.dp)
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = Color.Black, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Generate with Kimi AI in Chat", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Post Preview & Direct Push to Threads
        Text(text = "CURRENT DRAFT PREVIEW", color = ShiwaTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))

        OutlinedTextField(
            value = generatedDraft,
            onValueChange = { generatedDraft = it },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ShiwaTextPrimary,
                unfocusedTextColor = ShiwaTextPrimary,
                focusedBorderColor = ShiwaCyan.copy(alpha = 0.5f),
                unfocusedBorderColor = ShiwaBorderDark,
                focusedContainerColor = Color(0xFF0B1624),
                unfocusedContainerColor = Color(0xFF0B1624)
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(160.dp),
            maxLines = 10
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Draft", generatedDraft))
                    Toast.makeText(context, "Draft copied to clipboard!", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E2333)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = ShiwaCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy Draft", color = ShiwaCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            // Direct in-app Threads push
            Button(
                onClick = {
                    onOpenDraftInThreads(generatedDraft)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ShiwaCyan),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1.3f)
            ) {
                Icon(Icons.Default.AlternateEmail, contentDescription = "Threads", tint = Color.Black, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open Draft in @Threads", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

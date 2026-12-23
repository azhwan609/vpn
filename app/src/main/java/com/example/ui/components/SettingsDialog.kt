package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.ShiwaBorderDark
import com.example.ui.theme.ShiwaBorderGlow
import com.example.ui.theme.ShiwaCardActive
import com.example.ui.theme.ShiwaCyan
import com.example.ui.theme.ShiwaSurfaceDark
import com.example.ui.theme.ShiwaSurfaceElevated
import com.example.ui.theme.ShiwaTextMuted
import com.example.ui.theme.ShiwaTextPrimary
import com.example.ui.theme.ShiwaTextSecondary

@Composable
fun SettingsDialog(
    initialApiKey: String,
    initialModel: String,
    onSave: (apiKey: String, model: String) -> Unit,
    onDismiss: () -> Unit
) {
    var apiKey by remember { mutableStateOf(initialApiKey) }
    var model by remember { mutableStateOf(initialModel) }
    var passwordVisible by remember { mutableStateOf(false) }

    val presetModels = listOf(
        "moonshotai/kimi-k2",
        "moonshotai/moonshot-v1-32k",
        "moonshotai/kimi-k1.5-chat"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ShiwaSurfaceDark,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ShiwaBorderGlow.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                .testTag("settings_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = "AI MODEL INTEGRATION",
                    color = ShiwaCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Kimi AI via OpenRouter",
                    color = ShiwaTextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )

                Text(
                    text = "OPENROUTER_API_KEY",
                    color = ShiwaTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    placeholder = { Text("sk-or-v1-...", color = ShiwaTextMuted) },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    leadingIcon = {
                        Icon(Icons.Default.Key, contentDescription = "API Key", tint = ShiwaCyan)
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle key visibility",
                                tint = ShiwaTextSecondary
                            )
                        }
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
                        .testTag("api_key_input")
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "OPENROUTER_MODEL",
                    color = ShiwaTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    placeholder = { Text("moonshotai/kimi-k2", color = ShiwaTextMuted) },
                    leadingIcon = {
                        Icon(Icons.Default.SmartToy, contentDescription = "Model", tint = ShiwaCyan)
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
                        .testTag("model_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Quick Model Presets:",
                    color = ShiwaTextMuted,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presetModels.forEach { preset ->
                        val isSelected = model == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) ShiwaCardActive else ShiwaSurfaceElevated)
                                .border(
                                    1.dp,
                                    if (isSelected) ShiwaCyan else ShiwaBorderDark,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { model = preset }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = preset.substringAfter("/"),
                                color = if (isSelected) ShiwaCyan else ShiwaTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ShiwaTextSecondary)
                    ) {
                        Text("Cancel")
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Button(
                        onClick = { onSave(apiKey, model) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShiwaCyan,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier.testTag("save_settings_button")
                    ) {
                        Text("Save & Connect", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

package com.example.ui.omega

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.omega.ControlPlaneApiClient
import com.example.omega.OmegaServerNode
import com.example.omega.SecureCredentialStore
import kotlinx.coroutines.launch

/**
 * Sync card for the Render-hosted Go control plane.
 * Pull: downloads nodes from GET /api/v1/nodes and hands them to the app (merge + persist).
 * Push: uploads the given local nodes with POST /api/v1/nodes.
 * Credentials are stored only in the Android Keystore vault; the token is never displayed back.
 */
@Composable
fun ControlPlaneSyncCard(
    localNodes: List<OmegaServerNode>,
    onRemoteNodes: (List<OmegaServerNode>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val client = remember {
        ControlPlaneApiClient(SecureCredentialStore(context.applicationContext))
    }
    val scope = rememberCoroutineScope()

    var baseUrl by remember { mutableStateOf(client.savedBaseUrl()) }
    var token by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun run(label: String, block: suspend () -> String) {
        if (busy) return
        busy = true
        scope.launch {
            status = try {
                block()
            } catch (e: Exception) {
                "$label failed: ${e.message ?: "unknown error"}"
            }
            busy = false
        }
    }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Control Plane Sync (Render)", style = MaterialTheme.typography.titleMedium)
            Text(
                "Sync server nodes with the Go control-plane API. " +
                    "Token is stored in the hardware-backed vault.",
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Control-plane URL (https://…onrender.com)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                label = { Text(if (client.hasToken()) "API token (saved — enter to replace)" else "API token") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !busy,
                    onClick = {
                        if (token.isNotBlank()) {
                            client.saveCredentials(baseUrl, token)
                        } else {
                            client.saveBaseUrl(baseUrl)
                        }
                        status = "Credentials saved to vault"
                    }
                ) { Text("Save") }
                OutlinedButton(
                    enabled = !busy,
                    onClick = {
                        if (token.isNotBlank()) client.saveCredentials(baseUrl, token) else client.saveBaseUrl(baseUrl)
                        run("Health") { if (client.health()) "Control plane is healthy" else "Health check failed" }
                    }
                ) { Text("Health") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !busy,
                    onClick = {
                        if (token.isNotBlank()) client.saveCredentials(baseUrl, token) else client.saveBaseUrl(baseUrl)
                        run("Pull") {
                            val remote = client.listNodes().map { client.dtoToOmegaNode(it) }
                            onRemoteNodes(remote)
                            "Pulled ${remote.size} node(s) from control plane"
                        }
                    }
                ) { Text("Pull nodes") }
                OutlinedButton(
                    enabled = !busy && localNodes.isNotEmpty(),
                    onClick = {
                        if (token.isNotBlank()) client.saveCredentials(baseUrl, token) else client.saveBaseUrl(baseUrl)
                        run("Push") {
                            var ok = 0
                            for (node in localNodes) {
                                runCatching { client.createNode(client.omegaToDto(node)) }
                                    .onSuccess { ok++ }
                            }
                            "Pushed $ok/${localNodes.size} node(s)"
                        }
                    }
                ) { Text("Push local nodes") }
            }
            status?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
